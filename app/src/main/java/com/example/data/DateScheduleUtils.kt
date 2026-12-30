package com.example.data

import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.resolveEffectiveLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DayOfWeekOption(
    val isoDay: Int, // 1=Mo, 2=Di, 3=Mi, 4=Do, 5=Fr, 6=Sa, 7=So
    val shortLabel: String,
    val fullLabel: String
)

object DateScheduleUtils {
    val weekDays: List<DayOfWeekOption> = listOf(
        DayOfWeekOption(1, "Mo", "Montag"),
        DayOfWeekOption(2, "Di", "Dienstag"),
        DayOfWeekOption(3, "Mi", "Mittwoch"),
        DayOfWeekOption(4, "Do", "Donnerstag"),
        DayOfWeekOption(5, "Fr", "Freitag"),
        DayOfWeekOption(6, "Sa", "Samstag"),
        DayOfWeekOption(7, "So", "Sonntag")
    )

    private fun localeFor(language: AppLanguage): Locale =
        resolveEffectiveLanguage(language).toLocale()

    fun weekDaysFor(language: AppLanguage): List<DayOfWeekOption> {
        val locale = localeFor(language)
        val shortFmt = SimpleDateFormat("EE", locale)
        val fullFmt = SimpleDateFormat("EEEE", locale)
        return (1..7).map { iso ->
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_WEEK, calendarDayOfWeekFromIso(iso))
            val shortRaw = shortFmt.format(cal.time).trimEnd('.').replaceFirstChar { it.titlecase(locale) }
            val fullRaw = fullFmt.format(cal.time).replaceFirstChar { it.titlecase(locale) }
            DayOfWeekOption(iso, shortRaw, fullRaw)
        }
    }

    fun epochDayFromMillis(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val utcMillis = millis + TimeZone.getDefault().getOffset(millis)
        return Math.floorDiv(utcMillis, 86_400_000L)
    }

    fun todayEpochDay(): Long = epochDayFromMillis(System.currentTimeMillis())

    fun epochDayFromYmd(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, monthZeroBased, dayOfMonth, 12, 0, 0)
        return Math.floorDiv(cal.timeInMillis, 86_400_000L)
    }

    fun millisFromEpochDay(epochDay: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochDay * 86_400_000L + 43_200_000L
        val local = Calendar.getInstance()
        local.clear()
        local.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
        return local.timeInMillis
    }

    fun yearOfEpochDay(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochDay * 86_400_000L + 43_200_000L
        return cal.get(Calendar.YEAR)
    }

    fun monthZeroBasedOfEpochDay(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochDay * 86_400_000L + 43_200_000L
        return cal.get(Calendar.MONTH)
    }

    fun dayOfMonthOfEpochDay(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochDay * 86_400_000L + 43_200_000L
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun isoDayOfWeekFromCalendar(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 7
    }

    fun calendarDayOfWeekFromIso(isoDay: Int): Int = when (isoDay) {
        1 -> Calendar.MONDAY
        2 -> Calendar.TUESDAY
        3 -> Calendar.WEDNESDAY
        4 -> Calendar.THURSDAY
        5 -> Calendar.FRIDAY
        6 -> Calendar.SATURDAY
        else -> Calendar.SUNDAY
    }

    fun parseScheduleDays(csv: String): Set<Int> {
        val parsed = csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
        return parsed.ifEmpty { setOf(7) }
    }

    fun formatScheduleDaysCsv(days: Set<Int>): String =
        days.filter { it in 1..7 }.sorted().joinToString(",").ifBlank { "7" }

    fun isDueToday(scheduleDaysCsv: String): Boolean {
        val days = parseScheduleDays(scheduleDaysCsv)
        val todayIso = isoDayOfWeekFromCalendar(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
        return todayIso in days
    }

    fun formatScheduleSummary(
        scheduleDaysCsv: String,
        hour: Int,
        minute: Int,
        language: AppLanguage = AppLanguage.SYSTEM
    ): String {
        val eff = resolveEffectiveLanguage(language)
        val locale = localeFor(eff)
        val days = parseScheduleDays(scheduleDaysCsv).sorted()
        val time = String.format(locale, "%02d:%02d", hour, minute)
        val opts = weekDaysFor(eff)
        val dayText = when {
            days.size == 7 -> when (eff) {
                AppLanguage.DE -> "Täglich"
                AppLanguage.ES -> "A diario"
                AppLanguage.FR -> "Tous les jours"
                AppLanguage.IT -> "Ogni giorno"
                AppLanguage.PT -> "Diariamente"
                AppLanguage.NL -> "Dagelijks"
                AppLanguage.PL -> "Codziennie"
                AppLanguage.TR -> "Her gün"
                AppLanguage.RU -> "Ежедневно"
                AppLanguage.JA -> "毎日"
                AppLanguage.KO -> "매일"
                AppLanguage.ZH -> "每天"
                else -> "Daily"
            }
            days.size == 1 -> {
                val label = opts.first { it.isoDay == days.first() }.fullLabel
                when (eff) {
                    AppLanguage.DE -> "Jeden $label"
                    AppLanguage.ES -> "Cada $label"
                    AppLanguage.FR -> "Chaque $label"
                    AppLanguage.IT -> "Ogni $label"
                    AppLanguage.PT -> "Todo $label"
                    AppLanguage.NL -> "Elke $label"
                    AppLanguage.PL -> "Co $label"
                    AppLanguage.TR -> "Her $label"
                    AppLanguage.RU -> "Каждый $label"
                    AppLanguage.JA -> "毎週$label"
                    AppLanguage.KO -> "매주 $label"
                    AppLanguage.ZH -> "每$label"
                    else -> "Every $label"
                }
            }
            days == listOf(6, 7) -> when (eff) {
                AppLanguage.DE -> "Am Wochenende"
                AppLanguage.ES -> "Fines de semana"
                AppLanguage.FR -> "Le week-end"
                AppLanguage.IT -> "Nel weekend"
                AppLanguage.PT -> "Fins de semana"
                AppLanguage.NL -> "In het weekend"
                AppLanguage.PL -> "W weekendy"
                AppLanguage.TR -> "Hafta sonu"
                AppLanguage.RU -> "По выходным"
                AppLanguage.JA -> "週末"
                AppLanguage.KO -> "주말"
                AppLanguage.ZH -> "周末"
                else -> "Weekends"
            }
            days == listOf(1, 2, 3, 4, 5) -> when (eff) {
                AppLanguage.DE -> "Werktags"
                AppLanguage.ES -> "Entre semana"
                AppLanguage.FR -> "En semaine"
                AppLanguage.IT -> "Giorni feriali"
                AppLanguage.PT -> "Dias úteis"
                AppLanguage.NL -> "Doordeweeks"
                AppLanguage.PL -> "W dni robocze"
                AppLanguage.TR -> "Hafta içi"
                AppLanguage.RU -> "По будням"
                AppLanguage.JA -> "平日"
                AppLanguage.KO -> "평일"
                AppLanguage.ZH -> "工作日"
                else -> "Weekdays"
            }
            else -> days.joinToString(", ") { iso ->
                opts.first { it.isoDay == iso }.shortLabel
            }
        }
        return if (eff == AppLanguage.DE) "$dayText · $time Uhr" else "$dayText · $time"
    }

    fun nextReminderTriggerMillis(scheduleDaysCsv: String, hour: Int, minute: Int): Long {
        val days = parseScheduleDays(scheduleDaysCsv)
        val now = System.currentTimeMillis()
        for (offset in 0..7) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, offset)
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val iso = isoDayOfWeekFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
            if (iso in days && cal.timeInMillis > now + 5_000L) {
                return cal.timeInMillis
            }
        }
        return now + 86_400_000L
    }

    fun formatShortDate(millis: Long, language: AppLanguage = AppLanguage.SYSTEM): String =
        SimpleDateFormat("d MMM", localeFor(language)).format(Date(millis))

    fun formatDateTime(millis: Long, language: AppLanguage = AppLanguage.SYSTEM): String =
        SimpleDateFormat("d MMM yyyy · HH:mm", localeFor(language)).format(Date(millis))

    fun formatTime(millis: Long, language: AppLanguage = AppLanguage.SYSTEM): String =
        SimpleDateFormat("HH:mm", localeFor(language)).format(Date(millis))

    fun formatEpochDay(epochDay: Long, language: AppLanguage = AppLanguage.SYSTEM): String =
        SimpleDateFormat("d MMM yyyy", localeFor(language)).format(Date(millisFromEpochDay(epochDay)))

    fun formatEpochDayShort(epochDay: Long, language: AppLanguage = AppLanguage.SYSTEM): String =
        SimpleDateFormat("dd.MM.", localeFor(language)).format(Date(millisFromEpochDay(epochDay)))

    fun formatMonthYear(year: Int, monthZeroBased: Int, language: AppLanguage = AppLanguage.SYSTEM): String {
        val locale = localeFor(language)
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, monthZeroBased, 1)
        return SimpleDateFormat("MMMM yyyy", locale).format(cal.time)
            .replaceFirstChar { it.titlecase(locale) }
    }

    fun formatMonthName(monthZeroBased: Int, language: AppLanguage = AppLanguage.SYSTEM): String {
        val locale = localeFor(language)
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(2026, monthZeroBased, 1)
        return SimpleDateFormat("MMMM", locale).format(cal.time)
            .replaceFirstChar { it.titlecase(locale) }
    }

    fun formatRelativeDay(millis: Long, language: AppLanguage = AppLanguage.SYSTEM): String {
        val eff = resolveEffectiveLanguage(language)
        val diffDays = todayEpochDay() - epochDayFromMillis(millis)
        val time = formatTime(millis, eff)
        return when {
            diffDays == 0L -> when (eff) {
                AppLanguage.DE -> "Heute, $time"
                AppLanguage.ES -> "Hoy, $time"
                AppLanguage.FR -> "Aujourd'hui, $time"
                AppLanguage.IT -> "Oggi, $time"
                AppLanguage.PT -> "Hoje, $time"
                AppLanguage.NL -> "Vandaag, $time"
                AppLanguage.PL -> "Dziś, $time"
                AppLanguage.TR -> "Bugün, $time"
                AppLanguage.RU -> "Сегодня, $time"
                AppLanguage.JA -> "今日 $time"
                AppLanguage.KO -> "오늘 $time"
                AppLanguage.ZH -> "今天 $time"
                else -> "Today, $time"
            }
            diffDays == 1L -> when (eff) {
                AppLanguage.DE -> "Gestern, $time"
                AppLanguage.ES -> "Ayer, $time"
                AppLanguage.FR -> "Hier, $time"
                AppLanguage.IT -> "Ieri, $time"
                AppLanguage.PT -> "Ontem, $time"
                AppLanguage.NL -> "Gisteren, $time"
                AppLanguage.PL -> "Wczoraj, $time"
                AppLanguage.TR -> "Dün, $time"
                AppLanguage.RU -> "Вчера, $time"
                AppLanguage.JA -> "昨日 $time"
                AppLanguage.KO -> "어제 $time"
                AppLanguage.ZH -> "昨天 $time"
                else -> "Yesterday, $time"
            }
            diffDays in 2..6 -> when (eff) {
                AppLanguage.DE -> "Vor $diffDays Tagen"
                AppLanguage.ES -> "Hace $diffDays días"
                AppLanguage.FR -> "Il y a $diffDays j"
                AppLanguage.IT -> "$diffDays giorni fa"
                AppLanguage.PT -> "Há $diffDays dias"
                AppLanguage.NL -> "$diffDays d geleden"
                AppLanguage.PL -> "$diffDays dni temu"
                AppLanguage.TR -> "$diffDays gün önce"
                AppLanguage.RU -> "$diffDays дн. назад"
                AppLanguage.JA -> "${diffDays}日前"
                AppLanguage.KO -> "${diffDays}일 전"
                AppLanguage.ZH -> "${diffDays}天前"
                else -> "$diffDays days ago"
            }
            else -> formatShortDate(millis, eff)
        }
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "Video"
        val totalSec = durationMs / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format(Locale.US, "%d:%02d", min, sec)
    }

    fun isoDayOfWeekFromEpochDay(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochDay * 86_400_000L + 43_200_000L
        return isoDayOfWeekFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun calculateMemberRhythm(
        scheduleDaysCsv: String,
        postedEpochDays: Set<Long>,
        today: Long = todayEpochDay()
    ): MemberRhythmStats {
        val scheduleDays = parseScheduleDays(scheduleDaysCsv)
        if (scheduleDays.isEmpty()) {
            return MemberRhythmStats(0, 0, postedEpochDays.size, emptyList(), "Noch offen")
        }

        // Collect last 8 scheduled due days up to and including today (newest last for timeline UI)
        val last8 = mutableListOf<DueDayEntry>()
        var cursor = today
        var safety = 0
        while (last8.size < 8 && safety < 120) {
            if (isoDayOfWeekFromEpochDay(cursor) in scheduleDays) {
                val status = when {
                    cursor in postedEpochDays -> DueDayStatus.HIT
                    cursor == today -> DueDayStatus.PENDING_TODAY
                    else -> DueDayStatus.MISSED
                }
                last8.add(DueDayEntry(cursor, formatEpochDayShort(cursor), status))
            }
            cursor -= 1L
            safety += 1
        }
        last8.reverse()

        // Current streak: walk backward over scheduled due days.
        // If today is a due day and not posted yet, don't break the streak mid-day.
        var currentStreak = 0
        var c = today
        if (isoDayOfWeekFromEpochDay(c) in scheduleDays && c !in postedEpochDays) {
            c -= 1L
        }
        var walkGuard = 0
        while (walkGuard < 1460) {
            if (isoDayOfWeekFromEpochDay(c) in scheduleDays) {
                if (c in postedEpochDays) {
                    currentStreak += 1
                } else {
                    break
                }
            }
            c -= 1L
            walkGuard += 1
        }

        // Longest streak across all historical posted due days
        var longestStreak = currentStreak
        if (postedEpochDays.isNotEmpty()) {
            val minDay = postedEpochDays.min()
            var run = 0
            var d = minDay
            while (d <= today) {
                if (isoDayOfWeekFromEpochDay(d) in scheduleDays) {
                    if (d in postedEpochDays) {
                        run += 1
                        if (run > longestStreak) longestStreak = run
                    } else if (d != today) {
                        run = 0
                    }
                }
                d += 1L
            }
        }

        val totalDueDaysHit = postedEpochDays.count { isoDayOfWeekFromEpochDay(it) in scheduleDays }
        val tierLabel = when {
            currentStreak >= 12 -> "Album-Legende"
            currentStreak >= 6 -> "Rhythmus-Profi"
            currentStreak >= 3 -> "Zuverlässig"
            currentStreak >= 1 -> "Gerade gestartet"
            else -> "Bereit für den nächsten Tag"
        }

        return MemberRhythmStats(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            totalDueDaysHit = totalDueDaysHit,
            last8DueDays = last8,
            tierLabel = tierLabel
        )
    }
}

enum class DueDayStatus {
    HIT,
    MISSED,
    PENDING_TODAY
}

data class DueDayEntry(
    val epochDay: Long,
    val shortLabel: String,
    val status: DueDayStatus
)

data class MemberRhythmStats(
    val currentStreak: Int,
    val longestStreak: Int,
    val totalDueDaysHit: Int,
    val last8DueDays: List<DueDayEntry>,
    val tierLabel: String
)
