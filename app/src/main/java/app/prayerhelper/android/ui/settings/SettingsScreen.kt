package app.prayerhelper.android.ui.settings

import app.prayerhelper.android.core.designsystem.PhTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import app.prayerhelper.android.BuildConfig
import app.prayerhelper.android.core.designsystem.phReveal
import app.prayerhelper.android.ui.common.PhScreen
import app.prayerhelper.android.ui.common.ScreenTitle
import app.prayerhelper.android.R
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.CLOUD_PREVIEW_BUTTON_TAG
import app.prayerhelper.android.ui.cloud.MotionSettingsCard
import app.prayerhelper.android.ui.reminders.ReminderSettingsCard
import app.prayerhelper.android.ui.reminders.TestReminderButton
import app.prayerhelper.android.ui.session.ShortTimersToggle

/** Screen map 20: Schedule, Reminders, Timers, Translation, Sound, Motion, Text size, Privacy and backup, About. */
@Composable
fun SettingsScreen(onOpenCloudPreview: () -> Unit) {
    PhScreen(tag = AppTestTags.screen(TopLevelDestination.SETTINGS)) {
        ScreenTitle(stringResource(R.string.settings_title), modifier = Modifier.phReveal(0))
        Box(Modifier.phReveal(1)) { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { ScheduleCard(); ReminderSettingsCard() } }
        Box(Modifier.phReveal(2)) { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { TimersCard(); TranslationCard() } }
        Box(Modifier.phReveal(3)) { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { AudioCard(); AiCard(); MotionSettingsCard() } }
        Box(Modifier.phReveal(4)) { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { TextSizeCard(); PrivacyCard(); AboutCard() } }
        if (BuildConfig.DEBUG) {
            ShortTimersToggle()
            TestReminderButton()
            PhTextButton(onClick = onOpenCloudPreview, Modifier.testTag(CLOUD_PREVIEW_BUTTON_TAG)) {
                Text(stringResource(R.string.cloud_preview_open))
            }
        }
    }
}
