# 01 — Architecture Analysis and Technical Design

> Status: **Phase One — revision 2 (MVI + UI strategy per feature) — for review**. No implementation code has been written yet.
> Date: 2026-12-11

## 0. Development environment (what was actually inspected)

| Tool | Found | Notes |
|---|---|---|
| macOS | 26.7.3, Apple Silicon (arm64) | `iosSimulatorArm64` is the only simulator target we need |
| JDK | JBR 21.0.11 (default), 17 also installed | JDK 21 for Gradle/AGP |
| Xcode | 27.2 (27B52), Swift 6.4.2 | iOS 27.2 / 26.4 / 18.2 simulator runtimes installed |
| Android SDK | `~/Library/Android/sdk`, platforms 33–37.2, build-tools up to 36.1 | `ANDROID_HOME` not exported, a `local.properties` file will point at the SDK |
| Gradle | **not installed globally** | each project gets its own Gradle Wrapper (bootstrapped once from a downloaded distribution) |
| Git | available | workspace is **not** a Git repository yet |

### Library versions (latest stable on Maven Central / Google Maven, checked 2026-12-11)

| Library | Version | Why this one |
|---|---|---|
| Kotlin (KMP, Compose compiler plugin, serialization plugin) | **2.5.0** | Coil 3.7.0 requires stdlib 2.5.0; every other library below needs ≤ 2.5 |
| Compose Multiplatform | **1.13.0** | needs stdlib ≥ 2.2.20 at runtime (checked in Gradle module metadata) |
| Android Gradle Plugin / `com.android.kotlin.multiplatform.library` | **9.5.3** | AGP 9 recommends the KMP Android library plugin over `com.android.library` for KMP modules |
| Gradle | 9.x (latest 9.9.4) | the exact version gets pinned once AGP 9.5 and KGP 2.5 are confirmed to work together |
| Ktor client (core, darwin, okhttp, content-negotiation, mock) | **3.6.2** | built against Kotlin 2.3.21, coroutines 1.11.0 |
| kotlinx-coroutines | **1.11.0** | |
| kotlinx-serialization | **1.13.0** | needs stdlib ≥ 2.4.10 |
| Coil 3 (`coil-compose`, `coil-network-ktor3`) | **3.7.0** | multiplatform image loading that reuses the Ktor engine |
| JetBrains lifecycle-viewmodel-compose | **2.11.0** | multiplatform `ViewModel` |
| Turbine | **1.2.1** | Flow testing |
| Koin | 4.2.2 | evaluated but **not** selected (see ADR-0005) |

Fallback: if Kotlin 2.5.0 turns out to be incompatible with AGP 9.5.3 or Compose MP 1.13.0, we use Kotlin 2.4.21 with Coil 3.6.3. These numbers come from Maven metadata only. **Phase Two validates compatibility with a real build.**

---

## 1. Adoption strategies (requirement 4.1)

| Criterion | 1. Migrate the Android app into a KMP project | 2. KMP modules inside the Android project | 3. **Independent KMP feature-provider project** |
|---|---|---|---|
| Migration complexity | Very high: the whole app moves to KMP source sets, and Android-only libraries (Hilt, Room-Android, etc.) block it | Medium: add KMP modules to the existing build | Medium: a new project, with no changes to existing code beyond a dependency |
| Impact on existing apps | Large, disruptive | Android: medium (build changes, plugin versions are forced onto the app). iOS: must build the Android repo to get a framework | Low: hosts add a library dependency and an entry point |
| Scalability | Couples both platforms to one repo and build | iOS stays a second-class consumer of the Android repo | Scales by adding feature modules; each host adopts features on its own |
| Maintainability | One giant build | Android build gets heavier; ownership is blurry | Clear ownership: a "shared features" team plus platform teams |
| Team autonomy | Low | Android team owns it, iOS depends on them | High: three repos, three release cycles |
| Build performance | Every Android build compiles K/N configuration | Android CI pays for KMP/K/N | Hosts consume binaries, so host builds stay fast. K/N cost lives only in the KMP CI |
| Release management | Single cadence | Android cadence drives iOS | Independent: hosts pin versions |
| Dependency management | One catalog for everything | KMP libraries constrain Android dependency versions directly | Versions are negotiated at the artifact boundary (transitive deps on Android, everything embedded on iOS) |
| Testing | Unified | Mixed | Shared tests in the KMP project; hosts run integration and smoke tests |
| Long-term evolution | Converges on a full KMP app | Hard to extract later | Can evolve toward 1 (hosts absorb more features) or stay a feature platform |
| Developer experience | Good for KMP-first teams, bad for iOS devs | Bad for iOS devs | Needs a good local-dev loop (composite build / dev-framework script). Otherwise very good |
| Risk / rollback | High, hard to roll back | Medium | Low: feature toggles plus pinning the previous artifact version |

