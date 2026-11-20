package app.prayerhelper.android.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.BuildConfig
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
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
            .testTag(AppTestTags.screen(TopLevelDestination.SETTINGS)),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        ScheduleCard()
        ReminderSettingsCard()
        TimersCard()
        TranslationCard()
        AudioCard()
        AiCard()
        MotionSettingsCard()
        TextSizeCard()
        PrivacyCard()
        AboutCard()
        if (BuildConfig.DEBUG) {
            ShortTimersToggle()
            TestReminderButton()
            TextButton(onClick = onOpenCloudPreview, Modifier.testTag(CLOUD_PREVIEW_BUTTON_TAG)) {
                Text(stringResource(R.string.cloud_preview_open))
            }
        }
    }
}
