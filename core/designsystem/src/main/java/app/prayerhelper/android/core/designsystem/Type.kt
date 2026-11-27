package app.prayerhelper.android.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Poppins is the ONLY typeface in Prayer Partner (permanent design rule R21), in three weights only: Light, Regular and Medium.
 *
 * The three weights are bundled in the app (res/font), so text never depends on
 * the network or on the phone's system fonts. Every text style in
 * [PrayerHelperTypography] uses this family, and [PrayerHelperTheme] provides it
 * to Material 3, so all current and future screens inherit Poppins automatically.
 *
 * Never use the platform's default fonts or any other typeface anywhere in the app.
 * CI enforces this (scripts/check-typography.sh).
 */
val PoppinsFontFamily: FontFamily = FontFamily(
    Font(R.font.poppins_light, FontWeight.Light),
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
)

/** The bundled Poppins weights, lightest to heaviest. */
val PoppinsWeights: List<FontWeight> = listOf(
    FontWeight.Light,
    FontWeight.Normal,
    FontWeight.Medium,
)

private val MaterialDefaults = Typography()

private fun TextStyle.poppins(weight: FontWeight) = copy(fontFamily = PoppinsFontFamily, fontWeight = weight)

/** Large type sits a little closer together, which reads as more refined. */
private fun TextStyle.tight() = copy(letterSpacing = (-0.3).sp)

/**
 * The app's complete type scale. Sizes follow Material 3; every style is Poppins.
 *
 * - Display (large numbers such as the percentage): Light
 * - Headlines, titles and labels (buttons, tabs, captions): Medium
 * - Body text: Regular
 * No bold or semibold anywhere.
 */
val PrayerHelperTypography: Typography = Typography(
    displayLarge = MaterialDefaults.displayLarge.poppins(FontWeight.Light).tight(),
    displayMedium = MaterialDefaults.displayMedium.poppins(FontWeight.Light).tight(),
    displaySmall = MaterialDefaults.displaySmall.poppins(FontWeight.Light).tight(),
    headlineLarge = MaterialDefaults.headlineLarge.poppins(FontWeight.Medium).tight(),
    headlineMedium = MaterialDefaults.headlineMedium.poppins(FontWeight.Medium).tight(),
    headlineSmall = MaterialDefaults.headlineSmall.poppins(FontWeight.Medium).tight(),
    titleLarge = MaterialDefaults.titleLarge.poppins(FontWeight.Medium),
    titleMedium = MaterialDefaults.titleMedium.poppins(FontWeight.Medium),
    titleSmall = MaterialDefaults.titleSmall.poppins(FontWeight.Medium),
    bodyLarge = MaterialDefaults.bodyLarge.poppins(FontWeight.Normal),
    bodyMedium = MaterialDefaults.bodyMedium.poppins(FontWeight.Normal),
    bodySmall = MaterialDefaults.bodySmall.poppins(FontWeight.Normal),
    labelLarge = MaterialDefaults.labelLarge.poppins(FontWeight.Medium),
    labelMedium = MaterialDefaults.labelMedium.poppins(FontWeight.Medium),
    labelSmall = MaterialDefaults.labelSmall.poppins(FontWeight.Medium),
)

/** All 15 styles of [PrayerHelperTypography], for checks and tests. */
val Typography.allStyles: List<TextStyle>
    get() = listOf(
        displayLarge, displayMedium, displaySmall,
        headlineLarge, headlineMedium, headlineSmall,
        titleLarge, titleMedium, titleSmall,
        bodyLarge, bodyMedium, bodySmall,
        labelLarge, labelMedium, labelSmall,
    )
