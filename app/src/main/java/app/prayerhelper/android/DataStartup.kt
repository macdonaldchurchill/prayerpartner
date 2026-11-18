package app.prayerhelper.android

import android.util.Log
import app.prayerhelper.android.core.data.DatabaseHealth
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.backup.BackupStatusStore
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs once each time the app starts (off the main thread):
 * 1. If Android has just restored the app from a backup, note it (reminders are
 *    rescheduled from Milestone 7).
 * 2. Check the database: integrity, valid references and one active prayer point.
 * 3. Record "Not prayed" sessions for prayer days that ended while the app was closed.
 */
@Singleton
class DataStartup @Inject constructor(
    private val health: DatabaseHealth,
    private val prayerDays: PrayerDayRepository,
    private val backupStatus: BackupStatusStore,
) {
    suspend fun run() {
        runCatching {
            backupStatus.consumeRestoredMarker()?.let { Log.i(TAG, "App data was restored from a backup at $it") }
            val report = health.check()
            if (!report.isHealthy) Log.e(TAG, "Database check found a problem: $report")
            prayerDays.closeEndedDays()
        }.onFailure { Log.e(TAG, "Start-up data checks failed", it) }
    }

    private companion object {
        const val TAG = "PrayerData"
    }
}
