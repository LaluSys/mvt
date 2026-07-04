package re.mvt.android

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onOpenSettings: () -> Unit,
    onAnalysisStarted: (AnalysisType) -> Unit,
) {
    // One launcher per picker kind; the type currently being picked for is
    // tracked so the correct AnalysisType.commandName is threaded into
    // startAnalysis once a Uri comes back.
    var pendingType by remember { mutableStateOf<AnalysisType?>(null) }

    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        val type = pendingType
        if (uri != null && type != null) {
            viewModel.startAnalysis(type, uri, pickedName = "input")
            onAnalysisStarted(type)
        }
        pendingType = null
    }

    val documentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val type = pendingType
        if (uri != null && type != null) {
            // Just used as the staged file's on-disk name; SAF Uris don't
            // guarantee a path-like lastPathSegment, but any non-empty
            // name is fine here since app_bridge only cares about content.
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "input"
            viewModel.startAnalysis(type, uri, pickedName = name)
            onAnalysisStarted(type)
        }
        pendingType = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MVT") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(AnalysisType.entries) { type ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(),
                    onClick = {
                        pendingType = type
                        when (type.pickerKind) {
                            PickerKind.TREE -> treeLauncher.launch(null)
                            PickerKind.DOCUMENT -> documentLauncher.launch(arrayOf(type.documentMimeType))
                        }
                    },
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(type.title, style = MaterialTheme.typography.titleMedium)
                        Text(type.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
