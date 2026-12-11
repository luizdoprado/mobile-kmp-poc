import SwiftUI

@main
struct MobilePocApp: App {
    @State private var host = HostState()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(host)
                .preferredColorScheme(host.darkTheme ? .dark : .light)
                .tint(host.accent.color)
        }
    }
}
