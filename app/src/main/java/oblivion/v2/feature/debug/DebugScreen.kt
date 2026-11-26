package oblivion.v2.feature.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import oblivion.v2.R
import oblivion.v2.core.debug.DebugMode
import oblivion.v2.core.log.OLog
import oblivion.v2.ui.format.formatDateTime

/**
 * "Test & Protokoll" (debug builds only): the test-mode switch, the current state
 * of every trigger, an explanation of the log and the log itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugScreen(
    onBack: () -> Unit,
    vm: DebugViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    var dryRun by remember { mutableStateOf(DebugMode.isDryRun(ctx)) }
    var refreshKey by remember { mutableIntStateOf(0) }

    // Re-read everything whenever [refreshKey] changes.
    val state = remember(refreshKey) { vm.snapshot() }
    val logLines = remember(refreshKey) { loadLogLines() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.debug_title)) },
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
            if (!DebugMode.available) {
                Text(text = stringResource(R.string.debug_only_debug))
            } else {
                DryRunCard(
                    dryRun = dryRun,
                    onChange = {
                        dryRun = it
                        DebugMode.setDryRun(ctx, it)
                        refreshKey++
                    },
                )
                StateCard(state = state, dryRun = dryRun)
                LegendCard()
                LogCard(
                    lines = logLines,
                    onRefresh = { refreshKey++ },
                    onClear = {
                        OLog.clearFile()
                        refreshKey++
                    },
                )
            }
        }
    }
}

@Composable
private fun DryRunCard(dryRun: Boolean, onChange: (Boolean) -> Unit) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.debug_dry_run_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = dryRun, onCheckedChange = onChange)
            }
            Text(
                text = stringResource(R.string.debug_dry_run_desc),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun StateCard(state: DebugState, dryRun: Boolean) {
    val on = stringResource(R.string.dash_status_on)
    val off = stringResource(R.string.dash_status_off)
    val yes = stringResource(R.string.debug_yes)
    val no = stringResource(R.string.debug_no)

    val guardParts = buildList {
        if (state.guard.anythingActive) {
            if (state.guard.pin.active) add(stringResource(R.string.dash_guard_pin))
            if (state.guard.password.active) add(stringResource(R.string.dash_guard_password))
        }
    }
    val deadmanValue = if (state.deadman.isReady()) {
        stringResource(R.string.debug_status_deadman_on, formatDateTime(state.deadman.deadlineMs))
    } else off
    val scheduledValue = if (state.scheduled.isPlanned) {
        stringResource(R.string.debug_status_scheduled_on, formatDateTime(state.scheduled.wipeAtMs))
    } else off

    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.debug_status_title),
                style = MaterialTheme.typography.titleMedium,
            )
            StateRow(stringResource(R.string.debug_status_admin), if (state.adminActive) on else off)
            StateRow(
                stringResource(R.string.debug_status_guard),
                if (guardParts.isEmpty()) off else guardParts.joinToString(", "),
            )
            StateRow(stringResource(R.string.debug_status_deadman), deadmanValue)
            StateRow(stringResource(R.string.debug_status_scheduled), scheduledValue)
            StateRow(stringResource(R.string.debug_status_battery), if (state.batteryExempt) yes else no)
            StateRow(stringResource(R.string.debug_status_testmode), if (dryRun) on else off)
        }
    }
}

@Composable
private fun StateRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1.4f),
        )
    }
}

@Composable
private fun LegendCard() {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.debug_legend_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.debug_legend_body),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun LogCard(lines: List<String>, onRefresh: () -> Unit, onClear: () -> Unit) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.debug_log_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.debug_log_desc),
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRefresh) { Text(stringResource(R.string.debug_log_refresh)) }
                TextButton(onClick = onClear) { Text(stringResource(R.string.debug_log_clear)) }
            }
            if (lines.isEmpty()) {
                Text(
                    text = stringResource(R.string.debug_log_empty),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lines.forEach { LogEntry(it) }
                }
            }
        }
    }
}

/**
 * One log line, shown on two rows: a small grey "time · area" and below it the
 * highlighted "what" followed by the details. Lines have the shape written by [OLog]:
 * `time | area | what | details`.
 */
@Composable
private fun LogEntry(line: String) {
    val parts = line.split(" | ", limit = 4).map { it.trim() }
    if (parts.size < 3) {
        Text(text = line, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        return
    }
    val (time, area, what) = parts
    val details = parts.getOrElse(3) { "" }
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val highlight = whatColor(what, details)

    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = grey, fontSize = 10.sp)) { append("$time · $area\n") }
            withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Bold, fontSize = 12.sp)) { append(what) }
            if (details.isNotEmpty()) withStyle(SpanStyle(fontSize = 12.sp)) { append("  $details") }
        },
        lineHeight = 15.sp,
    )
}

@Composable
private fun whatColor(what: String, details: String): Color = when {
    what == "FEHLER" || what == "FEHLGESCHLAGEN" -> MaterialTheme.colorScheme.error
    what == "ENTSCHEIDUNG" && details.startsWith("LÖSCHEN") -> MaterialTheme.colorScheme.error
    what in setOf("WARNUNG", "NICHT AUSGEFÜHRT", "TESTMODUS") -> Color(0xFFE0A100)
    what in setOf("ANGEFORDERT", "AUSFÜHRUNG", "AUSGEFÜHRT") -> MaterialTheme.colorScheme.error
    what == "AUSGELÖST" -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurface
}

/** Newest line first, capped so the screen stays responsive. */
private fun loadLogLines(): List<String> =
    OLog.readFile().lines().filter { it.isNotBlank() }.asReversed().take(MAX_LINES)

private const val MAX_LINES = 200
