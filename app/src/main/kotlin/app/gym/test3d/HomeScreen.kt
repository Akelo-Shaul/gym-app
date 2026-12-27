package app.gym.test3d

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.talktofit.exerciseplayer.Exercise

@Composable
private fun Page(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).safeDrawingPadding().padding(20.dp),
        Arrangement.spacedBy(16.dp),
    ) { content() }
}

@Composable
private fun Title(text: String) = Text(text, color = Ink, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)

@Composable
fun HomeScreen(exercises: List<Exercise>, note: String?, onTest: () -> Unit, onOpen: (Int) -> Unit, onLicenses: () -> Unit) = Page {
    Title("3D exercise test")
    Text(
        "The speed test plays all ${exercises.size} exercises by itself and takes about ${testMinutes(exercises.size)} minutes. " +
            "Turn off battery saver first, and leave the phone alone while it runs.",
        color = Quiet, fontSize = 16.sp, lineHeight = 23.sp,
    )
    note?.let { Text(it, color = Bad, fontSize = 16.sp) }
    Button(onTest, Modifier.fillMaxWidth(), enabled = exercises.isNotEmpty()) { Text("Run speed test", Modifier.padding(6.dp), fontSize = 17.sp) }
    Column {
        Text("Or look at one yourself", Modifier.padding(top = 8.dp, bottom = 4.dp), Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        exercises.forEachIndexed { i, exercise ->
            Text(exercise.name, Modifier.fillMaxWidth().clickable { onOpen(i) }.padding(vertical = 14.dp), Ink, fontSize = 17.sp)
            HorizontalDivider(color = Line)
        }
    }
    TextButton(onLicenses) { Text("Licenses") }
}

@Composable
fun ResultsScreen(report: Report, onAgain: () -> Unit, onHome: () -> Unit) = Page {
    val context = LocalContext.current
    Title(report.verdict.title)
    Text(report.verdict.meaning, color = report.verdict.color, fontSize = 17.sp, lineHeight = 24.sp)
    Button(
        {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report.text)
            context.startActivity(Intent.createChooser(send, null))
        },
        Modifier.fillMaxWidth(),
    ) { Text("Share result", Modifier.padding(6.dp), fontSize = 17.sp) }
    Text(report.phone, color = Quiet, fontSize = 14.sp, lineHeight = 21.sp)
    Column {
        for (result in report.results) {
            val verdict = judge(listOf(result.smoothness))
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(3.dp)) {
                Text(result.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(verdict.title, color = verdict.color, fontSize = 15.sp)
                Text(result.line, color = Quiet, fontSize = 14.sp, lineHeight = 20.sp)
            }
            HorizontalDivider(color = Line)
        }
    }
    Text(
        "60 fps (pictures per second) is the most the player asks for. A picture is late when it takes more than 25 ms.",
        color = Quiet, fontSize = 14.sp, lineHeight = 20.sp,
    )
    OutlinedButton(onAgain, Modifier.fillMaxWidth()) { Text("Run it again") }
    TextButton(onHome, Modifier.fillMaxWidth()) { Text("Back to the exercises") }
}

@Composable
fun LicensesScreen() = Page {
    val assets = LocalContext.current.assets
    val texts = remember {
        listOf("3D exercises and player" to "3d-exercises", "Gym machines and benches (gym3d)" to "gym3d")
            .map { (title, file) -> title to assets.open("licenses/$file.txt").use { it.readBytes().decodeToString() } }
    }
    Title("Licenses")
    for ((title, text) in texts) {
        Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(text, color = Quiet, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

val Verdict.color
    get() = when (this) {
        Verdict.SMOOTH -> Good
        Verdict.USABLE -> Fair
        Verdict.POOR -> Bad
    }
