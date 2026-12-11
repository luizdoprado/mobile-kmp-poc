plugins {
    id("kmp.library")
    id("kmp.publishing")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // StoreHolder adapts a Store to the multiplatform ViewModel lifecycle (Android / CMP).
            api(libs.lifecycle.viewmodel)
        }
    }
}
