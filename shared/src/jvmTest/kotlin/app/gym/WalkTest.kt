package app.gym

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import app.gym.data.Catalog
import app.gym.data.Cloud
import app.gym.data.GoogleToken
import app.gym.data.PLANS
import app.gym.data.Store
import app.gym.model.Exercise
import app.gym.model.Session
import app.gym.model.plannedSets
import app.gym.model.workoutKey
import app.gym.ui.Account
import app.gym.ui.App
import app.gym.ui.AppModel
import app.gym.ui.Nav
import app.gym.ui.Offer
import app.gym.ui.Paid
import app.gym.ui.Phone
import app.gym.ui.Picture
import app.gym.ui.Reports
import app.gym.ui.Screen
import app.gym.ui.Shop
import app.gym.ui.Step
import app.gym.ui.Tab
import app.gym.ui.Ui
import app.gym.ui.Why
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A phone without 3D: it shows the picture instead. */
private object NoPhone : Phone {
    @Composable
    override fun Form(
        exercise: Exercise, female: Boolean, playing: Boolean, slow: Boolean, mistake: Exercise.Mistake?, wrong: Boolean, muscle: Int,
        onMuscle: (Int) -> Unit, onError: () -> Unit, modifier: Modifier,
    ) = Box(modifier, Alignment.Center) { Picture(exercise) }

    @Composable
    override fun StayAwake() = Unit

    @Composable
    override fun google(): (suspend () -> GoogleToken?)? = null
    override var shop: Shop? = null
    val sent = mutableListOf<String>()
    override val reports = object : Reports {
        override fun allow(yes: Boolean) { sent += "allowed $yes" }
        override fun count(step: Step) { sent += step.name }
    }

    override suspend fun downloadedBytes() = 12_300_000L
    override suspend fun clearDownloads() = Unit
    override val licenses = listOf("3D exercises" to "MIT License")
}

/** Sells to everyone who is [willing], once it is [open]. */
private class FakeShop : Shop {
    var tell: (Paid) -> Unit = {}
    var user: String? = null
    var open = false
    var willing = false

    override fun listen(onChange: (Paid) -> Unit) {
        tell = onChange
        tell(Paid.NO)
    }

    override suspend fun user(id: String?) { user = id }
    override suspend fun offers() = if (open) listOf(Offer("a", true, "KES 3,900", 7), Offer("b", false, "KES 650", 0)) else error("No connection")

    @Composable
    override fun buyer(): suspend (Offer) -> Boolean = { if (willing) tell(Paid.YES); willing }
    override suspend fun restore() = false
    override suspend fun manage() = error("No Play Store")
}

/** Uses the app like a person does and leaves a picture of each screen in build/screens. */
@OptIn(ExperimentalTestApi::class)
class WalkTest {
    private val out = File(System.getProperty("screens")).apply { mkdirs() }
    private val catalog = runBlocking { Catalog.load() }

    /** Knows one code and keeps nothing. BackupTest talks to a real server. */
    private val fakeServer = MockEngine { request ->
        val path = request.url.encodedPath
        val body = request.body.toByteArray().decodeToString()
        when {
            path.endsWith("/verify") && "123456" !in body -> respond("""{"code":403,"error_code":"otp_expired"}""", HttpStatusCode.Forbidden)
            path.endsWith("/verify") -> respond("""{"access_token":"a","refresh_token":"r","expires_in":3600,"user":{"id":"1","email":"sam@example.com"}}""")
            path.endsWith("/backup") && request.method == HttpMethod.Get -> respond("[]")
            else -> respond("{}")
        }
    }

    private fun walk(fontScale: Float = 1f, before: (Store) -> Unit = {}, steps: SkikoComposeUiTest.(Ui) -> Unit) {
        val store = Store(":memory:")
        before(store)
        val model = AppModel(store, store.load(), catalog, Dispatchers.Unconfined)
        val account = Account(model, store, Cloud(HttpClient(fakeServer)), Dispatchers.Unconfined, Dispatchers.Unconfined, pause = Long.MAX_VALUE)
        val ui = Ui(model, account, Nav(), NoPhone)
        // The size of the 720 x 1650 phone the 3D was tried on
        runSkikoComposeUiTest(Size(720f, 1650f), Density(2f, fontScale)) {
            setContent { App(ui) }
            steps(ui)
        }
    }

