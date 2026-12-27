package app.gym.model

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

private const val POUNDS = 2.2046226218
private const val METERS_PER_MILE = 1609.344

/** Logs are kept in kilograms, metres and seconds. Only the screen shows other units, so changing them converts old logs too. */
class Units(private val pounds: Boolean) {
    val weight = if (pounds) "lb" else "kg"
    val distance = if (pounds) "mi" else "km"

    fun showWeight(kg: Double) = plain(if (pounds) kg * POUNDS else kg, 1)
    fun readWeight(text: String) = number(text)?.let { if (pounds) it / POUNDS else it }

    fun showDistance(meters: Double) = plain(meters / perDistance, 2)
    fun readDistance(text: String) = number(text)?.let { it * perDistance }

    private val perDistance = if (pounds) METERS_PER_MILE else 1000.0
}

fun showMinutes(seconds: Int) = plain(seconds / 60.0, 2)
fun readMinutes(text: String) = number(text)?.let { (it * 60).roundToLong().toInt() }

/** Accepts a comma too, because many keyboards only offer that. */
private fun number(text: String) = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..100_000.0 }

/** 42.5, but 40 instead of 40.0. */
fun plain(value: Double, digits: Int): String {
    val factor = 10.0.pow(digits).toLong()
    val whole = (abs(value) * factor).roundToLong()
    val rest = (whole % factor).toString().padStart(digits, '0').trimEnd('0')
    return (if (value < 0 && whole > 0) "-" else "") + whole / factor + if (rest.isEmpty()) "" else ".$rest"
}

/** 1:05 */
fun clock(seconds: Int) = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

fun duration(ms: Long): String {
    val minutes = (ms / 60_000).coerceAtLeast(1)
    return if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"
}

/** What an item asks for: "3 × 10" or "3 × 30 s". */
fun Item.target() = "$sets × " + if (seconds == 0) "$reps" else if (seconds >= 120) "${showMinutes(seconds)} min" else "$seconds s"

/** What a set was: "40 kg × 10". */
fun SetLog.result(units: Units): String {
    val weight = kg?.takeIf { it > 0 }?.let { "${units.showWeight(it)} ${units.weight}" }
    val count = reps?.toString()
    val time = seconds?.let { if (it >= 120) "${showMinutes(it)} min" else "$it s" }
    val far = meters?.takeIf { it > 0 }?.let { "${units.showDistance(it)} ${units.distance}" }
    return when {
        weight != null && count != null -> "$weight × $count"
        count != null -> "$count reps"
        else -> listOfNotNull(weight, far, time).joinToString(" in ")
    }
}
