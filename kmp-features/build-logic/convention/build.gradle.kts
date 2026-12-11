plugins {
    `kotlin-dsl`
}

group = "com.example.kmp.buildlogic"

dependencies {
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
    compileOnly(libs.android.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") { id = "kmp.library"; implementationClass = "KmpLibraryConventionPlugin" }
        register("kmpCompose") { id = "kmp.compose"; implementationClass = "KmpComposeConventionPlugin" }
        register("kmpFeatureCmpUi") { id = "kmp.feature.cmp-ui"; implementationClass = "KmpFeatureCmpUiConventionPlugin" }
        register("kmpFeatureNativeUi") { id = "kmp.feature.native-ui"; implementationClass = "KmpFeatureNativeUiConventionPlugin" }
        register("kmpPublishing") { id = "kmp.publishing"; implementationClass = "KmpPublishingConventionPlugin" }
        register("kmpArchitectureCheck") { id = "kmp.architecture-check"; implementationClass = "ArchitectureCheckPlugin" }
    }
}
