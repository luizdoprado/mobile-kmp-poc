import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType

/**
 * Maven publication for a KMP module. Artifact ids follow the module path
 * (`:features:characters` -> `feature-characters`), versions come from
 * `kmp.version.<artifact>` in gradle.properties, falling back to `kmp.version`.
 * Repository `LocalArtifacts` = `<workspace>/artifacts/maven` (simulates a private Maven repo).
 */
class KmpPublishingConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("maven-publish")
        val base = artifactName.replace("features-", "feature-")
        version = providers.gradleProperty("kmp.version.$base")
            .orElse(providers.gradleProperty("kmp.version"))
            .getOrElse("0.0.1-SNAPSHOT")

        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "LocalArtifacts"
                    url = uri(rootProject.layout.projectDirectory.dir("../artifacts/maven"))
                }
            }
            publications.withType<MavenPublication>().configureEach {
                // root publication = "kotlinMultiplatform", platform ones = "android", "iosArm64", ...
                artifactId = if (name == "kotlinMultiplatform") base else "$base-${name.lowercase()}"
                pom {
                    name.set(base)
                    description.set("KMP feature provider module $base")
                }
            }
        }
    }
}
