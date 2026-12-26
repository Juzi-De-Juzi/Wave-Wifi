import SwiftUI
import UIKit

extension Color {
    init(hex: UInt32) {
        self.init(.sRGB,
                  red: Double((hex >> 16) & 0xFF) / 255,
                  green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255,
                  opacity: 1)
    }

    /// 浅色 / 深色两套取值，跟随系统外观（对应安卓 values 与 values-night）
    static func wave(_ light: UInt32, _ dark: UInt32) -> Color {
        Color(UIColor { trait in
            trait.userInterfaceStyle == .dark ? UIColor(hex: dark) : UIColor(hex: light)
        })
    }
}

extension UIColor {
    convenience init(hex: UInt32) {
        self.init(red: CGFloat((hex >> 16) & 0xFF) / 255,
                  green: CGFloat((hex >> 8) & 0xFF) / 255,
                  blue: CGFloat(hex & 0xFF) / 255,
                  alpha: 1)
    }
}

/// 与 Wave 工具箱（安卓版）完全同一套色板
enum Theme {
    static let primary      = Color.wave(0x14367C, 0x5C86DC)
    static let primaryLight = Color.wave(0xDCE5F7, 0x26324A)
    static let bg           = Color.wave(0xF6F7FB, 0x101216)
    static let card         = Color.wave(0xFFFFFF, 0x1A1D23)
    static let text         = Color.wave(0x1B1B1F, 0xE7E9EE)
    static let secondary    = Color.wave(0x6B7280, 0x9AA2B3)
    static let iconBg       = Color.wave(0xE9EFFB, 0x242A35)
    static let divider      = Color.wave(0xE7E9EF, 0x2A2F39)
    static let danger       = Color.wave(0xB23A3A, 0xF07B72)
    static let muted        = Color.wave(0x9AA3B2, 0x8D96A8)
    static let success      = Color.wave(0x2E7D32, 0x7FC98A)

    /// card.xml 的圆角
    static let radius: CGFloat = 22
}

enum Haptics {
    static func tap() {
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }
}

/// 按压反馈：缩到 0.96，110ms 回弹（同安卓 pressFeedback）
struct PressableCardStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.96 : 1)
            .animation(.easeOut(duration: 0.11), value: configuration.isPressed)
    }
}

/// 白底 / 深色底、圆角 22 的卡片
struct WaveCardModifier: ViewModifier {
    var radius: CGFloat = Theme.radius
    func body(content: Content) -> some View {
        content
            .background(Theme.card)
            .clipShape(RoundedRectangle(cornerRadius: radius, style: .continuous))
    }
}

extension View {
    func waveCard(radius: CGFloat = Theme.radius) -> some View {
        modifier(WaveCardModifier(radius: radius))
    }
}

/// 子页面顶部：返回 + 19 号加粗标题（对应 view_header.xml）
struct WavePageHeader: View {
    let title: String
    let onBack: () -> Void

    var body: some View {
        HStack(spacing: 4) {
            Button {
                Haptics.tap()
                onBack()
            } label: {
                Image(systemName: "chevron.left")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(Theme.primary)
                    .frame(width: 40, height: 40)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)

            Text(title)
                .font(.system(size: 19, weight: .bold))
                .foregroundStyle(Theme.text)
                .lineLimit(1)

            Spacer(minLength: 0)
        }
        .padding(.leading, 8)
        .padding(.trailing, 16)
        .padding(.top, 8)
        .padding(.bottom, 8)
    }
}

/// 分类小标题：小字在左，右侧一条细线延伸
struct WaveCategoryHeader: View {
    let name: String
    let count: Int

    var body: some View {
        HStack(spacing: 0) {
            Text(name)
                .font(.system(size: 12))
                .kerning(0.7)
                .foregroundStyle(Theme.secondary)
            Text("  \(count)")
                .font(.system(size: 11))
                .foregroundStyle(Theme.muted)
            Rectangle()
                .fill(Theme.divider)
                .frame(height: 1)
                .padding(.leading, 6)
        }
        .padding(.horizontal, 6)
        .padding(.top, 16)
        .padding(.bottom, 8)
    }
}
