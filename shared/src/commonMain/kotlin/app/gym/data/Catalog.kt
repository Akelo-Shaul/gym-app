package app.gym.data

import app.gym.model.Exercise
import app.gym.resources.Res
import kotlinx.serialization.json.Json

/** All exercises, in the order of the library. */
class Catalog(val all: List<Exercise>) {
    private val byId = all.associateBy { it.id }
    val muscles = all.flatMap { e -> e.muscles.map { it.name } }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }

    operator fun get(id: String): Exercise = byId.getValue(id)

    companion object {
        suspend fun load() = Catalog(Json.decodeFromString<List<Exercise>>(Res.readBytes("files/exercises.json").decodeToString()))
    }
}
