package app.prayerhelper.android.core.data

import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.database.UserProfileEntity
import app.prayerhelper.android.core.domain.TextLimits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The optional first name (D23). Personal, so it is Group A and lives in the database. */
class ProfileRepository(
    database: PrayerHelperDatabase,
    private val time: TimeSource,
) {
    private val dao = database.profileDao()

    val firstName: Flow<String?> = dao.observe().map { it?.firstName }

    suspend fun firstName(): String? = dao.get()?.firstName

    /** Blank clears the name. Returns false if the name is too long. */
    suspend fun setFirstName(name: String?): Boolean {
        val clean = if (name.isNullOrBlank()) null else TextLimits.clean(name, TextLimits.FIRST_NAME_MAX) ?: return false
        dao.upsert(UserProfileEntity(firstName = clean, updatedAt = time.now().toStored()))
        return true
    }
}
