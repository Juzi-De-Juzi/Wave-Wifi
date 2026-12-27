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

    /// 浅色 / 深色两套取值，跟随系统外观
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

/// Wave 玻璃拟态色板（对应离线版 Wave iOS 2.2-beta 的观感）
enum Theme {
    static let bgTop        = Color.wave(0xF5F7FC, 0x0E131C)
    static let bgBottom     = Color.wave(0xE8EDF7, 0x161D2B)
    static let bg           = Color.wave(0xF1F4FA, 0x121825)

    /// 卡片：深色是「白色 6% 叠在深蓝底」，浅色是接近纯白的半透明
    static let card         = Color(UIColor { t in
        t.userInterfaceStyle == .dark ? UIColor(white: 1, alpha: 0.06) : UIColor(white: 1, alpha: 0.88)
    })
    static let stroke       = Color(UIColor { t in
        t.userInterfaceStyle == .dark ? UIColor(white: 1, alpha: 0.09) : UIColor(hex: 0xD9DFEC)
    })
    static let tabBarFill   = Color(UIColor { t in
        t.userInterfaceStyle == .dark
            ? UIColor(red: 0.13, green: 0.16, blue: 0.23, alpha: 0.82)
            : UIColor(white: 1, alpha: 0.86)
    })

    static let text         = Color.wave(0x151B27, 0xF2F5FF)
    static let secondary    = Color.wave(0x5B6779, 0x9AA6BB)
    static let muted        = Color.wave(0x8B95A8, 0x6C7789)
    static let accent       = Color.wave(0x2F62D9, 0x6E9BFF)
    static let primary      = Color.wave(0x2F62D9, 0x6E9BFF)
    static let iconBg       = Color.wave(0xDDE7FB, 0x22304C)
    static let divider      = Color.wave(0xE1E6F1, 0x28313F)
    static let danger       = Color.wave(0xB23A3A, 0xF07B72)
    static let success      = Color.wave(0x2E7D32, 0x7FC98A)

    static let radius: CGFloat = 24
    static let smallRadius: CGFloat = 20
}

enum Haptics {
    static func tap() {
        let on = UserDefaults.standard.object(forKey: "haptic") as? Bool ?? true
        guard on else { return }
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }
}

/// 整页背景：上深下浅的渐变
struct WaveBackground: View {
    var body: some View {
        LinearGradient(colors: [Theme.bgTop, Theme.bgBottom],
                       startPoint: .top,
                       endPoint: .bottom)
            .ignoresSafeArea()
    }
}

/// 按压反馈：缩到 0.96，110ms 回弹
struct PressableCardStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.96 : 1)
            .animation(.easeOut(duration: 0.11), value: configuration.isPressed)
    }
}

/// 玻璃卡片：半透明填充 + 1px 描边 + 圆角
struct WaveCardModifier: ViewModifier {
    var radius: CGFloat = Theme.radius
    func body(content: Content) -> some View {
        content
            .background(Theme.card)
            .clipShape(RoundedRectangle(cornerRadius: radius, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: radius, style: .continuous)
                    .stroke(Theme.stroke, lineWidth: 1)
            )
    }
}

extension View {
    func waveCard(radius: CGFloat = Theme.radius) -> some View {
        modifier(WaveCardModifier(radius: radius))
    }
}

/// 子页面顶部：返回 + 19 号加粗标题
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
                    .foregroundStyle(Theme.accent)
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
                .font(.system(size: 12, weight: .medium))
                .kerning(0.6)
                .foregroundStyle(Theme.secondary)
            Text("  \(count)")
                .font(.system(size: 11))
                .foregroundStyle(Theme.muted)
            Rectangle()
                .fill(Theme.divider)
                .frame(height: 1)
                .padding(.leading, 8)
        }
        .padding(.horizontal, 4)
        .padding(.top, 18)
        .padding(.bottom, 10)
    }
}
