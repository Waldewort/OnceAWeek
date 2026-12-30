import SwiftUI

enum AppThemeId: String, CaseIterable, Identifiable, Codable {
    case polaroid = "POLAROID"
    case kinoNacht = "KINO_NACHT"
    case salbeiLeinen = "SALBEI_LEINEN"
    case sonnenuntergang = "SONNENUNTERGANG"
    case fruehling = "FRUEHLING"
    case sommer = "SOMMER"
    case herbst = "HERBST"
    case weihnachten = "WEIHNACHTEN"

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .polaroid: "Album-Papier"
        case .kinoNacht: "Kino-Nacht"
        case .salbeiLeinen: "Salbei"
        case .sonnenuntergang: "Abendrot"
        case .fruehling: "Frühling"
        case .sommer: "Sommer"
        case .herbst: "Herbst"
        case .weihnachten: "Weihnachten"
        }
    }

    var subtitle: String {
        switch self {
        case .polaroid: "Warmes Papier"
        case .kinoNacht: "Dunkel & Gold"
        case .salbeiLeinen: "Ruhiges Grün"
        case .sonnenuntergang: "Rosé & Beere"
        case .fruehling: "Kirschblüte"
        case .sommer: "Meer & Sonne"
        case .herbst: "Ahorn & Amber"
        case .weihnachten: "Tanne & Beere"
        }
    }

    var badgeEmoji: String {
        switch self {
        case .polaroid: "📖"
        case .kinoNacht: "🌙"
        case .salbeiLeinen: "🌿"
        case .sonnenuntergang: "🌆"
        case .fruehling: "🌸"
        case .sommer: "☀️"
        case .herbst: "🍂"
        case .weihnachten: "🎄"
        }
    }

    var isDark: Bool { self == .kinoNacht }

    var isSeasonal: Bool {
        switch self {
        case .fruehling, .sommer, .herbst, .weihnachten: true
        default: false
        }
    }

    var alternateIconName: String? {
        switch self {
        case .polaroid: nil
        case .kinoNacht: "AppIconKino"
        case .salbeiLeinen: "AppIconSalbei"
        case .sonnenuntergang: "AppIconSunset"
        case .fruehling: "AppIconSpring"
        case .sommer: "AppIconSummer"
        case .herbst: "AppIconAutumn"
        case .weihnachten: "AppIconChristmas"
        }
    }

    var palette: ThemePalette {
        switch self {
        case .polaroid:
            .init(bg: Color(hex: 0xF6F1E7), card: Color(hex: 0xFFFDF8), primary: Color(hex: 0xC95B3C), secondary: Color(hex: 0x3E6E68), ink: Color(hex: 0x241E19), muted: Color(hex: 0x6F655B), chipBg: Color(hex: 0xECE4D8), iconTop: Color(hex: 0xD46A4B), iconBottom: Color(hex: 0xB44B2F))
        case .kinoNacht:
            .init(bg: Color(hex: 0x12110F), card: Color(hex: 0x1E1C19), primary: Color(hex: 0xE0A458), secondary: Color(hex: 0x7CA89C), ink: Color(hex: 0xF4EDE0), muted: Color(hex: 0xB5ACA0), chipBg: Color(hex: 0x2B2722), iconTop: Color(hex: 0x28231E), iconBottom: Color(hex: 0x0E0C0A))
        case .salbeiLeinen:
            .init(bg: Color(hex: 0xF2F4EF), card: Color(hex: 0xFAFBF8), primary: Color(hex: 0x3F6A4F), secondary: Color(hex: 0xB87D5B), ink: Color(hex: 0x1D2821), muted: Color(hex: 0x58655B), chipBg: Color(hex: 0xE3E8DE), iconTop: Color(hex: 0x4E7B5F), iconBottom: Color(hex: 0x2F543D))
        case .sonnenuntergang:
            .init(bg: Color(hex: 0xFAF0EC), card: Color(hex: 0xFFF9F6), primary: Color(hex: 0x8D4359), secondary: Color(hex: 0xD48A3B), ink: Color(hex: 0x2C1B21), muted: Color(hex: 0x755D63), chipBg: Color(hex: 0xEEE0DA), iconTop: Color(hex: 0xA35069), iconBottom: Color(hex: 0x712E43))
        case .fruehling:
            .init(bg: Color(hex: 0xFDF3F6), card: .white, primary: Color(hex: 0xC4537A), secondary: Color(hex: 0x4A8F6B), ink: Color(hex: 0x2F1A22), muted: Color(hex: 0x725B64), chipBg: Color(hex: 0xF3E4EA), iconTop: Color(hex: 0xDF7F9D), iconBottom: Color(hex: 0xB95778))
        case .sommer:
            .init(bg: Color(hex: 0xF3FAFC), card: .white, primary: Color(hex: 0x187A9E), secondary: Color(hex: 0xE09B1F), ink: Color(hex: 0x142933), muted: Color(hex: 0x536973), chipBg: Color(hex: 0xE1EEF3), iconTop: Color(hex: 0x2A92B5), iconBottom: Color(hex: 0x176A8E))
        case .herbst:
            .init(bg: Color(hex: 0xFBF2E8), card: Color(hex: 0xFFFBF6), primary: Color(hex: 0xB84D1D), secondary: Color(hex: 0x5E6D3B), ink: Color(hex: 0x2B1C12), muted: Color(hex: 0x725E4F), chipBg: Color(hex: 0xF0E2D3), iconTop: Color(hex: 0xCC682D), iconBottom: Color(hex: 0x964118))
        case .weihnachten:
            .init(bg: Color(hex: 0xF7F3EC), card: Color(hex: 0xFFFDFA), primary: Color(hex: 0x1C563E), secondary: Color(hex: 0xB0303E), ink: Color(hex: 0x1A2922), muted: Color(hex: 0x5D665F), chipBg: Color(hex: 0xE9E4DA), iconTop: Color(hex: 0x23664A), iconBottom: Color(hex: 0x103928))
        }
    }
}

struct ThemePalette {
    let bg: Color
    let card: Color
    let primary: Color
    let secondary: Color
    let ink: Color
    let muted: Color
    let chipBg: Color
    let iconTop: Color
    let iconBottom: Color
}

extension Color {
    init(hex: UInt32) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: 1.0)
    }
}

struct PaperCard<Content: View>: View {
    let palette: ThemePalette
    @ViewBuilder var content: () -> Content

    var body: some View {
        content()
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(palette.card)
                    .shadow(color: .black.opacity(0.06), radius: 8, y: 3)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .strokeBorder(palette.ink.opacity(0.08), lineWidth: 1)
            )
    }
}
