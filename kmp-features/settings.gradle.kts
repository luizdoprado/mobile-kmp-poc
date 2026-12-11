enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "kmp-features"

// Core modules: infrastructure only, never business logic (ADR-0002).
include(":core:mvi")
include(":core:network")
include(":core:analytics")
include(":core:design-tokens")
include(":core:design-system")

// Feature modules: one independent Gradle module per feature.
include(":features:characters") // CMP UI
include(":features:episodes")   // native UI (Jetpack Compose + SwiftUI)

// Distribution: aggregation only, no logic.
include(":distribution:ios-framework")
include(":distribution:bom")
