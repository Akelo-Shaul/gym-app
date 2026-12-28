package app.gym.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gym.data.PLANS
import app.gym.model.Goal
import app.gym.model.Level
import app.gym.model.Place
import app.gym.model.suggest

/** A welcome, three questions and one suggested plan. Nothing is stored until the plan is chosen. */
@Composable
fun Onboarding() {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    var step by remember { mutableIntStateOf(0) }
    var goal by remember { mutableStateOf<Goal?>(null) }
    var level by remember { mutableStateOf<Level?>(null) }
    var place by remember { mutableStateOf<Place?>(null) }
    val back = { step -= 1 }
    var signingIn by remember { mutableStateOf(false) }
    if (signingIn) {
        // With a plan in the backup, the app leaves the onboarding by itself. Without one, the questions come next.
        SignInScreen({ signingIn = false }) { signingIn = false; step = 1 }
        return
    }
    when (step) {
        0 -> Welcome({ signingIn = true }) { step = 1 }
        1 -> Question(1, "What do you want most?", back, Goal.entries, goal, { it.label }, { it.about }) { goal = it; step = 2 }
        2 -> Question(2, "How much have you trained?", back, Level.entries, level, { it.label }, { it.about }) { level = it; step = 3 }
        3 -> Question(3, "Where will you train?", back, Place.entries, place, { it.label }, { it.about }) { place = it; step = 4 }
        else -> {
            val plan = remember { suggest(PLANS, goal!!, level!!, place!!) }
            val choose = { model.change { copy(goal = goal, level = level, place = place, planId = plan.id) } }
            Column(Modifier.fillMaxSize()) {
                TopBar(back)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(16.dp)) {
                    Body("Your plan")
                    Title(plan.name)
                    Body(plan.about)
                    for (day in plan.days.indices) Card {
                        val workout = model.workout(plan, day)
                        val locked = model.locked(workout)
                        Heading(workout.name)
                        Body(workout.items.dropLast(locked).joinToString { model.catalog[it.exercise].name }, size = 15)
                        if (locked > 0) Body("$locked more with Premium", size = 14)
                    }
                    Body("The plans give general training advice, not medical advice. If you have an injury or a health condition, ask a doctor first.", size = 14)
                }
                Column(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) {
                    BigButton("See the first workout") {
                        choose()
                        nav.home()
                        nav.open(Screen.WorkoutDetail(model.workout(plan, 0).key))
                    }
                    QuietButton("Choose another plan") {
                        choose()
                        nav.home(Tab.PLANS)
                    }
                }
            }
        }
    }
}

@Composable
private fun Welcome(onSignIn: () -> Unit, onStart: () -> Unit) {
    val ui = LocalUi.current
    val squat = ui.model.catalog["bodyweight-squat"]
    var mistake by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            if (failed) Picture(squat, Modifier.fillMaxSize())
            else ui.phone.Form(
                squat, female = false, playing = true, slow = false, mistake = squat.mistakes.first().takeIf { mistake }, wrong = true, muscle = 0,
                onMuscle = {}, onError = { failed = true }, modifier = Modifier.fillMaxSize(),
            )
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Pill("Correct form", !mistake, color = Good, icon = Icons.Check) { mistake = false }
            Pill(squat.mistakes.first().label, mistake, color = Coral, icon = Icons.Close) { mistake = true }
        }
        Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Title("See the right form before you lift", size = 38)
            Body("Every exercise in 3D, with its common mistakes. Pick a plan and log your sets as you go.")
            Spacer(Modifier.height(4.dp))
            BigButton("Get my plan", onClick = onStart)
            if (ui.account.login == null) QuietButton("I have an account", onClick = onSignIn)
        }
    }
}

@Composable
private fun <T> Question(
    number: Int, title: String, onBack: () -> Unit, options: List<T>, chosen: T?, label: (T) -> String, about: (T) -> String, onChoose: (T) -> Unit,
) {
    ScrollPage(null, onBack) {
        Body("Question $number of 3")
        Title(title)
        for (option in options) Card(onClick = { onChoose(option) }, color = if (option == chosen) Tile else androidx.compose.ui.graphics.Color.White) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Text(label(option), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Body(about(option), size = 15)
                }
                Icon(Icons.Next, null, tint = Quiet)
            }
        }
    }
}
