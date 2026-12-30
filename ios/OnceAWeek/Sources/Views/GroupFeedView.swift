import SwiftUI
import PhotosUI
import MapKit

struct GroupFeedView: View {
    let group: GroupItem
    var onOpenOnMap: (MomentPost) -> Void

    @EnvironmentObject private var store: OnceAWeekStore

    @State private var searchText = ""
    @State private var selectedAuthor: String?
    @State private var onlyWithLocation = false
    @State private var showComposer = false
    @State private var commentTargetPost: MomentPost?
    @State private var heartBurstPostId: String?

    private let quickEmojis = ["❤️", "🔥", "😂", "😍", "👏"]

    var body: some View {
        let palette = store.activeTheme.palette
        let groupPosts = store.posts.filter { $0.groupId == group.id }.sorted { $0.createdAt > $1.createdAt }
        let authors = Array(Set(groupPosts.map(\.authorName))).sorted()
        let query = searchText.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()

        let filtered = groupPosts.filter { post in
            if onlyWithLocation && (post.latitude == nil || post.longitude == nil) { return false }
            if let author = selectedAuthor, post.authorName != author { return false }
            if query.isEmpty { return true }
            let albumTitle = store.albums.first(where: { $0.id == post.albumId })?.title.lowercased() ?? ""
            return post.caption.lowercased().contains(query) ||
                (post.locationName?.lowercased().contains(query) ?? false) ||
                post.authorName.lowercased().contains(query) ||
                albumTitle.contains(query)
        }

        ZStack(alignment: .bottomTrailing) {
            ScrollView {
                LazyVStack(spacing: 14) {
                    // Search & Filters
                    VStack(spacing: 10) {
                        HStack(spacing: 8) {
                            Image(systemName: "magnifyingglass").foregroundStyle(palette.muted)
                            TextField("Suche nach Text, Ort, Person oder Album…", text: $searchText)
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

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                chip(title: "Alle", active: selectedAuthor == nil && !onlyWithLocation, palette: palette) {
                                    selectedAuthor = nil
                                    onlyWithLocation = false
                                }
                                chip(title: "Mit Ort", active: onlyWithLocation, palette: palette) {
                                    onlyWithLocation.toggle()
                                }
                                ForEach(authors, id: \.self) { author in
                                    chip(title: author, active: selectedAuthor == author, palette: palette) {
                                        selectedAuthor = selectedAuthor == author ? nil : author
                                    }
                                }
                            }
                        }
                    }

                    if filtered.isEmpty {
                        PaperCard(palette: palette) {
                            VStack(spacing: 10) {
                                Image(systemName: "camera.on.rectangle")
                                    .font(.largeTitle)
                                    .foregroundStyle(palette.muted.opacity(0.6))
                                Text(groupPosts.isEmpty ? "Noch keine Momente geteilt" : "Keine Treffer für diesen Filter")
                                    .font(.headline)
                                    .foregroundStyle(palette.ink)
                                if groupPosts.isEmpty {
                                    Text("Teilt euer erstes Foto direkt über den Button unten rechts.")
                                        .font(.caption)
                                        .foregroundStyle(palette.muted)
                                        .multilineTextAlignment(.center)
                                }
                            }
                            .frame(maxWidth: .infinity)
                            .padding(32)
                        }
                    } else {
                        ForEach(filtered) { post in
                            postCard(post: post, palette: palette)
                        }
                    }
                }
                .padding(16)
                .padding(.bottom, 72)
                .frame(maxWidth: 680)
                .frame(maxWidth: .infinity)
            }
            .background(palette.bg.ignoresSafeArea())

            Button {
                showComposer = true
            } label: {
                Label("Teilen", systemImage: "plus")
                    .font(.headline)
                    .foregroundStyle(.white)
                    .padding(.horizontal, 18)
                    .padding(.vertical, 14)
                    .background(Capsule().fill(palette.primary))
                    .shadow(color: palette.primary.opacity(0.32), radius: 10, y: 4)
            }
            .frame(minHeight: 48)
            .padding(18)
        }
        .sheet(isPresented: $showComposer) {
            PostComposerSheet(group: group, palette: palette)
        }
        .sheet(item: $commentTargetPost) { post in
            CommentsSheet(group: group, post: post, palette: palette)
        }
    }

    private func postCard(post: MomentPost, palette: ThemePalette) -> some View {
        let postReactions = store.reactions.filter { $0.targetType == ReactionTarget.post && $0.targetId == post.id }
        let groupedReactions = Dictionary(grouping: postReactions, by: \.emoji)
        let postComments = store.comments.filter { $0.postId == post.id }
        let albumTitle = store.albums.first(where: { $0.id == post.albumId })?.title
        let myId = store.profile?.deviceId ?? ""

        return PaperCard(palette: palette) {
            VStack(alignment: .leading, spacing: 10) {
                // Header
                HStack(spacing: 10) {
                    AvatarBubbleView(avatarFileName: nil, characterOrEmoji: post.authorEmoji, size: 38, palette: palette)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(post.authorName)
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(palette.ink)
                        HStack(spacing: 6) {
                            Text(DateUtils.formatRelativeDay(millis: post.createdAt))
                                .font(.caption2)
                                .foregroundStyle(palette.muted)
                            if let albumTitle {
                                Text("· \(albumTitle)")
                                    .font(.caption2.weight(.semibold))
                                    .foregroundStyle(palette.primary)
                            }
                        }
                    }
                    Spacer()
                }
                .padding(.horizontal, 12)
                .padding(.top, 12)

                // Photo with double-tap heart burst
                ZStack {
                    LocalImageView(url: store.storage.resolveAnyMedia(fileName: post.mediaFileName))
                        .frame(maxWidth: .infinity)
                        .frame(height: 300)
                        .clipped()
                        .contentShape(Rectangle())
                        .onTapGesture(count: 2) {
                            store.toggleReaction(groupId: group.id, targetType: ReactionTarget.post, targetId: post.id, emoji: "❤️")
                            withAnimation(.spring(response: 0.28, dampingFraction: 0.55)) {
                                heartBurstPostId = post.id
                            }
                            Task {
                                try? await Task.sleep(for: .milliseconds(650))
                                if heartBurstPostId == post.id {
                                    withAnimation(.easeOut(duration: 0.2)) { heartBurstPostId = nil }
                                }
                            }
                        }

                    if heartBurstPostId == post.id {
                        Image(systemName: "heart.fill")
                            .font(.system(size: 76))
                            .foregroundStyle(.white)
                            .shadow(color: .black.opacity(0.35), radius: 10)
                            .transition(.scale.combined(with: .opacity))
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                .padding(.horizontal, 10)

                // Caption & Location
                VStack(alignment: .leading, spacing: 6) {
                    if !post.caption.isEmpty {
                        Text(post.caption)
                            .font(.body)
                            .foregroundStyle(palette.ink)
                    }
                    if let loc = post.locationName, !loc.isEmpty {
                        Button {
                            onOpenOnMap(post)
                        } label: {
                            Label(loc, systemImage: "mappin.and.ellipse")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(palette.secondary)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(Capsule().fill(palette.secondary.opacity(0.12)))
                        }
                        .frame(minHeight: 36)
                    }
                }
                .padding(.horizontal, 12)

                Divider().padding(.horizontal, 12)

                // Non-overlapping reactions row + separate comment button row
                VStack(alignment: .leading, spacing: 8) {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(quickEmojis, id: \.self) { emoji in
                                let items = groupedReactions[emoji] ?? []
                                let iReacted = items.contains { $0.authorDeviceId == myId }
                                Button {
                                    store.toggleReaction(groupId: group.id, targetType: ReactionTarget.post, targetId: post.id, emoji: emoji)
                                } label: {
                                    HStack(spacing: 3) {
                                        Text(emoji).font(.subheadline)
                                        if !items.isEmpty {
                                            Text("\(items.count)")
                                                .font(.caption2.weight(.bold))
                                                .foregroundStyle(iReacted ? palette.primary : palette.ink)
                                        }
                                    }
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 6)
                                    .background(Capsule().fill(iReacted ? palette.primary.opacity(0.18) : palette.chipBg))
                                }
                                .frame(minHeight: 40)
                            }
                        }
                    }

                    Button {
                        commentTargetPost = post
                    } label: {
                        HStack(spacing: 6) {
                            Image(systemName: "bubble.right")
                            Text(postComments.isEmpty ? "Kommentieren" : "\(postComments.count) Kommentare")
                                .font(.caption.weight(.semibold))
                            Spacer()
                            Image(systemName: "chevron.right").font(.caption2)
                        }
                        .foregroundStyle(palette.muted)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 8)
                        .background(RoundedRectangle(cornerRadius: 10).fill(palette.chipBg.opacity(0.55)))
                    }
                    .frame(minHeight: 44)
                }
                .padding(.horizontal, 12)
                .padding(.bottom, 12)
            }
        }
    }

    private func chip(title: String, active: Bool, palette: ThemePalette, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(active ? .white : palette.ink)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(Capsule().fill(active ? palette.primary : palette.card))
        }
        .frame(minHeight: 38)
    }
}

