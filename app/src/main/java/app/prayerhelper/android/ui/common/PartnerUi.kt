package app.prayerhelper.android.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import app.prayerhelper.android.core.designsystem.LocalReducedMotion
import app.prayerhelper.android.core.designsystem.PhMotion
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.phTween

/** The Prayer Partner mark: a blue rounded square with a white cross. */
@Composable
fun PartnerLogo(size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        drawRoundRect(Color(0xFF0753E4), size = Size(s, s), cornerRadius = CornerRadius(s * 0.26f))
        val arm = s * 0.085f
        val c = s / 2f
        drawRoundRect(Color.White, topLeft = Offset(c - arm, s * 0.22f), size = Size(arm * 2, s * 0.56f), cornerRadius = CornerRadius(arm * 0.4f))
        drawRoundRect(Color.White, topLeft = Offset(s * 0.28f, s * 0.36f), size = Size(s * 0.44f, arm * 2), cornerRadius = CornerRadius(arm * 0.4f))
    }
}

/**
 * Makes the status-bar icons light (for dark or coloured headers) while this is on screen, and puts the
 * previous style back when it leaves.
 */
@Composable
fun StatusBarIcons(lightIcons: Boolean) {
    val view = LocalView.current
    DisposableEffect(lightIcons, view) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = !lightIcons
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }
}

/**
 * The cream "cloud" the Home progress sits in: a gentle arch in the middle with a soft shoulder on each side.
 */
fun cloudSheetPath(w: Float, h: Float): Path = Path().apply {
    moveTo(0f, h)
    lineTo(0f, 0.58f * h)
    cubicTo(0.03f * w, 0.51f * h, 0.09f * w, 0.48f * h, 0.17f * w, 0.48f * h)
    cubicTo(0.28f * w, 0.48f * h, 0.30f * w, 0f, 0.5f * w, 0f)
    cubicTo(0.70f * w, 0f, 0.72f * w, 0.48f * h, 0.83f * w, 0.48f * h)
    cubicTo(0.91f * w, 0.48f * h, 0.97f * w, 0.51f * h, w, 0.58f * h)
    lineTo(w, h)
    close()
}

/**
 * The Home gauge: a wide arc that fills from left to right, yellow turning coral, as today's prayer grows.
 * It states a value the screen also shows as a number. Sweeps smoothly; still when reduced motion is on.
 */
@Composable
fun ArcGauge(progress: Float, modifier: Modifier = Modifier, width: Dp = 200.dp, stroke: Dp = 11.dp) {
    val reduced = LocalReducedMotion.current
    val x = PrayerHelperTheme.extras
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), phTween(PhMotion.Slow, reduced = reduced), label = "gauge")
    val start = 160f
    val sweep = 220f
    Canvas(modifier.size(width, width * 0.62f)) {
        val sw = stroke.toPx()
        val d = size.width - sw
        val topLeft = Offset(sw / 2, sw / 2)
        val arc = Size(d, d)
        drawArc(x.track, start, sweep, false, topLeft, arc, style = Stroke(sw, cap = StrokeCap.Round))
        if (animated > 0.005f) {
            drawArc(
                Brush.horizontalGradient(listOf(x.yellowDeep, x.coral), startX = topLeft.x, endX = topLeft.x + d),
                start, sweep * animated, false, topLeft, arc, style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
    }
}

/** A small filled circle used for pagination, session and activity dots. */
@Composable
fun Dot(color: Color, size: Dp = 8.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).background(color, androidx.compose.foundation.shape.CircleShape))
}




/** Fades the edges of an illustration into the background colour so no picture box shows. */
fun Modifier.featherEdges(fraction: Float = 0.07f): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val f = fraction
        val stops = arrayOf(0f to Color.Transparent, f to Color.Black, (1f - f) to Color.Black, 1f to Color.Transparent)
        drawRect(Brush.horizontalGradient(colorStops = stops), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
        drawRect(Brush.verticalGradient(colorStops = stops), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    }
