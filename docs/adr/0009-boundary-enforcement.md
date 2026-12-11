# ADR-0009 — Enforcing architectural boundaries in the build

* Status: Proposed
* Date: 2026-12-11

## Decision
1. `kotlin { explicitApi() }` (strict) in every KMP module: every public declaration must be deliberate.
2. Only `api/` packages contain public declarations. Everything else is `internal`.
3. Gradle `api(...)` only for core modules whose types appear in public contracts (`core:analytics`, `core:design-tokens`). `implementation(...)` for everything else (`core:mvi`, `core:network`, `core:design-system`, Ktor, Coil).
4. The `architectureCheck` task (convention plugin) runs as part of `check` and fails on:
   * `:features:*` → `:features:*`
   * `:core:*` → `:features:*`
   * `:core:design-system` → `:core:network`
   * any Kotlin source under `distribution/*`
   * a native-UI feature (`kmp.feature.native-ui`) depending on `:core:design-system` or Compose MP in `commonMain`
   * a feature without `:core:mvi` (MVI is mandatory)
5. ABI validation of each published module.
6. The K/N umbrella `export`s only public-contract modules.
7. Native-UI MVI types are public only under `RequiresOptIn(level = ERROR)`.

## Alternatives
Konsist/ArchUnit-style source tests: a useful addition for package-level rules (e.g. `ui` must not import `data`). Proposed as a follow-up. The Gradle-level check covers the mandatory module rules without extra dependencies.
