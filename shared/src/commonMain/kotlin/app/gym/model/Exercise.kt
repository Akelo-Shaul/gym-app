package app.gym.model

import kotlinx.serialization.Serializable

enum class Equipment(val label: String) {
    BODYWEIGHT("Bodyweight"), DUMBBELL("Dumbbells"), BARBELL("Barbell"), MACHINE("Machine"), CABLE("Cable"), KETTLEBELL("Kettlebell"),
    BAND("Band"), SUSPENSION("Suspension trainer"), CARDIO("Cardio"), OTHER("Other"),
}

/** What a set of an exercise is measured in. */
enum class Log { WEIGHT, REPS, TIME, DISTANCE }

/** One entry of `exercises.json`, which tools/build_catalog.py writes. */
@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val equipment: Equipment,
    val log: Log,
    val muscles: List<Muscle>,
    val mistakes: List<Mistake>,
) {
    /** The hardest working muscle has a [share] of 1. */
    @Serializable
    data class Muscle(val name: String, val share: Float)

    @Serializable
    data class Mistake(val id: String, val label: String, val region: String)

    val mainMuscles get() = muscles.filter { it.share >= 0.6f }.ifEmpty { muscles }.take(3).joinToString { it.name }
}

/** Every word of [query] has to be in the name, so that "bench dumbbell" finds the dumbbell bench press. */
fun List<Exercise>.search(query: String, muscle: String?, equipment: Equipment?): List<Exercise> {
    val words = query.lowercase().split(' ', '-').filter { it.isNotEmpty() }
    return filter { e ->
        val name = e.name.lowercase()
        words.all { it in name } &&
            (equipment == null || e.equipment == equipment) &&
            (muscle == null || e.muscles.any { it.name == muscle && it.share >= 0.5f })
    }
}
