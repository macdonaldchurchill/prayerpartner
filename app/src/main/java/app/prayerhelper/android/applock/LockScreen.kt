package app.prayerhelper.android.applock

import app.prayerhelper.android.core.designsystem.PhButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import app.prayerhelper.android.ui.common.SkyBackground

const val LOCK_UNLOCK_TAG = "lock_unlock"

/** Shown instead of the app while the app lock is closed. Nothing of the prayers is visible. */
@Composable
fun LockScreen() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) AppLock.unlock()
    }
    val title = stringResource(R.string.lock_prompt_title)
    val description = stringResource(R.string.lock_prompt_description)
    fun ask() {
        val intent = AppLock.unlockIntent(context, title, description)
        if (intent == null) AppLock.unlock() else launcher.launch(intent)
    }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!asked) { asked = true; ask() }
    }
    SkyBackground {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Box(Modifier.size(88.dp).clip(CircleShape).background(PrayerHelperTheme.extras.yellowTint), contentAlignment = Alignment.Center) {
                Icon(PhIcons.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            }
            Text(
                stringResource(R.string.lock_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.lock_body), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            PhButton(onClick = ::ask, Modifier.testTag(LOCK_UNLOCK_TAG)) { Text(stringResource(R.string.lock_unlock)) }
        }
    }
}
