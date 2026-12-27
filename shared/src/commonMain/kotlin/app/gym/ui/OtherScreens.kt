package app.gym.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gym.model.FREE_PICKS
import app.gym.model.plain
import kotlinx.coroutines.launch

/** What the user wanted when the subscription came up. */
enum class Why(val title: String) {
    PICKS("Add as many exercises as you like"),
    PLAN("Train with the premium programmes"),
    OWN("Build your own workouts"),
    CHARTS("See yourself get stronger"),
    HISTORY("See your whole history"),
}

private const val MONTHLY = "\$4.99"
private const val YEARLY = "\$29.99"

@Composable
fun PaywallScreen(why: Why) {
    val (model, nav) = LocalUi.current.let { it.model to it.nav }
    var yearly by remember { mutableStateOf(true) }
    ScrollPage(null, nav::back) {
        PremiumBadge()
        Title(why.title, size = 38)
        if (why == Why.PICKS) Body("You have added your $FREE_PICKS free exercises. You can also remove one of them to swap it for another.")
        for (benefit in listOf(
            "Unlimited exercises in every plan", "6 programmes that change from week to week", "Workouts you build yourself", "Charts for every exercise and your full history",
        )) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Check, null, tint = Good)
            Body(benefit, color = Ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Yearly $YEARLY", yearly) { yearly = true }
            Pill("Monthly $MONTHLY", !yearly) { yearly = false }
        }
        Body("7 days free, then ${if (yearly) "$YEARLY a year" else "$MONTHLY a month"} until you cancel. You can cancel at any time in Google Play.", size = 15)
        Card(color = Tile) {
            Body("This is a test version. Payments aren't connected yet, so nothing is charged and the prices are examples.", color = Ink, size = 15)
            BigButton("Turn on Premium for testing") {
                model.setTestPremium(true)
                nav.back()
            }
        }
        QuietButton("Not now") { nav.back() }
    }
}

@Composable
fun SettingsScreen() {
    val ui = LocalUi.current
    val (model, nav) = ui.model to ui.nav
    val scope = rememberCoroutineScope()
    var downloaded by remember { mutableLongStateOf(0L) }
    var deleting by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { downloaded = ui.phone.downloadedBytes() }
    if (deleting) SureDialog("Delete everything?", "Your plan, your workouts and all your logs are removed from this phone. This can't be undone.", "Delete everything", { deleting = false }) {
        model.deleteEverything()
        nav.home()
    }
    ScrollPage("Settings", nav::back) {
        Card {
            Heading("Units")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Kilograms", !model.settings.pounds) { model.change { copy(pounds = false) } }
                Pill("Pounds", model.settings.pounds) { model.change { copy(pounds = true) } }
            }
        }
        Card {
            Heading("3D body")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Male", !model.settings.female) { model.change { copy(female = false) } }
                Pill("Female", model.settings.female) { model.change { copy(female = true) } }
            }
        }
        Card {
            Heading("Downloaded 3D exercises")
            Body(if (downloaded == 0L) "None. The exercises of the free plans are built in, the others download when you open them." else "${plain(downloaded / 1e6, 1)} MB on this phone.")
            if (downloaded > 0) QuietButton("Clear downloads") {
                scope.launch {
                    ui.phone.clearDownloads()
                    downloaded = ui.phone.downloadedBytes()
                }
            }
        }
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Heading("Premium (test)", Modifier.weight(1f))
                Switch(model.premium, model::setTestPremium, colors = SwitchDefaults.colors(checkedTrackColor = Good))
            }
            Body("Only in this test version. Turn it off to see what happens when a subscription ends.", size = 15)
        }
        Card {
            Heading("About")
            Body("The plans and form tips give general training advice, not medical advice. A trainer has not checked them yet. Stop if something hurts.", size = 15)
            QuietButton("Licenses") { nav.open(Screen.Licenses) }
        }
        QuietButton("Delete all my data", color = Coral) { deleting = true }
    }
}

@Composable
fun LicensesScreen() {
    val ui = LocalUi.current
    ScrollPage("Licenses", ui.nav::back) {
        for ((title, text) in ui.phone.licenses) {
            Heading(title, Modifier.padding(top = 8.dp))
            Text(text, color = Quiet, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}
