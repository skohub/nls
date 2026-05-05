package dev.nls.watch.ui.preferences

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Switch
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.ToggleChip

@Composable
fun PreferencesScreen(
    viewModel: PreferencesViewModel = viewModel(),
) {
    val ttlHours by viewModel.ttlHours.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val blockedPackages by viewModel.blockedPackages.collectAsStateWithLifecycle()
    val listState = rememberScalingLazyListState()

    val ttlOptions = listOf(1, 3, 6, 12, 24, 48)

    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Text(
                    text = "Keep notifications for",
                    style = MaterialTheme.typography.caption1,
                    color = MaterialTheme.colors.onSurfaceVariant,
                )
            }
            items(ttlOptions) { hours ->
                val selected = hours == ttlHours
                Chip(
                    onClick = { viewModel.setTtlHours(hours) },
                    label = { Text(formatTtlLabel(hours)) },
                    colors = if (selected) ChipDefaults.primaryChipColors()
                    else ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Text(
                    text = "Watched apps",
                    style = MaterialTheme.typography.caption1,
                    color = MaterialTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (apps.isEmpty()) {
                item {
                    Text(
                        text = "Apps will appear as notifications arrive",
                        style = MaterialTheme.typography.body2,
                    )
                }
            }
            items(apps, key = { it.packageName }) { app ->
                val isBlocked = app.packageName in blockedPackages
                ToggleChip(
                    checked = !isBlocked,
                    onCheckedChange = { viewModel.toggleAppBlocked(app.packageName) },
                    label = { Text(app.appLabel) },
                    toggleControl = {
                        Switch(checked = !isBlocked)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun formatTtlLabel(hours: Int): String = when {
    hours < 24 -> "${hours}h"
    else -> "${hours / 24}d"
}
