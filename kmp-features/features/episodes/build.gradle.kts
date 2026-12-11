plugins {
    // Native-UI feature (ADR-0011): shared data + domain + MVI; Jetpack Compose UI in androidMain,
    // SwiftUI UI in swift/ (shipped as the EpisodesFeatureUI SPM target), Kotlin bridges in iosMain.
    id("kmp.feature.native-ui")
}

kotlin {
    compilerOptions {
        // The feature's own UIs (androidMain, iosMain bridges) use the opt-in presentation API.
        optIn.add("com.example.kmp.episodes.api.EpisodesUiApi")
    }
}
