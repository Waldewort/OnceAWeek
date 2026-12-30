import Foundation

// MARK: - Roles & Targets (1:1 compatible with Android Room + SyncJsonCodec)

enum MemberRole {
    static let active = "ACTIVE"
    static let pendingApproval = "PENDING_APPROVAL"
    static let rejected = "REJECTED"
}

enum ReactionTarget {
    static let post = "POST"
    static let comment = "COMMENT"
}

// MARK: - Entities

struct UserProfile: Codable, Identifiable, Equatable {
    var id: String = "local_self"
    var deviceId: String
    var displayName: String
    var bio: String = ""
    var avatarEmoji: String = "char_hiker"
    var avatarFileName: String?
    var publicKeyBase64: String
    var privateKeyBase64: String
    var themeId: String = AppThemeId.polaroid.rawValue
    var syncServerEnabled: Bool = true
    var serverPort: Int = 8421
    var createdAt: Int64 = DateUtils.nowMillis()
}

struct GroupItem: Codable, Identifiable, Equatable {
    var id: String
    var name: String
    var description: String = ""
    var coverEmoji: String = "📷"
    var coverPhotoFileName: String?
    var groupKeyBase64: String
    var inviteToken: String
    var scheduleDaysCsv: String = "7"
    var scheduleHour: Int = 19
    var scheduleMinute: Int = 0
    var requireAllApprovals: Bool = true
    var pendingJoinState: String = "JOINED"
    var pendingVerificationCode: String?
    var isPinned: Bool = false
    var isArchived: Bool = false
    var lastSyncedAt: Int64 = 0
    var createdAt: Int64 = DateUtils.nowMillis()
}

struct GroupMember: Codable, Identifiable, Equatable {
    var id: String
    var groupId: String
    var deviceId: String
    var displayName: String
    var avatarEmoji: String
    var bio: String = ""
    var publicKeyBase64: String
    var role: String
    var verificationCode: String?
    var lastEndpoint: String?
    var isLocalSelf: Bool = false
    var joinedAt: Int64 = DateUtils.nowMillis()
    var lastSeenAt: Int64 = DateUtils.nowMillis()
    var selectedBadgesCsv: String = ""
    var globalBestStreak: Int = 0
    var globalMemoryPoints: Int = 0
    var globalTotalMoments: Int = 0
    var globalGroupCount: Int = 1
    var memberSinceEpochMillis: Int64 = 0
    var globalCountriesCount: Int = 0
    var globalContinentsCount: Int = 0
    var globalPlacesCount: Int = 0

