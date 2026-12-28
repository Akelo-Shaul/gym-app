package app.gym.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gym.model.FREE_HISTORY_DAYS
import app.gym.model.Log
import app.gym.model.Point
import app.gym.model.Session
import app.gym.model.duration
import app.gym.model.plain
import app.gym.model.progress
import app.gym.model.result
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.time.Instant

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

private fun date(time: Long): String {
    val day = Instant.fromEpochMilliseconds(time).toLocalDateTime(TimeZone.currentSystemDefault()).date
    return "${day.day} ${MONTHS[day.month.ordinal]}"
}

@Composable
fun HistoryScreen() {
    val account = LocalUi.current.account
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    val history = model.history
    var byExercise by rememberSaveable { mutableStateOf(false) }
    ScrollPage("Progress") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Workouts", !byExercise) { byExercise = false }
            Pill("By exercise", byExercise) { byExercise = true }
        }
        if (model.finished.isEmpty()) {
            Body(if (byExercise) "Finish a workout to see how each exercise develops." else "Your finished workouts will be listed here.")
            BigButton("Go to my next workout") { nav.home() }
        } else if (byExercise) {
            val ids = model.finished.asReversed().flatMap { s -> s.sets.map { it.exercise } }.distinct()
            for (id in ids) {
                val exercise = model.catalog[id]
                val times = model.finished.count { s -> s.sets.any { it.exercise == id } }
                ExerciseRow(exercise, if (times == 1) "1 workout" else "$times workouts", onClick = {
                    nav.open(if (model.premium) Screen.ExerciseProgress(id) else Screen.Paywall(Why.CHARTS))
                }) { Icon(if (model.premium) Icons.Next else Icons.Lock, if (model.premium) null else "Needs Premium", tint = Quiet) }
            }
        } else {
            for (session in history) Card(onClick = { nav.open(Screen.SessionDetail(session.id)) }) {
                Body(date(session.started), size = 15)
                Heading(session.title)
                Body(facts(session), size = 15)
            }
            val hidden = model.finished.size - history.size
            if (hidden > 0) Card(color = Tile) {
                Body(if (hidden == 1) "1 older workout is kept but hidden." else "$hidden older workouts are kept but hidden.", color = Ink)
                Body("A free account shows the last $FREE_HISTORY_DAYS days.", size = 15)
                QuietButton("See everything with Premium") { nav.open(Screen.Paywall(Why.HISTORY)) }
            }
            if (account.login == null) {
                Body("Your workouts are only on this phone. If you lose it or remove the app, they are gone.", size = 14)
                QuietButton("Back up my workouts") { nav.open(Screen.SignIn) }
            }
        }
    }
}

private fun facts(session: Session): String {
    val exercises = session.groups.size
    return listOf(
        if (exercises == 1) "1 exercise" else "$exercises exercises",
        if (session.sets.size == 1) "1 set" else "${session.sets.size} sets",
        duration((session.finished ?: session.started) - session.started),
    ).joinToString(" · ")
}

