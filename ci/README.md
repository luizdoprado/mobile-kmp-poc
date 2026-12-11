# CI/CD — PROPOSED (not executed)

These GitHub Actions workflows are **proposals**. They were written for this POC but have **not** been run
(the workspace has no remote CI). Everything they call (`scripts/*.sh`, Gradle tasks, `xcodebuild`) **was**
executed locally — see `docs/05-validation-report.md`.

When the three projects move to separate repositories, each workflow moves with its project.

| Workflow | Project | Trigger | What it does |
|---|---|---|---|
| `kmp-features.yml` | kmp-features | PR / tag `v*` | `check` (shared tests Android host + iOS simulator, architectureCheck), publish Maven artifacts, build XCFramework, Swift package build, release zip + checksum |
| `android-app.yml` | android-app | PR / bump PR | build against published artifacts, unit tests, (optional) emulator UI tests |
| `ios-app.yml` | ios-app | PR / bump PR | resolve KmpFeatures package version, build + XCTest on simulator |

Versioning & rollback (ADR-0008): a kmp-features tag `vX.Y.Z` publishes immutable artifacts; hosts upgrade
through a bump PR (Renovate/Dependabot style) that runs their own integration tests; rollback = revert the bump
PR (or flip the host feature toggle at runtime).
