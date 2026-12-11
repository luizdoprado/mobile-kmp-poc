import SwiftUI
import KmpFeatures
import KmpFeaturesSupport

@Observable
final class EpisodeListModel {
    private(set) var state: EpisodeListState
    var selectedEpisodeId: Int?
    private let bridge: EpisodeListBridge

    init(session: EpisodesFeatureSession) {
        bridge = session.listBridge()
        state = bridge.state
        bridge.start(
            onState: { [weak self] in self?.state = $0 },
            onOpenDetail: { [weak self] in self?.selectedEpisodeId = $0.intValue }
        )
    }

    func loadNextPage() { bridge.loadNextPage() }
    func retry() { bridge.retry() }
    func select(_ id: Int32) { bridge.select(episodeId: id) }
    func close() { bridge.closeFeature() }

    deinit { bridge.close() }
}

struct EpisodeListView: View {
    let feature: EpisodesFeatureModel
    @State private var model: EpisodeListModel?

    var body: some View {
        let strings = feature.strings
        Group {
            if let model {
                content(model, strings)
                    .navigationDestination(item: Binding(get: { model.selectedEpisodeId }, set: { model.selectedEpisodeId = $0 })) { id in
                        EpisodeDetailView(feature: feature, episodeId: Int32(id))
                    }
            } else {
                ProgressView()
            }
        }
        .navigationTitle(strings.title)
        .toolbar {
            if feature.showCloseButton, let model {
                ToolbarItem(placement: .topBarTrailing) { Button(strings.close) { model.close() } }
            }
        }
        .tint(feature.palette.primary)
        .onAppear { if model == nil { model = EpisodeListModel(session: feature.session) } }
    }

    @ViewBuilder
    private func content(_ model: EpisodeListModel, _ strings: EpisodesStrings) -> some View {
        let state = model.state
        if state.isLoading {
            ProgressView(strings.loading).frame(maxWidth: .infinity, maxHeight: .infinity)
        } else if let error = state.error {
            ErrorStateView(message: error == EpisodesUiError.network ? strings.errorNetwork : strings.errorGeneric,
                           retry: strings.retry, palette: feature.palette) { model.retry() }
        } else if state.isEmpty {
            ContentUnavailableView(strings.emptyResults, systemImage: "tv")
        } else {
            List {
                ForEach(state.items, id: \.episodeId) { episode in
                    Button { model.select(episode.episodeId) } label: {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(episode.code).font(.caption).foregroundStyle(feature.palette.primary)
                            Text(episode.name).font(.headline).foregroundStyle(.primary)
                            Text("\(episode.airDate) · \(episode.characterCount) \(strings.characters.lowercased())")
                                .font(.subheadline).foregroundStyle(.secondary)
                        }
                    }
                    .onAppear {
                        if episode.episodeId == state.items.last?.episodeId { model.loadNextPage() }
                    }
                }
                if state.isAppending {
                    HStack { Spacer(); ProgressView(); Spacer() }
                } else if state.appendError != nil {
                    Button(strings.retry) { model.retry() }
                }
            }
            .listStyle(.plain)
        }
    }
}

struct ErrorStateView: View {
    let message: String
    let retry: String
    let palette: KmpPalette
    let onRetry: () -> Void

    var body: some View {
        VStack(spacing: 16) {
            Text(message).multilineTextAlignment(.center).foregroundStyle(palette.error)
            Button(retry, action: onRetry).buttonStyle(.borderedProminent)
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
