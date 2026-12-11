# mobile-kmp-poc — Incremental Kotlin Multiplatform adoption in existing native apps

A proof of concept showing how an **independent, feature-modular Kotlin Multiplatform project** (`kmp-features`)
can deliver complete features to two **independent native apps** (`android-app` in Jetpack Compose, `ios-app` in SwiftUI),
which consume them as **versioned binaries** and can switch each feature back to its legacy native implementation with a toggle.

* Every feature follows **MVI** (`:core:mvi`).
* UI technology is chosen **per feature** (ADR-0011):
  * **Characters**: one **Compose Multiplatform** UI for both platforms.
  * **Episodes**: shared MVI logic with **native UIs** (Jetpack Compose on Android, SwiftUI on iOS), both owned by the feature inside `kmp-features`.
* Hosts integrate both kinds of feature the same way: a `@Composable XxxFeature(...)` on Android and a SwiftUI `XxxFeatureView(...)` on iOS.

> What was actually built, executed and measured, and what is only proposed, is listed in
> [docs/05-validation-report.md](docs/05-validation-report.md).

---

## Demo

The same two shared features from the published `kmp-features` artifacts, running in each native host. Click a preview to play the video.

| Android: Jetpack Compose host, Navigation 3 (81 s) | iOS: SwiftUI host (122 s) |
|---|---|
| <a href="docs/media/android-demo.mp4"><img src="docs/media/android-demo.png" width="260" alt="Android demo"></a> | <a href="docs/media/ios-demo.mp4"><img src="docs/media/ios-demo.png" width="260" alt="iOS demo"></a> |

Both recordings follow the same script:

1. **Native Home** → shared **Characters** (Compose Multiplatform UI): images, pagination and a debounced search for "smith".
2. **Character detail** → **Share**. The feature emits `OpenNativeShare` and the host opens its **native** Share screen. Going back returns to the feature's detail screen with its state kept.
3. **Episode chip** → the feature emits `OpenEpisode` and the host routes to the shared **Episodes** feature at that episode. Episodes uses native UI: Jetpack Compose on Android, SwiftUI on iOS.
4. **Character in an episode** → the feature emits `OpenCharacter` and the host opens its own **legacy native** character screen.
5. **Native Settings**:
   - Turning off *Shared Characters* makes Home route to the legacy native list, while Episodes stays shared.
   - *Dark theme* and *Português* are passed to the shared feature, which shows "Episódios" and "personagens" in the dark theme.
   - Android also switches the accent to orange.
6. **Native Profile** lists the analytics events the shared features forwarded to the host.

Recorded on the Android emulator (Pixel 7 Pro AVD) and the iOS Simulator (iPhone 17 Pro, iOS 26.4) with `adb shell screenrecord` and `xcrun simctl io recordVideo`.

> On GitHub, a video stored in the repository can't play inline in the README, so the previews link to the files. To get an inline player, drag the `.mp4` files into the README editor on github.com: GitHub uploads them and inserts a player URL.

## Structure

```
mobile-kmp-poc/
├── kmp-features/                 independent Gradle build (Kotlin 2.5.0, CMP 1.13.0, AGP 9.5.3, Gradle 9.9.3)
│   ├── build-logic/              convention plugins: kmp.library, kmp.compose, kmp.feature.cmp-ui,
│   │                             kmp.feature.native-ui, kmp.publishing, kmp.architecture-check
│   ├── core/
│   │   ├── mvi/                  Store, BaseStore (Intent → process → Mutation → reduce → State, Effects), StoreHolder
│   │   ├── network/              Ktor client factory, safeApiCall/DataError, paging envelope
│   │   ├── analytics/            AnalyticsTracker, AnalyticsEvent, KmpLogger (host contracts)
│   │   ├── design-tokens/        KmpThemeConfig (pure Kotlin, host-provided theme)
│   │   └── design-system/        CMP theme + Loading/Error/Empty views (CMP features only)
│   ├── features/
│   │   ├── characters/           CMP UI feature (list, search, pagination, details, images)
│   │   └── episodes/             native UI feature: commonMain MVI + androidMain Jetpack Compose
│   │       └── swift/            + SwiftUI (EpisodesFeatureUI Swift target)
│   └── distribution/
│       ├── ios-framework/        configurable umbrella static XCFramework "KmpFeatures"
│       ├── ios-spm/              shared Swift support target (theme → SwiftUI)
│       └── bom/                  Android BOM
├── android-app/                  independent Gradle build, native Compose host (Navigation 3)
├── ios-app/                      independent Xcode project (XcodeGen spec + generated .xcodeproj), SwiftUI host
├── scripts/                      publish / build / measure scripts
├── artifacts/                    (generated, git-ignored) simulated Maven repo + Swift package
├── ci/                           PROPOSED GitHub Actions workflows (not executed)
└── docs/                         architecture analysis, diagrams, risks, ADRs, plan, validation report
```

