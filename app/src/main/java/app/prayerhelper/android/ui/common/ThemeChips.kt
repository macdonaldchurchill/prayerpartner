package app.prayerhelper.android.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.domain.PrayerTheme

/** Theme choice for a prayer request (decision D8). A chosen chip turns soft blue and a check slides in. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeChips(selected: PrayerTheme?, onSelect: (PrayerTheme) -> Unit, modifier: Modifier = Modifier) {
    val x = PrayerHelperTheme.extras
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PrayerTheme.entries.forEach { theme ->
            val isSelected = theme == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(theme) },
                label = { Text(stringResource(theme.labelRes())) },
                leadingIcon = {
                    AnimatedVisibility(isSelected, enter = expandHorizontally(), exit = shrinkHorizontally()) {
                        Icon(PhIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                },
                shape = androidx.compose.foundation.shape.CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = x.blueTint,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = x.silver,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                    borderWidth = 1.dp,
                    selectedBorderWidth = 1.dp,
                ),
                modifier = Modifier.testTag("theme_${theme.name}"),
            )
        }
    }
}
