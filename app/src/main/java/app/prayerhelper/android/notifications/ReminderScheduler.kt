package app.prayerhelper.android.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.TimeSource
import app.prayerhelper.android.core.domain.SessionType
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Schedules the Gentle reminders (plan section 5, Milestone 7) as Android alarms at
 * local wall-clock times: exact where Android allows it, otherwise inside a ten-minute
 * window after the time (never early). Only the next reminder is kept as an alarm, and never one for
 * a session already prayed or in progress; each time one fires the next is set.
 *
 * [reschedule] is safe to call at any time: it cancels the old alarms and sets the
 * next one. It runs at app start, when the request, schedule or settings change,
 * after a session, and after a reboot, app update, clock change or time-zone change.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val prayerDays: PrayerDayRepository,
    private val prayerPoints: PrayerPointRepository,
    private val time: TimeSource,
) {
    private val alarms: AlarmManager = context.getSystemService(AlarmManager::class.java)
    private val lock = Mutex()

    /** What the user needs to know about how reliably reminders will arrive. */
    enum class Timing { EXACT, APPROXIMATE }

    fun timing(): Timing =
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) Timing.EXACT else Timing.APPROXIMATE

    suspend fun reschedule() = lock.withLock {
        ReminderChannels.create(context)
        cancel(REQUEST_CODE)
        if (prayerPoints.active() == null) return@withLock // nothing to pray for yet
        // Only the next reminder is kept as an alarm; the receiver sets the one after it.
        prayerDays.upcomingReminders().firstOrNull()?.let { schedule(it.type, it.at, REQUEST_CODE, false) }
    }

    /** Test builds: a reminder for [type] in [delay], through the real alarm path. */
    fun scheduleTest(type: SessionType, delay: Duration) {
        schedule(type, time.now().plus(delay), TEST_CODE, true)
    }

    private fun schedule(type: SessionType, at: Instant, code: Int, testReminder: Boolean) {
        val intent = pendingIntent(type, at, code, testReminder)
        val millis = at.toEpochMilli()
        if (timing() == Timing.EXACT) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        } else {
            alarms.setWindow(AlarmManager.RTC_WAKEUP, millis, INEXACT_WINDOW.toMillis(), intent)
        }
    }

    private fun cancel(code: Int) {
        alarms.cancel(pendingIntent(SessionType.MORNING, Instant.EPOCH, code, false))
    }

    private fun pendingIntent(type: SessionType, at: Instant, code: Int, testReminder: Boolean): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
            .putExtra(ReminderReceiver.EXTRA_TYPE, type.name)
            .putExtra(ReminderReceiver.EXTRA_AT, at.toEpochMilli())
            .putExtra(ReminderReceiver.EXTRA_TEST, testReminder)
        return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        private const val REQUEST_CODE = 7100
        private const val TEST_CODE = 7199
        private val INEXACT_WINDOW: Duration = Duration.ofMinutes(10)
    }
}
