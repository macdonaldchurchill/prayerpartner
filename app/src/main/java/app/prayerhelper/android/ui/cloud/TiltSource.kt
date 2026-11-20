package app.prayerhelper.android.ui.cloud

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import kotlin.math.atan2

/**
 * Reads the phone's tilt for the parallax effect. Nothing is recorded or sent anywhere. It listens
 * only while the screen showing the cloud is on screen and parallax is allowed.
 */
class TiltSource(private val sensors: SensorManager) {
    private val rotation: Sensor? = sensors.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
    private val accelerometer: Sensor? = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val sensor: TiltSensor = ParallaxMath.chooseSensor(rotation != null, accelerometer != null)

    private val filter = TiltFilter()
    @Volatile var tilt: Offset = Offset.Zero
        private set

    private val matrix = FloatArray(9)
    private val angles = FloatArray(3)

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(matrix, event.values)
                    SensorManager.getOrientation(matrix, angles)
                    // angles: azimuth, pitch (forward/back), roll (left/right), in radians
                    tilt = filter.update(Math.toDegrees(angles[2].toDouble()).toFloat(), Math.toDegrees(angles[1].toDouble()).toFloat())
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    val (x, y, z) = event.values
                    // Gravity direction gives the same two angles.
                    tilt = filter.update(
                        Math.toDegrees(atan2(x.toDouble(), z.toDouble())).toFloat(),
                        Math.toDegrees(atan2(y.toDouble(), z.toDouble())).toFloat(),
                    )
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start() {
        filter.reset()
        tilt = Offset.Zero
        val chosen = when (sensor) {
            TiltSensor.GAME_ROTATION_VECTOR -> rotation
            TiltSensor.ACCELEROMETER -> accelerometer
            TiltSensor.NONE -> null
        } ?: return
        sensors.registerListener(listener, chosen, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        sensors.unregisterListener(listener)
        tilt = Offset.Zero
    }
}

/** A tilt reading the cloud can read each frame without recomposing. */
@Stable
class Tilt internal constructor(private val source: TiltSource) {
    fun current(): Offset = source.tilt
}

/**
 * The phone's tilt while the screen is showing, or null when parallax is off or the phone has no
 * suitable sensor (the cloud then simply stays still).
 */
@Composable
fun rememberTilt(enabled: Boolean): Tilt? {
    val context = LocalContext.current
    val source = remember(context, enabled) {
        if (!enabled) null else (context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)?.let(::TiltSource)
            ?.takeIf { it.sensor != TiltSensor.NONE }
    } ?: return null
    androidx.lifecycle.compose.LifecycleStartEffect(source) {
        source.start()
        onStopOrDispose { source.stop() }
    }
    return remember(source) { Tilt(source) }
}
