package app.gym.test3d

import android.content.Context
import android.os.Build
import android.os.PowerManager
import kotlin.math.roundToInt

/** One finished exercise of the speed test. */
data class Result(val name: String, val loadMs: Long, val smoothness: Smoothness)

class Report(val results: List<Result>, val phone: String) {
    val verdict = judge(results.map { it.smoothness })

    /** What the share button sends. */
    val text = buildString {
        appendLine("Gym 3D test: ${verdict.title}")
        appendLine(phone)
        appendLine()
        for (r in results) appendLine("${r.name}: ${r.line}")
    }.trim()
}

val Result.line
    get() = "${smoothness.perSecond.rounded()} fps, ${smoothness.latePercent.rounded()}% late, " +
        "longest pause ${smoothness.slowest.rounded()} ms, loaded in $loadMs ms"

fun describePhone(context: Context): String {
    val display = context.display
    val power = context.getSystemService(PowerManager::class.java)
    val heat = when (power.currentThermalStatus) {
        PowerManager.THERMAL_STATUS_NONE -> "not hot"
        PowerManager.THERMAL_STATUS_LIGHT, PowerManager.THERMAL_STATUS_MODERATE -> "warm"
        else -> "hot, slowed down by Android"
    }
    val metrics = context.resources.displayMetrics
    return listOf(
        "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, ${Build.SOC_MODEL}",
        "Screen ${metrics.widthPixels} × ${metrics.heightPixels}, ${display.refreshRate.roundToInt()} Hz",
        "Battery saver ${if (power.isPowerSaveMode) "on" else "off"}, phone $heat",
    ).joinToString("\n")
}
