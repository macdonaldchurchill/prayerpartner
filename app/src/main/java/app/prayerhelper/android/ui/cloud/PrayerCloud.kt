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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.prayerhelper.android.R
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The prayer cloud (PRD section 5, Milestone 4): a soft sky with drifting
 * background clouds, Jesus carrying a sheep standing on the main cloud, and the
 * cloud itself as a white vessel whose water rises from the bottom with a gentle
 * wave. Subtle rain falls while a fully prayed day's water is released.
 *
 * The cloud keeps a white rim around the water at every level, so the cloud and
 * the water inside it always read as two different things.
 *
 * Performance: shapes, colours and brushes are built once per size; nothing is
 * allocated per frame. Motion stops in reduced-motion and low-RAM modes, and
 * Compose stops drawing when the app is in the background.
 */
@Composable
fun PrayerCloud(scene: CloudScene, description: String, modifier: Modifier = Modifier, tilt: Tilt? = null) {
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
    val figure = ImageBitmap.imageResource(R.drawable.jesus_good_shepherd)
    val artLayers = CloudArt.layers.map { LoadedArt(it, ImageBitmap.imageResource(it.drawable)) }
    val cloudColor = lerp(LightCloud, HeavyCloud, scene.heaviness)

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ASPECT_RATIO)
            .semantics { contentDescription = description }
            .drawWithCache {
                // Built once per size, reused on every frame.
                val geometry = CloudGeometry(size.width, size.height)
                val waterBrush = Brush.verticalGradient(
                    listOf(WaterSurface, WaterDeep),
                    startY = geometry.waterBounds.top,
                    endY = geometry.waterBounds.bottom,
                )
                val waterBody = Path()
                val waterSurface = Path()
                val surfaceStroke = Stroke(width = size.height * 0.008f, cap = StrokeCap.Round)
                val figureSize = IntSize(
                    (geometry.figureHeight * figure.width / figure.height).roundToInt(),
                    geometry.figureHeight.roundToInt(),
                )
                val figureOffset = IntOffset(
                    (size.width / 2f - figureSize.width / 2f).roundToInt(),
                    (geometry.figureBottom - figureSize.height).roundToInt(),
                )
                onDrawBehind {
                    val t = time.value // read here so only drawing repeats, not layout
                    val lean = if (scene.parallax) tilt?.current() ?: Offset.Zero else Offset.Zero
                    // Parallax: each layer moves against the tilt by its depth (far = less). Reduced motion
                    // and low-RAM phones never get here (scene.parallax is false and the cloud stays still).
                    fun DrawScope.atDepth(depth: Float, draw: DrawScope.() -> Unit) = translate(
                        left = ParallaxMath.layerShift(lean.x, depth, size.width),
                        top = ParallaxMath.layerShift(lean.y, depth, size.width) * VERTICAL_SHARE,
                    ) { draw() }
                    atDepth(SKY_DEPTH) { drawBackgroundClouds(scene.backgroundClouds, t) }
                    artLayers.filter { !it.layer.inFront }.forEach { art -> atDepth(art.layer.depth) { drawArt(art) } }
                    atDepth(CLOUD_DEPTH) {
                        // The figure stands on the cloud: drawn first, so the cloud hides the feet.
                        drawImage(figure, dstOffset = figureOffset, dstSize = figureSize, filterQuality = FilterQuality.Medium)
                        drawPath(geometry.outer, cloudColor)
                        drawPath(geometry.outer, CloudEdge, style = Stroke(width = size.height * 0.004f))
                        clipPath(geometry.inner) {
                            drawWater(waterBody, waterSurface, geometry.waterBounds, animatedWater.value, t, waterBrush, surfaceStroke)
                        }
                        if (scene.rainDrops > 0) drawRain(rain, geometry.outerBounds, t)
                    }
                    artLayers.filter { it.layer.inFront }.forEach { art -> atDepth(art.layer.depth) { drawArt(art) } }
                }
            },
    )
}

private const val ASPECT_RATIO = 0.9f
private const val SKY_DEPTH = 0.25f
private const val CLOUD_DEPTH = 0.6f
private const val VERTICAL_SHARE = 0.6f

private class LoadedArt(val layer: ArtLayer, val image: ImageBitmap)

/** Commissioned artwork fills the cloud's area, slightly larger so edges never show while it moves. */
private fun DrawScope.drawArt(art: LoadedArt) {
    drawImage(art.image, dstOffset = IntOffset(0, 0), dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium)
}
private const val LOOP_MILLIS = 24_000
private val StaticTime = object : State<Float> { override val value = 0.25f }

private val LightCloud = Color(0xFFFFFFFF)
private val HeavyCloud = Color(0xFFE3EAF2)
private val CloudEdge = Color(0x33A9C3DD)
private val WaterSurface = Color(0xFF8FC0EC)
private val WaterDeep = Color(0xFF3F7FC2)
private val SurfaceHighlight = Color(0xE6FFFFFF)
private val Rain = Color(0xFF7FB2E5)

