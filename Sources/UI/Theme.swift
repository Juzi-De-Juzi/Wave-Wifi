import SwiftUI

extension Color {
    init(hex: UInt32) {
        self.init(.sRGB,
                  red: Double((hex >> 16) & 0xFF) / 255,
                  green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255,
                  opacity: 1)
    }
}

/// 与安卓版同一套深色配色
enum Theme {
    static let bg = Color(hex: 0x0F1115)
    static let card = Color(hex: 0x1A1D24)
    static let fieldBg = Color(hex: 0x15181F)
    static let stroke = Color(hex: 0x262B36)
    static let text = Color(hex: 0xE8EAF0)
    static let sub = Color(hex: 0x9AA0AE)
    static let primary = Color(hex: 0x4C7BFF)
    static let primarySoft = Color(hex: 0x2B3B66)
    static let danger = Color(hex: 0xFF6B6B)
}

struct PressableCardStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.98 : 1)
            .opacity(configuration.isPressed ? 0.9 : 1)
            .animation(.easeOut(duration: 0.12), value: configuration.isPressed)
    }
}
