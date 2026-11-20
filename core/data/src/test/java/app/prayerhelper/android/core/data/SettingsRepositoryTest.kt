package app.prayerhelper.android.core.data

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.data.settings.ReminderStyle
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.data.settings.UserSettings
import app.prayerhelper.android.core.domain.SessionTimerSettings
import app.prayerhelper.android.core.domain.SessionType
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** Group B settings (DataStore). */
@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {

    @get:Rule val folder = TemporaryFolder()
    private lateinit var app: StoredApp

    @Before fun setUp() { app = StoredApp(folder.newFolder(), TestTimeSource(at(TUE, "09:00"))) }
    @After fun tearDown() = app.close()

    @Test
    fun `defaults match the approved decisions`() = runBlocking<Unit> {
        val settings = app.settings.current()
        assertEquals(UserSettings(), settings)
        assertEquals(ReminderStyle.PERSISTENT, settings.reminderStyle) // the default since Milestone 9
        assertTrue(settings.remindersEnabled)
        assertEquals(10, settings.snoozeMinutes)
        assertEquals(Duration.ofMinutes(5), settings.timers.stillnessFor(SessionType.MORNING))
        assertEquals(true, settings.includePrayerDataInBackup)
        assertEquals(null, settings.translation)
    }

    @Test
    fun `every setting is saved and survives a restart`() = runBlocking<Unit> {
        val timers = SessionTimerSettings(
            stillness = SessionTimerSettings.DEFAULT_STILLNESS + (SessionType.MORNING to Duration.ofMinutes(12)),
        )
        app.settings.setReminderStyle(ReminderStyle.GENTLE)
        app.settings.setRemindersEnabled(false)
        app.settings.setSnoozeMinutes(15)
        app.settings.setTimers(timers)
        app.settings.setTranslation(BibleTranslation.BSB)
        app.settings.setMotionEffectsEnabled(false)
        app.settings.setReducedMotion(true)
        app.settings.setTextScale(1.3f)
        app.settings.setIncludePrayerDataInBackup(false)
        app.settings.setOnboardingComplete(true)

        app.restart()

        val saved = app.settings.current()
        assertEquals(ReminderStyle.GENTLE, saved.reminderStyle)
        assertFalse(saved.remindersEnabled)
        assertEquals(15, saved.snoozeMinutes)
        assertEquals(timers, saved.timers)
        assertEquals(BibleTranslation.BSB, saved.translation)
        assertEquals(false, saved.motionEffectsEnabled)
        assertEquals(true, saved.reducedMotion)
        assertEquals(1.3f, saved.textScale)
        assertEquals(false, saved.includePrayerDataInBackup)
        assertEquals(true, saved.onboardingComplete)
    }

    @Test
    fun `invalid values are refused`() {
        assertThrows(IllegalArgumentException::class.java) { runBlocking { app.settings.setSnoozeMinutes(7) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { app.settings.setTextScale(3f) } }
    }

    @Test
    fun `a damaged settings file falls back to defaults without touching prayer data`() = runBlocking<Unit> {
        val file = folder.newFile("broken.preferences_pb")
        file.writeBytes(byteArrayOf(0x7f, 0x01, 0x02, 0x03, 0x04, 0x05))
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val store = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = scope,
            produceFile = { file },
        )
        assertEquals(UserSettings(), SettingsRepository(store).current())
        scope.cancel()
    }
}
