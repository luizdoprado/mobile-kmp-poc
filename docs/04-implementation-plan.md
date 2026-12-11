# 04 — Phase Two Implementation Plan (awaiting approval)

Each milestone ends with commands **actually executed**. Results get recorded in `docs/05-validation-report.md`, which separates *executed* from *proposed* workflows.

## Target workspace layout

```
mobile-kmp-poc/
├── android-app/                 independent Gradle build (wrapper, catalog, local.properties)
│   └── app/src/main/.../        native Compose screens: home, settings, profile, native characters, native episodes, native share
├── ios-app/                     independent Xcode project (MobilePoc.xcodeproj)
│   └── MobilePoc/               native SwiftUI screens + SharedFeature wrappers + FeatureFlags
├── kmp-features/                independent Gradle build
│   ├── build-logic/ core/ features/ distribution/
├── artifacts/                   simulated artifact repositories (output of publishing, input for hosts)
│   ├── maven/                   file-based Maven repo
│   └── spm/KmpFeatures/         Package.swift + KmpFeatures.xcframework
├── scripts/                     publish-android.sh, build-xcframework.sh, ios-dev-framework.sh, verify-all.sh
├── ci/                          proposed GitHub Actions workflows (marked "proposed")
├── docs/
└── README.md
```

## Milestones

| # | Milestone | Done when (executed) |
|---|---|---|
| **M1** | Bootstrap `kmp-features`: Gradle wrapper, version catalog, `build-logic` convention plugins (`kmp.library`, `kmp.feature.cmp-ui`, `kmp.feature.native-ui`, `kmp.publishing`), modules `core:mvi` (Store/BaseStore/StoreHolder/iOS bridge helper + tests), `core:network`, `core:design-tokens`, `core:design-system`, `core:analytics`, `architectureCheck` | `./gradlew build architectureCheck` green. Toolchain compatibility confirmed or the fallback applied |
| **M2** | `features:characters` (**CMP UI**): data (Ktor, DTOs), domain, MVI (list Store: pagination, search with debounce, retry. Detail Store), CMP UI (list, details, loading/empty/error), public API, Android + iOS entry points, Swift wrapper `CharactersFeatureView` | `./gradlew :features:characters:allTests` green (JVM + iOS simulator) |
| **M3** | `features:episodes` (**native UI**): data, domain, MVI (public under `@EpisodesUiApi`). `androidMain`: Jetpack Compose + Material 3 UI and `EpisodesFeature()`. `iosMain`: Store bridges. `swift/EpisodesFeatureUI`: SwiftUI screens (list with pagination, detail, states) + `@Observable` models + `EpisodesFeatureView` | `:features:episodes:allTests` green. `architectureCheck` proves no feature↔feature dependency and no Compose MP in Episodes' `commonMain` |
| **M4** | Distribution: publications + BOM → `artifacts/maven`. Configurable umbrella XCFramework + generated Swift package (binaryTarget + `KmpFeaturesSupport` + per-feature UI targets) → `artifacts/spm`. Manifest + xcconfig. Scripts | Artifacts listed. The generated package compiles with `xcodebuild`. Built with `features=characters,episodes`, `features=characters` and `features=episodes`, and **binary size of each recorded** (with vs. without Compose) |
| **M5** | `android-app`: native Compose screens (Home, Settings with per-feature toggles, Profile, legacy Characters list, legacy Episodes list, native Share screen), Navigation 3 (`NavDisplay`), host analytics (Logcat), theme mapping, `CharactersFeature()` and `EpisodesFeature()` as destinations. Artifact mode (default) + composite-build dev mode | `./gradlew assembleDebug` green in **both** modes, **with `kmp-features` temporarily moved away** for the artifact mode. Install + manual/automated smoke test on an emulator if one is available |
| **M6** | `ios-app`: SwiftUI app (Home, Settings with `@AppStorage` toggles, Profile, legacy Characters/Episodes via URLSession, native Share screen), `NavigationStack` router, integration via `CharactersFeatureView` and `EpisodesFeatureView` (SPM products), analytics (`os_log`), theme mapping, `#if KMP_FEATURE_*` guards, local SPM package | `xcodebuild -scheme MobilePoc -destination 'platform=iOS Simulator,…' build test` green with `kmp-features` moved away. Launch + screenshots in the simulator |
| **M8** | Scenarios, CI proposal, README, validation report | Scenario matrix below run and documented |

