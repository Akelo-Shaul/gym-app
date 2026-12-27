package app.gym.test3d

import kotlin.math.ceil

/** How smoothly a stretch of pictures was drawn. Times are in milliseconds. */
data class Smoothness(val perSecond: Float, val latePercent: Float, val slowest: Float, val frames: Int)

/**
 * Collects the time of every picture. The player asks for 60 pictures per second, one every 16.7 ms.
 * It has no Android in it, and [add] may be called from another thread than the rest.
 */
class FrameMeter {
    private var gaps = LongArray(4096)
    private var count = 0
    private var last = 0L

    @Synchronized
    fun reset() {
        count = 0
        last = 0
    }

    @Synchronized
    fun add(nanos: Long) {
        if (last != 0L) {
            if (count == gaps.size) gaps = gaps.copyOf(2 * count)
            gaps[count++] = nanos - last
        }
        last = nanos
    }

    /** Everything since [reset], or null if hardly anything was drawn. */
    @Synchronized
    fun read(): Smoothness? {
        if (count < 2) return null
        var total = 0L
        var late = 0
        var slowest = 0L
        for (i in 0 until count) {
            val gap = gaps[i]
            total += gap
            if (gap > LATE) late++
            if (gap > slowest) slowest = gap
        }
        if (total <= 0) return null
        return Smoothness(count * 1e9f / total, 100f * late / count, slowest / 1e6f, count)
    }

    private companion object {
        /** One and a half times 16.7 ms: the picture missed its turn on a screen with 60 pictures per second. */
        const val LATE = 25_000_000L
    }
}

enum class Verdict(val title: String, val meaning: String) {
    SMOOTH("Smooth", "Every exercise ran close to 60 pictures per second."),
    USABLE("Mostly smooth", "It is usable, but some movement may look slightly uneven."),
    POOR("Not smooth", "At least one exercise visibly stutters on this phone."),
}

/** Judges by the worst exercise, because one that stutters is enough to spoil a workout. */
fun judge(results: List<Smoothness>): Verdict = when {
    results.isNotEmpty() && results.all { it.perSecond >= 55 && it.latePercent <= 5 } -> Verdict.SMOOTH
    results.isNotEmpty() && results.all { it.perSecond >= 40 && it.latePercent <= 25 } -> Verdict.USABLE
    else -> Verdict.POOR
}

fun Float.rounded(): String = if (this > 0 && this < 1) "under 1" else ceil(this - 0.5f).toInt().toString()
