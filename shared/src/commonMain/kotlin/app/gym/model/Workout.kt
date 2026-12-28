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
    val wasPremium: Boolean = false,
    /** Whether crash reports and counts may be sent. Null until the user has answered. */
    val reports: Boolean? = null,
    /** Stands in for a subscription until Google Play is connected. */
    val testPremium: Boolean = false,
)

/** A workout the user built. */
data class Custom(val id: String, val name: String, val items: List<Item>)

/** One set. [place] is the position of its exercise in the workout, because the same exercise can come twice. */
@Serializable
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

/** How many exercises of each workout a free account can use. */
const val FREE_EXERCISES = 3
const val FREE_HISTORY_DAYS = 30
private const val DAY_MS = 86_400_000L

/**
 * The places of a workout that can be trained: the first [FREE_EXERCISES] on a free account.
 * This is the whole rule. The screens and [mayAdd] follow whatever it returns.
 */
fun openPlaces(items: List<Item>, premium: Boolean): List<Int> = if (premium) items.indices.toList() else items.indices.take(FREE_EXERCISES)

fun mayAdd(item: Item, items: List<Item>, premium: Boolean) = items.size in openPlaces(items + item, premium)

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
