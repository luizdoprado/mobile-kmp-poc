#!/usr/bin/env bash
# Local development loop for iOS: rebuilds a debug, simulator-only KmpFeatures into the same
# local Swift package ios-app already references, then just Run in Xcode.
set -euo pipefail
if [[ $# -ge 1 ]]; then exec "$(dirname "$0")/build-xcframework.sh" debug-sim "$1"; else exec "$(dirname "$0")/build-xcframework.sh" debug-sim; fi
