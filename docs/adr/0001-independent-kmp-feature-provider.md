# ADR-0001 — Independent KMP project as a shared feature provider

* Status: Proposed
* Date: 2026-12-11

## Context
Two mature native apps exist (Android/Compose, iOS/SwiftUI). We want to adopt KMP incrementally, feature by feature, without a rewrite and without coupling both teams to one build.

## Options
1. Migrate the Android app into a KMP project (the app becomes a KMP target).
2. Add KMP modules inside the Android project, with iOS consuming frameworks built from the Android repo.
3. Create an independent `kmp-features` project. Android consumes Maven artifacts and iOS consumes an XCFramework.

## Decision
Option 3. The three projects sit in one workspace for convenience. Each has its own build (Gradle wrapper / Xcode project) and could move to its own Git repository unchanged. Hosts consume the KMP project **only** as an external library. The KMP project never references a host.

## Consequences
+ Independent release cycles, team autonomy, low-risk rollback, fast host builds (binaries only).
+ Hosts can adopt features at different times.
− A public contract surface must be designed, versioned and maintained.
− A local dev loop has to be built (composite build, dev framework script).
− iOS carries the Kotlin + Compose runtime (binary size).
