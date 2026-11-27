package app.prayerhelper.android.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * One small icon family for the whole app: 24dp grid, 1.8 stroke, round caps and joins, no fills. They are
 * drawn here (vectors, no files) so they match each other and the Poppins weight beside them.
 */
object PhIcons {
    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, true, true, cx + r, cy)
        arcTo(r, r, 0f, true, true, cx - r, cy)
        close()
    }

    val Home: ImageVector = icon("Home") {
        moveTo(4f, 11f); lineTo(12f, 4f); lineTo(20f, 11f)
        moveTo(6f, 9.5f); verticalLineTo(19f); quadTo(6f, 20f, 7f, 20f); horizontalLineTo(17f); quadTo(18f, 20f, 18f, 19f); verticalLineTo(9.5f)
        moveTo(10f, 20f); verticalLineTo(14.5f); horizontalLineTo(14f); verticalLineTo(20f)
    }

    /** A drop of water: prayer. */
    val Pray: ImageVector = icon("Pray") {
        moveTo(12f, 3.5f)
        curveTo(12f, 3.5f, 6.5f, 9f, 6.5f, 13.2f)
        curveTo(6.5f, 16.3f, 8.9f, 18.5f, 12f, 18.5f)
        curveTo(15.1f, 18.5f, 17.5f, 16.3f, 17.5f, 13.2f)
        curveTo(17.5f, 9f, 12f, 3.5f, 12f, 3.5f)
        close()
    }

    /** A winding path between two places: a journey. */
    val Journey: ImageVector = icon("Journey") {
        circle(5.5f, 18.5f, 1.8f)
        circle(18.5f, 5.5f, 1.8f)
        moveTo(7.3f, 18.5f); horizontalLineTo(12f)
        curveTo(15f, 18.5f, 15f, 12f, 12f, 12f)
        horizontalLineTo(10.5f)
        curveTo(7.5f, 12f, 7.5f, 5.5f, 10.5f, 5.5f)
        horizontalLineTo(16.7f)
    }

    val History: ImageVector = icon("History") {
        circle(12f, 12f, 8.5f)
        moveTo(12f, 7.5f); verticalLineTo(12f); lineTo(15f, 14f)
    }

    val Settings: ImageVector = icon("Settings") {
        circle(12f, 12f, 3f)
        moveTo(12f, 3f); lineTo(13.6f, 3.2f); lineTo(14.2f, 5.3f); lineTo(15.8f, 6f); lineTo(17.7f, 4.9f)
        lineTo(19.1f, 6.3f); lineTo(18f, 8.2f); lineTo(18.7f, 9.8f); lineTo(20.8f, 10.4f); lineTo(21f, 12f)
        lineTo(20.8f, 13.6f); lineTo(18.7f, 14.2f); lineTo(18f, 15.8f); lineTo(19.1f, 17.7f); lineTo(17.7f, 19.1f)
        lineTo(15.8f, 18f); lineTo(14.2f, 18.7f); lineTo(13.6f, 20.8f); lineTo(12f, 21f); lineTo(10.4f, 20.8f)
        lineTo(9.8f, 18.7f); lineTo(8.2f, 18f); lineTo(6.3f, 19.1f); lineTo(4.9f, 17.7f); lineTo(6f, 15.8f)
        lineTo(5.3f, 14.2f); lineTo(3.2f, 13.6f); lineTo(3f, 12f); lineTo(3.2f, 10.4f); lineTo(5.3f, 9.8f)
        lineTo(6f, 8.2f); lineTo(4.9f, 6.3f); lineTo(6.3f, 4.9f); lineTo(8.2f, 6f); lineTo(9.8f, 5.3f)
        lineTo(10.4f, 3.2f); close()
    }

    val Check: ImageVector = icon("Check") { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }
    val Plus: ImageVector = icon("Plus") { moveTo(12f, 5f); verticalLineTo(19f); moveTo(5f, 12f); horizontalLineTo(19f) }
    val Minus: ImageVector = icon("Minus") { moveTo(5f, 12f); horizontalLineTo(19f) }
    val Chevron: ImageVector = icon("Chevron") { moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f) }
    val Book: ImageVector = icon("Book") {
        moveTo(12f, 6.5f); curveTo(10f, 5f, 7f, 4.8f, 4.5f, 5.5f); verticalLineTo(18f); curveTo(7f, 17.3f, 10f, 17.5f, 12f, 19f)
        curveTo(14f, 17.5f, 17f, 17.3f, 19.5f, 18f); verticalLineTo(5.5f); curveTo(17f, 4.8f, 14f, 5f, 12f, 6.5f); close()
        moveTo(12f, 6.5f); verticalLineTo(19f)
    }
    val Lock: ImageVector = icon("Lock") {
        moveTo(6f, 11f); horizontalLineTo(18f); quadTo(19f, 11f, 19f, 12f); verticalLineTo(19f); quadTo(19f, 20f, 18f, 20f)
        horizontalLineTo(6f); quadTo(5f, 20f, 5f, 19f); verticalLineTo(12f); quadTo(5f, 11f, 6f, 11f); close()
        moveTo(8f, 11f); verticalLineTo(8f); curveTo(8f, 3.5f, 16f, 3.5f, 16f, 8f); verticalLineTo(11f)
    }
    val Bell: ImageVector = icon("Bell") {
        moveTo(6f, 16f); curveTo(7f, 15f, 7.5f, 13.5f, 7.5f, 11.5f); curveTo(7.5f, 7f, 16.5f, 7f, 16.5f, 11.5f)
        curveTo(16.5f, 13.5f, 17f, 15f, 18f, 16f); close()
        moveTo(10.5f, 19f); quadTo(12f, 20.5f, 13.5f, 19f)
    }

    val ArrowBack: ImageVector = icon("ArrowBack") { moveTo(19f, 12f); horizontalLineTo(5f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }
    val More: ImageVector = icon("More") { circle(12f, 5.5f, 0.6f); circle(12f, 12f, 0.6f); circle(12f, 18.5f, 0.6f) }
    val Pencil: ImageVector = icon("Pencil") {
        moveTo(5f, 19f); lineTo(5.8f, 15.5f); lineTo(15.5f, 5.8f); quadTo(16.5f, 4.8f, 17.5f, 5.8f); lineTo(18.2f, 6.5f)
        quadTo(19.2f, 7.5f, 18.2f, 8.5f); lineTo(8.5f, 18.2f); close(); moveTo(14f, 7.3f); lineTo(16.7f, 10f)
    }
    val Target: ImageVector = icon("Target") {
        circle(12f, 12f, 8f); circle(12f, 12f, 4.6f); circle(12f, 12f, 0.9f)
        moveTo(12f, 12f); lineTo(19.5f, 4.5f); moveTo(16.5f, 3.8f); lineTo(16.8f, 7.2f); lineTo(20.2f, 7.5f)
    }
    val Sunrise: ImageVector = icon("Sunrise") {
        moveTo(3f, 18f); horizontalLineTo(21f); moveTo(6f, 14.5f); horizontalLineTo(18f)
        moveTo(7.5f, 14.5f); curveTo(7.5f, 8.5f, 16.5f, 8.5f, 16.5f, 14.5f)
        moveTo(12f, 4f); verticalLineTo(6.2f); moveTo(5f, 8f); lineTo(6.5f, 9.5f); moveTo(19f, 8f); lineTo(17.5f, 9.5f)
        moveTo(8f, 21f); horizontalLineTo(16f)
    }
    val Calendar: ImageVector = icon("Calendar") {
        moveTo(6f, 5.5f); horizontalLineTo(18f); quadTo(20f, 5.5f, 20f, 7.5f); verticalLineTo(18f); quadTo(20f, 20f, 18f, 20f)
        horizontalLineTo(6f); quadTo(4f, 20f, 4f, 18f); verticalLineTo(7.5f); quadTo(4f, 5.5f, 6f, 5.5f); close()
        moveTo(4f, 10f); horizontalLineTo(20f); moveTo(8f, 3.5f); verticalLineTo(7f); moveTo(16f, 3.5f); verticalLineTo(7f)
        circle(8f, 13.5f, 0.4f); circle(12f, 13.5f, 0.4f); circle(16f, 13.5f, 0.4f); circle(8f, 16.8f, 0.4f); circle(12f, 16.8f, 0.4f); circle(16f, 16.8f, 0.4f)
    }
    val Play: ImageVector = icon("Play") { moveTo(8f, 5.5f); lineTo(19f, 12f); lineTo(8f, 18.5f); close() }
    val Pause: ImageVector = icon("Pause") { moveTo(8.5f, 6f); verticalLineTo(18f); moveTo(15.5f, 6f); verticalLineTo(18f) }
    val Heart: ImageVector = icon("Heart") {
        moveTo(12f, 20f); curveTo(5f, 14.5f, 3.5f, 11.5f, 3.5f, 9f); curveTo(3.5f, 6.5f, 5.5f, 5f, 7.5f, 5f)
        curveTo(9.5f, 5f, 11f, 6f, 12f, 7.8f); curveTo(13f, 6f, 14.5f, 5f, 16.5f, 5f); curveTo(18.5f, 5f, 20.5f, 6.5f, 20.5f, 9f)
        curveTo(20.5f, 11.5f, 19f, 14.5f, 12f, 20f); close()
    }
    val Family: ImageVector = icon("Family") {
        circle(12f, 8f, 2.6f); circle(5.5f, 10f, 2f); circle(18.5f, 10f, 2f)
        moveTo(7.5f, 19f); curveTo(7.5f, 14f, 16.5f, 14f, 16.5f, 19f); close()
        moveTo(2.8f, 17.5f); curveTo(2.8f, 14.5f, 6f, 13.6f, 7.8f, 14.8f); moveTo(21.2f, 17.5f); curveTo(21.2f, 14.5f, 18f, 13.6f, 16.2f, 14.8f)
    }
    val Briefcase: ImageVector = icon("Briefcase") {
        moveTo(5f, 8f); horizontalLineTo(19f); quadTo(20.5f, 8f, 20.5f, 9.5f); verticalLineTo(17.5f); quadTo(20.5f, 19f, 19f, 19f)
        horizontalLineTo(5f); quadTo(3.5f, 19f, 3.5f, 17.5f); verticalLineTo(9.5f); quadTo(3.5f, 8f, 5f, 8f); close()
        moveTo(9f, 8f); verticalLineTo(6.5f); quadTo(9f, 5f, 10.5f, 5f); horizontalLineTo(13.5f); quadTo(15f, 5f, 15f, 6.5f); verticalLineTo(8f)
        moveTo(3.5f, 13f); horizontalLineTo(20.5f)
    }
    val Peace: ImageVector = icon("Peace") {
        moveTo(12f, 20f); curveTo(12f, 20f, 4f, 14f, 4f, 9f); curveTo(4f, 6f, 8f, 5f, 12f, 8.5f); curveTo(16f, 5f, 20f, 6f, 20f, 9f); curveTo(20f, 14f, 12f, 20f, 12f, 20f); close()
    }
    val Star: ImageVector = icon("Star") {
        moveTo(12f, 3.8f); lineTo(14.5f, 9f); lineTo(20.2f, 9.7f); lineTo(16f, 13.6f); lineTo(17.2f, 19.3f); lineTo(12f, 16.5f)
        lineTo(6.8f, 19.3f); lineTo(8f, 13.6f); lineTo(3.8f, 9.7f); lineTo(9.5f, 9f); close()
    }
    val Cross: ImageVector = icon("Cross") { moveTo(12f, 4f); verticalLineTo(20f); moveTo(6f, 9.5f); horizontalLineTo(18f) }
    val Sun: ImageVector = icon("Sun") {
        circle(12f, 12f, 4f)
        moveTo(12f, 3f); verticalLineTo(5.2f); moveTo(12f, 18.8f); verticalLineTo(21f); moveTo(3f, 12f); horizontalLineTo(5.2f); moveTo(18.8f, 12f); horizontalLineTo(21f)
        moveTo(5.6f, 5.6f); lineTo(7.2f, 7.2f); moveTo(16.8f, 16.8f); lineTo(18.4f, 18.4f); moveTo(5.6f, 18.4f); lineTo(7.2f, 16.8f); moveTo(16.8f, 7.2f); lineTo(18.4f, 5.6f)
    }
    val Moon: ImageVector = icon("Moon") {
        moveTo(19f, 14.5f); curveTo(13f, 17f, 7f, 12.5f, 8.5f, 5f); curveTo(4.5f, 6.5f, 3.5f, 12.5f, 7f, 16.5f); curveTo(10.5f, 20.5f, 17f, 19f, 19f, 14.5f); close()
    }
}
