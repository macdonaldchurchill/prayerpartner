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
    primary = Yellow,
    onPrimary = Ink,
    primaryContainer = YellowTint,
    onPrimaryContainer = AccentText,
    secondary = Coral,
    onSecondary = CardCream,
    secondaryContainer = YellowTint,
    onSecondaryContainer = AccentText,
    tertiary = Navy,
    onTertiary = CardCream,
    background = Cream,
    onBackground = Ink,
    surface = CardCream,
    onSurface = Ink,
    surfaceVariant = Sand,
    onSurfaceVariant = InkSoft,
    outline = FieldOutline,
    outlineVariant = Hairline,
    error = ErrorRed,
    onError = CardCream,
    errorContainer = ErrorTint,
    onErrorContainer = ErrorRed,
    surfaceContainerLowest = CardCream,
    surfaceContainerLow = CardCream,
    surfaceContainer = Sand,
    surfaceContainerHigh = CardCream,
    surfaceContainerHighest = CardCream,
)

private val NightColors = darkColorScheme(
    primary = Yellow,
    onPrimary = Ink,
    primaryContainer = NightYellowTint,
    onPrimaryContainer = NightAccentText,
    secondary = Coral,
    onSecondary = CardCream,
    secondaryContainer = NightYellowTint,
    onSecondaryContainer = NightAccentText,
    tertiary = Navy,
    onTertiary = CardCream,
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSand,
    onSurfaceVariant = NightInkSoft,
    outline = NightFieldOutline,
    outlineVariant = NightHairline,
    error = NightErrorRed,
    onError = NightCanvas,
    errorContainer = NightErrorTint,
    onErrorContainer = NightErrorRed,
    surfaceContainerLowest = NightSurface,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSand,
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

/** Access to Prayer Partner-specific design values that Material 3 has no slot for. */
object PrayerHelperTheme {
    val extras: PhExtras
        @Composable @ReadOnlyComposable
        get() = LocalExtras.current
}

/**
 * The app theme. Dynamic (wallpaper) colour is deliberately not used so the cream, yellow, coral and navy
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
