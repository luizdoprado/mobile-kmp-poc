import org.gradle.api.Plugin
import org.gradle.api.Project

/** Compose Multiplatform for every target (used by :core:design-system and CMP-UI features). */
class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("kmp.library")
        pluginManager.apply("org.jetbrains.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        kotlinMultiplatform.sourceSets.getByName("commonMain").dependencies {
            implementation(libs.lib("compose-runtime"))
            implementation(libs.lib("compose-foundation"))
            implementation(libs.lib("compose-ui"))
            implementation(libs.lib("compose-material3"))
        }
    }
}
