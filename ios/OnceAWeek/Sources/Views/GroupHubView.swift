import SwiftUI
import PhotosUI

struct GroupHubView: View {
    @EnvironmentObject private var store: OnceAWeekStore

    @State private var showArchived = false
    @State private var showCreateSheet = false
    @State private var showJoinSheet = false
    @State private var showProfileSheet = false
    @State private var showHelpSheet = false
    @State private var coverPickerGroupId: String?
    @State private var coverPickerItem: PhotosPickerItem?

    var body: some View {
        let palette = store.activeTheme.palette
        let activeGroups = store.sortedActiveGroups
        let archivedGroups = store.archivedGroups

        NavigationStack {
            GeometryReader { geo in
                let isWide = geo.size.width >= 720
                let columns = isWide
                    ? [GridItem(.flexible(), spacing: 14), GridItem(.flexible(), spacing: 14)]
                    : [GridItem(.flexible())]

                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        // Collapsible Archived section at top
                        if !archivedGroups.isEmpty {
                            PaperCard(palette: palette) {
                                VStack(alignment: .leading, spacing: 0) {
                                    Button {
                                        withAnimation(.easeInOut(duration: 0.2)) {
                                            showArchived.toggle()
                                        }
                                    } label: {
                                        HStack {
                                            Image(systemName: "archivebox.fill")
                                                .foregroundStyle(palette.secondary)
                                            Text("Archiviert (\(archivedGroups.count))")
                                                .font(.subheadline.weight(.semibold))
                                                .foregroundStyle(palette.ink)
                                            Spacer()
                                            Image(systemName: showArchived ? "chevron.up" : "chevron.down")
                                                .font(.caption.weight(.bold))
                                                .foregroundStyle(palette.muted)
                                        }
                                        .padding(14)
                                        .frame(minHeight: 48)
                                    }

                                    if showArchived {
                                        Divider().padding(.horizontal, 14)
                                        VStack(spacing: 10) {
                                            ForEach(archivedGroups) { group in
                                                groupRowCard(group: group, palette: palette)
                                            }
                                        }
                                        .padding(12)
                                    }
                                }
                            }
                        }

                        if activeGroups.isEmpty {
                            emptyState(palette: palette)
                        } else {
                            LazyVGrid(columns: columns, spacing: 14) {
                                ForEach(activeGroups) { group in
                                    groupRowCard(group: group, palette: palette)
                                }
                            }
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: isWide ? 1120 : 640)
                    .frame(maxWidth: .infinity)
                }
                .background(palette.bg.ignoresSafeArea())
            }
            .navigationTitle("OnceAWeek")
            .toolbar {
                ToolbarItemGroup(placement: .topBarTrailing) {
                    Button { showHelpSheet = true } label: {
                        Image(systemName: "questionmark.circle")
                    }
                    .accessibilityLabel("So funktioniert's")

                    Button { showJoinSheet = true } label: {
                        Image(systemName: "link.badge.plus")
                    }
                    .accessibilityLabel("Gruppe beitreten")

                    Button { showProfileSheet = true } label: {
                        AvatarBubbleView(
                            avatarFileName: store.profile?.avatarFileName,
                            characterOrEmoji: store.profile?.avatarEmoji ?? "char_hiker",
                            size: 32,
                            palette: palette
                        )
                    }
                    .accessibilityLabel("Profil & Designs")
                }
            }
            .safeAreaInset(edge: .bottom) {
                HStack {
                    Spacer()
                    Button {
                        showCreateSheet = true
                    } label: {
                        Label("Neue Gruppe", systemImage: "plus")
                            .font(.headline)
                            .foregroundStyle(.white)
                            .padding(.horizontal, 20)
                            .padding(.vertical, 14)
                            .background(Capsule().fill(palette.primary))
                            .shadow(color: palette.primary.opacity(0.32), radius: 12, y: 5)
                    }
                    .frame(minHeight: 48)
                    .padding(.trailing, 18)
                    .padding(.bottom, 12)
                }
            }
        }
        .photosPicker(isPresented: Binding(
            get: { coverPickerGroupId != nil },
            set: { if !$0 { coverPickerGroupId = nil } }
        ), selection: $coverPickerItem, matching: .images)
        .onChange(of: coverPickerItem) { _, newItem in
            guard let gid = coverPickerGroupId, let newItem else { return }
            Task {
                if let data = try? await newItem.loadTransferable(type: Data.self) {
                    store.updateGroupCover(groupId: gid, data: data)
                }
                coverPickerItem = nil
                coverPickerGroupId = nil
            }
        }
        .onChange(of: store.pendingInviteCode) { _, code in
            if code != nil { showJoinSheet = true }
        }
        .onAppear {
            if store.pendingInviteCode != nil { showJoinSheet = true }
        }
        .sheet(isPresented: $showCreateSheet) {
            CreateGroupSheet(palette: palette)
        }
        .sheet(isPresented: $showJoinSheet) {
            JoinGroupSheet(palette: palette)
        }
        .sheet(isPresented: $showProfileSheet) {
            ProfileThemeStudioView()
        }
        .sheet(isPresented: $showHelpSheet) {
            HelpGuideSheet(palette: palette)
        }
    }

    private func groupRowCard(group: GroupItem, palette: ThemePalette) -> some View {
        let memberCount = store.members.filter { $0.groupId == group.id && $0.role == MemberRole.active }.count
        let pendingCount = store.members.filter { $0.groupId == group.id && $0.role == MemberRole.pendingApproval }.count
        let postCount = store.posts.filter { $0.groupId == group.id }.count

        return PaperCard(palette: palette) {
            VStack(alignment: .leading, spacing: 0) {
                // Custom group cover photo displayed ABOVE group name
                if let coverFile = group.coverPhotoFileName {
                    LocalImageView(url: store.storage.coverUrl(fileName: coverFile))
                        .frame(maxWidth: .infinity)
                        .frame(height: 128)
                        .clipped()
                }

                HStack(spacing: 12) {
                    if group.coverPhotoFileName == nil {
                        ZStack {
                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                .fill(palette.chipBg)
                            Text(group.coverEmoji).font(.title2)
                        }
                        .frame(width: 48, height: 48)
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        HStack(spacing: 6) {
                            if group.isPinned {
                                Image(systemName: "pin.fill")
                                    .font(.caption2)
                                    .foregroundStyle(palette.primary)
                            }
                            Text(group.name)
                                .font(.headline)
                                .foregroundStyle(palette.ink)
                                .lineLimit(1)
                            if pendingCount > 0 {
                                Circle()
                                    .fill(Color.orange)
                                    .frame(width: 8, height: 8)
                            }
                        }

                        if group.pendingJoinState == "WAITING_APPROVAL" {
                            Text("Wartet auf Freigabe · \(group.pendingVerificationCode ?? "")")
                                .font(.caption)
                                .foregroundStyle(.orange)
                        } else {
                            Text("\(memberCount) Personen · \(postCount) Momente · \(DateUtils.formatScheduleSummary(csv: group.scheduleDaysCsv, hour: group.scheduleHour, minute: group.scheduleMinute))")
                                .font(.caption)
                                .foregroundStyle(palette.muted)
                                .lineLimit(1)
                        }
                    }

                    Spacer()

                    Menu {
                        Button {
                            store.togglePin(groupId: group.id)
                        } label: {
                            Label(group.isPinned ? "Pin lösen" : "Anpinnen", systemImage: group.isPinned ? "pin.slash" : "pin")
                        }
                        Button {
                            coverPickerGroupId = group.id
                        } label: {
                            Label("Gruppenbild wählen", systemImage: "photo")
                        }
                        if group.coverPhotoFileName != nil {
                            Button(role: .destructive) {
                                store.updateGroupCover(groupId: group.id, data: nil)
                            } label: {
                                Label("Gruppenbild entfernen", systemImage: "trash")
                            }
                        }
                        Button {
                            store.toggleArchive(groupId: group.id)
                        } label: {
                            Label(group.isArchived ? "Wiederherstellen" : "Archivieren", systemImage: group.isArchived ? "tray.and.arrow.up" : "archivebox")
                        }
                    } label: {
                        Image(systemName: "ellipsis")
                            .foregroundStyle(palette.muted)
                            .frame(width: 48, height: 48)
                    }
                    .accessibilityLabel("Gruppenoptionen")
                }
                .padding(14)
            }
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
            .contentShape(Rectangle())
            .onTapGesture {
                store.openGroupId = group.id
            }
        }
    }

    private func emptyState(palette: ThemePalette) -> some View {
        PaperCard(palette: palette) {
            VStack(spacing: 14) {
                Image(systemName: "photo.on.rectangle.angled")
                    .font(.system(size: 44))
                    .foregroundStyle(palette.primary)
                Text("Noch keine Gruppen")
                    .font(.headline)
                    .foregroundStyle(palette.ink)
                Text("Erstelle eure erste private Gruppe oder tritt über einen Einladungs-Link bei.")
                    .font(.subheadline)
                    .foregroundStyle(palette.muted)
                    .multilineTextAlignment(.center)
                HStack(spacing: 12) {
                    Button { showJoinSheet = true } label: {
                        Text("Beitreten")
                            .font(.subheadline.weight(.semibold))
                            .padding(.horizontal, 16)
                            .padding(.vertical, 10)
                            .background(Capsule().fill(palette.chipBg))
                    }
                    .frame(minHeight: 48)

                    Button { showCreateSheet = true } label: {
                        Text("Erstellen")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 10)
                            .background(Capsule().fill(palette.primary))
                    }
                    .frame(minHeight: 48)
                }
            }
            .frame(maxWidth: .infinity)
            .padding(28)
        }
    }
}

