package app.prayerhelper.android.core.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * Written each time a session earns its contribution (plan section 3.1).
 *
 * @property instant when the session was completed.
 * @property level the water level straight after the fill (0–100).
 * @property emptyAt when the water reaches 0. Never recalculated (cloud rule 4).
 * @property prayerDay the prayer day the session was credited to.
 * @property dayCompletion that day's completion after this session (60, 85, 100…).
 */
data class FillEvent(
    val instant: Instant,
    val level: Double,
    val emptyAt: Instant,
    val prayerDay: LocalDate,
    val dayCompletion: Int,
) {
    init {
        require(level in 0.0..100.0) { "Water level must be 0–100, was $level" }
        require(emptyAt > instant) { "The cloud must empty after it is filled" }
        require(dayCompletion in VALID_COMPLETIONS) { "Impossible completion $dayCompletion" }
    }

    companion object {
        /** Every possible sum of 60, 25 and 15. */
        val VALID_COMPLETIONS: Set<Int> = setOf(0, 15, 25, 40, 60, 75, 85, 100)
    }
}

/** How the cloud looks at a given water level (plan section 3.2, rule 7). */
enum class CloudVisualState { EMPTY, PARTIAL, NEARLY_FULL, FULL }

/**
 * The water-level calculations (plan section 3). Pure functions of timestamps:
 * nothing runs in the background and closing the app changes nothing.
 */
object CloudEngine {

    /** Water at [now], from the most recent fill (cloud rule 2). */
    fun waterAt(now: Instant, lastFill: FillEvent?): Double {
        if (lastFill == null) return 0.0
        if (now <= lastFill.instant) return lastFill.level // also covers a clock moved backwards
        if (now >= lastFill.emptyAt) return 0.0
        val remaining = Duration.between(now, lastFill.emptyAt).toMillis().toDouble()
        val total = Duration.between(lastFill.instant, lastFill.emptyAt).toMillis().toDouble()
        return (lastFill.level * remaining / total).coerceIn(0.0, 100.0)
    }

    /** Level after a completion: never lower than the water already there (rules D1, R17). */
    fun levelAfterCompletion(dayCompletion: Int, currentWater: Double): Double =
        maxOf(dayCompletion.toDouble(), currentWater).coerceIn(0.0, 100.0)

    /** Whole-number percentage for display, halves rounded up (42.5 → 43). */
    fun displayPercent(water: Double): Int =
        BigDecimal(water).setScale(6, RoundingMode.HALF_UP).setScale(0, RoundingMode.HALF_UP).toInt()

    fun visualState(water: Double): CloudVisualState = when {
        water < 10.0 -> CloudVisualState.EMPTY
        water < 75.0 -> CloudVisualState.PARTIAL
        water < 95.0 -> CloudVisualState.NEARLY_FULL
        else -> CloudVisualState.FULL
    }

    /** Gentle rain while the cloud releases water after a fully prayed day. */
    fun isReleasingRain(now: Instant, lastFill: FillEvent?): Boolean =
        lastFill != null && lastFill.dayCompletion == 100 && waterAt(now, lastFill) > 0.0
}
