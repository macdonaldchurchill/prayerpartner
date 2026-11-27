package app.prayerhelper.android.ui.settings

import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.PhCard
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import app.prayerhelper.android.core.designsystem.LocalReducedMotion
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhMotion
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.phTween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import java.time.LocalTime

/** A titled card, the building block of the Settings screen. */
@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    PhCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

/**
 * A switch with its label, as one control: TalkBack reads the label and the state together, and
 * the whole row (at least 48dp tall) can be tapped.
 */
@Composable
fun SettingSwitchRow(label: String, checked: Boolean, tag: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 18.dp).size(30.dp))
        Text(label, style = if (icon != null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            // A check in the thumb says "on" without relying on colour alone.
            thumbContent = if (checked) {
                { Icon(PhIcons.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
            } else null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.surface,
                checkedIconColor = MaterialTheme.colorScheme.onPrimary,
                checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = PrayerHelperTheme.extras.switchOff,
                uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

/** A time picker in a dialog. [error] is shown when the chosen time was refused. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(title: String, initial: LocalTime, error: String?, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = android.text.format.DateFormat.is24HourFormat(context),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                TimePicker(state = state)
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { PhTextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) { Text(stringResource(R.string.action_ok)) } },
        dismissButton = { PhTextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/**
 * One choice in a short list, as a whole tappable row. The chosen row gets a soft blue fill and a blue border
 * that fade in; a radio mark says "chosen" without relying on colour.
 */
@Composable
fun SelectableRow(label: String, selected: Boolean, tag: String, onSelect: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val x = PrayerHelperTheme.extras
    val container by animateColorAsState(if (selected) x.yellowTint else MaterialTheme.colorScheme.surface, phTween(PhMotion.Standard, reduced = reduced), label = "row")
    val border by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else x.hairline, phTween(PhMotion.Standard, reduced = reduced), label = "rowBorder")
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, onClick = onSelect, role = Role.RadioButton).testTag(tag),
    ) {
        Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = null, colors = androidx.compose.material3.RadioButtonDefaults.colors(selectedColor = x.accentText))
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
        }
    }
}

/** One row of the main Settings card: an icon, a label and something on the right (a value, an arrow). The whole row is tappable. */
@Composable
fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String,
    trailing: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 72.dp)
            .clickable(onClick = onClick, role = Role.Button).testTag(tag).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(30.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(start = 18.dp))
        trailing()
    }
}

