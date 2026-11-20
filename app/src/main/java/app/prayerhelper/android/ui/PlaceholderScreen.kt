package app.prayerhelper.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.BuildConfig
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.navigation.TopLevelDestination

/**
 * A tab whose screen is still being built: it says what the screen will hold.
 */
@Composable
fun PlaceholderScreen(destination: TopLevelDestination, onOpenCloudPreview: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .testTag(AppTestTags.screen(destination)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(destination.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(destination.bodyRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.coming_soon),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (destination == TopLevelDestination.SETTINGS) {
            app.prayerhelper.android.ui.reminders.ReminderSettingsCard()
            app.prayerhelper.android.ui.cloud.MotionSettingsCard()
            YourDataCard()
            if (BuildConfig.DEBUG) {
                app.prayerhelper.android.ui.session.ShortTimersToggle()
                app.prayerhelper.android.ui.reminders.TestReminderButton()
                androidx.compose.material3.TextButton(
                    onClick = onOpenCloudPreview,
                    modifier = Modifier.testTag(CLOUD_PREVIEW_BUTTON_TAG),
                ) { Text(stringResource(R.string.cloud_preview_open)) }
            }
            // Lets you confirm on your phone exactly which test build is installed.
            Text(
                text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlaceholderScreenPreview() {
    PrayerHelperTheme { PlaceholderScreen(TopLevelDestination.HOME) }
}

const val CLOUD_PREVIEW_BUTTON_TAG = "open_cloud_preview"
