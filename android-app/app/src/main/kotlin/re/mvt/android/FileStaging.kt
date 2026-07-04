package re.mvt.android

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copies SAF-picked content (a single document or a whole tree, e.g. an
 * AndroidQF output folder or a bugreport.zip) into app-private storage.
 *
 * This exists because the vendored ``mvt`` modules use real filesystem
 * paths (`os.walk`, `zipfile.ZipFile`, `pathlib.Path`) - they were written
 * to analyse artifacts already sitting on disk, not `content://` URIs - so
 * picked/shared input has to land on disk before app_bridge.py touches it.
 * Callers must call [cleanup] on the returned [StagedRun] once analysis
 * finishes (success or failure): these are sensitive forensic artifacts and
 * should not linger in app storage longer than needed for the current run.
 */
object FileStaging {

    data class StagedRun(val inputPath: File, val resultsDir: File) {
        fun cleanup() {
            inputPath.deleteRecursively()
            // resultsDir is intentionally left in place: it holds the
            // alerts/timeline the user is about to view and may want to
            // export. The Results screen is responsible for deleting it
            // once the user is done, or the run-history feature (if added)
            // takes ownership of it.
        }
    }

    /** Stage a single picked/shared document (e.g. bugreport.zip, backup.ab, intrusion-logs.zip). */
    suspend fun stageDocument(context: Context, uri: Uri, suggestedName: String): StagedRun =
        withContext(Dispatchers.IO) {
            val runDir = newRunDir(context)
            val destFile = File(runDir, suggestedName.ifBlank { "input" })
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Unable to open picked file")
            StagedRun(inputPath = destFile, resultsDir = newResultsDir(context))
        }

    /** Stage a whole picked directory tree (e.g. an AndroidQF output folder). */
    suspend fun stageTree(context: Context, treeUri: Uri): StagedRun = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: error("Unable to open picked folder")
        val runDir = newRunDir(context)
        val destRoot = File(runDir, "input").apply { mkdirs() }
        copyTreeRecursively(context, root, destRoot)
        StagedRun(inputPath = destRoot, resultsDir = newResultsDir(context))
    }

    private fun copyTreeRecursively(context: Context, doc: DocumentFile, destDir: File) {
        for (child in doc.listFiles()) {
            val name = child.name ?: continue
            if (child.isDirectory) {
                copyTreeRecursively(context, child, File(destDir, name).apply { mkdirs() })
            } else {
                val destFile = File(destDir, name)
                context.contentResolver.openInputStream(child.uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }

    private fun newRunDir(context: Context): File =
        File(context.cacheDir, "mvt-run-${UUID.randomUUID()}").apply { mkdirs() }

    private fun newResultsDir(context: Context): File =
        File(context.filesDir, "mvt-results-${UUID.randomUUID()}").apply { mkdirs() }
}