**Conclusion.** Approach 3 is technically viable. It is the standard "KMP as a library" pattern: Android consumes Maven artifacts, and iOS consumes an XCFramework, usually through SPM. It suits large production apps as long as you accept some costs: (a) a second integration surface to maintain (the public contracts), (b) iOS embeds a Kotlin runtime and a Compose runtime (binary size, see §6), and (c) the local development loop has to be engineered on purpose. This POC validates exactly those three costs. → **ADR-0001**

---

## 2. Presentation architecture and UI strategy per feature (requirement 4.2, revised)

> Revision 2 (after review): **MVI is mandatory** for every feature. **The UI technology is chosen per feature**, according to the feature's need for native experience: Compose Multiplatform **or** native UI (Jetpack Compose on Android + SwiftUI on iOS). In both cases **the UI belongs to the feature and lives in `kmp-features`**. The host never implements the screens of a shared feature.

### 2.1 MVI: one model for every feature

```
           ┌──────────── Intent ─────────────┐
           │                                 ▼
   UI (CMP | Jetpack Compose | SwiftUI)   Store ── Processor (side effects: use cases, analytics)
           ▲                                 │            │ Mutation
           │                                 │            ▼
           └──── State (immutable StateFlow) ◄── Reducer (pure function: State × Mutation → State)
                                             │
                                             └── Effect (one-off: navigation to the host, toast) ──► UI / onEvent
```

| Element | Definition | Example (Episodes list) |
|---|---|---|
| `State` | Immutable `data class`, the only source of truth for rendering | `EpisodesListState(items, isLoading, isAppending, error, endReached)` |
| `Intent` | User intent (a sealed interface) | `Load`, `LoadNextPage`, `Retry`, `SelectEpisode(id)`, `Close` |
| `Mutation` | Internal result of a processing step (sealed, internal) | `PageLoaded(page)`, `LoadFailed(error)` |
| `Reducer` | **Pure function**, trivially testable with no coroutines | `reduce(state, PageLoaded) = state.copy(items = items + page.items, …)` |
| `Effect` | A one-off event that is not state | `NavigateToDetail(id)`, `CloseFeature`, `OpenCharacter(id)` (→ host) |
| `Store` | Orchestrates it all: `state: StateFlow<S>`, `effects: Flow<E>`, `dispatch(I)`, `close()` | `EpisodesListStore` |

**`:core:mvi` module** (new, small, no Compose or Ktor dependency): `Store<S, I, E>` interface, `BaseStore` (scope + `StateFlow` + effects `Channel` + `reducer` + `processor`), `StoreHolder` (Android/CMP: a multiplatform `ViewModel` that holds the Store and calls `close()` in `onCleared`), and test utilities (`testStore`). Why it belongs in core: it's pure presentation infrastructure, with no business logic, required by **every** feature regardless of UI technology, and it standardizes testing. Lifecycle is separated from the Store, so the same Store works with a ViewModel (Android/CMP) and with a Swift object that calls `close()` in `deinit` (SwiftUI).

### 2.2 UI strategy per feature

| Aspect | **CMP UI** (shared) | **Native UI** (Jetpack Compose + SwiftUI) |
|---|---|---|
| When to choose | Content/catalog features where visual consistency matters more than platform idiom. Speed of delivery | Features that need a native experience: native iOS navigation and gestures (swipe-back, large titles), Dynamic Type, system components, platform integrations |
| What is shared | data + domain + MVI (Store, State, Intent, Effect) + **UI** | data + domain + MVI (Store, State, Intent, Effect) |
| Who writes the UI | the feature team, once (`commonMain/ui`) | the feature team, twice: `androidMain/ui` (Jetpack Compose) + the feature's Swift package (SwiftUI) |
| Reuse | about 90% | about 60–70% (all logic and state) |
| Swift interop surface | Minimal (a `UIViewController` factory) | Medium: Swift observes `StateFlow` and dispatches intents through a **bridge** generated per feature (§3.3) |
| iOS binary size | + Compose/Skia runtime (shared by all CMP features in the umbrella) | Kotlin runtime only. A framework with only native-UI features doesn't link Compose |
| **Host contract** | **Identical**: config + dependencies + events + entry point | **Identical** |

