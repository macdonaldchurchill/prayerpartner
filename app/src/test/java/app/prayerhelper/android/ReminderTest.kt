package app.prayerhelper.android

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.TimeSource
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.domain.PrayerCalendar
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.core.domain.StageResult
import app.prayerhelper.android.core.domain.StartResult
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.notifications.ReminderChannels
import app.prayerhelper.android.notifications.ReminderReceiver
import app.prayerhelper.android.notifications.ReminderScheduler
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

private val LAGOS_ZONE: ZoneId = ZoneId.of("Africa/Lagos")
private val LONDON_ZONE: ZoneId = ZoneId.of("Europe/London")
private val REMINDER_DAY: LocalDate = LocalDate.of(2026, 11, 17)

private class ReminderClock(var instant: Instant, var currentZone: ZoneId = LAGOS_ZONE) : TimeSource {
    override fun now() = instant
    override fun zone() = currentZone
    fun set(time: String, day: LocalDate = REMINDER_DAY) {
        instant = PrayerCalendar.resolve(LocalDateTime.of(day, LocalTime.parse(time)), currentZone)
    }
}

private fun at(time: String, zone: ZoneId = LAGOS_ZONE, day: LocalDate = REMINDER_DAY): Instant =
    PrayerCalendar.resolve(LocalDateTime.of(day, LocalTime.parse(time)), zone)

