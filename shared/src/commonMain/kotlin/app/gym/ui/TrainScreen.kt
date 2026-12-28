package app.gym.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gym.model.Log
import app.gym.model.Session
import app.gym.model.SetLog
import app.gym.model.clock
import app.gym.model.lastSets
import app.gym.model.readMinutes
import app.gym.model.result
import app.gym.model.showMinutes
import kotlinx.coroutines.delay

/** The workout in progress. */
@Composable
fun TrainScreen() {
    val ui = LocalUi.current
    val (model, nav) = ui.model to ui.nav
    val session = model.running ?: return
    var asking by remember { mutableStateOf(false) }
    var stopping by remember { mutableStateOf(false) }
    ui.phone.StayAwake()

    val finish = {
        val done = model.finish(session)
        nav.home()
        if (done != null) {
            ui.count(Step.WORKOUT_DONE)
            nav.open(Screen.SessionDetail(done.id, justDone = true))
        }
    }
    val left = session.sets.count { !it.done }
    if (asking) SureDialog("Finish now?", if (left == 1) "1 set is not ticked, so it won't be saved." else "$left sets are not ticked, so they won't be saved.", "Finish", { asking = false }, Ink, finish)
    if (stopping) SureDialog("Throw this workout away?", "Every set you logged in it will be deleted.", "Throw away", { stopping = false }) {
        model.deleteSession(session)
        nav.home()
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(nav::back) { TextButton({ stopping = true }) { Text("Discard", color = Coral, fontSize = 16.sp) } }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Title(session.title, Modifier.padding(bottom = 4.dp)) }
            items(session.groups, { it.first().place }) { SetsCard(session, it) }
            item { Text("", Modifier.padding(4.dp)) }
        }
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 20.dp, vertical = 12.dp)) {
            val countdown = model.countdown
            if (countdown != null) Timer(countdown) else {
                val sets = session.sets.size
                Body("${sets - left} of $sets sets done", Modifier.padding(bottom = 8.dp), size = 15)
                BigButton("Finish workout") { if (left > 0) asking = true else finish() }
            }
        }
    }
}

@Composable
private fun Timer(countdown: Countdown) {
    val model = LocalUi.current.model
    val haptic = LocalHapticFeedback.current
    var now by remember { mutableLongStateOf(model.now) }
    LaunchedEffect(countdown.ends) {
        while (true) {
            now = model.now
            if (now >= countdown.ends) break
            delay(200)
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        model.countdownOver()
    }
    val left = ((countdown.ends - now + 999) / 1000).toInt().coerceAtLeast(0)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Body(if (countdown.set == null) "Rest" else "Keep going", size = 15)
            Title(clock(left), size = 40)
        }
        if (countdown.set == null) TextButton({ model.extendRest(15) }) { Text("+15 s", fontSize = 16.sp) }
        TextButton(model::stopTimer) { Text(if (countdown.set == null) "Skip" else "Stop", fontSize = 16.sp) }
    }
    LinearProgressIndicator(
        { (left.toFloat() / countdown.seconds).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(top = 6.dp),
        color = if (countdown.set == null) Ink else Good, trackColor = Line, drawStopIndicator = {},
    )
}

/** The sets of one exercise. It also corrects a finished session. */
@Composable
fun SetsCard(session: Session, sets: List<SetLog>) {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    val exercise = model.catalog[sets.first().exercise]
    val last = remember(session.id, exercise.id) { if (session.finished != null) emptyList() else lastSets(exercise.id, model.finished) }
    Card {
        ExerciseRow(exercise, if (last.isEmpty()) "See the right form in 3D" else "Last time: ${last.map { it.result(model.units) }.distinct().joinToString(limit = 3)}", onClick = { nav.open(Screen.ExerciseDetail(exercise.id)) }) {
            Icon(Icons.Next, null, tint = Quiet)
        }
        val timed = exercise.log == Log.TIME || exercise.log == Log.DISTANCE
        for (set in sets) key(set.id) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Title("${sets.indexOf(set) + 1}", Modifier.width(20.dp), 20, Quiet)
                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) { Fields(exercise.log, session, set) }
                if (timed && !set.done && session.finished == null) IconButton({ model.startTimer(set) }) { Icon(Icons.Timer, "Start the timer", tint = Ink) }
                if (session.finished == null) Tick(set.done) { model.tick(session, set) }
                else IconButton({
                    if (session.sets.size == 1) nav.back()
                    model.removeSet(session, set)
                }) { Icon(Icons.Trash, "Remove set", tint = Coral) }
            }
        }
        Row {
            TextButton({ model.addSet(session, sets.first().place) }) { Text("Add set", fontSize = 15.sp) }
            val open = sets.lastOrNull { !it.done }
            if (open != null && sets.size > 1) TextButton({ model.removeSet(session, open) }) { Text("Remove set", color = Quiet, fontSize = 15.sp) }
        }
    }
}

