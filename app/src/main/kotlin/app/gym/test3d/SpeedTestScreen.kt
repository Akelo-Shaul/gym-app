package app.gym.test3d

import android.os.SystemClock
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlin.math.ceil

private const val SETTLE_MS = 1_000L
private const val MEASURE_MS = 10_000L
private const val LOAD_LIMIT_MS = 30_000L

fun testMinutes(exercises: Int) = ceil(exercises * (SETTLE_MS + MEASURE_MS + 1_000) / 60_000f).toInt()

/** Plays every exercise for the same time, male and female in turn, and measures only while it plays. */
@Composable
fun SpeedTestScreen(exercises: List<Exercise>, library: ExerciseLibrary, onDone: (Report) -> Unit, onFailed: (String) -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val meter = remember { FrameMeter() }
    val shown = remember { Channel<Exception?>(Channel.UNLIMITED) }
    val context = LocalContext.current
    val exercise = exercises[index]

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(Unit) {
        val results = mutableListOf<Result>()
        for (i in exercises.indices) {
            val start = SystemClock.elapsedRealtime()
            index = i
            val error = try {
                withTimeout(LOAD_LIMIT_MS) { shown.receive() }
            } catch (_: TimeoutCancellationException) {
                IllegalStateException("it took too long to load")
            }
            if (error != null) return@LaunchedEffect onFailed("${exercises[i].name}, ${error.message ?: error}")
            val loadMs = SystemClock.elapsedRealtime() - start
            delay(SETTLE_MS)
            meter.reset()
            delay(MEASURE_MS)
            val smoothness = meter.read() ?: return@LaunchedEffect onFailed("${exercises[i].name} was not drawn")
            results += Result(exercises[i].name, loadMs, smoothness)
        }
        onDone(Report(results, describePhone(context)))
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Text(exercise.name, Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp), Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Speed test: exercise ${index + 1} of ${exercises.size}", Modifier.padding(horizontal = 20.dp, vertical = 4.dp), Quiet, fontSize = 15.sp)
        ExercisePlayer(
            exercise, library, Modifier.weight(1f).fillMaxWidth(),
            sex = ExerciseSex.entries[index % 2], theme = ExerciseTheme.LIGHT,
            onError = { shown.trySend(it) }, onReady = { shown.trySend(null) }, onRendered = meter::add,
        )
    }
}
