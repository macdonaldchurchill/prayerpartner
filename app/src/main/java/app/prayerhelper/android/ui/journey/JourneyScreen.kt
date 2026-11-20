package app.prayerhelper.android.ui.journey

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
    onAnswered: () -> Unit,
    onClose: () -> Unit,
    onCreate: () -> Unit,
    onJournal: () -> Unit = {},
    viewModel: JourneyViewModel = hiltViewModel(),
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    JourneyScreen(state, onAnswered, onClose, onCreate, onJournal)
}

@Composable
fun JourneyScreen(state: JourneyState, onAnswered: () -> Unit, onClose: () -> Unit, onCreate: () -> Unit, onJournal: () -> Unit = {}) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
            .testTag(AppTestTags.screen(TopLevelDestination.JOURNEY)),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            stringResource(R.string.journey_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        val point = state.point
        val progress = state.progress
        if (state.loading) return@Column
        Box(Modifier.testTag(JOURNEY_LOADED_TAG))
        OutlinedButton(onClick = onJournal, Modifier.fillMaxWidth().testTag(JOURNEY_JOURNAL_BUTTON_TAG)) { Text(stringResource(R.string.journal_button)) }
        if (point == null || progress == null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.journey_none_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.journey_none_body), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onCreate, Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_create_request)) }
                }
            }
            return@Column
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("“${point.text}”", style = MaterialTheme.typography.titleMedium)
                Text(stringResource(point.theme.labelRes()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.journey_day, progress.dayNumber),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    stringResource(R.string.journey_started, point.journeyStartDay.format(DATE)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        progress.milestone?.let { milestone ->
            Card(Modifier.fillMaxWidth().testTag(JOURNEY_MILESTONE_TAG)) {
                Text(stringResource(milestone.messageRes()), Modifier.padding(20.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.journey_this_week, progress.sessionsThisWeek, JourneyProgress.SESSIONS_PER_WEEK),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(R.string.journey_calendar_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                DotCalendar(progress.calendar)
                Text(stringResource(R.string.journey_calendar_legend), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Button(onClick = onAnswered, Modifier.fillMaxWidth().testTag(JOURNEY_ANSWERED_BUTTON_TAG)) {
            Text(stringResource(R.string.journey_answered_button))
        }
        OutlinedButton(onClick = onClose, Modifier.fillMaxWidth().testTag(JOURNEY_CLOSE_BUTTON_TAG)) {
            Text(stringResource(R.string.journey_close_button))
        }
    }
}

/** One dot per day; the fill shows how many of the day's three sessions were prayed, with no scores or streaks. */
@Composable
private fun DotCalendar(days: List<JourneyDay>) {
    FlowRow(
        Modifier.fillMaxWidth().testTag(JOURNEY_CALENDAR_TAG),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        days.forEach { day ->
            val label = pluralStringResource(R.plurals.journey_day_sessions, day.sessionCount, day.day.format(DATE), day.sessionCount)
            val color = when (day.sessionCount) {
                0 -> MaterialTheme.colorScheme.surfaceVariant
                1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.primary
            }
            Box(
                Modifier.size(20.dp).clip(CircleShape).background(color).semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {}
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
