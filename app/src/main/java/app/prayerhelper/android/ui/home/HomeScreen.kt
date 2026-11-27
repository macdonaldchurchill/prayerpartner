package app.prayerhelper.android.ui.home

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.LocalReducedMotion
import app.prayerhelper.android.core.designsystem.PhButton
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhMotion
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.phReveal
import app.prayerhelper.android.core.designsystem.phTween
import app.prayerhelper.android.core.domain.CloudEngine
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.cloud.cloudDescription
import app.prayerhelper.android.ui.common.ArcGauge
import app.prayerhelper.android.ui.common.Dot
import app.prayerhelper.android.ui.common.PartnerLogo
import app.prayerhelper.android.ui.common.cloudSheetPath
import app.prayerhelper.android.ui.common.display
import app.prayerhelper.android.ui.common.shortLabelRes
import app.prayerhelper.android.ui.youtube.JoinLivePrayerCard

@Composable
fun HomeRoute(
    onBeginPrayer: () -> Unit,
    onOpenSession: (SessionType) -> Unit,
    onEditRequest: () -> Unit,
    onCreateRequest: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    HomeScreen(state, onBeginPrayer, onOpenSession, onEditRequest, onCreateRequest)
}

/**
 * Screen map 5 (Prayer Partner design). A compact header, the illustrated hero with today's prayer gauge,
 * your request, and the session that is open now. Everything shown comes from the stored prayer records.
 */
@Composable
fun HomeScreen(
    state: HomeState,
    onBeginPrayer: () -> Unit,
    onOpenSession: (SessionType) -> Unit,
    onEditRequest: () -> Unit,
    onCreateRequest: () -> Unit,
) {
    val summary = state.summary
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .testTag(AppTestTags.screen(TopLevelDestination.HOME)),
    ) {
        if (state.loading || summary == null) return@Column
        val percent = CloudEngine.displayPercent(summary.waterPercent)
        val reduced = LocalReducedMotion.current
        val extras = PrayerHelperTheme.extras
        val openNow = state.next is NextSession.OpenNow

        // Header: the mark, the name and the reminder bell.
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PartnerLogo(40.dp)
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).padding(start = 12.dp).semantics { heading() },
            )
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.home_notifications), onClick = onBeginPrayer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(PhIcons.Bell, contentDescription = stringResource(R.string.home_notifications), modifier = Modifier.size(28.dp))
                if (openNow) Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(11.dp).background(extras.coral, CircleShape))
            }
        }

        // Hero: Jesus with the lamb, and today's prayer in a cream arch that rises over the artwork.
        BoxWithConstraints(Modifier.fillMaxWidth().phReveal(0)) {
            val heroH = min(maxWidth * (1242f / 1100f), 440.dp)
            val sheetH = heroH * 0.32f + 76.dp
            Box(Modifier.fillMaxWidth().height(heroH + 76.dp)) {
                Image(
                    painterResource(R.drawable.art_home_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxWidth().height(heroH),
                )
                val sheet = MaterialTheme.colorScheme.background
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(sheetH)) {
                    Canvas(Modifier.matchParentSize()) { drawPath(cloudSheetPath(size.width, size.height), sheet) }
                    val shown by animateIntAsState(percent, phTween(PhMotion.Slow, reduced = reduced), label = "percent")
                    val gaugeDescription = cloudDescription(percent, summary.isReleasingRain)
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(top = heroH * 0.085f).size(200.dp, 150.dp)
                            .testTag(CLOUD_TAG)
                            .semantics { contentDescription = gaugeDescription },
                    ) {
                        ArcGauge(summary.waterPercent.toFloat() / 100f, Modifier.align(Alignment.TopCenter))
                        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$shown%", style = MaterialTheme.typography.displayMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), modifier = Modifier.testTag(PERCENT_TAG))
                            Text(stringResource(R.string.home_caption_today), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Pagination dots: today's three sessions (done = yellow, open now = dark).
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            SessionType.entries.forEach { type ->
                val status = summary.sessionStatuses.getValue(type)
                val current = (state.next as? NextSession.OpenNow)?.type ?: (state.next as? NextSession.OpensAt)?.type
                val color = when {
                    status == SessionStatus.COMPLETED -> extras.yellow
                    type == current -> MaterialTheme.colorScheme.onBackground
                    else -> extras.track
                }
                Dot(color, 9.dp, Modifier.padding(horizontal = 5.dp))
            }
        }

        val prayerPoint = state.prayerPoint
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (prayerPoint != null) {
                // The request: tap anywhere on the card to edit it.
                Surface(
                    onClick = onEditRequest,
                    shape = RoundedCornerShape(28.dp),
                    color = extras.sand,
                    modifier = Modifier.fillMaxWidth().phReveal(1).testTag(REQUEST_CARD_TAG),
                ) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(PhIcons.Target, contentDescription = null, tint = extras.coral, modifier = Modifier.size(34.dp))
                        Text(prayerPoint.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f).padding(horizontal = 18.dp))
                        Icon(PhIcons.Pencil, contentDescription = stringResource(R.string.home_edit_request), modifier = Modifier.size(24.dp))
                    }
                }
                // The session that is open now (or next).
                val next = state.next
                val type = when (next) {
                    is NextSession.OpenNow -> next.type
                    is NextSession.OpensAt -> next.type
                    else -> SessionType.MORNING
                }
                Row(
                    Modifier.fillMaxWidth().phReveal(2).testTag("session_${type.name}").padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        when (type) { SessionType.MORNING -> PhIcons.Sunrise; SessionType.AFTERNOON -> PhIcons.Sun; SessionType.EVENING -> PhIcons.Moon },
                        contentDescription = null, tint = extras.yellowDeep, modifier = Modifier.size(34.dp),
                    )
                    Text(stringResource(type.shortLabelRes()), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(horizontal = 18.dp))
                    when (next) {
                        is NextSession.OpenNow -> PhButton(onClick = { onOpenSession(next.type) }, Modifier.height(48.dp).testTag(BEGIN_TAG)) {
                            Text(stringResource(R.string.home_open), style = MaterialTheme.typography.titleMedium)
                        }
                        is NextSession.OpensAt -> SoftPill(stringResource(R.string.status_upcoming, next.time.display()), Modifier.testTag(NEXT_TAG))
                        else -> SoftPill(stringResource(R.string.home_session_tomorrow), Modifier.testTag(NEXT_TAG))
                    }
                }
            } else {
                PhCard(Modifier.fillMaxWidth().phReveal(1).testTag(NO_REQUEST_TAG)) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.home_no_request_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                        Text(stringResource(R.string.home_no_request_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        PhButton(onClick = onCreateRequest, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_create_request)) }
                    }
                }
            }
            app.prayerhelper.android.ui.reminders.ReminderStatusCard()
            JoinLivePrayerCard(Modifier.phReveal(3))
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** A quiet pill for a session that is not open yet. */
@Composable
private fun SoftPill(text: String, modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape).background(PrayerHelperTheme.extras.sand).padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

const val CLOUD_TAG = "home_cloud"
const val PERCENT_TAG = "home_percent"
const val REQUEST_CARD_TAG = "home_request"
const val NEXT_TAG = "home_next"
const val BEGIN_TAG = "home_begin_prayer"
const val NO_REQUEST_TAG = "home_no_request"
