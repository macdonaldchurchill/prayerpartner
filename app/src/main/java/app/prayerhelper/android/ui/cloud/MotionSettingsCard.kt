package app.prayerhelper.android.ui.cloud

import app.prayerhelper.android.core.designsystem.PhCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.settings.UserSettings
import app.prayerhelper.android.di.DataEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

const val MOTION_EFFECTS_SWITCH_TAG = "motion_effects_switch"
const val REDUCE_MOTION_SWITCH_TAG = "reduce_motion_switch"

/** Settings > Motion: tilt effects, and reduce motion (stops all movement in the cloud). */
@Composable
fun MotionSettingsCard() {
    val context = LocalContext.current
    val settings = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java).settings()
    }
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    PhCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.motion_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            app.prayerhelper.android.ui.settings.SettingSwitchRow(
                label = stringResource(R.string.motion_reduce),
                checked = current.reducedMotion,
                tag = REDUCE_MOTION_SWITCH_TAG,
            ) { scope.launch { settings.setReducedMotion(it) } }
            app.prayerhelper.android.ui.settings.SettingSwitchRow(
                label = stringResource(R.string.motion_effects),
                checked = current.motionEffectsEnabled,
                tag = MOTION_EFFECTS_SWITCH_TAG,
            ) { scope.launch { settings.setMotionEffectsEnabled(it) } }
            Text(stringResource(R.string.motion_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

