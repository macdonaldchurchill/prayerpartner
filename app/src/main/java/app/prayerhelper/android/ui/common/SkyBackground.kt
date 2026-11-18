package app.prayerhelper.android.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme

/** The calm sky gradient behind every screen. */
@Composable
fun SkyBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val sky = PrayerHelperTheme.skyGradient
    Box(
        modifier = modifier.fillMaxSize().background(Brush.verticalGradient(listOf(sky.top, sky.bottom))),
        content = content,
    )
}
