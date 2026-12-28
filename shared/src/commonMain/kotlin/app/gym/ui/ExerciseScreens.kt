package app.gym.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gym.data.cues
import app.gym.data.fix
import app.gym.model.Equipment
import app.gym.model.Exercise
import app.gym.model.Place
import app.gym.model.search

/** All exercises. With [target] a tap leads to adding one to that workout, or to swapping it for the one at [place]. */
@Composable
fun LibraryScreen(target: String? = null, place: Int? = null) {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    var query by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf<String?>(null) }
    // Without dumbbells the list starts with body weight only. The user can turn that off.
    var equipment by rememberSaveable {
        val plan = target?.let(model::workout)?.plan ?: model.plan
        mutableStateOf(Equipment.BODYWEIGHT.takeIf { plan?.place == Place.BODY })
    }
    val found = remember(query, muscle, equipment) { model.catalog.all.search(query, muscle, equipment) }
    Column(Modifier.fillMaxSize()) {
        if (target != null) TopBar(nav::back, if (place == null) "Add exercise" else "Swap exercise") else Title("Exercises", Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp))
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 20.dp), placeholder = { Text("Search ${model.catalog.all.size} exercises") },
            leadingIcon = { Icon(Icons.Search, null) }, singleLine = true, shape = RoundedCornerShape(14.dp),
            trailingIcon = if (query.isEmpty()) null else ({ IconButton({ query = "" }) { Icon(Icons.Close, "Clear search") } }),
            colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White, unfocusedBorderColor = Line),
        )
        Pills(Modifier.padding(top = 12.dp)) { for (m in model.catalog.muscles) Pill(m, m == muscle) { muscle = m.takeIf { it != muscle } } }
        Pills(Modifier.padding(vertical = 8.dp)) { for (e in Equipment.entries) Pill(e.label, e == equipment) { equipment = e.takeIf { it != equipment } } }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            if (found.isEmpty()) item { Body("Nothing matches. Try fewer words, or tap a filter again to turn it off.", Modifier.padding(vertical = 24.dp)) }
            items(found, { it.id }) { ExerciseRow(it, "${it.mainMuscles} · ${it.equipment.label}", onClick = { nav.open(Screen.ExerciseDetail(it.id, target, place)) }) }
        }
    }
}

/** One exercise in 3D, with its muscles, its mistakes and what to do instead. */
@Composable
fun ExerciseScreen(id: String, target: String?, place: Int? = null) {
    val ui = LocalUi.current
    val (model, nav) = ui.model to ui.nav
    val exercise = model.catalog[id]
    var playing by remember { mutableStateOf(true) }
    var slow by remember { mutableStateOf(false) }
    var mistake by remember { mutableStateOf<Exercise.Mistake?>(null) }
    var wrong by remember { mutableStateOf(true) }
    var muscle by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    val show = { m: Exercise.Mistake? -> mistake = m; wrong = true }

    val add = { key: String ->
        val workout = model.workout(key)
        when {
            workout == null -> nav.back()
            !model.add(workout, id, place) -> nav.open(Screen.Paywall(Why.MORE))
            // Back to the workout, past the list this came from
            target != null -> { nav.back(); nav.back() }
            else -> { nav.back(); nav.open(Screen.WorkoutDetail(key)) }
        }
    }
    if (choosing) AddDialog({ choosing = false }) { choosing = false; add(it) }

    Column(Modifier.fillMaxSize()) {
        TopBar(nav::back, exercise.name)
        Box(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
            if (failed) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Picture(exercise, Modifier.weight(1f))
                Body("The 3D needs an internet connection the first time.", Modifier.padding(8.dp), size = 15)
                Pill("Try again", false) { failed = false }
            } else ui.phone.Form(
                exercise, model.settings.female, playing, slow, mistake, wrong, muscle,
                onMuscle = { muscle = it }, onError = { failed = true }, modifier = Modifier.fillMaxSize(),
            )
        }
        if (!failed) Pills(Modifier.padding(vertical = 6.dp)) {
            Pill(if (playing) "Pause" else "Play", false, icon = if (playing) Icons.Pause else Icons.Play) { playing = !playing }
            Pill("Slow", slow) { slow = !slow }
            Pill(if (model.settings.female) "Female body" else "Male body", false) { model.change { copy(female = !female) } }
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp), Arrangement.spacedBy(14.dp)) {
            if (!failed) Pills {
                Pill("Correct form", mistake == null, color = Good, icon = Icons.Check) { show(null) }
                for (m in exercise.mistakes) Pill(m.label, m == mistake, color = Coral, icon = Icons.Close) { show(m) }
            }
            Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(14.dp)) {
                mistake?.let { m ->
                    Card(color = if (wrong) CoralTint else GoodTint) {
                        Text(if (wrong) "Mistake: ${m.label}" else "Correct form", color = if (wrong) Coral else Good, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        fix(m)?.let { Body(it, color = Ink) }
                        QuietButton(if (wrong) "Show it done right" else "Show the mistake again") { wrong = !wrong }
                    }
                }
                Heading("How to do it")
                for (cue in cues(exercise)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Check, null, tint = Good)
                    Body(cue.text, Modifier.weight(1f), Ink)
                }
                Heading("Muscles it works")
            }
            Pills {
                exercise.muscles.forEachIndexed { i, m -> Pill(m.name, muscle == i + 1, color = Coral) { muscle = if (muscle == i + 1) 0 else i + 1 } }
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp)) {
                BigButton(if (target == null) "Add to a workout" else if (place == null) "Add to this workout" else "Swap to this exercise") { if (target == null) choosing = true else add(target) }
            }
        }
    }
}

@Composable
private fun AddDialog(onClose: () -> Unit, onChoose: (String) -> Unit) {
    val model = LocalUi.current.model
    val plan = model.plan ?: return
    val workouts = (if (model.mayUse(plan)) plan.days.indices.map { model.workout(plan, it) } else emptyList()) +
        if (model.premium) model.customs.map { Workout(it.id, it.name, it.items) } else emptyList()
    AlertDialog(
        onClose, title = { Heading("Add to") }, confirmButton = {},
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                if (workouts.isEmpty()) Body("Choose a free plan first, under Plans.")
                for (workout in workouts) QuietButton(workout.name) { onChoose(workout.key) }
            }
        },
    )
}
