package app.gym.model

import kotlinx.serialization.Serializable

enum class Goal(val label: String, val about: String) {
    MUSCLE("Build muscle", "Moderate weights, more sets"),
    WEIGHT("Lose weight", "Full-body work with short rests"),
    STRENGTH("Get stronger", "Heavier weights, longer rests"),
}

enum class Level(val label: String, val about: String) {
    BEGINNER("New to it", "Less than 6 months of regular training"),
    INTERMEDIATE("Some experience", "You know the main exercises"),
}

enum class Place(val label: String, val about: String, val short: String) {
    HOME("At home with dumbbells", "A pair of dumbbells and a sturdy bench or chair", "Home, dumbbells"),
    BODY("At home without dumbbells", "Only your body weight, a sturdy chair and a step", "Home, body weight"),
    GYM("At a gym", "Barbells, machines and cables", "Gym"),
}

/** One exercise of a workout. It is measured in [reps], or in [seconds] if that is not 0. [added] marks the user's own pick. */
@Serializable
data class Item(val exercise: String, val sets: Int, val reps: Int = 0, val seconds: Int = 0, val rest: Int = 90, val added: Boolean = false)

data class Day(val name: String, val items: List<Item>)

/** How one week of a programme differs from the plain workouts. */
data class Week(val name: String, val sets: Int = 0, val reps: Int = 0)

data class Plan(
    val id: String,
    val name: String,
    val goal: Goal,
    val level: Level,
    val place: Place,
    val about: String,
    val days: List<Day>,
    val weeks: List<Week> = emptyList(),
) {
    /** Only the premium programmes change from week to week. */
    val premium get() = weeks.isNotEmpty()

    fun week(done: Int): Int = if (weeks.isEmpty()) 0 else done / days.size % weeks.size
}

fun Item.inWeek(week: Week?): Item = when {
    week == null -> this
    seconds > 0 -> copy(sets = (sets + week.sets).coerceAtLeast(1))
    else -> copy(sets = (sets + week.sets).coerceAtLeast(1), reps = (reps + week.reps).coerceAtLeast(1))
}

/** The free standard plan that fits the answers of the onboarding. */
fun suggest(plans: List<Plan>, goal: Goal, level: Level, place: Place): Plan =
    plans.first { !it.premium && it.goal == goal && it.level == level && it.place == place }
