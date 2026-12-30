import SwiftUI
import UIKit

@MainActor
final class OnceAWeekStore: ObservableObject {
    @Published var profile: UserProfile?
    @Published var groups: [GroupItem] = []
    @Published var members: [GroupMember] = []
    @Published var votes: [ApprovalVote] = []
    @Published var albums: [AlbumItem] = []
    @Published var posts: [MomentPost] = []
    @Published var comments: [CommentItem] = []
    @Published var reactions: [ReactionItem] = []
    @Published var endpoints: [PeerEndpoint] = []

    @Published var isSyncing = false
    @Published var toastMessage: String?
    @Published var pendingInviteCode: String?
    @Published var openGroupId: String?

    let storage = LocalStorageStore()
    let syncClient = LocalPeerSyncClient()
    private(set) var peerServer: LocalPeerServer!

    var activeTheme: AppThemeId {
        AppThemeId(rawValue: profile?.themeId ?? "") ?? .polaroid
    }

    var sortedActiveGroups: [GroupItem] {
        groups.filter { !$0.isArchived }
            .sorted { a, b in a.isPinned != b.isPinned ? a.isPinned : a.createdAt > b.createdAt }
    }

    var archivedGroups: [GroupItem] {
        groups.filter(\.isArchived).sorted { $0.createdAt > $1.createdAt }
    }

    init() {
        let state = storage.loadState()
        profile = state.profile
        groups = state.groups
        members = state.members
        votes = state.votes
        albums = state.albums
        posts = state.posts
        comments = state.comments
        reactions = state.reactions
        endpoints = state.endpoints

        peerServer = LocalPeerServer(store: self)
        if let p = profile {
            peerServer.start(preferredPort: p.serverPort)
            startSynchronizedSyncLoop()
            SyncSchedule.scheduleNextBackgroundRefresh()
        }
    }

    private var syncLoopTask: Task<Void, Never>?

    func startSynchronizedSyncLoop() {
        syncLoopTask?.cancel()
        syncLoopTask = Task { [weak self] in
            while !Task.isCancelled {
                let now = DateUtils.nowMillis()
                let nextSlot = SyncSchedule.nextSlotEpochMillis(nowMillis: now)
                let waitSeconds = max(1.0, Double(nextSlot - now) / 1000.0)
                try? await Task.sleep(for: .seconds(waitSeconds))
                guard !Task.isCancelled, let self else { break }
                await self.syncAllActiveGroups()
                SyncSchedule.scheduleNextBackgroundRefresh()
            }
        }
    }

    func syncAllActiveGroups() async {
        guard profile != nil else { return }
        let activeGroups = groups.filter { !$0.isArchived && !$0.groupKeyBase64.isEmpty }
        for group in activeGroups {
            let hasEndpoints = endpoints.contains(where: { $0.groupId == group.id })
            if hasEndpoints {
                syncGroup(groupId: group.id)
            }
        }
    }

    func handleBackgroundRefresh() async {
        SyncSchedule.scheduleNextBackgroundRefresh()
        if let profile {
            peerServer.start(preferredPort: profile.serverPort)
        }
        await syncAllActiveGroups()
    }

    func persist() {
        storage.saveState(PersistedState(
            profile: profile,
            groups: groups,
            members: members,
            votes: votes,
            albums: albums,
            posts: posts,
            comments: comments,
            reactions: reactions,
            endpoints: endpoints
        ))
    }

    func showToast(_ message: String) {
        toastMessage = message
        Task {
            try? await Task.sleep(for: .seconds(2.4))
            if toastMessage == message { toastMessage = nil }
        }
    }

    // MARK: - Deep Link Handling

    func handleIncomingUrl(_ url: URL) {
        if let code = CryptoService.extractFriendshipCode(from: url.absoluteString) {
            pendingInviteCode = code
        }
    }

    // MARK: - Profile & Theme

    func saveProfile(name: String, bio: String, characterId: String, avatarData: Data?) {
        let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanName.isEmpty else { return }

        var avatarFile = profile?.avatarFileName
        if let avatarData {
            let fileName = "avatar_\(CryptoService.generateToken(length: 6)).jpg"
            storage.saveCoverBytes(avatarData, fileName: fileName)
            avatarFile = fileName
        }

        if var existing = profile {
            existing.displayName = cleanName
            existing.bio = bio.trimmingCharacters(in: .whitespacesAndNewlines)
            existing.avatarEmoji = characterId
            existing.avatarFileName = avatarFile
            profile = existing
        } else {
            let pair = CryptoService.generateRsaKeyPairBase64()
            let newProfile = UserProfile(
                deviceId: CryptoService.generateDeviceId(),
                displayName: cleanName,
                bio: bio.trimmingCharacters(in: .whitespacesAndNewlines),
                avatarEmoji: characterId,
                avatarFileName: avatarFile,
                publicKeyBase64: pair.publicKey,
                privateKeyBase64: pair.privateKey
            )
            profile = newProfile
            peerServer.start(preferredPort: newProfile.serverPort)
            startSynchronizedSyncLoop()
            SyncSchedule.scheduleNextBackgroundRefresh()
        }
        persist()
        showToast("Profil gespeichert.")
    }

