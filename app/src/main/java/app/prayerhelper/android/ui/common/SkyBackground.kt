package app.prayerhelper.android.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * The calm backdrop behind every screen: a near-white canvas with a soft light field (pale blue at the top
 * right, silver at the lower left, a white bloom between) that the glass above it catches. Painted once as
 * flat gradients: no animation, no blur filter, cheap on entry-level phones. Deep blue-black with faint
 * blue light at night.
 */
@Composable
fun SkyBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val blue = if (dark) Color(0xFF1B3A6B) else Color(0xFFC9DDF8)
    val silver = if (dark) Color(0xFF1A2740) else Color(0xFFD8DFE9)
    val bloom = if (dark) Color(0xFF13233D) else Color.White
    Box(
        modifier = modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawRect(Brush.radialGradient(listOf(blue.copy(alpha = 0.85f), Color.Transparent), center = Offset(w * 0.95f, h * 0.02f), radius = w * 1.05f))
                drawRect(Brush.radialGradient(listOf(silver.copy(alpha = 0.9f), Color.Transparent), center = Offset(w * 0.02f, h * 0.98f), radius = w * 1.15f))
                drawRect(Brush.radialGradient(listOf(bloom.copy(alpha = 0.7f), Color.Transparent), center = Offset(w * 0.45f, h * 0.45f), radius = w * 0.8f))
            },
        content = content,
    )
}
