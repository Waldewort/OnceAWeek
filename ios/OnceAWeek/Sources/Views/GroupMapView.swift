import SwiftUI
import MapKit

struct PhotoCluster: Identifiable {
    let id: String
    let coordinate: CLLocationCoordinate2D
    let posts: [MomentPost]
}

struct GroupMapView: View {
    let group: GroupItem
    @Binding var focusPostId: String?
    var onOpenInCalendar: (MomentPost) -> Void

    @EnvironmentObject private var store: OnceAWeekStore

    @State private var cameraPosition: MapCameraPosition = .region(
        MKCoordinateRegion(
            center: CLLocationCoordinate2D(latitude: 49.0, longitude: 10.0),
            span: MKCoordinateSpan(latitudeDelta: 24, longitudeDelta: 24)
        )
    )
    @State private var currentSpan = MKCoordinateSpan(latitudeDelta: 24, longitudeDelta: 24)
    @State private var filterText = ""
    @State private var selectedAuthor: String?

    var body: some View {
        let palette = store.activeTheme.palette
        let allGeoPosts = store.posts.filter {
            $0.groupId == group.id && $0.latitude != nil && $0.longitude != nil
        }
        let authors = Array(Set(allGeoPosts.map(\.authorName))).sorted()
        let query = filterText.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()

        let filtered = allGeoPosts.filter { post in
            if let author = selectedAuthor, post.authorName != author { return false }
            if query.isEmpty { return true }
            return (post.locationName?.lowercased().contains(query) ?? false) ||
                post.caption.lowercased().contains(query) ||
                post.authorName.lowercased().contains(query)
        }
        let clusters = buildClusters(posts: filtered, span: currentSpan)

        ZStack(alignment: .top) {
            Map(position: $cameraPosition) {
                ForEach(clusters) { cluster in
                    Annotation(
                        cluster.posts.count == 1 ? (cluster.posts[0].locationName ?? cluster.posts[0].authorName) : "\(cluster.posts.count) Fotos",
                        coordinate: cluster.coordinate
                    ) {
                        Button {
                            if cluster.posts.count == 1 {
                                onOpenInCalendar(cluster.posts[0])
                            } else {
                                let newSpan = MKCoordinateSpan(
                                    latitudeDelta: max(0.05, currentSpan.latitudeDelta * 0.42),
                                    longitudeDelta: max(0.05, currentSpan.longitudeDelta * 0.42)
                                )
                                withAnimation(.easeInOut(duration: 0.35)) {
                                    cameraPosition = .region(MKCoordinateRegion(center: cluster.coordinate, span: newSpan))
                                }
                            }
                        } label: {
                            clusterMarker(cluster: cluster, palette: palette)
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .mapStyle(.standard)
            .onMapCameraChange(frequency: .continuous) { context in
                currentSpan = context.region.span
            }

            // Overlaid filter bar on top of the map
            VStack(spacing: 8) {
                HStack(spacing: 8) {
                    Image(systemName: "magnifyingglass").foregroundStyle(palette.muted)
                    TextField("Ort, Person oder Text filtern…", text: $filterText)
                        .textFieldStyle(.plain)
                    if !filterText.isEmpty {
                        Button { filterText = "" } label: {
                            Image(systemName: "xmark.circle.fill").foregroundStyle(palette.muted)
                        }
                        .frame(minWidth: 30, minHeight: 30)
                    }
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 10)
                .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(palette.ink.opacity(0.08), lineWidth: 1))

                if !authors.isEmpty {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            filterChip(title: "Alle (\(allGeoPosts.count))", active: selectedAuthor == nil, palette: palette) {
                                selectedAuthor = nil
                            }
                            ForEach(authors, id: \.self) { author in
                                filterChip(title: author, active: selectedAuthor == author, palette: palette) {
                                    selectedAuthor = selectedAuthor == author ? nil : author
                                }
                            }
                        }
                    }
                }
            }
            .padding(12)

            if allGeoPosts.isEmpty {
                VStack {
                    Spacer()
                    PaperCard(palette: palette) {
                        HStack(spacing: 10) {
                            Image(systemName: "mappin.slash").foregroundStyle(palette.primary)
                            Text("Füge einem Foto im Feed einen Ort hinzu, damit es hier erscheint.")
                                .font(.caption)
                                .foregroundStyle(palette.muted)
                        }
                        .padding(14)
                    }
                    .padding(16)
                }
            } else {
                VStack {
                    Spacer()
                    HStack {
                        Label("Tipp auf ein Bild öffnet den Kalender", systemImage: "calendar")
                            .font(.caption2.weight(.semibold))
                            .padding(.horizontal, 12)
                            .padding(.vertical, 7)
                            .background(.ultraThinMaterial, in: Capsule())
                        Spacer()
                    }
                    .padding(12)
                }
            }
        }
        .onAppear { applyFocusIfNeeded(allGeoPosts: allGeoPosts) }
        .onChange(of: focusPostId) { _, _ in applyFocusIfNeeded(allGeoPosts: allGeoPosts) }
    }

    private func applyFocusIfNeeded(allGeoPosts: [MomentPost]) {
        if let id = focusPostId,
           let post = allGeoPosts.first(where: { $0.id == id }),
           let lat = post.latitude, let lon = post.longitude {
            cameraPosition = .region(MKCoordinateRegion(
                center: CLLocationCoordinate2D(latitude: lat, longitude: lon),
                span: MKCoordinateSpan(latitudeDelta: 0.4, longitudeDelta: 0.4)
            ))
            focusPostId = nil
        } else if let first = allGeoPosts.first, let lat = first.latitude, let lon = first.longitude {
            cameraPosition = .region(MKCoordinateRegion(
                center: CLLocationCoordinate2D(latitude: lat, longitude: lon),
                span: MKCoordinateSpan(latitudeDelta: 12, longitudeDelta: 12)
            ))
        }
    }

    private func clusterMarker(cluster: PhotoCluster, palette: ThemePalette) -> some View {
        let preview = cluster.posts[0]
        let size: CGFloat = cluster.posts.count > 1 ? 58 : 48
        return ZStack(alignment: .topTrailing) {
            LocalImageView(url: store.storage.resolveAnyMedia(fileName: preview.mediaFileName))
                .frame(width: size, height: size)
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .strokeBorder(.white, lineWidth: 2.5)
                )
                .shadow(color: .black.opacity(0.28), radius: 6, y: 3)

            if cluster.posts.count > 1 {
                Text("\(cluster.posts.count)")
                    .font(.caption2.weight(.bold))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 6)
                    .padding(.vertical, 2)
                    .background(Capsule().fill(palette.primary))
                    .offset(x: 6, y: -6)
            }
        }
    }

    private func filterChip(title: String, active: Bool, palette: ThemePalette, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(active ? .white : palette.ink)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(Capsule().fill(active ? palette.primary : palette.card.opacity(0.95)))
                .shadow(color: .black.opacity(0.08), radius: 4, y: 2)
        }
        .frame(minHeight: 38)
    }

    private func buildClusters(posts: [MomentPost], span: MKCoordinateSpan) -> [PhotoCluster] {
        guard !posts.isEmpty else { return [] }
        let cellLat = max(0.02, span.latitudeDelta / 6.5)
        let cellLon = max(0.02, span.longitudeDelta / 6.5)
        var buckets: [String: [MomentPost]] = [:]

        for post in posts {
            guard let lat = post.latitude, let lon = post.longitude else { continue }
            let gx = Int(floor(lat / cellLat))
            let gy = Int(floor(lon / cellLon))
            let key = "\(gx)_\(gy)"
            buckets[key, default: []].append(post)
        }

        return buckets.map { key, items in
            let avgLat = items.compactMap(\.latitude).reduce(0, +) / Double(items.count)
            let avgLon = items.compactMap(\.longitude).reduce(0, +) / Double(items.count)
            return PhotoCluster(
                id: key,
                coordinate: CLLocationCoordinate2D(latitude: avgLat, longitude: avgLon),
                posts: items.sorted { $0.createdAt > $1.createdAt }
            )
        }
    }
}
