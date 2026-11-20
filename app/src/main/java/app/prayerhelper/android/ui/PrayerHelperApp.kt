package app.prayerhelper.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import app.prayerhelper.android.core.designsystem.PhGlass
import app.prayerhelper.android.core.designsystem.phGlass
import app.prayerhelper.android.core.designsystem.phTween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.core.designsystem.LocalReducedMotion
import app.prayerhelper.android.core.designsystem.PhMotion
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
    val reduced = LocalReducedMotion.current
    val drift = with(LocalDensity.current) { PhMotion.DriftDp.dp.roundToPx() }
    val tabRoutes = remember { TopLevelDestination.entries.map { it.route }.toSet() }
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            // A guided session fills the screen: the tabs slide away so there is nowhere to wander off to mid-prayer.
            val route by navController.currentBackStackEntryAsState()
            AnimatedVisibility(
                visible = route?.destination?.route != SESSION_ROUTE,
                enter = if (reduced) EnterTransition.None else slideInVertically(tween(PhMotion.Emphasis, easing = PhMotion.Settle)) { it } + fadeIn(),
                exit = if (reduced) ExitTransition.None else slideOutVertically(tween(PhMotion.Standard, easing = PhMotion.Exit)) { it } + fadeOut(),
            ) { PrayerHelperBottomBar(navController) }
        },
    ) { innerPadding ->
        // Content ends above the floating bar, so scrolling and TalkBack focus never leave an item under the glass.
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.START.route,
            modifier = Modifier.padding(innerPadding),
            // Moving between the tabs fades through; going deeper drifts in from the side and back drifts out.
            enterTransition = {
                val tabSwitch = initialState.destination.route in tabRoutes && targetState.destination.route in tabRoutes
                when {
                    reduced -> EnterTransition.None
                    tabSwitch -> fadeIn(tween(PhMotion.Standard, 60, PhMotion.Settle))
                    else -> fadeIn(tween(PhMotion.Emphasis, easing = PhMotion.Settle)) +
                        slideInHorizontally(tween(PhMotion.Emphasis, easing = PhMotion.Settle)) { drift }
                }
            },
            exitTransition = { if (reduced) ExitTransition.None else fadeOut(tween(PhMotion.Quick, easing = PhMotion.Exit)) },
            popEnterTransition = {
                if (reduced) EnterTransition.None
                else fadeIn(tween(PhMotion.Emphasis, easing = PhMotion.Settle)) +
                    slideInHorizontally(tween(PhMotion.Emphasis, easing = PhMotion.Settle)) { -drift / 2 }
            },
            popExitTransition = {
                if (reduced) ExitTransition.None
                else fadeOut(tween(PhMotion.Standard, easing = PhMotion.Exit)) +
                    slideOutHorizontally(tween(PhMotion.Standard, easing = PhMotion.Exit)) { drift }
            },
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

/** The tab bar: a floating glass capsule with a soft glow behind the chosen tab. */
@Composable
private fun PrayerHelperBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val reduced = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary

    Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 16.dp, vertical = 8.dp)) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.fillMaxWidth().phGlass(radius = 32.dp, level = PhGlass.Floating),
        ) {
            TopLevelDestination.entries.forEach { destination ->
                val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                val glow by animateFloatAsState(if (selected) 1f else 0f, phTween(PhMotion.Standard, reduced = reduced), label = "tabGlow")
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (!selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        navController.navigateToTab(destination)
                    },
                    icon = {
                        Icon(
                            destination.icon, contentDescription = null,
                            modifier = Modifier.drawBehind {
                                if (glow > 0f) drawCircle(
                                    Brush.radialGradient(listOf(primary.copy(alpha = 0.28f * glow), Color.Transparent)),
                                    radius = size.maxDimension * 1.25f,
                                )
                            },
                        )
                    },
                    label = { Text(stringResource(destination.labelRes)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = PrayerHelperTheme.extras.blueTint.copy(alpha = 0.9f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.testTag(AppTestTags.tab(destination)),
                )
            }
        }
    }
}
