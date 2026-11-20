package app.prayerhelper.android.ui.home

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.LocalReducedMotion
import app.prayerhelper.android.core.designsystem.PhBadge
import app.prayerhelper.android.core.designsystem.PhButton
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhMotion
import app.prayerhelper.android.core.designsystem.PhTone
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.phReveal
import app.prayerhelper.android.core.designsystem.phTween
import app.prayerhelper.android.core.domain.CloudEngine
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.common.PhScreen
import app.prayerhelper.android.ui.common.ScreenTitle
import app.prayerhelper.android.ui.common.SkyTile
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

/**
 * Screen map 5. A calm column: the prayer cloud in its own sky tile with today's percentage, your request,
 * today's three sessions as pills, and one clear way to begin. Blocks settle in one after another.
 */
@Composable
fun HomeScreen(
    state: HomeState,
    onBeginPrayer: () -> Unit,
    onEditRequest: () -> Unit,
    onCreateRequest: () -> Unit,
) {
    PhScreen(tag = AppTestTags.screen(TopLevelDestination.HOME)) {
        val summary = state.summary
        if (state.loading || summary == null) return@PhScreen
        val percent = CloudEngine.displayPercent(summary.waterPercent)
        val reduced = LocalReducedMotion.current
        val extras = PrayerHelperTheme.extras

        Row(Modifier.fillMaxWidth().phReveal(0), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(stringResource(R.string.home_title), modifier = Modifier.weight(1f))
            state.journeyDay?.let { PhBadge(stringResource(R.string.journey_day, it), PhTone.Blue) }
        }

        // The cloud sits in its own sky so the white cloud and blue water always read.
        SkyTile(Modifier.phReveal(1)) {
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
                modifier = Modifier.widthIn(max = 280.dp).testTag(CLOUD_TAG),
                tilt = rememberTilt(enabled = scene.parallax),
            )
            // The number counts to its new value when the cloud fills or drains.
            val shown by animateIntAsState(percent, phTween(PhMotion.Slow, reduced = reduced), label = "percent")
            Text(
                text = "$shown%",
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(PERCENT_TAG),
            )
            Text(
                stringResource(R.string.home_cloud_caption_short),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val prayerPoint = state.prayerPoint
        if (prayerPoint != null) {
            PhCard(Modifier.fillMaxWidth().phReveal(2).testTag(REQUEST_CARD_TAG), onClick = onEditRequest) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.home_request_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("“${prayerPoint.text}”", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.home_request_hint), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Icon(PhIcons.Chevron, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
            PhCard(Modifier.fillMaxWidth().phReveal(3)) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    SessionType.entries.forEach { type ->
                        val status = summary.sessionStatuses.getValue(type)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 10.dp).testTag("session_${type.name}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(type.labelRes()), style = MaterialTheme.typography.titleSmall)
                            PhBadge(statusText(status, state.schedule.openingTime(type).display()), status.tone())
                        }
                    }
                }
            }
            state.next?.let {
                Text(
                    nextText(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().phReveal(4).testTag(NEXT_TAG),
                )
            }
            PhButton(onClick = onBeginPrayer, modifier = Modifier.fillMaxWidth().phReveal(5).testTag(BEGIN_TAG)) {
                Text(stringResource(R.string.home_begin_prayer))
            }
            app.prayerhelper.android.ui.reminders.ReminderStatusCard()
        } else {
            PhCard(Modifier.fillMaxWidth().phReveal(2).testTag(NO_REQUEST_TAG)) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.home_no_request_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    Text(stringResource(R.string.home_no_request_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PhButton(onClick = onCreateRequest, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_create_request)) }
                }
            }
        }
        Text(
            stringResource(R.string.theme_reference),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        JoinLivePrayerCard(Modifier.phReveal(6))
    }
}

private fun SessionStatus.tone(): PhTone = when (this) {
    SessionStatus.COMPLETED -> PhTone.Gold
    SessionStatus.OPEN, SessionStatus.IN_PROGRESS -> PhTone.Blue
    SessionStatus.UPCOMING, SessionStatus.MISSED -> PhTone.Silver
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
