package app.gym.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.gym.data.Catalog
import app.gym.data.PLANS
import app.gym.data.Saved
import app.gym.data.Store
import app.gym.model.Custom
import app.gym.model.Item
import app.gym.model.Log
import app.gym.model.Plan
import app.gym.model.Session
import app.gym.model.SetLog
import app.gym.model.Settings
import app.gym.model.Units
import app.gym.model.Week
import app.gym.model.inWeek
import app.gym.model.mayAdd
import app.gym.model.nextDay
import app.gym.model.openPlaces
import app.gym.model.plannedSets
import app.gym.model.visibleHistory
import app.gym.model.workoutKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** One workout that can be started: a day of a plan with the user's changes, or one the user built. */
data class Workout(val key: String, val name: String, val items: List<Item>, val plan: Plan? = null, val weekIndex: Int = 0) {
    /** Null if the plan is the same every week. */
    val week: Week? get() = plan?.weeks?.getOrNull(weekIndex)
    val premium get() = plan == null || plan.premium
}

/** A countdown on the workout screen: the rest between sets, or a timed set if [set] is given. */
data class Countdown(val ends: Long, val seconds: Int, val set: SetLog? = null)

/**
 * The state behind the screens. It is changed on the main thread, and every change goes to the [store] at once.
 * [writer] must run one task at a time and in order.
 */
