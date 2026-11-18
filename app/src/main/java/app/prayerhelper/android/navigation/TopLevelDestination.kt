package app.prayerhelper.android.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import app.prayerhelper.android.R

/**
 * The five bottom-navigation tabs (PRD section 10), in display order.
 * [milestone] is the roadmap milestone that replaces each placeholder.
 */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    val milestone: Int,
) {
    HOME("home", R.string.tab_home, Icons.Filled.Home, R.string.home_title, R.string.home_body, 3),
    PRAYER("prayer", R.string.tab_prayer, Icons.Filled.Favorite, R.string.prayer_title, R.string.prayer_body, 6),
    JOURNEY("journey", R.string.tab_journey, Icons.Filled.DateRange, R.string.journey_title, R.string.journey_body, 8),
    @Suppress("DEPRECATION") // The auto-mirrored List icon is not in the core icon set.
    HISTORY("history", R.string.tab_history, Icons.Filled.List, R.string.history_title, R.string.history_body, 8),
    SETTINGS("settings", R.string.tab_settings, Icons.Filled.Settings, R.string.settings_title, R.string.settings_body, 11),
    ;

    companion object {
        val START = HOME
    }
}