/**
 * The cloud's outline ([outer]) and a slightly smaller copy ([inner]) that holds
 * the water, leaving a white rim of cloud visible all round. Sizes are fractions
 * of the drawing area so the cloud scales to any screen.
 */
private class CloudGeometry(w: Float, h: Float) {
    val outer = cloudPath(w, h, inset = 0f)
    val inner = cloudPath(w, h, inset = h * RIM)
    val outerBounds = Rect(w * 0.06f, h * 0.48f, w * 0.94f, h * 0.84f)
    /** Water rises from the bottom of the inner shape to the top of its highest puff. */
    val waterBounds = Rect(w * 0.06f, h * (0.48f + RIM), w * 0.94f, h * (0.84f - RIM))
    val figureHeight = h * 0.60f
    /** The figure's lower edge sinks into the cloud so it stands on it naturally. */
    val figureBottom = h * 0.70f

    /** One seamless outline: the body and three puffs merged (no inner seams). */
    private fun cloudPath(w: Float, h: Float, inset: Float): Path {
        var outline = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(w * 0.06f + inset, h * 0.64f + inset, w * 0.94f - inset, h * 0.84f - inset),
                    CornerRadius(h * 0.10f - inset),
                ),
            )
        }
        listOf(
            Offset(w * 0.27f, h * 0.65f) to h * 0.11f,
            Offset(w * 0.50f, h * 0.62f) to h * 0.14f,
            Offset(w * 0.73f, h * 0.65f) to h * 0.11f,
        ).forEach { (center, radius) ->
            val puff = Path().apply { addOval(Rect(center = center, radius = radius - inset)) }
            outline = Path.combine(PathOperation.Union, outline, puff)
        }
        return outline
    }

    private companion object {
        const val RIM = 0.018f
    }
}

/** Soft clouds drifting slowly across the sky, each at its own speed (parallax). */
private fun DrawScope.drawBackgroundClouds(count: Int, t: Float) {
    val w = size.width
    val h = size.height
    for (i in 0 until count) {
        val speed = 1f + i * 0.6f
        val y = h * (0.08f + 0.10f * i)
        val x = ((t * speed + i * 0.37f) % 1f) * (w * 1.4f) - w * 0.2f
        val r = h * (0.035f + 0.008f * i)
        val color = Color.White.copy(alpha = 0.35f - 0.07f * i)
        drawCircle(color, r, Offset(x, y))
        drawCircle(color, r * 1.3f, Offset(x + r * 1.2f, y - r * 0.3f))
        drawCircle(color, r, Offset(x + r * 2.4f, y))
    }
}

/**
 * Water rising from the bottom of the cloud: a deepening blue body with a clear,
 * light surface line that moves in a gentle wave. Paths are reset, not rebuilt.
 */
private fun DrawScope.drawWater(
    body: Path,
    surface: Path,
    bounds: Rect,
    fraction: Float,
    t: Float,
    brush: Brush,
    surfaceStroke: Stroke,
) {
    if (fraction <= 0f) return
    val level = fraction.coerceIn(0f, 1f)
    val top = bounds.bottom - bounds.height * level
    val amplitude = bounds.height * 0.025f * (1f - level * 0.5f)
    val phase = t * 2f * PI.toFloat() * 6f
    val steps = 36
    val stepWidth = size.width / steps
    body.reset()
    surface.reset()
    body.moveTo(0f, size.height)
    for (i in 0..steps) {
        val x = i * stepWidth
        val y = top + amplitude * sin(phase + i * 0.45f)
        body.lineTo(x, y)
        if (i == 0) surface.moveTo(x, y) else surface.lineTo(x, y)
    }
    body.lineTo(size.width, size.height)
    body.close()
    drawPath(body, brush)
    drawPath(surface, SurfaceHighlight, style = surfaceStroke)
}

/** Precomputed drop positions so nothing is allocated while drawing. */
private class RainLayout(count: Int) {
    val xFractions = FloatArray(count) { i -> 0.18f + 0.64f * ((i * 0.618034f) % 1f) }
    val phases = FloatArray(count) { i -> ((i * 7) % count).toFloat() / count.coerceAtLeast(1) }
}

private fun DrawScope.drawRain(rain: RainLayout, bounds: Rect, t: Float) {
    val fall = size.height - bounds.bottom
    val drop = size.height * 0.03f
    for (i in rain.xFractions.indices) {
        val progress = (t * 18f + rain.phases[i]) % 1f
        val x = size.width * rain.xFractions[i]
        val y = bounds.bottom + fall * progress
        drawLine(Rain.copy(alpha = 0.7f * (1f - progress)), Offset(x, y), Offset(x, y + drop), strokeWidth = 3f, cap = StrokeCap.Round)
    }
}
