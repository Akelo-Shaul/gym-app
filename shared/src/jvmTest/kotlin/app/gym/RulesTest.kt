package app.gym

import app.gym.data.Catalog
import app.gym.data.PLANS
import app.gym.data.Store
import app.gym.model.FREE_PICKS
import app.gym.model.Item
import app.gym.model.Settings
import app.gym.model.Units
import app.gym.model.clock
import app.gym.model.plain
import app.gym.model.progress
import app.gym.model.readMinutes
import app.gym.model.result
import app.gym.model.showMinutes
import app.gym.ui.AppModel
import app.gym.ui.ticks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The rules of the free and the paid app, on a real database. */
class RulesTest {
    private class Hands(var time: Instant = Instant.fromEpochMilliseconds(1_800_000_000_000)) : Clock {
        override fun now() = time
    }

    private val file = File.createTempFile("gym", ".db")
    private val clock = Hands()
    private val catalog = runBlocking { Catalog.load() }
    private var store = Store(file.path)
    private var model = open()

    private fun open() = AppModel(store, store.load(), catalog, Dispatchers.Unconfined, clock = clock)

    /** What a crash or an empty battery does: nothing is closed, the file is all that is left. */
    private fun restart() {
        store = Store(file.path)
        model = open()
    }

    @AfterTest
    fun clean() {
        file.delete()
    }

    private val basics = PLANS.first { it.id == "strength-gym-1" }
    private val programme = PLANS.first { it.id == "strength-gym-pro" }

    private fun train(day: Int = 0, kg: Double = 60.0) {
        model.start(model.workout(basics, day))
        for (set in model.running!!.sets) model.tick(model.running!!, set.copy(kg = kg))
        clock.time += 1.hours
        assertNotNull(model.finish(model.running!!))
    }

    @Test
    fun everySetIsOnTheDiskAtOnce() {
        model.change { copy(planId = basics.id) }
        model.start(model.workout(basics, 0))
        val first = model.running!!.sets.first()
        model.tick(model.running!!, first.copy(kg = 42.5, reps = 6))
        restart()
        assertEquals(basics, model.plan)
        val kept = model.running!!.sets.first()
        assertEquals(first.copy(kg = 42.5, reps = 6, done = true), kept)
        assertEquals(12, model.running!!.sets.size)
    }

    @Test
    fun theLastNumbersAreFilledIn() {
        train(kg = 62.5)
        model.start(model.workout(basics, 0))
        assertTrue(model.running!!.sets.filter { it.exercise == "barbell-squat" }.all { it.kg == 62.5 && it.reps == 5 && !it.done })
        // Nothing done, so nothing is kept.
        assertNull(model.finish(model.running!!))
        assertEquals(1, model.finished.size)
    }

    @Test
    fun onlyTickedSetsAreKeptAndTheNextDayFollows() {
        model.change { copy(planId = basics.id) }
        assertEquals("Workout A", model.nextWorkout(basics).name)
        model.start(model.workout(basics, 0))
        model.tick(model.running!!, model.running!!.sets.first())
        model.finish(model.running!!)
        restart()
        assertEquals(1, model.finished.single().sets.size)
        assertEquals("Workout B", model.nextWorkout(basics).name)
    }

    @Test
    fun threeAddedExercisesAreFree() {
        fun add(id: String, day: Int = 0) = model.add(model.workout(basics, day), id)
        assertTrue(add("dumbbell-curl"))
        assertTrue(add("push-up"))
        // The same one in another workout, and one that is in the plan anyway, don't count.
        assertTrue(add("push-up", day = 1))
        assertTrue(add("barbell-deadlift"))
        assertTrue(add("lat-pulldown"))
        assertEquals(2, model.picks.size)
        assertTrue(add("cable-rope-pushdown"))
        assertFalse(add("dumbbell-lateral-raise"))
        assertEquals(FREE_PICKS, model.picks.size)

        // Swapping is free.
        val workout = model.workout(basics, 0)
        model.setItems(workout, workout.items.filter { it.exercise != "dumbbell-curl" })
        assertTrue(add("dumbbell-lateral-raise"))
        restart()
        assertEquals(setOf("push-up", "cable-rope-pushdown", "dumbbell-lateral-raise"), model.picks.toSet())
    }

