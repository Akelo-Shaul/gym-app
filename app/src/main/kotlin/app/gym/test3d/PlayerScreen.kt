package app.gym.test3d

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import kotlinx.coroutines.delay

/** One exercise in 3D: turn it, slow it down, pick a muscle or a common mistake. */
@Composable
fun PlayerScreen(exercise: Exercise, library: ExerciseLibrary, onStep: (Int) -> Unit) {
    var sex by remember { mutableStateOf(ExerciseSex.MALE) }
    var playing by remember { mutableStateOf(true) }
    var slow by remember { mutableStateOf(false) }
    var muscle by remember(exercise) { mutableIntStateOf(0) }
    var mistake by remember(exercise) { mutableStateOf<Exercise.Mistake?>(null) }
    var error by remember(exercise) { mutableStateOf<String?>(null) }
    val meter = remember { FrameMeter() }
    var live by remember { mutableStateOf<Smoothness?>(null) }

    LaunchedEffect(playing) {
        live = null
        while (playing) {
            meter.reset()
            delay(1000)
            live = meter.read()
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Text(
                exercise.name, Modifier.weight(1f), Ink, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(if (playing) "${live?.perSecond?.rounded() ?: "–"} fps" else "Paused", color = Quiet, fontSize = 15.sp)
        }
        Pills {
            exercise.muscles.forEachIndexed { i, item ->
                Pill(item.name, muscle == i + 1, color = Bad) { muscle = if (muscle == i + 1) 0 else i + 1 }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            ExercisePlayer(
                exercise, library, Modifier.fillMaxSize(),
                sex = sex, playing = playing, speed = if (slow) 0.5f else 1f, mistake = mistake, muscle = muscle,
                theme = ExerciseTheme.LIGHT, onMuscle = { muscle = it }, onError = { error = it.message ?: "$it" }, onRendered = meter::add,
            )
        }
        error?.let { Text("This exercise could not be shown: $it", Modifier.padding(20.dp), Bad) }
        Pills {
            for (item in exercise.mistakes) Pill(item.label, item == mistake, color = Bad) { mistake = if (item == mistake) null else item }
        }
        Pills {
            Pill("Previous", false) { onStep(-1) }
            Pill("Next", false) { onStep(1) }
            Pill(if (playing) "Pause" else "Play", false) { playing = !playing }
            Pill("Half speed", slow) { slow = !slow }
            Pill("Female body", sex == ExerciseSex.FEMALE) { sex = if (sex == ExerciseSex.MALE) ExerciseSex.FEMALE else ExerciseSex.MALE }
        }
    }
}

@Composable
private fun Pills(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { content() }
}