private struct CreateGroupSheet: View {
    let palette: ThemePalette
    @EnvironmentObject private var store: OnceAWeekStore
    @Environment(\.dismiss) private var dismiss

    @State private var name = ""
    @State private var emoji = "📷"
    @State private var selectedDays: Set<Int> = [7]
    @State private var time = Calendar.current.date(from: DateComponents(hour: 19, minute: 0)) ?? Date()
    @State private var requireAll = true
    @State private var coverItem: PhotosPickerItem?
    @State private var coverData: Data?

    var body: some View {
        NavigationStack {
            Form {
                Section("Gruppe") {
                    TextField("Gruppenname (z. B. Beste Freunde)", text: $name)
                    HStack {
                        Text("Symbol (Emoji)")
                        Spacer()
                        TextField("📷", text: $emoji)
                            .multilineTextAlignment(.trailing)
                            .frame(width: 60)
                    }
                    PhotosPicker(selection: $coverItem, matching: .images) {
                        Label(coverData == nil ? "Gruppenbild wählen (optional)" : "Gruppenbild ausgewählt ✓", systemImage: "photo")
                    }
                }
                Section("Wöchentlicher Termin") {
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 7), spacing: 6) {
                        ForEach(DateUtils.weekDays, id: \.iso) { day in
                            let on = selectedDays.contains(day.iso)
                            Button {
                                if on && selectedDays.count > 1 { selectedDays.remove(day.iso) }
                                else { selectedDays.insert(day.iso) }
                            } label: {
                                Text(day.short)
                                    .font(.caption.weight(.bold))
                                    .frame(maxWidth: .infinity, minHeight: 38)
                                    .foregroundStyle(on ? .white : palette.ink)
                                    .background(RoundedRectangle(cornerRadius: 8).fill(on ? palette.primary : palette.chipBg))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    DatePicker("Uhrzeit", selection: $time, displayedComponents: .hourAndMinute)
                }
                Section("Sicherheit") {
                    Toggle("Alle Mitglieder müssen neue Anfragen freigeben", isOn: $requireAll)
                }
            }
            .navigationTitle("Neue Gruppe")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Abbrechen") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Erstellen") {
                        let c = Calendar.current.dateComponents([.hour, .minute], from: time)
                        store.createGroup(
                            name: name,
                            emoji: emoji,
                            days: selectedDays,
                            hour: c.hour ?? 19,
                            minute: c.minute ?? 0,
                            requireAll: requireAll,
                            coverData: coverData
                        )
                        dismiss()
                    }
                    .disabled(name.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
            .onChange(of: coverItem) { _, item in
                Task {
                    coverData = try? await item?.loadTransferable(type: Data.self)
                }
            }
        }
    }
}

private struct JoinGroupSheet: View {
    let palette: ThemePalette
    @EnvironmentObject private var store: OnceAWeekStore
    @Environment(\.dismiss) private var dismiss

