# 02 — Architecture Diagrams (Mermaid)

All diagrams render on GitHub, GitLab and most IDE Markdown previews.

## 1. High-level architecture: three independent projects (production time)

```mermaid
flowchart LR
  subgraph KMP["kmp-features (independent Gradle build)"]
    CORE["core modules<br/>mvi · network · design-tokens · design-system · analytics"]
    FEAT["feature modules<br/>characters (CMP UI) · episodes (native UI) · (locations)"]
    DIST["distribution<br/>ios-framework · bom"]
    FEAT --> CORE
    DIST --> FEAT
  end

  subgraph REPO["Artifact repositories"]
    MVN[("Maven repo<br/>feature-*, core-*, bom")]
    SPM[("SPM package<br/>KmpFeatures.xcframework<br/>+ feature SwiftUI targets")]
  end

  subgraph AND["android-app (independent Gradle build)"]
    AN["Native Compose screens<br/>Home · Settings · Native lists"]
    AH["Feature destinations<br/>@Composable entry points"]
  end

  subgraph IOS["ios-app (independent Xcode project)"]
    IN["Native SwiftUI screens<br/>Home · Settings · Native lists"]
    IH["Feature destinations<br/>SwiftUI entry views from SPM"]
  end

  CORE & FEAT -- "publish AAR + module metadata" --> MVN
  DIST -- "assemble XCFramework" --> SPM
  MVN -- "implementation(...)" --> AND
  SPM -- "binaryTarget" --> IOS
```

## 1b. Development-time architecture (KMP source available)

```mermaid
flowchart LR
  subgraph WS["mobile-kmp-poc workspace"]
    KMP["kmp-features sources"]
    AND["android-app"]
    IOS["ios-app"]
    PKG["artifacts/spm/KmpFeatures<br/>(local SPM package)"]
  end
  KMP -- "includeBuild + dependency substitution<br/>(kmp.useLocalSources=true)" --> AND
  KMP -- "scripts/ios-dev-framework.sh<br/>debug, simulator-only" --> PKG
  PKG -- "local package reference" --> IOS
```

## 2. Project and module dependency graph

```mermaid
flowchart TB
  subgraph HOSTS["Host applications"]
    A["android-app"]
    I["ios-app"]
  end
  subgraph DIST["distribution"]
    BOM[":distribution:bom"]
    UMB[":distribution:ios-framework<br/>(umbrella KmpFeatures)"]
  end
  subgraph FEATURES["features"]
    CH[":features:characters"]
    EP[":features:episodes"]
    LO[":features:locations<br/>(future)"]
  end
  subgraph CORE["core"]
    MVI[":core:mvi"]
    NET[":core:network"]
    TOK[":core:design-tokens"]
    DS[":core:design-system (CMP)"]
    AN[":core:analytics"]
  end
  SPMUI["Swift targets<br/>CharactersFeatureUI · EpisodesFeatureUI"]

  A -->|"Maven: feature-characters, feature-episodes"| CH
  A --> EP
  A -.->|platform| BOM
  I -->|"SPM products"| SPMUI
  SPMUI --> UMB
  UMB -->|"api + export (selected)"| CH
  UMB -->|"api + export (selected)"| EP
  UMB -->|"api + export"| AN
  UMB -->|"api + export"| TOK
  CH -->|api| AN
  CH -->|api| TOK
  CH -->|implementation| MVI
  CH -->|implementation| DS
  CH -->|implementation| NET
  EP -->|api| AN
  EP -->|api| TOK
  EP -->|implementation| MVI
  EP -->|implementation| NET
  LO -.-> MVI
  LO -.-> NET
  LO -.-> TOK
  LO -.-> AN
  DS -->|api| TOK
```

## 2b. Allowed vs. prohibited dependencies

```mermaid
flowchart LR
  F1["feature X"] -- "✅ allowed" --> C["core module"]
  D["distribution"] -- "✅ allowed (aggregate only)" --> F1
  H["host app"] -- "✅ allowed (public API)" --> F1
  H -- "✅ allowed (contracts)" --> C

  F1 -. "❌ feature → feature" .-> F2["feature Y"]
  C -. "❌ core → feature" .-> F1
  F1 -. "❌ KMP → host" .-> H
  D -. "❌ business logic in distribution" .-> D
  C -. "❌ design-system → network" .-> C2["core:network"]
  NF["native-UI feature commonMain"] -. "❌ → core:design-system / Compose MP" .-> DSY["core:design-system"]

  linkStyle 4,5,6,7,8,9 stroke:#d33,stroke-width:2px
```

