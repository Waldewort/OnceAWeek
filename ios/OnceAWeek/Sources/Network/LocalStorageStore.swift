import Foundation
import UserNotifications

struct PersistedState: Codable {
    var profile: UserProfile?
    var groups: [GroupItem] = []
    var members: [GroupMember] = []
    var votes: [ApprovalVote] = []
    var albums: [AlbumItem] = []
    var posts: [MomentPost] = []
    var comments: [CommentItem] = []
    var reactions: [ReactionItem] = []
    var endpoints: [PeerEndpoint] = []
}

final class LocalStorageStore {
    private let fm = FileManager.default
    let rootDir: URL
    let mediaDir: URL
    let thumbDir: URL
    let coverDir: URL
    private let stateUrl: URL

    init() {
        let appSupport = fm.urls(for: .applicationSupportDirectory, in: .userDomainMask).first!
        rootDir = appSupport.appendingPathComponent("OnceAWeek", isDirectory: true)
        mediaDir = rootDir.appendingPathComponent("media", isDirectory: true)
        thumbDir = rootDir.appendingPathComponent("thumbs", isDirectory: true)
        coverDir = rootDir.appendingPathComponent("covers", isDirectory: true)
        stateUrl = rootDir.appendingPathComponent("state.json")

        for dir in [rootDir, mediaDir, thumbDir, coverDir] {
            try? fm.createDirectory(at: dir, withIntermediateDirectories: true)
            excludeFromBackup(dir)
        }
    }

    private func excludeFromBackup(_ url: URL) {
        var mutableUrl = url
        var values = URLResourceValues()
        values.isExcludedFromBackup = true
        try? mutableUrl.setResourceValues(values)
    }

    func loadState() -> PersistedState {
        guard let data = try? Data(contentsOf: stateUrl),
              let state = try? JSONDecoder().decode(PersistedState.self, from: data) else {
            return PersistedState()
        }
        return state
    }

    func saveState(_ state: PersistedState) {
        guard let data = try? JSONEncoder().encode(state) else { return }
        try? data.write(to: stateUrl, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
        excludeFromBackup(stateUrl)
    }

    func mediaUrl(fileName: String, isThumb: Bool = false) -> URL {
        (isThumb ? thumbDir : mediaDir).appendingPathComponent(sanitize(fileName))
    }

    func coverUrl(fileName: String) -> URL {
        coverDir.appendingPathComponent(sanitize(fileName))
    }

    func resolveAnyMedia(fileName: String) -> URL? {
        let safe = sanitize(fileName)
        let m = mediaDir.appendingPathComponent(safe)
        if fm.fileExists(atPath: m.path) { return m }
        let t = thumbDir.appendingPathComponent(safe)
        if fm.fileExists(atPath: t.path) { return t }
        return nil
    }

    func saveMediaBytes(_ data: Data, fileName: String, isThumb: Bool = false) {
        let url = mediaUrl(fileName: fileName, isThumb: isThumb)
        try? data.write(to: url, options: [.atomic])
        excludeFromBackup(url)
    }

    func saveCoverBytes(_ data: Data, fileName: String) {
        let url = coverUrl(fileName: fileName)
        try? data.write(to: url, options: [.atomic])
        excludeFromBackup(url)
    }

    func deleteFile(at url: URL) {
        try? fm.removeItem(at: url)
    }

    private func sanitize(_ name: String) -> String {
        URL(fileURLWithPath: name).lastPathComponent
    }
}

enum LocalReminderScheduler {
    static func schedule(for group: GroupItem) {
        let center = UNUserNotificationCenter.current()
        cancel(groupId: group.id)
        let days = DateUtils.parseScheduleDays(group.scheduleDaysCsv)
        for isoDay in days {
            // Apple Calendar weekday: Sunday=1, Monday=2 ... Saturday=7
            let appleWeekday = (isoDay % 7) + 1
            var comps = DateComponents()
            comps.weekday = appleWeekday
            comps.hour = group.scheduleHour
            comps.minute = group.scheduleMinute
            let content = UNMutableNotificationContent()
            content.title = "OnceAWeek · \(group.name)"
            content.body = "Zeit für euren gemeinsamen Moment!"
            content.sound = .default
            content.userInfo = ["open_group_id": group.id]
            let trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: true)
            let req = UNNotificationRequest(identifier: "oaw_\(group.id)_\(isoDay)", content: content, trigger: trigger)
            center.add(req)
        }
    }

    static func cancel(groupId: String) {
        let ids = (1...7).map { "oaw_\(groupId)_\($0)" }
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: ids)
    }

    static func notifyNewMoment(groupId: String, groupName: String, authorName: String, isVideo: Bool, caption: String, postId: String) {
        let content = UNMutableNotificationContent()
        content.title = "\(authorName) · \(groupName)"
        let trimmed = caption.trimmingCharacters(in: .whitespacesAndNewlines)
        content.body = trimmed.isEmpty ? "\(authorName) hat \(isVideo ? "ein neues Video" : "ein neues Foto") geteilt." : trimmed
        content.sound = .default
        content.userInfo = ["open_group_id": groupId]
        let req = UNNotificationRequest(identifier: "oaw_moment_\(postId)", content: content, trigger: nil)
        UNUserNotificationCenter.current().add(req)
    }

    static func notifyNewComment(groupId: String, groupName: String, authorName: String, text: String, commentId: String) {
        let content = UNMutableNotificationContent()
        content.title = "Kommentar · \(groupName)"
        content.body = "\(authorName): \(String(text.prefix(120)))"
        content.sound = .default
        content.userInfo = ["open_group_id": groupId]
        let req = UNNotificationRequest(identifier: "oaw_cmt_\(commentId)", content: content, trigger: nil)
        UNUserNotificationCenter.current().add(req)
    }
}
