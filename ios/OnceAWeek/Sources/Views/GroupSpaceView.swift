import SwiftUI

enum GroupTab: String, CaseIterable, Identifiable {
    case feed = "Feed"
    case calendar = "Kalender"
    case map = "Karte"
    case albums = "Alben"

    var id: String { rawValue }

    var systemImage: String {
        switch self {
        case .feed: "rectangle.stack.fill"
        case .calendar: "calendar"
        case .map: "map.fill"
        case .albums: "photo.on.rectangle.angled"
        }
    }
}

struct GroupSpaceView: View {
    let groupId: String
    @EnvironmentObject private var store: OnceAWeekStore

    @State private var selectedTab: GroupTab = .feed
    @State private var showSettings = false
    @State private var jumpToCalendarDay: Int64?
    @State private var jumpToCalendarPostId: String?
    @State private var mapFocusPostId: String?

    var body: some View {
        let palette = store.activeTheme.palette
        guard let group = store.groups.first(where: { $0.id == groupId }) else {
            return AnyView(EmptyView())
        }
        let pendingCount = store.members.filter {
            $0.groupId == group.id && $0.role == MemberRole.pendingApproval
        }.count

        return AnyView(
            GeometryReader { geo in
                let isWide = geo.size.width >= 760
                VStack(spacing: 0) {
                    topBar(group: group, pendingCount: pendingCount, palette: palette)
                    Divider().opacity(0.4)

                    if isWide {
                        HStack(spacing: 0) {
                            navigationRail(palette: palette)
                            Divider().opacity(0.4)
                            tabContent(group: group)
                        }
                    } else {
                        tabContent(group: group)
                        Divider().opacity(0.4)
                        bottomBar(palette: palette)
                    }
                }
                .background(palette.bg.ignoresSafeArea())
            }
            .sheet(isPresented: $showSettings) {
                GroupSettingsView(groupId: group.id)
            }
        )
    }

    private func topBar(group: GroupItem, pendingCount: Int, palette: ThemePalette) -> some View {
        HStack(spacing: 10) {
            Button {
                store.openGroupId = nil
            } label: {
                Image(systemName: "chevron.left")
                    .font(.headline)
                    .foregroundStyle(palette.ink)
                    .frame(width: 48, height: 48)
            }
            .accessibilityLabel("Zurück")

            if let cover = group.coverPhotoFileName {
                LocalImageView(url: store.storage.coverUrl(fileName: cover))
                    .frame(width: 34, height: 34)
                    .clipShape(RoundedRectangle(cornerRadius: 8))
            } else {
                Text(group.coverEmoji).font(.title3)
            }

            VStack(alignment: .leading, spacing: 1) {
                Text(group.name)
                    .font(.headline)
                    .foregroundStyle(palette.ink)
                    .lineLimit(1)
                Text(DateUtils.formatScheduleSummary(csv: group.scheduleDaysCsv, hour: group.scheduleHour, minute: group.scheduleMinute))
                    .font(.caption2)
                    .foregroundStyle(palette.muted)
                    .lineLimit(1)
            }

            Spacer()

            Button {
                store.syncGroup(groupId: group.id)
            } label: {
                if store.isSyncing {
                    ProgressView().frame(width: 48, height: 48)
                } else {
                    Image(systemName: "arrow.triangle.2.circlepath")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(palette.primary)
                        .frame(width: 48, height: 48)
                }
            }
            .accessibilityLabel("Synchronisieren")

            Button {
                showSettings = true
            } label: {
                ZStack(alignment: .topTrailing) {
                    Image(systemName: "gearshape.fill")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(palette.ink)
                        .frame(width: 48, height: 48)
                    if pendingCount > 0 {
                        Circle()
                            .fill(Color.orange)
                            .frame(width: 10, height: 10)
                            .offset(x: -10, y: 10)
                    }
                }
            }
            .accessibilityLabel("Gruppeneinstellungen")
        }
        .padding(.horizontal, 6)
        .padding(.vertical, 2)
        .background(palette.card)
    }

    private func navigationRail(palette: ThemePalette) -> some View {
        VStack(spacing: 10) {
            ForEach(GroupTab.allCases) { tab in
                let active = selectedTab == tab
                Button {
                    selectedTab = tab
                } label: {
                    VStack(spacing: 5) {
                        Image(systemName: tab.systemImage)
                            .font(.title3)
                        Text(tab.rawValue)
                            .font(.caption2.weight(.semibold))
                    }
                    .foregroundStyle(active ? palette.primary : palette.muted)
                    .frame(width: 78, height: 64)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(active ? palette.primary.opacity(0.14) : .clear)
                    )
                }
            }
            Spacer()
        }
        .padding(.vertical, 12)
        .padding(.horizontal, 6)
        .background(palette.card)
    }

    private func bottomBar(palette: ThemePalette) -> some View {
        HStack(spacing: 0) {
            ForEach(GroupTab.allCases) { tab in
                let active = selectedTab == tab
                Button {
                    selectedTab = tab
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: tab.systemImage)
                            .font(.system(size: 19, weight: active ? .bold : .regular))
                        Text(tab.rawValue)
                            .font(.caption2.weight(active ? .bold : .medium))
                    }
                    .foregroundStyle(active ? palette.primary : palette.muted)
                    .frame(maxWidth: .infinity, minHeight: 56)
                }
            }
        }
        .background(palette.card)
    }

    @ViewBuilder
    private func tabContent(group: GroupItem) -> some View {
        switch selectedTab {
        case .feed:
            GroupFeedView(group: group) { post in
                mapFocusPostId = post.id
                selectedTab = .map
            }
        case .calendar:
            GroupCalendarView(
                group: group,
                focusedEpochDay: $jumpToCalendarDay,
                focusedPostId: $jumpToCalendarPostId
            )
        case .map:
            GroupMapView(group: group, focusPostId: $mapFocusPostId) { post in
                jumpToCalendarDay = post.cycleDateEpochDay
                jumpToCalendarPostId = post.id
                selectedTab = .calendar
            }
        case .albums:
            GroupAlbumsView(group: group)
        }
    }
}
