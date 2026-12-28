package app.gym.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import app.gym.data.PLANS
import app.gym.model.FREE_EXERCISES
import app.gym.model.Goal
import app.gym.model.Item
import app.gym.model.Place
import app.gym.model.Plan
import app.gym.model.inWeek
import app.gym.model.target

/** The first tab: what to do next. */
@Composable
fun HomeScreen() {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    val reports = LocalUi.current.phone.reports
    val plan = model.plan ?: return
    ScrollPage(null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Title("Train", Modifier.weight(1f))
            IconButton({ nav.open(Screen.SettingsPage) }) { Icon(Icons.Settings, "Settings", tint = Ink) }
        }
        model.running?.let { running ->
            Card(onClick = { nav.open(Screen.Train) }, color = GoodTint) {
                Body("Workout in progress", color = Good)
                Heading(running.title)
                BigButton("Continue") { nav.open(Screen.Train) }
            }
        }
        if (model.paid == Paid.FAILED) Card(color = Tile) {
            Heading("Your Premium plan has stopped")
            Body("The payment didn't go through. Premium comes back as soon as it is paid. Everything you logged is still here.", color = Ink, size = 15)
            ManageButton("Fix the payment")
        }
        val next = model.nextWorkout(plan)
        Card(onClick = { nav.open(Screen.WorkoutDetail(next.key)) }) {
            Body("Next in ${plan.name}")
            Title(next.name)
            next.week?.let { Body("Week ${next.weekIndex + 1} of ${plan.weeks.size}: ${it.name}") }
            next.items.take(6).forEachIndexed { i, item ->
                val locked = model.isLocked(next, i)
                Row(Modifier.padding(vertical = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Text(model.catalog[item.exercise].name, Modifier.weight(1f), if (locked) Quiet else Ink, fontSize = 16.sp)
                    if (locked) Icon(Icons.Lock, "Locked", tint = Quiet) else Body(item.inWeek(next.week).target(), size = 15)
                }
            }
            if (next.items.size > 6) Body("and ${next.items.size - 6} more", size = 15)
            if (!model.mayUse(plan)) BigButton("Unlock with Premium") { nav.open(Screen.Paywall(Why.PLAN)) }
            else if (model.running == null) BigButton("Start workout", enabled = model.mayStart(next)) {
                model.start(next)
                nav.open(Screen.Train)
            }
        }
        val others = plan.days.indices.map { model.workout(plan, it) }.filter { it.key != next.key }
        Heading(if (others.size == 1) "Also in this plan" else "The rest of this plan")
        for (workout in others) WorkoutRow(workout) { nav.open(Screen.WorkoutDetail(workout.key)) }
        QuietButton("Change plan") { nav.tab = Tab.PLANS }
        if (reports != null && model.settings.reports == null) Card(color = Tile) {
            Heading("Help make the app better?")
            Body("With your permission, the app sends crash reports and counts steps like “finished a workout”. It never sends your email, your plan or what you lift.", color = Ink, size = 15)
            QuietButton("Yes, that's fine") { model.change { copy(reports = true) } }
            QuietButton("No") { model.change { copy(reports = false) } }
        }
    }
}

@Composable
private fun WorkoutRow(workout: Workout, onClick: () -> Unit) = Card(onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(workout.name, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            val locked = LocalUi.current.model.locked(workout)
            val open = workout.items.size - locked
            Body((if (open == 1) "1 exercise" else "$open exercises") + if (locked > 0) ", $locked more with Premium" else "", size = 15)
        }
        Icon(Icons.Next, null, tint = Quiet)
    }
}

@Composable
fun PlansScreen() {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    var goal by rememberSaveable { mutableStateOf(model.plan?.goal ?: Goal.MUSCLE) }
    var place by rememberSaveable { mutableStateOf(model.plan?.place ?: Place.HOME) }
    var naming by remember { mutableStateOf(false) }
    if (naming) NameDialog("Name your workout", "", { naming = false }) {
        naming = false
        nav.open(Screen.WorkoutDetail(model.createWorkout(it).id))
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 20.dp), Arrangement.spacedBy(16.dp)) {
        Title("Plans", Modifier.padding(horizontal = 20.dp))
        Pills { for (g in Goal.entries) Pill(g.label, g == goal) { goal = g } }
        Pills { for (p in Place.entries) Pill(p.short, p == place) { place = p } }
        Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(12.dp)) {
            if (place != Place.BODY) Body(goal.about)
            for (plan in PLANS.filter { it.goal == goal && it.place == place }) Card(onClick = { nav.open(Screen.PlanDetail(plan.id)) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Heading(plan.name, Modifier.weight(1f))
                    if (plan == model.plan) Badge("Your plan", Good, GoodTint)
                    if (plan.premium) PremiumBadge()
                }
                Body(plan.facts, size = 15)
            }
            Heading("Your own workouts", Modifier.padding(top = 12.dp))
            for (custom in model.customs) WorkoutRow(Workout(custom.id, custom.name, custom.items)) { nav.open(Screen.WorkoutDetail(custom.id)) }
            if (model.customs.isEmpty()) Body("Build a workout from any of the ${model.catalog.all.size} exercises.")
            QuietButton(if (model.premium) "Build a workout" else "Build a workout with Premium") {
                if (model.premium) naming = true else nav.open(Screen.Paywall(Why.OWN))
            }
        }
    }
}

