import SwiftUI

/// Minimal native list with "load more" paging (pre-migration implementation).
struct LegacyListView<Item: Identifiable, Row: View>: View {
    let title: String
    let load: (Int) async throws -> ([Item], Bool)
    @ViewBuilder let row: (Item) -> Row

    @State private var items: [Item] = []
    @State private var page = 1
    @State private var hasMore = true
    @State private var loading = false
    @State private var error: String?

    var body: some View {
        List {
            ForEach(items) { row($0) }
            HStack {
                Spacer()
                if loading { ProgressView() }
                else if let error { Button("Retry (\(error))") { Task { await next() } } }
                else if hasMore { Button("Load more") { Task { await next() } } }
                Spacer()
            }
        }
        .navigationTitle("\(title) (legacy)")
        .task { if items.isEmpty { await next() } }
    }

    private func next() async {
        loading = true; error = nil
        do {
            let (new, more) = try await load(page)
            items += new; hasMore = more; page += 1
        } catch { self.error = error.localizedDescription }
        loading = false
    }
}

struct LegacyCharactersView: View {
    let router: Router
    var body: some View {
        LegacyListView(title: "Characters", load: { page in
            let p = try await LegacyAPI.characters(page: page); return (p.results, p.info.next != nil)
        }) { c in
            Button { router.push(.legacyCharacter(c.id)) } label: {
                VStack(alignment: .leading) { Text(c.name).font(.headline); Text("\(c.species) · \(c.status)").font(.subheadline).foregroundStyle(.secondary) }
            }
        }
    }
}

struct LegacyEpisodesView: View {
    let router: Router
    var body: some View {
        LegacyListView(title: "Episodes", load: { page in
            let p = try await LegacyAPI.episodes(page: page); return (p.results, p.info.next != nil)
        }) { e in
            Button { router.push(.legacyEpisode(e.id)) } label: {
                VStack(alignment: .leading) { Text(e.episode).font(.caption); Text(e.name).font(.headline); Text(e.airDate).font(.subheadline).foregroundStyle(.secondary) }
            }
        }
    }
}

struct LegacyDetailView: View {
    let title: String
    let load: () async throws -> [(String, String)]
    @State private var rows: [(String, String)]?
    @State private var error: String?

    var body: some View {
        List {
            if let error { Text("Error: \(error)").foregroundStyle(.red) }
            else if let rows { ForEach(rows, id: \.0) { LabeledContent($0.0, value: $0.1) } }
            else { ProgressView() }
        }
        .navigationTitle("\(title) (legacy)")
        .task { do { rows = try await load() } catch { self.error = error.localizedDescription } }
    }
}
