import SwiftUI
import PhotosUI

struct ProfileThemeStudioView: View {
    @EnvironmentObject private var store: OnceAWeekStore
    @Environment(\.dismiss) private var dismiss

    @State private var name = ""
    @State private var bio = ""
    @State private var selectedCharacter = adventureCharacters[0].id
    @State private var photoItem: PhotosPickerItem?
    @State private var avatarData: Data?
    @State private var techExpanded = false

    var body: some View {
        let palette = store.activeTheme.palette

        NavigationStack {
            GeometryReader { geo in
                let isWide = geo.size.width >= 760
                ScrollView {
                    Group {
                        if isWide {
                            HStack(alignment: .top, spacing: 20) {
                                VStack(spacing: 16) {
                                    profileCard(palette: palette)
                                    techExplanationCard(palette: palette)
                                }
                                .frame(maxWidth: .infinity)
                                themesCard(palette: palette)
                                    .frame(maxWidth: .infinity)
                            }
                        } else {
                            VStack(spacing: 16) {
                                profileCard(palette: palette)
                                techExplanationCard(palette: palette)
                                themesCard(palette: palette)
                            }
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: isWide ? 1080 : 620)
                    .frame(maxWidth: .infinity)
                }
                .background(palette.bg.ignoresSafeArea())
            }
            .navigationTitle("Profil & Designs")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Fertig") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Speichern") {
                        store.saveProfile(name: name, bio: bio, characterId: selectedCharacter, avatarData: avatarData)
                    }
                    .disabled(name.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
            .onAppear {
                if let p = store.profile {
                    name = p.displayName
                    bio = p.bio
                    selectedCharacter = p.avatarEmoji
                }
            }
            .onChange(of: photoItem) { _, item in
                Task {
                    avatarData = try? await item?.loadTransferable(type: Data.self)
                }
            }
        }
    }

    private func profileCard(palette: ThemePalette) -> some View {
        PaperCard(palette: palette) {
            VStack(alignment: .leading, spacing: 14) {
                Text("Dein Profil").font(.headline).foregroundStyle(palette.ink)

                HStack(spacing: 14) {
                    if let avatarData, let ui = UIImage(data: avatarData) {
                        Image(uiImage: ui)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 64, height: 64)
                            .clipShape(Circle())
                    } else {
                        AvatarBubbleView(
                            avatarFileName: store.profile?.avatarFileName,
                            characterOrEmoji: selectedCharacter,
                            size: 64,
                            palette: palette
                        )
                    }

                    PhotosPicker(selection: $photoItem, matching: .images) {
                        Label("Profilbild ändern", systemImage: "photo")
                            .font(.subheadline.weight(.semibold))
                    }
                    .frame(minHeight: 44)
                }

                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 3), spacing: 8) {
                    ForEach(adventureCharacters) { item in
                        let on = selectedCharacter == item.id && avatarData == nil
                        Button {
                            avatarData = nil
                            selectedCharacter = item.id
                        } label: {
                            VStack(spacing: 2) {
                                Text(item.emoji).font(.title3)
                                Text(item.label).font(.caption2.weight(.medium)).foregroundStyle(palette.ink)
                            }
                            .frame(maxWidth: .infinity, minHeight: 54)
                            .background(RoundedRectangle(cornerRadius: 12).fill(on ? palette.primary.opacity(0.18) : palette.chipBg.opacity(0.6)))
                            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(on ? palette.primary : .clear, lineWidth: 1.5))
                        }
                    }
                }

                TextField("Anzeigename", text: $name)
                    .textFieldStyle(.plain)
                    .padding(12)
                    .background(RoundedRectangle(cornerRadius: 12).fill(palette.chipBg.opacity(0.7)))

