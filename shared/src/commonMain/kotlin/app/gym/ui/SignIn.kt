package app.gym.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Google, or a code by email. A new address gets a new account, so there is no separate sign-up. */
@Composable
fun SignInScreen(onBack: () -> Unit, onDone: () -> Unit) {
    val ui = LocalUi.current
    val account = ui.account
    val google = ui.phone.google()
    val scope = rememberCoroutineScope()
    val done = { ui.count(Step.SIGNED_IN); onDone() }
    var email by rememberSaveable { mutableStateOf(account.login?.email.orEmpty()) }
    var code by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val run = { block: suspend () -> Unit ->
        busy = true
        problem = null
        scope.launch {
            block()
            busy = false
        }
        Unit
    }
    val send = { run { problem = account.sendCode(email.trim()); if (problem == null) sent = true } }

    ScrollPage(if (sent) "Check your email" else "Keep your workouts safe", { if (sent) { sent = false; code = ""; problem = null } else onBack() }) {
        if (sent) {
            Body("We sent a code to ${email.trim()}. It can take a minute, and it may be in your spam folder.")
            Field("Code", code, KeyboardType.Number) { new -> code = new.filter { it.isDigit() }.take(10) }
            problem?.let { Body(it, color = Coral) }
            BigButton(if (busy) "One moment…" else "Sign in", enabled = !busy && code.length >= 6) {
                run { problem = account.signIn(email.trim(), code); if (problem == null) done() }
            }
            if (!busy) QuietButton("Send a new code") { code = ""; send() }
        } else {
            Body("Sign in to back up your plan and your logs. They come back when you sign in on a new phone.")
            if (google != null) BigButton("Continue with Google", enabled = !busy) {
                run {
                    try {
                        google()?.let { problem = account.signIn(it); if (problem == null) done() }
                    } catch (stop: CancellationException) {
                        throw stop
                    } catch (_: Exception) {
                        problem = "Google sign-in didn't work on this phone. Use your email instead."
                    }
                }
            }
            Field("Email", email, KeyboardType.Email) { email = it.trim().take(200) }
            problem?.let { Body(it, color = Coral) }
            val ready = !busy && Regex(".+@.+\\..+").matches(email)
            if (google == null) BigButton(if (busy) "One moment…" else "Send me a code", enabled = ready, onClick = send)
            else if (ready) QuietButton("Send me a code", onClick = send)
        }
    }
}

@Composable
private fun Field(label: String, value: String, keyboard: KeyboardType, onChange: (String) -> Unit) = OutlinedTextField(
    value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(14.dp),
    keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White, unfocusedBorderColor = Line),
)
