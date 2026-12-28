package app.gym

import android.app.Application
import app.gym.data.Catalog
import app.gym.data.Cloud
import app.gym.data.Store
import app.gym.model.Settings
import app.gym.ui.Account
import app.gym.ui.AppModel
import app.gym.ui.Nav
import app.gym.ui.Ui
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import java.util.Locale

/** Holds the state, so that it outlives the activity. */
class GymApp : Application() {
    lateinit var ui: Deferred<Ui>
        private set

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        val writer = Dispatchers.IO.limitedParallelism(1)
        ui = CoroutineScope(SupervisorJob() + writer).async {
            val file = getDatabasePath("gym.db").apply { parentFile!!.mkdirs() }
            val store = Store(file.path)
            val model = AppModel(store, store.load(), Catalog.load(), writer, first = Settings(pounds = usesPounds))
            val account = Account(model, store, Cloud(HttpClient(OkHttp)), writer, Dispatchers.Main, store.login())
            Ui(model, account, Nav(), AndroidPhone(this@GymApp))
        }
    }

    private val usesPounds get() = Locale.getDefault().country in setOf("US", "LR", "MM")
}
