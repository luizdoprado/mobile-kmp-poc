import java.util.Properties

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

val localProps = Properties().apply {
    val f = file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
/** ADR-0006: artifacts by default; composite build of ../kmp-features only when explicitly enabled. */
val useLocalKmpSources = (localProps.getProperty("kmp.useLocalSources")
    ?: providers.gradleProperty("kmp.useLocalSources").orNull) == "true"

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Simulated private Maven repository (scripts/publish-android.sh). Production: Nexus/Artifactory URL.
        maven {
            name = "kmpFeatures"
            url = uri(file("../artifacts/maven"))
            content { includeGroup("com.example.kmp") }
        }
    }
}

rootProject.name = "android-app"
include(":app")

if (useLocalKmpSources) {
    logger.lifecycle("kmp-features: using LOCAL SOURCES from ../kmp-features (composite build)")
    includeBuild("../kmp-features") {
        dependencySubstitution {
            substitute(module("com.example.kmp:feature-characters")).using(project(":features:characters"))
            substitute(module("com.example.kmp:feature-episodes")).using(project(":features:episodes"))
            substitute(module("com.example.kmp:kmp-features-bom")).using(project(":distribution:bom"))
        }
    }
} else {
    logger.lifecycle("kmp-features: using published artifacts")
}