    init(
        id: String,
        groupId: String,
        deviceId: String,
        displayName: String,
        avatarEmoji: String,
        bio: String = "",
        publicKeyBase64: String,
        role: String,
        verificationCode: String? = nil,
        lastEndpoint: String? = nil,
        isLocalSelf: Bool = false,
        joinedAt: Int64 = DateUtils.nowMillis(),
        lastSeenAt: Int64 = DateUtils.nowMillis(),
        selectedBadgesCsv: String = "",
        globalBestStreak: Int = 0,
        globalMemoryPoints: Int = 0,
        globalTotalMoments: Int = 0,
        globalGroupCount: Int = 1,
        memberSinceEpochMillis: Int64 = 0,
        globalCountriesCount: Int = 0,
        globalContinentsCount: Int = 0,
        globalPlacesCount: Int = 0
    ) {
        self.id = id
        self.groupId = groupId
        self.deviceId = deviceId
        self.displayName = displayName
        self.avatarEmoji = avatarEmoji
        self.bio = bio
        self.publicKeyBase64 = publicKeyBase64
        self.role = role
        self.verificationCode = verificationCode
        self.lastEndpoint = lastEndpoint
        self.isLocalSelf = isLocalSelf
        self.joinedAt = joinedAt
        self.lastSeenAt = lastSeenAt
        self.selectedBadgesCsv = selectedBadgesCsv
        self.globalBestStreak = globalBestStreak
        self.globalMemoryPoints = globalMemoryPoints
        self.globalTotalMoments = globalTotalMoments
        self.globalGroupCount = globalGroupCount
        self.memberSinceEpochMillis = memberSinceEpochMillis
        self.globalCountriesCount = globalCountriesCount
        self.globalContinentsCount = globalContinentsCount
        self.globalPlacesCount = globalPlacesCount
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        groupId = try c.decode(String.self, forKey: .groupId)
        deviceId = try c.decode(String.self, forKey: .deviceId)
        displayName = try c.decodeIfPresent(String.self, forKey: .displayName) ?? "Mitglied"
        avatarEmoji = try c.decodeIfPresent(String.self, forKey: .avatarEmoji) ?? "🙂"
        bio = try c.decodeIfPresent(String.self, forKey: .bio) ?? ""
        publicKeyBase64 = try c.decodeIfPresent(String.self, forKey: .publicKeyBase64) ?? ""
        role = try c.decodeIfPresent(String.self, forKey: .role) ?? MemberRole.active
        verificationCode = try c.decodeIfPresent(String.self, forKey: .verificationCode)
        lastEndpoint = try c.decodeIfPresent(String.self, forKey: .lastEndpoint)
        isLocalSelf = try c.decodeIfPresent(Bool.self, forKey: .isLocalSelf) ?? false
        joinedAt = try c.decodeIfPresent(Int64.self, forKey: .joinedAt) ?? DateUtils.nowMillis()
        lastSeenAt = try c.decodeIfPresent(Int64.self, forKey: .lastSeenAt) ?? DateUtils.nowMillis()
        selectedBadgesCsv = try c.decodeIfPresent(String.self, forKey: .selectedBadgesCsv) ?? ""
        globalBestStreak = try c.decodeIfPresent(Int.self, forKey: .globalBestStreak) ?? 0
        globalMemoryPoints = try c.decodeIfPresent(Int.self, forKey: .globalMemoryPoints) ?? 0
        globalTotalMoments = try c.decodeIfPresent(Int.self, forKey: .globalTotalMoments) ?? 0
        globalGroupCount = try c.decodeIfPresent(Int.self, forKey: .globalGroupCount) ?? 1
        memberSinceEpochMillis = try c.decodeIfPresent(Int64.self, forKey: .memberSinceEpochMillis) ?? 0
        globalCountriesCount = try c.decodeIfPresent(Int.self, forKey: .globalCountriesCount) ?? 0
        globalContinentsCount = try c.decodeIfPresent(Int.self, forKey: .globalContinentsCount) ?? 0
        globalPlacesCount = try c.decodeIfPresent(Int.self, forKey: .globalPlacesCount) ?? 0
    }
}

struct ApprovalVote: Codable, Identifiable, Equatable {
    var id: String
    var groupId: String
    var targetDeviceId: String
    var voterDeviceId: String
    var approved: Bool
    var timestamp: Int64 = DateUtils.nowMillis()
}

struct AlbumItem: Codable, Identifiable, Equatable {
    var id: String
    var groupId: String
    var title: String
    var description: String = ""
    var startDateEpochDay: Int64?
    var endDateEpochDay: Int64?
    var createdByDeviceId: String
    var createdAt: Int64 = DateUtils.nowMillis()
    var updatedAt: Int64 = DateUtils.nowMillis()
}

struct MomentPost: Codable, Identifiable, Equatable {
    var id: String
    var groupId: String
    var authorDeviceId: String
    var authorName: String
    var authorEmoji: String
    var mediaType: String // "IMAGE" | "VIDEO"
    var mediaFileName: String
    var thumbFileName: String?
    var caption: String = ""
    var albumId: String?
    var cycleDateEpochDay: Int64
    var createdAt: Int64 = DateUtils.nowMillis()
    var contentSha256: String
    var durationMs: Int64 = 0
    var locationName: String?
    var latitude: Double?
    var longitude: Double?
    var countryCode: String?

