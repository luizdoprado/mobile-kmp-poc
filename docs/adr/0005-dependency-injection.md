# ADR-0005 — Dependency injection: manual constructor injection

* Status: Proposed
* Date: 2026-12-11

## Options
| Option | Pros | Cons |
|---|---|---|
| Constructor injection only | Testable, zero deps | Wiring has to live somewhere |
| **Manual DI (per-feature graph object)** | Explicit, compile-time safe, zero deps, no global state | Boilerplate grows with very large features |
| Koin 4.2 | Popular in KMP, multiplatform | A global `startKoin` inside a *library* conflicts with hosts that already use Koin/Hilt. Isolated contexts are possible but add API and runtime cost. Runtime resolution errors. An extra transitive dependency forced on hosts |
| kotlin-inject / Metro | Compile-time DI | KSP/compiler plugin setup on every target, which is overkill for 2 features |

## Decision
Classes take dependencies through constructors. Each feature has an `internal class XxxGraph(config, dependencies)` that wires `HttpClient → Api → Repository → UseCases`, and a `viewModelFactory`. The entry point creates the graph and `remember`s it for the lifetime of the container. Host-provided dependencies come in only through `XxxFeatureDependencies`.

## Consequences
+ No DI framework leaks to hosts. Features stay isolated, and graphs are trivial to build in tests.
− If a feature grows large, revisit (kotlin-inject or Metro scoped to that module).
