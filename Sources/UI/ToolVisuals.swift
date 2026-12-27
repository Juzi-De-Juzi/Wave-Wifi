import SwiftUI
import UIKit

// MARK: - 结果面板（图像化）

/// 不同工具给不同类型的「图形化结果」
enum ToolVisual {
    case totp, bmi, color, resistor, password, sleep, generic

    static func of(_ id: String) -> ToolVisual {
        switch id {
        case "21": return .totp
        case "9": return .bmi
        case "18": return .color
        case "5": return .resistor
        case "23": return .password
        case "1": return .sleep
        default: return .generic
        }
    }
}

struct ResultPanel: View {
    let def: ToolDef
    let result: String
    let texts: [String]
    let choices: [Int]
    /// 由父视图的秒级计时器驱动，圆环才能跟着一起走
    let now: Date

    @State private var copied = false

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 8) {
                Text(L.t("结果", "Result"))
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
                Button {
                    UIPasteboard.general.string = result
                    copied = true
                    Haptics.tap(.light)
                    DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) { copied = false }
                } label: {
                    Label(copied ? L.t("已复制", "Copied") : L.t("复制", "Copy"),
                          systemImage: copied ? "checkmark" : "doc.on.doc")
                        .font(.system(size: 12))
                        .foregroundStyle(Color.gunmuPrimary)
                }
                .buttonStyle(.plain)
            }

            switch ToolVisual.of(def.id) {
            case .totp:
                if result.contains("失败") {
                    KeyValueList(text: result, hero: false)
                } else {
                    TotpRing(key: texts.first ?? "", now: now)
                }
            case .bmi:
                BmiGauge(result: result)
            case .color:
                ColorBoard(result: result)
            case .resistor:
                ResistorGraphic(result: result, choices: choices)
            case .password:
                PasswordBoard(result: result)
            case .sleep:
                SleepTimeline(result: result)
            case .generic:
                KeyValueList(text: result, hero: true)
            }

            // 图形里已经表达的数值不再重复列一遍（TOTP 只留圆环、密码只留密码+强度条）
            if ToolVisual.of(def.id) != .generic,
               ToolVisual.of(def.id) != .totp,
               ToolVisual.of(def.id) != .password {
                Divider().opacity(0.3)
                KeyValueList(text: result, hero: false)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 20)
    }
}

// MARK: - 通用：大数字 + 键值行

struct KeyValueList: View {
    let text: String
    var hero: Bool = true

    private var lines: [String] {
        text.components(separatedBy: "\n").map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
    }

    /// 只有「一行、够短、没有冒号」才当成大数字展示
    private var heroLine: String? {
        guard hero, lines.count == 1, let l = lines.first, l.count <= 18,
              !l.contains("："), !l.contains(":") else { return nil }
        return l
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 7) {
            if let h = heroLine {
                Text(h)
                    .font(.system(size: h.count <= 8 ? 44 : 30, weight: .semibold, design: .rounded))
                    .foregroundStyle(Color.gunmuText)
                    .minimumScaleFactor(0.5)
                    .lineLimit(2)
                    .monospacedDigit()
                    .frame(maxWidth: .infinity, alignment: .leading)
            }

            ForEach(Array(lines.enumerated()), id: \.offset) { _, line in
                if line == heroLine { EmptyView() }
                else if let r = line.range(of: "：") {
                    HStack(alignment: .firstTextBaseline, spacing: 10) {
                        Text(String(line[line.startIndex..<r.lowerBound]))
                            .font(.system(size: 12))
                            .foregroundStyle(Color.gunmuSub)
                            .frame(width: 108, alignment: .leading)
                        Text(String(line[r.upperBound...]))
                            .font(.system(size: 15, weight: .medium))
                            .foregroundStyle(Color.gunmuText)
                            .textSelection(.enabled)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .monospacedDigit()
                    }
                    .padding(.vertical, 2)
                } else {
                    Text(line)
                        .font(.system(size: 14, design: .monospaced))
                        .foregroundStyle(Color.gunmuText)
                        .textSelection(.enabled)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
        }
    }
}

// MARK: - TOTP：大圆环倒计时

struct TotpRing: View {
    let key: String
    let now: Date

