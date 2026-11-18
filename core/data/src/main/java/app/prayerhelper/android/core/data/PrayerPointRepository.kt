package app.prayerhelper.android.core.data

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.database.PrayerPointEntity
import app.prayerhelper.android.core.database.TestimonyEntity
import app.prayerhelper.android.core.domain.JourneyStatus
import app.prayerhelper.android.core.domain.PrayerPoint
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.Testimony
import app.prayerhelper.android.core.domain.TextLimits
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed interface PrayerPointResult {
    data class Success(val prayerPoint: PrayerPoint) : PrayerPointResult

    /** Rule R1: another prayer point is already active. */
    data object AlreadyActive : PrayerPointResult

    /** Empty, or longer than the allowed length. */
    data object InvalidText : PrayerPointResult

    /** The prayer point does not exist or is not active. */
    data object NotActive : PrayerPointResult
}

/** What the user writes when recording an answered prayer (PRD 8.4). */
data class TestimonyInput(
    val whatPrayedFor: String,
    val whatHappened: String,
    val answeredOn: LocalDate,
    val remembrance: String? = null,
)

/**
 * Prayer requests and their journeys (rules R1–R4, decision D19).
 * Only one prayer point can ever be active; the database enforces it too.
 */
class PrayerPointRepository(
    private val database: PrayerHelperDatabase,
    private val prayerDays: PrayerDayRepository,
    private val time: TimeSource,
) {
    private val dao = database.prayerPointDao()
    private val testimonyDao = database.testimonyDao()

    val activePrayerPoint: Flow<PrayerPoint?> = dao.observeActive().map { it?.toDomain() }

    /** Answered and closed journeys, most recent first. */
    val history: Flow<List<PrayerPoint>> = dao.observeHistory().map { list -> list.map { it.toDomain() } }

    suspend fun active(): PrayerPoint? = dao.active()?.toDomain()

    suspend fun byId(id: Long): PrayerPoint? = dao.byId(id)?.toDomain()

    suspend fun create(text: String, theme: PrayerTheme): PrayerPointResult {
        val clean = TextLimits.clean(text, TextLimits.PRAYER_REQUEST_MAX) ?: return PrayerPointResult.InvalidText
        val startDay = prayerDays.currentPrayerDay()
        val now = time.now().toStored()
        return try {
            database.withTransaction {
                if (dao.active() != null) return@withTransaction PrayerPointResult.AlreadyActive
                val entity = PrayerPointEntity(
                    text = clean,
                    theme = theme.name,
                    createdAt = now,
                    journeyStartDay = startDay.toStored(),
                    status = JourneyStatus.ACTIVE.name,
                    activeSlot = PrayerPointEntity.ACTIVE_SLOT,
                    updatedAt = now,
                )
                val id = dao.insert(entity)
                PrayerPointResult.Success(entity.copy(id = id).toDomain())
            }
        } catch (_: SQLiteConstraintException) {
            PrayerPointResult.AlreadyActive // the database refused a second active row
        }
    }

    /** D19: the wording of the active request can be edited; the journey continues. */
    suspend fun updateText(id: Long, text: String, theme: PrayerTheme? = null): PrayerPointResult {
        val clean = TextLimits.clean(text, TextLimits.PRAYER_REQUEST_MAX) ?: return PrayerPointResult.InvalidText
        return database.withTransaction {
            val current = dao.byId(id)?.takeIf { it.status == JourneyStatus.ACTIVE.name }
                ?: return@withTransaction PrayerPointResult.NotActive
            val updated = current.copy(text = clean, theme = theme?.name ?: current.theme, updatedAt = time.now().toStored())
            dao.update(updated)
            PrayerPointResult.Success(updated.toDomain())
        }
    }

    /** "My prayer has been answered": ends the journey and saves the testimony together. */
    suspend fun markAnswered(id: Long, testimony: TestimonyInput): PrayerPointResult {
        val prayedFor = TextLimits.clean(testimony.whatPrayedFor, TextLimits.TESTIMONY_FIELD_MAX)
        val happened = TextLimits.clean(testimony.whatHappened, TextLimits.TESTIMONY_FIELD_MAX)
        val remembrance = testimony.remembrance?.let { TextLimits.clean(it, TextLimits.TESTIMONY_FIELD_MAX) }
        if (prayedFor == null || happened == null) return PrayerPointResult.InvalidText
        if (testimony.remembrance != null && testimony.remembrance.isNotBlank() && remembrance == null) {
            return PrayerPointResult.InvalidText
        }
        val now = time.now().toStored()
        return database.withTransaction {
            val current = dao.byId(id)?.takeIf { it.status == JourneyStatus.ACTIVE.name }
                ?: return@withTransaction PrayerPointResult.NotActive
            val answered = current.copy(
                status = JourneyStatus.ANSWERED.name,
                activeSlot = null,
                answeredAt = now,
                updatedAt = now,
            )
            dao.update(answered)
            testimonyDao.insert(
                TestimonyEntity(
                    prayerPointId = id,
                    whatPrayedFor = prayedFor,
                    whatHappened = happened,
                    answeredOn = testimony.answeredOn.toStored(),
                    remembrance = remembrance,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            PrayerPointResult.Success(answered.toDomain())
        }
    }

    /** D19: close a journey without recording an answer. Kept separate from Answered. */
    suspend fun close(id: Long, note: String? = null): PrayerPointResult {
        val cleanNote = note?.takeIf { it.isNotBlank() }?.let {
            TextLimits.clean(it, TextLimits.CLOSING_NOTE_MAX) ?: return PrayerPointResult.InvalidText
        }
        val now = time.now().toStored()
        return database.withTransaction {
            val current = dao.byId(id)?.takeIf { it.status == JourneyStatus.ACTIVE.name }
                ?: return@withTransaction PrayerPointResult.NotActive
            val closed = current.copy(
                status = JourneyStatus.CLOSED.name,
                activeSlot = null,
                closedAt = now,
                closingNote = cleanNote,
                updatedAt = now,
            )
            dao.update(closed)
            PrayerPointResult.Success(closed.toDomain())
        }
    }

    suspend fun testimonyFor(prayerPointId: Long): Testimony? = testimonyDao.forPrayerPoint(prayerPointId)?.toDomain()

    fun observeTestimony(prayerPointId: Long): Flow<Testimony?> =
        testimonyDao.observeForPrayerPoint(prayerPointId).map { it?.toDomain() }

    /**
     * Deletes an answered or closed journey with its testimony, journal entries and
     * missed-session records. The active journey can never be deleted this way.
     * Completed-session times (no personal text) remain for the cloud's history.
     */
    suspend fun deleteFromHistory(id: Long): Boolean = dao.deleteEnded(id) > 0
}
