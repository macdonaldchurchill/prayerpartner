package app.prayerhelper.android.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.domain.JourneyStatus
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionKey
import app.prayerhelper.android.core.domain.SessionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** Prayer requests, journeys, testimonies, journal and profile (rules R1–R4, D19–D21, D23). */
@RunWith(AndroidJUnit4::class)
class PrayerPointRepositoryTest {

    @get:Rule val folder = TemporaryFolder()
    private val time = TestTimeSource(at(TUE, "09:00"))
    private lateinit var app: StoredApp

    @Before fun setUp() { app = StoredApp(folder.newFolder(), time) }
    @After fun tearDown() = app.close()

    private suspend fun createActive(text: String = "Healing for my mother"): Long =
        (app.prayerPoints.create(text, PrayerTheme.HEALING_AND_HEALTH) as PrayerPointResult.Success).prayerPoint.id

    @Test
    fun `R1 - a second active prayer point is rejected`() = runBlocking<Unit> {
        createActive()
        assertEquals(PrayerPointResult.AlreadyActive, app.prayerPoints.create("Another request", PrayerTheme.OTHER))
        assertEquals("Healing for my mother", app.prayerPoints.active()!!.text)
    }

    @Test
    fun `the request is trimmed and must be 1 to 500 characters`() = runBlocking<Unit> {
        assertEquals(PrayerPointResult.InvalidText, app.prayerPoints.create("   ", PrayerTheme.OTHER))
        assertEquals(PrayerPointResult.InvalidText, app.prayerPoints.create("x".repeat(501), PrayerTheme.OTHER))
        val created = app.prayerPoints.create("  ${"x".repeat(500)}  ", PrayerTheme.OTHER) as PrayerPointResult.Success
        assertEquals(500, created.prayerPoint.text.length)
    }

    @Test
    fun `the journey starts on the current prayer day, even after midnight`() = runBlocking<Unit> {
        time.set(WED, "01:30") // still Tuesday's prayer day
        val point = (app.prayerPoints.create("Direction for my decision", PrayerTheme.GUIDANCE_AND_DECISIONS) as PrayerPointResult.Success).prayerPoint
        assertEquals(TUE, point.journeyStartDay)
        assertEquals(1, app.prayerDays.journeyDayNumber())
        time.set(TUE.plusDays(6), "09:00")
        assertEquals(7, app.prayerDays.journeyDayNumber())
    }

    @Test
    fun `R4 - editing the wording keeps the same journey`() = runBlocking<Unit> {
        val id = createActive()
        time.set(THU, "09:00")
        val edited = app.prayerPoints.updateText(id, "Complete healing for my mother, Grace", PrayerTheme.HEALING_AND_HEALTH) as PrayerPointResult.Success
        assertEquals(id, edited.prayerPoint.id)
        assertEquals(TUE, edited.prayerPoint.journeyStartDay)
        assertEquals(3, app.prayerDays.journeyDayNumber())
    }

    @Test
    fun `answered - the journey ends with its testimony and a new journey can begin`() = runBlocking<Unit> {
        val id = createActive()
        val result = app.prayerPoints.markAnswered(
            id,
            TestimonyInput("Healing for my mother", "The doctors confirmed she is well.", THU, "Remember His faithfulness"),
        )
        assertEquals(JourneyStatus.ANSWERED, (result as PrayerPointResult.Success).prayerPoint.status)
        assertNull(app.prayerPoints.active())
        val testimony = app.prayerPoints.testimonyFor(id)!!
        assertEquals("The doctors confirmed she is well.", testimony.whatHappened)
        assertEquals(THU, testimony.answeredOn)
        assertEquals(listOf(id), app.prayerPoints.history.first().map { it.id })
        assertTrue(app.prayerPoints.create("A new request", PrayerTheme.OTHER) is PrayerPointResult.Success)
    }

    @Test
    fun `closed - kept separate from answered, with an optional note`() = runBlocking<Unit> {
        val id = createActive()
        val closed = app.prayerPoints.close(id, "I sense a different direction now.") as PrayerPointResult.Success
        assertEquals(JourneyStatus.CLOSED, closed.prayerPoint.status)
        assertEquals("I sense a different direction now.", closed.prayerPoint.closingNote)
        assertNull(app.prayerPoints.testimonyFor(id))
        assertEquals(PrayerPointResult.NotActive, app.prayerPoints.close(id))
        assertEquals(PrayerPointResult.NotActive, app.prayerPoints.markAnswered(id, TestimonyInput("a", "b", THU)))
    }

    @Test
    fun `an answered testimony needs what was prayed for and what happened`() = runBlocking<Unit> {
        val id = createActive()
        assertEquals(PrayerPointResult.InvalidText, app.prayerPoints.markAnswered(id, TestimonyInput("", "b", THU)))
        assertEquals(PrayerPointResult.InvalidText, app.prayerPoints.markAnswered(id, TestimonyInput("a", "  ", THU)))
        assertNotNull(app.prayerPoints.active()) // still active: nothing half-saved
    }

    @Test
    fun `deleting from history removes the journey's testimony and journal, never the active journey`() = runBlocking<Unit> {
        val first = createActive()
        app.journal.add(first, "A reflection")
        assertFalse(app.prayerPoints.deleteFromHistory(first))
        app.prayerPoints.markAnswered(first, TestimonyInput("a", "b", THU))
        assertTrue(app.prayerPoints.deleteFromHistory(first))
        assertNull(app.prayerPoints.byId(first))
        assertTrue(app.journal.entries(first).isEmpty())
        assertNull(app.prayerPoints.testimonyFor(first))
    }

    @Test
    fun `journal entries are saved, edited, deleted and survive restarts`() = runBlocking<Unit> {
        val id = createActive()
        val entry = app.journal.add(id, "Lord, I trust You.", SessionKey(TUE, SessionType.MORNING))!!
        assertNull(app.journal.add(id, "   "))
        assertNull(app.journal.add(999, "No such journey"))
        app.restart()
        assertEquals(listOf(entry), app.journal.entries(id))
        val edited = app.journal.update(entry.id, "Lord, I trust You completely.")!!
        assertEquals(SessionKey(TUE, SessionType.MORNING), edited.session)
        assertTrue(app.journal.delete(entry.id))
        assertTrue(app.journal.entries(id).isEmpty())
    }

    @Test
    fun `everything survives a restart`() = runBlocking<Unit> {
        val id = createActive()
        app.profile.setFirstName("Ada")
        app.restart()
        assertEquals(id, app.prayerPoints.active()!!.id)
        assertEquals("Ada", app.profile.firstName())
    }

    @Test
    fun `the optional first name can be set, cleared and is limited in length`() = runBlocking<Unit> {
        assertTrue(app.profile.setFirstName("  Chinedu "))
        assertEquals("Chinedu", app.profile.firstName())
        assertFalse(app.profile.setFirstName("x".repeat(51)))
        assertTrue(app.profile.setFirstName(""))
        assertNull(app.profile.firstName())
    }
}
