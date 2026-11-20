package app.prayerhelper.android.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.domain.PrayerDaySummary
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.common.display
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class HubState(
    val loading: Boolean = true,
    val hasRequest: Boolean = false,
    val summary: PrayerDaySummary? = null,
    val schedule: PrayerSchedule = PrayerSchedule(),
)

/** Screen map 6: today's sessions, resume, and start any open session. */
@HiltViewModel
class PrayerHubViewModel @Inject constructor(
    private val prayerPoints: PrayerPointRepository,
    private val prayerDays: PrayerDayRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HubState())
    val state: StateFlow<HubState> = _state.asStateFlow()
    private val lock = Mutex()

    init {
        viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(60_000)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            lock.withLock {
                _state.value = HubState(
                    loading = false,
                    hasRequest = prayerPoints.active() != null,
                    summary = prayerDays.summaryNow(),
                    schedule = prayerDays.currentSchedule(),
                )
            }
        }
    }
}

@Composable
fun PrayerHubRoute(onOpenSession: (SessionType) -> Unit, viewModel: PrayerHubViewModel = hiltViewModel()) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    PrayerHubScreen(state, onOpenSession)
}

@Composable
fun PrayerHubScreen(state: HubState, onOpenSession: (SessionType) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
            .testTag(AppTestTags.screen(TopLevelDestination.PRAYER)),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            stringResource(R.string.hub_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        val summary = state.summary
        if (state.loading || summary == null) return@Column
        if (!state.hasRequest) {
            Card(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.hub_no_request), Modifier.padding(20.dp), style = MaterialTheme.typography.bodyLarge)
            }
            return@Column
        }
        SessionType.entries.forEach { type ->
            val status = summary.sessionStatuses.getValue(type)
            Card(Modifier.fillMaxWidth().testTag("hub_${type.name}")) {
                Row(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(type.labelRes()), style = MaterialTheme.typography.titleMedium)
                        Text(
                            when (status) {
                                SessionStatus.UPCOMING -> stringResource(R.string.hub_opens_at, state.schedule.openingTime(type).display())
                                SessionStatus.COMPLETED -> stringResource(R.string.hub_completed)
                                SessionStatus.MISSED -> stringResource(R.string.hub_not_prayed)
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    when (status) {
                        SessionStatus.OPEN -> Button(onClick = { onOpenSession(type) }, Modifier.testTag("hub_start_${type.name}")) {
                            Text(stringResource(R.string.hub_begin))
                        }
                        SessionStatus.IN_PROGRESS -> Button(onClick = { onOpenSession(type) }, Modifier.testTag("hub_start_${type.name}")) {
                            Text(stringResource(R.string.hub_resume))
                        }
                        SessionStatus.COMPLETED -> OutlinedButton(onClick = { onOpenSession(type) }, Modifier.testTag("hub_start_${type.name}")) {
                            Text(stringResource(R.string.hub_pray_again))
                        }
                        else -> Unit
                    }
                }
            }
        }
        Text(stringResource(R.string.hub_pray_again_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
