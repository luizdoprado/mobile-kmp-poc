import SwiftUI
import UIKit
import KmpFeatures

/// SwiftUI entry point of the Characters feature (CMP UI). Hosts push it in their NavigationStack.
/// The feature draws its own top bar, so the host navigation bar is hidden here (risk R-02).
public struct CharactersFeatureView: View {
    private let config: CharactersFeatureConfig
    private let dependencies: CharactersFeatureDependencies
    private let onEvent: (CharactersFeatureEvent) -> Void

    public init(
        config: CharactersFeatureConfig,
        dependencies: CharactersFeatureDependencies,
        onEvent: @escaping (CharactersFeatureEvent) -> Void
    ) {
        self.config = config
        self.dependencies = dependencies
        self.onEvent = onEvent
    }

    public var body: some View {
        ComposeHost(config: config, dependencies: dependencies, onEvent: onEvent)
            .ignoresSafeArea()
            .toolbar(.hidden, for: .navigationBar)
    }
}

private struct ComposeHost: UIViewControllerRepresentable {
    let config: CharactersFeatureConfig
    let dependencies: CharactersFeatureDependencies
    let onEvent: (CharactersFeatureEvent) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        CharactersViewControllerKt.CharactersViewController(config: config, dependencies: dependencies, onEvent: onEvent)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
