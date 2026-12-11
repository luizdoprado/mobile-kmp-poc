# ADR-0006 — Android distribution: per-feature Maven artifacts + BOM, composite build for development

* Status: Proposed
* Date: 2026-12-11

## Decision
* Every feature and core module is published as its own KMP Maven publication (root module + `-android` variant with Gradle module metadata). Group `com.example.kmp`. Artifacts: `feature-characters`, `feature-episodes`, `core-mvi`, `core-network`, `core-design-tokens`, `core-design-system`, `core-analytics`. The Android artifact of a native-UI feature (Episodes) already includes its Jetpack Compose UI (`androidMain`).
* A `kmp-features-bom` (java-platform) aligns tested combinations. Hosts may override a single feature version.
* POC artifact repository: file-based `artifacts/maven/` (simulates a private repository). `publishToMavenLocal` also works.
* Local development: `android-app/settings.gradle.kts` does `includeBuild("../kmp-features")` with dependency substitution **only** when `kmp.useLocalSources=true` (set in `local.properties`). By default the host resolves versioned artifacts and builds without the KMP source.

## Why not a single "all features" AAR
Android dedupes transitive dependencies, so per-feature artifacts cost nothing at runtime. They enable per-feature versioning and selective adoption, which an aggregate AAR would prevent.

## Consequences
+ Selective adoption: `implementation("com.example.kmp:feature-characters:1.0.0")`.
− Host and library must agree on Compose/Kotlin major versions (R-06).
