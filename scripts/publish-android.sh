#!/usr/bin/env bash
# Publishes every KMP module (Android + iOS klib variants) and the BOM to the simulated
# private Maven repository <workspace>/artifacts/maven (ADR-0006).
#
#   scripts/publish-android.sh                 # versions from kmp-features/gradle.properties
#   scripts/publish-android.sh 1.1.0           # overrides the release train (BOM + core modules)
#   KMP_EXTRA_ARGS="-Pkmp.version.feature-episodes=1.1.0" scripts/publish-android.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
VERSION_ARG=()
[[ $# -ge 1 ]] && VERSION_ARG=("-Pkmp.version=$1")

cd "$ROOT/kmp-features"
./gradlew check publishAllPublicationsToLocalArtifactsRepository ${VERSION_ARG[@]+"${VERSION_ARG[@]}"} ${KMP_EXTRA_ARGS:-} --console=plain

echo
echo "Published artifacts:"
find "$ROOT/artifacts/maven/com/example/kmp" -name "*.pom" | sed "s#$ROOT/artifacts/maven/##" | sort
