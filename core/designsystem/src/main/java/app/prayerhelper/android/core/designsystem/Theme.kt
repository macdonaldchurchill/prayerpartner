package app.prayerhelper.android.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val DayColors = lightColorScheme(
    primary = SkyDeep,
    onPrimary = CloudWhite,
    primaryContainer = SkyPale,
    onPrimaryContainer = InkDeep,
    secondary = SunlightDeep,
    onSecondary = CloudWhite,
    secondaryContainer = Sunlight,
    onSecondaryContainer = InkDeep,
    background = SkyMist,
    onBackground = InkDeep,
    surface = CloudWhite,
    onSurface = InkDeep,
    surfaceVariant = SkyPale,
    onSurfaceVariant = InkSoft,
)

private val NightColors = darkColorScheme(
    primary = Moonlight,
    onPrimary = NightDeep,
    primaryContainer = NightHaze,
    onPrimaryContainer = StarText,
    secondary = Sunlight,
    onSecondary = NightDeep,
    background = NightDeep,
    onBackground = StarText,
    surface = NightMid,
    onSurface = StarText,
    surfaceVariant = NightHaze,
    onSurfaceVariant = StarTextSoft,
)

private val LocalSkyGradient = staticCompositionLocalOf { DaySky }

/** Access to Prayer Helper-specific design values that Material 3 has no slot for. */
object PrayerHelperTheme {
    val skyGradient: SkyGradientColors
        @Composable @ReadOnlyComposable
        get() = LocalSkyGradient.current
}

/**
 * The app theme. Dynamic (wallpaper) colour is deliberately not used so the
 * sky identity stays consistent on every phone. Typography is Poppins only (R21).
 */
@Composable
fun PrayerHelperTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSkyGradient provides if (darkTheme) NightSky else DaySky) {
        MaterialTheme(
            colorScheme = if (darkTheme) NightColors else DayColors,
            typography = PrayerHelperTypography,
        ) {
            // Material sets LocalTextStyle to bodyLarge (Poppins). Providing it again
            // here makes the Poppins default explicit for any bare Text() call.
            CompositionLocalProvider(LocalTextStyle provides PrayerHelperTypography.bodyLarge, content = content)
        }
    }
}
