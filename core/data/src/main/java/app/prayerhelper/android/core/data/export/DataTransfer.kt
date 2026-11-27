package app.prayerhelper.android.core.data.export

import android.content.ContentValues
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import app.prayerhelper.android.core.data.TimeSource
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.data.settings.ReminderStyle
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.SessionTimerSettings
import app.prayerhelper.android.core.domain.SessionType
import java.time.Duration
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONObject

sealed interface ImportResult {
    data class Imported(val prayerPoints: Int, val journalEntries: Int) : ImportResult
    data object WrongPassphrase : ImportResult
    data object NotAnExport : ImportResult
    /** Made by a newer version of the app, or damaged. */
    data class Unsupported(val reason: String) : ImportResult
}

/**
 * Manual encrypted export, import and erase (plan section 6.4). Everything the user has written and
 * prayed (Group A: all database tables) and their settings (Group B) go into one versioned JSON
 * document, encrypted with [ExportCodec]. Nothing here uses the network: the file is saved or opened
 * through Android's file picker by the screen that calls this.
 */
class DataTransfer(
    private val database: PrayerHelperDatabase,
    private val settings: SettingsRepository,
    private val time: TimeSource,
    private val iterations: Int = ExportCodec.DEFAULT_ITERATIONS,
) {
    suspend fun export(passphrase: CharArray): ByteArray {
        val document = JSONObject()
            .put("format", FORMAT)
            .put("databaseVersion", PrayerHelperDatabase.VERSION)
            .put("exportedAt", time.now().toString())
            .put("settings", settingsJson())
            .put("tables", JSONObject().also { tables ->
                database.withTransaction {
                    val db = database.openHelper.readableDatabase
                    TABLES_PARENT_FIRST.forEach { tables.put(it, readTable(db, it)) }
                }
            })
        return ExportCodec.encrypt(document.toString().toByteArray(Charsets.UTF_8), passphrase, iterations)
    }

    /** Replaces everything on this phone with the file's contents. The caller must have asked the user first. */
    suspend fun import(file: ByteArray, passphrase: CharArray): ImportResult {
        val document = try {
            JSONObject(String(ExportCodec.decrypt(file, passphrase), Charsets.UTF_8))
        } catch (_: WrongPassphraseException) {
            return ImportResult.WrongPassphrase
        } catch (_: NotAnExportException) {
            return ImportResult.NotAnExport
        } catch (_: org.json.JSONException) {
            return ImportResult.Unsupported("The file contents could not be read")
        }
        if (document.optString("format") != FORMAT) return ImportResult.NotAnExport
        if (document.optInt("databaseVersion", Int.MAX_VALUE) > PrayerHelperDatabase.VERSION) {
            return ImportResult.Unsupported("This file was made by a newer version of Prayer Partner")
        }
        val tables = document.optJSONObject("tables") ?: return ImportResult.Unsupported("No data in the file")
        val active = tables.optJSONArray("prayer_point")?.let { rows ->
            (0 until rows.length()).count { rows.getJSONObject(it).optString("status") == "ACTIVE" }
        } ?: 0
        if (active > 1) return ImportResult.Unsupported("More than one active prayer request")

        try {
            database.withTransaction {
                val db = database.openHelper.writableDatabase
                TABLES_PARENT_FIRST.reversed().forEach { db.execSQL("DELETE FROM `$it`") }
                TABLES_PARENT_FIRST.forEach { table -> writeTable(db, table, tables.optJSONArray(table) ?: JSONArray()) }
            }
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            return ImportResult.Unsupported("The file could not be restored: ${error.message}")
        }
        document.optJSONObject("settings")?.let { applySettings(it) }
        settings.setOnboardingComplete(true)
        return ImportResult.Imported(
            prayerPoints = tables.optJSONArray("prayer_point")?.length() ?: 0,
            journalEntries = tables.optJSONArray("journal_entry")?.length() ?: 0,
        )
    }

    /** "Delete all my data": every prayer record and every setting. Prayer Partner then starts as new. */
    suspend fun eraseEverything() {
        database.withTransaction {
            val db = database.openHelper.writableDatabase
            TABLES_PARENT_FIRST.reversed().forEach { db.execSQL("DELETE FROM `$it`") }
        }
        settings.clearAll()
    }

    // ---- Tables, as generic rows ----

    private fun readTable(db: SupportSQLiteDatabase, table: String): JSONArray {
        val rows = JSONArray()
        db.query("SELECT * FROM `$table`").use { c ->
            while (c.moveToNext()) {
                val row = JSONObject()
                for (i in 0 until c.columnCount) {
                    when (c.getType(i)) {
                        android.database.Cursor.FIELD_TYPE_NULL -> row.put(c.getColumnName(i), JSONObject.NULL)
                        android.database.Cursor.FIELD_TYPE_INTEGER -> row.put(c.getColumnName(i), c.getLong(i))
                        android.database.Cursor.FIELD_TYPE_FLOAT -> row.put(c.getColumnName(i), c.getDouble(i))
                        else -> row.put(c.getColumnName(i), c.getString(i))
                    }
                }
                rows.put(row)
            }
        }
        return rows
    }

    private fun writeTable(db: SupportSQLiteDatabase, table: String, rows: JSONArray) {
        val columns = mutableSetOf<String>()
        db.query("PRAGMA table_info(`$table`)").use { c -> while (c.moveToNext()) columns += c.getString(c.getColumnIndexOrThrow("name")) }
        for (i in 0 until rows.length()) {
            val row = rows.getJSONObject(i)
            val values = ContentValues()
            row.keys().forEach { column ->
                require(column in columns) { "Unknown column $column in $table" }
                when (val v = row.get(column)) {
                    JSONObject.NULL -> values.putNull(column)
                    is Int -> values.put(column, v.toLong())
                    is Long -> values.put(column, v)
                    is Double -> values.put(column, v)
                    is Boolean -> values.put(column, if (v) 1L else 0L)
                    else -> values.put(column, v.toString())
                }
            }
            db.insert(table, android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT, values)
        }
    }

    // ---- Settings (Group B) ----

    private suspend fun settingsJson(): JSONObject {
        val s = settings.current()
        return JSONObject()
            .put("reminderStyle", s.reminderStyle.name)
            .put("remindersEnabled", s.remindersEnabled)
            .put("snoozeMinutes", s.snoozeMinutes)
            .put("translation", s.translation?.name ?: JSONObject.NULL)
            .put("motionEffects", s.motionEffectsEnabled)
            .put("reducedMotion", s.reducedMotion)
            .put("textScale", s.textScale.toDouble())
            .put("includePrayerDataInBackup", s.includePrayerDataInBackup)
            .put("ambientSound", s.ambientSoundEnabled)
            .put("ambientVolume", s.ambientVolume.toDouble())
            .put("timers", JSONObject().also { t ->
                SessionType.entries.forEach {
                    t.put("stillness_${it.name}", s.timers.stillnessFor(it).toMillis())
                    t.put("personal_${it.name}", s.timers.personalPrayerFor(it).toMillis())
                }
            })
            .put("schedule", JSONObject()
                .put("morning", s.scheduleBackupCopy.morningReminder.toString())
                .put("afternoon", s.scheduleBackupCopy.afternoonReminder.toString())
                .put("evening", s.scheduleBackupCopy.eveningReminder.toString())
                .put("dayStart", s.scheduleBackupCopy.dayStart.toString()))
    }

    /** Applies what it can; a missing or invalid value simply keeps the current setting. */
    private suspend fun applySettings(json: JSONObject) {
        runCatching { settings.setReminderStyle(ReminderStyle.valueOf(json.getString("reminderStyle"))) }
        runCatching { settings.setRemindersEnabled(json.getBoolean("remindersEnabled")) }
        runCatching { settings.setSnoozeMinutes(json.getInt("snoozeMinutes")) }
        runCatching { settings.setTranslation(BibleTranslation.valueOf(json.getString("translation"))) }
        runCatching { settings.setMotionEffectsEnabled(json.getBoolean("motionEffects")) }
        runCatching { settings.setReducedMotion(json.getBoolean("reducedMotion")) }
        runCatching { settings.setTextScale(json.getDouble("textScale").toFloat()) }
        runCatching { settings.setIncludePrayerDataInBackup(json.getBoolean("includePrayerDataInBackup")) }
        runCatching { settings.setAmbientSoundEnabled(json.getBoolean("ambientSound")) }
        runCatching { settings.setAmbientVolume(json.getDouble("ambientVolume").toFloat()) }
        runCatching {
            val t = json.getJSONObject("timers")
            settings.setTimers(
                SessionTimerSettings(
                    stillness = SessionType.entries.associateWith { Duration.ofMillis(t.getLong("stillness_${it.name}")) },
                    personalPrayer = SessionType.entries.associateWith { Duration.ofMillis(t.getLong("personal_${it.name}")) },
                ),
            )
        }
        runCatching {
            val s = json.getJSONObject("schedule")
            settings.setScheduleBackupCopy(
                PrayerSchedule(
                    morningReminder = LocalTime.parse(s.getString("morning")),
                    afternoonReminder = LocalTime.parse(s.getString("afternoon")),
                    eveningReminder = LocalTime.parse(s.getString("evening")),
                    dayStart = LocalTime.parse(s.getString("dayStart")),
                ),
            )
        }
    }

    companion object {
        const val FORMAT = "prayerhelper-export-1"

        /** Parents before children, so a restore inserts in a valid order (deleting runs in reverse). */
        val TABLES_PARENT_FIRST = listOf(
            "prayer_point", "user_profile", "app_meta", "schedule_version", "fill_event",
            "testimony", "journal_entry", "completed_session", "session_progress", "missed_session",
        )
    }
}