**POC examples (approved):**

| Feature | UI | Why |
|---|---|---|
| **Characters** | **CMP** | List with images, search and pagination: a good showcase of maximum reuse |
| **Episodes** | **Native**: Jetpack Compose (Android) + SwiftUI (iOS) | Shows MVI shared across native UIs, a `NavigationStack`-native experience on iOS, and Swift ↔ StateFlow interop |

**Structure of each kind of module:**

```
features/characters/                         (CMP UI)
└── src/
    ├── commonMain/kotlin/.../characters/
    │   ├── api/            PUBLIC: config, dependencies, events, @Composable entry point
    │   ├── data/  domain/  internal
    │   ├── presentation/   internal: MVI (State/Intent/Mutation/Effect/Reducer/Store)
    │   └── ui/             internal: CMP screens
    └── iosMain/.../api/    PUBLIC: CharactersViewController(...)

features/episodes/                           (native UI)
├── src/
│   ├── commonMain/kotlin/.../episodes/
│   │   ├── api/            PUBLIC: config, dependencies, events
│   │   ├── data/  domain/  internal
│   │   └── presentation/   MVI, public under opt-in @EpisodesUiApi (consumed only by the feature's own UIs)
│   ├── androidMain/.../    ui/ in Jetpack Compose (internal) + PUBLIC @Composable EpisodesFeature(...) entry point
│   └── iosMain/.../        PUBLIC bridge: EpisodesListStoreBridge (observe/dispatch/close)
└── swift/EpisodesFeatureUI/  SwiftUI screens + PUBLIC EpisodesFeatureView (SwiftUI) — shipped in the SPM package
```

A feature can switch strategy (native ↔ CMP) without the host changing anything beyond the version, because the contract is the same.

### 2.3 Native screens of the host apps

The host apps own **all of their own screens, written natively**:

| Screen | Android (Jetpack Compose + Material 3) | iOS (SwiftUI) |
|---|---|---|
| Home (entry points, flags overview) | native | native |
| Settings / Profile (per-feature toggles, theme, "profile" screen opened through callback) | native | native |
| **Legacy Characters list** (pre-migration implementation, toggle fallback) | native, platform networking | native, `URLSession` + `Codable` |
| **Legacy Episodes list** (toggle fallback) | native | native |
| Native "share" screen opened by a shared-feature event | native | native |
| **Characters** feature (from kmp-features) | CMP in a Navigation 3 entry (`NavDisplay`) | CMP via `CharactersFeatureView` (SPM) in the `NavigationStack` |
| **Episodes** feature (from kmp-features) | Feature's Jetpack Compose via `EpisodesFeature(...)` in a Navigation 3 entry | Feature's SwiftUI via `EpisodesFeatureView` (SPM) in the `NavigationStack` |

---

## 3. Feature integration and public contracts (requirement 4.3)

### 3.1 Public contract (same shape for every feature)

```kotlin
// commonMain — package com.example.kmp.characters.api
public class CharactersFeatureConfig(
    public val apiBaseUrl: String = "https://rickandmortyapi.com/api/",
    public val initialQuery: String? = null,
    public val showCloseButton: Boolean = true,
    public val strings: CharactersStrings = CharactersStrings.English,   // localization
) { public constructor() : this(apiBaseUrl = "https://rickandmortyapi.com/api/") }

public class CharactersFeatureDependencies(
    public val analytics: AnalyticsTracker,       // :core:analytics
    public val theme: KmpThemeConfig,             // :core:design-tokens
    public val logger: KmpLogger = KmpLogger.None,
)

public sealed interface CharactersFeatureEvent {
    public data object Close : CharactersFeatureEvent
    public data class OpenEpisode(val episodeId: Int) : CharactersFeatureEvent                  // cross-feature, host-mediated
    public data class OpenNativeShare(val characterId: Int, val name: String) : CharactersFeatureEvent
}

@Composable public fun CharactersFeature(config, dependencies, onEvent, modifier = Modifier)  // Android (commonMain CMP)
public fun CharactersViewController(config, dependencies, onEvent): UIViewController          // iosMain
```

