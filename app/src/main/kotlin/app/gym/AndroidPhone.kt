package app.gym

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import app.gym.data.GoogleToken
import app.gym.model.Exercise
import app.gym.ui.Phone
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import app.talktofit.exerciseplayer.Exercise as PlayerExercise

class AndroidPhone(private val context: Context) : Phone {
    private val files = ExerciseFiles(context)
    private val library = ExerciseLibrary(files::read)

    @Composable
    override fun Form(
        exercise: Exercise, female: Boolean, playing: Boolean, slow: Boolean, mistake: Exercise.Mistake?, wrong: Boolean, muscle: Int,
        onMuscle: (Int) -> Unit, onError: () -> Unit, modifier: Modifier,
    ) {
        val shown = remember(exercise) { exercise.forPlayer() }
        ExercisePlayer(
            shown, library, modifier,
            sex = if (female) ExerciseSex.FEMALE else ExerciseSex.MALE,
            playing = playing,
            speed = if (slow) 0.4f else 1f,
            mistake = shown.mistakes.find { it.id == mistake?.id },
            wrong = wrong,
            muscle = muscle,
            theme = ExerciseTheme.LIGHT,
            onMuscle = onMuscle,
            onError = { onError() },
        )
    }

    @Composable
    override fun StayAwake() {
        val view = LocalView.current
        DisposableEffect(view) {
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = false }
        }
    }

    @Composable
    override fun google(): (suspend () -> GoogleToken?)? {
        val activity = LocalContext.current
        return { askGoogle(activity) }
    }

    override val shop by lazy { RevenueCatShop.of(context) }

    override val reports by lazy { FirebaseReports.of(context) }

    override suspend fun downloadedBytes() = withContext(Dispatchers.IO) { files.downloadedBytes() }

    override suspend fun clearDownloads() = withContext(Dispatchers.IO) { files.clear() }

    override val licenses by lazy {
        listOf(
            "3D exercises and player" to "3d-exercises",
            "Gym machines and benches (gym3d)" to "gym3d",
            "Barlow Condensed typeface" to "barlow",
        ).map { (title, file) -> title to context.assets.open("licenses/$file.txt").use { it.readBytes().decodeToString() } }
    }
}

/** The player takes the length and speed of the movement from the clip, not from here. */
private fun Exercise.forPlayer() = PlayerExercise(
    id, name, frames = 0, fps = 30,
    muscles = muscles.map { PlayerExercise.Muscle(it.name, it.share) },
    mistakes = mistakes.map { PlayerExercise.Mistake(it.id, it.region, it.label) },
)
