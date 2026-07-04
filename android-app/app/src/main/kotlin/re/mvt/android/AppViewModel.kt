package re.mvt.android

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface RunState {
    data object Idle : RunState
    data object Running : RunState
    data class Done(val result: BridgeResult) : RunState
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val _runState = MutableStateFlow<RunState>(RunState.Idle)
    val runState: StateFlow<RunState> = _runState

    private var currentStagedRun: FileStaging.StagedRun? = null

    /** [pickedUri] is a tree Uri for [AnalysisType.pickerKind] == TREE, a document Uri otherwise. */
    fun startAnalysis(type: AnalysisType, pickedUri: Uri, pickedName: String) {
        _runState.value = RunState.Running
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val staged = when (type.pickerKind) {
                    PickerKind.TREE -> FileStaging.stageTree(context, pickedUri)
                    PickerKind.DOCUMENT -> FileStaging.stageDocument(context, pickedUri, pickedName)
                }
                currentStagedRun = staged
                val settings = AppSettings.flow(context).first()

                val result = when (type) {
                    AnalysisType.ANDROIDQF -> PythonBridge.runCheckAndroidqf(
                        targetPath = staged.inputPath.absolutePath,
                        resultsPath = staged.resultsDir.absolutePath,
                        timezone = settings.timezone,
                        backupPassword = settings.backupPassword,
                    )
                    AnalysisType.BUGREPORT -> PythonBridge.runCheckBugreport(
                        targetPath = staged.inputPath.absolutePath,
                        resultsPath = staged.resultsDir.absolutePath,
                    )
                    AnalysisType.BACKUP -> PythonBridge.runCheckBackup(
                        targetPath = staged.inputPath.absolutePath,
                        resultsPath = staged.resultsDir.absolutePath,
                        backupPassword = settings.backupPassword,
                    )
                    AnalysisType.INTRUSION_LOGS -> PythonBridge.runCheckIntrusionLogs(
                        targetPath = staged.inputPath.absolutePath,
                        resultsPath = staged.resultsDir.absolutePath,
                        timezone = settings.timezone,
                    )
                }
                _runState.value = RunState.Done(result)
            } catch (exc: Exception) {
                _runState.value = RunState.Done(
                    BridgeResult(ok = false, error = exc.message ?: "Unknown error"),
                )
            } finally {
                // Only the staged *input* is deleted here; the results
                // directory is kept around for the Results screen to
                // display/export (see FileStaging.StagedRun.cleanup).
                currentStagedRun?.cleanup()
            }
        }
    }

    fun reset() {
        _runState.value = RunState.Idle
    }
}