    @State private var rawCode = ""
    @State private var manualHost = ""

    var body: some View {
        NavigationStack {
            Form {
                Section("Einladungs-Link oder Beitrittscode") {
                    TextField("onceaweek://join?code=OAW1-…", text: $rawCode, axis: .vertical)
                        .lineLimit(3...6)
                    Button {
                        if let clip = UIPasteboard.general.string {
                            rawCode = clip
                        }
                    } label: {
                        Label("Aus Zwischenablage einfügen", systemImage: "doc.on.clipboard")
                    }
                }
                Section {
                    TextField("z. B. 192.168.1.42:8421", text: $manualHost)
                        .keyboardType(.numbersAndPunctuation)
                } header: {
                    Text("IP-Adresse (optional)")
                } footer: {
                    Text("Der Beitrittscode enthält meist schon die lokale Adresse. Gib sie nur manuell ein, falls der direkte Kontakt nicht klappt.")
                }
            }
            .navigationTitle("Gruppe beitreten")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Abbrechen") {
                        store.pendingInviteCode = nil
                        dismiss()
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Anfragen") {
                        store.joinGroup(rawCode: rawCode, manualHostPort: manualHost)
                        store.pendingInviteCode = nil
                        dismiss()
                    }
                    .disabled(CryptoService.parseFriendshipCode(rawCode) == nil)
                }
            }
            .onAppear {
                if let pending = store.pendingInviteCode {
                    rawCode = pending
                }
            }
        }
    }
}
