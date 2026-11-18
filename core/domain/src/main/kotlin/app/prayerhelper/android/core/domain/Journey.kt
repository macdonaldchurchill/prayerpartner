package app.prayerhelper.android.core.domain

import java.time.Instant
import java.time.LocalDate

/** The prayer themes offered when creating a request (decision D8). */
enum class PrayerTheme {
    PROVISION_AND_WORK,
    HEALING_AND_HEALTH,
    FAMILY_AND_RELATIONSHIPS,
    GUIDANCE_AND_DECISIONS,
    PEACE_AND_ANXIETY,
    SALVATION_OF_A_LOVED_ONE,
    BREAKTHROUGH_AND_WAITING,
    OTHER,
}

/** Where a prayer journey stands (rules R1–R3). Answered and Closed are kept separate. */
enum class JourneyStatus { ACTIVE, ANSWERED, CLOSED }

/** One prayer request and its journey. Only one can be ACTIVE (rule R1). */
data class PrayerPoint(
    val id: Long,
    val text: String,
    val theme: PrayerTheme,
    val createdAt: Instant,
    /** Day 1 of the journey (decision D20). */
    val journeyStartDay: LocalDate,
    val status: JourneyStatus,
    val updatedAt: Instant,
    val answeredAt: Instant? = null,
    val closedAt: Instant? = null,
    val closingNote: String? = null,
) {
    val isActive: Boolean get() = status == JourneyStatus.ACTIVE
}

/** A testimony recorded when the user marks a prayer as answered (PRD 8.4). */
data class Testimony(
    val id: Long,
    val prayerPointId: Long,
    val whatPrayedFor: String,
    val whatHappened: String,
    val answeredOn: LocalDate,
    val remembrance: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** A private written reflection (rule R14, decision D21). */
data class JournalEntry(
    val id: Long,
    val prayerPointId: Long,
    val text: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    /** The session it was written in, if any. */
    val session: SessionKey? = null,
)

/** Input limits for user-written text. */
object TextLimits {
    /** Prayer request length (screen map, prayer point creation). */
    const val PRAYER_REQUEST_MAX = 500
    const val CLOSING_NOTE_MAX = 2_000
    const val TESTIMONY_FIELD_MAX = 5_000
    const val JOURNAL_ENTRY_MAX = 10_000
    const val FIRST_NAME_MAX = 50

    /** Trims [text] and checks it is non-blank and within [max] characters. */
    fun clean(text: String, max: Int): String? {
        val trimmed = text.trim()
        return if (trimmed.isEmpty() || trimmed.length > max) null else trimmed
    }
}
