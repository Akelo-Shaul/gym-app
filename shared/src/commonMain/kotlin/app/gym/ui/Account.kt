package app.gym.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.gym.data.Cloud
import app.gym.data.CloudError
import app.gym.data.GoogleToken
import app.gym.data.Login
import app.gym.data.Store
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Signing in, and the backup of a signed-in user. The phone always has everything, so the app works the same without a connection.
 *
 * [writer] is the one of the [AppModel], [main] is the thread of the screens. A change is sent [pause] milliseconds after the last one.
 */
class Account(
    private val model: AppModel,
    private val store: Store,
    private val cloud: Cloud,
    private val writer: CoroutineDispatcher,
    main: CoroutineDispatcher,
    login: Login? = null,
    private val pause: Long = 3_000,
) {
    enum class State(val text: String) {
        RESTING("Everything is backed up."),
        WORKING("Backing up…"),
        OFFLINE("No connection. The backup continues when you are online again."),
        EXPIRED("Please sign in again. Until then, new workouts are only on this phone."),
        FAILED("The backup didn't work. The app will try again after your next change."),
    }

    // Its own scope, because a sign-in must finish even when its screen is closed.
    private val scope = CoroutineScope(SupervisorJob() + main)
    private val oneAtATime = Mutex()
    private var soon: Job? = null

    var login by mutableStateOf(login)
        private set
    var state by mutableStateOf(State.RESTING)
        private set

    init {
        model.onChange = ::syncSoon
    }

    fun syncSoon() {
        if (login == null) return
        soon?.cancel()
        soon = scope.launch {
            delay(pause)
            // Not part of the job that the next change cancels
            scope.launch { sync() }
        }
    }

    /** Null if it worked, otherwise what to tell the user. The same goes for signing in and deleting. */
    suspend fun sendCode(email: String): String? = attempt { cloud.sendCode(email) }

    suspend fun signIn(email: String, code: String): String? = signIn { cloud.signIn(email, code) }

    suspend fun signIn(google: GoogleToken): String? = signIn { cloud.signIn(google) }

    private suspend fun signIn(ask: suspend () -> Login): String? {
        var other: String? = null
        val problem = attempt {
            val new = ask()
            val old = login
            if (old != null && old.id != new.id) other = "This phone has the workouts of ${old.email}. Sign out of that account first."
            else {
                withContext(writer) {
                    if (old == null) store.queueEverything()
                    store.save(new)
                }
                login = new
                sync()
            }
        }
        return problem ?: other
    }

    /** Gets what is new from the other phones, then sends what is new here. */
    suspend fun sync() = oneAtATime.withLock {
        if (login == null) return@withLock
        state = State.WORKING
        state = try {
            do {
                val from = withContext(writer) { store.version() }
                val rows = asUser { cloud.pull(it, from) }
                if (withContext(writer) { store.merge(rows) }) model.reload()
            } while (rows.size == Cloud.PAGE)
            while (true) {
                val rows = withContext(writer) { store.unsent(100) }
                if (rows.isEmpty()) break
                asUser { cloud.push(it, rows) }
                withContext(writer) { store.sent(rows) }
            }
            State.RESTING
        } catch (stop: CancellationException) {
            throw stop
        } catch (no: CloudError) {
            if (no.status == 401) State.EXPIRED else State.FAILED
        } catch (_: Exception) {
            State.OFFLINE
        }
    }

    /** Takes the data off this phone. False if something is not in the backup yet, unless [anyway]. */
    suspend fun signOut(anyway: Boolean = false): Boolean = mine {
        if (!anyway) {
            sync()
            if (model.running != null || state != State.RESTING || withContext(writer) { store.unsent(1) }.isNotEmpty()) return@mine false
        }
        oneAtATime.withLock {
            // Without a connection the session on the server just runs out.
            attempt { login?.let { cloud.signOut(it) } }
            forget()
        }
        true
    }

    /** The account, the backup and everything on this phone. Nothing is deleted if the server can't be reached. */
    suspend fun delete(): String? = attempt {
        oneAtATime.withLock {
            asUser { cloud.deleteAccount(it) }
            forget()
        }
    }

    private fun forget() {
        login = null
        state = State.RESTING
        model.deleteEverything()
    }

    private suspend fun <T> asUser(ask: suspend (Login) -> T): T {
        val now = login!!.let { if (it.expires - model.now < 60_000) renew(it) else it }
        return try {
            ask(now)
        } catch (no: CloudError) {
            if (no.status != 401) throw no
            ask(renew(now))
        }
    }

    private suspend fun renew(old: Login): Login {
        val new = try {
            cloud.refresh(old)
        } catch (no: CloudError) {
            // The session is over, whichever way the server says it. Anything else may pass.
            throw if (no.status in setOf(400, 401, 403)) CloudError(401, no.code) else no
        }
        withContext(writer) { store.save(new) }
        login = new
        return new
    }

    private suspend fun <T> mine(block: suspend () -> T): T = scope.async { block() }.await()

    private suspend fun attempt(block: suspend () -> Unit): String? = mine {
        try {
            block()
            null
        } catch (stop: CancellationException) {
            throw stop
        } catch (no: CloudError) {
            when {
                no.code == "otp_expired" -> "That code is wrong or too old. Check it, or ask for a new one."
                no.code == "email_address_invalid" || no.code == "validation_failed" -> "That email address doesn't look right."
                no.status == 429 -> "Too many tries. Wait a few minutes, then try again."
                no.status == 401 -> "Please sign in again first."
                else -> "The server can't do this right now. Please try again later."
            }
        } catch (_: Exception) {
            "No connection. Check your internet and try again."
        }
    }
}
