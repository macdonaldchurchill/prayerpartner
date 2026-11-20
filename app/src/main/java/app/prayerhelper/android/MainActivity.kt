package app.prayerhelper.android

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.lifecycleScope
import app.prayerhelper.android.applock.AppLock
import app.prayerhelper.android.applock.LockScreen
import app.prayerhelper.android.di.DataEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch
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
        val settings = EntryPointAccessors.fromApplication(applicationContext, DataEntryPoint::class.java).settings()
        setContent {
            val userSettings = settings.settings.collectAsState(initial = app.prayerhelper.android.core.data.settings.UserSettings()).value
            val textScale = userSettings.textScale
            val reduceMotion = userSettings.reducedMotion || app.prayerhelper.android.ui.cloud.motionReducedBySystem() || app.prayerhelper.android.ui.cloud.isLowRamDevice()
            val lock by AppLock.state.collectAsState()
            // Android has no "reduce transparency" switch; the phone's High contrast text setting is the closest cue,
            // and it turns every glass surface solid.
            val solidGlass = androidx.compose.runtime.remember {
                runCatching { android.provider.Settings.Secure.getInt(contentResolver, "high_text_contrast_enabled", 0) == 1 }.getOrDefault(false)
            }
            PrayerHelperTheme(reducedMotion = reduceMotion) {
              CompositionLocalProvider(app.prayerhelper.android.core.designsystem.LocalGlassOpaque provides solidGlass) {
                // The user's own text size is applied on top of the phone's font size.
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * textScale)) {
                    when (lock) {
                        AppLock.State.UNKNOWN -> Unit
                        AppLock.State.LOCKED -> LockScreen()
                        AppLock.State.OPEN -> PrayerHelperApp()
                    }
                }
              }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val settings = EntryPointAccessors.fromApplication(applicationContext, DataEntryPoint::class.java).settings()
        lifecycleScope.launch {
            AppLock.onStarted(settings.current().appLockEnabled, AppLock.isDeviceSecure(this@MainActivity))
        }
    }

    override fun onStop() {
        AppLock.onStopped()
        super.onStop()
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
