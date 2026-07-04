package re.mvt.android

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by AppSettings.flow(context).collectAsState(initial = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        val current = settings ?: return@Scaffold
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            Text("Device timezone", style = MaterialTheme.typography.titleSmall)
            Text(
                "IANA name (e.g. Europe/Paris), used to localise event timestamps. Leave blank for UTC.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = current.timezone.orEmpty(),
                onValueChange = { value -> scope.launch { AppSettings.setTimezone(context, value) } },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                singleLine = true,
                placeholder = { Text("UTC") },
            )

            Text("Android backup password", style = MaterialTheme.typography.titleSmall)
            Text(
                "Used to decrypt an encrypted ADB backup or AndroidQF-collected backup, if any.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = current.backupPassword.orEmpty(),
                onValueChange = { value -> scope.launch { AppSettings.setBackupPassword(context, value) } },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("VirusTotal lookups", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Off by default: enabling this sends file hashes to VirusTotal's API.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = current.virusTotalEnabled,
                    onCheckedChange = { enabled -> scope.launch { AppSettings.setVirusTotalEnabled(context, enabled) } },
                )
            }
            if (current.virusTotalEnabled) {
                OutlinedTextField(
                    value = current.virusTotalApiKey.orEmpty(),
                    onValueChange = { value -> scope.launch { AppSettings.setVirusTotalApiKey(context, value) } },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                    singleLine = true,
                    label = { Text("VirusTotal API key") },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Indicator auto-update", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Off by default: enabling this checks GitHub for updated STIX2 indicator files.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = current.indicatorUpdateEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch { AppSettings.setIndicatorUpdateEnabled(context, enabled) }
                    },
                )
            }
        }
    }
}
