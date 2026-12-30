import SwiftUI
import PhotosUI

struct OnboardingView: View {
    @EnvironmentObject private var store: OnceAWeekStore

    @State private var name = ""
    @State private var bio = ""
    @State private var selectedCharacter = adventureCharacters[0].id
    @State private var selectedPhotoItem: PhotosPickerItem?
    @State private var avatarData: Data?
    @State private var showHowItWorks = false

    var body: some View {
        let palette = store.activeTheme.palette

        GeometryReader { geo in
            let isWide = geo.size.width >= 760
            ScrollView {
                Group {
                    if isWide {
                        HStack(alignment: .top, spacing: 32) {
                            heroSection(palette: palette)
                                .frame(maxWidth: 420)
                            formSection(palette: palette)
                                .frame(maxWidth: 500)
                        }
                        .padding(32)
                        .frame(maxWidth: 1000)
                        .frame(maxWidth: .infinity)
                    } else {
                        VStack(spacing: 22) {
                            heroSection(palette: palette)
                            formSection(palette: palette)
                        }
                        .padding(20)
                        .frame(maxWidth: 560)
                        .frame(maxWidth: .infinity)
                    }
                }
            }
            .background(palette.bg.ignoresSafeArea())
        }
        .onChange(of: selectedPhotoItem) { _, newItem in
            Task {
                if let data = try? await newItem?.loadTransferable(type: Data.self) {
                    avatarData = data
                }
            }
        }
        .sheet(isPresented: $showHowItWorks) {
            HelpGuideSheet(palette: palette)
        }
    }

    private func heroSection(palette: ThemePalette) -> some View {
        VStack(spacing: 16) {
            ZStack {
                Circle()
                    .fill(
                        LinearGradient(
                            colors: [palette.iconTop, palette.iconBottom],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .frame(width: 148, height: 148)
                    .shadow(color: palette.primary.opacity(0.28), radius: 22, y: 12)

                Circle()
                    .fill(.white.opacity(0.14))
                    .frame(width: 112, height: 112)

                Image(systemName: "camera.aperture")
                    .font(.system(size: 62, weight: .semibold))
                    .foregroundStyle(.white)
            }
            .padding(.top, 12)

            VStack(spacing: 8) {
                Text("OnceAWeek")
                    .font(.largeTitle.weight(.bold))
                    .foregroundStyle(palette.ink)

                Text("Euer privates Album für gemeinsame Momente — direkt von Gerät zu Gerät, ohne Cloud.")
                    .font(.body)
                    .foregroundStyle(palette.muted)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 8)
            }

            Button {
                showHowItWorks = true
            } label: {
                Label("So funktioniert's", systemImage: "questionmark.circle.fill")
                    .font(.subheadline.weight(.semibold))
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(Capsule().fill(palette.chipBg))
                    .foregroundStyle(palette.primary)
            }
            .frame(minHeight: 48)
        }
    }

    private func formSection(palette: ThemePalette) -> some View {
        VStack(spacing: 16) {
            PaperCard(palette: palette) {
                VStack(alignment: .leading, spacing: 16) {
                    Text("Dein Profil")
                        .font(.headline)
                        .foregroundStyle(palette.ink)

                    HStack(spacing: 14) {
                        ZStack {
                            if let avatarData, let ui = UIImage(data: avatarData) {
                                Image(uiImage: ui)
                                    .resizable()
                                    .scaledToFill()
                            } else {
                                LinearGradient(
                                    colors: [palette.primary.opacity(0.22), palette.secondary.opacity(0.22)],
                                    startPoint: .topLeading,
                                    endPoint: .bottomTrailing
                                )
                                Text(avatarGlyph(for: selectedCharacter))
                                    .font(.system(size: 32))
                            }
                        }
                        .frame(width: 68, height: 68)
                        .clipShape(Circle())
                        .overlay(Circle().strokeBorder(palette.primary.opacity(0.4), lineWidth: 2))

                        VStack(alignment: .leading, spacing: 6) {
                            PhotosPicker(selection: $selectedPhotoItem, matching: .images) {
                                Label("Eigenes Foto wählen", systemImage: "photo.on.rectangle")
                                    .font(.subheadline.weight(.semibold))
                            }
                            .frame(minHeight: 44)
                            Text("Oder Figur unten antippen")
                                .font(.caption)
                                .foregroundStyle(palette.muted)
                        }
                    }

                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 3), spacing: 8) {
                        ForEach(adventureCharacters) { item in
                            let isSelected = selectedCharacter == item.id && avatarData == nil
                            Button {
                                avatarData = nil
                                selectedCharacter = item.id
                            } label: {
                                VStack(spacing: 4) {
                                    Text(item.emoji).font(.title2)
                                    Text(item.label)
                                        .font(.caption.weight(.medium))
                                        .foregroundStyle(palette.ink)
                                }
                                .frame(maxWidth: .infinity, minHeight: 60)
                                .background(
                                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                                        .fill(isSelected ? palette.primary.opacity(0.18) : palette.chipBg.opacity(0.6))
                                )
                                .overlay(
                                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                                        .strokeBorder(isSelected ? palette.primary : .clear, lineWidth: 1.5)
                                )
                            }
                        }
                    }

                    VStack(alignment: .leading, spacing: 8) {
                        Text("Anzeigename")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(palette.muted)
                        TextField("z. B. Lena", text: $name)
                            .textFieldStyle(.plain)
                            .padding(12)
                            .background(RoundedRectangle(cornerRadius: 12).fill(palette.chipBg.opacity(0.7)))
                    }

                    VStack(alignment: .leading, spacing: 8) {
                        Text("Kurzer Spruch (optional)")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(palette.muted)
                        TextField("z. B. Immer unterwegs mit Kamera", text: $bio)
                            .textFieldStyle(.plain)
                            .padding(12)
                            .background(RoundedRectangle(cornerRadius: 12).fill(palette.chipBg.opacity(0.7)))
                    }
                }
                .padding(18)
            }

            // Connection guide preview
            PaperCard(palette: palette) {
                VStack(alignment: .leading, spacing: 10) {
                    Label("Beitrittscode vs. IP-Adresse", systemImage: "network")
                        .font(.subheadline.weight(.bold))
                        .foregroundStyle(palette.ink)

                    Text("• Beitrittscode / Link: Enthält Gruppenschlüssel & Namen — einfach antippen oder einfügen.\n• IP-Adresse (z. B. 192.168.1.42:8421): Nur nötig, wenn beide Geräte im gleichen WLAN sitzen oder ein eigener Hotspot aktiv ist.")
                        .font(.caption)
                        .foregroundStyle(palette.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .padding(16)
            }

            Button {
                store.saveProfile(name: name, bio: bio, characterId: selectedCharacter, avatarData: avatarData)
            } label: {
                Text("Los geht's")
                    .font(.headline)
                    .foregroundStyle(.white)
                    .frame(maxWidth: .infinity, minHeight: 54)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(name.trimmingCharacters(in: .whitespaces).isEmpty ? palette.muted.opacity(0.4) : palette.primary)
                    )
            }
            .disabled(name.trimmingCharacters(in: .whitespaces).isEmpty)
        }
    }
}

