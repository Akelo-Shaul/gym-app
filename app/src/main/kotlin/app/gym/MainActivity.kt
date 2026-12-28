package app.gym

import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.lifecycleScope
import app.gym.ui.App
import app.gym.ui.Ui
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** Another phone may have changed something while the app was away. */
    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { (application as GymApp).ui.await().account.syncSoon() }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val bars = SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        val app = application as GymApp
        setContent {
            val ui by produceState<Ui?>(null) { value = app.ui.await() }
            ui?.let {
                BackHandler(it.nav.canGoBack) { it.nav.systemBack() }
                App(it)
            }
        }
    }
}
