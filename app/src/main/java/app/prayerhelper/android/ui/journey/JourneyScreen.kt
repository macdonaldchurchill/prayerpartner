package app.prayerhelper.android.ui.journey

import app.prayerhelper.android.core.designsystem.PhSecondaryButton
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PhButton
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.ui.common.StatusBarIcons
import app.prayerhelper.android.ui.common.icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.PhBadge
import app.prayerhelper.android.core.designsystem.PhEmptyState
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhProgressRing
import app.prayerhelper.android.core.designsystem.PhSkeleton
import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.PhTone
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.phReveal
import app.prayerhelper.android.ui.common.PhScreen
import app.prayerhelper.android.ui.common.ScreenTitle
import androidx.compose.ui.text.font.FontWeight
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.domain.JourneyDay
import app.prayerhelper.android.core.domain.JourneyMilestone
import app.prayerhelper.android.core.domain.JourneyProgress
import app.prayerhelper.android.core.domain.PrayerPoint
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

const val JOURNEY_LOADED_TAG = "journey_loaded"
const val JOURNEY_ANSWERED_BUTTON_TAG = "journey_answered"
const val JOURNEY_JOURNAL_BUTTON_TAG = "journey_journal"
const val JOURNEY_CLOSE_BUTTON_TAG = "journey_close"
const val JOURNEY_CALENDAR_TAG = "journey_calendar"
const val JOURNEY_MILESTONE_TAG = "journey_milestone"
const val JOURNEY_CARD_TAG = "journey_card"

data class JourneyState(
    val loading: Boolean = true,
    val point: PrayerPoint? = null,
    val progress: JourneyProgress? = null,
)

/** Screen map 14: the request, Day N, a gentle milestone, sessions this week, the 30-day calendar. */
@HiltViewModel
class JourneyViewModel @Inject constructor(
    private val prayerPoints: PrayerPointRepository,
    private val prayerDays: PrayerDayRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(JourneyState())
    val state: StateFlow<JourneyState> = _state.asStateFlow()
    private val lock = Mutex()

    init {
        viewModelScope.launch { prayerPoints.activePrayerPoint.collect { refresh() } }
    }

    fun refresh() {
        viewModelScope.launch {
            lock.withLock {
                val point = prayerPoints.active()
                _state.value = JourneyState(
                    loading = false,
                    point = point,
                    progress = point?.let {
                        JourneyProgress.of(it.journeyStartDay, prayerDays.currentPrayerDay(), prayerDays.records().completions)
                    },
                )
            }
        }
    }
}

@Composable
fun JourneyRoute(
    onBack: () -> Unit,
    onAnswered: () -> Unit,
    onClose: () -> Unit,
    onCreate: () -> Unit,
    onJournal: () -> Unit = {},
    viewModel: JourneyViewModel = hiltViewModel(),
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    JourneyScreen(state, onBack, onAnswered, onClose, onCreate, onJournal)
}

@Composable
fun JourneyListRoute(
    onOpenJourney: () -> Unit,
    onAdd: () -> Unit,
    viewModel: JourneyViewModel = hiltViewModel(),
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    JourneyListScreen(state, onOpenJourney, onAdd)
}

private fun weekPercent(progress: JourneyProgress): Int =
    Math.round(progress.sessionsThisWeek * 100f / JourneyProgress.SESSIONS_PER_WEEK)

/**
 * "My journey": a yellow header with the sheep on the mountain, then one compact card per prayer journey
 * (the app keeps one active request at a time). Tap a card for its details.
 */
