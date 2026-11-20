package app.prayerhelper.android.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.data.export.DataTransfer
import app.prayerhelper.android.core.data.export.ExportCodec
import app.prayerhelper.android.core.data.export.ImportResult
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.data.settings.ReminderStyle
import app.prayerhelper.android.core.domain.JourneyStatus
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import java.time.Duration
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.json.JSONArray
import org.json.JSONObject

/** Milestone 11: the encrypted export, import and erase (plan section 6.4). */
@RunWith(AndroidJUnit4::class)
class DataTransferTest {
    @get:Rule val folder = TemporaryFolder()
    private val apps = mutableListOf<StoredApp>()
    private val pass = "correct horse battery".toCharArray()

    private fun newApp(): StoredApp = StoredApp(folder.newFolder(), TestTimeSource(at(TUE, "09:00"))).also { apps += it }
    private fun transfer(app: StoredApp) = DataTransfer(app.database, app.settings, app.time, iterations = 1_000)

    @After fun close() = apps.forEach { it.close() }

    // ---- The encryption ----

    @Test fun a_file_opens_only_with_the_right_passphrase_and_never_shows_its_contents() {
        val plain = "Please heal my mother.".toByteArray()
        val file = ExportCodec.encrypt(plain, pass, iterations = 1_000)
        assertFalse(String(file, Charsets.ISO_8859_1).contains("heal my mother"))
        assertEquals(String(plain), String(ExportCodec.decrypt(file, pass)))
        org.junit.Assert.assertThrows(app.prayerhelper.android.core.data.export.WrongPassphraseException::class.java) {
            ExportCodec.decrypt(file, "another passphrase".toCharArray())
        }
    }

    @Test fun every_export_uses_a_new_salt_and_nonce() {
        val a = ExportCodec.encrypt(byteArrayOf(1, 2, 3), pass, 1_000)
        val b = ExportCodec.encrypt(byteArrayOf(1, 2, 3), pass, 1_000)
        assertFalse(a.contentEquals(b))
    }

    @Test fun a_changed_file_is_refused_even_with_the_right_passphrase() {
        val file = ExportCodec.encrypt("secret".toByteArray(), pass, 1_000)
        listOf(8, file.size / 2, file.size - 1).forEach { position ->
            val tampered = file.copyOf().also { it[position] = (it[position].toInt() xor 1).toByte() }
            org.junit.Assert.assertThrows(Exception::class.java) { ExportCodec.decrypt(tampered, pass) }
        }
    }

