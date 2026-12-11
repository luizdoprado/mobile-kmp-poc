plugins {
    id("kmp.compose")
    id("kmp.publishing")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.designTokens)
        }
    }
}
