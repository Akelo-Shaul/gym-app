package app.gym.model

import kotlinx.serialization.Serializable

@Serializable
data class Settings(
    val goal: Goal? = null,
    val level: Level? = null,
    val place: Place? = null,
    val planId: String? = null,
    val pounds: Boolean = false,
    val female: Boolean = false,
    /** Which added exercises stay open after a subscription ends. Empty until the user chooses. */
    val openPicks: List<String> = emptyList(),
    val wasPremium: Boolean = false,
    /** Stands in for a subscription until Google Play is connected. */
    val testPremium: Boolean = false,
)

/** A workout the user built. */
data class Custom(val id: String, val name: String, val items: List<Item>)

/** One set. [place] is the position of its exercise in the workout, because the same exercise can come twice. */
data class SetLog(
    val id: String,
    val exercise: String,
    val place: Int,
    val index: Int,
    val rest: Int,
    val kg: Double? = null,
    val reps: Int? = null,
    val seconds: Int? = null,
    val meters: Double? = null,
    val done: Boolean = false,
)

/** One time in the gym. [workout] is the id of a [Custom], or a [workoutKey] of a plan. Times are in milliseconds. */
data class Session(val id: String, val workout: String, val title: String, val started: Long, val finished: Long?, val sets: List<SetLog>) {
    val groups: List<List<SetLog>> get() = sets.groupBy { it.place }.toList().sortedBy { it.first }.map { (_, sets) -> sets.sortedBy { it.index } }
}

fun workoutKey(plan: Plan, day: Int) = "${plan.id}/$day"

const val FREE_PICKS = 3
const val FREE_HISTORY_DAYS = 30
private const val DAY_MS = 86_400_000L

/** The exercises the user added to plans. One that is in two workouts counts once. */
fun picks(edits: Map<String, List<Item>>): List<String> = edits.values.flatten().filter { it.added }.map { it.exercise }.distinct()

/** The added exercises that a free account can still use: the chosen ones first, then the oldest, up to [FREE_PICKS]. */
fun openPicks(picks: List<String>, chosen: List<String>, premium: Boolean): List<String> =
    if (premium) picks else (chosen.filter { it in picks } + picks).distinct().take(FREE_PICKS)

fun mayAdd(exercise: String, picks: List<String>, premium: Boolean) = premium || exercise in picks || picks.size < FREE_PICKS

/** What a user can see of the past. Someone who once paid keeps all of it. */
fun visibleHistory(finished: List<Session>, now: Long, unlimited: Boolean): List<Session> =
    if (unlimited) finished else finished.filter { it.started >= now - FREE_HISTORY_DAYS * DAY_MS }

fun lastSets(exercise: String, finished: List<Session>): List<SetLog> =
    finished.filter { s -> s.sets.any { it.exercise == exercise } }.maxByOrNull { it.started }
        ?.groups?.first { it.first().exercise == exercise }.orEmpty()

/**
 * The sets of a new session, filled in with the numbers of the last one.
 * With [followPlan] the repetitions come from the plan, because a programme changes them every week.
 */
fun plannedSets(items: List<Item>, finished: List<Session>, followPlan: Boolean, newId: () -> String): List<SetLog> =
    items.flatMapIndexed { place, item ->
        val last = lastSets(item.exercise, finished)
        List(item.sets) { i ->
            val before = last.getOrNull(i) ?: last.lastOrNull()
            SetLog(
                id = newId(), exercise = item.exercise, place = place, index = i, rest = item.rest,
                kg = before?.kg,
                reps = if (item.seconds > 0) null else before?.reps?.takeUnless { followPlan } ?: item.reps,
                seconds = if (item.seconds == 0) null else before?.seconds?.takeUnless { followPlan } ?: item.seconds,
                meters = before?.meters,
            )
        }
    }

/** The day of a plan that comes after the last one done. */
fun nextDay(plan: Plan, finished: List<Session>): Int {
    val last = finished.filter { it.workout.startsWith("${plan.id}/") }.maxByOrNull { it.started } ?: return 0
    return (last.workout.substringAfterLast('/').toInt() + 1) % plan.days.size
}

data class Point(val time: Long, val value: Double, val set: SetLog)

/** The best set of every session: the heaviest, or the most repetitions, the longest or the furthest. */
fun progress(exercise: Exercise, finished: List<Session>): List<Point> = finished.sortedBy { it.started }.mapNotNull { session ->
    session.sets.filter { it.exercise == exercise.id && it.done }.mapNotNull { set ->
        val value = when (exercise.log) {
            Log.WEIGHT -> set.kg
            Log.REPS -> set.reps?.toDouble()
            Log.TIME -> set.seconds?.toDouble()
            Log.DISTANCE -> set.meters
        }
        value?.takeIf { it > 0 }?.let { Point(session.started, it, set) }
    }.maxWithOrNull(compareBy<Point> { it.value }.thenBy { it.set.reps ?: 0 })
}
