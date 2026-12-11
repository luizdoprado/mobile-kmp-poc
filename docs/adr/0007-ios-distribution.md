# ADR-0007 — iOS distribution: configurable umbrella static XCFramework via SPM binary target

* Status: Proposed
* Date: 2026-12-11

## Context
Source modularity (Gradle modules) doesn't automatically translate to binary modularity on iOS. Every Kotlin/Native framework embeds its own Kotlin runtime, stdlib and libraries, which for us includes Compose + Skia.

## Options
| Option | Assessment |
|---|---|
| One XCFramework per feature | Duplicated runtimes and Compose/Skia (size), incompatible shared types (`AnalyticsTracker` ×2), multiple Kotlin GCs and Compose runtimes in one process. **Rejected.** |
| Single umbrella with all features | Works. Every host pays for every feature. |
| **Configurable umbrella** | One framework `KmpFeatures`, feature set picked at build time (`-Pkmp.ios.features=characters,episodes`), exports the selected features + `core:analytics` + `core:design-tokens`. **Selected.** |
| CocoaPods | Ecosystem moving to SPM. Not used. |
| Direct Gradle integration (`embedAndSign…`) | Requires KMP source in the host build. Unsuitable for artifact consumption. |

## Decision
* `distribution/ios-framework` builds a **static** `KmpFeatures.xcframework` (`iosArm64` + `iosSimulatorArm64`).
* It generates a `KmpFeaturesManifest` (feature → version) and `KmpFeatures.xcconfig` (`SWIFT_ACTIVE_COMPILATION_CONDITIONS = KMP_FEATURE_CHARACTERS …`).
* The Swift package contains the `binaryTarget` **plus Swift source targets per feature**: `KmpFeaturesSupport` (tokens → SwiftUI, bridge helpers), `CharactersFeatureUI` (wrapper over the CMP VC), `EpisodesFeatureUI` (native SwiftUI screens, copied from `features/episodes/swift`). The script includes only the targets of selected features.
* Delivery is through a Swift package with `binaryTarget`. POC: local package `artifacts/spm/KmpFeatures/` using `binaryTarget(path:)`. Production (proposed): a dedicated `kmp-features-spm` repo with `binaryTarget(url:checksum:)` tagged by version.
* Development: `scripts/ios-dev-framework.sh` writes a debug, simulator-only framework into the same package location. The Xcode project is unchanged.
* Versioning: the umbrella follows a release-train SemVer. Per-feature SemVer is recorded in the manifest.

## Consequences
+ One runtime, one Compose copy, shared contract types, smallest possible size for the chosen features.
+ "iOS consumes only Characters" is just a build parameter.
− On iOS a feature version can't be upgraded alone: it ships in a new umbrella release (acceptable: still independent from Android and from the host's release).
− Swift code guards optional features with compilation conditions.
