# ADR-0004 — Feature public contract and host communication

* Status: Proposed
* Date: 2026-12-11

## Decision
Every feature exposes exactly the following in `api/`:

| Element | Shape |
|---|---|
| Configuration | immutable `XxxFeatureConfig` with defaults + a no-arg constructor (Swift) |
| Dependencies | `XxxFeatureDependencies(analytics: AnalyticsTracker, theme: KmpThemeConfig, logger: KmpLogger)` |
| Events | `sealed interface XxxFeatureEvent` (`Close`, navigation requests such as `OpenEpisode(id)`, `OpenNativeShare(...)`) |
| Android entry | `@Composable fun XxxFeature(config, dependencies, onEvent, modifier)` |
| iOS entry | SwiftUI `XxxFeatureView(config:dependencies:onEvent:)` from the feature's SPM target. For CMP features it wraps the Kotlin `XxxViewController(...)`. For native features it is pure SwiftUI over the MVI bridge |

* Internal navigation: in CMP features, a back stack driven by MVI state (no navigation library). In native features on iOS, `navigationDestination` inside the host's `NavigationStack` (native gestures). On Android, a back stack driven by state + `BackHandler`.
* Navigation **outside** the feature is always an event. The host decides, which keeps native navigation host-controlled.
* There are no Flow, suspend or exception types in the public API.
* Hosts never construct repositories, use cases, ViewModels or `HttpClient`s (all `internal`).
* Evolution: only add parameters with defaults or new event subtypes within a MAJOR version. Hosts must keep an `else`/`default` branch when handling events.

## Alternatives rejected
* A shared navigation library across host and feature: couples the host's navigation.
* A feature-to-feature direct call: violates modular independence.
* Exposing Stores/ViewModels to hosts: leaks internals and forces Flow interop on the host. (The Stores of native features are public only under opt-in for the feature's own UI.)