private val Plan.facts
    get() = listOfNotNull(
        place.short,
        level.label,
        "${days.size} workouts",
        "${weeks.size} weeks".takeIf { premium },
    ).joinToString(" · ")

@Composable
fun PlanScreen(id: String) {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    val plan = PLANS.first { it.id == id }
    ScrollPage(plan.name, nav::back) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (plan.premium) PremiumBadge()
            Body(plan.facts)
        }
        Body(plan.about, color = Ink)
        when {
            plan == model.plan -> Badge("Your plan", Good, GoodTint)
            model.mayUse(plan) -> BigButton("Use this plan") {
                model.change { copy(planId = plan.id, place = plan.place) }
                nav.home()
            }
            else -> BigButton("Unlock with Premium") { nav.open(Screen.Paywall(Why.PLAN)) }
        }
        if (plan.weeks.isNotEmpty()) Card {
            Heading("Week by week")
            plan.weeks.forEachIndexed { i, week ->
                Row {
                    Text("Week ${i + 1}", Modifier.weight(1f), Ink, fontSize = 16.sp)
                    Body(week.name)
                }
            }
        }
        for (day in plan.days.indices) {
            val workout = model.workout(plan, day)
            Heading(workout.name, Modifier.padding(top = 8.dp))
            workout.items.forEachIndexed { i, item ->
                val exercise = model.catalog[item.exercise]
                val locked = model.isLocked(workout, i)
                ExerciseRow(exercise, if (locked) "With Premium" else item.target(), onClick = { nav.open(Screen.ExerciseDetail(exercise.id)) }) {
                    if (locked) Icon(Icons.Lock, null, tint = Quiet)
                }
            }
            if (model.mayUse(plan)) QuietButton("Open ${workout.name}") { nav.open(Screen.WorkoutDetail(workout.key)) }
        }
    }
}