class AppModel(
    private val store: Store,
    saved: Saved,
    val catalog: Catalog,
    private val writer: CoroutineDispatcher,
    first: Settings = Settings(),
    private val clock: Clock = Clock.System,
) {
    private val scope = CoroutineScope(SupervisorJob() + writer)

    var settings by mutableStateOf(saved.settings ?: first)
        private set
    /** The user's changes to workouts of plans, oldest first. */
    private var edits by mutableStateOf(saved.edits)
    val customs = mutableStateListOf<Custom>().apply { addAll(saved.customs) }
    private val sessions = mutableStateListOf<Session>().apply { addAll(saved.sessions) }
    var countdown by mutableStateOf<Countdown?>(null)
        private set

    val now get() = clock.now().toEpochMilliseconds()
    val units get() = Units(settings.pounds)
    val plan: Plan? get() = PLANS.find { it.id == settings.planId }

    /** Null in an app without a shop, where a switch in the settings stands in for it. */
    var paid by mutableStateOf<Paid?>(null)
        private set

    /** Nothing else decides what is paid for. */
    val premium get() = paid?.let { it == Paid.YES } ?: settings.testPremium

    /** Oldest first. */
    val finished: List<Session> get() = sessions.filter { it.finished != null }
    val running: Session? get() = sessions.lastOrNull { it.finished == null }
    val history: List<Session> get() = visibleHistory(finished, now, premium || settings.wasPremium).sortedByDescending { it.started }

    /** Called after every change of what is saved. */
    var onChange: () -> Unit = {}
    private var changes = 0

    private fun write(what: Store.() -> Unit) {
        changes++
        scope.launch { store.what() }
        onChange()
    }

    /** Shows what the backup wrote into the [store]. */
    suspend fun reload() {
        // Loads again if the user changed something meanwhile, because that isn't in what was loaded.
        var saved: Saved
        do {
            val before = changes
            saved = withContext(writer) { store.load() }
        } while (before != changes)
        settings = saved.settings ?: settings
        edits = saved.edits
        customs.clear()
        customs += saved.customs
        sessions.clear()
        sessions += saved.sessions
    }

    fun change(what: Settings.() -> Settings) {
        settings = settings.what()
        val new = settings
        write { save(new) }
    }

    fun paid(now: Paid) {
        paid = now
        if (now == Paid.YES && !settings.wasPremium) change { copy(wasPremium = true) }
    }

    fun setTestPremium(on: Boolean) = change { copy(testPremium = on, wasPremium = wasPremium || on) }

    // Workouts

    fun mayUse(plan: Plan) = premium || !plan.premium

    fun workout(plan: Plan, day: Int): Workout {
        val key = workoutKey(plan, day)
        return Workout(key, plan.days[day].name, edits[key] ?: plan.days[day].items, plan, week(plan))
    }

    /** Null if a workout the user built was deleted. */
    fun workout(key: String): Workout? {
        customs.find { it.id == key }?.let { return Workout(key, it.name, it.items) }
        val plan = PLANS.find { it.id == key.substringBefore('/') } ?: return null
        return workout(plan, key.substringAfter('/').toInt())
    }

    private fun week(plan: Plan) = plan.week(finished.count { it.workout.startsWith("${plan.id}/") })

    fun nextWorkout(plan: Plan) = workout(plan, nextDay(plan, finished))

    fun isEdited(workout: Workout) = workout.key in edits

    fun setItems(workout: Workout, items: List<Item>) {
        if (workout.plan == null) {
            val i = customs.indexOfFirst { it.id == workout.key }
            if (i >= 0) customs[i] = customs[i].copy(items = items)
        } else {
            edits = edits + (workout.key to items)
        }
        write { saveWorkout(workout.key, if (workout.plan == null) workout.name else null, items) }
    }

    fun resetWorkout(workout: Workout) {
        edits = edits - workout.key
        write { deleteWorkout(workout.key) }
    }

    fun createWorkout(name: String, items: List<Item> = emptyList()): Custom {
        val new = Custom(newId(), name, items)
        customs += new
        write { saveWorkout(new.id, new.name, new.items) }
        return new
    }

    fun renameWorkout(id: String, name: String) {
        val i = customs.indexOfFirst { it.id == id }
        customs[i] = customs[i].copy(name = name)
        val new = customs[i]
        write { saveWorkout(new.id, new.name, new.items) }
    }

    fun deleteCustom(id: String) {
        customs.removeAll { it.id == id }
        write { deleteWorkout(id) }
    }

    // The free exercises of each workout

    /** A workout that needs a subscription as a whole has no locked places of its own. */
    private fun openPlaces(workout: Workout) = openPlaces(workout.items, premium || workout.premium)

    fun isLocked(workout: Workout, place: Int) = place !in openPlaces(workout)

    fun locked(workout: Workout): Int = workout.items.size - openPlaces(workout).size

    /** False if one more exercise needs a subscription. */
    fun mayAdd(workout: Workout) = mayAdd(Item("", 1), workout.items, premium)

    /** Adds an exercise at the end, or puts it in the [place] of another one. False if this needs a subscription. */
    fun add(workout: Workout, exercise: String, place: Int? = null): Boolean {
        val own = workout.plan != null && workout.plan.days.none { day -> day.items.any { it.exercise == exercise } }
        val item = when (catalog[exercise].log) {
            Log.TIME -> Item(exercise, 3, seconds = 30, rest = 60, added = own)
            Log.DISTANCE -> Item(exercise, 1, seconds = 600, rest = 60, added = own)
            else -> Item(exercise, 3, reps = 10, rest = 90, added = own)
        }
        if (place != null && place in workout.items.indices) {
            setItems(workout, workout.items.toMutableList().also { it[place] = item })
            return true
        }
        if (!mayAdd(item, workout.items, premium)) return false
        setItems(workout, workout.items + item)
        return true
    }

    // Training

    fun mayStart(workout: Workout) = (premium || !workout.premium) && playable(workout).isNotEmpty()

    private fun playable(workout: Workout) = openPlaces(workout).map { workout.items[it] }

    fun start(workout: Workout) {
        if (running != null || !mayStart(workout)) return
        val items = playable(workout).map { it.inWeek(workout.week) }
        val title = workout.plan?.let { "${it.name}: ${workout.name}" } ?: workout.name
        val new = Session(newId(), workout.key, title, now, null, plannedSets(items, finished, followPlan = workout.week != null, ::newId))
        sessions += new
        write { saveSession(new) }
    }

    fun updateSet(session: Session, set: SetLog) {
        replace(session.id) { old -> old.copy(sets = old.sets.map { if (it.id == set.id) set else it }) }
        write { saveSet(session.id, set) }
    }

    fun tick(session: Session, set: SetLog) {
        updateSet(session, set.copy(done = !set.done))
        if (session.finished != null) return
        val more = sessions.first { it.id == session.id }.sets.any { !it.done }
        countdown = if (!set.done && more) Countdown(now + set.rest * 1000L, set.rest) else null
    }

    fun addSet(session: Session, place: Int) {
        val last = session.sets.filter { it.place == place }.maxBy { it.index }
        rewrite(session) { it.copy(sets = it.sets + last.copy(id = newId(), index = last.index + 1, done = session.finished != null)) }
    }

    /** Without its last set a session is gone too. */
    fun removeSet(session: Session, set: SetLog) {
        if (session.sets.size == 1) deleteSession(session) else rewrite(session) { old -> old.copy(sets = old.sets.filter { it.id != set.id }) }
    }

    private fun rewrite(session: Session, change: (Session) -> Session) {
        val new = replace(session.id, change)
        write { saveSession(new) }
    }

    private fun replace(id: String, change: (Session) -> Session): Session {
        val i = sessions.indexOfFirst { it.id == id }
        sessions[i] = change(sessions[i])
        return sessions[i]
    }

    /** Keeps only the sets that were done. With none, there is nothing to remember and the result is null. */
    fun finish(session: Session): Session? {
        countdown = null
        val done = session.sets.filter { it.done }
        if (done.isEmpty()) {
            deleteSession(session)
            return null
        }
        rewrite(session) { it.copy(finished = now, sets = done) }
        return sessions.first { it.id == session.id }
    }

    fun session(id: String): Session? = sessions.find { it.id == id }

    fun deleteSession(session: Session) {
        if (session.finished == null) countdown = null
        sessions.removeAll { it.id == session.id }
        write { deleteSession(session.id) }
    }

    fun startTimer(set: SetLog) {
        val seconds = set.seconds ?: return
        countdown = Countdown(now + seconds * 1000L, seconds, set)
    }

    fun extendRest(seconds: Int) {
        countdown = countdown?.let { it.copy(ends = it.ends + seconds * 1000L, seconds = it.seconds + seconds) }
    }

    fun stopTimer() {
        countdown = null
    }

    /** A timed set ticks itself off, and its rest begins. */
    fun countdownOver() {
        val set = countdown?.set
        countdown = null
        val session = running ?: return
        session.sets.find { it.id == set?.id && !it.done }?.let { tick(session, it) }
    }

    fun deleteEverything() {
        countdown = null
        sessions.clear()
        customs.clear()
        edits = emptyMap()
        settings = Settings(pounds = settings.pounds)
        write { deleteEverything() }
    }

    private fun newId() = Uuid.random().toString()
}
