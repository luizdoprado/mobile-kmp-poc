# ADR-0011 — UI strategy per feature: CMP or native, always owned by the feature

* Status: Proposed (supersedes ADR-0003)
* Date: 2026-12-11

## Context
Some features benefit from a shared UI (reuse, consistency). Others need a native experience (iOS navigation and gestures, Dynamic Type, system components). The choice must be made **per feature**, according to its specification, without changing the host integration model.

## Options
| Option | Assessment |
|---|---|
| CMP only | Maximum reuse, but it doesn't meet features that require a native experience |
| Native UI written by the host apps (KMP exposes only the MVI Store) | Freedom for platform teams, but the feature implementation is split across 3 repositories, the host has to know Store/State/Intent, and the "host doesn't implement the feature" requirement is broken |
| **Per-feature choice, UI always in `kmp-features`** | The feature team owns all UIs. The host contract is identical for both kinds |

## Decision
* Each feature declares its UI strategy in its spec and its `build.gradle.kts` (convention plugin `kmp.feature.cmp-ui` or `kmp.feature.native-ui`).
* **CMP UI** (e.g. Characters): `commonMain/ui` in Compose Multiplatform. Entry points: `@Composable XxxFeature` (Android) and `XxxViewController` (iOS), wrapped in Swift by `XxxFeatureView` in the SPM package.
* **Native UI** (e.g. Episodes): `commonMain` has data/domain/MVI only, with no Compose. `androidMain/ui` uses Jetpack Compose + Material 3. `features/<x>/swift/` holds the SwiftUI screens, delivered as the SPM target `XxxFeatureUI`, plus Kotlin bridges in `iosMain`.
* **Uniform host contract**: Android always gets a `@Composable XxxFeature(config, dependencies, onEvent)`, and iOS always gets a SwiftUI `XxxFeatureView(config:dependencies:onEvent:)`.
* The MVI types of native features are public only under an opt-in annotation (`@XxxUiApi`, `RequiresOptIn(level = ERROR)`), so they're for the feature's own UIs.
* Kotlin ↔ SwiftUI bridge: written by hand per Store (no SKIE / NativeCoroutines). Re-evaluate SKIE when there are more than 3 native features or when the bridge becomes repetitive.

## POC
| Feature | UI |
|---|---|
| Characters | CMP |
| Episodes | Native: Jetpack Compose (Android) + SwiftUI (iOS) |

## Consequences
+ A feature can migrate native ↔ CMP without changing hosts beyond a version bump.
+ An iOS umbrella with only native features doesn't link Compose/Skia (smaller binary).
+ A native experience is available where the spec requires it.
− Native features have two UIs to maintain (Kotlin/Compose + Swift) in the KMP repo, so the feature team needs iOS skills.
− Swift code in the KMP repo needs its own CI step (build/test of the Swift package against the generated XCFramework).
