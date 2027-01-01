import SwiftUI
import UIKit

// MARK: - 基础

extension UIColor {
    convenience init(rgb: UInt32, alpha: CGFloat = 1) {
        self.init(red: CGFloat((rgb >> 16) & 0xFF) / 255,
                  green: CGFloat((rgb >> 8) & 0xFF) / 255,
                  blue: CGFloat(rgb & 0xFF) / 255,
                  alpha: alpha)
    }
}

extension Color {
    init(hex: UInt32, alpha: Double = 1) {
        self.init(.sRGB,
                  red: Double((hex >> 16) & 0xFF) / 255,
                  green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255,
                  opacity: alpha)
    }
}

/// 主题调色：同一个 Color 在三套外观下取三个值，运行时按「系统深浅 + 设置里的主题」解析。
/// plain = 现有蓝色玻璃主题；black = 新增的「深黑」主题。
enum GunmuTheme {
    static let appearanceKey = "wave.appearance"

    static var isBlack: Bool {
        UserDefaults.standard.string(forKey: appearanceKey) == Appearance.black.rawValue
    }

    static func uiColor(_ plainLight: UInt32, _ plainDark: UInt32, _ black: UInt32,
                        blackAlpha: CGFloat = 1, plainDarkAlpha: CGFloat = 1) -> UIColor {
        UIColor { trait in
            if isBlack { return UIColor(rgb: black, alpha: blackAlpha) }
            if trait.userInterfaceStyle == .dark { return UIColor(rgb: plainDark, alpha: plainDarkAlpha) }
            return UIColor(rgb: plainLight)
        }
    }

    static func color(_ plainLight: UInt32, _ plainDark: UInt32, _ black: UInt32,
                      blackAlpha: CGFloat = 1, plainDarkAlpha: CGFloat = 1) -> Color {
        Color(uiColor: uiColor(plainLight, plainDark, black,
                               blackAlpha: blackAlpha, plainDarkAlpha: plainDarkAlpha))
    }

    /// 白色叠加层（输入框、未选中 chip）
    static func overlay(_ plainDarkWhite: CGFloat, _ blackWhite: CGFloat) -> Color {
        Color(uiColor: UIColor { trait in
            if isBlack { return UIColor(white: 1, alpha: blackWhite) }
            return UIColor(white: 1, alpha: trait.userInterfaceStyle == .dark ? plainDarkWhite : 0.35)
        })
    }

    static func shadow(_ plain: Double, _ black: Double) -> Color {
        Color(uiColor: UIColor { _ in
            UIColor(white: 0, alpha: isBlack ? black : plain)
        })
    }
}

extension Color {
    static let gunmuPrimary = GunmuTheme.color(0x14367C, 0x6E9BEA, 0xC8A96B)
    /// 主色上的文字/图标：深黑主题是香槟金底，用近黑字
    static let gunmuOnPrimary = GunmuTheme.color(0xFFFFFF, 0xFFFFFF, 0x0B0B0C)
    static let gunmuText = GunmuTheme.color(0x14181F, 0xF2F4F8, 0xF3F1EB)
    static let gunmuSub = GunmuTheme.color(0x6B7280, 0x9BA3B0, 0x8B8880)
    static let gunmuBgTop = GunmuTheme.color(0xF4F7FF, 0x0C0E13, 0x000000)
    static let gunmuBgBottom = GunmuTheme.color(0xE8EFFC, 0x141924, 0x08080A)

    /// 输入框 / 未选中 chip 的底
    static let gunmuField = GunmuTheme.overlay(0.07, 0.055)
    /// 卡片 Input 的描边色
    static let gunmuHairline = GunmuTheme.color(0x14367C, 0x6E9BEA, 0xC8A96B)
    /// 玻璃卡高光描边
    static let gunmuGlassEdge = Color(uiColor: UIColor { _ in
        GunmuTheme.isBlack
            ? UIColor(white: 1, alpha: 0.10)
            : UIColor(white: 1, alpha: 0.20)
    })
    static let gunmuShadow = GunmuTheme.shadow(0.10, 0.60)
}

// MARK: - 背景

/// 整页背景：渐变 + 两团模糊光晕（与离线版 Wave 一致；深黑主题换成纯黑 + 极淡香槟光）
struct GunmuBackground: View {
    var body: some View {
        ZStack {
            LinearGradient(colors: [.gunmuBgTop, .gunmuBgBottom],
                           startPoint: .topLeading, endPoint: .bottomTrailing)
            Circle()
                .fill(Color.gunmuPrimary.opacity(GunmuTheme.isBlack ? 0.06 : 0.10))
                .frame(width: 380, height: 380)
                .blur(radius: 90)
                .offset(x: 120, y: -240)
            Circle()
                .fill((GunmuTheme.isBlack ? Color(hex: 0x6B6250) : Color(hex: 0x7FB2FF))
                        .opacity(GunmuTheme.isBlack ? 0.09 : 0.12))
                .frame(width: 320, height: 320)
                .blur(radius: 100)
                .offset(x: -140, y: 320)
        }
        .ignoresSafeArea()
    }
}

