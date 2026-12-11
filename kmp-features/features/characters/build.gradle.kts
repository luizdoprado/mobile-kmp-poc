plugins {
    // CMP-UI feature (ADR-0011): data + domain + MVI + Compose Multiplatform UI.
    id("kmp.feature.cmp-ui")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Image loading is owned by this feature only (Episodes has no images).
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose) // system back inside the feature
        }
    }
}
