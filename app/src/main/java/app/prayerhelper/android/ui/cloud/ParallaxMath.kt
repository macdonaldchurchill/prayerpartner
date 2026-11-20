package app.prayerhelper.android.ui.cloud

import androidx.compose.ui.geometry.Offset

/** Which motion sensor drives the parallax (plan section 8: game rotation vector, then accelerometer, then none). */
enum class TiltSensor { GAME_ROTATION_VECTOR, ACCELEROMETER, NONE }

object ParallaxMath {
    /** Tilt beyond this many degrees from the resting position counts as full tilt. */
    const val FULL_TILT_DEGREES = 20f

    /** How far the nearest layer moves at full tilt, as a fraction of the cloud's width. */
    const val MAX_SHIFT_FRACTION = 0.022f

    fun chooseSensor(hasGameRotationVector: Boolean, hasAccelerometer: Boolean): TiltSensor = when {
        hasGameRotationVector -> TiltSensor.GAME_ROTATION_VECTOR
        hasAccelerometer -> TiltSensor.ACCELEROMETER
        else -> TiltSensor.NONE
    }

    /**
     * How far a layer moves for a given tilt. [depth] runs from 0 (far away: barely moves) to 1
     * (nearest). Layers move against the tilt, so the scene appears to sit behind the screen.
     */
    fun layerShift(tilt: Float, depth: Float, width: Float): Float =
        -tilt.coerceIn(-1f, 1f) * depth.coerceIn(0f, 1f) * width * MAX_SHIFT_FRACTION

    fun degreesToUnit(degrees: Float): Float = (degrees / FULL_TILT_DEGREES).coerceIn(-1f, 1f)
}

/**
 * Turns raw tilt readings into a smooth offset in -1..1. The phone's resting angle is learned and
 * slowly followed, so holding it tilted (reading in bed, say) settles back to the middle and only
 * movement shows. Pure maths, no Android code.
 */
class TiltFilter(
    private val smoothing: Float = 0.2f,
    private val recentering: Float = 0.01f,
) {
    private var restX = 0f
    private var restY = 0f
    private var outX = 0f
    private var outY = 0f
    private var started = false

    /** [x] and [y] are tilt angles in degrees (left/right and forward/back). */
    fun update(x: Float, y: Float): Offset {
        if (!started) {
            restX = x; restY = y; started = true
        }
        restX += (x - restX) * recentering
        restY += (y - restY) * recentering
        val targetX = ParallaxMath.degreesToUnit(x - restX)
        val targetY = ParallaxMath.degreesToUnit(y - restY)
        outX += (targetX - outX) * smoothing
        outY += (targetY - outY) * smoothing
        return Offset(outX, outY)
    }

    fun reset() {
        started = false; outX = 0f; outY = 0f
    }
}

/**
 * A picture that sits at a fixed depth behind or in front of the cloud and moves with the tilt.
 * This is the hook for commissioned artwork (docs/ART_LAYERS.md): list the layers in [CloudArt.layers].
 */
data class ArtLayer(
    @androidx.annotation.DrawableRes val drawable: Int,
    /** 0 = far (barely moves) to 1 = near. */
    val depth: Float,
    /** True to draw in front of the cloud and figure, false behind them. */
    val inFront: Boolean = false,
)

object CloudArt {
    /** Empty until artwork is supplied. */
    val layers: List<ArtLayer> = emptyList()
}
