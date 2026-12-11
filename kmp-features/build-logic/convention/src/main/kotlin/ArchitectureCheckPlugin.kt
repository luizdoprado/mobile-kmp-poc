import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/**
 * Enforces the module dependency rules of ADR-0002 / ADR-0009. Applied to the root project;
 * `./gradlew architectureCheck` (also wired into `check`).
 *
 * Rules:
 *  R1 feature -> feature is forbidden
 *  R2 core -> feature is forbidden
 *  R3 core:design-system -> core:network is forbidden
 *  R4 distribution modules contain no Kotlin sources
 *  R5 every feature depends on core:mvi
 *  R6 native-UI features do not depend on core:design-system or Compose MP in commonMain
 */
class ArchitectureCheckPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        require(target == target.rootProject) { "kmp.architecture-check must be applied to the root project" }
        val task = target.tasks.register("architectureCheck") {
            group = "verification"
            description = "Verifies feature/core/distribution dependency rules."
            notCompatibleWithConfigurationCache("Inspects the project model")
            doLast {
                val graph = target.subprojects.map { p ->
                    val deps = mutableSetOf<String>()
                    val commonMainExternal = mutableSetOf<String>()
                    p.configurations.forEach { conf ->
                        // Only declared dependency buckets (commonMainApi, androidMainImplementation, api, ...);
                        // KGP adds synthetic aggregate configurations that must be ignored.
                        if (conf.name.contains("test", ignoreCase = true)) return@forEach
                        if (DECLARED_BUCKETS.none { conf.name.endsWith(it, ignoreCase = true) }) return@forEach
                        conf.dependencies.forEach { d ->
                            if (d is ProjectDependency) deps += d.path
                            else if (conf.name.startsWith("commonMain")) commonMainExternal += "${d.group}:${d.name}"
                        }
                    }
                    val extra = p.extensions.extraProperties
                    val strategy = if (extra.has(UI_STRATEGY)) extra.get(UI_STRATEGY) as String else null
                    val hasKotlinSources = p.fileTree("src") { include("**/*.kt") }.files.isNotEmpty()
                    ModuleInfo(p.path, deps - p.path, commonMainExternal, strategy, hasKotlinSources)
                }.associateBy { it.path }
                val violations = ArchitectureRules.check(graph.values)
                if (violations.isNotEmpty()) {
                    throw GradleException("Architecture violations:\n" + violations.joinToString("\n") { " - $it" })
                }
                logger.lifecycle("architectureCheck: ${graph.size} modules, 0 violations")
            }
        }
        target.subprojects { tasks.matching { it.name == "check" }.configureEach { dependsOn(task) } }
    }
}

data class ModuleInfo(
    val path: String,
    val projectDeps: Set<String>,
    val commonMainExternalDeps: Set<String>,
    val uiStrategy: String?,
    val hasKotlinSources: Boolean,
)

private val DECLARED_BUCKETS = listOf("api", "implementation", "compileOnly", "runtimeOnly")

object ArchitectureRules {
    private fun String.isFeature() = startsWith(":features:")
    private fun String.isCore() = startsWith(":core:")
    private fun String.isDistribution() = startsWith(":distribution:")

    fun check(modules: Collection<ModuleInfo>): List<String> = buildList {
        modules.forEach { m ->
            m.projectDeps.forEach { d ->
                if (m.path.isFeature() && d.isFeature()) add("R1 ${m.path} -> $d: features must not depend on other features")
                if (m.path.isCore() && d.isFeature()) add("R2 ${m.path} -> $d: core must not depend on features")
                if (m.path == ":core:design-system" && d == ":core:network") add("R3 ${m.path} -> $d: design system must not depend on networking")
            }
            if (m.path.isDistribution() && m.hasKotlinSources) add("R4 ${m.path}: distribution modules must not contain Kotlin sources")
            if (m.path.isFeature() && ":core:mvi" !in m.projectDeps) add("R5 ${m.path}: features must use :core:mvi")
            if (m.path.isFeature() && m.uiStrategy == "native") {
                if (":core:design-system" in m.projectDeps) add("R6 ${m.path}: native-UI feature must not depend on :core:design-system")
                m.commonMainExternalDeps.filter { it.startsWith("org.jetbrains.compose") }
                    .forEach { add("R6 ${m.path}: native-UI feature must not use Compose MP in commonMain ($it)") }
            }
        }
    }
}
