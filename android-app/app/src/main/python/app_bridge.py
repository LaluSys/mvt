# Mobile Verification Toolkit (MVT) - Android app bridge
# Use of this software is governed by the MVT License 1.1 that can be found at
#   https://license.mvt.re/1.1/
"""Thin entry point called from Kotlin via Chaquopy.

The Kotlin layer never talks to Click or the ``mvt-android`` CLI: it stages
picked/shared files onto real on-disk paths (see ``FileStaging.kt``) and
calls the functions below directly, which is possible because all the
actual analysis logic lives in the ``Cmd*`` classes in
``mvt.android.cmd_check_*`` / ``mvt.common.cmd_check_iocs`` - the CLI
(deliberately removed from this vendored copy, see ``mvt/android/__init__.py``)
was only a thin argument-parsing wrapper around them.

Every ``run_check_*`` function takes plain strings/dicts (Chaquopy converts
these to/from Java types automatically) and returns a plain dict containing
JSON-serialisable alerts/timeline data for Compose to render, so no MVT
classes need to cross the Kotlin/Python boundary.
"""

import logging
import traceback
from typing import Any, Optional

from mvt.android.cmd_check_androidqf import CmdAndroidCheckAndroidQF
from mvt.android.cmd_check_backup import CmdAndroidCheckBackup
from mvt.android.cmd_check_bugreport import CmdAndroidCheckBugreport
from mvt.android.cmd_check_intrusion_logs import CmdAndroidCheckIntrusionLogs
from mvt.common.cmd_check_iocs import CmdCheckIOCS
from mvt.common.module import EncryptedBackupError

log = logging.getLogger("mvt.app_bridge")


class _CriticalCapture(logging.Handler):
    """Collects ERROR/CRITICAL log messages so they can be surfaced as the
    ``error`` result even when the code that emitted them terminates via
    ``sys.exit()`` rather than raising (see the ``SystemExit`` handling
    below) - a ``SystemExit`` carries only an exit code, not the message
    that explains it.
    """

    def __init__(self) -> None:
        super().__init__(level=logging.ERROR)
        self.messages: list[str] = []

    def emit(self, record: logging.LogRecord) -> None:
        self.messages.append(record.getMessage())


def _run_command(command_cls, **kwargs) -> dict[str, Any]:
    """Instantiate *command_cls*, run it, and return a JSON-safe result dict.

    Every ``Cmd*`` class already stores its own outcome on ``self`` -
    alerts in ``self.alertstore``, timeline entries in ``self.timeline`` -
    so there is nothing to reimplement here beyond turning the ways a
    ``Cmd*`` class signals failure into a result the UI can show instead of
    a raised exception. Several fatal-input paths (bad backup password,
    corrupt archive, unwritable output dir) call ``sys.exit(1)`` rather than
    raising, since the CLI these classes were originally written for is a
    one-shot process where that's fine - inside a long-lived app process it
    would kill the app, so ``SystemExit`` is caught here alongside the
    ordinary exception cases.
    """
    capture = _CriticalCapture()
    mvt_logger = logging.getLogger("mvt")
    mvt_logger.addHandler(capture)

    def _failure(error: str) -> dict[str, Any]:
        return {"ok": False, "error": error, "alerts": [], "timeline": []}

    try:
        try:
            cmd = command_cls(**kwargs)
        except SystemExit:
            return _failure(capture.messages[-1] if capture.messages else "invalid input")
        except Exception as exc:  # invalid input path, bad STIX2 file, etc.
            log.error("Failed to initialise %s: %s", command_cls.__name__, exc)
            return _failure(str(exc))

        try:
            cmd.run()
        except EncryptedBackupError:
            return _failure("encrypted_backup")
        except SystemExit:
            return _failure(capture.messages[-1] if capture.messages else "invalid input")
        except Exception as exc:
            log.error(
                "%s failed: %s\n%s", command_cls.__name__, exc, traceback.format_exc()
            )
            return _failure(str(exc))
    finally:
        mvt_logger.removeHandler(capture)

    return {
        "ok": True,
        "error": None,
        "alerts": cmd.alertstore.as_json(),
        "alert_counts": _alert_counts(cmd),
        "timeline": cmd.timeline,
    }


