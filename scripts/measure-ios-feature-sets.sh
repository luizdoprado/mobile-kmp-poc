#!/usr/bin/env bash
# Builds the umbrella for several feature sets, compiles the generated Swift package for each,
# and records the static framework size (ADR-0007: Compose/Skia only linked when a CMP feature is selected).
# Restores the default feature set at the end.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/artifacts/ios-feature-set-sizes.md"
echo "| Feature set | Static framework (ios-arm64) | Swift package build |" > "$OUT"
echo "|---|---|---|" >> "$OUT"
for set in "characters,episodes" "characters" "episodes"; do
  "$ROOT/scripts/build-xcframework.sh" release "$set" > "$ROOT/artifacts/build-$set.log" 2>&1
  size=$(du -sh "$ROOT/artifacts/spm/KmpFeatures/KmpFeatures.xcframework/ios-arm64" | cut -f1)
  if (cd "$ROOT/artifacts/spm/KmpFeatures" && xcodebuild -scheme KmpFeatures-Package -destination 'generic/platform=iOS Simulator' \
        -derivedDataPath "$ROOT/artifacts/dd-$set" build > "$ROOT/artifacts/swift-$set.log" 2>&1); then pkg="BUILD SUCCEEDED"; else pkg="BUILD FAILED"; fi
  rm -rf "$ROOT/artifacts/dd-$set"
  echo "| $set | $size | $pkg |" >> "$OUT"
done
"$ROOT/scripts/build-xcframework.sh" release > "$ROOT/artifacts/build-default.log" 2>&1
cat "$OUT"