    var body: some View {
        let pair = Engine.totpCode(key: key, at: now.timeIntervalSince1970)
        let code = pair?.0 ?? "------"
        let left = pair?.1 ?? 0
        let frac = CGFloat(left) / 30.0

        return VStack(spacing: 12) {
            ZStack {
                Circle()
                    .stroke(Color.gunmuPrimary.opacity(0.12), lineWidth: 12)
                Circle()
                    .trim(from: 0, to: max(0.01, frac))
                    .stroke(
                        AngularGradient(colors: [Color.gunmuPrimary.opacity(0.55), Color.gunmuPrimary],
                                        center: .center),
                        style: StrokeStyle(lineWidth: 12, lineCap: .round)
                    )
                    .rotationEffect(.degrees(-90))
                    .animation(.linear(duration: 0.9), value: left)

                VStack(spacing: 4) {
                    Text(pair == nil ? "----" : chunked(code))
                        .font(.system(size: 34, weight: .semibold, design: .rounded))
                        .monospacedDigit()
                        .foregroundStyle(Color.gunmuText)
                        .minimumScaleFactor(0.6)
                        .lineLimit(1)
                    HStack(spacing: 3) {
                        Text("\(left)")
                            .font(.system(size: 15, weight: .semibold, design: .rounded))
                            .monospacedDigit()
                        Text(L.t("秒后刷新", "s to refresh"))
                            .font(.system(size: 10))
                    }
                    .foregroundStyle(Color.gunmuSub)
                }
                .padding(26)
            }
            .frame(width: 208, height: 208)
            .onTapGesture {
                UIPasteboard.general.string = code
                Haptics.tap(.light)
            }

            Text(pair == nil
                 ? L.t("填一个 Base32 密钥，例如 JBSWY3DPEHPK3PXP", "Enter a Base32 secret, e.g. JBSWY3DPEHPK3PXP")
                 : L.t("点圆环复制验证码，每 30 秒自动刷新", "Tap the ring to copy; refreshes every 30 s"))
                .font(.system(size: 11))
                .foregroundStyle(Color.gunmuSub)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
        }
        .frame(maxWidth: .infinity)
    }

    /// 123456 → 123 456
    private func chunked(_ s: String) -> String {
        guard s.count == 6 else { return s }
        let i = s.index(s.startIndex, offsetBy: 3)
        return s[..<i] + " " + s[i...]
    }
}

// MARK: - BMI 量表

struct BmiGauge: View {
    let result: String

    private var value: Double? {
        guard let r = result.range(of: "BMI：") else { return nil }
        let rest = result[r.upperBound...]
        let digits = rest.prefix { $0.isNumber || $0 == "." }
        return Double(digits)
    }

    private var label: String {
        guard let r = result.range(of: "（"), let e = result.range(of: "）") else { return "" }
        return String(result[r.upperBound..<e.lowerBound])
    }

    var body: some View {
        let v = value ?? 0
        let t = CGFloat(min(1, max(0, (v - 14) / (36 - 14))))

        return VStack(spacing: 10) {
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text(value == nil ? "--" : String(format: "%.1f", v))
                    .font(.system(size: 46, weight: .bold, design: .rounded))
                    .monospacedDigit()
                    .foregroundStyle(Color.gunmuText)
                Text(label)
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(bandColor(v))
                Spacer()
            }

            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    LinearGradient(colors: [Color(hex: 0x5BA8E5), Color(hex: 0x57C785),
                                            Color(hex: 0xE7B84B), Color(hex: 0xD8624A)],
                                   startPoint: .leading, endPoint: .trailing)
                        .frame(height: 12)
                        .clipShape(Capsule())
                        .opacity(0.85)

                    Rectangle()
                        .fill(Color.gunmuText)
                        .frame(width: 3, height: 26)
                        .offset(x: geo.size.width * t - 1.5, y: -7)
                }
                .frame(height: 12)
            }
            .frame(height: 12)

            HStack {
                Text("18.5").font(.system(size: 10)).foregroundStyle(Color.gunmuSub)
                Spacer()
                Text("24").font(.system(size: 10)).foregroundStyle(Color.gunmuSub)
                Spacer()
                Text("28").font(.system(size: 10)).foregroundStyle(Color.gunmuSub)
            }
        }
    }

    private func bandColor(_ v: Double) -> Color {
        if v == 0 { return .gunmuSub }
        if v < 18.5 { return Color(hex: 0x5BA8E5) }
        if v < 24 { return Color(hex: 0x57C785) }
        if v < 28 { return Color(hex: 0xE7B84B) }
        return Color(hex: 0xD8624A)
    }
}

// MARK: - 颜色工具：色板

