package app.prayerhelper.android.ui.youtube

import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PhSecondaryButton

/**
 * "Join Us for Live Prayer" (requirement R22). Built into the app, so it shows
 * offline; no video is embedded and nothing is loaded from the internet.
 */
@Composable
fun JoinLivePrayerCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    PhCard(modifier.fillMaxWidth().testTag(TAG)) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.youtube_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.youtube_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listOf(
                R.string.youtube_point_morning,
                R.string.youtube_point_daily,
                R.string.youtube_point_live,
                R.string.youtube_point_devotionals,
            ).forEach { point ->
                Text(
                    text = "•  " + stringResource(point),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.youtube_channel_name),
                style = MaterialTheme.typography.labelLarge,
                color = PrayerHelperTheme.extras.accentText,
            )
            PhSecondaryButton(
                onClick = { YouTubeChannel.open(context) },
                modifier = Modifier.fillMaxWidth().testTag(BUTTON_TAG),
            ) {
                Text(stringResource(R.string.youtube_button))
            }
            Text(
                text = stringResource(R.string.youtube_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

const val TAG = "join_live_prayer_card"
const val BUTTON_TAG = "open_youtube_button"
