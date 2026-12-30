import SwiftUI

struct GroupAlbumsView: View {
    let group: GroupItem
    @EnvironmentObject private var store: OnceAWeekStore

    @State private var searchText = ""
    @State private var showCreateAlbum = false
    @State private var selectedAlbumId: String?
    @State private var selectedYear: Int?

    var body: some View {
        let palette = store.activeTheme.palette
        let groupAlbums = store.albums.filter { $0.groupId == group.id }
            .sorted { $0.updatedAt > $1.updatedAt }
        let groupPosts = store.posts.filter { $0.groupId == group.id }

        let query = searchText.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let filteredAlbums = query.isEmpty ? groupAlbums : groupAlbums.filter { alb in
            alb.title.lowercased().contains(query) || alb.description.lowercased().contains(query)
        }
        let filteredPosts = query.isEmpty ? groupPosts : groupPosts.filter { post in
            post.caption.lowercased().contains(query) ||
            (post.locationName?.lowercased().contains(query) ?? false) ||
            post.authorName.lowercased().contains(query)
        }

        let years = Array(Set(filteredPosts.compactMap {
            DateUtils.dateComponents(fromEpochDay: $0.cycleDateEpochDay).year
        })).sorted(by: >)

        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                // Search bar + New album button
                HStack(spacing: 10) {
                    HStack(spacing: 8) {
                        Image(systemName: "magnifyingglass").foregroundStyle(palette.muted)
                        TextField("Alben, Orte oder Momente suchen…", text: $searchText)
                            .textFieldStyle(.plain)
                        if !searchText.isEmpty {
                            Button { searchText = "" } label: {
                                Image(systemName: "xmark.circle.fill").foregroundStyle(palette.muted)
                            }
                            .frame(minWidth: 32, minHeight: 32)
                        }
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 10)
                    .background(RoundedRectangle(cornerRadius: 12).fill(palette.card))

                    Button {
                        showCreateAlbum = true
                    } label: {
                        Image(systemName: "folder.badge.plus")
                            .font(.headline)
                            .foregroundStyle(.white)
                            .frame(width: 48, height: 48)
                            .background(RoundedRectangle(cornerRadius: 12).fill(palette.primary))
                    }
                    .accessibilityLabel("Neues Album")
                }

                // Filter pills when active
                if selectedAlbumId != nil || selectedYear != nil {
                    HStack {
                        if let albumId = selectedAlbumId,
                           let album = groupAlbums.first(where: { $0.id == albumId }) {
                            Label(album.title, systemImage: "folder.fill")
                                .font(.caption.weight(.semibold))
                                .padding(.horizontal, 10)
                                .padding(.vertical, 6)
                                .background(Capsule().fill(palette.primary.opacity(0.16)))
                        }
                        if let year = selectedYear {
                            Label("\(year)", systemImage: "calendar")
                                .font(.caption.weight(.semibold))
                                .padding(.horizontal, 10)
                                .padding(.vertical, 6)
                                .background(Capsule().fill(palette.secondary.opacity(0.16)))
                        }
                        Spacer()
                        Button("Alle zeigen") {
                            selectedAlbumId = nil
                            selectedYear = nil
                        }
                        .font(.caption.weight(.semibold))
                    }
                }

                // Custom Albums
                if !filteredAlbums.isEmpty {
                    Text("Alben")
                        .font(.headline)
                        .foregroundStyle(palette.ink)

                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 12)], spacing: 12) {
                        ForEach(filteredAlbums) { album in
                            let postsInAlbum = groupPosts.filter { $0.albumId == album.id }
                            let coverPost = postsInAlbum.sorted(by: { $0.createdAt > $1.createdAt }).first
                            PaperCard(palette: palette) {
                                VStack(alignment: .leading, spacing: 8) {
                                    ZStack(alignment: .topTrailing) {
                                        if let cover = coverPost {
                                            LocalImageView(url: store.storage.resolveAnyMedia(fileName: cover.mediaFileName))
                                                .frame(height: 112)
                                                .clipped()
                                        } else {
                                            Rectangle()
                                                .fill(palette.chipBg)
                                                .frame(height: 112)
                                                .overlay(
                                                    Image(systemName: "photo.on.rectangle.angled")
                                                        .font(.title2)
                                                        .foregroundStyle(palette.muted)
                                                )
                                        }
                                        Text("\(postsInAlbum.count)")
                                            .font(.caption2.weight(.bold))
                                            .foregroundStyle(.white)
                                            .padding(.horizontal, 7)
                                            .padding(.vertical, 3)
                                            .background(Capsule().fill(Color.black.opacity(0.6)))
                                            .padding(6)
                                    }
                                    .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))

                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(album.title)
                                            .font(.subheadline.weight(.bold))
                                            .foregroundStyle(palette.ink)
                                            .lineLimit(1)
                                        if !album.description.isEmpty {
                                            Text(album.description)
                                                .font(.caption)
                                                .foregroundStyle(palette.muted)
                                                .lineLimit(1)
                                        }
                                    }
                                    .padding(.horizontal, 8)
                                    .padding(.bottom, 8)
                                }
                                .contentShape(Rectangle())
                                .onTapGesture {
                                    selectedYear = nil
                                    selectedAlbumId = selectedAlbumId == album.id ? nil : album.id
                                }
                                .contextMenu {
                                    Button(role: .destructive) {
                                        store.deleteAlbum(albumId: album.id)
                                        if selectedAlbumId == album.id { selectedAlbumId = nil }
                                    } label: {
                                        Label("Album löschen", systemImage: "trash")
                                    }
                                }
                            }
                            .overlay(
                                RoundedRectangle(cornerRadius: 16)
                                    .strokeBorder(selectedAlbumId == album.id ? palette.primary : .clear, lineWidth: 2)
                            )
                        }
                    }
                }

                // Year Overview
                if !years.isEmpty && selectedAlbumId == nil {
                    Text("Jahre")
                        .font(.headline)
                        .foregroundStyle(palette.ink)

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 10) {
                            ForEach(years, id: \.self) { year in
                                let count = filteredPosts.filter {
                                    DateUtils.dateComponents(fromEpochDay: $0.cycleDateEpochDay).year == year
                                }.count
                                let active = selectedYear == year
                                Button {
                                    selectedYear = active ? nil : year
                                } label: {
                                    VStack(spacing: 2) {
                                        Text(String(year)).font(.headline.weight(.bold))
                                        Text("\(count) Fotos").font(.caption2)
                                    }
                                    .padding(.horizontal, 16)
                                    .padding(.vertical, 10)
                                    .foregroundStyle(active ? .white : palette.ink)
                                    .background(RoundedRectangle(cornerRadius: 14).fill(active ? palette.primary : palette.card))
                                }
                                .frame(minHeight: 48)
                            }
                        }
                    }
                }

                // Photo Grid
                let displayedPosts = filteredPosts.filter { post in
                    if let albumId = selectedAlbumId, post.albumId != albumId { return false }
                    if let year = selectedYear,
                       DateUtils.dateComponents(fromEpochDay: post.cycleDateEpochDay).year != year { return false }
                    return true
                }.sorted { $0.createdAt > $1.createdAt }

                Text("Fotos (\(displayedPosts.count))")
                    .font(.headline)
                    .foregroundStyle(palette.ink)

                if displayedPosts.isEmpty {
                    PaperCard(palette: palette) {
                        VStack(spacing: 8) {
                            Image(systemName: "photo.stack")
                                .font(.largeTitle)
                                .foregroundStyle(palette.muted.opacity(0.6))
                            Text("Keine passenden Fotos gefunden")
                                .font(.subheadline)
                                .foregroundStyle(palette.muted)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(32)
                    }
                } else {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 110), spacing: 6)], spacing: 6) {
                        ForEach(displayedPosts) { post in
                            ZStack(alignment: .bottomLeading) {
                                LocalImageView(url: store.storage.resolveAnyMedia(fileName: post.mediaFileName))
                                    .frame(height: 118)
                                    .clipped()

                                if let loc = post.locationName, !loc.isEmpty {
                                    Text(loc)
                                        .font(.caption2.weight(.semibold))
                                        .foregroundStyle(.white)
                                        .lineLimit(1)
                                        .padding(.horizontal, 6)
                                        .padding(.vertical, 2)
                                        .background(Color.black.opacity(0.55))
                                        .clipShape(Capsule())
                                        .padding(4)
                                }
                            }
                            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                        }
                    }
                }
            }
            .padding(16)
        }
        .background(palette.bg.ignoresSafeArea())
        .sheet(isPresented: $showCreateAlbum) {
            CreateAlbumSheet(groupId: group.id, palette: palette)
        }
    }
}

private struct CreateAlbumSheet: View {
    let groupId: String
    let palette: ThemePalette
    @EnvironmentObject private var store: OnceAWeekStore
    @Environment(\.dismiss) private var dismiss

    @State private var title = ""
    @State private var description = ""

    var body: some View {
        NavigationStack {
            Form {
                Section("Album") {
                    TextField("z. B. Sommerurlaub 2026", text: $title)
                    TextField("Kurzbeschreibung (optional)", text: $description)
                }
            }
            .navigationTitle("Neues Album")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Abbrechen") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Erstellen") {
                        store.saveAlbum(groupId: groupId, title: title, description: description)
                        dismiss()
                    }
                    .disabled(title.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }
}