    @Test
    fun theEndOfASubscriptionLocksButDeletesNothing() {
        model.setTestPremium(true)
        val more = listOf("dumbbell-curl", "push-up", "cable-rope-pushdown", "dumbbell-lateral-raise", "pull-ups")
        for (id in more) assertTrue(model.add(model.workout(basics, 0), id))
        val own = model.createWorkout("Mine", listOf(Item("push-up", 3, 10)))
        train()
        clock.time += 90.days
        assertEquals(5, model.openPicks.size)

        model.setTestPremium(false)
        restart()
        assertEquals(more, model.picks)
        assertEquals(more.take(3), model.openPicks)
        model.change { copy(openPicks = listOf("pull-ups", "push-up")) }
        assertEquals(listOf("pull-ups", "push-up", "dumbbell-curl"), model.openPicks)
        assertFalse(model.mayStart(model.workout(own.id)!!))
        assertFalse(model.mayStart(model.workout(programme, 0)))
        assertEquals(1, model.history.size, "someone who paid keeps seeing old logs")

        model.start(model.workout(basics, 0))
        assertEquals(7, model.running!!.groups.size, "4 of the plan and 3 open ones")

        model.setTestPremium(true)
        assertEquals(5, model.openPicks.size)
        assertTrue(model.mayStart(model.workout(own.id)!!))
    }

    @Test
    fun aFreeAccountSeesThirtyDays() {
        train()
        clock.time += 40.days
        train()
        assertEquals(2, model.finished.size)
        assertEquals(1, model.history.size)
    }

    @Test
    fun aProgrammeChangesFromWeekToWeek() {
        model.setTestPremium(true)
        assertEquals("Higher reps", model.nextWorkout(programme).week!!.name)
        repeat(2 * programme.days.size) {
            model.start(model.nextWorkout(programme))
            model.tick(model.running!!, model.running!!.sets.first())
            clock.time += 1.hours
            model.finish(model.running!!)
        }
        // Two weeks can look the same, but they are still counted.
        assertEquals(2, model.nextWorkout(programme).weekIndex)
        val third = model.nextWorkout(programme)
        assertEquals("Medium reps", third.week!!.name)
        model.start(third)
        assertEquals(6, model.running!!.sets.first().reps, "the plan's 5 and 1 more, not last week's 8")
    }

    @Test
    fun aTimedSetTicksItselfAndItsRestBegins() {
        model.start(model.workout(basics, 0))
        val plank = model.running!!.sets.first { it.seconds != null }
        model.startTimer(plank)
        assertEquals(30, model.countdown!!.seconds)
        model.countdownOver()
        assertTrue(model.running!!.sets.first { it.id == plank.id }.done)
        assertEquals(60, model.countdown!!.seconds)
        assertNull(model.countdown!!.set)
    }

    @Test
    fun aPastWorkoutCanBeCorrected() {
        train()
        val session = model.finished.single()
        model.updateSet(session, session.sets.first().copy(kg = 100.0))
        model.addSet(model.finished.single(), 0)
        restart()
        assertEquals(session.sets.size + 1, model.finished.single().sets.size)
        assertEquals(100.0, progress(catalog["barbell-squat"], model.finished).single().value)
        model.deleteSession(model.finished.single())
        restart()
        assertTrue(model.finished.isEmpty())
    }

    @Test
    fun deletingEverythingLeavesNothing() {
        model.change { copy(planId = basics.id) }
        model.add(model.workout(basics, 0), "push-up")
        train()
        model.deleteEverything()
        restart()
        assertNull(model.plan)
        assertTrue(model.finished.isEmpty() && model.picks.isEmpty())
    }

    @Test
    fun unitsConvertOldLogs() {
        val pounds = Units(pounds = true)
        val kg = pounds.readWeight("135")!!
        assertEquals("135", pounds.showWeight(kg))
        assertEquals("61.2", Units(pounds = false).showWeight(kg))
        assertEquals(42.5, Units(pounds = false).readWeight("42,5"))
        assertNull(pounds.readWeight(""))
        assertEquals("0.5", showMinutes(30))
        assertEquals(90, readMinutes("1.5"))
        assertEquals("1:05", clock(65))
        assertEquals("40", plain(40.0, 1))
        assertEquals("0.05", plain(0.05, 2))
        model.start(model.workout(basics, 0))
        assertEquals("60 kg × 5", model.running!!.sets.first().copy(kg = 60.0).result(Units(false)))
    }

    @Test
    fun theFirstSettingsOnlyCountOnce() {
        val american = AppModel(store, store.load(), catalog, Dispatchers.Unconfined, Settings(pounds = true), clock)
        assertTrue(american.settings.pounds)
        american.change { copy(pounds = false) }
        assertFalse(AppModel(store, store.load(), catalog, Dispatchers.Unconfined, Settings(pounds = true), clock).settings.pounds)
    }

    @Test
    fun chartsHaveRoundNumbersAroundTheValues() {
        for ((low, high) in listOf(60.0 to 72.5, 5.0 to 5.0, 0.4 to 0.7, 100.0 to 1000.0)) {
            val ticks = ticks(low, high)
            assertTrue(ticks.first() <= low && ticks.last() >= high && ticks.size in 2..6, "$low to $high: $ticks")
        }
    }
}
