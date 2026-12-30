import Foundation
import BackgroundTasks

/// Shared synchronized clock schedule matching Android `SyncSchedule.kt`.
/// Every device wakes & exchanges snapshots together at the start (:00 sec) of every minute.
enum SyncSchedule {
    static let protocolVersion = 3
    static let intervalMinutes = 1
    static let intervalMillis: Int64 = Int64(intervalMinutes) * 60_000
    static let activeWindowMillis: Int64 = 25_000
    static let slotsSeconds: [Int] = [0]
    static let bgTaskIdentifier = "\(Bundle.main.bundleIdentifier ?? "com.aistudio.onceaweek.mpxkqz").sync"

    static func nextSlotEpochMillis(nowMillis: Int64 = DateUtils.nowMillis()) -> Int64 {
        let remainder = nowMillis % intervalMillis
        let next = nowMillis - remainder + intervalMillis
        return (next - nowMillis) < 1_500 ? next + intervalMillis : next
    }

    static func currentSlotStartMillis(nowMillis: Int64 = DateUtils.nowMillis()) -> Int64 {
        nowMillis - (nowMillis % intervalMillis)
    }

    static func isInsideActiveWindow(nowMillis: Int64 = DateUtils.nowMillis()) -> Bool {
        let remainder = nowMillis % intervalMillis
        return remainder >= 0 && remainder <= activeWindowMillis
    }

    static func minuteProgressFraction(nowMillis: Int64 = DateUtils.nowMillis()) -> Double {
        Double(nowMillis % intervalMillis) / Double(intervalMillis)
    }

    static func formatSlotClockTime(_ epochMillis: Int64) -> String {
        let date = Date(timeIntervalSince1970: TimeInterval(epochMillis) / 1000.0)
        let fmt = DateFormatter()
        fmt.locale = DateUtils.germanLocale
        fmt.dateFormat = "HH:mm:ss"
        return fmt.string(from: date)
    }

    static func formatCountdown(nowMillis: Int64 = DateUtils.nowMillis()) -> String {
        if isInsideActiveWindow(nowMillis: nowMillis) { return "Gerade aktiv" }
        let diffSec = max(0, (nextSlotEpochMillis(nowMillis: nowMillis) - nowMillis) / 1000)
        return "in \(diffSec) Sek."
    }

    static func scheduleNextBackgroundRefresh() {
        let req = BGAppRefreshTaskRequest(identifier: bgTaskIdentifier)
        let targetDate = Date(timeIntervalSince1970: TimeInterval(nextSlotEpochMillis()) / 1000.0)
        req.earliestBeginDate = targetDate
        try? BGTaskScheduler.shared.submit(req)
    }
}
