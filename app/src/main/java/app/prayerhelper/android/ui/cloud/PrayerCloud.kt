package app.prayerhelper.android.ui.cloud

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.sin

/**
 * The prayer cloud (PRD section 5, Milestone 4): a sky with drifting background
 * clouds, the main cloud with water rising and falling inside its own shape, a
 * gentle wave on the surface, rain while a fully prayed day's water is released,
 * and a placeholder figure (decision D22) until the commissioned artwork arrives.
 *
 * Performance: shapes are built once per size (no allocation per frame); motion
 * stops entirely in reduced-motion and low-RAM modes, and Compose stops drawing
 * when the app is in the background.
 */
@Composable
fun PrayerCloud(scene: CloudScene, description: String, modifier: Modifier = Modifier) {
    val animatedWater = animateFloatAsState(
        targetValue = scene.waterFraction,
        animationSpec = if (scene.animate) tween(durationMillis = 1200) else snap(),
        label = "water",
    )
    val time: State<Float> = if (scene.animate) {
        rememberInfiniteTransition(label = "sky").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = LOOP_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "time",
        )
    } else {
        remember { StaticTime }
    }
    val rain = remember(scene.rainDrops) { RainLayout(scene.rainDrops) }

    val cloudColor = lerp(LightCloud, HeavyCloud, scene.heaviness)
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.25f)
            .semantics { contentDescription = description }
            .drawWithCache {
                // Built once per size, reused on every frame.
                val cloud = mainCloud(size.width, size.height)
                val wave = Path() // reused every frame (reset, never reallocated)
                onDrawBehind {
                    val t = time.value // read here so only drawing repeats, not layout
                    drawBackgroundClouds(scene.backgroundClouds, t)
                    drawPath(cloud.path, cloudColor)
                    clipPath(cloud.path) { drawWater(wave, cloud.bounds, animatedWater.value, t) }
                    drawFigure(cloud.bounds)
                    if (scene.rainDrops > 0) drawRain(rain, cloud.bounds, t)
                }
            },
    )
}

private const val LOOP_MILLIS = 24_000
private val StaticTime = object : State<Float> { override val value = 0.25f }

private val LightCloud = Color(0xFFFFFFFF)
private val HeavyCloud = Color(0xFFD9E2EC)
private val Water = Color(0xFF3F7FC2)
private val Rain = Color(0xFF7FB2E5)
private val Figure = Color(0xFFF6EBD3)
private val FigureShade = Color(0xFFE4D2AE)

private class CloudShape(val path: Path, val bounds: Rect)

private fun mainCloud(w: Float, h: Float): CloudShape {
    val left = w * 0.10f
    val right = w * 0.90f
    val bottom = h * 0.72f
    val path = Path().apply {
        addRoundRect(RoundRect(Rect(left, h * 0.48f, right, bottom), CornerRadius(h * 0.13f)))
        addOval(Rect(center = Offset(w * 0.30f, h * 0.50f), radius = h * 0.15f))
        addOval(Rect(center = Offset(w * 0.50f, h * 0.42f), radius = h * 0.20f))
        addOval(Rect(center = Offset(w * 0.70f, h * 0.51f), radius = h * 0.14f))
    }
    return CloudShape(path, Rect(left, h * 0.22f, right, bottom))
}

/** Soft clouds drifting slowly across the sky, each at its own speed (parallax). */
private fun DrawScope.drawBackgroundClouds(count: Int, t: Float) {
    val w = size.width
    val h = size.height
    for (i in 0 until count) {
        val speed = 1f + i * 0.6f
        val y = h * (0.10f + 0.12f * i)
        val x = ((t * speed + i * 0.37f) % 1f) * (w * 1.4f) - w * 0.2f
        val r = h * (0.045f + 0.01f * i)
        val color = Color.White.copy(alpha = 0.35f - 0.07f * i)
        drawCircle(color, r, Offset(x, y))
        drawCircle(color, r * 1.3f, Offset(x + r * 1.2f, y - r * 0.3f))
        drawCircle(color, r, Offset(x + r * 2.4f, y))
    }
}

/** Water filling the cloud from the bottom, with a gentle moving wave on its surface. */
private fun DrawScope.drawWater(wave: Path, bounds: Rect, fraction: Float, t: Float) {
    if (fraction <= 0f) return
    val top = bounds.bottom - bounds.height * fraction.coerceIn(0f, 1f)
    val amplitude = if (fraction >= 0.995f) 0f else bounds.height * 0.018f
    val phase = t * 2f * PI.toFloat() * 6f
    val steps = 32
    val stepWidth = size.width / steps
    wave.reset()
    wave.moveTo(0f, size.height)
    for (i in 0..steps) {
        wave.lineTo(i * stepWidth, top + amplitude * sin(phase + i * 0.4f))
    }
    wave.lineTo(size.width, size.height)
    wave.close()
    drawPath(wave, Water.copy(alpha = 0.8f))
}

/**
 * Placeholder figure (D22): a simple, reverent silhouette carrying a sheep on the
 * shoulders, standing on the cloud. Replaced by the commissioned artwork later.
 */
private fun DrawScope.drawFigure(bounds: Rect) {
    val cx = bounds.center.x
    val base = bounds.top + bounds.height * 0.40f
    val unit = bounds.height * 0.14f
    translate(cx, base) {
        // Robe
        drawRoundRect(Figure, topLeft = Offset(-unit * 0.75f, -unit * 2.6f), size = Size(unit * 1.5f, unit * 2.6f), cornerRadius = CornerRadius(unit * 0.6f))
        // Head
        drawCircle(Figure, unit * 0.42f, Offset(0f, -unit * 3.05f))
        // Sheep across the shoulders
        drawOval(FigureShade, topLeft = Offset(-unit * 1.25f, -unit * 2.95f), size = Size(unit * 2.5f, unit * 0.75f))
        drawCircle(FigureShade, unit * 0.3f, Offset(unit * 1.3f, -unit * 2.75f))
    }
}

/** Precomputed drop positions so nothing is allocated while drawing. */
private class RainLayout(count: Int) {
    val xFractions = FloatArray(count) { i -> 0.18f + 0.64f * ((i * 0.618034f) % 1f) }
    val phases = FloatArray(count) { i -> ((i * 7) % count).toFloat() / count.coerceAtLeast(1) }
}

private fun DrawScope.drawRain(rain: RainLayout, bounds: Rect, t: Float) {
    val fall = size.height - bounds.bottom
    val drop = size.height * 0.035f
    for (i in rain.xFractions.indices) {
        val progress = (t * 18f + rain.phases[i]) % 1f
        val x = size.width * rain.xFractions[i]
        val y = bounds.bottom + fall * progress
        drawLine(Rain.copy(alpha = 0.8f * (1f - progress)), Offset(x, y), Offset(x, y + drop), strokeWidth = 3f, cap = StrokeCap.Round)
    }
}