// MARK: - Composer with MKLocalSearch Place Picker

private struct PostComposerSheet: View {
    let group: GroupItem
    let palette: ThemePalette
    @EnvironmentObject private var store: OnceAWeekStore
    @Environment(\.dismiss) private var dismiss

    @State private var photoItem: PhotosPickerItem?
    @State private var imageData: Data?
    @State private var caption = ""
    @State private var selectedAlbumId: String?
    @State private var selectedPlace: PlaceSelection?
    @State private var placeQuery = ""
    @State private var placeResults: [MKMapItem] = []
    @State private var isSearchingPlace = false

    var body: some View {
        let albums = store.albums.filter { $0.groupId == group.id }
        NavigationStack {
            Form {
                Section("Foto") {
                    if let imageData, let ui = UIImage(data: imageData) {
                        Image(uiImage: ui)
                            .resizable()
                            .scaledToFill()
                            .frame(maxWidth: .infinity)
                            .frame(height: 220)
                            .clipped()
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                    PhotosPicker(selection: $photoItem, matching: .images) {
                        Label(imageData == nil ? "Foto aus Mediathek wählen" : "Anderes Foto wählen", systemImage: "photo.on.rectangle")
                    }
                }
                Section("Beschreibung") {
                    TextField("Was ist passiert?", text: $caption, axis: .vertical)
                        .lineLimit(2...5)
                }
                if !albums.isEmpty {
                    Section("Album (optional)") {
                        Picker("Album", selection: $selectedAlbumId) {
                            Text("Kein Album").tag(String?.none)
                            ForEach(albums) { album in
                                Text(album.title).tag(String?.some(album.id))
                            }
                        }
                    }
                }
                Section("Ort hinzufügen (optional)") {
                    if let place = selectedPlace {
                        HStack {
                            Label(place.name, systemImage: "mappin.and.ellipse")
                                .foregroundStyle(palette.primary)
                            Spacer()
                            Button("Entfernen", role: .destructive) {
                                selectedPlace = nil
                            }
                        }
                    } else {
                        HStack {
                            TextField("Ort suchen (z. B. Berlin, Zugspitze)", text: $placeQuery)
                            Button {
                                searchPlaces()
                            } label: {
                                if isSearchingPlace { ProgressView() }
                                else { Image(systemName: "magnifyingglass") }
                            }
                            .frame(minWidth: 36, minHeight: 36)
                        }
                        ForEach(placeResults, id: \.self) { item in
                            Button {
                                let name = item.name ?? item.placemark.locality ?? "Ausgewählter Ort"
                                let coord = item.placemark.coordinate
                                selectedPlace = PlaceSelection(name: name, latitude: coord.latitude, longitude: coord.longitude)
                                placeResults = []
                            } label: {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(item.name ?? "Ort").foregroundStyle(palette.ink)
                                    if let sub = item.placemark.title {
                                        Text(sub).font(.caption).foregroundStyle(palette.muted).lineLimit(1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            .navigationTitle("Moment teilen")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Abbrechen") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Posten") {
                        guard let imageData else { return }
                        store.publishPost(
                            groupId: group.id,
                            imageData: imageData,
                            caption: caption,
                            albumId: selectedAlbumId,
                            place: selectedPlace
                        )
                        dismiss()
                    }
                    .disabled(imageData == nil)
                }
            }
            .onChange(of: photoItem) { _, item in
                Task {
                    imageData = try? await item?.loadTransferable(type: Data.self)
                }
            }
        }
    }

    private func searchPlaces() {
        let q = placeQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return }
        isSearchingPlace = true
        let req = MKLocalSearch.Request()
        req.naturalLanguageQuery = q
        MKLocalSearch(request: req).start { response, _ in
            isSearchingPlace = false
            placeResults = Array((response?.mapItems ?? []).prefix(5))
        }
    }
}

// MARK: - Nested Comments Sheet

private struct CommentsSheet: View {
    let group: GroupItem
    let post: MomentPost
    let palette: ThemePalette
    @EnvironmentObject private var store: OnceAWeekStore
    @Environment(\.dismiss) private var dismiss

    @State private var text = ""
    @State private var replyTo: CommentItem?

    var body: some View {
        let all = store.comments.filter { $0.postId == post.id }.sorted { $0.createdAt < $1.createdAt }
        let topLevel = all.filter { $0.parentCommentId == nil }

        NavigationStack {
            VStack(spacing: 0) {
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 10) {
                        if topLevel.isEmpty {
                            Text("Noch keine Kommentare — starte die Unterhaltung.")
                                .font(.subheadline)
                                .foregroundStyle(palette.muted)
                                .frame(maxWidth: .infinity)
                                .padding(32)
                        } else {
                            ForEach(topLevel) { comment in
                                commentRow(comment: comment, isReply: false, palette: palette)
                                let replies = all.filter { $0.parentCommentId == comment.id }
                                ForEach(replies) { reply in
                                    commentRow(comment: reply, isReply: true, palette: palette)
                                }
                            }
                        }
                    }
                    .padding(16)
                }

                Divider()

                VStack(alignment: .leading, spacing: 6) {
                    if let target = replyTo {
                        HStack {
                            Text("Antwort an \(target.authorName)")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(palette.primary)
                            Spacer()
                            Button("Abbrechen") { replyTo = nil }.font(.caption)
                        }
                        .padding(.horizontal, 14)
                        .padding(.top, 6)
                    }
                    HStack(spacing: 10) {
                        TextField("Kommentar schreiben…", text: $text)
                            .textFieldStyle(.plain)
                            .padding(10)
                            .background(RoundedRectangle(cornerRadius: 12).fill(palette.chipBg))

                        Button {
                            store.addComment(groupId: group.id, postId: post.id, text: text, parentCommentId: replyTo?.id)
                            text = ""
                            replyTo = nil
                        } label: {
                            Image(systemName: "paperplane.fill")
                                .foregroundStyle(.white)
                                .frame(width: 44, height: 44)
                                .background(Circle().fill(text.trimmingCharacters(in: .whitespaces).isEmpty ? palette.muted.opacity(0.4) : palette.primary))
                        }
                        .disabled(text.trimmingCharacters(in: .whitespaces).isEmpty)
                    }
                    .padding(12)
                }
                .background(palette.card)
            }
            .background(palette.bg.ignoresSafeArea())
            .navigationTitle("Kommentare")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Fertig") { dismiss() }
                }
            }
        }
    }

    private func commentRow(comment: CommentItem, isReply: Bool, palette: ThemePalette) -> some View {
        HStack(alignment: .top, spacing: 8) {
            if isReply { Spacer().frame(width: 28) }
            AvatarBubbleView(avatarFileName: nil, characterOrEmoji: comment.authorEmoji, size: isReply ? 28 : 34, palette: palette)
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 6) {
                    Text(comment.authorName).font(.caption.weight(.bold)).foregroundStyle(palette.ink)
                    Text(DateUtils.formatRelativeDay(millis: comment.createdAt)).font(.caption2).foregroundStyle(palette.muted)
                }
                Text(comment.text).font(.subheadline).foregroundStyle(palette.ink)
                if !isReply {
                    Button("Antworten") { replyTo = comment }
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(palette.primary)
                        .frame(minHeight: 30)
                }
            }
            Spacer()
        }
        .padding(10)
        .background(RoundedRectangle(cornerRadius: 12).fill(palette.card))
    }
}