    init(
        id: String,
        groupId: String,
        authorDeviceId: String,
        authorName: String,
        authorEmoji: String,
        mediaType: String,
        mediaFileName: String,
        thumbFileName: String? = nil,
        caption: String = "",
        albumId: String? = nil,
        cycleDateEpochDay: Int64,
        createdAt: Int64 = DateUtils.nowMillis(),
        contentSha256: String,
        durationMs: Int64 = 0,
        locationName: String? = nil,
        latitude: Double? = nil,
        longitude: Double? = nil,
        countryCode: String? = nil
    ) {
        self.id = id
        self.groupId = groupId
        self.authorDeviceId = authorDeviceId
        self.authorName = authorName
        self.authorEmoji = authorEmoji
        self.mediaType = mediaType
        self.mediaFileName = mediaFileName
        self.thumbFileName = thumbFileName
        self.caption = caption
        self.albumId = albumId
        self.cycleDateEpochDay = cycleDateEpochDay
        self.createdAt = createdAt
        self.contentSha256 = contentSha256
        self.durationMs = durationMs
        self.locationName = locationName
        self.latitude = latitude
        self.longitude = longitude
        self.countryCode = countryCode
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        groupId = try c.decode(String.self, forKey: .groupId)
        authorDeviceId = try c.decode(String.self, forKey: .authorDeviceId)
        authorName = try c.decodeIfPresent(String.self, forKey: .authorName) ?? ""
        authorEmoji = try c.decodeIfPresent(String.self, forKey: .authorEmoji) ?? "🙂"
        mediaType = try c.decodeIfPresent(String.self, forKey: .mediaType) ?? "IMAGE"
        mediaFileName = try c.decode(String.self, forKey: .mediaFileName)
        thumbFileName = try c.decodeIfPresent(String.self, forKey: .thumbFileName)
        caption = try c.decodeIfPresent(String.self, forKey: .caption) ?? ""
        albumId = try c.decodeIfPresent(String.self, forKey: .albumId)
        cycleDateEpochDay = try c.decodeIfPresent(Int64.self, forKey: .cycleDateEpochDay) ?? DateUtils.todayEpochDay()
        createdAt = try c.decodeIfPresent(Int64.self, forKey: .createdAt) ?? DateUtils.nowMillis()
        contentSha256 = try c.decodeIfPresent(String.self, forKey: .contentSha256) ?? ""
        durationMs = try c.decodeIfPresent(Int64.self, forKey: .durationMs) ?? 0
        locationName = try c.decodeIfPresent(String.self, forKey: .locationName)
        latitude = try c.decodeIfPresent(Double.self, forKey: .latitude)
        longitude = try c.decodeIfPresent(Double.self, forKey: .longitude)
        countryCode = try c.decodeIfPresent(String.self, forKey: .countryCode)
    }
}

struct CommentItem: Codable, Identifiable, Equatable {
    var id: String
    var groupId: String
    var postId: String
    var parentCommentId: String?
    var authorDeviceId: String
    var authorName: String
    var authorEmoji: String
    var text: String
    var createdAt: Int64 = DateUtils.nowMillis()
}

struct ReactionItem: Codable, Identifiable, Equatable {
    var id: String
    var groupId: String
    var targetType: String
    var targetId: String
    var authorDeviceId: String
    var authorName: String
    var emoji: String
    var createdAt: Int64 = DateUtils.nowMillis()
}

struct PeerEndpoint: Codable, Identifiable, Equatable {
    var id: String
    var groupId: String
    var label: String
    var hostPort: String
    var source: String // "MANUAL" | "INVITE" | "SYNC"
    var isReachable: Bool = false
    var lastSuccessAt: Int64 = 0
}

struct GroupSnapshot: Codable {
    var members: [GroupMember]
    var votes: [ApprovalVote]
    var albums: [AlbumItem]
    var posts: [MomentPost]
    var comments: [CommentItem]
    var reactions: [ReactionItem]
}

struct PlaceSelection: Equatable {
    var name: String
    var latitude: Double
    var longitude: Double
}

struct AdventureCharacter: Identifiable, Equatable {
    let id: String
    let label: String
    let emoji: String
}

let adventureCharacters: [AdventureCharacter] = [
    .init(id: "char_hiker", label: "Entdecker", emoji: "🧭"),
    .init(id: "char_camper", label: "Fotograf", emoji: "📸"),
    .init(id: "char_pilot", label: "Flieger", emoji: "✈️"),
    .init(id: "char_surfer", label: "Welle", emoji: "🌊"),
    .init(id: "char_skater", label: "Stadt", emoji: "🛹"),
    .init(id: "char_star", label: "Nacht", emoji: "✨")
]

func avatarGlyph(for value: String) -> String {
    adventureCharacters.first(where: { $0.id == value })?.emoji ?? value
}

// MARK: - Date helpers (aligned with Android DateScheduleUtils)

enum DateUtils {
    static let germanLocale = Locale(identifier: "de_DE")
    static let weekDays: [(iso: Int, short: String, full: String)] = [
        (1, "Mo", "Montag"),
        (2, "Di", "Dienstag"),
        (3, "Mi", "Mittwoch"),
        (4, "Do", "Donnerstag"),
        (5, "Fr", "Freitag"),
        (6, "Sa", "Samstag"),
        (7, "So", "Sonntag")
    ]

