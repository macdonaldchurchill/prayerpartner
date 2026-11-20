package app.prayerhelper.android.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.R

/**
 * The five bottom-navigation tabs (PRD section 10), in display order.
 */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
) {
    HOME("home", R.string.tab_home, PhIcons.Home, R.string.home_title, R.string.home_body),
    PRAYER("prayer", R.string.tab_prayer, PhIcons.Pray, R.string.prayer_title, R.string.prayer_body),
    JOURNEY("journey", R.string.tab_journey, PhIcons.Journey, R.string.journey_title, R.string.journey_body),
    HISTORY("history", R.string.tab_history, PhIcons.History, R.string.history_title, R.string.history_body),
    SETTINGS("settings", R.string.tab_settings, PhIcons.Settings, R.string.settings_title, R.string.settings_body),
    ;

    companion object {
        val START = HOME
    }
}
