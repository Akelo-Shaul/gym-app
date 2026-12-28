package app.gym.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.gym.data.GoogleToken
import app.gym.model.Exercise

/** What the shared screens need from the phone. The iPhone app will bring its own. */
interface Phone {
    /** The 3D exercise. [wrong] shows the [mistake] itself, otherwise the good form from the same side. [muscle] 0 shows all. */
    @Composable
    fun Form(
        exercise: Exercise, female: Boolean, playing: Boolean, slow: Boolean, mistake: Exercise.Mistake?, wrong: Boolean, muscle: Int,
        onMuscle: (Int) -> Unit, onError: () -> Unit, modifier: Modifier,
    )

    /** Keeps the screen on while this is shown. */
    @Composable
    fun StayAwake()

    /** Asks the user for their Google account. The answer is null if they changed their mind. Null instead of a function if this phone can't ask. */
    @Composable
    fun google(): (suspend () -> GoogleToken?)?

    /** Null while the app has no shop. Then a switch in the settings stands in for the subscription. */
    val shop: Shop?

    /** Null while the app has no service for them. */
    val reports: Reports?

    suspend fun downloadedBytes(): Long
    suspend fun clearDownloads()

    /** Title and text of every licence that has to come with the app. */
    val licenses: List<Pair<String, String>>
}

enum class Tab(val label: String, val icon: ImageVector) {
    TRAIN("Train", Icons.Train), PLANS("Plans", Icons.Plans), EXERCISES("Exercises", Icons.Search), PROGRESS("Progress", Icons.Chart)
}

sealed interface Screen {
    data class PlanDetail(val plan: String) : Screen
    data class WorkoutDetail(val key: String) : Screen

    /** With [target] the exercise can be added to that workout, or swapped for the one at [place]. */
    data class ExerciseDetail(val exercise: String, val target: String? = null, val place: Int? = null) : Screen
    data class PickExercise(val target: String, val place: Int? = null) : Screen
    data object Train : Screen
    data class SessionDetail(val session: String, val justDone: Boolean = false) : Screen
    data class ExerciseProgress(val exercise: String) : Screen
    data class Paywall(val why: Why) : Screen
    data object SettingsPage : Screen
    data object SignIn : Screen
    data object Licenses : Screen
}

class Nav {
    var tab by mutableStateOf(Tab.TRAIN)
    val stack = mutableStateListOf<Screen>()

    fun open(screen: Screen) {
        stack += screen
    }

    fun back() {
        stack.removeLastOrNull()
    }

    /** Shows a tab from its start. */
    fun home(to: Tab = Tab.TRAIN) {
        stack.clear()
        tab = to
    }

    fun replace(screen: Screen) {
        back()
        open(screen)
    }

    /** False on the first screen, where going back leaves the app. */
    val canGoBack get() = stack.isNotEmpty() || tab != Tab.TRAIN

    fun systemBack() = if (stack.isNotEmpty()) back() else tab = Tab.TRAIN
}

class Ui(val model: AppModel, val account: Account, val nav: Nav, val phone: Phone) {
    fun count(step: Step) {
        if (model.settings.reports == true) phone.reports?.count(step)
    }
}

val LocalUi = staticCompositionLocalOf<Ui> { error("No Ui") }

@Composable
fun App(ui: Ui) = Look {
    val reports = ui.model.settings.reports == true
    LaunchedEffect(reports) { ui.phone.reports?.allow(reports) }
    ui.phone.shop?.let { shop ->
        LaunchedEffect(shop) { shop.listen(ui.model::paid) }
        LaunchedEffect(shop, ui.account.login?.id) { shop.user(ui.account.login?.id) }
    }
    CompositionLocalProvider(LocalUi provides ui) {
        Box(Modifier.fillMaxSize().background(Page).safeDrawingPadding()) {
            when {
                ui.model.plan == null -> Onboarding()
                else -> Main(ui.nav)
            }
        }
    }
}

@Composable
private fun Main(nav: Nav) {
    // Keeps the place in a list while another screen is open on top of it.
    val kept = rememberSaveableStateHolder()
    val top = nav.stack.lastOrNull()
    if (top != null) {
        key(nav.stack.size, top) { kept.SaveableStateProvider("${nav.stack.size} $top") { Show(top) } }
        return
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            kept.SaveableStateProvider(nav.tab.name) {
                when (nav.tab) {
                    Tab.TRAIN -> HomeScreen()
                    Tab.PLANS -> PlansScreen()
                    Tab.EXERCISES -> LibraryScreen()
                    Tab.PROGRESS -> HistoryScreen()
                }
            }
        }
        NavigationBar(containerColor = Color.White, windowInsets = WindowInsets(0, 0, 0, 0)) {
            for (tab in Tab.entries) NavigationBarItem(
                selected = nav.tab == tab, onClick = { nav.tab = tab },
                icon = { Icon(tab.icon, null) }, label = { Text(tab.label, maxLines = 1, softWrap = false, fontSize = fixed(13.dp)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White, selectedTextColor = Ink, indicatorColor = Ink, unselectedIconColor = Quiet, unselectedTextColor = Quiet,
                ),
            )
        }
    }
}

@Composable
private fun Show(screen: Screen) = when (screen) {
    is Screen.PlanDetail -> PlanScreen(screen.plan)
    is Screen.WorkoutDetail -> WorkoutScreen(screen.key)
    is Screen.ExerciseDetail -> ExerciseScreen(screen.exercise, screen.target, screen.place)
    is Screen.PickExercise -> LibraryScreen(screen.target, screen.place)
    Screen.Train -> TrainScreen()
    is Screen.SessionDetail -> SessionScreen(screen.session, screen.justDone)
    is Screen.ExerciseProgress -> ProgressScreen(screen.exercise)
    is Screen.Paywall -> PaywallScreen(screen.why)
    Screen.SettingsPage -> SettingsScreen()
    Screen.SignIn -> LocalUi.current.nav.let { SignInScreen(it::back, it::back) }
    Screen.Licenses -> LicensesScreen()
}
