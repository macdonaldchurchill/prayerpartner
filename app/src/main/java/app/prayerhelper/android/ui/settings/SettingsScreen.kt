package app.prayerhelper.android.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.BuildConfig
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.phReveal
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.CLOUD_PREVIEW_BUTTON_TAG
import app.prayerhelper.android.ui.cloud.MotionSettingsCard
import app.prayerhelper.android.ui.common.SectionLabel
import app.prayerhelper.android.ui.reminders.ReminderSettingsCard
import app.prayerhelper.android.ui.reminders.ReminderToggleCard
import app.prayerhelper.android.ui.reminders.TestReminderButton
import app.prayerhelper.android.ui.session.ShortTimersToggle

/**
 * Screen map 20 (Prayer Partner design): the illustrated header, the three everyday settings (prayer times,
 * day start, reminders), and every other setting below under "More settings".
 */
@Composable
fun SettingsScreen(onOpenCloudPreview: () -> Unit, onBack: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag(AppTestTags.screen(TopLevelDestination.SETTINGS))) {
        Box(Modifier.fillMaxWidth()) {
            Image(
                painterResource(R.drawable.art_settings_lamb), contentDescription = null,
                contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
            )
            Column(Modifier.statusBarsPadding()) {
                IconButton(onClick = onBack, Modifier.padding(start = 12.dp, top = 4.dp)) {
                    Icon(PhIcons.ArrowBack, contentDescription = stringResource(R.string.action_back_desc))
                }
                Text(
                    stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(start = 24.dp, top = 12.dp).semantics { heading() },
                )
            }
        }
        Column(
            Modifier.offset(y = (-30).dp).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.phReveal(0)) { ScheduleCard() }
            Box(Modifier.phReveal(1)) { ReminderToggleCard() }
            SectionLabel(stringResource(R.string.settings_more_title), Modifier.padding(top = 12.dp))
            Box(Modifier.phReveal(2)) { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { ReminderSettingsCard(); TimersCard(); TranslationCard() } }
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
}
