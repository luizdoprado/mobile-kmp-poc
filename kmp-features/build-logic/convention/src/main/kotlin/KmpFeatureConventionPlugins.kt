import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.project
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

/** Marker read by the architecture check. */
internal const val UI_STRATEGY = "kmp.feature.uiStrategy"

/** Dependencies every feature has, regardless of UI strategy (ADR-0010: MVI is mandatory). */
private fun Project.applyFeatureBase() {
    pluginManager.apply("kmp.library")
    pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
    pluginManager.apply("kmp.publishing")

    kotlinMultiplatform.sourceSets.getByName("commonMain").dependencies {
        api(project(":core:analytics"))
        api(project(":core:design-tokens"))
        implementation(project(":core:mvi"))
        implementation(project(":core:network"))
        implementation(libs.lib("kotlinx-serialization-json"))
        implementation(libs.lib("ktor-client-core"))
    }
    kotlinMultiplatform.sourceSets.getByName("commonTest").dependencies {
        implementation(libs.lib("ktor-client-mock"))
    }
}

/** Feature whose UI is Compose Multiplatform in commonMain (ADR-0011). */
class KmpFeatureCmpUiConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        extensions.extraProperties.set(UI_STRATEGY, "cmp")
        pluginManager.apply("kmp.compose")
        applyFeatureBase()
        kotlinMultiplatform.sourceSets.getByName("commonMain").dependencies {
            implementation(project(":core:design-system"))
            implementation(libs.lib("lifecycle-viewmodel-compose"))
            implementation(libs.lib("compose-ui-backhandler"))
        }
    }
}

/**
 * Feature with native UI (ADR-0011): shared data/domain/MVI in commonMain (no Compose),
 * Jetpack Compose UI in androidMain, SwiftUI in `swift/` (shipped through SPM).
 * The Compose compiler is restricted to the Android target.
 */
class KmpFeatureNativeUiConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        extensions.extraProperties.set(UI_STRATEGY, "native")
        applyFeatureBase()
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        extensions.configure<ComposeCompilerGradlePluginExtension> {
            targetKotlinPlatforms.set(setOf(KotlinPlatformType.androidJvm))
        }
        kotlinMultiplatform.sourceSets.getByName("androidMain").dependencies {
            implementation(project.dependencies.platform(libs.lib("androidx-compose-bom")))
            implementation(libs.lib("androidx-compose-ui"))
            implementation(libs.lib("androidx-compose-foundation"))
            implementation(libs.lib("androidx-compose-material3"))
            implementation(libs.lib("androidx-lifecycle-viewmodel-compose"))
            implementation(libs.lib("androidx-activity-compose"))
        }
    }
}