Enforcement: `architectureCheck` Gradle task (runs on `check`), `explicitApi()` strict mode, ABI dump validation, K/N export list.

## 3. Internal architecture of the KMP project

```mermaid
flowchart TB
  subgraph BL["build-logic (included build)"]
    P1["kmp.library"]
    P2["kmp.feature"]
    P3["kmp.publishing"]
    P4["kmp.architecture-check"]
  end
  subgraph CORE
    MVI["core:mvi<br/>Store · BaseStore · StoreHolder<br/>iOS StoreBridge helper"]
    NET["core:network<br/>HttpClientFactory · NetworkConfig<br/>DataError · safeApiCall · PageInfoDto"]
    TOK["core:design-tokens<br/>KmpThemeConfig (pure Kotlin)"]
    DS["core:design-system (CMP)<br/>KmpTheme · LoadingView · ErrorView · EmptyView"]
    AN["core:analytics<br/>AnalyticsTracker · AnalyticsEvent · KmpLogger"]
  end
  subgraph FEATURES
    CH["features:characters<br/>CMP UI"]
    EP["features:episodes<br/>native UI + swift/"]
  end
  subgraph DIST["distribution"]
    UMB["ios-framework"]
    BOM["bom"]
  end
  BL -. "applied by" .-> CORE & FEATURES & DIST
  CH --> MVI & NET & DS & TOK & AN
  EP --> MVI & NET & TOK & AN
  DS --> TOK
  UMB --> CH & EP
  BOM -. "constraints" .-> CH & EP & MVI & NET & TOK & DS & AN
```

## 3b. MVI in every feature (independent of UI)

```mermaid
flowchart LR
  UI["UI<br/>CMP · Jetpack Compose · SwiftUI"] -- "Intent" --> ST["Store"]
  ST --> PR["Processor<br/>(use cases, analytics)"]
  PR -- "Mutation" --> RD["Reducer<br/>(pure function)"]
  RD -- "new State" --> SF["StateFlow of State<br/>(immutable)"]
  SF -- "render" --> UI
  PR -- "Effect" --> EF["Effects channel"]
  EF -- "internal navigation" --> UI
  EF -- "XxxFeatureEvent" --> HOST["onEvent → host"]
```

## 3c. Internal architecture: CMP-UI feature (Characters)

```mermaid
flowchart TB
  subgraph PUBLIC["api/ (public)"]
    CFG["CharactersFeatureConfig"]
    DEP["CharactersFeatureDependencies"]
    EVT["CharactersFeatureEvent (sealed)"]
    EA["@Composable CharactersFeature()<br/>(commonMain)"]
    EI["CharactersViewController()<br/>(iosMain)"]
  end
  subgraph INTERNAL["internal (commonMain)"]
    DI["di/CharactersGraph"]
    UI["ui/ CMP screens + internal back stack"]
    PRES["presentation/ MVI<br/>State · Intent · Mutation · Effect · Reducer · Store"]
    DOM["domain/ models · use cases · Repository interface"]
    DATA["data/ RepositoryImpl · Api (Ktor) · DTOs"]
  end
  SWIFT["SPM: CharactersFeatureUI<br/>CharactersFeatureView (UIViewControllerRepresentable)"]
  SWIFT --> EI
  EA & EI --> DI
  EA & EI --> UI --> PRES --> DOM
  DATA -. implements .-> DOM
  DI --> PRES & DATA
```

## 3d. Internal architecture: native-UI feature (Episodes)

```mermaid
flowchart TB
  subgraph COMMON["commonMain"]
    API["api/ (public)<br/>EpisodesFeatureConfig · Dependencies · EpisodesFeatureEvent"]
    PRES["presentation/ MVI<br/>public under @EpisodesUiApi (opt-in)"]
    DOM["domain/ (internal)"]
    DATA["data/ (internal)"]
    DI["di/EpisodesGraph (internal)"]
  end
  subgraph ANDROID["androidMain"]
    AE["@Composable EpisodesFeature() (public)"]
    AUI["ui/ Jetpack Compose + Material 3 (internal)"]
  end
  subgraph IOSK["iosMain (Kotlin)"]
    BR["EpisodesListStoreBridge · EpisodeDetailStoreBridge<br/>observe · dispatch · close"]
    FAC["EpisodesFeatureFactory (public)"]
  end
  subgraph SWIFT["features/episodes/swift → SPM target EpisodesFeatureUI"]
    SV["EpisodesFeatureView (public SwiftUI)"]
    OM["@Observable EpisodesListModel / EpisodeDetailModel"]
    SUI["SwiftUI screens · NavigationStack destinations"]
  end
  AE --> AUI --> PRES
  AE --> DI
  SV --> SUI --> OM --> BR --> PRES
  SV --> FAC --> DI
  PRES --> DOM
  DATA -. implements .-> DOM
  DI --> PRES & DATA
```