def _alert_counts(cmd) -> dict[str, int]:
    from mvt.common.alerts import AlertLevel

    return {level.name: cmd.alertstore.count(level) for level in AlertLevel}


def run_check_androidqf(
    target_path: str,
    results_path: str,
    ioc_files: Optional[list] = None,
    timezone: Optional[str] = None,
    backup_password: Optional[str] = None,
) -> dict[str, Any]:
    """Analyse a staged AndroidQF acquisition directory or zip.

    Automatically picks up an ``intrusion-logs/`` subdirectory if present,
    same as the desktop ``mvt-android check-androidqf`` command.
    """
    # There is no terminal to prompt on inside the app: if no password was
    # supplied up front (via Settings), fail cleanly with InvalidAndroidBackup
    # rather than blocking on rich.prompt.Prompt.ask, which has no stdin here.
    module_options: dict[str, Any] = {"interactive": False}
    if timezone:
        module_options["device_timezone"] = timezone
    if backup_password:
        module_options["backup_password"] = backup_password

    return _run_command(
        CmdAndroidCheckAndroidQF,
        target_path=target_path,
        results_path=results_path,
        ioc_files=ioc_files or [],
        module_options=module_options,
    )


def run_check_bugreport(
    target_path: str,
    results_path: str,
    ioc_files: Optional[list] = None,
) -> dict[str, Any]:
    """Analyse a staged bugreport.zip (or extracted directory)."""
    return _run_command(
        CmdAndroidCheckBugreport,
        target_path=target_path,
        results_path=results_path,
        ioc_files=ioc_files or [],
    )


def run_check_backup(
    target_path: str,
    results_path: str,
    ioc_files: Optional[list] = None,
    backup_password: Optional[str] = None,
) -> dict[str, Any]:
    """Analyse a staged ADB backup (.ab file or extracted directory)."""
    module_options: dict[str, Any] = {"interactive": False}
    if backup_password:
        module_options["backup_password"] = backup_password

    return _run_command(
        CmdAndroidCheckBackup,
        target_path=target_path,
        results_path=results_path,
        ioc_files=ioc_files or [],
        module_options=module_options,
    )


def run_check_intrusion_logs(
    target_path: str,
    results_path: str,
    ioc_files: Optional[list] = None,
    timezone: Optional[str] = None,
) -> dict[str, Any]:
    """Analyse staged intrusion-log files (a directory or a zip of .txt files)."""
    module_options: dict[str, Any] = {}
    if timezone:
        module_options["device_timezone"] = timezone

    return _run_command(
        CmdAndroidCheckIntrusionLogs,
        target_path=target_path,
        results_path=results_path,
        ioc_files=ioc_files or [],
        module_options=module_options,
    )


def run_recheck_iocs(
    results_path: str,
    ioc_files: list,
) -> dict[str, Any]:
    """Re-run IOC matching against a previous run's stored JSON results.

    Lets the user re-check an older scan after importing new indicators
    without re-parsing the original artifacts.
    """
    return _run_command(
        CmdCheckIOCS,
        target_path=results_path,
        results_path=results_path,
        ioc_files=ioc_files,
        platform="android",
    )


_COMMANDS = {
    "androidqf": run_check_androidqf,
    "backup": run_check_backup,
    "bugreport": run_check_bugreport,
    "intrusion_logs": run_check_intrusion_logs,
    "recheck_iocs": run_recheck_iocs,
}


def run_as_json(command: str, kwargs_json: str) -> str:
    """Single call surface for Kotlin: avoids marshalling nested Python
    dicts/lists across the Chaquopy boundary by taking/returning JSON
    strings instead (decoded on the Kotlin side with kotlinx.serialization).
    """
    import json

    fn = _COMMANDS.get(command)
    if fn is None:
        return json.dumps(
            {
                "ok": False,
                "error": f"unknown command: {command}",
                "alerts": [],
                "timeline": [],
            }
        )

    kwargs = json.loads(kwargs_json)
    result = fn(**kwargs)
    return json.dumps(result)