    func selectTheme(_ theme: AppThemeId) {
        guard var p = profile else { return }
        p.themeId = theme.rawValue
        profile = p
        persist()
        if UIApplication.shared.supportsAlternateIcons {
            UIApplication.shared.setAlternateIconName(theme.alternateIconName) { _ in }
        }
        showToast("„\(theme.displayName)“ aktiviert.")
    }

    // MARK: - Groups (Create, Cover, Pin, Archive, Join, Approvals)

    func createGroup(name: String, emoji: String, days: Set<Int>, hour: Int, minute: Int, requireAll: Bool, coverData: Data?) {
        guard let me = profile, !name.trimmingCharacters(in: .whitespaces).isEmpty else { return }
        let gid = CryptoService.generateShortId(prefix: "grp")
        var coverFile: String?
        if let coverData {
            let fn = "grpcover_\(CryptoService.generateToken(length: 6)).jpg"
            storage.saveCoverBytes(coverData, fileName: fn)
            coverFile = fn
        }
        let group = GroupItem(
            id: gid,
            name: name.trimmingCharacters(in: .whitespacesAndNewlines),
            coverEmoji: emoji.isEmpty ? "📷" : emoji,
            coverPhotoFileName: coverFile,
            groupKeyBase64: CryptoService.generateGroupKeyBase64(),
            inviteToken: CryptoService.generateToken(length: 18),
            scheduleDaysCsv: DateUtils.formatScheduleDaysCsv(days),
            scheduleHour: hour,
            scheduleMinute: minute,
            requireAllApprovals: requireAll
        )
        groups.insert(group, at: 0)
        members.append(GroupMember(
            id: "\(gid)_\(me.deviceId)",
            groupId: gid,
            deviceId: me.deviceId,
            displayName: me.displayName,
            avatarEmoji: me.avatarEmoji,
            publicKeyBase64: me.publicKeyBase64,
            role: MemberRole.active,
            isLocalSelf: true
        ))
        LocalReminderScheduler.schedule(for: group)
        persist()
        openGroupId = gid
        showToast("„\(group.name)“ erstellt.")
    }

    func togglePin(groupId: String) {
        guard let idx = groups.firstIndex(where: { $0.id == groupId }) else { return }
        groups[idx].isPinned.toggle()
        persist()
        showToast(groups[idx].isPinned ? "Gruppe angepinnt." : "Pin entfernt.")
    }

    func toggleArchive(groupId: String) {
        guard let idx = groups.firstIndex(where: { $0.id == groupId }) else { return }
        groups[idx].isArchived.toggle()
        if groups[idx].isArchived { groups[idx].isPinned = false }
        persist()
        showToast(groups[idx].isArchived ? "Gruppe archiviert." : "Gruppe wiederhergestellt.")
    }

    func updateGroupCover(groupId: String, data: Data?) {
        guard let idx = groups.firstIndex(where: { $0.id == groupId }) else { return }
        if let data {
            let fn = "grpcover_\(CryptoService.generateToken(length: 6)).jpg"
            storage.saveCoverBytes(data, fileName: fn)
            groups[idx].coverPhotoFileName = fn
            showToast("Gruppenbild gespeichert.")
        } else {
            groups[idx].coverPhotoFileName = nil
            showToast("Gruppenbild entfernt.")
        }
        persist()
    }

    func updateGroupSettings(groupId: String, name: String, emoji: String, days: Set<Int>, hour: Int, minute: Int, requireAll: Bool) {
        guard let idx = groups.firstIndex(where: { $0.id == groupId }) else { return }
        groups[idx].name = name.trimmingCharacters(in: .whitespacesAndNewlines)
        groups[idx].coverEmoji = emoji.isEmpty ? "📷" : emoji
        groups[idx].scheduleDaysCsv = DateUtils.formatScheduleDaysCsv(days)
        groups[idx].scheduleHour = hour
        groups[idx].scheduleMinute = minute
        groups[idx].requireAllApprovals = requireAll
        LocalReminderScheduler.schedule(for: groups[idx])
        persist()
        showToast("Einstellungen gespeichert.")
    }

