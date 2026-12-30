import SwiftUI

struct GroupCalendarView: View {
    let group: GroupItem
    @Binding var focusedEpochDay: Int64?
    @Binding var focusedPostId: String?
    @EnvironmentObject private var store: OnceAWeekStore

    @State private var currentYear = Calendar.current.component(.year, from: Date())
    @State private var currentMonth = Calendar.current.component(.month, from: Date())
    @State private var selectedEpochDay = DateUtils.todayEpochDay()
    @State private var showFromMapBadge = false

    var body: some View {
        let palette = store.activeTheme.palette
        let groupPosts = store.posts.filter { $0.groupId == group.id }
        let scheduleDays = DateUtils.parseScheduleDays(group.scheduleDaysCsv)
        let postsByDay = Dictionary(grouping: groupPosts, by: \.cycleDateEpochDay)
        let dayPosts = (postsByDay[selectedEpochDay] ?? []).sorted { $0.createdAt > $1.createdAt }

        GeometryReader { geo in
            let isWide = geo.size.width >= 760
            ScrollView {
                Group {
                    if isWide {
                        HStack(alignment: .top, spacing: 20) {
                            calendarCard(postsByDay: postsByDay, scheduleDays: scheduleDays, palette: palette)
                                .frame(maxWidth: 480)
                            selectedDaySection(dayPosts: dayPosts, palette: palette)
                                .frame(maxWidth: .infinity)
                        }
                    } else {
                        VStack(spacing: 16) {
                            calendarCard(postsByDay: postsByDay, scheduleDays: scheduleDays, palette: palette)
                            selectedDaySection(dayPosts: dayPosts, palette: palette)
                        }
                    }
                }
                .padding(16)
            }
            .background(palette.bg.ignoresSafeArea())
        }
        .onAppear { applyJumpIfNeeded() }
        .onChange(of: focusedEpochDay) { _, _ in applyJumpIfNeeded() }
        .onChange(of: focusedPostId) { _, _ in applyJumpIfNeeded() }
    }

    private func applyJumpIfNeeded() {
        if let day = focusedEpochDay {
            let comps = DateUtils.dateComponents(fromEpochDay: day)
            if let y = comps.year, let m = comps.month {
                currentYear = y
                currentMonth = m
            }
            selectedEpochDay = day
            showFromMapBadge = focusedPostId != nil
            focusedEpochDay = nil
        }
    }

