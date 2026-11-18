package app.prayerhelper.android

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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.designsystem.PoppinsFontFamily
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import org.junit.Assert.assertEquals
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Fast JVM tests (Robolectric) of the real app shell on Android 8.0 and Android 16. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [26, 36]) // Android 8.0 (minimum supported) and Android 16 (target)
class NavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun text(resId: Int, vararg args: Any) = composeRule.activity.getString(resId, *args)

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
    fun app_opens_on_home_with_home_tab_selected() {
        composeRule.onNodeWithTag(AppTestTags.screen(TopLevelDestination.HOME)).assertIsDisplayed()
        composeRule.onNodeWithTag(AppTestTags.tab(TopLevelDestination.HOME)).assertIsSelected()
        composeRule.onNodeWithText(text(R.string.home_title)).assertIsDisplayed()
    }

    @Test
    fun tapping_each_tab_shows_its_own_screen_and_selects_only_that_tab() {
        TopLevelDestination.entries.forEach { destination ->
            composeRule.onNodeWithTag(AppTestTags.tab(destination)).performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(AppTestTags.screen(destination)).assertIsDisplayed()
            // Look inside the screen only: some titles (e.g. "History") match their tab label.
            val insideScreen = hasAnyAncestor(hasTestTag(AppTestTags.screen(destination)))
            composeRule.onNode(hasText(text(destination.titleRes)) and insideScreen).assertIsDisplayed()
            composeRule.onNode(
                hasText(text(R.string.coming_in_milestone, destination.milestone)) and insideScreen,
            ).assertIsDisplayed()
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
        // A fresh install has never been backed up.
        composeRule.onNodeWithText(text(R.string.backup_none_yet)).assertIsDisplayed()
    }

    @Test
    fun every_text_on_every_tab_is_drawn_in_poppins() {
        TopLevelDestination.entries.forEach { destination ->
            composeRule.onNodeWithTag(AppTestTags.tab(destination)).performClick()
            composeRule.waitForIdle()
            val textNodes = composeRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
                .fetchSemanticsNodes()
            // Screen title, body, milestone note and all five tab labels at least.
            assertTrue("too few text nodes on ${destination.route}", textNodes.size >= 8)
            textNodes.forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
                assertTrue("no text layout for ${node.config.getOrNull(SemanticsProperties.Text)}", layouts.isNotEmpty())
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
        val context = composeRule.activity
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions?.toList().orEmpty()
        assertFalse("INTERNET must not be requested: $requested", "android.permission.INTERNET" in requested)
        assertFalse(
            "ACCESS_NETWORK_STATE must not be requested: $requested",
            "android.permission.ACCESS_NETWORK_STATE" in requested,
        )
    }
}
