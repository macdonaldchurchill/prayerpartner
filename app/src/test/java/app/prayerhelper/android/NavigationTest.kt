package app.prayerhelper.android

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.designsystem.PoppinsFontFamily
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.home.REQUEST_CARD_TAG
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The five-tab app after onboarding has been completed. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [26, 36]) // Android 8.0 (minimum supported) and Android 16 (target)
class NavigationTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun completeOnboardingAndLaunch() {
        val data = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)
        runBlocking {
            if (data.prayerPoints().active() == null) data.prayerPoints().create(REQUEST, PrayerTheme.GUIDANCE_AND_DECISIONS)
            data.settings().setOnboardingComplete(true)
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForHome()
    }

    /** Home loads from the database in the background; wait until it has. */
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForHome() = composeRule.waitUntilAtLeastOneExists(hasTestTag(REQUEST_CARD_TAG), 10_000)

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForSessionHub() = composeRule.waitUntilAtLeastOneExists(hasTestTag("hub_MORNING"), 10_000)

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun waitForTag(tag: String) = composeRule.waitUntilAtLeastOneExists(hasTestTag(tag), 10_000)

    @After fun close() = scenario.close()

    private fun text(resId: Int, vararg args: Any) = context.getString(resId, *args)

    @Test
    fun app_has_exactly_five_tabs_in_the_approved_order() {
        assertEquals(
            listOf("home", "prayer", "journey", "history", "settings"),
            TopLevelDestination.entries.map { it.route },
        )
        TopLevelDestination.entries.forEach { destination ->
            composeRule.onNodeWithTag(AppTestTags.tab(destination)).assertIsDisplayed()
            composeRule.onNodeWithText(text(destination.labelRes)).assertIsDisplayed()
        }
    }

    @Test
    fun app_opens_on_home_with_the_prayer_request() {
        composeRule.onNodeWithTag(AppTestTags.screen(TopLevelDestination.HOME)).assertIsDisplayed()
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.HOME)).assertIsSelected()
        composeRule.onNodeWithTag(REQUEST_CARD_TAG).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("“$REQUEST”").assertIsDisplayed()
    }

    @Test
    fun tapping_each_tab_shows_its_own_screen_and_selects_only_that_tab() {
        TopLevelDestination.entries.forEach { destination ->
            composeRule.onNodeWithTag(AppTestTags.tab(destination)).performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(AppTestTags.screen(destination)).assertIsDisplayed()
            if (destination != TopLevelDestination.HOME) {
                // Look inside the screen only: some titles (e.g. "History") match their tab label.
                val insideScreen = hasAnyAncestor(hasTestTag(AppTestTags.screen(destination)))
                composeRule.onNode(hasText(text(destination.titleRes)) and insideScreen).assertIsDisplayed()
                // Only Settings is still a placeholder; the other tabs are built.
                if (destination in setOf(TopLevelDestination.SETTINGS)) {
                    composeRule.onNode(hasText(text(R.string.coming_soon)) and insideScreen).assertIsDisplayed()
                }
            }
            composeRule.onNodeWithTag(AppTestTags.tab(destination)).assertIsSelected()
            TopLevelDestination.entries.filter { it != destination }.forEach { other ->
                composeRule.onNodeWithTag(AppTestTags.tab(other)).assertIsNotSelected()
            }
        }
    }

    @Test
    fun back_from_any_other_tab_returns_to_home() {
        TopLevelDestination.entries.filter { it != TopLevelDestination.HOME }.forEach { destination ->
            composeRule.onNodeWithTag(AppTestTags.tab(destination)).performClick()
            composeRule.waitForIdle()
            Espresso.pressBack()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(AppTestTags.screen(TopLevelDestination.HOME)).assertIsDisplayed()
            composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.HOME)).assertIsSelected()
        }
    }

    @Test
    fun no_screen_shows_a_milestone_number() {
        TopLevelDestination.entries.forEach { destination ->
            composeRule.onNodeWithTag(AppTestTags.tab(destination)).performClick()
            composeRule.waitForIdle()
            val texts = composeRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }
            assertFalse("milestone shown on ${destination.route}: $texts", texts.any { it.contains("Milestone") })
        }
    }

    @Test
    fun settings_shows_the_installed_version() {
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.SETTINGS)).performClick()
        composeRule.onNodeWithText(
            text(R.string.version_label, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settings_explains_that_prayer_data_stays_on_the_phone_and_shows_the_backup_status() {
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.SETTINGS)).performClick()
        composeRule.onNodeWithText(text(R.string.data_stored_on_phone)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(app.prayerhelper.android.ui.BACKUP_LINE_TAG).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun every_text_on_every_tab_is_drawn_in_poppins() {
        TopLevelDestination.entries.forEach { destination ->
            composeRule.onNodeWithTag(AppTestTags.tab(destination)).performClick()
            composeRule.waitForIdle()
            // These screens load from the database before they show their content.
            when (destination) {
                TopLevelDestination.PRAYER -> waitForSessionHub()
                TopLevelDestination.JOURNEY -> waitForTag(app.prayerhelper.android.ui.journey.JOURNEY_LOADED_TAG)
                TopLevelDestination.HISTORY -> waitForTag(app.prayerhelper.android.ui.history.HISTORY_LOADED_TAG)
                else -> Unit
            }
            val textNodes = composeRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
                .fetchSemanticsNodes()
            assertTrue("too few text nodes on ${destination.route}", textNodes.size >= 8)
            textNodes.forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
                layouts.forEach { layout ->
                    assertSame(
                        "Text '${layout.layoutInput.text}' on ${destination.route} is not Poppins",
                        PoppinsFontFamily,
                        layout.layoutInput.style.fontFamily,
                    )
                }
            }
        }
    }

    @Test
    fun app_does_not_request_internet_or_network_state_permission() {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions?.toList().orEmpty()
        assertFalse("INTERNET must not be requested: $requested", "android.permission.INTERNET" in requested)
        assertFalse(
            "ACCESS_NETWORK_STATE must not be requested: $requested",
            "android.permission.ACCESS_NETWORK_STATE" in requested,
        )
    }

    private companion object {
        const val REQUEST = "Lord, guide my career"
    }
}
