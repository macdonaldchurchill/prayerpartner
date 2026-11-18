package app.prayerhelper.android.core.data

import app.prayerhelper.android.core.database.PrayerHelperDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DatabaseHealthReport(
    /** SQLite's own consistency check ("ok" when healthy). */
    val integrityCheck: String,
    val foreignKeyViolations: Int,
    val activePrayerPoints: Int,
) {
    val isHealthy: Boolean
        get() = integrityCheck == "ok" && foreignKeyViolations == 0 && activePrayerPoints <= 1
}

/**
 * Start-up and after-restore checks (plan section 6.3): the database file is
 * consistent, every reference is valid, and rule R1 (one active prayer point) holds.
 */
class DatabaseHealth(private val database: PrayerHelperDatabase) {
    suspend fun check(): DatabaseHealthReport = withContext(Dispatchers.IO) {
        val db = database.openHelper.writableDatabase
        val integrity = db.query("PRAGMA quick_check").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }.joinToString("; ")
        }
        val foreignKeyViolations = db.query("PRAGMA foreign_key_check").use { it.count }
        DatabaseHealthReport(
            integrityCheck = integrity,
            foreignKeyViolations = foreignKeyViolations,
            activePrayerPoints = database.prayerPointDao().activeCount(),
        )
    }
}
