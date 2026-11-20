package app.prayerhelper.android

import android.app.Application
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.notifications.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Application entry point. Hilt sets up dependency injection from here. */
@HiltAndroidApp
class PrayerHelperApplication : Application() {

    @Inject lateinit var dataStartup: DataStartup
    @Inject lateinit var reminders: ReminderScheduler
    @Inject lateinit var prayerPoints: PrayerPointRepository
    @Inject lateinit var settings: SettingsRepository

    /** Work that should outlive any single screen. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // If the app was closed in the middle of a session with Do Not Disturb on, put it back.
        runCatching { app.prayerhelper.android.dnd.DoNotDisturb(this).restore() }
        applicationScope.launch {
            dataStartup.run()
            // Set the reminders now, and again whenever the request or the schedule changes.
            combine(prayerPoints.activePrayerPoint, settings.settings.map { Triple(it.scheduleBackupCopy, it.remindersEnabled, it.reminderStyle) }.distinctUntilChanged()) { _, _ -> }
                .collect { runCatching { reminders.reschedule() } }
        }
    }
}