## 4. Android feature integration flow

```mermaid
sequenceDiagram
  participant U as User
  participant H as Home (native Compose)
  participant FF as FeatureFlags (host)
  participant NAV as Host NavDisplay (Navigation 3)
  participant F as CharactersFeature (shared)
  participant N as Native screen (host)

  U->>H: tap "Characters"
  H->>FF: isSharedCharactersEnabled?
  alt shared enabled
    H->>NAV: navigate("shared/characters")
    NAV->>F: CharactersFeature(config, deps, onEvent)
    U->>F: search, paginate, open details
    F-->>NAV: onEvent(OpenNativeShare(id))
    NAV->>N: navigate("native/share/{id}")
    N-->>NAV: popBackStack()
    U->>F: tap close
    F-->>NAV: onEvent(Close)
    NAV->>H: popBackStack() — ViewModels cleared
  else native (rollback)
    H->>NAV: navigate("native/characters")
  end
  Note over NAV,F: Episodes follows the same flow: EpisodesFeature() is Jetpack Compose from androidMain, but the host integrates it the same way
```

## 5. iOS feature integration flow

### 5a. CMP-UI feature (Characters)

```mermaid
sequenceDiagram
  participant U as User
  participant H as HomeView (SwiftUI)
  participant R as Router (NavigationPath)
  participant W as CharactersFeatureView (SPM)
  participant K as CharactersViewController (Kotlin/CMP)
  participant N as Native SwiftUI screen (host)

  U->>H: tap "Characters"
  H->>R: append(.characters) — flag decides shared/legacy
  R->>W: body → makeUIViewController()
  W->>K: CharactersViewController(config, deps, onEvent)
  U->>K: browse inside the Compose UI
  K-->>W: onEvent(OpenNativeShare)
  W-->>R: event closure → append(.share(id))
  R->>N: push native screen
  K-->>W: onEvent(Close)
  W-->>R: removeLast() — VC deallocated, Store closed
```

### 5b. Native-UI feature (Episodes)

```mermaid
sequenceDiagram
  participant U as User
  participant R as Router (NavigationPath)
  participant V as EpisodesFeatureView (SPM, SwiftUI)
  participant M as EpisodesListModel (@Observable)
  participant B as EpisodesListStoreBridge (Kotlin)
  participant S as EpisodesListStore (Kotlin MVI)

  R->>V: append(.episodes)
  V->>M: init(factory) on appear
  M->>B: observe(onState, onEffect)
  B->>S: collect state/effects on Dispatchers.Main
  M->>B: dispatch(Load)
  B->>S: dispatch(Load) → Processor → Reducer
  S-->>B: State(items, isLoading=false)
  B-->>M: onState(state) → SwiftUI re-renders
  U->>V: tap episode → navigationDestination (native push)
  U->>V: tap character in detail
  S-->>M: Effect OpenCharacter(id)
  M-->>R: onEvent(OpenCharacter) → host decides (Characters shared/legacy)
  U->>R: back (native swipe)
  R-->>M: view removed → deinit → bridge.close() → scope cancelled
```

## 6. Communication between shared features and native hosts

```mermaid
flowchart LR
  subgraph HOST["Host app"]
    CFG["Config<br/>(baseUrl, initialQuery, strings)"]
    THEME["Theme mapper<br/>Material/Assets → KmpThemeConfig"]
    ANA["Analytics impl<br/>(implements AnalyticsTracker)"]
    ROUTER["Navigation owner<br/>(Navigation 3 NavDisplay / NavigationStack)"]
    FLAGS["Feature flags"]
  end
  subgraph FEATURE["Shared feature (public API)"]
    ENTRY["Entry point"]
    EVENTS["Event stream<br/>Close · OpenEpisode · OpenNativeShare"]
    TRACK["AnalyticsTracker.track()"]
  end
  FLAGS -- "decides whether to open" --> ENTRY
  CFG --> ENTRY
  THEME --> ENTRY
  ANA -. "injected" .-> ENTRY
  ENTRY --> EVENTS --> ROUTER
  ENTRY --> TRACK --> ANA
```