Each of `kmp-features`, `android-app` and `ios-app` has its own build, wrapper and ignore files, so each could move to its own repository unchanged. The hosts reference `kmp-features` only through `artifacts/` (or the optional local-source mode).

## Prerequisites

| Tool | Version used |
|---|---|
| macOS (Apple Silicon) | 26.7 |
| JDK | 17+ (21 used; Gradle toolchains use 17) |
| Android SDK | platform 37.2 (`compileSdk 37.2`); set `sdk.dir` in `local.properties` |
| Xcode | 27.2 (iOS 17+ deployment target) |
| XcodeGen | only to regenerate `ios-app/MobilePoc.xcodeproj` (`brew install xcodegen`) |

No global Gradle installation is needed: every Gradle project has its own wrapper.

## Quick start (artifact workflow)

```bash
scripts/publish-android.sh
```

```bash
scripts/build-xcframework.sh release
```

```bash
cd android-app && ./gradlew :app:installDebug
```

```bash
cd ios-app && xcodebuild -project MobilePoc.xcodeproj -scheme MobilePoc -destination 'platform=iOS Simulator,name=iPhone 17 Pro' build
```

1. `publish-android.sh` runs `check` (all shared tests on the Android host and the iOS simulator, plus `architectureCheck`) and publishes every module and the BOM to `artifacts/maven`.
2. `build-xcframework.sh release` builds `KmpFeatures.xcframework` and generates the Swift package at `artifacts/spm/KmpFeatures`, along with `KmpFeatures.xcconfig`, a release zip and its checksum.
3. Both hosts then build **without** the KMP sources: they only read `artifacts/`.

## Library publication & consumption

### Android (ADR-0006)

Every module is its own Maven artifact (`com.example.kmp:feature-characters`, `feature-episodes`, `core-*`) with Gradle module metadata, plus a BOM:

```kotlin
// android-app/app/build.gradle.kts
implementation(platform("com.example.kmp:kmp-features-bom:1.0.0"))
implementation("com.example.kmp:feature-characters")
implementation("com.example.kmp:feature-episodes")
```

* Versions are pinned in `android-app/gradle/libs.versions.toml` (`kmp-features = "1.0.0"`). Upgrade by bumping it; roll back by reverting it.
* Per-feature versions: `-Pkmp.version.feature-episodes=1.1.0` when publishing.
* A host adopts a feature by adding its artifact. Dropping a feature means removing that line and its route.

### iOS (ADR-0007)

One **umbrella static XCFramework** (`KmpFeatures`) contains a single Kotlin runtime and the features selected at build time:

```bash
scripts/build-xcframework.sh release characters,episodes
```

```bash
scripts/build-xcframework.sh release characters
```

The first command builds both features. The second builds a framework where "iOS consumes only Characters".

The generated Swift package always exposes the same products (`KmpFeaturesSupport`, `CharactersFeatureUI`, `EpisodesFeatureUI`). A product for a feature that isn't linked is an empty placeholder, and the generated `KmpFeatures.xcconfig` defines `KMP_FEATURE_<NAME>` flags. The iOS host guards feature code with `#if KMP_FEATURE_EPISODES` and falls back to its legacy screens, so the Xcode project never changes.

Production (proposed): `artifacts/spm-release/` contains the zip, its checksum and the `binaryTarget(url:checksum:)` to publish from a dedicated `kmp-features-spm` repository tagged with the version.

## Local development workflow

| Platform | How |
|---|---|
| Android | Put `kmp.useLocalSources=true` in `android-app/local.properties`. The host then includes `../kmp-features` as a **composite build** and substitutes the artifacts with the source projects, so a Kotlin edit shows up on the next Run. |
| iOS | Run `scripts/ios-dev-framework.sh`. It builds a **debug, simulator-only** framework into the same local Swift package the app already references. Then Run in Xcode. |

The host source code is the same in both modes.

## Feature integration (host side)

```kotlin
// Android: a Navigation 3 entry; the host owns the back stack (a list of @Serializable NavKeys)
CharactersFeature(
    config = CharactersFeatureConfig(strings = CharactersStrings.PortugueseBR),
    dependencies = CharactersFeatureDependencies(analytics, theme, logger),
    onEvent = { event ->
        when (event) {
            CharactersFeatureEvent.Close -> backStack.removeLastOrNull()
            is CharactersFeatureEvent.OpenEpisode -> backStack.add(FeatureRouter.episodes(flags, event.episodeId))
            is CharactersFeatureEvent.OpenNativeShare -> backStack.add(Route.Share(event.characterId, event.characterName))
            else -> Unit
        }
    },
)
```

