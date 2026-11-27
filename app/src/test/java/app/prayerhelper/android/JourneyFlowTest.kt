package app.prayerhelper.android

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.data.TestimonyInput
import app.prayerhelper.android.core.domain.JourneyStatus
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.history.HISTORY_DELETE_CONFIRM_TAG
import app.prayerhelper.android.ui.history.HISTORY_DELETE_TAG
import app.prayerhelper.android.ui.history.HISTORY_DETAIL_TAG
import app.prayerhelper.android.ui.history.HISTORY_LOADED_TAG
import app.prayerhelper.android.ui.home.NO_REQUEST_TAG
import app.prayerhelper.android.ui.journey.CLOSE_CONFIRM_TAG
import app.prayerhelper.android.ui.journey.CLOSE_NOTE_TAG
import app.prayerhelper.android.ui.journey.JOURNEY_ANSWERED_BUTTON_TAG
import app.prayerhelper.android.ui.journey.JOURNEY_CALENDAR_TAG
import app.prayerhelper.android.ui.journey.JOURNEY_CLOSE_BUTTON_TAG
import app.prayerhelper.android.ui.journey.JOURNEY_LOADED_TAG
import app.prayerhelper.android.ui.journey.TESTIMONY_HAPPENED_TAG
import app.prayerhelper.android.ui.journey.TESTIMONY_SAVE_TAG
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Milestone 8: Journey, Answered, Closed and History in the running app. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class JourneyFlowTest {
    @get:Rule val composeRule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val data get() = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)
    private fun text(id: Int, vararg a: Any) = context.getString(id, *a)

    @Before fun prepare() {
        runBlocking {
            data.prayerPoints().create(REQUEST, PrayerTheme.HEALING_AND_HEALTH)
            data.settings().setOnboardingComplete(true)
        }
    }

    @After fun close() { scenario?.close() }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForTag(tag: String) = composeRule.waitUntilAtLeastOneExists(hasTestTag(tag), 10_000)

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForText(value: String) = composeRule.waitUntilAtLeastOneExists(hasText(value), 10_000)

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForExactText(value: String) = composeRule.waitUntilAtLeastOneExists(hasText(value, substring = false), 10_000)

    /** The Journey tab lists the journey; its card opens the details (the answered, close and reflections actions). */
    private fun openJourneyDetails() {
        composeRule.onNodeWithTag(app.prayerhelper.android.ui.journey.JOURNEY_CARD_TAG).performScrollTo().performClick()
        waitForTag(JOURNEY_CALENDAR_TAG)
    }

    private fun launchTo(tab: TopLevelDestination, loadedTag: String) {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitForIdle()
        waitForTag(AppTestTags.tab(tab))
        composeRule.onNodeWithTag(AppTestTags.tab(tab)).performClick()
        waitForTag(loadedTag)
    }

    @Test fun the_journey_screen_shows_the_request_day_one_and_a_calendar_without_streaks() {
        launchTo(TopLevelDestination.JOURNEY, JOURNEY_LOADED_TAG)
        openJourneyDetails()
        composeRule.onNodeWithText("$REQUEST").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.journey_day, 1)).assertIsDisplayed()
        composeRule.onNodeWithTag(JOURNEY_CALENDAR_TAG).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(text(R.string.journey_this_week, 0, 21)).performScrollTo().assertIsDisplayed()
    }

    @Test fun marking_a_prayer_answered_saves_the_testimony_and_ends_the_journey() {
        launchTo(TopLevelDestination.JOURNEY, JOURNEY_LOADED_TAG)
        openJourneyDetails()
        composeRule.onNodeWithTag(JOURNEY_ANSWERED_BUTTON_TAG).performScrollTo().performClick()
        waitForTag(TESTIMONY_SAVE_TAG)

        // What happened is required: saving without it keeps the form open.
        composeRule.onNodeWithTag(TESTIMONY_SAVE_TAG).performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.testimony_required)).performScrollTo().assertIsDisplayed()
        runBlocking { assertEquals(JourneyStatus.ACTIVE, data.prayerPoints().active()!!.status) }

        composeRule.onNodeWithTag(TESTIMONY_HAPPENED_TAG).performScrollTo().performTextInput("The test came back clear.")
        composeRule.onNodeWithTag(TESTIMONY_SAVE_TAG).performScrollTo().performClick()
        waitForTag(HISTORY_DETAIL_TAG)

        waitForExactText(text(R.string.history_answered)) // the page loads from the database
        composeRule.onNodeWithText("The test came back clear.").performScrollTo().assertIsDisplayed()
        runBlocking {
            assertNull(data.prayerPoints().active())
            val ended = data.prayerPoints().history.first().single()
            assertEquals(JourneyStatus.ANSWERED, ended.status)
            assertEquals("The test came back clear.", data.prayerPoints().testimonyFor(ended.id)!!.whatHappened)
        }
    }

    @Test fun closing_a_journey_keeps_it_in_history_as_closed_with_its_note_and_allows_a_new_request() {
        launchTo(TopLevelDestination.JOURNEY, JOURNEY_LOADED_TAG)
        openJourneyDetails()
        composeRule.onNodeWithTag(JOURNEY_CLOSE_BUTTON_TAG).performScrollTo().performClick()
        waitForTag(CLOSE_NOTE_TAG)
        composeRule.onNodeWithTag(CLOSE_NOTE_TAG).performTextInput("Entrusting this to God.")
        composeRule.onNodeWithTag(CLOSE_CONFIRM_TAG).performScrollTo().performClick()
        waitForTag(HISTORY_DETAIL_TAG)

        waitForText(text(R.string.history_closed))
        waitForText("Entrusting this to God.")
        composeRule.onNodeWithText("Entrusting this to God.").performScrollTo().assertIsDisplayed()
        runBlocking {
            assertNull(data.prayerPoints().active())
            val ended = data.prayerPoints().history.first().single()
            assertEquals(JourneyStatus.CLOSED, ended.status)
            assertNull(data.prayerPoints().testimonyFor(ended.id)) // Answered and Closed stay separate
            // A new request can now be started (rule R1 only limits ACTIVE ones).
            assertNotNull(data.prayerPoints().create("A new request.", PrayerTheme.OTHER))
            assertEquals("A new request.", data.prayerPoints().active()!!.text)
        }
    }

    @Test fun history_lists_ended_journeys_and_a_journey_can_be_deleted() {
        runBlocking {
            val point = data.prayerPoints().active()!!
            data.prayerPoints().markAnswered(point.id, TestimonyInput("Healing", "Healed.", LocalDate.now()))
        }
        launchTo(TopLevelDestination.HISTORY, HISTORY_LOADED_TAG)
        composeRule.onNodeWithText("“$REQUEST”").assertIsDisplayed()
        waitForExactText(text(R.string.history_answered))

        composeRule.onNodeWithText("“$REQUEST”").performClick()
        waitForTag(HISTORY_DETAIL_TAG)
        waitForText("Healed.")
        composeRule.onNodeWithText("Healed.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(HISTORY_DELETE_TAG).performScrollTo().performClick()
        composeRule.onNodeWithTag(HISTORY_DELETE_CONFIRM_TAG).performClick()

        waitForText(text(R.string.history_empty_title))
        runBlocking { assertEquals(emptyList<Any>(), data.prayerPoints().history.first()) }
    }

    @Test fun with_no_active_request_the_journey_screen_offers_to_start_one() {
        runBlocking { data.prayerPoints().close(data.prayerPoints().active()!!.id) }
        launchTo(TopLevelDestination.JOURNEY, JOURNEY_LOADED_TAG)
        composeRule.onNodeWithText(text(R.string.journey_none_title)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.HOME)).performClick()
        waitForTag(NO_REQUEST_TAG)
    }

    private companion object {
        const val REQUEST = "Please heal my mother."
    }
}
