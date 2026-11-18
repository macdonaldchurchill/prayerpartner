package app.prayerhelper.android.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.domain.PrayerTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseHealthTest {

    @get:Rule val folder = TemporaryFolder()
    private lateinit var app: StoredApp

    @Before fun setUp() { app = StoredApp(folder.newFolder(), TestTimeSource(at(TUE, "09:00"))) }
    @After fun tearDown() = app.close()

    @Test
    fun `a database with prayer records passes every integrity check`() = runBlocking<Unit> {
        val id = (app.prayerPoints.create("Provision", PrayerTheme.PROVISION_AND_WORK) as PrayerPointResult.Success).prayerPoint.id
        app.journal.add(id, "Thank You, Lord.")
        val report = DatabaseHealth(app.database).check()
        assertEquals("ok", report.integrityCheck)
        assertEquals(0, report.foreignKeyViolations)
        assertEquals(1, report.activePrayerPoints)
        assertTrue(report.isHealthy)
    }
}