    private func calendarCard(postsByDay: [Int64: [MomentPost]], scheduleDays: Set<Int>, palette: ThemePalette) -> some View {
        let daysInMonth = numberOfDays(year: currentYear, month: currentMonth)
        let firstWeekdayOffset = firstMondayOffset(year: currentYear, month: currentMonth)

        return PaperCard(palette: palette) {
            VStack(spacing: 14) {
                HStack {
                    Button { shiftMonth(by: -1) } label: {
                        Image(systemName: "chevron.left").frame(width: 48, height: 48)
                    }
                    Spacer()
                    Text(DateUtils.formatMonthYear(year: currentYear, month: currentMonth))
                        .font(.headline)
                        .foregroundStyle(palette.ink)
                    Spacer()
                    Button { shiftMonth(by: 1) } label: {
                        Image(systemName: "chevron.right").frame(width: 48, height: 48)
                    }
                }

                // Weekday headers
                LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 7), spacing: 6) {
                    ForEach(DateUtils.weekDays, id: \.iso) { day in
                        Text(day.short)
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(scheduleDays.contains(day.iso) ? palette.primary : palette.muted)
                    }
                }

                // Day grid
                LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 7), spacing: 6) {
                    ForEach(0..<firstWeekdayOffset, id: \.self) { _ in
                        Color.clear.frame(height: 52)
                    }
                    ForEach(1...daysInMonth, id: \.self) { day in
                        let epoch = DateUtils.epochDay(year: currentYear, month: currentMonth, day: day)
                        let dayPosts = postsByDay[epoch] ?? []
                        let isSelected = epoch == selectedEpochDay
                        let isToday = epoch == DateUtils.todayEpochDay()
                        let date = Calendar.current.date(from: DateComponents(year: currentYear, month: currentMonth, day: day)) ?? Date()
                        let isScheduled = scheduleDays.contains(DateUtils.isoWeekday(from: date))

                        Button {
                            selectedEpochDay = epoch
                            showFromMapBadge = false
                            focusedPostId = nil
                        } label: {
                            ZStack {
                                if let first = dayPosts.first {
                                    LocalImageView(url: store.storage.resolveAnyMedia(fileName: first.mediaFileName))
                                        .frame(height: 52)
                                        .clipped()
                                        .overlay(Color.black.opacity(isSelected ? 0.25 : 0.35))
                                } else {
                                    RoundedRectangle(cornerRadius: 10)
                                        .fill(isSelected ? palette.primary.opacity(0.18) : palette.chipBg.opacity(0.45))
                                        .frame(height: 52)
                                }

                                VStack(spacing: 2) {
                                    Text("\(day)")
                                        .font(.caption.weight(isToday || isSelected ? .bold : .medium))
                                        .foregroundStyle(dayPosts.isEmpty ? palette.ink : .white)

                                    if dayPosts.count > 1 {
                                        Text("\(dayPosts.count)")
                                            .font(.system(size: 9, weight: .bold))
                                            .foregroundStyle(.white)
                                            .padding(.horizontal, 4)
                                            .background(Capsule().fill(palette.primary))
                                    } else if isScheduled && dayPosts.isEmpty {
                                        Circle()
                                            .fill(palette.primary)
                                            .frame(width: 5, height: 5)
                                    }
                                }
                            }
                            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                            .overlay(
                                RoundedRectangle(cornerRadius: 10, style: .continuous)
                                    .strokeBorder(isSelected ? palette.primary : (isToday ? palette.secondary : .clear), lineWidth: isSelected ? 2 : 1.5)
                            )
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .padding(14)
        }
    }

    private func selectedDaySection(dayPosts: [MomentPost], palette: ThemePalette) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text(DateUtils.formatEpochDay(selectedEpochDay))
                    .font(.headline)
                    .foregroundStyle(palette.ink)
                if showFromMapBadge {
                    Label("Aus Karte", systemImage: "map.fill")
                        .font(.caption2.weight(.bold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(Capsule().fill(palette.primary))
                }
                Spacer()
                Text("\(dayPosts.count) Momente")
                    .font(.caption)
                    .foregroundStyle(palette.muted)
            }

            if dayPosts.isEmpty {
                PaperCard(palette: palette) {
                    VStack(spacing: 8) {
                        Image(systemName: "calendar.badge.exclamationmark")
                            .font(.title2)
                            .foregroundStyle(palette.muted.opacity(0.6))
                        Text("Keine Bilder an diesem Tag")
                            .font(.subheadline)
                            .foregroundStyle(palette.muted)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(28)
                }
            } else {
                ForEach(dayPosts) { post in
                    let isHighlighted = post.id == focusedPostId
                    PaperCard(palette: palette) {
                        VStack(alignment: .leading, spacing: 10) {
                            LocalImageView(url: store.storage.resolveAnyMedia(fileName: post.mediaFileName))
                                .frame(maxWidth: .infinity)
                                .frame(height: 220)
                                .clipped()
                                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))

                            HStack {
                                Text(avatarGlyph(for: post.authorEmoji))
                                Text(post.authorName)
                                    .font(.subheadline.weight(.semibold))
                                    .foregroundStyle(palette.ink)
                                Spacer()
                                if isHighlighted {
                                    Text("Ausgewählt")
                                        .font(.caption2.weight(.bold))
                                        .foregroundStyle(palette.primary)
                                }
                            }

                            if !post.caption.isEmpty {
                                Text(post.caption)
                                    .font(.subheadline)
                                    .foregroundStyle(palette.ink)
                            }
                            if let loc = post.locationName, !loc.isEmpty {
                                Label(loc, systemImage: "mappin.and.ellipse")
                                    .font(.caption)
                                    .foregroundStyle(palette.secondary)
                            }
                        }
                        .padding(12)
                    }
                    .overlay(
                        RoundedRectangle(cornerRadius: 16)
                            .strokeBorder(isHighlighted ? palette.primary : .clear, lineWidth: 2.5)
                    )
                }
            }
        }
    }

    private func shiftMonth(by delta: Int) {
        if let date = Calendar.current.date(from: DateComponents(year: currentYear, month: currentMonth, day: 1)),
           let next = Calendar.current.date(byAdding: .month, value: delta, to: date) {
            currentYear = Calendar.current.component(.year, from: next)
            currentMonth = Calendar.current.component(.month, from: next)
        }
    }

    private func numberOfDays(year: Int, month: Int) -> Int {
        guard let date = Calendar.current.date(from: DateComponents(year: year, month: month, day: 1)),
              let range = Calendar.current.range(of: .day, in: .month, for: date) else { return 30 }
        return range.count
    }

    private func firstMondayOffset(year: Int, month: Int) -> Int {
        guard let date = Calendar.current.date(from: DateComponents(year: year, month: month, day: 1)) else { return 0 }
        return DateUtils.isoWeekday(from: date) - 1
    }
}
