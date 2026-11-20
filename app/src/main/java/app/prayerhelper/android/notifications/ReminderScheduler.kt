package app.prayerhelper.android.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.TimeSource
import app.prayerhelper.android.core.data.settings.ReminderStyle
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.domain.PrayerCalendar
import app.prayerhelper.android.core.domain.SessionType
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Why a reminder notification is being shown. */
enum class ReminderKind { REMIND, REALERT, SNOOZE, FOLLOW_UP }

enum class RescheduleResult { SCHEDULED, NOT_LATER_TODAY }

/**
 * Schedules the prayer reminders (plan section 5) as Android alarms at local wall-clock times:
 * exact where Android allows it, otherwise inside a ten-minute window after the time (never early).
 *
 * Three alarms can be pending: the next scheduled reminder, the next "nudge" (a Persistent re-alert,
 * a snooze or a rescheduled-for-today reminder), and a follow-up for an unfinished session.
 * [reschedule] re-sets the next scheduled reminder; it runs at app start, when the request, schedule
 * or settings change, after a session, and after a restart, app update, clock or time-zone change.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val prayerDays: PrayerDayRepository,
    private val prayerPoints: PrayerPointRepository,
    private val settings: SettingsRepository,
    private val time: TimeSource,
) {
    private val alarms: AlarmManager = context.getSystemService(AlarmManager::class.java)
    private val state = ReminderState(context)
    private val lock = Mutex()

    /** Tests that run a second scheduler beside the app's own use separate alarm slots. */
    internal var requestCodeOffset: Int = 0

    /** What the user needs to know about how reliably reminders will arrive. */
    enum class Timing { EXACT, APPROXIMATE }

    fun timing(): Timing =
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) Timing.EXACT else Timing.APPROXIMATE

    suspend fun reschedule() = lock.withLock {
        ReminderChannels.create(context)
        cancel(MAIN_CODE)
        val current = settings.current()
        if (!current.remindersEnabled) { // the off switch: nothing at all is pending
            cancel(NUDGE_CODE); cancel(FOLLOW_UP_CODE)
            return@withLock
        }
        if (prayerPoints.active() == null) return@withLock // nothing to pray for yet
        // Only the next reminder is kept as an alarm; the receiver sets the one after it.
        prayerDays.upcomingReminders().firstOrNull()?.let { set(it.type, it.at, MAIN_CODE, ReminderKind.REMIND, 0, false) }
    }

    /** Test builds: a reminder for [type] in [delay], through the real alarm path. */
    fun scheduleTest(type: SessionType, delay: Duration) {
        set(type, time.now().plus(delay), TEST_CODE, ReminderKind.REMIND, 0, true)
    }

    /** Persistent style: the next re-alert (or the first one after a snooze), replacing any pending nudge. */
    fun scheduleNudge(type: SessionType, kind: ReminderKind, index: Int, after: Duration) {
        set(type, time.now().plus(after), NUDGE_CODE, kind, index, false)
    }

    /** "Snooze": remind again after the user's snooze length. */
    suspend fun snooze(type: SessionType) {
        scheduleNudge(type, ReminderKind.SNOOZE, 0, Duration.ofMinutes(settings.current().snoozeMinutes.toLong()))
    }

    /** "Reschedule (today)": remind at [at] later today. Refused if that is not later in the current prayer day. */
    suspend fun rescheduleToday(type: SessionType, at: LocalTime): RescheduleResult {
        val zone = time.zone()
        val now = time.now()
        val today = now.atZone(zone).toLocalDate()
        val instant = PrayerCalendar.resolve(LocalDateTime.of(today, at), zone)
        if (!instant.isAfter(now) || prayerDays.prayerDayOf(instant) != prayerDays.currentPrayerDay()) return RescheduleResult.NOT_LATER_TODAY
        set(type, instant, NUDGE_CODE, ReminderKind.SNOOZE, 0, false)
        return RescheduleResult.SCHEDULED
    }

    /** "Dismiss for today": no more alerts for [type] until its next prayer day. */
    suspend fun dismissToday(type: SessionType) {
        state.dismiss(prayerDays.currentPrayerDay(), type)
        cancel(NUDGE_CODE)
        cancel(FOLLOW_UP_CODE)
    }

    suspend fun isDismissedToday(type: SessionType): Boolean = state.isDismissed(prayerDays.currentPrayerDay(), type)

    /** Persistent style: a nudge if a session is left unfinished. */
    suspend fun scheduleFollowUp(type: SessionType) {
        val current = settings.current()
        if (current.remindersEnabled && current.reminderStyle == ReminderStyle.PERSISTENT) {
            set(type, time.now().plus(FOLLOW_UP_DELAY), FOLLOW_UP_CODE, ReminderKind.FOLLOW_UP, 0, false)
        }
    }

    fun cancelFollowUp() = cancel(FOLLOW_UP_CODE)

    private fun set(type: SessionType, at: Instant, code: Int, kind: ReminderKind, index: Int, testReminder: Boolean) {
        val intent = pendingIntent(type, at, code, kind, index, testReminder)
        val millis = at.toEpochMilli()
        if (timing() == Timing.EXACT) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        } else {
            alarms.setWindow(AlarmManager.RTC_WAKEUP, millis, INEXACT_WINDOW.toMillis(), intent)
        }
    }

    private fun cancel(code: Int) {
        alarms.cancel(pendingIntent(SessionType.MORNING, Instant.EPOCH, code, ReminderKind.REMIND, 0, false))
    }

    private fun pendingIntent(type: SessionType, at: Instant, code: Int, kind: ReminderKind, index: Int, testReminder: Boolean): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
            .putExtra(ReminderReceiver.EXTRA_TYPE, type.name)
            .putExtra(ReminderReceiver.EXTRA_AT, at.toEpochMilli())
            .putExtra(ReminderReceiver.EXTRA_KIND, kind.name)
            .putExtra(ReminderReceiver.EXTRA_INDEX, index)
            .putExtra(ReminderReceiver.EXTRA_TEST, testReminder)
        return PendingIntent.getBroadcast(context, code + requestCodeOffset, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        private const val MAIN_CODE = 7100
        private const val NUDGE_CODE = 7101
        private const val FOLLOW_UP_CODE = 7102
        private const val TEST_CODE = 7199
        private val INEXACT_WINDOW: Duration = Duration.ofMinutes(10)

        /** Persistent style: up to three re-alerts, ten minutes apart. */
        const val MAX_REALERTS = 3
        val REALERT_EVERY: Duration = Duration.ofMinutes(10)
        val FOLLOW_UP_DELAY: Duration = Duration.ofMinutes(30)
    }
}
