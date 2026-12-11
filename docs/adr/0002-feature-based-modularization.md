# ADR-0002 — Feature-based multi-module modularization

* Status: Proposed
* Date: 2026-12-11

## Context
The KMP project must scale to dozens of features. It must let hosts adopt features independently and prevent coupling between features (mandatory requirement).

## Options
* A. A single `shared` module with feature packages: simple, but nothing enforces the boundaries, everything gets versioned together, and it turns into a dumping ground.
* B. **One Gradle KMP module per feature + a few purpose-named core modules.**
* C. B, with each feature further split into `api` / `impl` (or `data` / `domain` / `presentation` / `ui`) modules.

## Decision
B. Each feature (`:features:characters`, `:features:episodes`) is a real Gradle module with its own `build.gradle.kts`, source sets, dependencies and tests. Layers (`api`, `data`, `domain`, `presentation`, `ui`, `di`) are **packages**, and only `api` is public.
Core modules: `:core:mvi` (ADR-0010), `:core:network`, `:core:design-tokens` (pure-Kotlin theme tokens), `:core:design-system` (CMP components, used only by CMP features), `:core:analytics`. There is no generic `common` module.
Layers per feature: `api`, `data`, `domain`, `presentation` (MVI), and `ui` (CMP in `commonMain`, or native in `androidMain` + `swift/`, per ADR-0011).
Shared build configuration lives in `build-logic` convention plugins (`kmp.library`, `kmp.feature`, `kmp.publishing`, `kmp.architecture-check`).

Rules:
* features → core ✅. feature → feature ❌. core → feature ❌. KMP → host ❌. Distribution modules hold no logic.
* Cross-feature interaction is host-mediated through events (ADR-0004).

Enforcement: the `architectureCheck` task, `explicitApi()` strict mode, `internal` visibility, and ABI dumps.

## When to adopt option C (documented triggers)
* A feature must consume another feature's **contract** (e.g. Episodes needs a "character summary provider"). Introduce `:features:characters:api` and inject the implementation (dependency inversion).
* A feature grows large enough that its CMP UI or native UI deserves its own module (e.g. `:features:x:ui`), or a host needs its own UI on top of the feature's Store.
* Build times show that compile avoidance matters (public API changes ripple).

## Consequences
+ Adding a feature means a new module plus one `settings.gradle.kts` line. Existing features are untouched.
+ Removing a feature means deleting the module and dropping it from the distribution. Other features still compile.
+ Each feature has its own tests and artifact version.
− More modules to configure (mitigated by convention plugins).
