package app.prayerhelper.android.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Blue,
    onPrimary = Surface,
    primaryContainer = BlueTint,
    onPrimaryContainer = BlueDeep,
    secondary = Gold,
    onSecondary = GoldInk,
    secondaryContainer = GoldTint,
    onSecondaryContainer = GoldText,
    tertiary = Silver,
    onTertiary = Ink,
    background = Canvas,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = SilverSurface,
    onSurfaceVariant = InkSoft,
    outline = FieldOutline,
    outlineVariant = Hairline,
    error = ErrorRed,
    onError = Surface,
    errorContainer = ErrorTint,
    onErrorContainer = ErrorRed,
    surfaceContainerLowest = Surface,
    surfaceContainerLow = Surface,
    surfaceContainer = SilverSurface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = Surface,
)

private val NightColors = darkColorScheme(
    primary = NightBlue,
    onPrimary = NightCanvas,
    primaryContainer = NightBlueTint,
    onPrimaryContainer = NightBlue,
    secondary = NightGold,
    onSecondary = NightCanvas,
    secondaryContainer = NightGoldTint,
    onSecondaryContainer = NightGoldText,
    tertiary = NightSilver,
    onTertiary = NightInk,
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSilverSurface,
    onSurfaceVariant = NightInkSoft,
    outline = NightFieldOutline,
    outlineVariant = NightHairline,
    error = NightErrorRed,
    onError = NightCanvas,
    errorContainer = NightErrorTint,
    onErrorContainer = NightErrorRed,
    surfaceContainerLowest = NightSurface,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSilverSurface,
    surfaceContainerHigh = NightSurface,
    surfaceContainerHighest = NightSurface,
)

/** Generous, consistent corners: small 12, medium 20, large 24 (cards), extra large 32 (sheets, hero tiles). */
val PrayerHelperShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val LocalExtras = staticCompositionLocalOf { LightExtras }

/** Access to Prayer Helper-specific design values that Material 3 has no slot for. */
object PrayerHelperTheme {
    val extras: PhExtras
        @Composable @ReadOnlyComposable
        get() = LocalExtras.current
}

/**
 * The app theme. Dynamic (wallpaper) colour is deliberately not used so the white, blue, silver and gold
 * identity stays the same on every phone. Typography is Poppins only (R21).
 *
 * @param reducedMotion removes movement everywhere (see [PhMotion]).
 */
@Composable
fun PrayerHelperTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalExtras provides if (darkTheme) DarkExtras else LightExtras,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) NightColors else LightColors,
            typography = PrayerHelperTypography,
            shapes = PrayerHelperShapes,
        ) {
            // Material sets LocalTextStyle to bodyLarge (Poppins). Providing it again
            // here makes the Poppins default explicit for any bare Text() call.
            CompositionLocalProvider(LocalTextStyle provides PrayerHelperTypography.bodyLarge, content = content)
        }
    }
}