## 7. Library build and distribution pipeline

```mermaid
flowchart LR
  SRC["kmp-features source<br/>(tag v1.2.0)"] --> CHK["check<br/>architectureCheck · ABI check<br/>allTests (JVM + iOS sim)"]
  CHK --> PUBA["publishAllPublicationsTo<br/>Maven repo"]
  CHK --> XCF["assembleKmpFeaturesReleaseXCFramework<br/>-Pkmp.ios.features=..."]
  XCF --> ZIP["zip + swift package compute-checksum"]
  ZIP --> SPMR["kmp-features-spm repo<br/>Package.swift (url + checksum), tag 1.2.0"]
  PUBA --> MVN[("Maven repo")]
  MVN --> AC["android-app CI<br/>bump version → build → UI smoke tests"]
  SPMR --> IC["ios-app CI<br/>bump package → build → XCTest"]
```

## 7b. Android feature-level distribution

```mermaid
flowchart TB
  subgraph Published["Published artifacts (independent versions)"]
    BOM["kmp-features-bom:2026.12.0"]
    FC["feature-characters:1.2.0<br/>(+ -android variant)"]
    FE["feature-episodes:1.0.3"]
    CN["core-network:1.1.0"]
    CD["core-design-system:1.0.0"]
    CA["core-analytics:1.0.0"]
  end
  BOM -. constraints .-> FC & FE & CN & CD & CA
  FC --> CN & CD & CA
  FE --> CN & CD & CA
  APP["android-app<br/>implementation(platform(bom))<br/>implementation(feature-characters)<br/>implementation(feature-episodes)"] --> BOM & FC & FE
  NOTE["Gradle dedupes core-* / Ktor / Compose<br/>→ single copy in the APK"]
  APP -.- NOTE
```

## 7c. iOS framework aggregation and distribution

```mermaid
flowchart TB
  PROP["-Pkmp.ios.features=characters,episodes"] --> UMB
  subgraph UMB["distribution:ios-framework (umbrella)"]
    EXP["export(core:analytics, core:design-tokens)<br/>export(features:characters)<br/>export(features:episodes)"]
    MAN["generated KmpFeaturesManifest<br/>+ KmpFeatures.xcconfig (KMP_FEATURE_*)"]
  end
  UMB --> LINK["Kotlin/Native link<br/>ONE runtime · ONE Compose/Skia copy (if any CMP feature)"]
  LINK --> DEV["iosArm64 framework"]
  NOTE2["features=episodes only<br/>→ no Compose/Skia linked"]
  LINK -.- NOTE2
  LINK --> SIM["iosSimulatorArm64 framework"]
  DEV & SIM --> XC["KmpFeatures.xcframework (static)"]
  XC --> PKG["SPM package KmpFeatures<br/>binaryTarget + KmpFeaturesSupport<br/>+ CharactersFeatureUI + EpisodesFeatureUI<br/>(Swift sources copied from features/*/swift for the selected set)"]
  PKG --> APP["ios-app<br/>#35;if KMP_FEATURE_EPISODES … #35;else legacy native"]

  BAD["❌ CharactersKit.xcframework + EpisodesKit.xcframework<br/>= 2 Kotlin runtimes, 2 Compose runtimes,<br/>incompatible AnalyticsTracker types"]
```

## 8. Incremental migration roadmap

```mermaid
flowchart LR
  S0["Stage 0<br/>Native only"] --> S1["Stage 1<br/>Android adopts shared Characters<br/>iOS stays native<br/>(flags: A=on, I=off)"]
  S1 --> S2["Stage 2<br/>Both platforms on shared Characters"]
  S2 --> S3["Stage 3<br/>Android adds shared Episodes<br/>iOS umbrella = characters only"]
  S3 --> S4["Stage 4<br/>Both on Characters + Episodes<br/>native code deleted after N releases"]
  S4 --> S5["Stage 5<br/>New feature Locations<br/>built shared-first"]
  S2 -. "rollback: flag off → native" .-> S1
  S3 -. "rollback: pin previous version" .-> S2
```

```mermaid
gantt
  title Feature adoption per platform (illustrative)
  dateFormat  YYYY-MM
  section Android
  Characters shared (rollout 10→100%) :a1, 2027-01, 2M
  Episodes shared                     :a2, after a1, 2M
  section iOS
  Characters native                   :i0, 2027-01, 2M
  Characters shared                   :i1, after i0, 2M
  Episodes shared                     :i2, after i1, 2M
```
