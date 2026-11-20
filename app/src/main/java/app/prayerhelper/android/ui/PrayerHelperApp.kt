package app.prayerhelper.android.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.prayerhelper.android.BuildConfig
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.cloud.CloudPreviewScreen
import app.prayerhelper.android.ui.common.SkyBackground
import app.prayerhelper.android.ui.home.HomeRoute
import app.prayerhelper.android.ui.onboarding.OnboardingRoute
import app.prayerhelper.android.ui.prayerpoint.PrayerPointEditorRoute
import app.prayerhelper.android.ui.history.ARG_ID
import app.prayerhelper.android.ui.history.HistoryDetailRoute
import app.prayerhelper.android.ui.history.HistoryRoute
import app.prayerhelper.android.ui.journey.CloseJourneyRoute
import app.prayerhelper.android.ui.journey.JourneyRoute
import app.prayerhelper.android.ui.journey.TestimonyRoute
import app.prayerhelper.android.ui.journal.JournalRoute
import app.prayerhelper.android.ui.settings.SettingsScreen
import app.prayerhelper.android.ui.session.PrayerHubRoute
import app.prayerhelper.android.ui.session.SessionRoute
import androidx.navigation.NavType
import androidx.navigation.navArgument

/** A pending "Later today" request from a reminder notification. */
object RescheduleRequests {
    val request = kotlinx.coroutines.flow.MutableStateFlow<app.prayerhelper.android.core.domain.SessionType?>(null)
}

/** Test tags used by the automated navigation tests. */
object AppTestTags {
    fun tab(destination: TopLevelDestination) = "tab_${destination.route}"
    fun screen(destination: TopLevelDestination) = "screen_${destination.route}"
}

private const val EDIT_REQUEST_ROUTE = "prayer_point/edit"
private const val CLOUD_PREVIEW_ROUTE = "debug/cloud"
private const val SESSION_ROUTE = "session/{type}"
private const val ANSWER_ROUTE = "journey/answer"
private const val CLOSE_ROUTE = "journey/close"
private const val HISTORY_DETAIL_ROUTE = "history/{id}"
private const val JOURNAL_ROUTE = "journal"

/** Onboarding on first launch; afterwards the five-tab app. */
@Composable
fun PrayerHelperApp(startViewModel: AppStartViewModel = hiltViewModel()) {
    val start by startViewModel.start.collectAsState()
    SkyBackground {
        when (start) {
            AppStart.LOADING -> Unit
            AppStart.ONBOARDING -> OnboardingRoute()
            AppStart.MAIN -> {
                MainShell()
                val pending by RescheduleRequests.request.collectAsState()
                pending?.let { type ->
                    app.prayerhelper.android.ui.reminders.RescheduleDialog(type, onDone = { RescheduleRequests.request.value = null })
                }
            }
        }
    }
}

@Composable
fun MainShell(navController: NavHostController = rememberNavController()) {
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            // A guided session fills the screen: no tabs to wander off to mid-prayer.
            val route by navController.currentBackStackEntryAsState()
            if (route?.destination?.route != SESSION_ROUTE) PrayerHelperBottomBar(navController)
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.START.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(TopLevelDestination.HOME.route) {
                HomeRoute(
                    onBeginPrayer = { navController.navigateToTab(TopLevelDestination.PRAYER) },
                    onEditRequest = { navController.navigate(EDIT_REQUEST_ROUTE) },
                    onCreateRequest = { navController.navigate(EDIT_REQUEST_ROUTE) },
                )
            }
            composable(TopLevelDestination.PRAYER.route) {
                PrayerHubRoute(onOpenSession = { navController.navigate("session/${it.name}") })
            }
            composable(SESSION_ROUTE, arguments = listOf(navArgument("type") { type = NavType.StringType })) {
                SessionRoute(
                    onLeave = { navController.popBackStack() },
                    onDone = { navController.navigateToTab(TopLevelDestination.HOME) },
                )
            }
            composable(TopLevelDestination.JOURNEY.route) {
                JourneyRoute(
                    onAnswered = { navController.navigate(ANSWER_ROUTE) },
                    onClose = { navController.navigate(CLOSE_ROUTE) },
                    onCreate = { navController.navigate(EDIT_REQUEST_ROUTE) },
                    onJournal = { navController.navigate(JOURNAL_ROUTE) },
                )
            }
            composable(JOURNAL_ROUTE) { JournalRoute(onBack = { navController.popBackStack() }) }
            composable(ANSWER_ROUTE) {
                TestimonyRoute(
                    onBack = { navController.popBackStack() },
                    onSaved = { id -> navController.navigate("history/$id") { popUpTo(ANSWER_ROUTE) { inclusive = true } } },
                )
            }
            composable(CLOSE_ROUTE) {
                CloseJourneyRoute(
                    onBack = { navController.popBackStack() },
                    onClosed = { id -> navController.navigate("history/$id") { popUpTo(CLOSE_ROUTE) { inclusive = true } } },
                )
            }
            composable(TopLevelDestination.HISTORY.route) {
                HistoryRoute(onOpen = { id -> navController.navigate("history/$id") })
            }
            composable(HISTORY_DETAIL_ROUTE, arguments = listOf(navArgument(ARG_ID) { type = NavType.LongType })) {
                HistoryDetailRoute(onBack = { navController.popBackStack() })
            }
            composable(TopLevelDestination.SETTINGS.route) {
                SettingsScreen(onOpenCloudPreview = { navController.navigate(CLOUD_PREVIEW_ROUTE) })
            }
            if (BuildConfig.DEBUG) composable(CLOUD_PREVIEW_ROUTE) { CloudPreviewScreen() }
            composable(EDIT_REQUEST_ROUTE) { PrayerPointEditorRoute(onDone = { navController.popBackStack() }) }
        }
    }
}

private fun NavHostController.navigateToTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        // Keep one copy of each tab: back always returns to Home, then exits.
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun PrayerHelperBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = { navController.navigateToTab(destination) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.labelRes)) },
                modifier = Modifier.testTag(AppTestTags.tab(destination)),
            )
        }
    }
}