    func rotateInviteToken(groupId: String) {
        guard let idx = groups.firstIndex(where: { $0.id == groupId }) else { return }
        groups[idx].inviteToken = CryptoService.generateToken(length: 18)
        persist()
        showToast("Neuer Link & Code erstellt.")
    }

    func buildFriendshipCode(for group: GroupItem) -> String {
        let ip = LocalPeerServer.primaryLocalIpAddress()
        let host = ip.map { "\($0):\(peerServer.activePort)" } ?? ""
        return CryptoService.generateFriendshipCode(payload: .init(
            groupId: group.id,
            groupName: group.name,
            inviteToken: group.inviteToken,
            hostEndpoint: host
        ))
    }

    func joinGroup(rawCode: String, manualHostPort: String) {
        guard let me = profile, let payload = CryptoService.parseFriendshipCode(rawCode) else {
            showToast("Link oder Code ungültig.")
            return
        }
        let code = CryptoService.generateVerificationCode(groupId: payload.groupId, deviceId: me.deviceId, inviteToken: payload.inviteToken)
        let pending = GroupItem(
            id: payload.groupId,
            name: payload.groupName,
            coverEmoji: "🔐",
            groupKeyBase64: "",
            inviteToken: payload.inviteToken,
            pendingJoinState: "WAITING_APPROVAL",
            pendingVerificationCode: code
        )
        if !groups.contains(where: { $0.id == pending.id }) { groups.insert(pending, at: 0) }
        let chosenHost = manualHostPort.trimmingCharacters(in: .whitespaces).isEmpty ? payload.hostEndpoint : manualHostPort.trimmingCharacters(in: .whitespaces)
        if !chosenHost.isEmpty && CryptoService.isValidHostPort(chosenHost) {
            let norm = CryptoService.normalizeHostPort(chosenHost)
            endpoints.append(PeerEndpoint(id: "\(pending.id)_\(norm)", groupId: pending.id, label: "Einladungs-Peer", hostPort: norm, source: "INVITE"))
            Task {
                _ = try? await syncClient.sendJoinRequest(
                    hostPort: norm,
                    groupId: payload.groupId,
                    inviteToken: payload.inviteToken,
                    myDeviceId: me.deviceId,
                    displayName: me.displayName,
                    avatarEmoji: me.avatarEmoji,
                    publicKeyBase64: me.publicKeyBase64,
                    myPort: peerServer.activePort
                )
            }
        }
        persist()
        openGroupId = pending.id
        showToast("Beitrittsanfrage · Code: \(code)")
    }

    func registerIncomingJoinRequest(groupId: String, deviceId: String, displayName: String, avatarEmoji: String, publicKeyBase64: String, endpoint: String?) -> GroupMember {
        let token = groups.first(where: { $0.id == groupId })?.inviteToken ?? ""
        let code = CryptoService.generateVerificationCode(groupId: groupId, deviceId: deviceId, inviteToken: token)
        let member = GroupMember(
            id: "\(groupId)_\(deviceId)",
            groupId: groupId,
            deviceId: deviceId,
            displayName: displayName,
            avatarEmoji: avatarEmoji,
            publicKeyBase64: publicKeyBase64,
            role: MemberRole.pendingApproval,
            verificationCode: code,
            lastEndpoint: endpoint
        )
        members.removeAll { $0.id == member.id }
        members.append(member)
        if let endpoint, CryptoService.isValidHostPort(endpoint) {
            let norm = CryptoService.normalizeHostPort(endpoint)
            if !endpoints.contains(where: { $0.groupId == groupId && $0.hostPort == norm }) {
                endpoints.append(PeerEndpoint(id: "\(groupId)_\(norm)", groupId: groupId, label: displayName, hostPort: norm, source: "INVITE"))
            }
        }
        persist()
        return member
    }

