import SwiftUI
import UserNotifications

struct GroupSettingsView: View {
    let groupId: String
    @EnvironmentObject private var store: OnceAWeekStore
    @Environment(\.dismiss) private var dismiss

    @State private var name = ""
    @State private var emoji = "📷"
    @State private var selectedDays: Set<Int> = [7]
    @State private var time = Date()
    @State private var requireAll = true
    @State private var newLabel = ""
    @State private var newHostPort = ""
    @State private var showLeaveAlert = false

    var body: some View {
        let palette = store.activeTheme.palette
        guard let group = store.groups.first(where: { $0.id == groupId }) else {
            return AnyView(EmptyView())
        }
        let code = store.buildFriendshipCode(for: group)
        let inviteLink = CryptoService.buildInviteLink(friendshipCode: code)
        let inviteLabel = CryptoService.buildInviteLabel(groupName: group.name)
        let shareText = CryptoService.buildInviteShareText(groupName: group.name, friendshipCode: code)
        let activeMembers = store.members.filter { $0.groupId == group.id && $0.role == MemberRole.active }
        let pendingMembers = store.members.filter { $0.groupId == group.id && $0.role == MemberRole.pendingApproval }
        let groupEndpoints = store.endpoints.filter { $0.groupId == group.id }
        let localIp = LocalPeerServer.primaryLocalIpAddress()

        return AnyView(
            NavigationStack {
                Form {
                    // Cover & Quick actions
                    Section("Gruppe") {
                        if let cover = group.coverPhotoFileName {
                            LocalImageView(url: store.storage.coverUrl(fileName: cover))
                                .frame(maxWidth: .infinity)
                                .frame(height: 150)
                                .clipped()
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                        }
                        TextField("Gruppenname", text: $name)
                        HStack {
                            Text("Symbol (Emoji)")
                            Spacer()
                            TextField("📷", text: $emoji)
                                .multilineTextAlignment(.trailing)
                                .frame(width: 60)
                        }
                        Button {
                            store.togglePin(groupId: group.id)
                        } label: {
                            Label(group.isPinned ? "Pin lösen" : "Gruppe anpinnen", systemImage: group.isPinned ? "pin.slash" : "pin")
                        }
                        Button {
                            store.toggleArchive(groupId: group.id)
                        } label: {
                            Label(group.isArchived ? "Wiederherstellen" : "Gruppe archivieren", systemImage: group.isArchived ? "tray.and.arrow.up" : "archivebox")
                        }
                    }

                    // Invite Hyperlink & Code
                    Section {
                        if let url = URL(string: inviteLink) {
                            Link(destination: url) {
                                Text(inviteLabel)
                                    .font(.subheadline.weight(.semibold))
                                    .underline()
                                    .foregroundStyle(palette.primary)
                            }
                        } else {
                            Text(inviteLabel).font(.subheadline.weight(.semibold))
                        }

                        ShareLink(item: shareText) {
                            Label("Link teilen", systemImage: "square.and.arrow.up")
                                .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        Button {
                            UIPasteboard.general.string = shareText
                            store.showToast("Einladungs-Link kopiert.")
                        } label: {
                            Label("Link kopieren", systemImage: "doc.on.doc")
                                .frame(maxWidth: .infinity, alignment: .leading)
                        }

                        VStack(alignment: .leading, spacing: 4) {
                            Text("Beitrittscode").font(.caption).foregroundStyle(palette.muted)
                            Text(code)
                                .font(.caption2.monospaced())
                                .textSelection(.enabled)
                                .lineLimit(2)
                        }

                        Button("Link & Code erneuern") {
                            store.rotateInviteToken(groupId: group.id)
                        }
                    } header: {
                        Text("Freunde einladen (Hyperlink)")
                    } footer: {
                        Text("Der Link öffnet OnceAWeek auf iPhone, iPad und Android direkt im Beitrittsfenster.")
                    }

                    // Pending Approvals (2-factor verification code)
                    if !pendingMembers.isEmpty {
                        Section("Offene Anfragen (\(pendingMembers.count))") {
                            ForEach(pendingMembers) { m in
                                VStack(alignment: .leading, spacing: 8) {
                                    HStack {
                                        Text(avatarGlyph(for: m.avatarEmoji)).font(.title3)
                                        VStack(alignment: .leading) {
                                            Text(m.displayName).font(.subheadline.weight(.bold))
                                            Text("Prüfcode: \(m.verificationCode ?? "—")")
                                                .font(.caption.monospaced())
                                                .foregroundStyle(.orange)
                                        }
                                        Spacer()
                                    }
                                    HStack {
                                        Button("Freigeben") {
                                            store.castApprovalVote(groupId: group.id, targetDeviceId: m.deviceId, approved: true)
                                        }
                                        .buttonStyle(.borderedProminent)
                                        Button("Ablehnen", role: .destructive) {
                                            store.castApprovalVote(groupId: group.id, targetDeviceId: m.deviceId, approved: false)
                                        }
                                        .buttonStyle(.bordered)
                                    }
                                }
                                .padding(.vertical, 4)
                            }
                        }
                    }

                    // Members
                    Section("Mitglieder (\(activeMembers.count))") {
                        ForEach(activeMembers) { m in
                            HStack {
                                Text(avatarGlyph(for: m.avatarEmoji))
                                Text(m.displayName)
                                Spacer()
                                if m.isLocalSelf {
                                    Text("Du").font(.caption).foregroundStyle(palette.muted)
                                }
                            }
                        }
                    }

                    // Schedule & Reminders
                    Section("Zeitplan & Erinnerung") {
                        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 7), spacing: 6) {
                            ForEach(DateUtils.weekDays, id: \.iso) { day in
                                let on = selectedDays.contains(day.iso)
                                Button {
                                    if on && selectedDays.count > 1 { selectedDays.remove(day.iso) }
                                    else { selectedDays.insert(day.iso) }
                                } label: {
                                    Text(day.short)
                                        .font(.caption.weight(.bold))
                                        .frame(maxWidth: .infinity, minHeight: 36)
                                        .foregroundStyle(on ? .white : palette.ink)
                                        .background(RoundedRectangle(cornerRadius: 8).fill(on ? palette.primary : palette.chipBg))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        DatePicker("Uhrzeit", selection: $time, displayedComponents: .hourAndMinute)
                        Toggle("Alle Mitglieder müssen neue Anfragen freigeben", isOn: $requireAll)
                        Button("Test-Erinnerung senden") {
                            sendTestReminder(groupName: group.name)
                        }
                    }

                    // Direct P2P Endpoints
                    Section {
                        HStack {
                            Text("Dieses Gerät")
                            Spacer()
                            Text(localIp.map { "\($0):\(store.peerServer.activePort)" } ?? "Offline")
                                .font(.caption.monospaced())
                                .foregroundStyle(palette.muted)
                        }
                        ForEach(groupEndpoints) { ep in
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(ep.label).font(.subheadline)
                                    Text(ep.hostPort).font(.caption.monospaced()).foregroundStyle(palette.muted)
                                }
                                Spacer()
                                Button(role: .destructive) {
                                    store.removeEndpoint(id: ep.id)
                                } label: {
                                    Image(systemName: "trash")
                                }
                                .buttonStyle(.borderless)
                            }
                        }
                        TextField("Name (z. B. Lukas iPhone)", text: $newLabel)
                        TextField("IP:Port (z. B. 192.168.1.42:8421)", text: $newHostPort)
                            .keyboardType(.numbersAndPunctuation)
                        Button("Adresse hinzufügen") {
                            store.addEndpoint(groupId: group.id, label: newLabel, hostPort: newHostPort)
                            newLabel = ""
                            newHostPort = ""
                        }
                        .disabled(newHostPort.trimmingCharacters(in: .whitespaces).isEmpty)
                    } header: {
                        Text("Direkte Peer-Adressen (WLAN)")
                    }

                    Section {
                        Button("Gruppe verlassen", role: .destructive) {
                            showLeaveAlert = true
                        }
                    }
                }
                .navigationTitle("Gruppeneinstellungen")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Schließen") { dismiss() }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Speichern") {
                            let c = Calendar.current.dateComponents([.hour, .minute], from: time)
                            store.updateGroupSettings(
                                groupId: group.id,
                                name: name,
                                emoji: emoji,
                                days: selectedDays,
                                hour: c.hour ?? 19,
                                minute: c.minute ?? 0,
                                requireAll: requireAll
                            )
                            dismiss()
                        }
                    }
                }
                .onAppear {
                    name = group.name
                    emoji = group.coverEmoji
                    selectedDays = DateUtils.parseScheduleDays(group.scheduleDaysCsv)
                    time = Calendar.current.date(from: DateComponents(hour: group.scheduleHour, minute: group.scheduleMinute)) ?? Date()
                    requireAll = group.requireAllApprovals
                }
                .alert("Gruppe wirklich verlassen?", isPresented: $showLeaveAlert) {
                    Button("Abbrechen", role: .cancel) {}
                    Button("Verlassen", role: .destructive) {
                        store.leaveGroup(groupId: group.id)
                        dismiss()
                    }
                } message: {
                    Text("Alle lokalen Kopien dieser Gruppe werden von diesem Gerät entfernt.")
                }
            }
        )
    }

    private func sendTestReminder(groupName: String) {
        let center = UNUserNotificationCenter.current()
        center.requestAuthorization(options: [.alert, .sound]) { granted, _ in
            guard granted else { return }
            let content = UNMutableNotificationContent()
            content.title = "OnceAWeek · \(groupName)"
            content.body = "Zeit für euren gemeinsamen Moment!"
            content.sound = .default
            let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 2, repeats: false)
            center.add(UNNotificationRequest(identifier: "oaw_test_\(UUID().uuidString)", content: content, trigger: trigger))
        }
        store.showToast("Test-Erinnerung in 2 Sek.")
    }
}
