package app.prayerhelper.android.ui.cloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import app.prayerhelper.android.core.domain.CloudEngine

/** Test builds only: preview every water level and mode for the design review. */
@Composable
fun CloudPreviewScreen() {
    var level by remember { mutableFloatStateOf(60f) }
    var rain by remember { mutableStateOf(false) }
    var reduced by remember { mutableStateOf(false) }
    var lowRam by remember { mutableStateOf(false) }
    val scene = CloudScenes.of(level.toDouble(), rain, reduced, lowRam)
    val percent = CloudEngine.displayPercent(level.toDouble())
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp).testTag(PREVIEW_TAG),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.cloud_preview_title), style = MaterialTheme.typography.headlineSmall)
        PrayerCloud(scene, cloudDescription(percent, rain), Modifier.testTag(PREVIEW_CLOUD_TAG))
        Text(stringResource(R.string.cloud_preview_level, percent), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.cloud_preview_state, scene.state.name), style = MaterialTheme.typography.bodyMedium)
        Slider(value = level, onValueChange = { level = it }, valueRange = 0f..100f, modifier = Modifier.testTag(PREVIEW_SLIDER_TAG))
        Toggle(R.string.cloud_preview_rain, rain) { rain = it }
        Toggle(R.string.cloud_preview_reduced_motion, reduced) { reduced = it }
        Toggle(R.string.cloud_preview_low_ram, lowRam) { lowRam = it }
    }
}

@Composable
private fun Toggle(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

const val PREVIEW_TAG = "cloud_preview"
const val PREVIEW_CLOUD_TAG = "cloud_preview_cloud"
const val PREVIEW_SLIDER_TAG = "cloud_preview_slider"