                TextField("Kurzer Spruch (optional)", text: $bio)
                    .textFieldStyle(.plain)
                    .padding(12)
                    .background(RoundedRectangle(cornerRadius: 12).fill(palette.chipBg.opacity(0.7)))
            }
            .padding(16)
        }
    }

    private func techExplanationCard(palette: ThemePalette) -> some View {
        let localIp = LocalPeerServer.primaryLocalIpAddress()
        let status = store.peerServer.isRunning
            ? "Aktiv · \(localIp ?? "lokal"):\(store.peerServer.activePort)"
            : "Bereit (Port \(store.peerServer.activePort))"

        return PaperCard(palette: palette) {
            VStack(alignment: .leading, spacing: 12) {
                Button {
                    withAnimation(.easeInOut(duration: 0.22)) {
                        techExpanded.toggle()
                    }
                } label: {
                    HStack(spacing: 10) {
                        Image(systemName: "network.badge.shield.half.filled")
                            .font(.title3)
                            .foregroundStyle(palette.primary)
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Technik: Senden ohne Server")
                                .font(.subheadline.weight(.bold))
                                .foregroundStyle(palette.ink)
                            Text(status)
                                .font(.caption.monospaced())
                                .foregroundStyle(palette.muted)
                        }
                        Spacer()
                        Image(systemName: techExpanded ? "chevron.up" : "chevron.down")
                            .font(.caption.weight(.bold))
                            .foregroundStyle(palette.muted)
                    }
                    .frame(minHeight: 48)
                }

                if techExpanded {
                    Divider()

                    // Mini P2P diagram
                    HStack(spacing: 8) {
                        diagramNode(icon: "iphone", label: "Dein Gerät", palette: palette)
                        VStack(spacing: 2) {
                            Image(systemName: "arrow.left.arrow.right")
                                .font(.caption.weight(.bold))
                                .foregroundStyle(palette.primary)
                            Text("AES-256-GCM")
                                .font(.system(size: 9, weight: .bold, design: .monospaced))
                                .foregroundStyle(palette.secondary)
                        }
                        .frame(maxWidth: .infinity)
                        diagramNode(icon: "person.2.fill", label: "Freunde (iOS/Android)", palette: palette)
                    }
                    .padding(10)
                    .background(RoundedRectangle(cornerRadius: 12).fill(palette.chipBg.opacity(0.6)))

                    VStack(alignment: .leading, spacing: 8) {
                        techStep("1. Kein zentraler Server", "Jede App startet einen lokalen HTTP/1.1-Peer-Dienst (NWListener auf iOS, ServerSocket auf Android) im eigenen WLAN/Hotspot auf Port \(store.peerServer.activePort).")
                        techStep("2. Einladung & Schlüsselübergabe", "Beim Beitritt per Link (onceaweek://join) oder Code (OAW1-...) sendet dein Gerät seinen RSA-2048-Public-Key. Nach Freigabe aller Mitglieder wird der 256-Bit-Gruppenschlüssel per RSA-OAEP-SHA256 verschlüsselt übergeben.")
                        techStep("3. Signierte Anfragen (HMAC-SHA256)", "Jede Sync-Anfrage trägt X-OAW-Device, X-OAW-Timestamp (±5 Min. Schutz vor Replays) und X-OAW-Sig über METHODE|PFAD|ZEIT|GERÄT.")
                        techStep("4. Verschlüsselter Abgleich & Medien", "Beiträge, Orte, Kommentare und Fotos werden als AES-256-GCM-Paket ([12B IV][Daten][16B Tag]) direkt übertragen und per SHA-256 dedupliziert. Kein iCloud-Backup.")
                    }
                }
            }
            .padding(16)
        }
    }

    private func diagramNode(icon: String, label: String, palette: ThemePalette) -> some View {
        VStack(spacing: 4) {
            Image(systemName: icon)
                .font(.title3)
                .foregroundStyle(palette.ink)
            Text(label)
                .font(.caption2.weight(.semibold))
                .foregroundStyle(palette.muted)
                .multilineTextAlignment(.center)
        }
        .padding(8)
        .background(RoundedRectangle(cornerRadius: 10).fill(palette.card))
    }

    private func techStep(_ title: String, _ detail: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).font(.caption.weight(.bold))
            Text(detail).font(.caption).foregroundStyle(.secondary)
        }
    }

    private func themesCard(palette: ThemePalette) -> some View {
        let classics = AppThemeId.allCases.filter { !$0.isSeasonal }
        let seasonals = AppThemeId.allCases.filter(\.isSeasonal)

        return PaperCard(palette: palette) {
            VStack(alignment: .leading, spacing: 14) {
                Text("Designs & App-Symbol").font(.headline).foregroundStyle(palette.ink)

                Text("Klassisch").font(.caption.weight(.semibold)).foregroundStyle(palette.muted)
                themeGrid(items: classics)

                Text("Saisonal").font(.caption.weight(.semibold)).foregroundStyle(palette.muted)
                themeGrid(items: seasonals)
            }
            .padding(16)
        }
    }

    private func themeGrid(items: [AppThemeId]) -> some View {
        LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible(), spacing: 10)], spacing: 10) {
            ForEach(items) { theme in
                let p = theme.palette
                let selected = store.activeTheme == theme
                Button {
                    store.selectTheme(theme)
                } label: {
                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            Circle()
                                .fill(LinearGradient(colors: [p.iconTop, p.iconBottom], startPoint: .topLeading, endPoint: .bottomTrailing))
                                .frame(width: 28, height: 28)
                                .overlay(Text(theme.badgeEmoji).font(.caption))
                            Spacer()
                            if selected {
                                Image(systemName: "checkmark.circle.fill")
                                    .foregroundStyle(p.primary)
                            }
                        }
                        Text(theme.displayName)
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(p.ink)
                        Text(theme.subtitle)
                            .font(.caption2)
                            .foregroundStyle(p.muted)
                    }
                    .padding(12)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(p.bg))
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(selected ? p.primary : p.ink.opacity(0.1), lineWidth: selected ? 2.5 : 1)
                    )
                }
                .buttonStyle(.plain)
            }
        }
    }
}