@Composable
fun JourneyListScreen(state: JourneyState, onOpenJourney: () -> Unit, onAdd: () -> Unit) {
    val x = PrayerHelperTheme.extras
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag(AppTestTags.screen(TopLevelDestination.JOURNEY)),
    ) {
        Box(Modifier.fillMaxWidth().background(x.yellow)) {
            Column(Modifier.statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 24.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.journey_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color(0xFF171717),
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(x.navy)
                            .clickable(onClickLabel = stringResource(R.string.journey_add), onClick = onAdd)
                            .semantics { contentDescription = "" },
                        contentAlignment = Alignment.Center,
                    ) { Icon(PhIcons.Plus, contentDescription = stringResource(R.string.journey_add), tint = x.yellow, modifier = Modifier.size(26.dp)) }
                }
                Image(
                    painterResource(R.drawable.art_journey_sheep),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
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
            val point = state.point
            val progress = state.progress
            if (state.loading) {
                PhSkeleton(height = 130.dp)
                return@Column
            }
            Box(Modifier.testTag(JOURNEY_LOADED_TAG))
            if (point == null || progress == null) {
                PhEmptyState(PhIcons.Journey, stringResource(R.string.journey_none_title), stringResource(R.string.journey_none_body))
                PhButton(onClick = onAdd, Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_create_request)) }
                return@Column
            }
            val title = stringResource(point.theme.labelRes())
            val percent = weekPercent(progress)
            PhCard(Modifier.fillMaxWidth().phReveal(0).testTag(JOURNEY_CARD_TAG), onClick = onOpenJourney) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 22.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        point.theme.icon(), contentDescription = null,
                        tint = if (point.theme == PrayerTheme.HEALING_AND_HEALTH) x.coral else x.yellowDeep,
                        modifier = Modifier.padding(top = 6.dp).size(44.dp),
                    )
                    Column(Modifier.weight(1f).padding(start = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Icon(PhIcons.Chevron, contentDescription = stringResource(R.string.journey_open_card, title), modifier = Modifier.size(22.dp))
                        }
                        Text(
                            stringResource(R.string.journey_card_line, progress.dayNumber, progress.sessionsThisWeek, JourneyProgress.SESSIONS_PER_WEEK),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(x.track)) {
                                Box(Modifier.fillMaxWidth(percent / 100f).height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onBackground))
                            }
                            Text(
                                stringResource(R.string.journey_card_percent, percent), style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.width(52.dp).padding(start = 10.dp), textAlign = TextAlign.End,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Journey details: a dark header (setting sun, cross, Day N, the request), then this week's progress, the last
 * 30 days, Reflections, Answered and Close journey. Real records only: nothing is filled in for effect.
 */
@Composable
fun JourneyScreen(
    state: JourneyState,
    onBack: () -> Unit,
    onAnswered: () -> Unit,
    onClose: () -> Unit,
    onCreate: () -> Unit,
    onJournal: () -> Unit = {},
) {
    val x = PrayerHelperTheme.extras
    val point = state.point
    val progress = state.progress
    if (state.loading || point == null || progress == null) {
        PhScreen {
            if (state.loading) { PhSkeleton(height = 150.dp); PhSkeleton(height = 220.dp) } else {
                Box(Modifier.testTag(JOURNEY_LOADED_TAG))
                PhEmptyState(PhIcons.Journey, stringResource(R.string.journey_none_title), stringResource(R.string.journey_none_body))
                PhButton(onClick = onCreate, Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_create_request)) }
                PhSecondaryButton(onClick = onJournal, Modifier.fillMaxWidth().testTag(JOURNEY_JOURNAL_BUTTON_TAG)) { Text(stringResource(R.string.journey_reflections)) }
            }
        }
        return
    }
    StatusBarIcons(lightIcons = true)
    val onNavy = Color(0xFFFFFDF8)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BoxWithConstraints(Modifier.fillMaxWidth().background(x.navy)) {
            val artW = maxWidth * 0.67f
            val artH = artW * (889f / 1100f)
            Column(Modifier.statusBarsPadding().fillMaxWidth().padding(bottom = 56.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(PhIcons.ArrowBack, contentDescription = stringResource(R.string.action_back_desc), tint = onNavy) }
                    Spacer(Modifier.weight(1f))
                    Icon(PhIcons.More, contentDescription = stringResource(R.string.journey_more), tint = onNavy, modifier = Modifier.padding(12.dp).size(24.dp))
                }
                Box(Modifier.fillMaxWidth().height(artH)) {
                    Image(
                        painterResource(R.drawable.art_cross), contentDescription = null, contentScale = ContentScale.FillWidth,
                        modifier = Modifier.align(Alignment.TopEnd).width(artW),
                    )
                    Text(
                        stringResource(R.string.journey_day, progress.dayNumber),
                        style = MaterialTheme.typography.headlineLarge, color = onNavy,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 6.dp).semantics { heading() },
                    )
                }
                Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(point.theme.icon(), contentDescription = null, tint = x.coral, modifier = Modifier.size(22.dp))
                        Text(stringResource(point.theme.labelRes()), style = MaterialTheme.typography.titleSmall, color = Color(0xFF171717), modifier = Modifier.padding(start = 8.dp))
                    }
                    Text(point.text, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Light), color = onNavy)
                    Box(Modifier.width(72.dp).height(1.5.dp).background(onNavy.copy(alpha = 0.45f)))
                }
            }
        }
        Column(
            Modifier.offset(y = (-32).dp).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.testTag(JOURNEY_LOADED_TAG))
            val weekText = stringResource(R.string.journey_this_week, progress.sessionsThisWeek, JourneyProgress.SESSIONS_PER_WEEK)
            Row(Modifier.fillMaxWidth().phReveal(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                PhProgressRing(
                    progress = progress.sessionsThisWeek / JourneyProgress.SESSIONS_PER_WEEK.toFloat(),
                    size = 108.dp, stroke = 9.dp, description = weekText,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.journey_week_value, progress.sessionsThisWeek, JourneyProgress.SESSIONS_PER_WEEK), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.journey_week_label), style = MaterialTheme.typography.bodySmall)
                    }
                }
                DotCalendar(progress.calendar, Modifier.weight(1f))
            }
            progress.milestone?.let { milestone ->
                PhCard(
                    Modifier.fillMaxWidth().phReveal(1).testTag(JOURNEY_MILESTONE_TAG),
                    containerColor = x.yellowTint,
                ) {
                    Text(stringResource(milestone.messageRes()), Modifier.padding(20.dp), style = MaterialTheme.typography.bodyLarge, color = x.accentText)
                }
            }
            PhCard(Modifier.fillMaxWidth().phReveal(2).testTag(JOURNEY_JOURNAL_BUTTON_TAG), onClick = onJournal) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(PhIcons.Book, contentDescription = null, modifier = Modifier.size(30.dp))
                    Text(stringResource(R.string.journey_reflections), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(start = 18.dp))
                    Icon(PhIcons.Chevron, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            PhButton(onClick = onAnswered, Modifier.fillMaxWidth().height(64.dp).phReveal(3).testTag(JOURNEY_ANSWERED_BUTTON_TAG)) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFF171717)), contentAlignment = Alignment.Center) {
                    Icon(PhIcons.Check, contentDescription = null, tint = x.yellow, modifier = Modifier.size(20.dp))
                }
                Text(stringResource(R.string.journey_answered_short), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp))
            }
            PhTextButton(onClick = onClose, Modifier.fillMaxWidth().phReveal(4).testTag(JOURNEY_CLOSE_BUTTON_TAG)) {
                Text(stringResource(R.string.journey_close_short), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

/**
 * The last 30 days, one dot each: yellow where you prayed (deeper when all three sessions were), grey where you
 * did not (nothing to catch up on). Each dot has its own description for TalkBack.
 */
@Composable
private fun DotCalendar(days: List<JourneyDay>, modifier: Modifier = Modifier) {
    val x = PrayerHelperTheme.extras
    // Thirty places in all: the days before this journey began are faint and are not part of any record.
    val slots = 30 - days.size
    Column(modifier.testTag(JOURNEY_CALENDAR_TAG), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        List(30) { index -> if (index < slots) null else days[index - slots] }.chunked(10).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { day ->
                    if (day == null) {
                        Box(Modifier.size(13.dp).clip(CircleShape).background(x.dotGrey.copy(alpha = 0.3f)))
                        return@forEach
                    }
                    val label = pluralStringResource(R.plurals.journey_day_sessions, day.sessionCount, day.day.format(DATE), day.sessionCount)
                    val color = when (day.sessionCount) {
                        0 -> x.dotGrey
                        3 -> x.yellowDeep
                        else -> x.yellow
                    }
                    Box(Modifier.size(13.dp).clip(CircleShape).background(color).semantics { contentDescription = label })
                }
            }
        }
    }
}

private fun JourneyMilestone.messageRes() = when (this) {
    JourneyMilestone.WEEK -> R.string.milestone_week
    JourneyMilestone.MONTH -> R.string.milestone_month
    JourneyMilestone.SIXTY -> R.string.milestone_sixty
    JourneyMilestone.HUNDRED -> R.string.milestone_hundred
}

internal val DATE: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