@Composable
private fun Tick(done: Boolean, onClick: () -> Unit) = Box(
    Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Checkbox, onClick = onClick).padding(4.dp).clip(CircleShape)
        .background(if (done) Good else Color.White).border(2.dp, if (done) Good else Quiet, CircleShape)
        .semantics { contentDescription = if (done) "Done" else "Mark as done" },
    Alignment.Center,
) { Icon(Icons.Check, null, tint = if (done) Color.White else Quiet) }

@Composable
private fun RowScope.Fields(log: Log, session: Session, set: SetLog) {
    val model = LocalUi.current.model
    val units = model.units
    val save = { new: SetLog -> model.updateSet(session, new) }
    val each = Modifier.weight(1f)
    val wide = Modifier.weight(1.25f)
    val weight = @Composable { NumberField(set.kg?.let(units::showWeight).orEmpty(), units.weight, wide, true) { save(set.copy(kg = units.readWeight(it))) } }
    val reps = @Composable { NumberField(set.reps?.toString().orEmpty(), "reps", each, false) { save(set.copy(reps = it.toIntOrNull())) } }
    when (log) {
        Log.WEIGHT -> { weight(); reps() }
        Log.REPS -> reps()
        Log.TIME -> NumberField(set.seconds?.toString().orEmpty(), "sec", each, false) { save(set.copy(seconds = it.toIntOrNull())) }
        Log.DISTANCE -> {
            NumberField(set.seconds?.let(::showMinutes).orEmpty(), "min", each, true) { save(set.copy(seconds = readMinutes(it))) }
            NumberField(set.meters?.let(units::showDistance).orEmpty(), units.distance, each, true) { save(set.copy(meters = units.readDistance(it))) }
        }
    }
}

/** Keeps what the user types, such as "42.", and only takes a new [value] from outside while it isn't being edited. */
@Composable
private fun NumberField(value: String, unit: String, modifier: Modifier, decimal: Boolean, onChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(TextFieldValue(value)) }
    if (!focused && text.text != value) text = TextFieldValue(value)
    val focus = LocalFocusManager.current
    BasicTextField(
        text,
        { new ->
            val clean = new.text.filter { it.isDigit() || decimal && it in ".," }.take(7)
            val changed = clean != text.text
            text = if (clean == new.text) new else TextFieldValue(clean, TextRange(clean.length))
            if (changed) onChange(clean)
        },
        modifier.semantics { contentDescription = unit }.onFocusChanged {
            // The old number is selected, so that typing replaces it.
            if (it.isFocused && !focused) text = text.copy(selection = TextRange(0, text.text.length))
            focused = it.isFocused
        },
        textStyle = TextStyle(Ink, 20.sp, FontWeight.SemiBold, fontFamily = titleFont(), textAlign = TextAlign.End),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions { focus.clearFocus() },
        singleLine = true, cursorBrush = SolidColor(Ink),
    ) { field ->
        Row(
            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).background(Page).border(1.dp, if (focused) Ink else Line, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp),
            Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), Alignment.CenterEnd) {
                if (text.text.isEmpty()) Text("–", color = Quiet, fontSize = 20.sp)
                field()
            }
            Text(unit, color = Quiet, fontSize = fixed(14.dp), maxLines = 1)
        }
    }
}
