Place bundled STIX2 indicator files here (e.g. a clone of
https://github.com/mvt-project/mvt-indicators). This session did not have
network access to fetch that repository, so no indicators are bundled yet -
see android-app/README.md, "IOC bundling" section, for how to wire this up:
copy the `.stix2` files into this folder, then at first app launch copy
`assets/indicators/` into `context.filesDir` (assets are not directly
addressable as filesystem paths, and `Indicators.load_indicators_files` in
`mvt/common/indicators.py` expects real paths) before passing that path as
one of the `ioc_files` to app_bridge.

Until this is wired up, the app works as an indicator-less analysis tool:
the intrinsic heuristics (e.g. `SecurityEvent._check_security_heuristics`)
and the Cmd*/module logic all still run - only `check_indicators()`'s IOC
matches are unavailable without at least one STIX2 file, whether bundled
here or imported by the user via Settings.
