package app.prayerhelper.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.notifications.ReminderReceiver
import app.prayerhelper.android.ui.PrayerHelperApp
import app.prayerhelper.android.ui.RescheduleRequests
import dagger.hilt.android.AndroidEntryPoint

/** The single screen container. Every screen is a Compose destination inside it. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readRescheduleRequest(intent)
        setContent {
            PrayerHelperTheme {
                PrayerHelperApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readRescheduleRequest(intent)
    }

    /** "Later today" on a reminder opens the app with a time picker for that session. */
    private fun readRescheduleRequest(intent: Intent?) {
        val type = intent?.getStringExtra(ReminderReceiver.EXTRA_RESCHEDULE)
            ?.let { runCatching { SessionType.valueOf(it) }.getOrNull() } ?: return
        intent.removeExtra(ReminderReceiver.EXTRA_RESCHEDULE)
        RescheduleRequests.request.value = type
    }
}
