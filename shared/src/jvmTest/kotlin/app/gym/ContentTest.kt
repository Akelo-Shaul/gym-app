package app.gym

import app.gym.data.Catalog
import app.gym.data.PLANS
import app.gym.data.cues
import app.gym.data.fix
import app.gym.model.Equipment
import app.gym.model.Goal
import app.gym.model.Level
import app.gym.model.Log
import app.gym.model.Place
import app.gym.model.inWeek
import app.gym.model.search
import app.gym.model.suggest
import app.gym.resources.Res
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The plans, cues and pictures fit the catalog. */
class ContentTest {
    private val catalog = runBlocking { Catalog.load() }

    @Test
    fun everyAnswerLeadsToOneFreePlan() {
        for (goal in Goal.entries) for (level in Level.entries) for (place in Place.entries) {
            assertEquals(1, PLANS.count { !it.premium && it.goal == goal && it.level == level && it.place == place })
            suggest(PLANS, goal, level, place)
        }
        assertEquals(18, PLANS.count { !it.premium })
        for (goal in Goal.entries) for (place in Place.entries) assertEquals(1, PLANS.count { it.premium && it.goal == goal && it.place == place })
        assertEquals(PLANS.size, PLANS.map { it.id }.distinct().size)
    }

    @Test
    fun plansAskForWhatTheExerciseIsMeasuredIn() {
        for (plan in PLANS) for (day in plan.days) for (item in day.items) {
            val exercise = catalog[item.exercise]
            val timed = exercise.log == Log.TIME || exercise.log == Log.DISTANCE
            assertEquals(timed, item.seconds > 0, "${plan.name}: ${item.exercise}")
            assertTrue(cues(exercise).size > exercise.mistakes.size, "${item.exercise} has no setup")
            for (week in plan.weeks) assertTrue(item.inWeek(week).sets >= 1)
        }
    }

    @Test
    fun homePlansNeedOnlyDumbbells() {
        for (plan in PLANS.filter { it.place == Place.HOME }) for (item in plan.days.flatMap { it.items }) {
            assertTrue(catalog[item.exercise].equipment in setOf(Equipment.BODYWEIGHT, Equipment.DUMBBELL), "${plan.name}: ${item.exercise}")
        }
    }

    @Test
    fun plansWithoutDumbbellsNeedOnlyTheBody() {
        val needsMore = setOf("prone-y-t-raises", "assisted-pistol-squat", "inverted-row", "pull-ups", "chin-ups", "hanging-knee-raises", "parallel-bar-dips")
        for (plan in PLANS.filter { it.place == Place.BODY }) for (item in plan.days.flatMap { it.items }) {
            assertEquals(Equipment.BODYWEIGHT, catalog[item.exercise].equipment, "${plan.name}: ${item.exercise}")
            assertFalse(item.exercise in needsMore, "${plan.name}: ${item.exercise} needs a bar or a gym bench")
        }
    }

    @Test
    fun everyExerciseHasAPictureAndAFixForEachMistake() = runBlocking {
        assertEquals(680, catalog.all.size)
        for (exercise in catalog.all) {
            assertTrue(Res.readBytes("files/thumbs/${exercise.id}.webp").isNotEmpty())
            for (mistake in exercise.mistakes) assertTrue(fix(mistake) != null, mistake.label)
        }
    }

    @Test
    fun searchTakesWordsInAnyOrder() {
        assertTrue(catalog.all.search("bench dumbbell", null, null).any { it.id == "dumbbell-bench-press" })
        assertTrue(catalog.all.search("push-up", "Chest", Equipment.BODYWEIGHT).any { it.id == "push-up" })
        assertTrue(catalog.all.search("push-up", null, Equipment.BARBELL).isEmpty())
    }
}