/** A finished workout, right after it or later. */
@Composable
fun SessionScreen(id: String, justDone: Boolean) {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    val account = LocalUi.current.account
    val session = model.session(id) ?: return
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (deleting) SureDialog("Delete this workout?", "Its sets are removed from your progress too.", "Delete", { deleting = false }) {
        nav.back()
        model.deleteSession(session)
    }
    ScrollPage(if (justDone) "Well done" else session.title, nav::back, { TextButton({ editing = !editing }) { Text(if (editing) "Done" else "Edit", fontSize = 16.sp) } }) {
        Body(listOfNotNull(session.title.takeIf { justDone }, date(session.started), facts(session)).joinToString(" · "))
        if (justDone && !editing) {
            val volume = session.sets.sumOf { (it.kg ?: 0.0) * (it.reps ?: 0) }
            if (volume > 0) Card {
                Body("You lifted in total")
                Title("${model.units.showWeight(volume)} ${model.units.weight}", size = 44)
            }
            if (account.login == null && model.finished.size == 1) Card(color = GoodTint) {
                Heading("Keep this workout safe")
                Body("It is only on this phone so far. Sign in to back it up.", color = Ink)
                QuietButton("Back up my workouts") { nav.open(Screen.SignIn) }
            }
        }
        for (sets in session.groups) if (editing) SetsCard(session, sets) else Card {
            Text(model.catalog[sets.first().exercise].name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            sets.forEachIndexed { i, set ->
                Row {
                    Body("Set ${i + 1}", Modifier.weight(1f))
                    Text(set.result(model.units), color = Ink, fontSize = 16.sp)
                }
            }
        }
        if (editing) QuietButton("Delete workout", color = Coral) { deleting = true }
        if (justDone && !editing) BigButton("Done") { nav.home() }
    }
}

/** How the best set of an exercise changed. */
@Composable
fun ProgressScreen(id: String) {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    val exercise = model.catalog[id]
    val units = model.units
    val points = progress(exercise, model.finished)
    val show = { value: Double ->
        when (exercise.log) {
            Log.WEIGHT -> units.showWeight(value).toDouble()
            Log.DISTANCE -> units.showDistance(value).toDouble()
            else -> value
        }
    }
    val (title, unit) = when (exercise.log) {
        Log.WEIGHT -> "Heaviest set" to units.weight
        Log.REPS -> "Most reps in a set" to "reps"
        Log.TIME -> "Longest set" to "seconds"
        Log.DISTANCE -> "Furthest set" to units.distance
    }
    ScrollPage(exercise.name, nav::back) {
        when (points.size) {
            0 -> Body(if (exercise.log == Log.WEIGHT) "No weight has been logged for this exercise yet." else "Nothing to show for this exercise yet.")
            1 -> Card {
                Body(title)
                Title("${plain(show(points[0].value), 2)} $unit", size = 44)
                Body("Do it once more to see a chart.")
            }
            else -> Card {
                Body("$title, in $unit")
                Chart(points, show, unit)
            }
        }
        if (points.isNotEmpty()) {
            Heading("Best set of each workout")
            for (point in points.asReversed()) Row(Modifier.fillMaxWidth()) {
                Body(date(point.time), Modifier.weight(1f))
                Text(point.set.result(units), color = Ink, fontSize = 16.sp)
            }
        }
        QuietButton("See the right form in 3D") { nav.open(Screen.ExerciseDetail(id)) }
    }
}

/** A line of values over time. A tap shows the workout next to it; the latest one is shown at first. */
@Composable
private fun Chart(points: List<Point>, show: (Double) -> Double, unit: String) {
    val values = points.map { show(it.value) }
    val ticks = ticks(values.min(), values.max())
    var chosen by remember(points.size) { mutableIntStateOf(points.lastIndex) }
    val measurer = rememberTextMeasurer()
    val small = TextStyle(Quiet, 13.sp)
    val first = points.first().time
    val span = (points.last().time - first).coerceAtLeast(1)
    Column(Modifier.semantics { contentDescription = "From ${plain(values.first(), 2)} to ${plain(values.last(), 2)} $unit in ${points.size} workouts" }) {
        Title("${plain(values[chosen], 2)} $unit", size = 32)
        Body(date(points[chosen].time), Modifier.padding(bottom = 8.dp), size = 15)
        Canvas(
            Modifier.fillMaxWidth().height(190.dp).pointerInput(points) {
                detectTapGestures { tap ->
                    val left = 40.dp.toPx()
                    val wide = size.width - left - 10.dp.toPx()
                    chosen = points.indices.minBy { abs(left + wide * (points[it].time - first) / span - tap.x) }
                }
            },
        ) {
            val left = 40.dp.toPx()
            val top = 10.dp.toPx()
            val bottom = size.height - 26.dp.toPx()
            val wide = size.width - left - 10.dp.toPx()
            fun x(i: Int) = left + wide * (points[i].time - first) / span
            fun y(value: Double) = (bottom - (bottom - top) * (value - ticks.first()) / (ticks.last() - ticks.first())).toFloat()
            for (tick in ticks) {
                drawLine(Line, Offset(left, y(tick)), Offset(size.width, y(tick)), 1.dp.toPx())
                val label = measurer.measure(plain(tick, 2), small)
                drawText(label, topLeft = Offset(left - 8.dp.toPx() - label.size.width, y(tick) - label.size.height / 2f))
            }
            drawText(measurer.measure(date(first), small), topLeft = Offset(left, bottom + 8.dp.toPx()))
            val end = measurer.measure(date(points.last().time), small)
            drawText(end, topLeft = Offset(size.width - end.size.width, bottom + 8.dp.toPx()))
            val path = Path()
            values.forEachIndexed { i, value -> if (i == 0) path.moveTo(x(i), y(value)) else path.lineTo(x(i), y(value)) }
            drawPath(path, Ink, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(Quiet, Offset(x(chosen), top), Offset(x(chosen), bottom), 1.dp.toPx())
            drawCircle(Color.White, 7.dp.toPx(), Offset(x(chosen), y(values[chosen])))
            drawCircle(Ink, 5.dp.toPx(), Offset(x(chosen), y(values[chosen])))
        }
    }
}

/** Round numbers that enclose the values: 60, 65, 70. */
internal fun ticks(low: Double, high: Double): List<Double> {
    val rough = ((high - low).takeIf { it > 0 } ?: (high * 0.2).coerceAtLeast(1.0)) / 3
    val size = 10.0.pow(floor(log10(rough)))
    val step = listOf(1.0, 2.0, 5.0, 10.0).first { it * size >= rough } * size
    val from = floor(low / step).toInt()
    val to = ceil(high / step).toInt().coerceAtLeast(from + 1)
    return (from..to).map { it * step }
}