```kotlin
// Episodes: same contract, different UI
public class EpisodesFeatureConfig(...)
public class EpisodesFeatureDependencies(analytics, theme, logger)
public sealed interface EpisodesFeatureEvent { Close; OpenCharacter(characterId: Int) }
@Composable public fun EpisodesFeature(config, dependencies, onEvent, modifier)     // androidMain, Jetpack Compose
```

```swift
// Swift package shipped by kmp-features (KmpFeatures SPM)
import CharactersFeatureUI   // CharactersFeatureView: UIViewControllerRepresentable over the Kotlin VC
import EpisodesFeatureUI     // EpisodesFeatureView: 100% SwiftUI over the MVI bridge

CharactersFeatureView(config: .init(), dependencies: deps) { event in router.handle(event) }
EpisodesFeatureView(config: .init(), dependencies: deps) { event in router.handle(event) }
```

The iOS host always integrates **SwiftUI views** (whether the feature is CMP or native), and the Android host always integrates **`@Composable` functions**. The host never touches repositories, use cases, Stores or the `HttpClient`.

### 3.2 Topic-by-topic decisions

| Topic | Decision |
|---|---|
| **Android entry point** | `@Composable XxxFeature(...)` as a entry in the host's Navigation 3 `NavDisplay`. Characters: CMP code in `commonMain`. Episodes: Jetpack Compose code in `androidMain`. The host can't tell the difference. |
| **iOS entry point** | A SwiftUI `XxxFeatureView` from the feature's Swift package. Characters: wraps `CharactersViewController` (`ComposeUIViewController`). Episodes: native SwiftUI screens with internal navigation in a nested `NavigationStack`/`navigationDestination` inside the host's stack. |
| **Presentation** | MVI on `:core:mvi` (§2.1). Immutable State, pure Reducer, one-off Effects. Effects addressed to the host become `XxxFeatureEvent` through `onEvent`. |
| **Configuration** | Immutable classes with defaults + a no-arg constructor (the ObjC export doesn't carry default arguments). Compatible evolution: only add parameters with defaults. |
| **Dependency injection** | Manual constructor injection. `internal class XxxGraph(config, deps)` builds `HttpClient → Api → Repository → UseCases → StoreFactory` (ADR-0005). |
| **Host callbacks / navigation** | `onEvent: (Event) -> Unit` with sealed events. Navigation **outside** the feature belongs to the host. |
| **Inter-feature navigation** | Host-mediated only. Characters emits `OpenEpisode(id)`, Episodes emits `OpenCharacter(id)`. Neither imports the other. |
| **Auth / session** | Defined contract `fun interface AccessTokenProvider` in `:core:network` (documented, not wired: the API is public). |
| **Analytics** | `AnalyticsTracker` (`:core:analytics`), called by the **Processor** of each Store, so it's identical for CMP and native UI. |
| **Logging** | `KmpLogger` with a `None` default. |
| **Localization** | Per-feature `XxxStrings` (English default, host can override). The native SwiftUI UI of Episodes reads the same strings object. |
| **Theme / design system** | `KmpThemeConfig` lives in a new **`:core:design-tokens`** module (pure Kotlin, no Compose). `:core:design-system` (CMP: `KmpTheme`, components) depends on it. Native UIs map the tokens to `MaterialTheme` (Android, `androidMain`) or SwiftUI `Color`/`Font` (Swift package). Why split: a native-UI feature needs the tokens **without** pulling in Compose MP (iOS binary size). |
| **Lifecycle** | The Store is independent of lifecycle. Android/CMP: `StoreHolder` (ViewModel) scoped to the host's `NavBackStackEntry`, or to the `ComposeUIViewController` on iOS. Native SwiftUI: the bridge is owned by an `@Observable` object that calls `close()` in `deinit`. |
| **Error handling** | Internal `DataError` → state with retry. No exceptions cross the public API. |
| **Coroutines / memory** | Each Store owns a `CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)` that is cancelled in `close()`. The public host contract has no `suspend` or `Flow`. Flow appears only in the internal bridge between Kotlin and the feature's own SwiftUI (§3.3). |

### 3.3 Kotlin ↔ SwiftUI bridge (native-UI features)

| Option | Assessment |
|---|---|
| SKIE (Touchlab) | Turns `Flow` into `AsyncSequence` and sealed classes into Swift enums. Excellent DX, but it's a compiler plugin pinned to specific Kotlin versions (it historically lags new Kotlin releases), which risks blocking the toolchain upgrade |
| KMP-NativeCoroutines | KSP + Swift library. Same kind of version coupling, plus a Swift dependency |
| **Hand-written bridge per Store (selected)** | `iosMain`: `class EpisodesListStoreBridge { fun observe(onState: (EpisodesListState) -> Unit, onEffect: (EpisodesListEffect) -> Unit): Cancellable; fun dispatch(intent); fun close() }`. A generic helper in `:core:mvi` (`iosMain`) does the collection on `Dispatchers.Main`. About 30 lines per Store, no plugins, and in Swift it's wrapped by an `@Observable final class EpisodesListModel` |

The ObjC export doesn't keep generics on interfaces, so the bridge is a **concrete** class per Store. Sealed `Intent` and `Effect` show up in Swift as classes (`EpisodesListIntentRetry`). The Swift package exposes them only internally to the feature's UI. If the number of native-UI features grows, re-evaluate SKIE (documented trigger).

---

## 4. Modular KMP project structure (mandatory requirement)

### 4.1 Proposed structure (adjusted from the brief, with justification)

```
kmp-features/
├── build-logic/                       ← NEW: included build with convention plugins
│   └── convention/  (kmp.library, kmp.feature, kmp.publishing, kmp.architecture-check)
├── gradle/libs.versions.toml
├── core/
│   ├── mvi/              Store, BaseStore, StoreHolder (ViewModel), iOS bridge helper, test utilities
│   ├── network/          Ktor HttpClient factory, NetworkConfig, DataError, safeApiCall, AccessTokenProvider
│   ├── design-tokens/    KmpThemeConfig (pure Kotlin, no Compose): colors, dark mode, shapes
│   ├── design-system/    CMP: KmpTheme, LoadingView, ErrorView, EmptyView (depends on design-tokens)
│   └── analytics/        AnalyticsTracker, AnalyticsEvent, KmpLogger
├── features/
│   ├── characters/       CMP UI: list + search + pagination + details  (own build.gradle.kts, tests)
│   ├── episodes/         native UI: MVI in commonMain, Jetpack Compose in androidMain,
│   │   └── swift/        SwiftUI in a Swift package target (EpisodesFeatureUI)
│   └── locations/        NOT implemented: placeholder documented as the extensibility exercise
├── distribution/
│   ├── ios-framework/    umbrella XCFramework "KmpFeatures", feature set configurable
│   ├── ios-spm/          Package.swift template: binaryTarget + per-feature Swift UI targets
│   └── bom/              Android BOM (java-platform) aligning all feature/core versions
├── settings.gradle.kts
└── build.gradle.kts
```

| Change vs. brief | Justification |
|---|---|
| `build-logic/` included build | With dozens of features, every feature's `build.gradle.kts` would otherwise repeat about 60 lines of KMP, Android, Compose, explicit-API and publishing setup. Convention plugins keep each feature's build file at around 10 lines **while it still owns its dependencies**. This is the Gradle-recommended approach, not an abstraction layer. |
| `distribution/bom/` | Android hosts consume many independently versioned artifacts. A BOM provides tested version sets without forcing a monolith. |
| `:core:mvi` | MVI is mandatory for every feature (ADR-0010). Shared presentation infrastructure with no business logic, so every feature implements the pattern the same way and tests it the same way. |
| `:core:design-tokens` split from `:core:design-system` | Native-UI features need the theme tokens **without** pulling in Compose MP (iOS binary size, no Compose in a native-only umbrella). |
| `features/<x>/swift/` | The SwiftUI UI of a native feature belongs to the feature, so it lives with it, versioned and reviewed with the module. The packaging script includes it in the SPM package only if the feature is selected. |
| No `:core:common` / `:shared` | Deliberately avoided so that nothing becomes a dumping ground. Anything shared must earn its place in a named core module. |
| No `api`/`impl` Gradle split per feature (yet) | Kotlin `internal` + `explicitApi()` + the K/N export list already enforce encapsulation. A split pays off only when (a) one feature must depend on another feature's **contract** (dependency inversion) or (b) compile avoidance matters at scale. Both are documented triggers in ADR-0002. |

### 4.2 Dependency rules (enforced, not just documented)

| Rule | How it is enforced |
|---|---|
| features → core only | `architectureCheck` Gradle task (convention plugin) walks every project's `api`/`implementation` configurations and fails on `:features:X → :features:Y`. It runs as a dependency of `check`. |
| core ↛ features | same task |
| core ↛ core cycles, no cycles at all | Gradle already fails on project cycles. The task also forbids `:core:design-system → :core:network`, so UI core stays free of networking. |
| distribution has no logic | the task fails if `distribution/*` has any `src/**/*.kt` |
| KMP ↛ host apps | physically separate builds, so this cannot happen. CI builds `kmp-features` in isolation |
| Hosts use only the public API | `internal` visibility, `explicitApi()` strict mode, the ABI dump (`*.api` / KLib ABI) checked in CI, and the K/N export list in the umbrella |
| core types in public API | features depend on `:core:analytics` and `:core:design-tokens` through **`api(...)`** (their types appear in the public contracts). `:core:mvi`, `:core:network` and `:core:design-system` go through **`implementation(...)`** (hidden) |
| MVI types of native-UI features | public only under the opt-in annotation `@EpisodesUiApi` (`RequiresOptIn(level = ERROR)`): Kotlin hosts can't use them without explicitly opting in. The Swift package uses them for the feature's SwiftUI UI. |
| UI technology does not leak into the contract | `architectureCheck` forbids a native-UI feature from depending on `:core:design-system`/Compose MP in `commonMain` |

Feature-to-feature communication: **host-mediated navigation via events**. If a future feature needs data from another feature, a *contract* module (`:features:episodes:api`) is introduced, and the provider is injected by the distribution or host layer (dependency inversion). Never a direct dependency.

### 4.3 Shared functionality between Characters and Episodes

| Candidate | Belongs in | Reason |
|---|---|---|
| Ktor client setup, JSON config, error mapping, `PageInfo` envelope (`info.next`, `info.pages`) | `:core:network` | Generic API infrastructure, with no feature semantics |
| MVI Store / reducer / effects infrastructure | `:core:mvi` | Mandatory pattern for every feature |
| Theme tokens | `:core:design-tokens` | Used by CMP **and** native UIs |
| Loading / error / empty composables (CMP) | `:core:design-system` | Stateless CMP building blocks (Characters only. Episodes uses its own native equivalents) |
| Character DTO | **Characters only** | Domain-specific. Episodes shows character *counts* and IDs, not character models, so neither feature needs the other's model |
| Pagination state machine | Each feature owns a small private one at first. It gets extracted into `:core:paging` only if a third feature duplicates it (rule of three) | Avoid premature shared abstraction |
| Image loading (Coil) | **Characters only** | Episodes has no images, so it does not pay for Coil |

---

## 5. Library distribution (requirement 4.4 + mandatory §6)

### 5.1 Android

| Option | Assessment |
|---|---|
| AAR via KMP publication | KMP's `maven-publish` creates a root module (`feature-characters`) with Gradle Module Metadata plus platform variants (`feature-characters-android`, `-iosarm64`, …). Android hosts depend on the root coordinate and Gradle picks the Android variant. **Selected.** |
| Maven Local (`~/.m2`) | Fine for quick checks, but shared and global state. Kept as a convenience only. |
| File-based local repo | `mobile-kmp-poc/artifacts/maven/` simulates a private repository (Nexus, Artifactory, GitHub Packages). **Selected for the artifact workflow**, because it is reproducible and inspectable. |
| Private Maven repo | Production target: the same publication with a different repository URL and credentials. Proposed only. |
| Composite build (`includeBuild("../kmp-features")`) | **Selected for local development.** Gradle substitutes `com.example.kmp:feature-*` with the source projects, so edits show up on the next Android build. Toggled with `kmp.useLocalSources=true` in the host's `local.properties`. |
| Transitive deps | Feature POMs/modules declare `core-*`, Ktor, Compose MP and coroutines as runtime dependencies. Android's resolver dedupes them, so there is **no duplication** on Android. The BOM aligns feature versions. Conflict risk with host-side Compose/Ktor versions → R-06. |

**Recommendation: one artifact per feature and per core module**, plus a BOM:

```kotlin
implementation(platform("com.example.kmp:kmp-features-bom:1.0.0"))
implementation("com.example.kmp:feature-characters")   // 1.0.0 via BOM
implementation("com.example.kmp:feature-episodes")     // can be pinned separately: ...:feature-episodes:1.1.0
```

### 5.2 iOS: why not one XCFramework per feature

Each Kotlin/Native framework is a **closed world**. It embeds its own copy of the Kotlin runtime and GC, stdlib, coroutines, Ktor, **and the Compose and Skia runtime**. Consequences of shipping `CharactersKit.xcframework` and `EpisodesKit.xcframework` separately:

1. **Binary duplication**: Compose and Skiko get embedded twice. That is likely tens of MB.
2. **Type incompatibility**: `AnalyticsTracker` from framework A is a *different* ObjC class than the one from framework B, so the host must implement every contract twice and cannot pass objects between them.
3. **Two Kotlin runtimes in one process**: separate heaps and GCs, two Compose runtimes, duplicate `Dispatchers.Main`. This is technically possible but unsupported territory for Compose.
4. Symbol clashes when both are static frameworks.

| iOS option | Binary modularity | Independent versioning | Runtime selection | Verdict |
|---|---|---|---|---|
| Separate XCFramework per feature | yes | yes | yes | ❌ for Compose-based features (above) |
| Single umbrella exporting every feature | no | release-train only | flags only | ✅ simple, but every host pays for every feature |
| **Configurable umbrella** (feature set picked at build time) | per *host build* | release train + per-feature SemVer recorded in a manifest | flags + build-time inclusion | ✅ **Selected** |
| SPM binary target (wrapping the umbrella) | — | SPM version = umbrella version | — | ✅ **Selected** as the delivery mechanism |
| CocoaPods | — | — | — | ❌ CocoaPods trunk is being moved to read-only (announced for Dec 2026) and the ecosystem is consolidating on SPM. Not used |
| Direct `embedAndSignAppleFrameworkForXcode` | — | — | — | Only for source-based dev, which hosts **without** KMP source can't use. Replaced by the dev-framework script (§5.3) |

The configurable umbrella works like this:

```bash
./gradlew :distribution:ios-framework:assembleKmpFeaturesReleaseXCFramework -Pkmp.ios.features=characters,episodes
./gradlew :distribution:ios-framework:assembleKmpFeaturesReleaseXCFramework -Pkmp.ios.features=characters     # "iOS consumes only Characters"
```

Since the XCFramework is one umbrella, the **SwiftUI code of native-UI features** is delivered in the same Swift package:

```swift
// artifacts/spm/KmpFeatures/Package.swift (generated per feature set)
let package = Package(
  name: "KmpFeatures",
  platforms: [.iOS(.v17)],
  products: [
    .library(name: "CharactersFeatureUI", targets: ["CharactersFeatureUI"]),
    .library(name: "EpisodesFeatureUI",   targets: ["EpisodesFeatureUI"]),
  ],
  targets: [
    .binaryTarget(name: "KmpFeatures", path: "KmpFeatures.xcframework"),
    .target(name: "KmpFeaturesSupport", dependencies: ["KmpFeatures"]),          // tokens → SwiftUI, StoreBridge helpers
    .target(name: "CharactersFeatureUI", dependencies: ["KmpFeatures", "KmpFeaturesSupport"]),  // wrapper over the CMP VC
    .target(name: "EpisodesFeatureUI",   dependencies: ["KmpFeatures", "KmpFeaturesSupport"]),  // native SwiftUI screens
  ]
)
```

The `distribution/ios-framework` module adds `api(project(":features:$f"))` + `export(project(":features:$f"))` only for the selected features, plus the core contract modules. It generates a `KmpFeaturesManifest` (feature → version) and an `.xcconfig` with Swift compilation conditions (`KMP_FEATURE_CHARACTERS KMP_FEATURE_EPISODES`), so Swift code guards feature-specific calls with `#if KMP_FEATURE_EPISODES` and falls back to native screens.

**Static framework** (`isStatic = true`): linked into the app binary, with no dynamic-loader cost and no embedding step. This is the default recommendation for Compose MP.

If the selected feature set has **only native-UI features**, the umbrella doesn't include Compose MP (the native features don't depend on it in `commonMain`), and the binary shrinks significantly. We measure this in the POC: `features=characters,episodes` vs `features=episodes`.

