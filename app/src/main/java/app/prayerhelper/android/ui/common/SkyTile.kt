package app.prayerhelper.android.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme

/** The prayer cloud's tile: a white card with the day's soft sky inside, so the white cloud and blue water stay visible. */
@Composable
fun SkyTile(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val x = PrayerHelperTheme.extras
    PhCard(modifier) {
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(x.skyTop.copy(alpha = 0.92f), x.skyBottom.copy(alpha = 0.85f)))).padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}
