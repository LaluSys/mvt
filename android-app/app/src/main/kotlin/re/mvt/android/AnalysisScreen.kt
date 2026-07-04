package re.mvt.android

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Shows scan progress, then the alerts/timeline once the run finishes -
 * covers both the "Run" and "Results" steps from the port plan in one
 * screen since there is nothing meaningful to show in between. */
@Composable
fun AnalysisScreen(type: AnalysisType, viewModel: AppViewModel, onBack: () -> Unit) {
    val state by viewModel.runState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(type.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val current = state) {
                is RunState.Idle -> Text(
                    "Nothing running yet.",
                    modifier = Modifier.align(Alignment.Center),
                )
                is RunState.Running -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Text("Analysing...", modifier = Modifier.padding(top = 16.dp))
                }
                is RunState.Done -> ResultsList(current.result)
            }
        }
    }
}

@Composable
private fun ResultsList(result: BridgeResult) {
    if (!result.ok) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("Analysis failed", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            Text(result.error ?: "Unknown error", modifier = Modifier.padding(top = 8.dp))
        }
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Alerts", style = MaterialTheme.typography.titleMedium)
                Text(
                    result.alert_counts.entries.joinToString("  ") { (level, count) -> "$level: $count" },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            HorizontalDivider()
        }
        items(result.alerts) { alert ->
            Column(modifier = Modifier.padding(16.dp)) {
                Text(alert.level, color = colorForLevel(alert.level), style = MaterialTheme.typography.labelMedium)
                Text(alert.message, style = MaterialTheme.typography.bodyMedium)
                alert.event_time?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            HorizontalDivider()
        }
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Timeline (${result.timeline.size} events)", style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider()
        }
        items(result.timeline) { entry ->
            Column(modifier = Modifier.padding(16.dp)) {
                Text(entry.timestamp ?: "", style = MaterialTheme.typography.labelSmall)
                Text(entry.data ?: entry.event ?: "", style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider()
        }
    }
}

private fun colorForLevel(level: String): Color = when (level) {
    "CRITICAL" -> Color(0xFFD32F2F)
    "HIGH" -> Color(0xFFF57C00)
    "MEDIUM" -> Color(0xFFFBC02D)
    "LOW" -> Color(0xFF388E3C)
    else -> Color.Gray
}
