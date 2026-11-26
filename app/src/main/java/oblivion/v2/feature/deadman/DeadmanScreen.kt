package oblivion.v2.feature.deadman

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import oblivion.v2.R
import oblivion.v2.ui.format.formatDateTime
import oblivion.v2.ui.format.formatDuration

/**
 * Inactivity Wipe. Workflow: (1) enter the time, (2) press "activate" and
 * confirm. Nothing is applied while typing; the countdown only starts with the
 * confirmed button press (see [DeadmanViewModel.activate]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeadmanScreen(
    onBack: () -> Unit,
    vm: DeadmanViewModel = hiltViewModel(),
) {
    val config by vm.config.collectAsStateWithLifecycle()
    val adminActive = vm.isAdminActive()

    // What the user is typing. Not applied to anything until confirmed.
    val initial = remember { vm.initialDraft(config) }
    var unit by remember { mutableStateOf(initial.first) }
    var valueText by remember { mutableStateOf(initial.second.toString()) }
    var showConfirm by remember { mutableStateOf(false) }

    val draftMillis = vm.intervalMillis(unit, valueText.toLongOrNull())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.deadman_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!adminActive) AdminRequiredCard()

            IntervalCard(
                unit = unit,
                valueText = valueText,
                draftMillis = draftMillis,
                onUnitChange = { newUnit ->
                    unit = newUnit
                    valueText = vm.valueFor(newUnit, config).toString()
                },
                onValueChange = { valueText = it },
            )

            ActionCard(
                enabled = config.enabled,
                canActivate = adminActive && draftMillis != null,
                intervalChanged = draftMillis != null && draftMillis != config.intervalMs,
                onActivate = { showConfirm = true },
                onDeactivate = vm::deactivate,
            )

            StatusCard(
                enabled = config.enabled,
                lastUnlockMs = config.lastUnlockMs,
                deadlineMs = config.deadlineMs,
                remainingMs = config.remainingMs(),
            )

            RulesCard()
        }
    }

    if (showConfirm && draftMillis != null) {
        val deadline = formatDateTime(System.currentTimeMillis() + draftMillis)
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(stringResource(R.string.deadman_confirm_title)) },
            text = { Text(stringResource(R.string.deadman_confirm_body, deadline)) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    vm.activate(draftMillis)
                }) { Text(stringResource(R.string.deadman_confirm_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun AdminRequiredCard() {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.deadman_admin_required),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.deadman_admin_required_desc),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun IntervalCard(
    unit: IntervalUnit,
    valueText: String,
    draftMillis: Long?,
    onUnitChange: (IntervalUnit) -> Unit,
    onValueChange: (String) -> Unit,
) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.deadman_interval_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.deadman_interval_desc),
                style = MaterialTheme.typography.bodySmall,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = unit == IntervalUnit.HOURS,
                    onClick = { onUnitChange(IntervalUnit.HOURS) },
                    label = { Text(text = stringResource(R.string.deadman_unit_hours)) },
                )
                FilterChip(
                    selected = unit == IntervalUnit.DAYS,
                    onClick = { onUnitChange(IntervalUnit.DAYS) },
                    label = { Text(text = stringResource(R.string.deadman_unit_days)) },
                )
            }
            OutlinedTextField(
                value = valueText,
                onValueChange = { onValueChange(it.filter(Char::isDigit).take(5)) },
                label = {
                    Text(
                        text = stringResource(
                            if (unit == IntervalUnit.HOURS) R.string.deadman_value_hours_label
                            else R.string.deadman_value_days_label,
                        ),
                    )
                },
                isError = draftMillis == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (draftMillis == null) {
                Text(
                    text = stringResource(R.string.deadman_invalid),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.deadman_preview,
                        formatDateTime(System.currentTimeMillis() + draftMillis),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ActionCard(
    enabled: Boolean,
    canActivate: Boolean,
    intervalChanged: Boolean,
    onActivate: () -> Unit,
    onDeactivate: () -> Unit,
) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.deadman_master_desc),
                style = MaterialTheme.typography.bodySmall,
            )
            if (!enabled) {
                Button(
                    onClick = onActivate,
                    enabled = canActivate,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.deadman_activate))
                }
            } else {
                OutlinedButton(
                    onClick = onActivate,
                    enabled = canActivate && intervalChanged,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.deadman_apply))
                }
                OutlinedButton(
                    onClick = onDeactivate,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.deadman_deactivate))
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    enabled: Boolean,
    lastUnlockMs: Long,
    deadlineMs: Long,
    remainingMs: Long,
) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.deadman_status_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (!enabled) {
                Text(
                    text = stringResource(R.string.deadman_status_disabled),
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                Text(
                    text = stringResource(R.string.deadman_status_last_unlock, formatDateTime(lastUnlockMs)),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = stringResource(R.string.deadman_status_deadline, formatDateTime(deadlineMs)),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = if (remainingMs <= 0) stringResource(R.string.deadman_status_expired)
                    else stringResource(R.string.deadman_status_remaining, formatDuration(remainingMs)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun RulesCard() {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.deadman_rules_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Divider()
            Text(
                text = stringResource(R.string.deadman_rules_body),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
