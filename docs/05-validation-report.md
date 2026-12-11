# 05 — Validation report

This report separates what was **executed** in this environment from what is only **proposed**.
Nothing below is marked executed unless it was actually run.

Environment: macOS 26.7.3 (Apple Silicon), JDK 21 (JBR), Gradle 9.9.3 wrapper, Kotlin 2.5.0, CMP 1.13.0, AGP 9.5.3,
Xcode 27.2 / Swift 6.4.2, Android emulator (Pixel 7 Pro AVD), iOS Simulator iPhone 17 Pro (iOS 26.4). Date: 2026-12-11.

## 1. Executed

### 1.1 kmp-features: `./gradlew check`

The command was run through `scripts/publish-android.sh`, which then published. Test results:

| Module | Android host (JVM) | iOS simulator (arm64) |
|---|---|---|
| core:analytics | 1 passed | 1 passed |
| core:design-tokens | 2 passed | 2 passed |
| core:mvi | 5 passed | 5 passed |
| core:network | 6 passed | 6 passed |
| features:characters | 18 passed | 18 passed |
| features:episodes | 9 passed | 11 passed (+2 Swift-bridge tests, iosTest) |
| **Total** | **41 passed, 0 failed** | **43 passed, 0 failed** |

`architectureCheck`: 12 modules, 0 violations.

**Negative test (executed during M1–M3, then reverted):** temporarily adding forbidden dependencies made the check fail with R1 (feature → feature) and R6 (native-UI feature depending on Compose Multiplatform). After the revert, the check went back to 0 violations.

### 1.2 Distribution

| Item | Result |
|---|---|
| Maven publication of every module + `kmp-features-bom` to `artifacts/maven` | ✅ Gradle module metadata points to the `-android` / `-iosarm64` / … platform artifacts |
| Release XCFramework `KmpFeatures` (static, ios-arm64 + ios-arm64_x86_64-simulator) | ✅ built |
| Generated Swift package (`artifacts/spm/KmpFeatures`) compiled with `xcodebuild` | ✅ BUILD SUCCEEDED for each feature set below |
| Release zip + SwiftPM checksum + `Package.swift.remote` (`artifacts/spm-release/`) | ✅ generated (not uploaded anywhere) |

**Umbrella size per feature set** (`scripts/measure-ios-feature-sets.sh`; static framework binary, ios-arm64 slice, release):

| Feature set | Static framework | Swift package build |
|---|---|---|
| characters,episodes | 114 MB | BUILD SUCCEEDED |
| characters | 114 MB | BUILD SUCCEEDED |
| episodes | 13 MB | BUILD SUCCEEDED |

**Reading the numbers:**
- These are the sizes of the *static library archives*, before the app's linker dead-strips them. They are not app-size increases.
- Compose Multiplatform plus Skia account for almost all of the size. The native-UI feature (Episodes: Kotlin runtime, Ktor, MVI) costs about a tenth of it. This is the measured basis for the per-feature UI decision (ADR-0011, risk R-16).
- For reference, the Debug simulator `MobilePoc.app` measured 41 MB with both features and 40 MB with Characters only. It was not measured in Release on a device.

### 1.3 Hosts built without the KMP sources

The `kmp-features/` directory was renamed so that neither host could see the KMP sources. Both hosts were then built from `artifacts/` only:

| Host | Command | Result |
|---|---|---|
| android-app | `./gradlew clean :app:assembleDebug :app:testDebugUnitTest --no-build-cache` | ✅ BUILD SUCCESSFUL, 46/46 tasks executed (none from cache), 4 unit tests passed |
| ios-app | `xcodebuild … test` (fresh DerivedData) | ✅ TEST SUCCEEDED, 7 XCTests passed |

### 1.4 Local development workflow

| Platform | Result |
|---|---|
| Android | `./gradlew :app:assembleDebug -Pkmp.useLocalSources=true` printed "using LOCAL SOURCES from ../kmp-features (composite build)" and compiled `:kmp-features:features:characters` and `:episodes` from source: ✅ |
| iOS | `scripts/ios-dev-framework.sh` (debug, simulator-only framework into the same local package): the script exists and shares its code path with `build-xcframework.sh`. ⚠️ Its Xcode edit-run loop was not timed separately. |

### 1.5 Manual smoke test: Android emulator (Pixel 7 Pro)

