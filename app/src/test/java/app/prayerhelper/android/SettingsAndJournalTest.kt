package app.prayerhelper.android

import android.content.Context
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionKey
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.journal.JOURNAL_DELETE_CONFIRM_TAG
import app.prayerhelper.android.ui.journal.JOURNAL_EDIT_FIELD_TAG
import app.prayerhelper.android.ui.journal.JOURNAL_LOADED_TAG
import app.prayerhelper.android.ui.journal.JOURNAL_SAVE_TAG
import app.prayerhelper.android.ui.journal.journalDeleteTag
import app.prayerhelper.android.ui.journal.journalEditTag
import app.prayerhelper.android.ui.journey.JOURNEY_JOURNAL_BUTTON_TAG
import app.prayerhelper.android.ui.journey.JOURNEY_LOADED_TAG
import app.prayerhelper.android.ui.settings.AMBIENT_SWITCH_TAG
import app.prayerhelper.android.ui.settings.APP_LOCK_SWITCH_TAG
import app.prayerhelper.android.ui.settings.BACKUP_SWITCH_TAG
import app.prayerhelper.android.ui.settings.DND_SWITCH_TAG
import app.prayerhelper.android.ui.settings.ERASE_BUTTON_TAG
import app.prayerhelper.android.ui.settings.ERASE_CONFIRM_TAG
import app.prayerhelper.android.ui.settings.EXPORT_BUTTON_TAG
import app.prayerhelper.android.ui.settings.PASSPHRASE_AGAIN_TAG
import app.prayerhelper.android.ui.settings.PASSPHRASE_CONTINUE_TAG
import app.prayerhelper.android.ui.settings.PASSPHRASE_TAG
import app.prayerhelper.android.ui.settings.stillnessMinusTag
import app.prayerhelper.android.ui.settings.stillnessPlusTag
import app.prayerhelper.android.ui.settings.textSizeTag
import app.prayerhelper.android.ui.settings.translationTag
import dagger.hilt.android.EntryPointAccessors
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Milestone 11: the Settings screen, the Journal, privacy actions and the accessibility basics. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SettingsAndJournalTest {
    @get:Rule val composeRule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val data get() = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)
    private fun text(id: Int, vararg a: Any) = context.getString(id, *a)

    @Before fun prepare() {
        runBlocking {
            data.prayerPoints().create("Please guide us.", PrayerTheme.OTHER)
            data.settings().setOnboardingComplete(true)
        }
    }

    @After fun close() { scenario?.close() }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForTag(tag: String) = composeRule.waitUntilAtLeastOneExists(hasTestTag(tag), 10_000)

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForText(value: String) = composeRule.waitUntilAtLeastOneExists(hasText(value), 10_000)

    private fun waitUntilGone(tag: String) = composeRule.waitUntil(10_000) { composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isEmpty() }

    private fun openSettings() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForTag(AppTestTags.tab(TopLevelDestination.SETTINGS))
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.SETTINGS)).performClick()
        waitForTag(BACKUP_SWITCH_TAG)
    }

    private fun click(tag: String) = composeRule.onNodeWithTag(tag).performScrollTo().performClick()
    private fun settingsNow() = runBlocking { data.settings().current() }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitUntilSettings(check: (app.prayerhelper.android.core.data.settings.UserSettings) -> Boolean) =
        composeRule.waitUntil(10_000) { check(settingsNow()) }

    // ---- Settings ----

    @Test fun the_timers_translation_text_size_and_sound_settings_are_saved() {
        openSettings()
        click(stillnessPlusTag(SessionType.MORNING))
        waitUntilSettings { it.timers.stillnessFor(SessionType.MORNING) == Duration.ofMinutes(6) }
        click(stillnessMinusTag(SessionType.AFTERNOON))
        waitUntilSettings { it.timers.stillnessFor(SessionType.AFTERNOON) == Duration.ofMinutes(1) }
        composeRule.onNodeWithTag(stillnessMinusTag(SessionType.AFTERNOON)).performScrollTo().assertIsNotEnabled() // never below 1 minute

        click(translationTag(BibleTranslation.BSB))
        waitUntilSettings { it.translation == BibleTranslation.BSB }
        click(textSizeTag(1.2f))
        waitUntilSettings { it.textScale == 1.2f }
        click(AMBIENT_SWITCH_TAG)
        waitUntilSettings { it.ambientSoundEnabled }
        click(DND_SWITCH_TAG)
        waitUntilSettings { it.dndDuringSessions }
        click(BACKUP_SWITCH_TAG)
        waitUntilSettings { !it.includePrayerDataInBackup }
    }

    @Test fun the_app_lock_cannot_be_switched_on_without_a_screen_lock_on_the_phone() {
        openSettings()
        click(APP_LOCK_SWITCH_TAG)
        waitForText(text(R.string.settings_lock_needs_secure))
        assertFalse(settingsNow().appLockEnabled)
    }

    @Test fun switches_are_single_controls_with_a_switch_role_and_a_large_touch_area() {
        openSettings()
        listOf(AMBIENT_SWITCH_TAG, APP_LOCK_SWITCH_TAG, DND_SWITCH_TAG, BACKUP_SWITCH_TAG).forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
                .assertHeightIsAtLeast(48.dp)
        }
        composeRule.onNodeWithTag(stillnessPlusTag(SessionType.MORNING)).performScrollTo().assertHeightIsAtLeast(48.dp)
    }

    @Test fun export_needs_a_matching_passphrase_of_at_least_eight_characters() {
        openSettings()
        click(EXPORT_BUTTON_TAG)
        waitForTag(PASSPHRASE_TAG)
        composeRule.onNodeWithText(text(R.string.transfer_passphrase_warning)).assertIsDisplayed() // cannot be recovered
        composeRule.onNodeWithTag(PASSPHRASE_CONTINUE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(PASSPHRASE_TAG).performTextInput("short")
        composeRule.onNodeWithText(text(R.string.transfer_passphrase_short)).assertIsDisplayed()
        composeRule.onNodeWithTag(PASSPHRASE_TAG).performTextInput("er and longer")
        composeRule.onNodeWithTag(PASSPHRASE_AGAIN_TAG).performTextInput("different")
        composeRule.onNodeWithText(text(R.string.transfer_passphrase_mismatch)).assertIsDisplayed()
        composeRule.onNodeWithTag(PASSPHRASE_CONTINUE_TAG).assertIsNotEnabled()
    }

    @Test fun matching_passphrases_enable_continue() {
        openSettings()
        click(EXPORT_BUTTON_TAG)
        waitForTag(PASSPHRASE_TAG)
        composeRule.onNodeWithTag(PASSPHRASE_TAG).performTextInput("a good passphrase")
        composeRule.onNodeWithTag(PASSPHRASE_AGAIN_TAG).performTextInput("a good passphrase")
        composeRule.onNodeWithTag(PASSPHRASE_CONTINUE_TAG).assertIsEnabled()
    }

    @Test fun delete_all_my_data_clears_everything_and_returns_to_the_welcome() {
        openSettings()
        runBlocking { data.journal().add(data.prayerPoints().active()!!.id, "Private words.") }
        click(ERASE_BUTTON_TAG)
        waitForTag(ERASE_CONFIRM_TAG)
        composeRule.onNodeWithTag(ERASE_CONFIRM_TAG).performClick()
        waitForTag("onboarding_next") // the app starts again as new
        runBlocking {
            assertEquals(null, data.prayerPoints().active())
            assertEquals(emptyList<Any>(), data.journal().observeAll().first())
            assertFalse(data.settings().current().onboardingComplete)
        }
    }

    @Test fun the_poppins_licence_is_shown_in_about_and_licences() {
        openSettings()
        composeRule.onNodeWithText(text(R.string.about_show_ofl)).performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.about_hide_ofl)).performScrollTo().assertIsDisplayed()
    }

    // ---- Journal ----

    private fun openJournal() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForTag(AppTestTags.tab(TopLevelDestination.JOURNEY))
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.JOURNEY)).performClick()
        waitForTag(JOURNEY_LOADED_TAG)
        composeRule.onNodeWithTag(app.prayerhelper.android.ui.journey.JOURNEY_CARD_TAG).performScrollTo().performClick()
        waitForTag(JOURNEY_JOURNAL_BUTTON_TAG)
        click(JOURNEY_JOURNAL_BUTTON_TAG)
        waitForTag(JOURNAL_LOADED_TAG)
    }

    @Test fun an_empty_journal_explains_where_reflections_appear() {
        openJournal()
        composeRule.onNodeWithText(text(R.string.journal_empty_title)).assertIsDisplayed()
    }

    @Test fun reflections_can_be_browsed_edited_and_deleted() {
        val point = runBlocking { data.prayerPoints().active()!! }
        val first = runBlocking { data.journal().add(point.id, "First reflection.", SessionKey(java.time.LocalDate.now(), SessionType.MORNING))!! }
        val second = runBlocking { data.journal().add(point.id, "Second reflection.")!! }
        openJournal()
        composeRule.onNodeWithText("First reflection.").assertIsDisplayed()
        composeRule.onNodeWithText("Second reflection.").assertIsDisplayed()

        click(journalEditTag(first.id))
        waitForTag(JOURNAL_EDIT_FIELD_TAG)
        composeRule.onNodeWithTag(JOURNAL_EDIT_FIELD_TAG).performTextClearance()
        composeRule.onNodeWithTag(JOURNAL_EDIT_FIELD_TAG).performTextInput("Updated reflection.")
        composeRule.onNodeWithTag(JOURNAL_SAVE_TAG).assertIsEnabled().performClick()
        waitUntilGone(JOURNAL_SAVE_TAG) // the dialog closes once the change is saved
        runBlocking { assertEquals("Updated reflection.", data.journal().entries(point.id).first { it.id == first.id }.text) }

        click(journalDeleteTag(second.id))
        waitForTag(JOURNAL_DELETE_CONFIRM_TAG)
        composeRule.onNodeWithTag(JOURNAL_DELETE_CONFIRM_TAG).performClick()
        waitUntilGone(JOURNAL_DELETE_CONFIRM_TAG)
        runBlocking { assertEquals(1, data.journal().entries(point.id).size) }
    }

    // ---- Text size ----

    @Test fun the_chosen_text_size_is_applied_on_top_of_the_phones_font_size() {
        runBlocking { data.settings().setTextScale(1.4f) }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForTag(AppTestTags.tab(TopLevelDestination.HOME))
        val layouts = composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions_GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                node.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
                results.firstOrNull()
            }
        assertTrue(layouts.isNotEmpty())
        assertTrue("font scale was ${layouts.first().layoutInput.density.fontScale}", layouts.all { it.layoutInput.density.fontScale >= 1.39f })
    }

    private val SemanticsActions_GetTextLayoutResult = androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult
}