### 5.3 Local development vs. production consumption

| | Android | iOS |
|---|---|---|
| **Local dev** (KMP source present) | composite build: change Kotlin → Run in Android Studio | `scripts/ios-dev-framework.sh` builds a **debug, simulator-only** framework (fast) into the same local SPM package the app already references, then you hit Run in Xcode. Optional Xcode pre-build action |
| **Artifact** (no KMP source) | `artifacts/maven` repo (or `mavenLocal()`), versions pinned in `libs.versions.toml` | `artifacts/spm/KmpFeatures/` local SPM package (`Package.swift` + `binaryTarget(path:)`) holding a versioned release XCFramework |
| **Production** (proposed) | private Maven repo | separate `kmp-features-spm` Git repo with `binaryTarget(url: …zip, checksum: …)`, tagged with SemVer |

Hosts **never** change source code between dev and artifact modes, only one property (Android) or which binary sits in the package (iOS).

---

## 6. Versioning and compatibility strategy

* **SemVer per published artifact.** `feature-characters`, `feature-episodes` and `core-*` each have their own version in `kmp-features/gradle.properties` (`kmp.version.characters=1.0.0`, …).
* **Release train for iOS.** The umbrella `KmpFeatures` version (e.g. `2026.12.0` or `1.0.0`) has a manifest listing the exact feature versions inside it. The BOM uses the same train version for Android.
* **Compatibility rules.** MAJOR = removed or changed public API symbol (caught by the ABI dump diff), or a behavioural contract change such as a new required event the host must handle. Adding an optional config parameter with a default or a new event subtype is MINOR. **New sealed event subtypes are breaking for exhaustive `when`** on Android, so hosts are told to keep an `else` branch, and new events count as MINOR by policy (documented in the contract KDoc).
* **Core modules.** A MAJOR bump in a core module forces a MAJOR bump of every feature exposing it via `api`.
* **Rollback.** Revert the host's pinned version (Android: one line in the catalog. iOS: the SPM version), or flip the host feature toggle to the native implementation **at runtime** without shipping a release.

