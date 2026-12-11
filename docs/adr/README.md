# Architecture Decision Records

| ADR | Title | Status |
|---|---|---|
| [0001](0001-independent-kmp-feature-provider.md) | Independent KMP project as a shared feature provider | Proposed |
| [0002](0002-feature-based-modularization.md) | Feature-based multi-module modularization | Proposed |
| [0003](0003-shared-full-feature-with-logic-boundary.md) | Shared full feature (Compose MP) with a logic-sharing boundary | Superseded by 0011 |
| [0004](0004-feature-public-contract-and-host-communication.md) | Feature public contract and host communication | Proposed |
| [0005](0005-dependency-injection.md) | Dependency injection: manual constructor injection | Proposed |
| [0006](0006-android-distribution.md) | Android distribution: per-feature Maven artifacts + BOM | Proposed |
| [0007](0007-ios-distribution.md) | iOS distribution: configurable umbrella static XCFramework via SPM | Proposed |
| [0008](0008-versioning-and-compatibility.md) | Versioning, compatibility and rollback | Proposed |
| [0009](0009-boundary-enforcement.md) | Enforcing architectural boundaries in the build | Proposed |
| [0010](0010-mvi-presentation-architecture.md) | MVI as the mandatory presentation architecture | Proposed |
| [0011](0011-ui-strategy-per-feature.md) | UI strategy per feature: CMP or native, owned by the feature | Proposed |

All move to **Accepted** once Phase One is approved. Superseded ADRs stay in the folder with a link to their replacement.
