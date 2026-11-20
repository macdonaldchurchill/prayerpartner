package app.prayerhelper.android.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.prayerhelper.android.R
import app.prayerhelper.android.core.domain.CloudEngine
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.cloud.CloudScenes
import app.prayerhelper.android.ui.cloud.PrayerCloud
import app.prayerhelper.android.ui.cloud.cloudDescription
import app.prayerhelper.android.ui.cloud.isLowRamDevice
import app.prayerhelper.android.ui.cloud.motionReducedBySystem
import app.prayerhelper.android.ui.cloud.rememberTilt
import app.prayerhelper.android.ui.common.display
import app.prayerhelper.android.ui.common.labelRes
import app.prayerhelper.android.ui.youtube.JoinLivePrayerCard

@Composable
fun HomeRoute(
    onBeginPrayer: () -> Unit,
    onEditRequest: () -> Unit,
    onCreateRequest: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    HomeScreen(state, onBeginPrayer, onEditRequest, onCreateRequest)
}

/** Screen map 5: cloud, percentage, request, sessions, next session, Begin prayer. */
@Composable
fun HomeScreen(
    state: HomeState,
    onBeginPrayer: () -> Unit,
    onEditRequest: () -> Unit,
    onCreateRequest: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp)
            .testTag(AppTestTags.screen(TopLevelDestination.HOME)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val summary = state.summary
        if (!state.loading && summary != null) {
            state.journeyDay?.let {
                Text(stringResource(R.string.home_journey_day, it), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            val percent = CloudEngine.displayPercent(summary.waterPercent)
            val scene = CloudScenes.of(
                waterPercent = summary.waterPercent,
                releasingRain = summary.isReleasingRain,
                reducedMotion = state.reducedMotion || motionReducedBySystem(),
                lowRamDevice = isLowRamDevice(),
                motionEffects = state.motionEffects,
            )
            PrayerCloud(
                scene = scene,
                description = cloudDescription(percent, summary.isReleasingRain),
                modifier = Modifier.testTag(CLOUD_TAG),
                tilt = rememberTilt(enabled = scene.parallax),
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(PERCENT_TAG),
            )
            val prayerPoint = state.prayerPoint
            if (prayerPoint != null) {
                Card(Modifier.clickable(onClick = onEditRequest).testTag(REQUEST_CARD_TAG)) {
                    Text(
                        "“${prayerPoint.text}”",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        stringResource(R.string.home_request_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Card {
                    SessionType.entries.forEach { type ->
                        val status = summary.sessionStatuses.getValue(type)
                        Row(Modifier.fillMaxWidth().testTag("session_${type.name}"), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(type.labelRes()), style = MaterialTheme.typography.bodyLarge)
                            Text(statusText(status, state.schedule.openingTime(type).display()), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    state.next?.let {
                        Text(nextText(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag(NEXT_TAG))
                    }
                }
                app.prayerhelper.android.ui.reminders.ReminderStatusCard()
                Button(onClick = onBeginPrayer, modifier = Modifier.fillMaxWidth().testTag(BEGIN_TAG)) {
                    Text(stringResource(R.string.home_begin_prayer))
                }
            } else {
                Card(Modifier.testTag(NO_REQUEST_TAG)) {
                    Text(stringResource(R.string.home_no_request_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    Text(stringResource(R.string.home_no_request_body), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onCreateRequest, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_create_request)) }
                }
            }
            Text(stringResource(R.string.theme_reference), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
        JoinLivePrayerCard()
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun statusText(status: SessionStatus, opens: String): String = when (status) {
    SessionStatus.COMPLETED -> stringResource(R.string.status_completed)
    SessionStatus.OPEN -> stringResource(R.string.status_open)
    SessionStatus.IN_PROGRESS -> stringResource(R.string.status_in_progress)
    SessionStatus.UPCOMING -> stringResource(R.string.status_upcoming, opens)
    SessionStatus.MISSED -> stringResource(R.string.status_missed)
}

@Composable
private fun nextText(next: NextSession): String = when (next) {
    is NextSession.OpenNow -> stringResource(R.string.next_open_now, stringResource(next.type.labelRes()))
    is NextSession.OpensAt -> stringResource(R.string.next_opens_at, stringResource(next.type.labelRes()), next.time.display())
    is NextSession.Tomorrow -> stringResource(R.string.next_tomorrow, next.morningOpens.display())
}

const val CLOUD_TAG = "home_cloud"
const val PERCENT_TAG = "home_percent"
const val REQUEST_CARD_TAG = "home_request"
const val NEXT_TAG = "home_next"
const val BEGIN_TAG = "home_begin_prayer"
const val NO_REQUEST_TAG = "home_no_request"
