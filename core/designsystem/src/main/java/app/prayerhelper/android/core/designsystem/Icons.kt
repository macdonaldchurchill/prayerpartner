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

    /** A cloud with a drop: the heart of Prayer Helper. */
    val Pray: ImageVector = icon("Pray") {
        moveTo(7.5f, 15f)
        curveTo(4.8f, 15f, 3.5f, 12.9f, 4.1f, 10.9f)
        curveTo(4.6f, 9.3f, 6f, 8.6f, 7.3f, 8.6f)
        curveTo(8f, 6.3f, 9.9f, 5f, 12f, 5f)
        curveTo(14.3f, 5f, 16.1f, 6.5f, 16.6f, 8.6f)
        curveTo(18.7f, 8.7f, 20.2f, 10.2f, 20.2f, 12f)
        curveTo(20.2f, 13.8f, 18.8f, 15f, 17f, 15f)
        close()
        moveTo(12f, 17.2f)
        curveTo(12f, 17.2f, 10.2f, 19f, 10.2f, 20.1f)
        curveTo(10.2f, 21f, 11f, 21.6f, 12f, 21.6f)
        curveTo(13f, 21.6f, 13.8f, 21f, 13.8f, 20.1f)
        curveTo(13.8f, 19f, 12f, 17.2f, 12f, 17.2f)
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
        moveTo(4f, 7f); horizontalLineTo(8.2f)
        moveTo(13.8f, 7f); horizontalLineTo(20f)
        circle(11f, 7f, 2.2f)
        moveTo(4f, 12f); horizontalLineTo(14.2f)
        moveTo(19.8f, 12f); horizontalLineTo(20f)
        circle(17f, 12f, 2.2f)
        moveTo(4f, 17f); horizontalLineTo(6.2f)
        moveTo(11.8f, 17f); horizontalLineTo(20f)
        circle(9f, 17f, 2.2f)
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
}
