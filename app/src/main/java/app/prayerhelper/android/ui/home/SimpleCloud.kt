package app.prayerhelper.android.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * A simple cloud with its water level (plan Milestone 3). The full animated
 * renderer, rain and parallax replace this in the cloud-renderer milestone.
 * Never a progress bar: the water sits inside the cloud's own shape.
 */
@Composable
fun SimpleCloud(waterPercent: Double, description: String, modifier: Modifier = Modifier) {
    val level = (waterPercent / 100.0).coerceIn(0.0, 1.0).toFloat()
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.8f)
            .semantics { contentDescription = description },
    ) {
        val w = size.width
        val h = size.height
        val cloud = Path().apply {
            addRoundRect(RoundRect(Rect(w * 0.12f, h * 0.45f, w * 0.88f, h * 0.88f), CornerRadius(h * 0.22f)))
            addOval(Rect(center = Offset(w * 0.32f, h * 0.48f), radius = h * 0.22f))
            addOval(Rect(center = Offset(w * 0.52f, h * 0.36f), radius = h * 0.30f))
            addOval(Rect(center = Offset(w * 0.72f, h * 0.52f), radius = h * 0.20f))
        }
        val top = h * 0.06f
        val bottom = h * 0.88f
        drawPath(cloud, Color.White.copy(alpha = 0.95f))
        clipPath(cloud) {
            val waterTop = bottom - (bottom - top) * level
            drawRect(Color(0xFF6FA8DC).copy(alpha = 0.75f), topLeft = Offset(0f, waterTop), size = Size(w, bottom - waterTop))
        }
    }
}
