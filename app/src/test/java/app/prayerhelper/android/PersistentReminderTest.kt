package app.prayerhelper.android

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.TimeSource
import app.prayerhelper.android.core.data.settings.ReminderStyle
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.domain.PrayerCalendar
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.notifications.ReminderActionReceiver
import app.prayerhelper.android.notifications.ReminderChannels
import app.prayerhelper.android.notifications.ReminderKind
import app.prayerhelper.android.notifications.ReminderReceiver
import app.prayerhelper.android.notifications.ReminderScheduler
import app.prayerhelper.android.notifications.RescheduleResult
import dagger.hilt.android.EntryPointAccessors
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

private val ZONE: ZoneId = ZoneId.of("Africa/Lagos")
private val DAY: LocalDate = LocalDate.of(2026, 11, 17)

private class PersistentClock(var instant: Instant) : TimeSource {
    override fun now() = instant
    override fun zone() = ZONE
    fun set(time: String) { instant = PrayerCalendar.resolve(LocalDateTime.of(DAY, LocalTime.parse(time)), ZONE) }
}

/** Milestone 9: Persistent reminders: re-alerts, Snooze, Later today, Dismiss for today, follow-up, off switch. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PersistentReminderTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val data get() = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)
    private val alarmManager get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val notifications get() = shadowOf(context.getSystemService(NotificationManager::class.java))

    @Before fun grant() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        runBlocking {
            data.prayerPoints().create("Please guide our family.", PrayerTheme.FAMILY_AND_RELATIONSHIPS)
            data.settings().setReminderStyle(ReminderStyle.PERSISTENT)
        }
        clearAlarms()
    }

    /** Removes every pending alarm (the shadow's list is a copy, so each one is cancelled). */
    private fun clearAlarms() {
        val manager = context.getSystemService(AlarmManager::class.java)
        alarmManager.scheduledAlarms.forEach { it.operation?.let { op -> manager.cancel(op) } }
    }

    private fun extras(alarm: ShadowAlarmManager.ScheduledAlarm) = shadowOf(alarm.operation).savedIntent
    private fun nudges() = alarmManager.scheduledAlarms.filter {
        extras(it).getStringExtra(ReminderReceiver.EXTRA_KIND) != ReminderKind.REMIND.name
    }

    // ---- What a reminder does, decided from the situation ----

    @Test fun the_decision_follows_the_rules() {
        fun d(kind: ReminderKind, status: SessionStatus, persistent: Boolean = true, dismissed: Boolean = false, onScreen: Boolean = false) =
            ReminderReceiver.decide(kind, status, persistent, dismissed, onScreen, isTest = false)
        assertTrue(d(ReminderKind.REMIND, SessionStatus.OPEN))
        assertTrue(d(ReminderKind.REALERT, SessionStatus.OPEN))
        assertFalse(d(ReminderKind.REALERT, SessionStatus.COMPLETED)) // prayed: the re-alerts stop
        assertFalse(d(ReminderKind.REALERT, SessionStatus.OPEN, dismissed = true)) // Dismiss for today
        assertFalse(d(ReminderKind.REMIND, SessionStatus.OPEN, onScreen = true)) // quiet during a session
        assertTrue(d(ReminderKind.FOLLOW_UP, SessionStatus.IN_PROGRESS)) // started but unfinished
        assertFalse(d(ReminderKind.FOLLOW_UP, SessionStatus.COMPLETED))
        assertFalse(d(ReminderKind.FOLLOW_UP, SessionStatus.IN_PROGRESS, onScreen = true))
        assertFalse(d(ReminderKind.FOLLOW_UP, SessionStatus.IN_PROGRESS, persistent = false))
        assertTrue(ReminderReceiver.decide(ReminderKind.REMIND, SessionStatus.COMPLETED, true, true, true, isTest = true))
    }

    // ---- Notification content and re-alerts ----

    @Test fun a_persistent_reminder_has_three_actions_and_comes_back_in_ten_minutes() = runBlocking {
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = true)
        val posted = notifications.allNotifications.single()
        assertEquals(ReminderChannels.PERSISTENT, posted.channelId)
        assertEquals(
            listOf("Snooze 10 min", "Later today", "Dismiss for today"),
            posted.actions.map { it.title.toString() },
        )
        val next = nudges().single()
        assertEquals(ReminderKind.REALERT.name, extras(next).getStringExtra(ReminderReceiver.EXTRA_KIND))
        assertEquals(1, extras(next).getIntExtra(ReminderReceiver.EXTRA_INDEX, -1))
        val inMillis = next.triggerAtMs - System.currentTimeMillis()
        assertTrue("re-alert in $inMillis ms", inMillis in 9 * 60_000..10 * 60_000 + 5_000)
    }

    @Test fun re_alerts_stop_after_the_third() = runBlocking {
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = true, kind = ReminderKind.REALERT, index = 2)
        assertEquals(3, extras(nudges().single()).getIntExtra(ReminderReceiver.EXTRA_INDEX, -1))
        clearAlarms()
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = true, kind = ReminderKind.REALERT, index = 3)
        assertEquals(emptyList<Any>(), nudges())
    }

    @Test fun a_gentle_reminder_is_one_quiet_notification_with_no_actions_and_no_re_alerts() = runBlocking {
        data.settings().setReminderStyle(ReminderStyle.GENTLE)
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = true)
        val posted = notifications.allNotifications.single()
        assertEquals(ReminderChannels.GENTLE, posted.channelId)
        assertTrue(posted.actions.isNullOrEmpty())
        assertEquals(emptyList<Any>(), nudges())
    }

    // ---- The buttons ----

    @Test fun snooze_removes_the_notification_and_reminds_again_after_the_chosen_length() = runBlocking {
        data.settings().setSnoozeMinutes(15)
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = true)
        ReminderActionReceiver().handle(context, SessionType.MORNING, ReminderActionReceiver.ACTION_SNOOZE)
        assertTrue(notifications.allNotifications.isEmpty())
        val snooze = nudges().single() // the pending re-alert was replaced by the snooze
        assertEquals(ReminderKind.SNOOZE.name, extras(snooze).getStringExtra(ReminderReceiver.EXTRA_KIND))
        val inMillis = snooze.triggerAtMs - System.currentTimeMillis()
        assertTrue("snooze in $inMillis ms", inMillis in 14 * 60_000..15 * 60_000 + 5_000)
    }

    @Test fun dismiss_for_today_stops_every_further_alert_for_that_session() = runBlocking {
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = true)
        ReminderActionReceiver().handle(context, SessionType.MORNING, ReminderActionReceiver.ACTION_DISMISS)
        assertTrue(notifications.allNotifications.isEmpty())
        assertEquals(emptyList<Any>(), nudges())
        // A later alert for the same session the same day stays quiet; another session is unaffected.
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = false, kind = ReminderKind.REALERT, index = 1)
        assertTrue(notifications.allNotifications.isEmpty())
        assertTrue(data.reminders().isDismissedToday(SessionType.MORNING))
        assertFalse(data.reminders().isDismissedToday(SessionType.EVENING))
    }

    @Test fun the_off_switch_clears_every_pending_alarm_and_nothing_is_shown() = runBlocking {
        data.reminders().reschedule()
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = true)
        assertTrue(alarmManager.scheduledAlarms.isNotEmpty())
        data.settings().setRemindersEnabled(false)
        data.reminders().reschedule()
        assertEquals(emptyList<Any>(), alarmManager.scheduledAlarms.toList())
        notificationsClear()
        ReminderReceiver().deliver(context, SessionType.MORNING, isTest = false)
        assertTrue(notifications.allNotifications.isEmpty())
    }

    private fun notificationsClear() = context.getSystemService(NotificationManager::class.java).cancelAll()

    // ---- Later today and follow-up, with a controlled clock ----

    private val clock = PersistentClock(PrayerCalendar.resolve(LocalDateTime.of(DAY, LocalTime.parse("05:00")), ZONE))
    private fun scheduler(): ReminderScheduler {
        val folder = File(context.cacheDir, "persistent-${System.nanoTime()}").apply { mkdirs() }
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val database = PrayerHelperDatabase.open(context, File(folder, "db").path)
        val settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(folder, "s.preferences_pb") }))
        val days = PrayerDayRepository(database, settings, clock)
        val points = PrayerPointRepository(database, days, clock)
        runBlocking { points.create("Please guide us.", PrayerTheme.OTHER) }
        scopes += scope; databases += database
        this.settings = settings
        return ReminderScheduler(context, days, points, settings, clock).also { it.requestCodeOffset = 1000 }
    }
    private val scopes = mutableListOf<CoroutineScope>()
    private val databases = mutableListOf<PrayerHelperDatabase>()
    private lateinit var settings: SettingsRepository

    @After fun cleanUp() { databases.forEach { it.close() }; scopes.forEach { it.cancel() } }

    @Test fun later_today_sets_a_reminder_at_the_chosen_local_time_and_refuses_the_past() = runBlocking {
        val scheduler = scheduler()
        assertEquals(RescheduleResult.NOT_LATER_TODAY, scheduler.rescheduleToday(SessionType.MORNING, LocalTime.of(4, 0)))
        assertEquals(emptyList<Any>(), nudges())
        assertEquals(RescheduleResult.SCHEDULED, scheduler.rescheduleToday(SessionType.MORNING, LocalTime.of(7, 30)))
        val alarm = nudges().single()
        assertEquals(PrayerCalendar.resolve(LocalDateTime.of(DAY, LocalTime.of(7, 30)), ZONE), Instant.ofEpochMilli(alarm.triggerAtMs))
    }

    @Test fun an_unfinished_session_gets_one_follow_up_in_thirty_minutes_only_in_persistent_style() = runBlocking {
        val scheduler = scheduler()
        settings.setReminderStyle(ReminderStyle.PERSISTENT)
        scheduler.scheduleFollowUp(SessionType.AFTERNOON)
        val alarm = nudges().single()
        assertEquals(ReminderKind.FOLLOW_UP.name, extras(alarm).getStringExtra(ReminderReceiver.EXTRA_KIND))
        assertEquals(clock.instant.plus(Duration.ofMinutes(30)), Instant.ofEpochMilli(alarm.triggerAtMs))
        scheduler.cancelFollowUp()
        assertEquals(emptyList<Any>(), nudges())
        settings.setReminderStyle(ReminderStyle.GENTLE)
        scheduler.scheduleFollowUp(SessionType.AFTERNOON)
        assertEquals(emptyList<Any>(), nudges())
    }
}
