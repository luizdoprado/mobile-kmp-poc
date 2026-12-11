import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/**
 * Base for every KMP module: Android (KMP library plugin) + iosArm64 + iosSimulatorArm64,
 * strict explicit API, coroutines and common test dependencies.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.kotlin.multiplatform.library")

        group = "com.example.kmp"

        with(kotlinMultiplatform) {
            explicitApi()
            jvmToolchain(17)

            androidLibraryTarget {
                namespace = defaultNamespace
                // androidx (Compose BOM 2026.12) requires compileSdk 37.1+
                compileSdk {
                    version = release(libs.version("android-compileSdk").toInt()) {
                        minorApiLevel = libs.version("android-compileSdkMinor").toInt()
                    }
                }
                minSdk = libs.version("android-minSdk").toInt()
                compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
                withHostTest { }
            }
            iosArm64()
            iosSimulatorArm64()

            compilerOptions {
                freeCompilerArgs.add("-Xexpect-actual-classes")
            }

            sourceSets.getByName("commonMain").dependencies {
                implementation(libs.lib("kotlinx-coroutines-core"))
            }
            sourceSets.getByName("commonTest").dependencies {
                implementation(kotlin("test"))
                implementation(libs.lib("kotlinx-coroutines-test"))
                implementation(libs.lib("turbine"))
            }
        }
    }
}