    static func nowMillis() -> Int64 {
        Int64(Date().timeIntervalSince1970 * 1000.0)
    }

    static func todayEpochDay() -> Int64 {
        epochDay(from: Date())
    }

    static func epochDay(from date: Date) -> Int64 {
        let tzOffset = TimeZone.current.secondsFromGMT(for: date)
        let shifted = Int64(date.timeIntervalSince1970) + Int64(tzOffset)
        return shifted >= 0 ? shifted / 86_400 : (shifted - 86_399) / 86_400
    }

    static func epochDay(year: Int, month: Int, day: Int) -> Int64 {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(secondsFromGMT: 0)!
        let date = cal.date(from: DateComponents(year: year, month: month, day: day, hour: 12)) ?? Date()
        return Int64(date.timeIntervalSince1970) / 86_400
    }

    static func dateComponents(fromEpochDay day: Int64) -> DateComponents {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(secondsFromGMT: 0)!
        let date = Date(timeIntervalSince1970: TimeInterval(day * 86_400 + 43_200))
        return cal.dateComponents([.year, .month, .day], from: date)
    }

    static func isoWeekday(from date: Date) -> Int {
        let weekday = Calendar.current.component(.weekday, from: date)
        // Sunday=1..Saturday=7 -> ISO Monday=1..Sunday=7
        return weekday == 1 ? 7 : weekday - 1
    }

    static func parseScheduleDays(_ csv: String) -> Set<Int> {
        let parsed = Set(csv.split(separator: ",").compactMap { Int($0.trimmingCharacters(in: .whitespaces)) }.filter { (1...7).contains($0) })
        return parsed.isEmpty ? [7] : parsed
    }

    static func formatScheduleDaysCsv(_ days: Set<Int>) -> String {
        let valid = days.filter { (1...7).contains($0) }.sorted()
        return valid.isEmpty ? "7" : valid.map(String.init).joined(separator: ",")
    }

    static func formatScheduleSummary(csv: String, hour: Int, minute: Int) -> String {
        let days = parseScheduleDays(csv).sorted()
        let time = String(format: "%02d:%02d", hour, minute)
        let label: String
        if days.count == 7 {
            label = "Täglich"
        } else if days.count == 1, let first = weekDays.first(where: { $0.iso == days[0] }) {
            label = "Jeden \(first.full)"
        } else if days == [6, 7] {
            label = "Am Wochenende"
        } else if days == [1, 2, 3, 4, 5] {
            label = "Werktags"
        } else {
            label = days.compactMap { iso in weekDays.first(where: { $0.iso == iso })?.short }.joined(separator: ", ")
        }
        return "\(label) · \(time) Uhr"
    }

    static func formatEpochDay(_ epochDay: Int64) -> String {
        let comps = dateComponents(fromEpochDay: epochDay)
        let date = Calendar.current.date(from: comps) ?? Date()
        let fmt = DateFormatter()
        fmt.locale = germanLocale
        fmt.dateFormat = "dd. MMM yyyy"
        return fmt.string(from: date)
    }

    static func formatMonthYear(year: Int, month: Int) -> String {
        let date = Calendar.current.date(from: DateComponents(year: year, month: month, day: 1)) ?? Date()
        let fmt = DateFormatter()
        fmt.locale = germanLocale
        fmt.dateFormat = "MMMM yyyy"
        return fmt.string(from: date).capitalized
    }

    static func formatRelativeDay(millis: Int64) -> String {
        let date = Date(timeIntervalSince1970: TimeInterval(millis) / 1000.0)
        let diff = todayEpochDay() - epochDay(from: date)
        let timeFmt = DateFormatter()
        timeFmt.locale = germanLocale
        timeFmt.dateFormat = "HH:mm"
        if diff == 0 { return "Heute, \(timeFmt.string(from: date))" }
        if diff == 1 { return "Gestern, \(timeFmt.string(from: date))" }
        if (2...6).contains(diff) { return "Vor \(diff) Tagen" }
        let shortFmt = DateFormatter()
        shortFmt.locale = germanLocale
        shortFmt.dateFormat = "dd. MMM"
        return shortFmt.string(from: date)
    }
}
