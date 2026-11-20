package app.prayerhelper.android.ui.cloud

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ParallaxTest {
    // ---- Reduced motion and the other switches ----

    private fun scene(reduced: Boolean = false, lowRam: Boolean = false, effects: Boolean = true) =
        CloudScenes.of(50.0, releasingRain = false, reducedMotion = reduced, lowRamDevice = lowRam, motionEffects = effects)

    @Test fun parallax_runs_only_when_motion_is_allowed_and_the_tilt_effect_is_on() {
        assertTrue(scene().parallax)
        assertFalse("reduce motion", scene(reduced = true).parallax)
        assertFalse("entry-level phone", scene(lowRam = true).parallax)
        assertFalse("tilt effect off", scene(effects = false).parallax)
    }

    @Test fun reduced_motion_still_stops_every_other_movement_as_before() {
        val s = scene(reduced = true)
        assertFalse(s.animate)
        assertFalse(s.parallax)
    }

    // ---- The maths ----

    @Test fun nearer_layers_move_more_and_all_move_against_the_tilt() {
        val far = ParallaxMath.layerShift(1f, 0.25f, 1000f)
        val near = ParallaxMath.layerShift(1f, 0.9f, 1000f)
        assertTrue(far < 0 && near < 0) // tilt right, scene shifts left
        assertTrue(Math.abs(near) > Math.abs(far))
        assertEquals(-ParallaxMath.layerShift(-1f, 0.6f, 1000f), ParallaxMath.layerShift(1f, 0.6f, 1000f), 0.0001f)
    }

    @Test fun movement_is_small_and_never_exceeds_the_limit() {
        val max = ParallaxMath.layerShift(5f, 1f, 1000f) // over-tilt is clamped
        assertEquals(-1000f * ParallaxMath.MAX_SHIFT_FRACTION, max, 0.0001f)
        assertEquals(0f, ParallaxMath.layerShift(0f, 1f, 1000f), 0f)
    }

    @Test fun the_filter_starts_at_rest_follows_a_tilt_smoothly_and_recentres() {
        val filter = TiltFilter()
        val first = filter.update(30f, 0f) // phone picked up already tilted: that is rest
        assertEquals(0f, first.x, 0.0001f)
        var last = first
        repeat(50) { last = filter.update(30f + 20f, 0f) } // a real 20 degree tilt
        assertTrue("follows the tilt", last.x > 0.5f)
        assertTrue("stays within range", last.x <= 1f)
        repeat(1500) { last = filter.update(50f, 0f) } // held there: settles back to the middle
        assertEquals(0f, last.x, 0.05f)
    }

    @Test fun the_sensor_choice_prefers_the_rotation_vector_then_the_accelerometer() {
        assertEquals(TiltSensor.GAME_ROTATION_VECTOR, ParallaxMath.chooseSensor(true, true))
        assertEquals(TiltSensor.ACCELEROMETER, ParallaxMath.chooseSensor(false, true))
        assertEquals(TiltSensor.NONE, ParallaxMath.chooseSensor(false, false))
    }

    // ---- The sensor listener ----

    private val sensors: SensorManager get() =
        ApplicationProvider.getApplicationContext<Context>().getSystemService(Context.SENSOR_SERVICE) as SensorManager

    @Test fun the_listener_is_registered_only_between_start_and_stop() {
        shadowOf(sensors).addSensor(org.robolectric.shadows.ShadowSensor.newInstance(Sensor.TYPE_ACCELEROMETER))
        val source = TiltSource(sensors)
        assertEquals(TiltSensor.ACCELEROMETER, source.sensor)
        source.start()
        assertTrue(shadowOf(sensors).hasListener(listenerOf(source)))
        source.stop()
        assertFalse(shadowOf(sensors).hasListener(listenerOf(source)))
    }

    @Test fun without_any_motion_sensor_the_cloud_stays_still() {
        // The default Robolectric phone has none of these sensors until they are added.
        val source = TiltSource(sensors)
        if (source.sensor == TiltSensor.NONE) {
            source.start() // does nothing, and must not fail
            assertEquals(0f, source.tilt.x, 0f)
            source.stop()
        }
    }

    private fun listenerOf(source: TiltSource): android.hardware.SensorEventListener {
        val field = TiltSource::class.java.getDeclaredField("listener").apply { isAccessible = true }
        return field.get(source) as android.hardware.SensorEventListener
    }
}