// MARK: - 玻璃

/// 普通形态：半透明材质 + 高光描边。
struct GlassCardModifier: ViewModifier {
    var corner: CGFloat = 22

    func body(content: Content) -> some View {
        content
            .background(.ultraThinMaterial,
                        in: RoundedRectangle(cornerRadius: corner, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: corner, style: .continuous)
                    .strokeBorder(
                        LinearGradient(colors: [.gunmuGlassEdge, .clear],
                                       startPoint: .topLeading, endPoint: .bottomTrailing),
                        lineWidth: 0.9)
            )
            .shadow(color: .gunmuShadow, radius: 16, x: 0, y: 8)
    }
}

extension View {
    /// iOS 26+ 用系统液态玻璃（Liquid Glass），更早的系统退回毛玻璃材质。
    @ViewBuilder
    func gunmuGlass(corner: CGFloat = 22) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            self
                .glassEffect(.regular, in: RoundedRectangle(cornerRadius: corner, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: corner, style: .continuous)
                        .strokeBorder(Color.gunmuGlassEdge, lineWidth: 0.8)
                )
        } else {
            self.modifier(GlassCardModifier(corner: corner))
        }
        #else
        self.modifier(GlassCardModifier(corner: corner))
        #endif
    }
}

// MARK: - 小组件

struct SectionTitle: View {
    let text: String

    var body: some View {
        Text(text)
            .font(.system(size: 13, weight: .semibold))
            .foregroundStyle(Color.gunmuSub)
            .padding(.leading, 4)
    }
}

/// Beta 小标（新增主题、试验功能用）
struct BetaBadge: View {
    var body: some View {
        Text("Beta")
            .font(.system(size: 10, weight: .bold))
            .foregroundStyle(Color.gunmuPrimary)
            .padding(.horizontal, 6)
            .padding(.vertical, 2)
            .background(Capsule().fill(Color.gunmuPrimary.opacity(0.14)))
            .overlay(Capsule().strokeBorder(Color.gunmuPrimary.opacity(0.35), lineWidth: 0.7))
    }
}

/// Wave 的标志性波浪线
struct WaveMark: Shape {
    func path(in rect: CGRect) -> Path {
        let w = rect.width, h = rect.height
        var p = Path()
        p.move(to: CGPoint(x: 0.02 * w, y: 0.64 * h))
        p.addCurve(to: CGPoint(x: 0.26 * w, y: 0.36 * h),
                   control1: CGPoint(x: 0.09 * w, y: 0.64 * h),
                   control2: CGPoint(x: 0.17 * w, y: 0.30 * h))
        p.addCurve(to: CGPoint(x: 0.50 * w, y: 0.64 * h),
                   control1: CGPoint(x: 0.35 * w, y: 0.42 * h),
                   control2: CGPoint(x: 0.41 * w, y: 0.70 * h))
        p.addCurve(to: CGPoint(x: 0.74 * w, y: 0.36 * h),
                   control1: CGPoint(x: 0.59 * w, y: 0.58 * h),
                   control2: CGPoint(x: 0.65 * w, y: 0.30 * h))
        p.addCurve(to: CGPoint(x: 0.98 * w, y: 0.64 * h),
                   control1: CGPoint(x: 0.83 * w, y: 0.42 * h),
                   control2: CGPoint(x: 0.91 * w, y: 0.70 * h))
        return p
    }
}

// MARK: - 交互

/// 震动反馈：跟着设置里的开关走。
enum Haptics {
    /// 成功提示（解析出结果时用）
    static func success() {
        let on = UserDefaults.standard.object(forKey: "wave.haptics") as? Bool ?? true
        guard on else { return }
        UINotificationFeedbackGenerator().notificationOccurred(.success)
    }

    static func tap(_ style: UIImpactFeedbackGenerator.FeedbackStyle = .medium) {
        let on = UserDefaults.standard.object(forKey: "wave.haptics") as? Bool ?? true
        guard on else { return }
        let gen = UIImpactFeedbackGenerator(style: style)
        gen.prepare()
        gen.impactOccurred()
    }
}

/// 主题选项（前三个与离线版同名同值；新增的「深黑」为 Beta 主题）
enum Appearance: String, CaseIterable, Identifiable {
    case system, light, dark, black

    var id: String { rawValue }

    var title: String {
        switch self {
        case .system: return L.t("跟随系统", "System")
        case .light: return L.t("浅色", "Light")
        case .dark: return L.t("深色", "Dark")
        case .black: return L.t("深黑", "Pitch Black")
        }
    }

    /// 选项后面挂 Beta 标
    var isBeta: Bool { self == .black }

    /// 该主题实际使用的界面深浅
    var scheme: ColorScheme? {
        switch self {
        case .light: return .light
        case .dark, .black: return .dark
        case .system: return nil
        }
    }
}