/** Milestone 7: Gentle reminders: scheduling, skipping, rescheduling, and showing the notification. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ReminderTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val clock = ReminderClock(at("05:00"))
    private lateinit var folder: File
    private lateinit var scope: CoroutineScope
    private lateinit var database: PrayerHelperDatabase
    private lateinit var days: PrayerDayRepository
    private lateinit var points: PrayerPointRepository
    private lateinit var scheduler: ReminderScheduler
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))

    @Before fun open() {
        folder = File(context.cacheDir, "reminder-test-${System.nanoTime()}").apply { mkdirs() }
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        database = PrayerHelperDatabase.open(context, File(folder, "db").path)
        val settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(folder, "s.preferences_pb") }))
        days = PrayerDayRepository(database, settings, clock)
        points = PrayerPointRepository(database, days, clock)
        scheduler = ReminderScheduler(context, days, points, settings, clock).also { it.requestCodeOffset = 1000 }
        clearAlarms() // the app itself may have set reminders at start-up
        runBlocking { points.create("Please guide our family.", PrayerTheme.FAMILY_AND_RELATIONSHIPS) }
    }

    @After fun close() {
        database.close(); scope.cancel(); folder.deleteRecursively()
    }

    private fun clearAlarms() {
        val manager = context.getSystemService(AlarmManager::class.java)
        alarms.scheduledAlarms.forEach { it.operation?.let { op -> manager.cancel(op) } }
    }

    private fun nextAlarm() = alarms.peekNextScheduledAlarm()
    private fun nextAlarmType() = shadowOf(nextAlarm()!!.operation).savedIntent.getStringExtra(ReminderReceiver.EXTRA_TYPE)

    private suspend fun pray(type: SessionType) {
        val key = (days.startSession(type) as StartResult.Started).progress.key
        while (true) {
            val stage = days.records().inProgress.first { it.key == key }.currentStage!!
            if (stage == SessionStage.STILLNESS) days.recordStillness(key, Duration.ofMinutes(5))
            if (days.completeStage(key, stage) is StageResult.SessionFinished) return
        }
    }

    @Test fun the_next_reminder_is_set_for_the_local_time_and_creates_the_channel() = runBlocking {
        scheduler.reschedule()
        assertEquals(at("06:00"), Instant.ofEpochMilli(nextAlarm()!!.triggerAtMs))
        assertEquals("MORNING", nextAlarmType())
        assertNotNull(context.getSystemService(NotificationManager::class.java).getNotificationChannel(ReminderChannels.GENTLE))
        assertNotNull(context.getSystemService(NotificationManager::class.java).getNotificationChannel(ReminderChannels.PERSISTENT))
        assertEquals(1, alarms.scheduledAlarms.size)
    }

    @Test fun reminders_follow_the_day_morning_then_afternoon_then_evening() = runBlocking {
        val seen = listOf("12:00" to "AFTERNOON", "13:30" to "EVENING")
        seen.forEach { (time, type) ->
            clock.set(time); scheduler.reschedule()
            assertEquals(type, nextAlarmType())
        }
    }

    @Test fun ce29_a_session_already_prayed_gets_no_reminder() = runBlocking {
        clock.set("12:40") // the afternoon session is open; its reminder is at 13:00
        scheduler.reschedule()
        assertEquals("AFTERNOON", nextAlarmType())
        pray(SessionType.AFTERNOON)
        scheduler.reschedule()
        assertEquals("EVENING", nextAlarmType())
        assertEquals(at("21:00"), Instant.ofEpochMilli(nextAlarm()!!.triggerAtMs))
    }

    @Test fun ce29_changing_a_reminder_time_moves_the_alarm_to_the_new_local_time() = runBlocking {
        scheduler.reschedule()
        assertEquals(at("06:00"), Instant.ofEpochMilli(nextAlarm()!!.triggerAtMs))
        days.changeSchedule(PrayerSchedule().withReminder(SessionType.MORNING, LocalTime.of(7, 30)))
        scheduler.reschedule()
        assertEquals(1, alarms.scheduledAlarms.size)
        assertEquals(at("07:30"), Instant.ofEpochMilli(nextAlarm()!!.triggerAtMs))
    }

    @Test fun a_changed_time_zone_moves_the_alarm_to_the_same_local_time_there() = runBlocking {
        clock.set("04:00")
        scheduler.reschedule()
        assertEquals(at("06:00", LAGOS_ZONE), Instant.ofEpochMilli(nextAlarm()!!.triggerAtMs))
        clock.currentZone = LONDON_ZONE // travelling: 03:00 Z is now 03:00 local
        scheduler.reschedule()
        assertEquals(at("06:00", LONDON_ZONE), Instant.ofEpochMilli(nextAlarm()!!.triggerAtMs))
    }

    @Test fun no_reminders_are_set_before_there_is_a_prayer_request() = runBlocking {
        points.close(points.active()!!.id)
        scheduler.reschedule()
        assertNull(nextAlarm())
    }

    @Test fun without_exact_alarm_permission_reminders_still_arrive_within_a_window() = runBlocking {
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertEquals(ReminderScheduler.Timing.APPROXIMATE, scheduler.timing())
        scheduler.reschedule()
        assertNotNull(nextAlarm())
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        assertEquals(ReminderScheduler.Timing.EXACT, scheduler.timing())
    }

    @Test fun the_reminder_stays_quiet_for_a_prayed_or_running_session_but_not_otherwise() {
        assertFalse(ReminderReceiver.shouldShow(SessionStatus.COMPLETED, isTest = false))
        assertFalse(ReminderReceiver.shouldShow(SessionStatus.IN_PROGRESS, isTest = false))
        assertTrue(ReminderReceiver.shouldShow(SessionStatus.OPEN, isTest = false))
        assertTrue(ReminderReceiver.shouldShow(SessionStatus.UPCOMING, isTest = false))
        assertTrue(ReminderReceiver.shouldShow(SessionStatus.COMPLETED, isTest = true))
    }

    private fun waitFor(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition() && System.currentTimeMillis() < end) {
            shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(50)
        }
        assertTrue("Timed out waiting for $what: " + org.robolectric.shadows.ShadowLog.getLogs().takeLast(4).joinToString { it.tag + ":" + it.msg + (it.throwable?.toString() ?: "") }, condition())
    }

    @Test fun when_the_alarm_fires_the_reminder_notification_is_shown() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val manager = context.getSystemService(NotificationManager::class.java)
        runBlocking { ReminderReceiver().deliver(context, SessionType.MORNING, isTest = true) }
        waitFor("the reminder notification") { shadowOf(manager).allNotifications.isNotEmpty() }
        val posted = shadowOf(manager).allNotifications.single()
        assertEquals("Morning prayer: time to pray", posted.extras.getString("android.title"))
        assertEquals(ReminderChannels.PERSISTENT, posted.channelId) // Persistent is the default style
        assertNotNull(posted.contentIntent) // tapping opens the app
    }

    @Test fun after_a_restart_the_reminder_alarm_is_set_again() {
        val data = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)
        runBlocking { if (data.prayerPoints().active() == null) data.prayerPoints().create("Please guide us.", PrayerTheme.OTHER) }
        clearAlarms()
        context.sendBroadcast(Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(context.packageName))
        waitFor("the alarm after boot") { alarms.scheduledAlarms.isNotEmpty() }
        assertEquals(1, alarms.scheduledAlarms.size)
    }
}
