package re.mvt.android

/** One entry per analysis `Cmd*` class wired up in app_bridge.py. */
enum class PickerKind { TREE, DOCUMENT }

enum class AnalysisType(
    val commandName: String,
    val title: String,
    val description: String,
    val pickerKind: PickerKind,
    val documentMimeType: String = "*/*",
) {
    ANDROIDQF(
        commandName = "androidqf",
        title = "AndroidQF output",
        description = "Analyse a folder produced by AndroidQF. Automatically picks up an intrusion-logs/ subfolder if present.",
        pickerKind = PickerKind.TREE,
    ),
    BUGREPORT(
        commandName = "bugreport",
        title = "Bug report",
        description = "Analyse a bugreport.zip generated from Developer Options → Take bug report.",
        pickerKind = PickerKind.DOCUMENT,
        documentMimeType = "application/zip",
    ),
    BACKUP(
        commandName = "backup",
        title = "ADB backup",
        description = "Analyse an .ab file produced by `adb backup`.",
        pickerKind = PickerKind.DOCUMENT,
    ),
    INTRUSION_LOGS(
        commandName = "intrusion_logs",
        title = "Intrusion logs",
        description = "Analyse logs exported from Advanced Protection → Intrusion Logging (Android 16+).",
        pickerKind = PickerKind.TREE,
    ),
}
