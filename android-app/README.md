# MVT Android app (prototype)

This is a self-contained Android app that runs MVT's Android-side analysis
(`check-androidqf`, `check-backup`, `check-bugreport`, `check-intrusion-logs`)
directly on the phone, so a user can analyse artifacts already exported from
a device (an AndroidQF acquisition, a bug report, an ADB backup, or an
Advanced Protection intrusion-logs export) without a PC, ADB, or root.

iOS support is intentionally dropped from this app - see "What's dropped" below.

## Status: prototype, not yet built or run on a device

This was scaffolded in an environment with Java and Gradle but **no Android
SDK/NDK and no device or emulator**. Everything here has been written
carefully and the Python side has been exercised for real (see "What's
actually been verified" below), but the Gradle/Chaquopy/Kotlin build itself
has not been compiled. Before relying on this, a real Android build
environment needs to:

1. Run `gradle wrapper --gradle-version 8.14.3` in this directory to
   generate the wrapper jar (only `gradle/wrapper/gradle-wrapper.properties`
   is checked in - the binary jar couldn't be fetched from this sandbox).
2. `./gradlew assembleDebug` and fix whatever Gradle/Chaquopy/Compose API
   mismatches show up (dependency versions were chosen to be current as of
   writing but not verified against an actual resolution).
3. Complete the **Phase 0 native-dependency spike** below before trusting
   IOC matching or backup decryption.

## Architecture

- **UI**: Kotlin + Jetpack Compose (`app/src/main/kotlin/re/mvt/android/`).
- **Analysis engine**: the existing MVT Python package, embedded via
  [Chaquopy](https://chaquo.com/chaquopy/) (see `app/build.gradle.kts`,
  `python { pip { ... } }` block). Vendored at
  `app/src/main/python/mvt/{common,android}` - copied from this repo's
  `src/mvt/common` and `src/mvt/android`, with `src/mvt/ios` dropped.
- **Bridge**: `app/src/main/python/app_bridge.py` calls the existing
  `Cmd*` classes (`CmdAndroidCheckAndroidQF`, `CmdAndroidCheckBackup`,
  `CmdAndroidCheckBugreport`, `CmdAndroidCheckIntrusionLogs`,
  `CmdCheckIOCS`) directly - no Click/CLI layer is used. `PythonBridge.kt`
  is the only Kotlin file that talks to Chaquopy; it calls
  `app_bridge.run_as_json(command, kwargs_json)` and decodes the JSON
  result with kotlinx.serialization (`BridgeModels.kt`).
- **File access**: input is picked via Storage Access Framework
  (`ACTION_OPEN_DOCUMENT_TREE` for AndroidQF output / intrusion-logs
  folders, `ACTION_OPEN_DOCUMENT` for bugreport.zip / backup.ab) or the
  share sheet. `FileStaging.kt` copies picked content into app-private
  storage first, because the vendored Python modules use real filesystem
  paths (`os.walk`, `zipfile`, `pathlib.Path`), not `content://` URIs.
- **Output**: alerts/timeline JSON+CSV are written to an app-private
  results directory by the existing `Command._store_*` methods
  (`mvt/common/command.py`), and also returned in-memory to Compose for
  the Results screen.

## What's actually been verified (in this sandbox, via the desktop Python env)

Using `uv sync` against this repo's `pyproject.toml` to get a working
venv, then adding `android-app/app/src/main/python` to `sys.path`:

- `app_bridge` imports cleanly with the trimmed, iOS-free package.
- All four `run_check_*` functions were run end-to-end against real fixture
  data from `tests/artifacts/` and produced correct alerts/timeline output
  (matching the shape the desktop CLI produces for the same inputs):
  AndroidQF (`tests/artifacts/androidqf`), an encrypted AndroidQF backup
  with and without the password (`tests/artifacts/androidqf_encrypted`),
  an ADB backup (`tests/artifacts/android_backup/backup.ab`), a bugreport
  (`tests/artifacts/android_data/bugreport`), and a synthetic intrusion-logs
  fixture matching the format in `docs/android/intrusion_logs.md`.
- The `run_as_json` JSON-string dispatcher (the actual call surface Kotlin
  uses) was verified the same way.
- **Found and fixed a real bug this way**: `CmdAndroidCheckBackup`/
  `CmdAndroidCheckAndroidQF` call `sys.exit(1)` on several fatal-input
  paths (missing backup password, corrupt archive) rather than raising a
  catchable exception - fine for a one-shot CLI process, but it would have
  killed the whole app process on a bad password. `app_bridge._run_command`
  now catches `SystemExit` alongside ordinary exceptions and captures the
  preceding `log.critical()` message so the failure still surfaces a
  meaningful error in the UI instead of crashing.

What has **not** been verified: anything requiring the actual Android/JVM
side (Chaquopy marshalling, Compose rendering, SAF file staging, Gradle
dependency resolution) - none of that could run without an Android SDK.

## Phase 0 - native-dependency spike (do this before anything else)

Three of the vendored package's dependencies are compiled (not pure
Python) and need to be validated under Chaquopy's cross-compilation for
Android ABIs before relying on this:

| Dependency | Used for | If it doesn't build under Chaquopy |
|---|---|---|
| `pyahocorasick` | IOC string matching (`mvt/common/indicators.py`) - no pure-Python fallback exists today | Swap in a pure-Python Aho-Corasick/substring matcher behind the same `check_domain`/`check_app_id` interface |
| `cryptography` | Android backup decryption (`mvt/android/parsers/backup.py`) | Backup decryption needs a Kotlin `javax.crypto` shim exposed back to Python, or drop that module for v1 |
| `pydantic` / `pydantic-core` | Settings/config throughout (`mvt/common/config.py`) | Hardest to work around - would likely force pinning an older pure-Python pydantic v1 |

A minimal Chaquopy project that just tries to `import ahocorasick`,
`import cryptography`, `import pydantic` on a real arm64-v8a device is
the fastest way to find out; do not invest in Phase 5 UI polish before this
passes (or a documented workaround is chosen) for all three.

## What's dropped (scope decisions made this session)

- **All of iOS** (`src/mvt/ios/*`, `iOSbackup`, `NSKeyedUnArchiver`
  dependencies) - by explicit request.
- **On-device self-collection** (no `dumpsys`/`getprop`/etc. gathered by
  the app itself via `Runtime.exec`) - v1 is analysis-only: it ingests
  artifacts already produced by AndroidQF, `adb backup`, a manually
  generated bug report, or an intrusion-logs export.
- **Custom/plugin module loading** (`mvt/common/module_loader.py`'s
  `load_custom_modules*`) - never called from `app_bridge.py`; loading
  arbitrary Python from a picked file is a poor fit for a sandboxed app.
  The code is still present (relied on by `Command._available_modules`)
  but effectively inert since nothing passes `custom_modules`.
- **Shell completion and the Click CLI** (`mvt/android/cli.py`,
  `mvt/common/completion.py`, `mvt/common/help.py`) - deleted from the
  vendored copy; meaningless outside a terminal, and `app_bridge.py` calls
  the `Cmd*` classes directly instead.
- **Live ADB/USB acquisition** - already removed upstream (see
  `docs/android/adb.md`); not resurrected here.
- **VirusTotal lookups and indicator auto-update** - both make outbound
  network calls (`mvt/common/virustotal.py`, `mvt/common/updates.py`).
  Kept, but wired to be **off by default** behind explicit Settings
  toggles (`AppSettings.kt`), per the F-Droid/no-telemetry distribution
  target.

## IOC bundling

No default STIX2 indicator set is bundled yet - see
`app/src/main/assets/indicators/README.md`. Without one, the app still
works as an indicator-less analysis tool (intrinsic heuristics like
`SecurityEvent._check_security_heuristics` still run); only IOC matching
needs at least one `.stix2` file, bundled or user-imported via Settings.

## Next steps

1. Phase 0 spike (above).
2. First real `./gradlew assembleDebug` and fix build errors.
3. Real-device smoke test per analysis type against genuine AndroidQF
   output / bugreport / ADB backup / intrusion-logs export, diffing
   alerts/timeline against the desktop `mvt-android` CLI run on the same
   input.
4. Decide on and wire up bundled default indicators.
