# Mobile Verification Toolkit (MVT)
# Copyright (c) 2021-2023 The MVT Authors.
# Use of this software is governed by the MVT License 1.1 that can be found at
#   https://license.mvt.re/1.1/

# The app calls mvt.android.cmd_check_* directly (see app_bridge.py) and
# never uses the Click CLI (mvt.android.cli) or its custom-module-loading /
# shell-completion features, so it is not imported here to keep app
# startup import-light.
