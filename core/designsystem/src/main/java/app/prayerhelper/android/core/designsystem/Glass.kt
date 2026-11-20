package app.prayerhelper.android.core.designsystem

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

// ---------------------------------------------------------------------------------------------
// Prayer Helper glass (Milestone 15).
//
// Android has no system glass material, and a library for real backdrop blur is not worth a new
// dependency here, so the material is built from layers that work on every supported phone (Android 8+):
//   1. a soft layered shadow outside the edge (clipped out underneath, so the glass stays clear),
//   2. a translucent fill with a faint vertical gradient (light passing through),
//   3. a top sheen and a bright corner glint,
//   4. a rim that is white where light catches it and silver where it falls away.
// A soft "light field" behind every screen (see SkyBackground) is what the glass is seen against.
// Real blur is used where the system offers it: behind dialogs on Android 12+.
//
// Three tiers keep text readable. Content cards and Floating controls follow the reference; Scripture and
// other long reading uses the nearly opaque tier. High text contrast on the phone makes every tier opaque.
// ---------------------------------------------------------------------------------------------

/** How see-through a glass surface is. */
enum class PhGlass {
    /** Cards that hold content: frosted, about 85% white. */
    Content,

    /** Controls and bars that float above content: clearer, about 72% white. */
    Floating,

    /** Scripture and long reading: about 95% white, never competes with the words. */
    Scripture,
}

/** True when the phone asks for stronger contrast: all glass becomes solid and flat. Set in MainActivity. */
val LocalGlassOpaque = staticCompositionLocalOf { false }

private val ShadowInk = Color(0xFF16243E)

private class GlassSpec(
    val fillTop: Color,
    val fillBottom: Color,
    val sheen: Float,
    val rim: Brush,
    val shadow: Color,
    val shadowAlpha: Float,
)

@Composable
private fun glassSpec(level: PhGlass, tint: Color, rimBase: Color): GlassSpec {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val opaque = LocalGlassOpaque.current
    val base = if (tint.isSpecified) tint else MaterialTheme.colorScheme.surface
    val (top, bottom) = when (level) {
        PhGlass.Content -> 0.90f to 0.80f
        PhGlass.Floating -> 0.80f to 0.66f
        PhGlass.Scripture -> 0.97f to 0.93f
    }
    val x = PrayerHelperTheme.extras
    val light = if (dark) Color.White.copy(alpha = 0.34f) else Color.White
    val edge = if (rimBase.isSpecified) rimBase else if (dark) x.hairline else x.silver
    val rim = Brush.linearGradient(
        listOf(light.copy(alpha = if (dark) 0.34f else 1f), edge.copy(alpha = if (dark) 0.9f else 0.75f), light.copy(alpha = if (dark) 0.20f else 0.85f)),
    )
    return GlassSpec(
        fillTop = base.copy(alpha = if (opaque) 1f else top),
        fillBottom = base.copy(alpha = if (opaque) 1f else bottom),
        sheen = if (opaque) 0f else if (dark) 0.07f else if (level == PhGlass.Floating) 0.55f else 0.38f,
        rim = rim,
        shadow = if (dark) Color.Black else ShadowInk,
        shadowAlpha = if (dark) 0.10f else if (level == PhGlass.Floating) 0.018f else 0.020f,
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.glassShadow(radiusPx: Float, spreadPx: Float, dy: Float, color: Color, alpha: Float) {
    val path = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radiusPx))) }
    clipPath(path, ClipOp.Difference) {
        val layers = 5
        for (i in 1..layers) {
            val g = spreadPx * i / layers
            drawRoundRect(
                color = color.copy(alpha = alpha),
                topLeft = Offset(-g, -g + dy),
                size = Size(size.width + 2 * g, size.height + 2 * g),
                cornerRadius = CornerRadius(radiusPx + g),
            )
        }
    }
}

/**
 * The Prayer Helper glass surface: shadow, translucent fill, sheen, glint and rim. [radius] null makes a pill.
 * [tint] colours the glass (blue for selected, gold for answered); [rim] overrides the silver edge.
 */
