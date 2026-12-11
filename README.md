# mobile-kmp-poc — Incremental Kotlin Multiplatform adoption in existing native apps

> **Status: Phase One (architecture analysis), revision 2 — awaiting review.** No implementation code exists yet.
> This README will be completed in Phase Two with prerequisites, build, publish, consume and integration instructions.

## What this POC validates

An **independent, feature-modular Kotlin Multiplatform project** (`kmp-features`) that ships complete features to two **independent native apps**. Every feature follows **MVI**, and its UI is chosen per feature:

* **CMP UI**: one Compose Multiplatform UI for both platforms (POC: **Characters**).
* **Native UI**: shared MVI logic, with a Jetpack Compose UI on Android and a SwiftUI UI on iOS, both owned by the feature inside `kmp-features` (POC: **Episodes**).

The host apps:

* `android-app`: Kotlin, Jetpack Compose, Material 3. All host screens are native Compose.
* `ios-app`: Swift, SwiftUI. All host screens are native SwiftUI.

Hosts consume features as **versioned binaries** (Maven artifacts / an XCFramework via SPM). They stay in control of navigation and can switch any shared feature back to its legacy native implementation with a host-owned feature toggle.

## Planned structure

```
mobile-kmp-poc/
├── android-app/      native Android host (independent Gradle build)
├── ios-app/          native iOS host (independent Xcode project)
├── kmp-features/     independent KMP build: core/*, features/{characters,episodes}, distribution/*
├── artifacts/        simulated Maven + SPM repositories
├── scripts/          build / publish scripts
├── docs/             architecture analysis, diagrams, risks, ADRs, plan
└── README.md
```

## Documentation

| Document | Contents |
|---|---|
| [docs/01-architecture-analysis.md](docs/01-architecture-analysis.md) | Environment, versions, adoption strategies, MVI, UI strategy per feature (CMP vs native), public contracts, modularization, distribution, versioning, testing |
| [docs/02-architecture-diagrams.md](docs/02-architecture-diagrams.md) | Mermaid diagrams (dev time + production time) |
| [docs/03-risks-and-limitations.md](docs/03-risks-and-limitations.md) | Risks with mitigations |
| [docs/adr/](docs/adr/README.md) | ADR-0001 … ADR-0011 |
| [docs/04-implementation-plan.md](docs/04-implementation-plan.md) | Phase Two milestones, scenario matrix, tests, scripts, CI proposal |

## Key decisions (summary)

1. Independent KMP project as the feature provider (ADR-0001).
2. One Gradle module per feature. Core modules limited to `mvi`, `network`, `design-tokens`, `design-system` (CMP) and `analytics`. No feature↔feature dependencies, enforced by a Gradle `architectureCheck` (ADR-0002, ADR-0009).
3. MVI is mandatory (`:core:mvi`, ADR-0010). UI strategy is chosen per feature (CMP or native Jetpack Compose + SwiftUI), always owned by the feature, with an identical host contract (ADR-0011, supersedes ADR-0003).
4. Minimal public contract per feature: config + dependencies + sealed events + one entry point per platform (ADR-0004).
5. Manual constructor DI, no DI framework leaking to hosts (ADR-0005).
6. Android: one Maven artifact per feature + BOM, composite build for local dev (ADR-0006).
7. iOS: one **configurable umbrella** static XCFramework distributed via an SPM binary target. Not one framework per feature, because of duplicated Kotlin/Compose runtimes and incompatible types (ADR-0007).
8. SemVer + ABI validation + runtime-toggle / version-pin rollback (ADR-0008).