struct ColorBoard: View {
    let result: String

    private var hexes: [String] {
        var out: [String] = []
        var i = result.startIndex
        while i < result.endIndex {
            if result[i] == "#" {
                let j = result.index(i, offsetBy: 7, limitedBy: result.endIndex) ?? result.endIndex
                let s = String(result[i..<j])
                let body = s.dropFirst()
                if body.count == 6, body.allSatisfy({ $0.isHexDigit }) { out.append(s.uppercased()) }
                i = j
            } else {
                i = result.index(after: i)
            }
        }
        return out.isEmpty ? [result] : out
    }

    var body: some View {
        let list = hexes
        return VStack(spacing: 10) {
            HStack(spacing: 10) {
                ForEach(Array(list.prefix(5).enumerated()), id: \.offset) { _, h in
                    VStack(spacing: 6) {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(color(h))
                            .frame(height: 68)
                            .overlay(
                                RoundedRectangle(cornerRadius: 14, style: .continuous)
                                    .strokeBorder(Color.gunmuGlassEdge, lineWidth: 0.8)
                            )
                        Text(h.hasPrefix("#") ? String(h.dropFirst()) : (h.hasPrefix("HEX ") ? String(h.dropFirst(4)) : h))
                            .font(.system(size: 10, weight: .medium, design: .monospaced))
                            .foregroundStyle(Color.gunmuSub)
                            .lineLimit(1)
                            .minimumScaleFactor(0.8)
                    }
                    .contentShape(Rectangle())
                    .onTapGesture {
                        UIPasteboard.general.string = h
                        Haptics.tap(.light)
                    }
                }
            }
        }
    }

    private func color(_ hex: String) -> Color {
        var s = hex.trimmingCharacters(in: .whitespaces)
        if s.hasPrefix("HEX ") { s = String(s.dropFirst(4)) }
        s = s.replacingOccurrences(of: "#", with: "")
        if s.count != 6, let v = Int(s, radix: 16) { return Color(hex: UInt32(v)) }
        if let v = Int(s, radix: 16), s.count == 6 { return Color(hex: UInt32(v)) }
        return Color.gunmuPrimary.opacity(0.25)
    }
}

// MARK: - 电阻色环

struct ResistorGraphic: View {
    let result: String
    let choices: [Int]

    private let names = ["黑", "棕", "红", "橙", "黄", "绿", "蓝", "紫", "灰", "白"]
    private let tolerances = ["金 5%", "银 10%", "棕 1%", "红 2%"]

    private func bandColor(_ index: Int) -> Color {
        let list = choices
        guard index < list.count else { return Color.gunmuSub.opacity(0.3) }
        let i = list[index]
        if index < 3 {
            let hex: [UInt32] = [0x1E1E1E, 0x8B5A2B, 0xD03A31, 0xE08A2E, 0xE9C131,
                                 0x3F9B52, 0x2F6BC4, 0x8B5CA8, 0x8C8C8C, 0xF0F0F0]
            return Color(hex: hex[max(0, min(9, i))])
        } else {
            let hex: [UInt32] = [0xC9A227, 0xBFC3C7, 0x8B5A2B, 0xD03A31]
            return Color(hex: hex[max(0, min(3, i))])
        }
    }

    var body: some View {
        VStack(spacing: 12) {
            GeometryReader { geo in
                let w = geo.size.width
                let bodyW = w * 0.72
                let x0 = (w - bodyW) / 2
                ZStack(alignment: .leading) {
                    // 引脚
                    Rectangle().fill(Color.gunmuSub.opacity(0.5))
                        .frame(width: x0, height: 3)
                    Rectangle().fill(Color.gunmuSub.opacity(0.5))
                        .frame(width: x0, height: 3)
                        .offset(x: x0 + bodyW)

                    // 电阻本体
                    RoundedRectangle(cornerRadius: 9, style: .continuous)
                        .fill(Color(hex: 0xD9CBA9))
                        .frame(width: bodyW, height: 44)
                        .offset(x: x0)
                        .overlay(
                            RoundedRectangle(cornerRadius: 9, style: .continuous)
                                .strokeBorder(Color.black.opacity(0.12), lineWidth: 0.6)
                                .frame(width: bodyW, height: 44)
                                .offset(x: x0)
                        )

                    // 四道色环
                    ForEach(0..<4, id: \.self) { i in
                        let offsets: [CGFloat] = [0.18, 0.32, 0.46, 0.80]
                        RoundedRectangle(cornerRadius: 3, style: .continuous)
                            .fill(bandColor(i))
                            .frame(width: 13, height: 44)
                            .offset(x: x0 + bodyW * offsets[i] - 6.5)
                            .overlay(
                                Rectangle().fill(Color.black.opacity(0.12))
                                    .frame(width: 0.6, height: 44)
                                    .offset(x: x0 + bodyW * offsets[i] + 6.6)
                            )
                    }
                }
            }
            .frame(height: 46)

            Text(bandNames)
                .font(.system(size: 11))
                .foregroundStyle(Color.gunmuSub)
        }
    }

