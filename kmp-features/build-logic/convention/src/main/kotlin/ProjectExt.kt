import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()
internal fun VersionCatalog.version(alias: String) = findVersion(alias).get().requiredVersion

internal val Project.kotlinMultiplatform: KotlinMultiplatformExtension
    get() = extensions.getByType<KotlinMultiplatformExtension>()

/** AGP 9 registers the KMP Android target as the `android` extension (`androidLibrary` is the deprecated alias). */
internal fun Project.androidLibraryTarget(configure: KotlinMultiplatformAndroidLibraryTarget.() -> Unit) {
    val ext = (kotlinMultiplatform as ExtensionAware).extensions
    val target = (ext.findByName("android") ?: ext.getByName("androidLibrary")) as KotlinMultiplatformAndroidLibraryTarget
    target.configure()
}

/** `:core:design-tokens` -> `com.example.kmp.core.designtokens` */
internal val Project.defaultNamespace: String
    get() = "com.example.kmp" + path.replace(":", ".").replace("-", "")

/** `:core:design-tokens` -> `core-design-tokens` */
internal val Project.artifactName: String
    get() = path.removePrefix(":").replace(":", "-")