    @Test fun a_short_passphrase_is_refused_and_a_random_file_is_not_an_export() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { ExportCodec.encrypt(byteArrayOf(1), "short".toCharArray(), 1_000) }
        runBlocking { assertEquals(ImportResult.NotAnExport, transfer(newApp()).import(ByteArray(200) { it.toByte() }, pass)) }
    }

    // ---- A whole round trip ----

    @Test fun everything_survives_an_export_and_an_import_on_another_phone() = runBlocking<Unit> {
        val phone1 = newApp()
        // An answered journey, then a new active one with sessions and reflections.
        val first = (phone1.prayerPoints.create("Heal my mother.", PrayerTheme.HEALING_AND_HEALTH) as PrayerPointResult.Success).prayerPoint
        phone1.journal.add(first.id, "Early reflection.")
        phone1.prayerPoints.markAnswered(first.id, TestimonyInput("Healing", "She is well.", TUE, "A candle"))
        val second = (phone1.prayerPoints.create("Guide my work.", PrayerTheme.GUIDANCE_AND_DECISIONS) as PrayerPointResult.Success).prayerPoint
        phone1.journal.add(second.id, "Peace today.")
        phone1.profile.setFirstName("Ada")
        phone1.time.set(TUE, "10:00"); phone1.pray(SessionType.MORNING)
        phone1.settings.setReminderStyle(ReminderStyle.GENTLE)
        phone1.settings.setSnoozeMinutes(15)
        phone1.settings.setTranslation(BibleTranslation.BSB)
        phone1.settings.setTextScale(1.3f)
        phone1.prayerDays.changeSchedule(PrayerSchedule().withReminder(SessionType.MORNING, LocalTime.of(7, 30)))
        val file = transfer(phone1).export(pass)

        val phone2 = newApp()
        phone2.prayerPoints.create("A different request.", PrayerTheme.OTHER) // replaced by the import
        phone2.time.set(TUE, "10:00")
        val result = transfer(phone2).import(file, pass)
        assertEquals(ImportResult.Imported(prayerPoints = 2, journalEntries = 2), result)

        assertEquals("Guide my work.", phone2.prayerPoints.active()!!.text)
        val history = phone2.prayerPoints.history.first().single()
        assertEquals(JourneyStatus.ANSWERED, history.status)
        assertEquals("She is well.", phone2.prayerPoints.testimonyFor(history.id)!!.whatHappened)
        assertEquals(setOf("Early reflection.", "Peace today."), phone2.journal.observeAll().first().map { it.text }.toSet())
        assertEquals("Ada", phone2.profile.firstName())
        assertEquals(1, phone2.prayerDays.records().completions.size)
        assertEquals(phone1.prayerDays.waterNow(), phone2.prayerDays.waterNow(), 0.0001)
        assertEquals(LocalTime.of(7, 30), phone2.prayerDays.currentSchedule().morningReminder)
        val s = phone2.settings.current()
        assertEquals(ReminderStyle.GENTLE, s.reminderStyle)
        assertEquals(15, s.snoozeMinutes)
        assertEquals(BibleTranslation.BSB, s.translation)
        assertEquals(1.3f, s.textScale, 0.0001f)
        assertTrue(s.onboardingComplete)
        // Rule R1 still holds after a restore: only one request is active.
        assertEquals(1, phone2.database.prayerPointDao().activeCount())
    }

    @Test fun a_wrong_passphrase_changes_nothing_on_the_phone() = runBlocking<Unit> {
        val source = newApp().also { it.prayerPoints.create("From the file.", PrayerTheme.OTHER) }
        val file = transfer(source).export(pass)
        val target = newApp().also { it.prayerPoints.create("Keep me.", PrayerTheme.OTHER) }
        assertEquals(ImportResult.WrongPassphrase, transfer(target).import(file, "not the passphrase".toCharArray()))
        assertEquals("Keep me.", target.prayerPoints.active()!!.text)
    }

    @Test fun a_file_with_two_active_requests_is_refused_and_nothing_is_replaced() = runBlocking<Unit> {
        val target = newApp().also { it.prayerPoints.create("Keep me.", PrayerTheme.OTHER) }
        fun row(id: Int) = JSONObject().put("id", id).put("text", "x").put("theme", "OTHER").put("status", "ACTIVE")
        val document = JSONObject().put("format", DataTransfer.FORMAT).put("databaseVersion", 1)
            .put("tables", JSONObject().put("prayer_point", JSONArray().put(row(1)).put(row(2))))
        val file = ExportCodec.encrypt(document.toString().toByteArray(), pass, 1_000)
        assertTrue(transfer(target).import(file, pass) is ImportResult.Unsupported)
        assertEquals("Keep me.", target.prayerPoints.active()!!.text)
    }

    @Test fun a_file_from_a_newer_version_is_refused() = runBlocking<Unit> {
        val document = JSONObject().put("format", DataTransfer.FORMAT).put("databaseVersion", 99).put("tables", JSONObject())
        val file = ExportCodec.encrypt(document.toString().toByteArray(), pass, 1_000)
        assertTrue(transfer(newApp()).import(file, pass) is ImportResult.Unsupported)
    }

    @Test fun ai_consent_is_never_exported_or_restored() = runBlocking<Unit> {
        val phone1 = newApp()
        phone1.prayerPoints.create("A request.", PrayerTheme.OTHER)
        phone1.settings.setAiMode(app.prayerhelper.android.core.domain.AiMode.REQUEST_TEXT)
        val installId = phone1.settings.aiInstallId()
        val file = transfer(phone1).export(pass)
        // The file holds no AI setting or install number, so it cannot carry consent to another phone.
        val plain = String(ExportCodec.decrypt(file, pass), Charsets.UTF_8)
        assertFalse(plain.contains("REQUEST_TEXT") || plain.contains(installId) || plain.contains("aiMode"))
        val phone2 = newApp()
        transfer(phone2).import(file, pass)
        assertEquals(app.prayerhelper.android.core.domain.AiMode.OFF, phone2.settings.current().aiMode)
        assertNull(phone2.settings.current().aiInstallId)
    }

    // ---- Erase ----

    @Test fun delete_all_my_data_removes_every_record_and_setting() = runBlocking<Unit> {
        val app = newApp()
        val p = (app.prayerPoints.create("Private.", PrayerTheme.OTHER) as PrayerPointResult.Success).prayerPoint
        app.journal.add(p.id, "Very private.")
        app.profile.setFirstName("Ada")
        app.time.set(TUE, "10:00"); app.pray(SessionType.MORNING)
        app.settings.setOnboardingComplete(true)
        app.settings.setSnoozeMinutes(30)
        transfer(app).eraseEverything()
        assertNull(app.prayerPoints.active())
        assertEquals(emptyList<Any>(), app.prayerPoints.history.first())
        assertEquals(emptyList<Any>(), app.journal.observeAll().first())
        assertNull(app.profile.firstName())
        assertEquals(0, app.prayerDays.records().completions.size)
        assertFalse(app.settings.current().onboardingComplete)
        assertEquals(10, app.settings.current().snoozeMinutes)
    }
}