## Feature-flag scenario matrix (each host controls its own flags)

| Scenario | Android flags | iOS umbrella build / flags |
|---|---|---|
| Android uses shared Characters, iOS stays native | `characters.shared=on` | `characters.shared=off` |
| Both on shared Characters | on | on |
| Android uses Characters + Episodes | `characters=on, episodes=on` | — |
| iOS uses only Characters | — | umbrella built with `-Pkmp.ios.features=characters`, so episodes falls back to native at compile time |
| Shared feature disabled → native, others unaffected | `characters=off, episodes=on` | `characters=off, episodes=on` |

Flags can be switched at runtime from each app's native Settings screen. Defaults live in a host-owned `FeatureFlags` class (simulating remote config).

## Host ↔ feature communication demonstrated

Open from native navigation. Navigate list → details inside the feature. Close back to native. `OpenNativeShare` opens a native screen through a host callback. `OpenEpisode` from character details goes host-mediated to the Episodes feature (shared or native per flag). Config passed in (`initialQuery`, `showCloseButton`, strings). Analytics forwarded to the host tracker (visible in Logcat / Xcode console and an in-app "analytics log" on the Profile screen). The theme comes from the host (switching dark mode or the accent color in native Settings changes the shared UI).

## Tests

| Test | Location | Runs on |
|---|---|---|
| DTO serialization (character page, episode page, error body) with JSON fixtures | `features/*/commonTest` | JVM (Android host test) + iosSimulatorArm64 |
| Repository + error mapping (Ktor `MockEngine`: 200, 404 → empty search, 500, timeout, malformed JSON) | `commonTest` | both |
| Use cases | `commonTest` | both |
| MVI reducers (pure functions) | `commonTest` | both |
| MVI Stores: initial load, pagination append, end of pages, search debounce/reset, error → retry → success, effects | `commonTest` (Turbine, `StandardTestDispatcher`, `Dispatchers.setMain`) | both |
| `core:mvi` (BaseStore, close cancels the scope, iOS bridge) | `core/mvi/commonTest` + `iosTest` | both / iOS |
| Episodes iOS bridge (observe/dispatch/close) | `features/episodes/src/iosTest` | iOS simulator |
| Episodes SwiftUI (`@Observable` model maps state, `deinit` closes the Store) | XCTest of the Swift package | iOS simulator |
| Public contract: config defaults, `Close` / `OpenNativeShare` emitted, analytics forwarded | `commonTest` | both |
| `core:network` `safeApiCall` | `core/network/commonTest` | both |
| Architecture rules | `architectureCheck` | Gradle |
| Android host smoke (toggle routes to the native vs shared destination) | `android-app` JVM unit test of the routing logic + Compose UI test (if an emulator is available) | Android |
| iOS host smoke (factory returns a VC, events reach the router, flags route correctly) | `MobilePocTests` XCTest | iOS simulator |

## Scripts (to be written and executed)

* `scripts/publish-android.sh <version>` → `./gradlew publishAllPublicationsToLocalArtifactsRepository -Pkmp.version=<v>`
* `scripts/build-xcframework.sh <version> [features]` → assemble release XCFramework → copy into `artifacts/spm/KmpFeatures` → write `Package.swift` + manifest → zip + checksum (production simulation)
* `scripts/ios-dev-framework.sh` → debug, simulator-only framework into the same package (dev loop)
* `scripts/verify-all.sh` → KMP checks → publish → build both hosts in artifact mode with the KMP source hidden

## CI/CD (proposed, written as files, **not executed**)

* `kmp-features`: on PR, `check` (tests, architecture, ABI) on macOS. On tag `vX.Y.Z`, publish to Maven + build XCFramework + push the `kmp-features-spm` tag.
* `android-app` / `ios-app`: independent pipelines. A Renovate/Dependabot-style bump PR for the new library version triggers host integration tests. Rollback = revert the bump PR.

## Inputs needed from you before starting

1. Approval of the architecture (ADRs 0001–0011, with 0003 superseded by 0011).
2. Xcode project creation: hand-authored `project.pbxproj` (default, no extra tools) **or** install XcodeGen with Homebrew.
3. Whether to `git init` the workspace (commits would carry no Claude attribution).
