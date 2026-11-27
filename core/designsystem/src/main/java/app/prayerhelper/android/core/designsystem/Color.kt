package app.prayerhelper.android.core.designsystem

import androidx.compose.ui.graphics.Color

// Prayer Partner palette: warm cream, sunrise yellow, coral and deep navy, sampled from the reference design.
// Contrast figures are WCAG ratios computed from these hex values.

// ---- Light ----
internal val Cream = Color(0xFFFAF2E9)            // screen background (matches the illustrations' own background)
internal val CardCream = Color(0xFFFFFDF8)        // cards and sheets
internal val Sand = Color(0xFFEEE6DC)             // request card, quiet surfaces
internal val TrackSand = Color(0xFFE4DDD2)        // progress tracks
internal val DotGrey = Color(0xFFBFB8AE)          // inactive activity dots
internal val Hairline = Color(0xFFE6DDD0)         // dividers
internal val Ink = Color(0xFF171717)              // text: 17.6:1 on card cream
internal val InkSoft = Color(0xFF6B665E)          // secondary text: 5.4:1 on cream
internal val FieldOutline = Color(0xFF8C867C)     // input borders, switch off: 3.4:1 on card cream

internal val Yellow = Color(0xFFFDBB2F)           // primary actions, selected tab, progress: ink on it 11.3:1
internal val YellowDeep = Color(0xFFF4B91F)       // pressed / golden accents
internal val YellowTint = Color(0xFFFFF0C9)       // selected rows, soft highlights
internal val AccentText = Color(0xFF7A5300)       // text and icons in the accent colour: 6.3:1 on cream
internal val Coral = Color(0xFFEB5441)            // prayer session screen; large text only with white (3.6:1)
internal val CoralDeep = Color(0xFFD9442F)
internal val Navy = Color(0xFF23232E)             // journey details header
internal val SunOrange = Color(0xFFF58A2E)

internal val ErrorRed = Color(0xFFB3261E)
internal val ErrorTint = Color(0xFFFCE8E6)

// ---- Dark (follows the phone's dark appearance) ----
internal val NightCanvas = Color(0xFF1B1C26)
internal val NightSurface = Color(0xFF262735)
internal val NightSand = Color(0xFF30313F)
internal val NightTrack = Color(0xFF3B3C4C)
internal val NightHairline = Color(0xFF3B3C4C)
internal val NightInk = Color(0xFFF4EEE6)         // 14.6:1 on NightSurface
internal val NightInkSoft = Color(0xFFB5B0A8)     // 7.0:1 on NightSurface
internal val NightFieldOutline = Color(0xFF8A8579)
internal val NightYellowTint = Color(0xFF3F3516)
internal val NightAccentText = Color(0xFFF4C95D)  // 9.6:1 on NightSurface
internal val NightDotGrey = Color(0xFF5A5B6C)
internal val NightErrorRed = Color(0xFFFFB4AB)
internal val NightErrorTint = Color(0xFF4A1F1B)

/** Colours M3 has no slot for. Read with [PrayerHelperTheme.extras]. */
data class PhExtras(
    val canvas: Color,
    val sand: Color,
    val track: Color,
    val dotGrey: Color,
    val hairline: Color,
    val yellow: Color,
    val yellowDeep: Color,
    val yellowTint: Color,
    val accentText: Color,
    val coral: Color,
    val navy: Color,
    val sunOrange: Color,
    val switchOff: Color,
)

internal val LightExtras = PhExtras(Cream, Sand, TrackSand, DotGrey, Hairline, Yellow, YellowDeep, YellowTint, AccentText, Coral, Navy, SunOrange, FieldOutline)
internal val DarkExtras = PhExtras(NightCanvas, NightSand, NightTrack, NightDotGrey, NightHairline, Yellow, YellowDeep, NightYellowTint, NightAccentText, Coral, Navy, SunOrange, NightFieldOutline)
