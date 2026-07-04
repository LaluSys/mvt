package re.mvt.android

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Mirrors the dict shape returned by every ``run_check_*`` function in
 * app_bridge.py (see the ``run_as_json`` dispatcher there). */
@Serializable
data class BridgeResult(
    val ok: Boolean,
    val error: String? = null,
    val alerts: List<Alert> = emptyList(),
    val alert_counts: Map<String, Int> = emptyMap(),
    val timeline: List<TimelineEntry> = emptyList(),
)

/** One entry from ``AlertStore.as_json()`` (``asdict`` of the ``Alert``
 * dataclass in mvt/common/alerts.py, plus ``level`` swapped from enum to
 * its name). ``event`` is kept as raw JSON since its shape is
 * module-specific (the underlying event dict). */
@Serializable
data class Alert(
    val level: String,
    val module: String,
    val message: String,
    val event_time: String? = null,
    val event: JsonElement? = null,
    val matched_indicator: JsonElement? = null,
)

/** One entry from ``ModuleAtomicTimeline`` (mvt/common/module_types.py). */
@Serializable
data class TimelineEntry(
    val timestamp: String? = null,
    val module: String? = null,
    val event: String? = null,
    val data: String? = null,
)
