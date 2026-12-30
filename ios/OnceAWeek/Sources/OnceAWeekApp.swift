import SwiftUI
import UIKit
import BackgroundTasks

@main
struct OnceAWeekApp: App {
    @StateObject private var store = OnceAWeekStore()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            RootContentView()
                .environmentObject(store)
                .preferredColorScheme(store.activeTheme.isDark ? .dark : .light)
                .tint(store.activeTheme.palette.primary)
                .onOpenURL { url in
                    store.handleIncomingUrl(url)
                }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .background {
                SyncSchedule.scheduleNextBackgroundRefresh()
            } else if phase == .active, let profile = store.profile {
                store.peerServer.start(preferredPort: profile.serverPort)
                store.startSynchronizedSyncLoop()
            }
        }
        .backgroundTask(.appRefresh(SyncSchedule.bgTaskIdentifier)) {
            await store.handleBackgroundRefresh()
        }
    }
}

private struct RootContentView: View {
    @EnvironmentObject private var store: OnceAWeekStore

    var body: some View {
        let palette = store.activeTheme.palette
        ZStack(alignment: .bottom) {
            palette.bg.ignoresSafeArea()

            if store.profile == nil {
                OnboardingView()
            } else if let groupId = store.openGroupId,
                      store.groups.contains(where: { $0.id == groupId }) {
                GroupSpaceView(groupId: groupId)
            } else {
                GroupHubView()
            }

            if let toast = store.toastMessage {
                Text(toast)
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 18)
                    .padding(.vertical, 10)
                    .background(Capsule().fill(Color.black.opacity(0.84)))
                    .shadow(color: .black.opacity(0.18), radius: 10, y: 4)
                    .padding(.bottom, 26)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .zIndex(99)
            }
        }
        .animation(.spring(response: 0.32, dampingFraction: 0.85), value: store.toastMessage)
        .animation(.easeInOut(duration: 0.22), value: store.openGroupId)
        .animation(.easeInOut(duration: 0.22), value: store.profile == nil)
    }
}

// MARK: - Shared UI Helpers

struct LocalImageView: View {
    let url: URL?
    var contentMode: ContentMode = .fill

    var body: some View {
        if let url, let uiImage = UIImage(contentsOfFile: url.path) {
            Image(uiImage: uiImage)
                .resizable()
                .aspectRatio(contentMode: contentMode)
        } else {
            Rectangle()
                .fill(Color.secondary.opacity(0.12))
                .overlay(
                    Image(systemName: "photo")
                        .font(.title2)
                        .foregroundStyle(.secondary.opacity(0.6))
                )
        }
    }
}

struct AvatarBubbleView: View {
    let avatarFileName: String?
    let characterOrEmoji: String
    let size: CGFloat
    let palette: ThemePalette
    @EnvironmentObject private var store: OnceAWeekStore

    var body: some View {
        Group {
            if let fileName = avatarFileName,
               let uiImage = UIImage(contentsOfFile: store.storage.coverUrl(fileName: fileName).path) {
                Image(uiImage: uiImage)
                    .resizable()
                    .scaledToFill()
            } else {
                ZStack {
                    LinearGradient(
                        colors: [palette.primary.opacity(0.22), palette.secondary.opacity(0.2)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                    Text(avatarGlyph(for: characterOrEmoji))
                        .font(.system(size: size * 0.48))
                }
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
        .overlay(Circle().strokeBorder(palette.ink.opacity(0.1), lineWidth: 1))
    }
}
