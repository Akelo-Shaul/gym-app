package app.gym.test3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrameMeterTest {
    private fun measure(gapsMs: List<Double>) = FrameMeter().apply {
        var now = 1_000_000_000L
        add(now)
        for (gap in gapsMs) {
            now += (gap * 1e6).toLong()
            add(now)
        }
    }.read()

    @Test
    fun steadyPicturesAreSmooth() {
        val result = measure(List(6000) { 16.667 })!!
        assertEquals(60f, result.perSecond, 0.1f)
        assertEquals(0f, result.latePercent, 0f)
        assertEquals(6000, result.frames)
        assertEquals(Verdict.SMOOTH, judge(listOf(result)))
    }

    @Test
    fun countsLatePictures() {
        val result = measure(List(90) { 16.667 } + List(10) { 33.333 })!!
        assertEquals(10f, result.latePercent, 0.01f)
        assertEquals(33.3f, result.slowest, 0.1f)
        assertEquals(Verdict.USABLE, judge(listOf(result)))
    }

    @Test
    fun theWorstExerciseDecides() {
        val good = measure(List(100) { 16.667 })!!
        val bad = measure(List(100) { 50.0 })!!
        assertEquals(Verdict.POOR, judge(listOf(good, bad)))
        assertEquals(Verdict.POOR, judge(emptyList()))
    }

    @Test
    fun startsAgainAfterReset() {
        val meter = FrameMeter()
        meter.add(1)
        meter.add(2)
        meter.reset()
        meter.add(1_000_000_000_000)
        assertNull(meter.read())
    }
}
