package foundation.prayerpartner.app.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import foundation.prayerpartner.app.R

/** The colours of the app, for day and for dusk. */
class Colours(
    val sky: Color, val mist: Color, val cloud: Color, val ink: Color, val muted: Color, val line: Color, val primary: Color, val onPrimary: Color,
    val onInk: Color, val accent: Color, val water: Color, val waterSoft: Color,
)

val Day = Colours(
    Color(0xFFEEF5FC), Color(0xFFF5F9FE), Color.White, Color(0xFF0A1F44), Color(0xFF54657F), Color(0xFFD5E1F0), Color(0xFF012C6F), Color.White,
    Color.White, Color(0xFF1B62B8), Color(0xFF1F6FC4), Color(0xFFDCEBFA),
)
val Dusk = Colours(
    Color(0xFF06142E), Color(0xFF081A3A), Color(0xFF10264D), Color(0xFFEEF5FF), Color(0xFFA9BBD6), Color(0xFF274069), Color(0xFF8CC4FF), Color(0xFF061532),
    Color(0xFF061532), Color(0xFF8CC4FF), Color(0xFF8CC4FF), Color(0xFF16325F),
)
val Brand = Color(0xFF012C6F)

val LocalColours = staticCompositionLocalOf { Day }
val look: Colours @Composable get() = LocalColours.current

/**
 * The screen, in dp, before the app is made larger for a tablet. Upright: one column. Wide (a turned tablet): the picture on
 * one half, the words on the other. `grow` makes everything larger together on a bigger screen.
 */
class Screen(val w: Float, val h: Float) {
    val wide = w >= 640 && w > h * 1.05f
    val grow = when {
        wide -> minOf(w * 0.0155f, h * 0.022f).coerceIn(13.5f, 26f) / 16
        w >= 520 -> (minOf(w / 420, h / 860) * 16).coerceIn(16f, 30f) / 16
        else -> 1f
    }
    val mid = h <= 860
    val short = h <= 740
    val tiny = h <= 600
}

val LocalScreen = staticCompositionLocalOf { Screen(390f, 800f) }
val screen: Screen @Composable get() = LocalScreen.current

private val Poppins = FontFamily(Font(R.font.poppins_regular, FontWeight.Normal), Font(R.font.poppins_medium, FontWeight.Medium))

fun type(size: Float, line: Float, medium: Boolean = false, color: Color = Color.Unspecified, align: TextAlign = TextAlign.Unspecified) = TextStyle(
    fontFamily = Poppins, fontSize = size.sp, lineHeight = line.sp, fontWeight = if (medium) FontWeight.Medium else FontWeight.Normal, color = color, textAlign = align,
    platformStyle = PlatformTextStyle(includeFontPadding = false), lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    lineBreak = LineBreak.Paragraph,
)

/** Every word on every screen goes through here. */
@Composable
fun Words(
    text: String, size: Float = 14f, modifier: Modifier = Modifier, line: Float = size * 1.43f, medium: Boolean = false, color: Color = look.ink,
    align: TextAlign = TextAlign.Unspecified, balance: Boolean = false, lines: Int = Int.MAX_VALUE, even: Boolean = false,
) = BasicText(
    text, modifier, maxLines = lines, overflow = TextOverflow.Ellipsis,
    style = type(size, line, medium, color, align).let { if (balance) it.copy(lineBreak = LineBreak.Heading) else it }.let { if (even) it.copy(fontFeatureSettings = "tnum") else it },
)

val Settle = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** A tap, with the small push that says it was felt. */
fun Modifier.press(role: Role? = Role.Button, enabled: Boolean = true, label: String? = null, push: Boolean = true, onClick: () -> Unit) = composed {
    val touch = remember { MutableInteractionSource() }
    val down by touch.collectIsPressedAsState()
    val size by animateFloatAsState(if (down && push) 0.97f else 1f, tween(140, easing = Settle), label = "press")
    graphicsLayer { scaleX = size; scaleY = size }.clickable(touch, null, enabled, label, role, onClick)
}

fun Modifier.ring(color: Color, width: Dp = 1.dp) = border(width, color)
fun Modifier.lifted() = dropShadow(RectangleShape, Shadow(radius = 20.dp, color = Brand.copy(alpha = 0.08f), offset = DpOffset(0.dp, 8.dp)))

/** Words stay readable on a painted sky. */
fun Modifier.veil() = background(Brush.verticalGradient(0f to Brand.copy(alpha = 0.72f), 0.55f to Brand.copy(alpha = 0.42f), 1f to Color.Transparent))

enum class Tone { Primary, Ghost, Ink, White }

@Composable
fun Btn(text: String, modifier: Modifier = Modifier, tone: Tone = Tone.Primary, height: Dp = 48.dp, enabled: Boolean = true, end: Icon? = null, onClick: () -> Unit) {
    val c = look
    val (back, front) = when (tone) {
        Tone.Primary -> c.primary to c.onPrimary
        Tone.Ghost -> c.cloud to c.ink
        Tone.Ink -> c.ink to c.onInk
        Tone.White -> Color.White to Brand
    }
    Row(
        modifier.press(enabled = enabled, onClick = onClick).alpha(if (enabled) 1f else 0.45f).then(if (tone == Tone.Primary) Modifier.lifted() else Modifier)
            .height(height).background(back).then(if (tone == Tone.Ghost) Modifier.ring(c.line) else Modifier).padding(horizontal = 16.dp),
        horizontalArrangement = if (end == null) Arrangement.Center else Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Words(text, 14f, medium = true, color = front, lines = 1)
        if (end != null) Picto(end, 20.dp, front)
    }
}
