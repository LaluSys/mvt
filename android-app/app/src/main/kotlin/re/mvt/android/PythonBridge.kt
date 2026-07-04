package re.mvt.android

import com.chaquo.python.Python
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

private val json = Json { ignoreUnknownKeys = true }

/**
 * Calls into ``app_bridge.run_as_json`` (see
 * app/src/main/python/app_bridge.py) on a background dispatcher and decodes
 * the JSON string result. This is the only place in the app that touches
 * the Chaquopy API directly - everything else works with [BridgeResult].
 */
object PythonBridge {

    suspend fun run(command: String, args: Map<String, String?>): BridgeResult =
        withContext(Dispatchers.IO) {
            val kwargsJson = json.encodeToString(args.filterValues { it != null })
            val bridge = Python.getInstance().getModule("app_bridge")
            val resultJson = bridge.callAttr("run_as_json", command, kwargsJson).toString()
            json.decodeFromString<BridgeResult>(resultJson)
        }

    suspend fun runCheckAndroidqf(
        targetPath: String,
        resultsPath: String,
        timezone: String? = null,
        backupPassword: String? = null,
    ): BridgeResult = run(
        "androidqf",
        mapOf(
            "target_path" to targetPath,
            "results_path" to resultsPath,
            "timezone" to timezone,
            "backup_password" to backupPassword,
        ),
    )

    suspend fun runCheckBackup(
        targetPath: String,
        resultsPath: String,
        backupPassword: String? = null,
    ): BridgeResult = run(
        "backup",
        mapOf(
            "target_path" to targetPath,
            "results_path" to resultsPath,
            "backup_password" to backupPassword,
        ),
    )

    suspend fun runCheckBugreport(targetPath: String, resultsPath: String): BridgeResult = run(
        "bugreport",
        mapOf("target_path" to targetPath, "results_path" to resultsPath),
    )

    suspend fun runCheckIntrusionLogs(
        targetPath: String,
        resultsPath: String,
        timezone: String? = null,
    ): BridgeResult = run(
        "intrusion_logs",
        mapOf(
            "target_path" to targetPath,
            "results_path" to resultsPath,
            "timezone" to timezone,
        ),
    )
}
