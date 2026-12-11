# ADR-0008 — Versioning, compatibility and rollback

* Status: Proposed
* Date: 2026-12-11

## Decision
* SemVer per artifact (features, core modules). The release-train version is shared by the BOM and the iOS umbrella.
* MAJOR: any removed or changed public symbol (detected by the ABI dump diff in CI), or a new mandatory host obligation. MINOR: additive config parameters with defaults, new event subtypes, new features. PATCH: internal fixes.
* A core MAJOR bump that is exposed via `api` forces a feature MAJOR bump.
* Public API dumps are checked in and validated (KGP ABI validation).
* Rollback has two layers. Runtime: the host's feature flag switches to the native implementation. Release: the host pins the previous artifact version (Android catalog line / SPM version).
* A CHANGELOG per artifact, generated from conventional commits (proposed).

## Consequences
+ Hosts upgrade on their own schedule. Incompatible changes are caught before publication.
− Discipline is required around sealed-event evolution (hosts must keep a default branch).
