package app.prayerhelper.android.core.domain

/**
 * The three daily prayer sessions and their contribution to today's completion
 * (approved product rule R5: 60 / 25 / 15).
 *
 * Milestone 0 only defines the types. The cloud and schedule rules arrive in Milestone 1.
 */
enum class SessionType(val contributionPercent: Int) {
    MORNING(60),
    AFTERNOON(25),
    EVENING(15),
}
