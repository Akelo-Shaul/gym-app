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
import app.gym.model.plain
import kotlinx.coroutines.launch

/** What the user wanted when the subscription came up. */
enum class Why(val title: String) {
    MORE("Do the whole workout"),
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
    val ui = LocalUi.current
    LaunchedEffect(Unit) { ui.count(Step.SAW_PRICES) }
    ScrollPage(null, nav::back) {
        PremiumBadge()
        Title(why.title, size = 38)
        if (why == Why.MORE) Body("$FREE_NOTE $SWAP_NOTE")
        for (benefit in listOf(
            "Every exercise in every workout, and any you add", "9 programmes that change every week, for home or the gym", "Workouts you build yourself", "Charts for every exercise and your full history",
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
    val account = ui.account
    val login = account.login
    var leaving by remember { mutableStateOf(false) }
    var notSafe by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val signOut = { anyway: Boolean -> scope.launch { if (account.signOut(anyway)) nav.home() else notSafe = true }; Unit }
    if (deleting && login == null) SureDialog("Delete everything?", "Your plan, your workouts and all your logs are removed from this phone. This can't be undone.", "Delete everything", { deleting = false }) {
        model.deleteEverything()
        nav.home()
    }
    if (deleting && login != null) SureDialog("Delete your account?", "Your account, its backup, and your plan and logs on this phone are deleted. This can't be undone.", "Delete everything", { deleting = false }) {
        scope.launch { problem = account.delete(); if (problem == null) nav.home() }
    }
    if (leaving) SureDialog("Sign out?", "Your plan and logs stay in your account and are removed from this phone. Sign in again to get them back.", "Sign out", { leaving = false }, Ink) { signOut(false) }
    if (notSafe) SureDialog("Not everything is backed up", "There is no connection, or a workout is still in progress. If you sign out now, what isn't backed up is lost.", "Sign out anyway", { notSafe = false }) { signOut(true) }
    ScrollPage("Settings", nav::back) {
        Card {
            Heading("Account")
            if (login == null) {
                Body("Your plan and logs are only on this phone.")
                QuietButton("Sign in to back them up") { nav.open(Screen.SignIn) }
            } else {
                Body(login.email, color = Ink)
                Body(account.state.text, size = 15)
                if (account.state == Account.State.EXPIRED) BigButton("Sign in again") { nav.open(Screen.SignIn) }
                QuietButton("Sign out") { leaving = true }
            }
        }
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
        if (ui.phone.reports != null) Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Heading("Crash reports and counts", Modifier.weight(1f))
                Switch(model.settings.reports == true, { model.change { copy(reports = it) } }, colors = SwitchDefaults.colors(checkedTrackColor = Good))
            }
            Body("Shows us what breaks and which steps people use. Never your email, your plan or what you lift.", size = 15)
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
        problem?.let { Body(it, color = Coral) }
        QuietButton(if (login == null) "Delete all my data" else "Delete my account and data", color = Coral) { deleting = true }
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