    func castApprovalVote(groupId: String, targetDeviceId: String, approved: Bool) {
        guard let me = profile else { return }
        votes.removeAll { $0.groupId == groupId && $0.targetDeviceId == targetDeviceId && $0.voterDeviceId == me.deviceId }
        votes.append(ApprovalVote(id: "\(groupId)_\(targetDeviceId)_\(me.deviceId)", groupId: groupId, targetDeviceId: targetDeviceId, voterDeviceId: me.deviceId, approved: approved))
        if let idx = members.firstIndex(where: { $0.groupId == groupId && $0.deviceId == targetDeviceId }) {
            let activeCount = members.filter { $0.groupId == groupId && $0.role == MemberRole.active }.count
            let requireAll = groups.first(where: { $0.id == groupId })?.requireAllApprovals ?? true
            let yesVotes = votes.filter { $0.groupId == groupId && $0.targetDeviceId == targetDeviceId && $0.approved }.count
            if !approved {
                members[idx].role = MemberRole.rejected
            } else if !requireAll || yesVotes >= max(1, activeCount) {
                members[idx].role = MemberRole.active
            }
        }
        persist()
        showToast(approved ? "Zustimmung gespeichert." : "Anfrage abgelehnt.")
    }

    func addEndpoint(groupId: String, label: String, hostPort: String) {
        guard CryptoService.isValidHostPort(hostPort) else {
            showToast("Ungültige Adresse.")
            return
        }
        let norm = CryptoService.normalizeHostPort(hostPort)
        endpoints.append(PeerEndpoint(id: "\(groupId)_\(norm)", groupId: groupId, label: label.isEmpty ? "Peer" : label, hostPort: norm, source: "MANUAL"))
        persist()
        showToast("Adresse gespeichert.")
    }

    func removeEndpoint(id: String) {
        endpoints.removeAll { $0.id == id }
        persist()
    }

    func leaveGroup(groupId: String) {
        LocalReminderScheduler.cancel(groupId: groupId)
        groups.removeAll { $0.id == groupId }
        members.removeAll { $0.groupId == groupId }
        votes.removeAll { $0.groupId == groupId }
        albums.removeAll { $0.groupId == groupId }
        posts.removeAll { $0.groupId == groupId }
        comments.removeAll { $0.groupId == groupId }
        reactions.removeAll { $0.groupId == groupId }
        endpoints.removeAll { $0.groupId == groupId }
        openGroupId = nil
        persist()
        showToast("Gruppe verlassen.")
    }

    // MARK: - Sync & Auth

    func verifyAuthorizedMember(groupId: String, headers: [String: String], method: String, path: String) -> String? {
        guard let deviceId = headers["x-oaw-device"],
              let tsStr = headers["x-oaw-timestamp"], let ts = Int64(tsStr),
              let sig = headers["x-oaw-sig"],
              abs(DateUtils.nowMillis() - ts) <= 300_000,
              let group = groups.first(where: { $0.id == groupId }),
              !group.groupKeyBase64.isEmpty,
              members.contains(where: { $0.groupId == groupId && $0.deviceId == deviceId && $0.role == MemberRole.active }) else {
            return nil
        }
        let expected = CryptoService.computeHmacHex("\(method)|\(path)|\(ts)|\(deviceId)", keyBase64: group.groupKeyBase64)
        return CryptoService.constantTimeEquals(expected, sig) ? group.groupKeyBase64 : nil
    }

    func snapshot(for groupId: String) -> GroupSnapshot {
        GroupSnapshot(
            members: members.filter { $0.groupId == groupId },
            votes: votes.filter { $0.groupId == groupId },
            albums: albums.filter { $0.groupId == groupId },
            posts: posts.filter { $0.groupId == groupId },
            comments: comments.filter { $0.groupId == groupId },
            reactions: reactions.filter { $0.groupId == groupId }
        )
    }

    func mergeSnapshot(_ remote: GroupSnapshot, groupId: String) {
        let myId = profile?.deviceId
        let groupName = groups.first(where: { $0.id == groupId })?.name ?? "Gruppe"
        for m in remote.members where m.groupId == groupId && m.deviceId != myId {
            members.removeAll { $0.id == m.id }
            members.append(m)
        }
        for v in remote.votes where v.groupId == groupId {
            votes.removeAll { $0.id == v.id }
            votes.append(v)
        }
        for a in remote.albums where a.groupId == groupId {
            albums.removeAll { $0.id == a.id }
            albums.append(a)
        }
        for p in remote.posts where p.groupId == groupId {
            let isNew = !posts.contains(where: { $0.groupId == groupId && $0.contentSha256 == p.contentSha256 })
            posts.removeAll { $0.id == p.id }
            posts.append(p)
            if isNew && p.authorDeviceId != myId {
                LocalReminderScheduler.notifyNewMoment(
                    groupId: groupId,
                    groupName: groupName,
                    authorName: p.authorName,
                    isVideo: p.mediaType == "VIDEO",
                    caption: p.caption,
                    postId: p.id
                )
            }
        }
        for c in remote.comments where c.groupId == groupId {
            let isNew = !comments.contains(where: { $0.id == c.id })
            comments.removeAll { $0.id == c.id }
            comments.append(c)
            if isNew && c.authorDeviceId != myId {
                LocalReminderScheduler.notifyNewComment(
                    groupId: groupId,
                    groupName: groupName,
                    authorName: c.authorName,
                    text: c.text,
                    commentId: c.id
                )
            }
        }
        for r in remote.reactions where r.groupId == groupId {
            reactions.removeAll { $0.id == r.id }
            reactions.append(r)
        }
        if let idx = groups.firstIndex(where: { $0.id == groupId }) {
            groups[idx].lastSyncedAt = DateUtils.nowMillis()
        }
        persist()
    }

