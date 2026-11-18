package app.prayerhelper.android.ui.cloud

import app.prayerhelper.android.core.domain.CloudVisualState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The cloud's appearance follows the approved thresholds (plan 3.2 rule 7). */
class CloudSceneTest {

    @Test
    fun `four visual states follow the water level`() {
        assertEquals(CloudVisualState.EMPTY, CloudScenes.of(0.0, false, false, false).state)
        assertEquals(CloudVisualState.EMPTY, CloudScenes.of(9.9, false, false, false).state)
        assertEquals(CloudVisualState.PARTIAL, CloudScenes.of(60.0, false, false, false).state)
        assertEquals(CloudVisualState.NEARLY_FULL, CloudScenes.of(85.0, false, false, false).state)
        assertEquals(CloudVisualState.FULL, CloudScenes.of(100.0, false, false, false).state)
    }

    @Test
    fun `the cloud looks heavier as it fills`() {
        val levels = listOf(0.0, 50.0, 80.0, 100.0).map { CloudScenes.of(it, false, false, false).heaviness }
        assertEquals(levels.sorted(), levels)
        assertEquals(0f, levels.first())
        assertEquals(1f, levels.last())
    }

    @Test
    fun `water height matches the water level and is kept between 0 and 100`() {
        assertEquals(0.6f, CloudScenes.of(60.0, false, false, false).waterFraction, 0.0001f)
        assertEquals(0f, CloudScenes.of(-5.0, false, false, false).waterFraction)
        assertEquals(1f, CloudScenes.of(140.0, false, false, false).waterFraction)
    }

    @Test
    fun `rain falls only while a fully prayed day's water is released`() {
        assertEquals(0, CloudScenes.of(100.0, releasingRain = false, reducedMotion = false, lowRamDevice = false).rainDrops)
        assertEquals(CloudScenes.RAIN_DROPS, CloudScenes.of(66.0, releasingRain = true, reducedMotion = false, lowRamDevice = false).rainDrops)
    }

    @Test
    fun `reduced motion and entry-level phones turn movement off`() {
        assertTrue(CloudScenes.of(50.0, true, reducedMotion = false, lowRamDevice = false).animate)
        assertFalse(CloudScenes.of(50.0, true, reducedMotion = true, lowRamDevice = false).animate)
        val lowRam = CloudScenes.of(50.0, true, reducedMotion = false, lowRamDevice = true)
        assertFalse(lowRam.animate)
        assertEquals(CloudScenes.RAIN_DROPS_LOW_RAM, lowRam.rainDrops)
        assertEquals(CloudScenes.BACKGROUND_CLOUDS_LOW_RAM, lowRam.backgroundClouds)
    }
}