    private fun SkikoComposeUiTest.shot(name: String) {
        // The pictures of the exercises load beside the test clock.
        repeat(4) {
            Thread.sleep(60)
            waitForIdle()
        }
        val bitmap = captureToImage().asSkiaBitmap()
        File(out, "$name.png").writeBytes(Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    private fun SkikoComposeUiTest.tap(text: String) = onAllNodesWithText(text).onFirst().performClick()

    @Test
    fun firstWorkout() = walk { ui ->
        shot("01-welcome")
        tap("Get my plan")
        shot("02-goal")
        tap("Get stronger")
        tap("New to it")
        shot("03-place")
        tap("At a gym")
        shot("04-suggestion")
        tap("See the first workout")
        shot("05-workout")
        tap("Start workout")
        onAllNodes(hasSetTextAction() and hasContentDescription("kg")).onFirst().performTextReplacement("42.5")
        onAllNodesWithContentDescription("Mark as done").onFirst().performClick()
        shot("06-training")
        assertEquals(42.5, ui.model.running!!.sets.first().kg)
        assertTrue(ui.model.running!!.sets.first().done)
        tap("Skip")
        tap("Finish workout")
        shot("07-finish")
        tap("Finish")
        shot("08-done")
        onNodeWithText("Back up my workouts").performScrollTo().performClick()
        shot("60-sign-in")
        onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("sam@example.com")
        tap("Send me a code")
        waitForIdle()
        onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("654321")
        tap("Sign in")
        waitForIdle()
        shot("61-wrong-code")
        onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("123456")
        tap("Sign in")
        waitUntil { ui.nav.stack.last() is Screen.SessionDetail }
        assertEquals("sam@example.com", ui.account.login?.email)
        ui.nav.open(Screen.SettingsPage)
        shot("62-account")
        ui.nav.back()
        waitForIdle()
        tap("Done")
        shot("09-home")
        assertEquals(1, ui.model.finished.size)
    }

    @Test
    fun nothingIsSentWithoutPermission() = walk(before = ::choosePlan) { ui ->
        NoPhone.sent.clear()
        val look = { ui.nav.open(Screen.Paywall(Why.OWN)); waitForIdle(); ui.nav.back(); waitForIdle() }
        look()
        onNodeWithText("Yes, that's fine").performScrollTo()
        shot("63-reports")
        assertEquals(emptyList(), NoPhone.sent - "allowed false")
        onNodeWithText("Yes, that's fine").performClick()
        waitForIdle()
        look()
        ui.model.change { copy(reports = false) }
        waitForIdle()
        look()
        assertEquals(listOf("allowed true", "SAW_PRICES", "allowed false"), NoPhone.sent.dropWhile { it == "allowed false" })
    }

    @Test
    fun subscribing() {
        val shop = FakeShop()
        NoPhone.shop = shop
        try {
            walk(before = ::choosePlan) { ui ->
                // The switch for testing means nothing once there is a shop.
                ui.model.setTestPremium(true)
                waitForIdle()
                assertEquals(false, ui.model.premium)
                ui.nav.open(Screen.Paywall(Why.PLAN))
                waitForIdle()
                shot("64-no-prices")
                shop.open = true
                tap("Try again")
                waitForIdle()
                shot("65-prices")
                tap("Start my free 7 days")
                waitForIdle()
                assertIs<Screen.Paywall>(ui.nav.stack.last(), "Closing the window of the store changes nothing")
                assertEquals(false, ui.model.premium)
                shop.willing = true
                tap("Start my free 7 days")
                waitForIdle()
                assertTrue(ui.model.premium && ui.nav.stack.isEmpty())
                ui.nav.open(Screen.SettingsPage)
                waitForIdle()
                onNodeWithText("Change or cancel in Google Play").performScrollTo().performClick()
                shot("66-subscribed")
                ui.nav.back()
                shop.tell(Paid.FAILED)
                waitForIdle()
                shot("67-payment-failed")
                assertEquals(false, ui.model.premium)
                assertTrue(ui.model.settings.wasPremium)
            }
        } finally {
            NoPhone.shop = null
        }
    }

    @Test
    fun withoutDumbbellsThereIsOnlyBodyWeight() = walk { ui ->
        tap("Get my plan")
        tap("Build muscle")
        tap("New to it")
        tap("At home without dumbbells")
        shot("50-body-suggestion")
        tap("See the first workout")
        assertEquals("muscle-body-1", ui.model.plan!!.id)
        shot("51-body-workout")
        ui.nav.home(Tab.PLANS)
        shot("52-body-plans")
        ui.nav.open(Screen.PlanDetail("strength-body-pro"))
        shot("54-body-programme")
        ui.nav.home(Tab.EXERCISES)
        waitForIdle()
        shot("53-body-library")
        onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("goblet")
        waitForIdle()
        onAllNodesWithText("Dumbbell Goblet Squat").assertCountEquals(0)
        // Getting dumbbells later
        ui.nav.home(Tab.PLANS)
        waitForIdle()
        tap("Home, dumbbells")
        waitForIdle()
        tap("Home basics")
        waitForIdle()
        tap("Use this plan")
        assertEquals("muscle-home-1", ui.model.plan!!.id)
    }

    @Test
    fun aFourthExerciseAsksForPremium() = walk(before = ::choosePlan) { ui ->
        val workout = { ui.model.workout(ui.model.plan!!, 0) }
        val find = { name: String ->
            waitForIdle()
            onAllNodes(hasSetTextAction()).onFirst().performTextReplacement(name)
            waitForIdle()
        }
        val open = { name: String ->
            onAllNodes(hasText(name) and !hasSetTextAction()).onFirst().performClick()
            waitForIdle()
        }
        ui.nav.home(Tab.EXERCISES)
        find("Pull Ups")
        shot("10-library")
        open("Pull Ups")
        onNodeWithText("Legs kick to help").performScrollTo().performClick()
        shot("11-exercise")
        onNodeWithText("Add to a workout").performScrollTo().performClick()
        shot("12-add-to")
        tap("Workout A")
        assertIs<Screen.Paywall>(ui.nav.stack.last())
        shot("13-paywall")

        // Swapping one of the three is free.
        ui.nav.home()
        ui.nav.open(Screen.WorkoutDetail(workout().key))
        waitForIdle()
        tap("Edit")
        shot("14-edit-free")
        onAllNodesWithText("Swap").onFirst().performScrollTo().performClick()
        find("Zottman Curl")
        open("Zottman Curl")
        onNodeWithText("Swap to this exercise").performScrollTo().performClick()
        shot("15-swapped")
        assertEquals("Zottman Curl", catalog[workout().items.first().exercise].name)
        assertEquals(1, ui.model.locked(workout()))

        tap("Done")
        tap("Unlock 1 more with Premium")
        onNodeWithText("Turn on Premium for testing").performScrollTo().performClick()
        shot("16-unlocked")
        assertEquals(0, ui.model.locked(workout()))
        tap("Start workout")
        waitForIdle()
        assertEquals(4, ui.model.running!!.groups.size)
    }

    @Test
    fun otherScreens() = walk(before = { choosePlan(it); trainFor(it, 8) }) { ui ->
        shot("20-home")
        val screens = mapOf(
            "22-plan" to Screen.PlanDetail("strength-gym-1"),
            "23-premium-plan" to Screen.PlanDetail("strength-gym-pro"),
            "24-session" to Screen.SessionDetail(ui.model.finished.first().id),
            "25-progress" to Screen.ExerciseProgress("barbell-squat"),
            "26-paywall" to Screen.Paywall(Why.CHARTS),
            "27-settings" to Screen.SettingsPage,
        )
        for ((name, screen) in screens) {
            ui.nav.home()
            ui.nav.open(screen)
            shot(name)
        }
        for ((name, tab) in mapOf("21-plans" to Tab.PLANS, "28-history" to Tab.PROGRESS, "29-library" to Tab.EXERCISES)) {
            ui.nav.home(tab)
            shot(name)
        }
        ui.nav.home(Tab.PROGRESS)
        waitForIdle()
        tap("By exercise")
        shot("30-by-exercise")
        ui.nav.home()
        ui.nav.open(Screen.WorkoutDetail(workoutKey(ui.model.plan!!, 0)))
        waitForIdle()
        tap("Edit")
        shot("31-edit")
    }

    @Test
    fun largeText() = walk(fontScale = 1.6f, before = { choosePlan(it); trainFor(it, 2) }) { ui ->
        shot("40-large-home")
        ui.model.start(ui.model.workout(ui.model.plan!!, 0))
        ui.nav.open(Screen.Train)
        shot("41-large-training")
        ui.nav.open(Screen.ExerciseDetail("barbell-squat"))
        shot("42-large-exercise")
    }

    private fun choosePlan(store: Store) = store.save(app.gym.model.Settings(planId = "strength-gym-1"))

    private fun trainFor(store: Store, times: Int) {
        val plan = PLANS.first { it.id == "strength-gym-1" }
        val day = 86_400_000L
        val start = System.currentTimeMillis() - (3 * times) * day
        repeat(times) { i ->
            val time = start + 3 * i * day
            val sets = plannedSets(plan.days[i % 2].items.take(3), emptyList(), false) { UUID.randomUUID().toString() }
            val weight = 50 + 2.5 * i - if (i == 4) 5.0 else 0.0
            store.saveSession(
                Session(
                    UUID.randomUUID().toString(), workoutKey(plan, i % 2), "${plan.name}: ${plan.days[i % 2].name}", time, time + 52 * 60_000,
                    sets.map { it.copy(done = true, kg = if (it.reps != null) weight else null) },
                ),
            )
        }
    }
}