    private var bandNames: String {
        var parts: [String] = []
        for i in 0..<4 {
            guard i < choices.count else { continue }
            if i < 3 {
                parts.append(names[max(0, min(9, choices[i]))])
            } else {
                parts.append(tolerances[max(0, min(3, choices[i]))])
            }
        }
        return parts.joined(separator: " · ")
    }
}

// MARK: - 密码强度

struct PasswordBoard: View {
    let result: String

    private var firstLine: String {
        result.components(separatedBy: "\n").first?.trimmingCharacters(in: .whitespaces) ?? ""
    }

    private var level: String {
        for k in ["很弱", "弱", "中等", "强", "很强"] where result.contains("强度：\(k)") {
            return k
        }
        return ""
    }

    private var score: Int {
        switch level {
        case "很弱": return 1
        case "弱": return 2
        case "中等": return 3
        case "强": return 4
        case "很强": return 5
        default: return 0
        }
    }

    private var color: Color {
        switch score {
        case 1, 2: return Color(hex: 0xD8624A)
        case 3: return Color(hex: 0xE7B84B)
        case 4, 5: return Color(hex: 0x57C785)
        default: return Color.gunmuSub
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            if !firstLine.isEmpty, !firstLine.contains("：") {
                Text(firstLine)
                    .font(.system(size: 22, weight: .semibold, design: .monospaced))
                    .foregroundStyle(Color.gunmuText)
                    .lineLimit(3)
                    .minimumScaleFactor(0.5)
                    .textSelection(.enabled)
            }

            HStack(spacing: 6) {
                ForEach(1...5, id: \.self) { i in
                    RoundedRectangle(cornerRadius: 3, style: .continuous)
                        .fill(i <= score ? color : Color.gunmuSub.opacity(0.22))
                        .frame(height: 8)
                }
            }

            HStack(spacing: 8) {
                Text(level.isEmpty ? L.t("未评估", "Not rated") : level)
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(color)
                Text(entropyText)
                    .font(.system(size: 12))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
            }
        }
    }

    private var entropyText: String {
        guard let r = result.range(of: "约 "), let e = result.range(of: " bit") else { return "" }
        return "\(result[r.upperBound..<e.lowerBound]) bit"
    }
}

// MARK: - 睡眠周期时间轴

struct SleepTimeline: View {
    let result: String

    private struct Row {
        let cycles: Int
        let time: String
    }

    private var rows: [Row] {
        var out: [Row] = []
        for line in result.components(separatedBy: "\n") {
            guard line.contains("个周期"), let r = line.range(of: "→ ") else { continue }
            let n = Int(line.prefix { $0.isNumber }) ?? 0
            var t = String(line[r.upperBound...])
            if let cut = t.range(of: "入睡") { t = String(t[t.startIndex..<cut.lowerBound]) }
            out.append(Row(cycles: n, time: t.trimmingCharacters(in: .whitespaces)))
        }
        return out
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ForEach(Array(rows.enumerated()), id: \.offset) { _, row in
                HStack(spacing: 10) {
                    ZStack {
                        Capsule().fill(Color.gunmuPrimary.opacity(0.16))
                            .frame(width: CGFloat(row.cycles) * 26, height: 26)
                        Text("\(row.cycles) × 90m")
                            .font(.system(size: 10, weight: .semibold))
                            .foregroundStyle(Color.gunmuPrimary)
                    }
                    .frame(width: 156, alignment: .leading)

                    Text(row.time)
                        .font(.system(size: 20, weight: .semibold, design: .rounded))
                        .monospacedDigit()
                        .foregroundStyle(Color.gunmuText)
                    Spacer()
                    Text(String(format: "%.1fh", Double(row.cycles) * 1.5))
                        .font(.system(size: 11))
                        .foregroundStyle(Color.gunmuSub)
                }
            }
        }
    }
}
