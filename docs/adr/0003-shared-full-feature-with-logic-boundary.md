# ADR-0003 — Shared full feature (Compose MP) as primary, with a logic-sharing boundary

* Status: **Superseded by [ADR-0011](0011-ui-strategy-per-feature.md)** (review 2026-12-11: UI strategy is now chosen per feature, MVI mandatory)
* Date: 2026-12-11

## Context
We can share logic only (A) or logic + UI (B). Host apps keep their own native screens either way: Android in Jetpack Compose, iOS in SwiftUI.

## Decision
Features ship **Approach B**: a Compose Multiplatform UI exposed as a `@Composable` (Android) and a `UIViewController` factory (iOS).
Inside the module, `ui` depends only on `presentation`. Presentation exposes immutable `UiState` + `StateFlow` + intents, so promoting presentation to a public API (Approach A) needs no rewrite.
All host-owned screens (home, settings/profile, native fallback lists, native screens opened through callbacks) are fully native.

## Consequences
+ One implementation of each feature's UI and behavior.
+ The Swift-facing API is tiny (no Flow/suspend interop).
− The iOS shared UI is Material-styled, not UIKit-native. Accessibility and gestures need explicit testing.
− Binary size cost on iOS (ADR-0007).
