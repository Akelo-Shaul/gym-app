package app.gym.test3d

import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.talktofit.exerciseplayer.Exercise
import app.talktofit.exerciseplayer.ExerciseLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface Screen {
    /** [note] says why the last speed test gave no result. */
    data class Home(val note: String? = null) : Screen
    data class Player(val index: Int) : Screen
    data object SpeedTest : Screen
    data class Results(val report: Report) : Screen
    data object Licenses : Screen
}

class MainActivity : ComponentActivity() {
    private var screen by mutableStateOf<Screen>(Screen.Home())

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val bars = SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        val library = ExerciseLibrary(assets, "data")
        setContent {
            val exercises by produceState(emptyList<Exercise>()) {
                value = withContext(Dispatchers.IO) { library.exercises() }
            }
            Look { Content(library, exercises) }
        }
    }

    override fun onStop() {
        super.onStop()
        // Nothing is drawn in the background, so the numbers would be wrong.
        if (screen == Screen.SpeedTest) screen = Screen.Home("The speed test stopped because you left the app.")
    }

    @Composable
    private fun Content(library: ExerciseLibrary, exercises: List<Exercise>) {
        Box(Modifier.fillMaxSize().background(Page)) {
            BackHandler(screen !is Screen.Home) { screen = Screen.Home() }
            when (val now = screen) {
                is Screen.Home -> HomeScreen(
                    exercises, now.note,
                    onTest = { screen = Screen.SpeedTest },
                    onOpen = { screen = Screen.Player(it) },
                    onLicenses = { screen = Screen.Licenses },
                )
                is Screen.Player -> PlayerScreen(exercises[now.index], library) { step ->
                    screen = Screen.Player((now.index + step).mod(exercises.size))
                }
                Screen.SpeedTest -> SpeedTestScreen(
                    exercises, library,
                    onDone = { screen = Screen.Results(it) },
                    onFailed = { screen = Screen.Home("The speed test failed: $it") },
                )
                is Screen.Results -> ResultsScreen(now.report, onAgain = { screen = Screen.SpeedTest }, onHome = { screen = Screen.Home() })
                Screen.Licenses -> LicensesScreen()
            }
        }
    }
}