fun Modifier.phGlass(
    radius: Dp? = 24.dp,
    level: PhGlass = PhGlass.Content,
    tint: Color = Color.Unspecified,
    rim: Color = Color.Unspecified,
): Modifier = composed {
    val spec = glassSpec(level, tint, rim)
    val shape: Shape = if (radius == null) CircleShape else RoundedCornerShape(radius)
    val spread = if (level == PhGlass.Floating) 14.dp else 10.dp
    val lift = if (level == PhGlass.Floating) 6.dp else 4.dp
    this
        .drawBehind {
            val r = if (radius == null) size.minDimension / 2f else radius.toPx()
            glassShadow(r, spread.toPx(), lift.toPx(), spec.shadow, spec.shadowAlpha)
        }
        .clip(shape)
        .background(Brush.verticalGradient(listOf(spec.fillTop, spec.fillBottom)))
        .drawBehind {
            if (spec.sheen > 0f) {
                drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = spec.sheen), 0.5f to Color.Transparent))
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = spec.sheen * 0.9f), Color.Transparent),
                        center = Offset(size.width * 0.14f, 0f),
                        radius = size.width * 0.55f,
                    ),
                )
            }
        }
        .border(1.dp, spec.rim, shape)
}

/**
 * The glossy blue of the primary action: a lit top, a deeper base, a bright rim and a soft blue glow.
 * A sheen brightens while it is pressed. The label sits where the blue is truest (5.7:1 with white).
 */
fun Modifier.phGloss(source: InteractionSource, enabled: Boolean = true): Modifier = composed {
    val primary = MaterialTheme.colorScheme.primary
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val opaque = LocalGlassOpaque.current
    val reduced = LocalReducedMotion.current
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed && enabled) 1f else 0f, phTween(PhMotion.Quick, reduced = reduced), label = "gloss")
    val top = lerp(primary, Color.White, if (dark) 0.10f else 0.08f)
    val bottom = lerp(primary, Color(0xFF0B1F44), if (dark) 0.10f else 0.18f)
    this
        .drawBehind {
            glassShadow(size.height / 2f, 10.dp.toPx(), 5.dp.toPx(), primary, if (dark) 0.04f else 0.045f)
        }
        .clip(CircleShape)
        .background(Brush.verticalGradient(listOf(top, primary, bottom)))
        .drawBehind {
            if (!opaque) {
                drawRoundRect(
                    Brush.verticalGradient(0f to Color.White.copy(alpha = 0.26f), 0.42f to Color.Transparent),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
            if (press > 0f) drawRect(Color.White.copy(alpha = 0.16f * press))
        }
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f))), CircleShape)
}

/**
 * A glass switch: a blue glossy track when on, a firm silver track when off (always 3:1 against white), and a
 * white glass thumb that slides. A check in the thumb says "on" without relying on colour. Visual only: the
 * row that holds it is the control.
 */
@Composable
fun PhSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val x = PrayerHelperTheme.extras
    val offset by animateDpAsState(if (checked) 22.dp else 0.dp, phTween(PhMotion.Standard, reduced = reduced), label = "thumb")
    val on by animateFloatAsState(if (checked) 1f else 0f, phTween(PhMotion.Standard, reduced = reduced), label = "track")
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier.size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(lerp(x.switchOff, primary, on))
            .drawBehind {
                drawRoundRect(
                    Brush.verticalGradient(0f to Color.White.copy(alpha = 0.28f), 0.5f to Color.Transparent),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier.offset(x = 4.dp + offset).size(24.dp)
                .phGlass(radius = null, level = PhGlass.Floating, tint = Color.White),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(PhIcons.Check, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * A floating glass dialog. Behind it the screen is dimmed and, on Android 12 and later, softly blurred;
 * the panel settles in with a gentle fade and scale (still when reduced motion is on).
 * Same shape as Material's AlertDialog so existing dialogs keep their wording and buttons.
 */
@Composable
fun PhAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
) {
    val reduced = LocalReducedMotion.current
    Dialog(onDismissRequest = onDismissRequest, properties = properties.let {
        DialogProperties(it.dismissOnBackPress, it.dismissOnClickOutside, it.securePolicy, false, it.decorFitsSystemWindows)
    }) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.setDimAmount(0.30f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.also { it.blurBehindRadius = 24 }
            }
        }
        val settle = remember { Animatable(if (reduced) 1f else 0f) }
        LaunchedEffect(Unit) { if (!reduced) settle.animateTo(1f, tween(PhMotion.Emphasis, easing = PhMotion.Settle)) }
        Box(Modifier.padding(24.dp).widthIn(max = 420.dp)) {
            Column(
                modifier.fillMaxWidth()
                    .graphicsLayer {
                        alpha = settle.value
                        val s = 0.95f + 0.05f * settle.value
                        scaleX = s; scaleY = s
                    }
                    .phGlass(radius = 28.dp, level = PhGlass.Scripture)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (title != null) ProvideTextStyle(MaterialTheme.typography.titleLarge) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { title() }
                }
                if (text != null) ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) { text() }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}