/** One workout, to start or to change. */
@Composable
fun WorkoutScreen(key: String) {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    val workout = model.workout(key) ?: return
    var editing by rememberSaveable { mutableStateOf(workout.items.isEmpty()) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val usable = model.premium || !workout.premium
    if (renaming) NameDialog("Rename workout", workout.name, { renaming = false }) {
        renaming = false
        model.renameWorkout(key, it)
    }
    if (deleting) SureDialog("Delete “${workout.name}”?", "Your past logs of it stay.", "Delete", { deleting = false }) {
        nav.back()
        model.deleteCustom(key)
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(nav::back) {
            if (usable && workout.items.isNotEmpty()) TextButton({ editing = !editing }) { Text(if (editing) "Done" else "Edit", color = Ink, fontSize = 16.sp) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(12.dp)) {
            workout.plan?.let { Body(it.name) }
            Title(workout.name)
            workout.week?.let { Body("Week ${workout.weekIndex + 1}: ${it.name}") }
            workout.items.forEachIndexed { i, item ->
                if (editing) EditRow(workout, i) else {
                    val exercise = model.catalog[item.exercise]
                    val locked = model.isLocked(workout, i)
                    ExerciseRow(exercise, if (locked) "With Premium" else item.inWeek(workout.week).target(), onClick = { nav.open(Screen.ExerciseDetail(exercise.id)) }) {
                        if (locked) Icon(Icons.Lock, null, tint = Quiet) else if (item.added) Badge("Added")
                    }
                }
            }
            if (workout.items.isEmpty()) Body("Nothing here yet. Add your first exercise.")
            if (usable) {
                val locked = model.locked(workout)
                if (locked > 0) QuietButton("Unlock $locked more with Premium") { nav.open(Screen.Paywall(Why.MORE)) }
                else QuietButton("Add exercise") { nav.open(if (model.mayAdd(workout)) Screen.PickExercise(key) else Screen.Paywall(Why.MORE)) }
                if (!model.premium) Body(if (model.mayAdd(workout)) FREE_NOTE else "$FREE_NOTE To train a different one, tap Edit, then Swap.", size = 14)
            }
            if (editing && model.isEdited(workout)) QuietButton("Back to the original workout") { model.resetWorkout(workout) }
            if (editing && workout.plan == null) {
                QuietButton("Rename") { renaming = true }
                QuietButton("Make a copy") { nav.replace(Screen.WorkoutDetail(model.createWorkout("${workout.name} copy", workout.items).id)) }
                QuietButton("Delete workout", color = Coral) { deleting = true }
            }
            // Room below the last button
            Text("", Modifier.padding(4.dp))
        }
        if (!editing) Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            val running = model.running
            when {
                !usable -> BigButton("Unlock with Premium") { nav.open(Screen.Paywall(if (workout.plan == null) Why.OWN else Why.PLAN)) }
                running != null -> BigButton(if (running.workout == key) "Continue workout" else "Go to the workout in progress") { nav.open(Screen.Train) }
                else -> BigButton("Start workout", enabled = model.mayStart(workout)) {
                    model.start(workout)
                    nav.open(Screen.Train)
                }
            }
        }
    }
}

const val FREE_NOTE = "A free workout has up to $FREE_EXERCISES exercises."
const val SWAP_NOTE = "To train a different one, open the workout, tap Edit, then Swap."

@Composable
private fun EditRow(workout: Workout, index: Int) {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    val items = workout.items
    val item = items[index]
    val change = { new: Item -> model.setItems(workout, items.toMutableList().also { it[index] = new }) }
    val move = { to: Int -> model.setItems(workout, items.toMutableList().also { it.add(to, it.removeAt(index)) }) }
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(model.catalog[item.exercise].name, Modifier.weight(1f), Ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            IconButton({ move(index - 1) }, enabled = index > 0) { Icon(Icons.Up, "Move up", tint = if (index > 0) Ink else Line) }
            IconButton({ move(index + 1) }, enabled = index < items.lastIndex) { Icon(Icons.Down, "Move down", tint = if (index < items.lastIndex) Ink else Line) }
            IconButton({ model.setItems(workout, items.filterIndexed { i, _ -> i != index }) }) { Icon(Icons.Trash, "Remove", tint = Coral) }
        }
        if (model.isLocked(workout, index)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Lock, null, tint = Quiet)
            Body("Opens with Premium, or when you move it into the first $FREE_EXERCISES.", size = 14)
        } else Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Stepper("Sets", "${item.sets}", { change(item.copy(sets = (item.sets - 1).coerceAtLeast(1))) }) { change(item.copy(sets = (item.sets + 1).coerceAtMost(12))) }
            if (item.seconds > 0) {
                val step = if (item.seconds >= 120) 60 else 5
                Stepper(if (item.seconds >= 120) "Minutes" else "Seconds", if (item.seconds >= 120) "${item.seconds / 60}" else "${item.seconds}",
                    { change(item.copy(seconds = (item.seconds - step).coerceAtLeast(5))) }) { change(item.copy(seconds = item.seconds + step)) }
            } else {
                Stepper("Reps", "${item.reps}", { change(item.copy(reps = (item.reps - 1).coerceAtLeast(1))) }) { change(item.copy(reps = (item.reps + 1).coerceAtMost(100))) }
            }
        }
        if (!model.isLocked(workout, index)) QuietButton("Swap") { nav.open(Screen.PickExercise(workout.key, index)) }
    }
}

@Composable
private fun Stepper(label: String, value: String, onLess: () -> Unit, onMore: () -> Unit) = Column {
    Body(label, size = 14)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onLess) { Icon(Icons.Minus, "Fewer ${label.lowercase()}", tint = Ink) }
        Heading(value, Modifier.padding(horizontal = 4.dp))
        IconButton(onMore) { Icon(Icons.Plus, "More ${label.lowercase()}", tint = Ink) }
    }
}

@Composable
fun NameDialog(title: String, start: String, onClose: () -> Unit, onDone: (String) -> Unit) {
    var name by remember { mutableStateOf(start) }
    AlertDialog(
        onClose, title = { Heading(title) }, text = { OutlinedTextField(name, { name = it.take(40) }, singleLine = true) },
        confirmButton = { TextButton({ onDone(name.trim()) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
    )
}

@Composable
fun SureDialog(title: String, text: String, action: String, onClose: () -> Unit, color: Color = Coral, onDone: () -> Unit) = AlertDialog(
    onClose, title = { Heading(title) }, text = { Body(text) },
    confirmButton = { TextButton({ onClose(); onDone() }) { Text(action, color = color) } },
    dismissButton = { TextButton(onClose) { Text("Cancel") } },
)
