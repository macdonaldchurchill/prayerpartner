package app.prayerhelper.android.core.domain

import java.time.Duration

/**
 * Timer lengths for the guided session (decisions D6 and P3, rules R13 and R14).
 *
 * - Stillness: required, adjustable from 1 to 30 minutes. Defaults 5 / 2 / 2 minutes.
 * - Personal prayer: optional timer. Defaults 10 / 3 / 4 minutes.
 */
data class SessionTimerSettings(
    val stillness: Map<SessionType, Duration> = DEFAULT_STILLNESS,
    val personalPrayer: Map<SessionType, Duration> = DEFAULT_PERSONAL_PRAYER,
    /** Test builds only: lets the timers be a few seconds so a whole session can be tried quickly. */
    val allowShortForTesting: Boolean = false,
) {
    init {
        SessionType.entries.forEach { type ->
            val length = requireNotNull(stillness[type]) { "Missing stillness length for $type" }
            require(allowShortForTesting || length in MIN_STILLNESS..MAX_STILLNESS) {
                "Stillness for $type must be between 1 and 30 minutes, was $length"
            }
            val prayer = requireNotNull(personalPrayer[type]) { "Missing personal prayer length for $type" }
            require(!prayer.isNegative && !prayer.isZero) { "Personal prayer timer for $type must be positive" }
        }
    }

    fun stillnessFor(type: SessionType): Duration = stillness.getValue(type)
    fun personalPrayerFor(type: SessionType): Duration = personalPrayer.getValue(type)

    companion object {
        /** Five seconds for every timer (test builds only, see [allowShortForTesting]). */
        val SHORT_FOR_TESTING: SessionTimerSettings = Duration.ofSeconds(5).let { short ->
            SessionTimerSettings(
                stillness = SessionType.entries.associateWith { short },
                personalPrayer = SessionType.entries.associateWith { short },
                allowShortForTesting = true,
            )
        }

        val MIN_STILLNESS: Duration = Duration.ofMinutes(1)
        val MAX_STILLNESS: Duration = Duration.ofMinutes(30)

        val DEFAULT_STILLNESS: Map<SessionType, Duration> = mapOf(
            SessionType.MORNING to Duration.ofMinutes(5),
            SessionType.AFTERNOON to Duration.ofMinutes(2),
            SessionType.EVENING to Duration.ofMinutes(2),
        )
        val DEFAULT_PERSONAL_PRAYER: Map<SessionType, Duration> = mapOf(
            SessionType.MORNING to Duration.ofMinutes(10),
            SessionType.AFTERNOON to Duration.ofMinutes(3),
            SessionType.EVENING to Duration.ofMinutes(4),
        )
    }
}
