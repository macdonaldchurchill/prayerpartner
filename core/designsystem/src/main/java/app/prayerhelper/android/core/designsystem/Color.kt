package app.prayerhelper.android.core.designsystem

import androidx.compose.ui.graphics.Color

// Prayer Helper palette (design system, Milestone 14): white dominant; blue for brand and interaction;
// silver for borders, dividers and quiet surfaces; gold only for meaningful moments.
// Contrast figures are WCAG ratios computed from these hex values.

// ---- Light ----
internal val Canvas = Color(0xFFF7F9FC)          // screen background, barely off-white
internal val Surface = Color(0xFFFFFFFF)         // cards and sheets
internal val SilverSurface = Color(0xFFEEF1F5)   // quiet secondary surfaces, tracks
internal val Hairline = Color(0xFFE1E6EC)        // decorative borders and dividers
internal val Silver = Color(0xFFC9D0DA)          // stronger silver details
internal val Ink = Color(0xFF0F1B2D)             // text: 17.3:1 on white
internal val InkSoft = Color(0xFF4B5B70)         // secondary text: 6.9:1 on white
internal val FieldOutline = Color(0xFF8A96A8)    // input borders: 3.0:1 on white
internal val SwitchOff = Color(0xFF7A879C)       // switch track when off: 3.6:1 on white

internal val Blue = Color(0xFF2563C9)            // primary: white text on it 5.7:1; on white 5.7:1
internal val BlueDeep = Color(0xFF1B4FA3)        // pressed, text on tint: 6.8:1 on BlueTint
internal val BlueTint = Color(0xFFE8F0FD)        // selected rows, indicators, quiet blue surfaces
internal val SkyTop = Color(0xFFDCEBFA)          // the cloud's sky (hero tile)
internal val SkyBottom = Color(0xFFF4F9FE)

internal val Gold = Color(0xFFD9B04A)            // highlights; dark text on it 6.4:1
internal val GoldInk = Color(0xFF3D2E08)
internal val GoldTint = Color(0xFFF6E7BE)        // "answered", milestones, completed moments
internal val GoldText = Color(0xFF6B4E0A)        // text on GoldTint: 6.3:1

internal val ErrorRed = Color(0xFFB3261E)
internal val ErrorTint = Color(0xFFFCE8E6)

// ---- Dark (follows the phone's dark appearance) ----
internal val NightCanvas = Color(0xFF0B1220)
internal val NightSurface = Color(0xFF121B2C)
internal val NightSilverSurface = Color(0xFF1A2538)
internal val NightHairline = Color(0xFF26334A)
internal val NightSilver = Color(0xFF3A4960)
internal val NightInk = Color(0xFFE8EEF7)        // 16.1:1 on NightCanvas
internal val NightInkSoft = Color(0xFFA9B6C8)    // 8.4:1 on NightSurface
internal val NightFieldOutline = Color(0xFF7A879C)
internal val NightBlue = Color(0xFF7FB0FF)       // 8.5:1 on NightCanvas
internal val NightBlueTint = Color(0xFF16294A)
internal val NightSkyTop = Color(0xFF17304F)
internal val NightSkyBottom = Color(0xFF0F2038)
internal val NightGold = Color(0xFFE5C26A)
internal val NightGoldTint = Color(0xFF3A2F12)
internal val NightGoldText = Color(0xFFF0DA9C)
internal val NightErrorRed = Color(0xFFFFB4AB)
internal val NightErrorTint = Color(0xFF4A1F1B)

/** Colours M3 has no slot for. Read with [PrayerHelperTheme.extras]. */
data class PhExtras(
    val canvas: Color,
    val silverSurface: Color,
    val hairline: Color,
    val silver: Color,
    val gold: Color,
    val goldTint: Color,
    val goldText: Color,
    val blueTint: Color,
    val blueDeep: Color,
    val switchOff: Color,
    val skyTop: Color,
    val skyBottom: Color,
)

internal val LightExtras = PhExtras(Canvas, SilverSurface, Hairline, Silver, Gold, GoldTint, GoldText, BlueTint, BlueDeep, SwitchOff, SkyTop, SkyBottom)
internal val DarkExtras = PhExtras(NightCanvas, NightSilverSurface, NightHairline, NightSilver, NightGold, NightGoldTint, NightGoldText, NightBlueTint, NightBlue, NightFieldOutline, NightSkyTop, NightSkyBottom)
