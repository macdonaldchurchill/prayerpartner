package app.prayerhelper.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.cloud.MOTION_EFFECTS_SWITCH_TAG
import app.prayerhelper.android.ui.cloud.REDUCE_MOTION_SWITCH_TAG
import app.prayerhelper.android.ui.home.CLOUD_TAG
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Milestone 10: the motion settings, and the cloud still showing with every combination. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MotionSettingsTest {
    @get:Rule val composeRule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null
    private val data get() = EntryPointAccessors.fromApplication(ApplicationProvider.getApplicationContext(), DataEntryPoint::class.java)

    @Before fun prepare() {
        runBlocking {
            data.prayerPoints().create("Please guide us.", PrayerTheme.OTHER)
            data.settings().setOnboardingComplete(true)
        }
    }

    @After fun close() { scenario?.close() }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForTag(tag: String) = composeRule.waitUntilAtLeastOneExists(hasTestTag(tag), 10_000)

    @Test fun the_motion_switches_are_saved_and_the_cloud_still_shows_on_home() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForTag(AppTestTags.tab(TopLevelDestination.SETTINGS))
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.SETTINGS)).performClick()
        waitForTag(REDUCE_MOTION_SWITCH_TAG)
        runBlocking { assertFalse(data.settings().current().reducedMotion) }
        runBlocking { assertTrue(data.settings().current().motionEffectsEnabled) }

        composeRule.onNodeWithTag(REDUCE_MOTION_SWITCH_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(MOTION_EFFECTS_SWITCH_TAG).performScrollTo().performClick()
        composeRule.waitUntil(10_000) {
            runBlocking { data.settings().current().let { it.reducedMotion && !it.motionEffectsEnabled } }
        }

        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.HOME)).performClick()
        waitForTag(CLOUD_TAG)
        composeRule.onNodeWithTag(CLOUD_TAG).assertIsDisplayed() // the cloud still shows, only still
    }
}