| Flow | Result |
|---|---|
| Native Compose Home → shared **Characters** (CMP): list, images, pagination | ✅ |
| Character detail → **Share** emits `OpenNativeShare` → host opens its native Share screen → Back returns to the feature's detail | ✅ (after the fix in §3) |
| Character detail → episode chip emits `OpenEpisode` → host routes to shared **Episodes** (native Jetpack Compose) opened at that episode | ✅ |
| Episodes detail → character emits `OpenCharacter` → host opens its native legacy character detail | ✅ |
| Episodes list pagination (scrolled to S05E10, page 3) | ✅ |
| Feature **Close** event → host pops back to Home | ✅ |
| Settings: Characters toggle off → Home shows "Legacy native implementation" and opens the legacy list. Episodes still shared | ✅ |
| Dark theme, Orange accent and Português passed to the shared Episodes feature ("Episódios", "Fechar", orange accent, dark surface) | ✅ |
| Analytics forwarded to the host: Logcat `HostAnalytics` lines and the Profile screen list | ✅ |

### 1.6 Manual smoke test: iOS Simulator (iPhone 17 Pro, iOS 26.4)

| Flow | Result |
|---|---|
| SwiftUI Home → shared **Characters** (CMP inside SwiftUI): list with images | ✅ |
| Character detail → Share → native SwiftUI Share screen → back keeps the CMP detail | ✅ |
| Episode chip → host routes to shared **Episodes** rendered in **native SwiftUI**, opened at S01E10 | ✅ |
| Episodes detail → character → host's native legacy character detail | ✅ |
| **Characters-only build** (`build-xcframework.sh release characters`, unchanged Xcode project): Home shows Episodes as "Legacy native implementation". 6 XCTests passed (the Episodes bridge test is compiled out) | ✅ |

### 1.7 Migration scenarios

| Scenario | How it was demonstrated | Status |
|---|---|---|
| Android uses shared Characters while iOS stays native | Per-host runtime toggles (Android Characters on; iOS Characters off → legacy) and routing unit tests in both hosts | ✅ toggles exercised on Android; iOS routing covered by XCTest |
| Both platforms use shared Characters | Exercised on the emulator and the simulator | ✅ |
| Android uses Characters + Episodes | Exercised on the emulator, including cross-feature navigation through the host | ✅ |
| iOS consumes only Characters | Characters-only umbrella, unchanged app, automatic legacy fallback | ✅ |
| One shared feature disabled, others unaffected | Android: Characters off / Episodes on, on the emulator; unit tests in both hosts | ✅ |

### 1.8 Android host on Navigation 3

The host's navigation moved from navigation-compose to Navigation 3: `navigation3` 1.2.2 and `lifecycle-viewmodel-navigation3` 2.11.1. The shared features were not changed. Executed on the emulator:

| Check | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest` (5 tests, including the round-trip serialization of the `Route` keys) | ✅ |
| System back: Share → feature detail → feature list (the feature's own back handler wins) → host Home | ✅ |
| Popping a shared feature clears its entry-scoped ViewModel (the feature logged `feature scope cleared`) | ✅ |
| Back stack survives a configuration change (rotation while on the shared Episodes detail) | ✅ |
| Process-death restoration | ⚠️ not executed (the keys are `@Serializable` and round-trip in the unit test) |

## 2. Proposed only (not executed)

* **CI/CD** (`ci/*.yml`, GitHub Actions): never run. The commands they call were run locally (see above).
* **Remote artifact hosting:** a Maven repository with credentials, upload of the XCFramework zip, and a `kmp-features-spm` repository tagged per version. Only the local equivalents and the remote `Package.swift` template were produced.
* **Renovate/Dependabot bump PRs** and ABI validation (binary-compatibility dumps) (ADR-0008).
* **Release-mode app size on a physical device**, startup time, and memory measurements.
* **UI automation** (Espresso / XCUITest): the smoke tests above were manual, driven by adb and the simulator tooling.

## 3. Issues found and fixed during validation

| Issue | Fix |
|---|---|
| A feature's internal back stack was lost when the host pushed a native screen (Share), because Back returned to the list | The back stack now lives in the feature-scoped ViewModel (Characters and Episodes). Re-verified on both platforms |
| iOS `KMP_FEATURE_*` conditions were ignored: XcodeGen's `DEBUG` preset overrode the project-level xcconfig | The generated xcconfig now defines `KMP_FEATURE_CONDITIONS`, and the targets append it with `$(inherited)`. The XCTest `testManifestMatchesCompilationConditions` guards this |
| The swift package dropped the products of unlinked features, which would change the host's Xcode project | Every feature product is always declared; unlinked features get an empty placeholder target |
| Android emulator first run: shared feature showed a network error | Environmental: the long-running emulator had stale DNS (the host could reach the API). Resolved by restarting the emulator. The shared feature reported `characters_load_failed {error=Network}` through host analytics, as designed |

## 4. Known cosmetic gaps (not fixed)

* iOS Home: the subtitles inside `Button` rows take the accent tint instead of the secondary color.
* CMP screens on iOS: the bottom safe-area inset is not given a matching background, so a thin band separates the content from the home indicator.
