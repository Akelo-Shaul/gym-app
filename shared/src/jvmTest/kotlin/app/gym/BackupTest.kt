package app.gym

import app.gym.data.Catalog
import app.gym.data.Cloud
import app.gym.data.PLANS
import app.gym.data.Store
import app.gym.model.Goal
import app.gym.model.Item
import app.gym.ui.Account
import app.gym.ui.AppModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import java.util.UUID
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Two phones and one account on a real Supabase, which `supabase start` runs on this computer.
 * Without SUPABASE_URL, SUPABASE_KEY and MAILPIT_URL there is nothing to test against, and the tests are skipped.
 */
class BackupTest {
    private val url = System.getenv("SUPABASE_URL").orEmpty()
    private val key = System.getenv("SUPABASE_KEY").orEmpty()
    private val mail = System.getenv("MAILPIT_URL").orEmpty()
    private val http = HttpClient(OkHttp)
    private val catalog = runBlocking { Catalog.load() }
    private val address = "${UUID.randomUUID()}@example.com"
    private val basics = PLANS.first { it.id == "strength-gym-1" }

    // Like on a phone: one thread for the screens, and another one that writes in order.
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    private inner class Handset(server: String = url) {
        private val writer = Dispatchers.IO.limitedParallelism(1)
        private val store = Store(":memory:")
        val model = AppModel(store, store.load(), catalog, writer)
        val account = Account(model, store, Cloud(http, server, key), writer, main, pause = Long.MAX_VALUE)

        suspend fun <T> stored(read: Store.() -> T) = withContext(writer) { store.read() }

        suspend fun signIn(email: String = address) {
            // The server sends one code a second to an address.
            delay(1_100)
            val before = codes(email).size
            assertNull(account.sendCode(email))
            repeat(50) { if (codes(email).size == before) delay(100) }
            assertNull(account.signIn(email, codes(email).first()))
            assertEquals(email, account.login?.email)
            assertEquals(Account.State.RESTING, account.state)
        }

        suspend fun sync() {
            account.sync()
            assertEquals(Account.State.RESTING, account.state)
        }

        fun train(kg: Double = 60.0) {
            model.start(model.workout(basics, 0))
            for (set in model.running!!.sets) model.tick(model.running!!, set.copy(kg = kg))
            assertNotNull(model.finish(model.running!!))
        }
    }

    /** Newest first. */
    private suspend fun codes(email: String): List<String> =
        Regex("\"Snippet\":\"(\\d{6})").findAll(http.get("$mail/api/v1/search?query=to:$email").bodyAsText()).map { it.groupValues[1] }.toList()

    @Before
    fun needsServer() = assumeTrue(url.isNotEmpty())

    @After
    fun stop() = main.close()

    @Test
    fun aNewPhoneGetsEverythingBack() = runBlocking(main) {
        val old = Handset()
        old.model.change { copy(planId = basics.id, goal = Goal.STRENGTH, pounds = true) }
        old.model.add(old.model.workout(basics, 0), "push-up", place = 1)
        old.model.setTestPremium(true)
        val own = old.model.createWorkout("Mine", listOf(Item("push-up", 3, 10)))
        old.train(62.5)
        old.signIn()

        val new = Handset()
        // Someone who answered the questions again before signing in keeps the plan from the backup.
        new.model.change { copy(planId = "weight-home-1") }
        new.signIn()
        assertEquals(old.model.settings, new.model.settings)
        assertEquals(old.model.workout(basics, 0), new.model.workout(basics, 0))
        assertEquals(own, new.model.customs.single())
        assertEquals(old.model.finished, new.model.finished)
        assertEquals(62.5, new.model.finished.single().sets.first().kg)
        // What was loaded is also on the disk.
        assertEquals(new.model.finished, new.stored { load().sessions })
        assertTrue(new.stored { unsent(100) }.isEmpty())
    }

    @Test
    fun twoPhonesMergeTheirChanges() = runBlocking(main) {
        val a = Handset()
        a.model.change { copy(planId = basics.id) }
        a.train(50.0)
        a.signIn()
        val b = Handset()
        b.signIn()

        // Both train without a connection, one corrects an old log, the other deletes a workout.
        a.train(55.0)
        b.train(52.5)
        val first = b.model.finished.first()
        b.model.updateSet(first, first.sets.first().copy(kg = 51.0))
        a.sync(); b.sync(); a.sync()
        assertEquals(3, a.model.finished.size)
        assertEquals(a.model.finished.toSet(), b.model.finished.toSet())
        assertEquals(51.0, a.model.finished.first { it.id == first.id }.sets.first().kg)

        a.model.deleteSession(a.model.finished.first { it.id == first.id })
        a.sync(); b.sync()
        assertEquals(2, b.model.finished.size)

        // The later change wins, whichever phone is first to send it.
        a.model.change { copy(female = true) }
        delay(5)
        b.model.change { copy(pounds = true) }
        b.sync(); a.sync(); b.sync()
        assertTrue(a.model.settings.pounds && !a.model.settings.female)
        assertEquals(a.model.settings, b.model.settings)
    }

    @Test
    fun aWorkoutInProgressStaysOnThePhone() = runBlocking(main) {
        val a = Handset()
        a.model.change { copy(planId = basics.id) }
        a.model.start(a.model.workout(basics, 0))
        a.signIn()
        val b = Handset()
        b.signIn()
        assertNull(b.model.running)
        assertFalse(a.account.signOut(), "it would be lost")
        a.model.tick(a.model.running!!, a.model.running!!.sets.first())
        a.model.finish(a.model.running!!)
        a.sync(); b.sync()
        assertEquals(1, b.model.finished.size)
    }

    @Test
    fun signingOutEmptiesThePhoneAndOthersSeeNothing() = runBlocking(main) {
        val a = Handset()
        a.model.change { copy(planId = basics.id) }
        a.train()
        a.signIn()
        a.train()
        assertTrue(a.account.signOut())
        assertNull(a.account.login)
        assertNull(a.stored { login() })
        assertTrue(a.model.finished.isEmpty() && a.model.plan == null)

        a.signIn("other-$address")
        assertTrue(a.model.finished.isEmpty(), "another person starts with nothing")
        assertTrue(a.account.signOut())
        a.signIn()
        assertEquals(2, a.model.finished.size)
    }

    @Test
    fun aDeletedAccountIsGone() = runBlocking(main) {
        val a = Handset()
        a.model.change { copy(planId = basics.id) }
        a.train()
        a.signIn()
        val b = Handset()
        b.signIn()
        assertNull(a.account.delete())
        assertTrue(a.model.finished.isEmpty())

        // The other phone keeps its data, but can't send it any more.
        b.train()
        b.account.sync()
        assertTrue(b.account.state != Account.State.RESTING)
        assertEquals(2, b.model.finished.size)

        a.signIn()
        assertTrue(a.model.finished.isEmpty())
    }

    @Test
    fun wrongCodesAndNoConnectionAreExplained() = runBlocking(main) {
        val a = Handset()
        assertNull(a.account.sendCode(address))
        assertTrue("wrong or too old" in a.account.signIn(address, "000000")!!)
        assertNull(a.account.login)
        assertTrue("No connection" in Handset("http://127.0.0.1:9").account.sendCode(address)!!)
    }
}