    func syncGroup(groupId: String) {
        guard !isSyncing, let me = profile, let group = groups.first(where: { $0.id == groupId }) else { return }
        let eps = endpoints.filter { $0.groupId == groupId }
        isSyncing = true
        Task {
            let result = await syncClient.syncGroup(group: group, profile: me, endpoints: eps, localSnapshot: snapshot(for: groupId), storage: storage)
            if let merged = result.mergedSnapshot { mergeSnapshot(merged, groupId: groupId) }
            isSyncing = false
            showToast(result.reachable > 0 ? "Aktualisiert." : (eps.isEmpty ? "Noch keine Adresse hinterlegt." : "Gerade niemand erreichbar."))
        }
    }

    // MARK: - Posts, Comments, Reactions & Albums

    func publishPost(groupId: String, imageData: Data, caption: String, albumId: String?, place: PlaceSelection?) {
        guard let me = profile else { return }
        let fileName = "img_\(CryptoService.generateToken(length: 8)).jpg"
        storage.saveMediaBytes(imageData, fileName: fileName, isThumb: false)
        let post = MomentPost(
            id: CryptoService.generateShortId(prefix: "post"),
            groupId: groupId,
            authorDeviceId: me.deviceId,
            authorName: me.displayName,
            authorEmoji: me.avatarEmoji,
            mediaType: "IMAGE",
            mediaFileName: fileName,
            caption: caption.trimmingCharacters(in: .whitespacesAndNewlines),
            albumId: albumId,
            cycleDateEpochDay: DateUtils.todayEpochDay(),
            contentSha256: CryptoService.sha256Hex(imageData),
            locationName: place?.name,
            latitude: place?.latitude,
            longitude: place?.longitude
        )
        posts.insert(post, at: 0)
        persist()
        showToast("Geteilt.")
        syncGroup(groupId: groupId)
    }

    func addComment(groupId: String, postId: String, text: String, parentCommentId: String? = nil) {
        guard let me = profile, !text.trimmingCharacters(in: .whitespaces).isEmpty else { return }
        comments.append(CommentItem(
            id: CryptoService.generateShortId(prefix: "cmt"),
            groupId: groupId,
            postId: postId,
            parentCommentId: parentCommentId,
            authorDeviceId: me.deviceId,
            authorName: me.displayName,
            authorEmoji: me.avatarEmoji,
            text: text.trimmingCharacters(in: .whitespacesAndNewlines)
        ))
        persist()
    }

    func toggleReaction(groupId: String, targetType: String, targetId: String, emoji: String) {
        guard let me = profile else { return }
        if let idx = reactions.firstIndex(where: { $0.targetType == targetType && $0.targetId == targetId && $0.authorDeviceId == me.deviceId && $0.emoji == emoji }) {
            reactions.remove(at: idx)
        } else {
            reactions.append(ReactionItem(
                id: CryptoService.generateShortId(prefix: "rx"),
                groupId: groupId,
                targetType: targetType,
                targetId: targetId,
                authorDeviceId: me.deviceId,
                authorName: me.displayName,
                emoji: emoji
            ))
        }
        persist()
    }

    func saveAlbum(groupId: String, title: String, description: String) {
        guard let me = profile, !title.trimmingCharacters(in: .whitespaces).isEmpty else { return }
        albums.insert(AlbumItem(
            id: CryptoService.generateShortId(prefix: "alb"),
            groupId: groupId,
            title: title.trimmingCharacters(in: .whitespacesAndNewlines),
            description: description.trimmingCharacters(in: .whitespacesAndNewlines),
            createdByDeviceId: me.deviceId
        ), at: 0)
        persist()
        showToast("Album angelegt.")
    }

    func deleteAlbum(albumId: String) {
        albums.removeAll { $0.id == albumId }
        for i in posts.indices where posts[i].albumId == albumId { posts[i].albumId = nil }
        persist()
        showToast("Album gelöscht.")
    }
}