struct HelpGuideSheet: View {
    let palette: ThemePalette
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    guideRow(
                        icon: "person.2.fill",
                        title: "1. Gruppe erstellen oder beitreten",
                        body: "Erstelle ein privates Album oder tritt über einen Einladungs-Link (onceaweek://join) bzw. Beitrittscode (OAW1-...) bei."
                    )
                    guideRow(
                        icon: "key.fill",
                        title: "2. Beitrittscode vs. IP-Adresse",
                        body: "Der Beitrittscode oder Link identifiziert die Gruppe und sichert die Anfrage per Prüfcode. Die IP-Adresse (z. B. 192.168.1.42:8421) dient nur der direkten Übertragung zwischen euren Geräten im lokalen WLAN."
                    )
                    guideRow(
                        icon: "lock.shield.fill",
                        title: "3. Keine Cloud, kein Server",
                        body: "Alle Fotos und Metadaten bleiben lokal auf euren Geräten und sind vom iCloud-Backup ausgeschlossen. Die Synchronisation läuft verschlüsselt (AES-256-GCM & HMAC-SHA256) direkt zwischen iPhone, iPad und Android."
                    )
                    guideRow(
                        icon: "map.fill",
                        title: "4. Feed, Kalender, Karte & Alben",
                        body: "Füge Bildern einen Ort hinzu, entdecke sie geclustert auf der Karte und springe per Tipp auf ein Bild direkt in den passenden Kalendertag."
                    )
                }
                .padding(20)
            }
            .background(palette.bg.ignoresSafeArea())
            .navigationTitle("So funktioniert's")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Fertig") { dismiss() }
                }
            }
        }
    }

    private func guideRow(icon: String, title: String, body: String) -> some View {
        PaperCard(palette: palette) {
            HStack(alignment: .top, spacing: 12) {
                Image(systemName: icon)
                    .font(.title3)
                    .foregroundStyle(palette.primary)
                    .frame(width: 32)
                VStack(alignment: .leading, spacing: 4) {
                    Text(title).font(.subheadline.weight(.bold)).foregroundStyle(palette.ink)
                    Text(body).font(.caption).foregroundStyle(palette.muted)
                }
            }
            .padding(14)
        }
    }
}
