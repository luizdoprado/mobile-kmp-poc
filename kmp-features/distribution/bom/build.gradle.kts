/**
 * Android BOM aligning tested versions of every published module (ADR-0006).
 * Hosts: implementation(platform("com.example.kmp:kmp-features-bom:<train>"))
 */
plugins {
    `java-platform`
    `maven-publish`
}

group = "com.example.kmp"
version = providers.gradleProperty("kmp.version").get()

val publishedModules = listOf(
    ":core:mvi", ":core:network", ":core:analytics", ":core:design-tokens", ":core:design-system",
    ":features:characters", ":features:episodes",
)

dependencies {
    constraints {
        publishedModules.forEach { api(project(it)) }
    }
}

publishing {
    repositories {
        maven {
            name = "LocalArtifacts"
            url = uri(rootProject.layout.projectDirectory.dir("../artifacts/maven"))
        }
    }
    publications {
        create<MavenPublication>("bom") {
            artifactId = "kmp-features-bom"
            from(components["javaPlatform"])
        }
    }
}
