package app.prayerhelper.android

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.prayerhelper.android.core.data.PrayerPointResult
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.di.DataEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Steps used by scripts/device-data-checks.sh on CI emulators to check the app's
 * REAL stored data across a device restart and through Android backup/restore.
 * Skipped in normal test runs (they need the script to set up each step).
 */
@RunWith(AndroidJUnit4::class)
class DeviceDataChecks {

    private val arguments = InstrumentationRegistry.getArguments()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val data: DataEntryPoint get() = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)

    @Before fun onlyWhenRunByTheScript() {
        assumeTrue("Run by scripts/device-data-checks.sh only", arguments.getString("deviceChecks") == "true")
    }

    @Test
    fun seedPrayerData() = runBlocking<Unit> {
        val points = data.prayerPoints()
        val active = points.active()
            ?: (points.create(REQUEST, PrayerTheme.PROVISION_AND_WORK) as PrayerPointResult.Success).prayerPoint
        assertEquals(REQUEST, active.text)
        if (data.journal().entries(active.id).none { it.text == JOURNAL }) data.journal().add(active.id, JOURNAL)
        assertTrue(data.profile().setFirstName(NAME))
        data.settings().setSnoozeMinutes(15)
        data.settings().setIncludePrayerDataInBackup(true)
    }

    @Test
    fun verifyPrayerDataPresent() = runBlocking<Unit> {
        val active = data.prayerPoints().active()
        assertEquals(REQUEST, active?.text)
        assertEquals(listOf(JOURNAL), data.journal().entries(active!!.id).map { it.text })
        assertEquals(NAME, data.profile().firstName())
        assertEquals(15, data.settings().current().snoozeMinutes)
    }

    /** After a restore: prayer data present only if it was backed up; settings if any backup ran. */
    @Test
    fun verifyAfterRestore() = runBlocking<Unit> {
        val expectPrayerData = arguments.getString("expectPrayerData").toBoolean()
        val expectSettings = arguments.getString("expectSettings").toBoolean()
        if (expectPrayerData) {
            verifyPrayerDataPresent()
        } else {
            assertNull("prayer data must NOT have been restored", data.prayerPoints().active())
            assertNull("the first name must NOT have been restored", data.profile().firstName())
        }
        assertEquals(if (expectSettings) 15 else 10, data.settings().current().snoozeMinutes)
    }

    @Test
    fun setBackupSwitch() = runBlocking<Unit> {
        data.settings().setIncludePrayerDataInBackup(arguments.getString("switchOff") != "true")
    }

    @Test
    fun verifyDatabaseHealthy() = runBlocking<Unit> {
        val report = data.health().check()
        assertTrue("database check: $report", report.isHealthy)
    }

    private companion object {
        const val REQUEST = "Device check: provision for my family"
        const val JOURNAL = "Device check: Lord, I trust You."
        const val NAME = "DeviceCheck"
    }
}
