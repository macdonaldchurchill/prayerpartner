package app.prayerhelper.android.ui.settings

import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.PhSecondaryButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.BuildConfig
import app.prayerhelper.android.R
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.rotate
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import androidx.compose.material3.Icon
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhRoundButton
import app.prayerhelper.android.core.designsystem.PhSegmented
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.data.settings.UserSettings
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.SessionTimerSettings
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.ui.common.display
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.EntryPointAccessors
import java.time.Duration
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val SCHEDULE_CHANGE_TAG = "schedule_change_"
const val DAY_START_CHANGE_TAG = "day_start_change"
fun stillnessPlusTag(type: SessionType) = "stillness_plus_${type.name}"
fun stillnessMinusTag(type: SessionType) = "stillness_minus_${type.name}"
fun translationTag(t: BibleTranslation) = "settings_translation_${t.name}"
fun textSizeTag(scale: Float) = "text_size_$scale"
const val AMBIENT_SWITCH_TAG = "ambient_switch"
const val AMBIENT_VOLUME_TAG = "ambient_volume"

@Composable
private fun entry() = EntryPointAccessors.fromApplication(LocalContext.current.applicationContext, DataEntryPoint::class.java)

/** Reminder times for the three sessions, and (under Advanced) when the prayer day starts. */
@Composable
fun ScheduleCard() {
    val data = entry()
    val scope = rememberCoroutineScope()
    var schedule by remember { mutableStateOf(PrayerSchedule()) }
    LaunchedEffect(Unit) { schedule = data.prayerDays().currentSchedule() }
    var editing by remember { mutableStateOf<SessionType?>(null) }
    var editingDayStart by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val clash = stringResource(R.string.settings_time_clash)

    fun apply(change: (PrayerSchedule) -> PrayerSchedule, close: () -> Unit) {
        scope.launch(Dispatchers.Main) {
            val updated = runCatching { change(schedule) }.getOrNull()
            if (updated == null) { error = clash; return@launch }
            data.prayerDays().changeSchedule(updated)
            schedule = updated; error = null; close()
        }
    }

    var expanded by remember { mutableStateOf(false) }
    PhCard(Modifier.fillMaxWidth()) {
        Column {
            SettingsRow(PhIcons.Calendar, stringResource(R.string.settings_prayer_times), onClick = { expanded = !expanded }, tag = "settings_prayer_times") {
                Icon(PhIcons.Chevron, contentDescription = null, modifier = Modifier.size(22.dp).rotate(if (expanded) 90f else 0f))
            }
            androidx.compose.animation.AnimatedVisibility(expanded) {
                Column(Modifier.padding(start = 68.dp, end = 12.dp, bottom = 12.dp)) {
                    SessionType.entries.forEach { type ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.settings_session_time, stringResource(type.labelRes()), schedule.reminderTime(type).display(), schedule.openingTime(type).display()),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            PhTextButton(onClick = { error = null; editing = type }, Modifier.testTag(SCHEDULE_CHANGE_TAG + type.name).defaultMinSize(minHeight = 48.dp)) {
                                Text(stringResource(R.string.settings_change_time))
                            }
                        }
                    }
                    Text(stringResource(R.string.settings_schedule_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = PrayerHelperTheme.extras.hairline)
            SettingsRow(PhIcons.History, stringResource(R.string.settings_day_start_row), onClick = { error = null; editingDayStart = true }, tag = DAY_START_CHANGE_TAG) {
                Text(schedule.dayStart.display(), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    editing?.let { type ->
        TimePickerDialog(stringResource(type.labelRes()), schedule.reminderTime(type), error, onDismiss = { editing = null }) { time ->
            apply({ it.withReminder(type, time) }) { editing = null }
        }
    }
    if (editingDayStart) {
        TimePickerDialog(stringResource(R.string.settings_advanced_title), schedule.dayStart, error, onDismiss = { editingDayStart = false }) { time ->
            apply({ it.copy(dayStart = time) }) { editingDayStart = false }
        }
    }
}

/** Stillness and personal-prayer lengths (stillness 1 to 30 minutes, decision P3). */
@Composable
fun TimersCard() {
    val settings = entry().settings()
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    fun save(timers: SessionTimerSettings) = scope.launch { settings.setTimers(timers) }
    SettingsSection(stringResource(R.string.settings_timers_title)) {
        if (current.shortTimersForTesting) return@SettingsSection
        SessionType.entries.forEach { type ->
            val still = current.timers.stillnessFor(type).toMinutes().toInt()
            val personal = current.timers.personalPrayerFor(type).toMinutes().toInt()
            Stepper(
                label = stringResource(R.string.settings_stillness_row, stringResource(type.labelRes()), still),
                minusTag = stillnessMinusTag(type), plusTag = stillnessPlusTag(type),
                canMinus = still > 1, canPlus = still < 30,
                onMinus = { save(current.timers.copy(stillness = current.timers.stillness + (type to Duration.ofMinutes(still - 1L)))) },
                onPlus = { save(current.timers.copy(stillness = current.timers.stillness + (type to Duration.ofMinutes(still + 1L)))) },
            )
            Stepper(
                label = stringResource(R.string.settings_personal_row, stringResource(type.labelRes()), personal),
                minusTag = "personal_minus_${type.name}", plusTag = "personal_plus_${type.name}",
                canMinus = personal > 1, canPlus = personal < 60,
                onMinus = { save(current.timers.copy(personalPrayer = current.timers.personalPrayer + (type to Duration.ofMinutes(personal - 1L)))) },
                onPlus = { save(current.timers.copy(personalPrayer = current.timers.personalPrayer + (type to Duration.ofMinutes(personal + 1L)))) },
            )
        }
        Text(stringResource(R.string.settings_timers_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Stepper(label: String, minusTag: String, plusTag: String, canMinus: Boolean, canPlus: Boolean, onMinus: () -> Unit, onPlus: () -> Unit) {
    val shorter = stringResource(R.string.settings_minus) + ": " + label
    val longer = stringResource(R.string.settings_plus) + ": " + label
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        PhRoundButton(onClick = onMinus, enabled = canMinus, modifier = Modifier.testTag(minusTag), contentDescription = shorter) {
            Icon(PhIcons.Minus, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        PhRoundButton(onClick = onPlus, enabled = canPlus, modifier = Modifier.padding(start = 8.dp).testTag(plusTag), contentDescription = longer) {
            Icon(PhIcons.Plus, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun TranslationCard() {
    val settings = entry().settings()
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    val options = listOf(BibleTranslation.WEB to R.string.translation_web, BibleTranslation.BSB to R.string.translation_bsb)
    SettingsSection(stringResource(R.string.settings_translation_title)) {
        PhSegmented(
            options = options.map { stringResource(it.second) },
            selectedIndex = options.indexOfFirst { it.first == current.translation },
            onSelect = { scope.launch { settings.setTranslation(options[it].first) } },
            tags = options.map { translationTag(it.first) },
        )
    }
}

@Composable
fun TextSizeCard() {
    val settings = entry().settings()
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    val options = listOf(
        0.9f to R.string.settings_text_small, 1.0f to R.string.settings_text_standard,
        1.2f to R.string.settings_text_large, 1.4f to R.string.settings_text_larger,
    )
    SettingsSection(stringResource(R.string.settings_text_title)) {
        PhSegmented(
            options = options.map { stringResource(it.second) },
            selectedIndex = options.indexOfFirst { it.first == current.textScale },
            onSelect = { scope.launch { settings.setTextScale(options[it].first) } },
            tags = options.map { textSizeTag(it.first) },
        )
        Text(stringResource(R.string.settings_text_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun AudioCard() {
    val settings = entry().settings()
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    var volume by remember(current.ambientVolume) { mutableStateOf(current.ambientVolume) }
    SettingsSection(stringResource(R.string.settings_audio_title)) {
        SettingSwitchRow(stringResource(R.string.settings_ambient_on), current.ambientSoundEnabled, AMBIENT_SWITCH_TAG) { scope.launch { settings.setAmbientSoundEnabled(it) } }
        if (current.ambientSoundEnabled) {
            Text(stringResource(R.string.settings_ambient_volume), style = MaterialTheme.typography.labelLarge)
            Slider(
                value = volume,
                onValueChange = { volume = it },
                onValueChangeFinished = { scope.launch { settings.setAmbientVolume(volume) } },
                colors = androidx.compose.material3.SliderDefaults.colors(inactiveTrackColor = app.prayerhelper.android.core.designsystem.PrayerHelperTheme.extras.sand),
                modifier = Modifier.testTag(AMBIENT_VOLUME_TAG),
            )
        }
        Text(stringResource(R.string.settings_audio_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Version, privacy statement and licences (including the Poppins licence text, as its licence requires). */
@Composable
fun AboutCard() {
    val context = LocalContext.current
    var showOfl by remember { mutableStateOf(false) }
    val ofl = remember(context) { runCatching { context.assets.open("licenses/Poppins-OFL.txt").bufferedReader().use { it.readText() } }.getOrDefault("") }
    SettingsSection(stringResource(R.string.about_title)) {
        Text(stringResource(R.string.version_label, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.about_licences_heading), style = MaterialTheme.typography.labelLarge, color = PrayerHelperTheme.extras.accentText)
        listOf(R.string.about_licence_poppins, R.string.about_licence_bible, R.string.about_licence_hymns, R.string.about_licence_sound, R.string.about_licence_art)
            .forEach { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
        if (ofl.isNotEmpty()) {
            PhTextButton(onClick = { showOfl = !showOfl }, Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text(stringResource(if (showOfl) R.string.about_hide_ofl else R.string.about_show_ofl))
            }
            if (showOfl) Text(ofl, style = MaterialTheme.typography.bodySmall)
        }
    }
}
