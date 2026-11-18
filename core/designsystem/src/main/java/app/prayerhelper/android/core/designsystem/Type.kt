package app.prayerhelper.android.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily

// Headings use a serif face for a calm, reverent feel; body text keeps the
// highly legible system sans-serif. System fonts only: nothing is downloaded.
private val Base = Typography()

internal val PrayerHelperTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = FontFamily.Serif),
    displayMedium = Base.displayMedium.copy(fontFamily = FontFamily.Serif),
    displaySmall = Base.displaySmall.copy(fontFamily = FontFamily.Serif),
    headlineLarge = Base.headlineLarge.copy(fontFamily = FontFamily.Serif),
    headlineMedium = Base.headlineMedium.copy(fontFamily = FontFamily.Serif),
    headlineSmall = Base.headlineSmall.copy(fontFamily = FontFamily.Serif),
    titleLarge = Base.titleLarge.copy(fontFamily = FontFamily.Serif),
)
