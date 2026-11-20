package app.prayerhelper.android.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * One motion language for the whole app: calm, short and decelerating. Things arrive gently and settle;
 * nothing bounces. When reduced motion is on (the user's setting, the phone's "remove animations", or an
 * entry-level phone) every movement collapses to an instant change; meaning is never carried by motion alone.
 */
object PhMotion {
    const val Quick = 140       // press feedback, small state changes
    const val Standard = 260    // selections, toggles, list changes
    const val Emphasis = 420    // screen and stage changes
    const val Slow = 700        // progress sweeps, completion moments

    /** Decelerates into place: the default for things entering or changing. */
    val Settle = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Leaves quickly. */
    val Exit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** Distance a screen or stage drifts while fading, in dp. Small on purpose. */
    const val DriftDp = 24
}

/** True when movement should be removed. Provided by [PrayerHelperTheme]. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** A tween that obeys reduced motion (instant when [reduced]). */
fun <T> phTween(durationMillis: Int = PhMotion.Standard, delayMillis: Int = 0, reduced: Boolean = false): FiniteAnimationSpec<T> =
    if (reduced) snap() else tween(durationMillis, delayMillis, PhMotion.Settle)