---

## 7. Testing strategy (summary; details in the implementation plan)

| Level | Where | Shared? |
|---|---|---|
| DTO serialization against real API JSON fixtures | `features/*/src/commonTest` | shared (runs on JVM/Android host tests and iOS simulator) |
| Repository + `safeApiCall` error mapping with Ktor `MockEngine` | `commonTest` | shared |
| Use cases | `commonTest` | shared |
| MVI **reducers** (pure functions: State × Mutation → State) | `commonTest` | shared |
| MVI **Stores**: intent → state/effect sequences, pagination, search, retry (Turbine, `StandardTestDispatcher`) | `commonTest` | shared (the same tests cover CMP and native UI) |
| Episodes iOS bridge (observe/dispatch/close, cancellation) | `features/episodes/src/iosTest` | iOS-specific (Kotlin) |
| Episodes Jetpack Compose UI (state renders correctly, intents dispatched) | `features/episodes/src/androidHostTest` or instrumented (if an emulator is available) | Android-specific |
| Episodes SwiftUI (`@Observable` model maps state, `deinit` closes the Store) | XCTest in the Swift package | iOS-specific (Swift) |
| Public contract tests (config defaults, events emitted to `onEvent`, analytics forwarded) | `commonTest` | shared |
| Architecture rules | `architectureCheck` Gradle task | KMP build |
| ABI / public API dump | KGP ABI validation | KMP build |
| Android host smoke test (toggle ⇒ correct screen, shared feature renders) | `android-app/src/androidTest` (Compose UI test), executed only if an emulator is available | Android-specific |
| iOS host smoke test (feature VC instantiates, events reach host) | `ios-app` XCTest target | iOS-specific |

---

## 8. Unresolved questions and assumptions

1. **Native screens (decided in review).** Host screens are always native. Feature UI is chosen per feature: Characters = CMP, Episodes = native (Jetpack Compose + SwiftUI), both owned by `kmp-features`.
2. Swift Export (Kotlin → Swift without ObjC) is not used. ObjC export + the hand-written bridge are enough. Swift Export and SKIE get re-evaluated as native-UI features grow.
3. The Xcode project is generated from a checked-in spec (XcodeGen, if available or approved for install). Otherwise it is hand-authored. Either way, the result is a plain `.xcodeproj` with no dependency on the KMP project.
4. The group ID `com.example.kmp` and bundle IDs `com.example.mobilepoc.*` are placeholders.
5. Compose MP resources inside a static XCFramework distributed through SPM must be verified. Until then, strings and theme come in through contracts (R-12).
