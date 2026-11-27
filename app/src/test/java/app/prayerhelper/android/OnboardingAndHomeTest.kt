package app.prayerhelper.android

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.CLOUD_PREVIEW_BUTTON_TAG
import app.prayerhelper.android.ui.cloud.PREVIEW_CLOUD_TAG
import app.prayerhelper.android.ui.cloud.PREVIEW_SLIDER_TAG
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.ui.home.BEGIN_TAG
import app.prayerhelper.android.ui.home.CLOUD_TAG
import app.prayerhelper.android.ui.home.PERCENT_TAG
import app.prayerhelper.android.ui.home.REQUEST_CARD_TAG
import app.prayerhelper.android.ui.prayerpoint.REQUEST_FIELD_TAG
import app.prayerhelper.android.ui.youtube.BUTTON_TAG
import app.prayerhelper.android.ui.youtube.TAG as YOUTUBE_CARD_TAG
import app.prayerhelper.android.ui.youtube.YouTubeChannel
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Milestone 3: onboarding, the first request, Home, editing and the YouTube section. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class OnboardingAndHomeTest {

    @get:Rule val composeRule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val data get() = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)

    @After fun close() { scenario?.close() }

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitForIdle()
    }

    private fun text(resId: Int, vararg args: Any) = context.getString(resId, *args)

    /** Home loads from the database in the background; wait until it has. */
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForTag(tag: String) = composeRule.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasTestTag(tag), 10_000)

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForText(value: String) = composeRule.waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText(value), 10_000)
    /** Home reloads in the background after the editor closes: wait until the request card shows the new words. */
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForCardText(value: String) = composeRule.waitUntilAtLeastOneExists(
        androidx.compose.ui.test.hasTestTag(REQUEST_CARD_TAG).and(hasText(value, substring = true)), 10_000,
    )

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitGone(tag: String) = composeRule.waitUntilDoesNotExist(androidx.compose.ui.test.hasTestTag(tag), 10_000)
    private fun next() = composeRule.onNodeWithTag("onboarding_next").performScrollTo().performClick()

    @Test
    fun fresh_install_goes_through_onboarding_to_home_and_survives_a_restart() {
        launch()
        // Four introduction pages.
        composeRule.onNodeWithText(text(R.string.onboarding_welcome_title)).assertIsDisplayed()
        next(); composeRule.onNodeWithText(text(R.string.onboarding_one_request_title)).assertIsDisplayed()
        next(); composeRule.onNodeWithText(text(R.string.onboarding_sessions_title)).assertIsDisplayed()
        next(); composeRule.onNodeWithText(text(R.string.onboarding_privacy_title)).assertIsDisplayed()
        next()

        // The request is required, with a theme.
        next()
        composeRule.onNodeWithText(text(R.string.request_error_empty)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.theme_error)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(REQUEST_FIELD_TAG).performScrollTo().performTextInput(REQUEST)
        composeRule.onNodeWithTag("theme_PROVISION_AND_WORK").performScrollTo().performClick()
        next()

        // Preferences: a translation must be chosen; the name is optional.
        composeRule.onNodeWithTag("onboarding_preferences").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_finish").performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.translation_error)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("first_name_field").performScrollTo().performTextInput("Ada")
        composeRule.onNodeWithTag("translation_WEB").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_finish").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Home: the request, the cloud at 0%, the three sessions and Begin prayer.
        assertHome()

        runBlocking {
            assertEquals(REQUEST, data.prayerPoints().active()!!.text)
            assertEquals(PrayerTheme.PROVISION_AND_WORK, data.prayerPoints().active()!!.theme)
            assertEquals("Ada", data.profile().firstName())
            assertEquals(BibleTranslation.WEB, data.settings().current().translation)
            assertTrue(data.settings().current().onboardingComplete)
        }

        // Restart the screen: still Home, nothing lost.
        scenario!!.recreate()
        composeRule.waitForIdle()
        assertHome()
    }

    private fun assertHome() {
        waitForTag(CLOUD_TAG)
        composeRule.onNodeWithTag(CLOUD_TAG).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(PERCENT_TAG).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("0%").assertIsDisplayed()
        composeRule.onNodeWithText("$REQUEST").performScrollTo().assertIsDisplayed()
        // The session that is open now (or next) shows with an Open button, or when it opens.
        val nextSession = androidx.compose.ui.test.hasTestTag("session_MORNING")
            .or(androidx.compose.ui.test.hasTestTag("session_AFTERNOON")).or(androidx.compose.ui.test.hasTestTag("session_EVENING"))
        composeRule.onAllNodes(nextSession).onFirst().performScrollTo().assertIsDisplayed()
        composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag(BEGIN_TAG).or(androidx.compose.ui.test.hasTestTag(app.prayerhelper.android.ui.home.NEXT_TAG)))
            .onFirst().performScrollTo().assertIsDisplayed()
    }

    @Test
    fun the_request_can_be_edited_from_home_and_stays_the_same_journey() {
        val id = seedHome()
        launch()
        waitForTag(REQUEST_CARD_TAG)
        composeRule.onNodeWithTag(REQUEST_CARD_TAG).performScrollTo().performClick()
        waitForText("Lord, I am trusting You for a new employment opportunity.")
        composeRule.onNodeWithTag(REQUEST_FIELD_TAG).performTextClearance()
        composeRule.onNodeWithTag(REQUEST_FIELD_TAG).performTextInput("Lord, open the right door for my career")
        composeRule.onNodeWithTag("editor_save").performScrollTo().performClick()
        waitGone(REQUEST_FIELD_TAG)
        waitForCardText("Lord, open the right door for my career")
        runBlocking { assertEquals(id, data.prayerPoints().active()!!.id) }
    }

    @Test
    fun home_shows_the_join_us_for_live_prayer_section_and_opens_the_youtube_app() {
        seedHome()
        launch()
        waitForTag(REQUEST_CARD_TAG)
        composeRule.onNodeWithTag(YOUTUBE_CARD_TAG).performScrollTo()
        composeRule.onNodeWithText(text(R.string.youtube_title)).performScrollTo().assertIsDisplayed()
        listOf(R.string.youtube_point_morning, R.string.youtube_point_daily, R.string.youtube_point_live, R.string.youtube_point_devotionals)
            .forEach { composeRule.onNodeWithText("•  " + text(it)).performScrollTo().assertIsDisplayed() }
        composeRule.onNodeWithTag(BUTTON_TAG).performScrollTo().performClick()
        var started: Intent? = null
        scenario!!.onActivity { started = shadowOf(it).nextStartedActivity }
        requireNotNull(started)
        assertEquals(Intent.ACTION_VIEW, started!!.action)
        assertEquals(YouTubeChannel.URL, started!!.dataString)
        assertEquals(YouTubeChannel.YOUTUBE_APP_PACKAGE, started!!.`package`)
    }

    @Test
    fun the_youtube_link_falls_back_to_the_browser_when_the_youtube_app_is_missing() {
        val launched = mutableListOf<Intent>()
        val opened = YouTubeChannel.open { intent ->
            if (intent.`package` != null) throw android.content.ActivityNotFoundException()
            launched += intent
        }
        assertTrue(opened)
        assertEquals(1, launched.size)
        assertNull(launched.single().`package`)
        assertEquals("https://www.youtube.com/@prayer.partner?sub_confirmation=1", launched.single().dataString)
        assertEquals(false, YouTubeChannel.open { throw android.content.ActivityNotFoundException() })
    }

    @Test
    fun home_offers_a_new_journey_when_no_request_is_active() {
        runBlocking { data.settings().setOnboardingComplete(true) }
        launch()
        waitForText(text(R.string.home_no_request_title))
        composeRule.onNodeWithText(text(R.string.home_no_request_title)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.home_create_request)).performScrollTo().performClick()
        composeRule.onNodeWithTag(REQUEST_FIELD_TAG).performTextInput("Healing for my mother")
        composeRule.onNodeWithTag("theme_HEALING_AND_HEALTH").performScrollTo().performClick()
        composeRule.onNodeWithTag("editor_save").performScrollTo().performClick()
        waitGone(REQUEST_FIELD_TAG)
        waitForTag(REQUEST_CARD_TAG)
        waitForCardText("Healing for my mother")
    }

    @Test
    fun home_cloud_describes_its_level_for_talkback() {
        seedHome()
        launch()
        waitForTag(CLOUD_TAG)
        composeRule.onNodeWithContentDescription(text(R.string.home_cloud_description, 0)).assertExists()
    }

    @Test
    fun the_cloud_preview_shows_every_level_in_test_builds() {
        seedHome()
        launch()
        waitForTag(REQUEST_CARD_TAG)
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.SETTINGS)).performClick()
        composeRule.onNodeWithTag(CLOUD_PREVIEW_BUTTON_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(PREVIEW_CLOUD_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.cloud_preview_level, 60)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(PREVIEW_SLIDER_TAG).performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(100f) }
        composeRule.onNodeWithText(text(R.string.cloud_preview_level, 100)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.cloud_preview_state, "FULL")).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(text(R.string.home_cloud_description, 100)).assertExists()
    }

    private fun seedHome(): Long = runBlocking {
        val id = (data.prayerPoints().create(REQUEST, PrayerTheme.PROVISION_AND_WORK) as app.prayerhelper.android.core.data.PrayerPointResult.Success).prayerPoint.id
        data.settings().setOnboardingComplete(true)
        id
    }

    private companion object {
        const val REQUEST = "Lord, I am trusting You for a new employment opportunity."
    }
}
