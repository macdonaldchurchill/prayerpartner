package app.prayerhelper.android.ui.cloud

import app.prayerhelper.android.core.domain.CloudEngine
import app.prayerhelper.android.core.domain.CloudVisualState

/**
 * What the cloud should look like, decided from the rules engine's values
 * (plan section 3.2, rule 7). Pure logic so it can be unit-tested.
 */
data class CloudScene(
    val state: CloudVisualState,
    /** 0..1 height of the water inside the cloud. */
    val waterFraction: Float,
    /** 0..1: how heavy the cloud looks (light when empty, heavier as it fills). */
    val heaviness: Float,
    val rainDrops: Int,
    /** False in reduced-motion mode: no drifting, waves or falling rain. */
    val animate: Boolean,
    val backgroundClouds: Int,
    /** Tilt parallax: only when motion is allowed (not reduced, not a low-RAM phone) and the user has it on. */
    val parallax: Boolean,
)

object CloudScenes {
    const val RAIN_DROPS = 24
    const val RAIN_DROPS_LOW_RAM = 10
    const val BACKGROUND_CLOUDS = 3
    const val BACKGROUND_CLOUDS_LOW_RAM = 2

    /**
     * @param releasingRain gentle rain while a fully prayed day's water is released.
     * @param reducedMotion the user's setting, or the phone's "remove animations".
     * @param lowRamDevice entry-level phones (Android Go): fewer particles and clouds,
     *   and reduced motion by default (plan section 7.2).
     */
    fun of(
        waterPercent: Double,
        releasingRain: Boolean,
        reducedMotion: Boolean,
        lowRamDevice: Boolean,
        motionEffects: Boolean = true,
    ): CloudScene {
        val water = waterPercent.coerceIn(0.0, 100.0)
        val state = CloudEngine.visualState(water)
        val animate = !reducedMotion && !lowRamDevice
        return CloudScene(
            state = state,
            waterFraction = (water / 100.0).toFloat(),
            heaviness = when (state) {
                CloudVisualState.EMPTY -> 0f
                CloudVisualState.PARTIAL -> 0.35f
                CloudVisualState.NEARLY_FULL -> 0.7f
                CloudVisualState.FULL -> 1f
            },
            rainDrops = when {
                !releasingRain -> 0
                lowRamDevice -> RAIN_DROPS_LOW_RAM
                else -> RAIN_DROPS
            },
            animate = animate,
            parallax = animate && motionEffects,
            backgroundClouds = if (lowRamDevice) BACKGROUND_CLOUDS_LOW_RAM else BACKGROUND_CLOUDS,
        )
    }
}