```swift
// iOS: a destination of the host's NavigationStack
EpisodesFeatureView(config: config, dependencies: dependencies) { event in
    switch event {
    case is EpisodesFeatureEventClose: router.pop()
    case let e as EpisodesFeatureEventOpenCharacter: router.push(.legacyCharacter(Int(e.characterId)))
    default: break
    }
}
```

On Android the host uses **Navigation 3** (`NavDisplay` + `rememberNavBackStack`). Each entry gets its own ViewModelStore (`rememberViewModelStoreNavEntryDecorator`), so a shared feature's scope (HttpClient, Stores) is created when its entry is pushed and cleared when the host pops it. The feature's internal back handling takes precedence over the host's while it has screens to pop.

The host provides config, analytics and logger, theme tokens and strings. It handles every navigation outside the feature, including cross-feature links, which always go through the host. It never sees repositories, use cases, Stores or the `HttpClient`.

## Feature toggles & migration scenarios

Each host owns its flags. They are toggled at runtime in the native **Settings** screen, and the routing seam lives in `FeatureRouter` on both platforms.

| Scenario | How |
|---|---|
| Android uses shared Characters while iOS stays native | Android: Characters toggle on. iOS: Characters toggle off |
| Both platforms use shared Characters | Characters toggle on in both apps |
| Android uses Characters and Episodes | Both toggles on in the Android app |
| iOS uses only Characters | `scripts/build-xcframework.sh release characters`: Episodes isn't linked, so iOS falls back to its legacy native Episodes at compile time |
| One shared feature disabled, others unaffected | Characters toggle off, Episodes toggle on (covered by unit tests in both hosts) |

## Tests

| Where | What | Runs on |
|---|---|---|
| `kmp-features/core/*/src/commonTest` | MVI base store (reduce, effects, `launchLatest`, close/cancellation, observe), `safeApiCall` error mapping, theme tokens, analytics | Android host (JVM) **and** iOS simulator |
| `features/characters/src/commonTest` | DTO serialization (real API JSON), repository with Ktor `MockEngine`, list/detail Stores: load, pagination, debounced search, empty, error → retry, effects, analytics; public contract | both |
| `features/episodes/src/commonTest` | serialization, repository, Stores, contract | both |
| `features/episodes/src/iosTest` | Swift bridge: state/navigation/host events, close stops updates, session lifecycle | iOS simulator only |
| `architectureCheck` | feature↛feature, core↛feature, design-system↛network, no sources in distribution, MVI mandatory, native-UI features without Compose MP | Gradle |
| `android-app/app/src/test` | toggle routing, per-feature independence, legacy JSON | JVM |
| `ios-app/MobilePocTests` | toggle routing, fallback when not linked, manifest ↔ compilation flags, CMP entry point creates a VC, Episodes bridge delivers state on the main thread | iOS simulator |

Run them with:

```bash
cd kmp-features && ./gradlew check
```

```bash
cd android-app && ./gradlew :app:testDebugUnitTest
```

```bash
cd ios-app && xcodebuild -project MobilePoc.xcodeproj -scheme MobilePoc -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
```

## Architectural decisions

The analysis is in [docs/01-architecture-analysis.md](docs/01-architecture-analysis.md), the diagrams in [docs/02-architecture-diagrams.md](docs/02-architecture-diagrams.md), the risks in [docs/03-risks-and-limitations.md](docs/03-risks-and-limitations.md) and the ADRs in [docs/adr/](docs/adr/README.md):

1. Independent KMP project as the feature provider (ADR-0001).
2. One Gradle module per feature, minimal core modules, rules enforced by `architectureCheck` (ADR-0002, ADR-0009).
3. MVI is mandatory (ADR-0010). The UI is CMP or native per feature, owned by the feature, with the same host contract (ADR-0011).
4. Minimal public contract per feature (ADR-0004). Manual DI (ADR-0005).
5. Android: per-feature Maven artifacts + BOM (ADR-0006). iOS: configurable umbrella XCFramework via SPM (ADR-0007).
6. SemVer, ABI discipline, rollback through toggles and version pins (ADR-0008).

## Known limitations

* The artifact repositories are local simulations: a file-based Maven repo and a path-based Swift package. Remote publication is proposed only (`ci/`).
* The shared Characters feature has no deep link to a specific character. `OpenCharacter` from Episodes opens the host's native detail screen instead (a host decision).
* There is no offline cache. Feature flags are local (no remote config).
* There is no automated binary-compatibility (ABI dump) validation yet; it is a documented follow-up (ADR-0008).
* Compose Multiplatform resources are not used. Strings and theme come through the contracts (risk R-12).
* The size of the iOS umbrella is significant. See the measurements in the validation report.
