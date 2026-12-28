package app.gym

import android.content.Context
import app.gym.ui.Reports
import app.gym.ui.Step
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

/** Both services are switched off in the manifest, so they stay silent until [allow]. */
class FirebaseReports private constructor(context: Context) : Reports {
    private val counts = FirebaseAnalytics.getInstance(context)
    private val crashes = FirebaseCrashlytics.getInstance()

    override fun allow(yes: Boolean) {
        crashes.isCrashlyticsCollectionEnabled = yes
        counts.setAnalyticsCollectionEnabled(yes)
        if (!yes) {
            crashes.deleteUnsentReports()
            counts.resetAnalyticsData()
        }
    }

    override fun count(step: Step) = counts.logEvent(step.name.lowercase(), null)

    companion object {
        /** Null in an app that was built without google-services.json. */
        fun of(context: Context): Reports? = if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseReports(context)
    }
}
