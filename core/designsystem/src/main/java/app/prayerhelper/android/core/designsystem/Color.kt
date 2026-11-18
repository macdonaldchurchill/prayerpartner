package app.prayerhelper.android.core.designsystem

import androidx.compose.ui.graphics.Color

// Sky palette (PRD 11.2: soft sky blues, white clouds, gentle sunlight).
// Text colours are chosen to meet WCAG AA contrast on the sky backgrounds.

// Light (day sky)
internal val SkyDeep = Color(0xFF1F5A8A)        // primary actions and selected tab
internal val SkyMid = Color(0xFF6FA8DC)
internal val SkyPale = Color(0xFFDCEBFA)
internal val SkyMist = Color(0xFFF4F8FD)
internal val CloudWhite = Color(0xFFFFFFFF)
internal val Sunlight = Color(0xFFF2D9A2)       // warm accent
internal val SunlightDeep = Color(0xFF7A5A16)
internal val InkDeep = Color(0xFF14273A)        // main text
internal val InkSoft = Color(0xFF3F5468)        // secondary text

// Dark (evening sky)
internal val NightDeep = Color(0xFF0D1B2A)
internal val NightMid = Color(0xFF1B2E44)
internal val NightHaze = Color(0xFF2A4462)
internal val Moonlight = Color(0xFFA9CBEF)
internal val StarText = Color(0xFFE8F0F8)
internal val StarTextSoft = Color(0xFFB8C7D6)

/** Colours for the full-screen sky gradient behind every top-level screen. */
data class SkyGradientColors(val top: Color, val bottom: Color)

internal val DaySky = SkyGradientColors(top = SkyMid, bottom = SkyMist)
internal val NightSky = SkyGradientColors(top = NightDeep, bottom = NightHaze)
