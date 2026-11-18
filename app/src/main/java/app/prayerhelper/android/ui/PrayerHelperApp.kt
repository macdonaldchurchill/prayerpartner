package app.prayerhelper.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.navigation.TopLevelDestination

/** Test tags used by the automated navigation tests. */
object AppTestTags {
    fun tab(destination: TopLevelDestination) = "tab_${destination.route}"
    fun screen(destination: TopLevelDestination) = "screen_${destination.route}"
}

/**
 * The app shell: a calm sky background, the five-tab bottom bar and the
 * screen for the selected tab.
 */
@Composable
fun PrayerHelperApp(navController: NavHostController = rememberNavController()) {
    val sky = PrayerHelperTheme.skyGradient
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(sky.top, sky.bottom))),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { PrayerHelperBottomBar(navController) },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelDestination.START.route,
                modifier = Modifier.padding(innerPadding),
            ) {
                TopLevelDestination.entries.forEach { destination ->
                    composable(destination.route) {
                        PlaceholderScreen(destination)
                    }
                }
            }
        }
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
                onClick = {
                    navController.navigate(destination.route) {
                        // Keep one copy of each tab: back always returns to Home, then exits.
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.labelRes)) },
                modifier = Modifier.testTag(AppTestTags.tab(destination)),
            )
        }
    }
}
