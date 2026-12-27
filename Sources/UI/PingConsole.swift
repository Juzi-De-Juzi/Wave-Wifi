import SwiftUI
import UIKit
import Foundation

// MARK: - 一行输出

/// 控制台一行：拆成「正文 / 高亮 / 尾巴」三段，分别上色（高亮留给耗时数字）
struct ConsoleLine: Identifiable {
    enum Kind { case cmd, header, reply, timeout, summary, dim }

    let id = UUID()
    var kind: Kind
    var head: String = ""
    var accent: String = ""
    var tail: String = ""
    /// 耗时（毫秒），用来给高亮段挑颜色
    var ms: Double?
}

// MARK: - 终端配色（三套主题各一份，控制台永远保持深底）

extension Color {
    static let termBg = GunmuTheme.color(0x0D1117, 0x07090D, 0x000000)      // 控制台底
    static let termBar = GunmuTheme.color(0x171E29, 0x0D121A, 0x0A0A0B)     // 标题条
    static let termText = GunmuTheme.color(0xE7EBF1, 0xE7EBF1, 0xF3F1EB)    // 正文
    static let termDim = GunmuTheme.color(0x7C8898, 0x6C7888, 0x8B8880)     // 说明/统计
    static let termGreen = GunmuTheme.color(0x4FC17A, 0x4FC17A, 0x8AC79A)   // 快
    static let termAmber = GunmuTheme.color(0xD9A93E, 0xD9A93E, 0xC8A96B)   // 一般
    static let termRed = GunmuTheme.color(0xD8624A, 0xE06A52, 0xC4705C)     // 超时/慢
}

// MARK: - 控制台文案（三种语言各自的输出格式）

/// 这些字符串带插值，走不了 L.t 的静态对照表，所以按语言各写一套。
enum PingText {

    // 命令回显：`› ping www.a.shifen.com -n 4 -p 443`
    static func command(_ host: String, count: Int, port: UInt16) -> String {
        "› ping \(host) -n \(count) -p \(port)"
    }

    /// 第一行："正在 Ping host [ip] 具有 32 字节的数据:"
    static func header(_ host: String, _ ip: String) -> String {
        switch L.current {
        case .zh:   return "正在 Ping \(host) [\(ip)] 具有 32 字节的数据:"
        case .hant: return "正在 Ping \(host) [\(ip)] 具有 32 位元組的資料:"
        case .en:   return "PING \(host) (\(ip)): 32 data bytes"
        }
    }

    /// 回复行前半段："来自 ip 的回复: 字节=32 时间="
    static func replyHead(_ ip: String) -> String {
        switch L.current {
        case .zh:   return "来自 \(ip) 的回复: 字节=32 时间="
        case .hant: return "來自 \(ip) 的回覆: 位元組=32 時間="
        case .en:   return "32 bytes from \(ip): time="
        }
    }

    /// 回复行高亮段："15ms" / "15 ms"
    static func replyAccent(_ ms: Double) -> String {
        let v = "\(Int(ms.rounded()))"
        return L.current == .en ? "\(v) ms" : "\(v)ms"
    }

    /// 回复行尾巴（TTL 拿不到，留 --）
    static func replyTail() -> String {
        switch L.current {
        case .zh:   return " TTL=--"
        case .hant: return " TTL=--"
        case .en:   return " ttl=--"
        }
    }

    /// 超时行
    static func timeout(_ ip: String) -> String {
        switch L.current {
        case .zh:   return "来自 \(ip) 的回复: 请求超时。"
        case .hant: return "來自 \(ip) 的回覆: 要求逾時。"
        case .en:   return "Request timeout from \(ip)"
        }
    }

    /// 无法解析域名
    static func unresolvable(_ host: String) -> String {
        switch L.current {
        case .zh:   return "Ping 请求找不到主机 \(host)。请检查该名称，然后重试。"
        case .hant: return "Ping 要求找不到主機 \(host)。請檢查該名稱，然後重試。"
        case .en:   return "ping: cannot resolve \(host): Unknown host"
        }
    }

    static func summaryHeader(_ ip: String) -> String {
        switch L.current {
        case .zh:   return "\(ip) 的 Ping 统计信息:"
        case .hant: return "\(ip) 的 Ping 統計資訊:"
        case .en:   return "--- \(ip) ping statistics ---"
        }
    }

    /// 统计行 1：已发送 / 已接收 / 丢失
    static func packets(sent: Int, received: Int, loss: Int) -> ConsoleLine {
        let pct = sent == 0 ? 0 : Int((Double(loss) / Double(sent) * 100).rounded())
        switch L.current {
        case .zh:
            return ConsoleLine(kind: .summary, head: "    数据包: 已发送 = ",
                               accent: "\(sent)，已接收 = \(received)，丢失 = \(loss) (\(pct)% 丢失)",
                               tail: "，")
        case .hant:
            return ConsoleLine(kind: .summary, head: "    封包: 已傳送 = ",
                               accent: "\(sent)，已接收 = \(received)，遺失 = \(loss) (\(pct)% 遺失)",
                               tail: "，")
        case .en:
            return ConsoleLine(kind: .summary, head: "",
                               accent: "\(sent) packets transmitted, \(received) received, \(loss) lost (\(pct)% loss)",
                               tail: "")
        }
    }

    /// 统计行 2 + 3：往返时间
    static func rtt(min: Double, avg: Double, max: Double) -> [ConsoleLine] {
        let a = "\(Int(min.rounded()))"
        let b = "\(Int(avg.rounded()))"
        let c = "\(Int(max.rounded()))"
        switch L.current {
        case .zh:
            return [
                ConsoleLine(kind: .summary, head: "往返行程的估计时间(以毫秒为单位):"),
                ConsoleLine(kind: .summary, head: "    最短 = ",
                            accent: "\(a)ms，最长 = \(c)ms，平均 = \(b)ms")
            ]
        case .hant:
            return [
                ConsoleLine(kind: .summary, head: "往返行程的估計時間(以毫秒為單位):"),
                ConsoleLine(kind: .summary, head: "    最短 = ",
                            accent: "\(a)ms，最長 = \(c)ms，平均 = \(b)ms")
            ]
        case .en:
            return [
                ConsoleLine(kind: .summary, head: "round-trip min/avg/max = ",
                            accent: "\(a)/\(b)/\(c) ms")
            ]
        }
    }

    /// 脚注：TTL 为什么是 --
    static func ttlNote() -> String {
        switch L.current {
        case .zh:   return "注：TTL 需要 ICMP，iOS 沙箱不允许发原始包，故显示 --"
        case .hant: return "註：TTL 需要 ICMP，iOS 沙箱不允許傳送原始封包，故顯示 --"
        case .en:   return "Note: TTL needs ICMP, which the iOS sandbox blocks — shown as --"
        }
    }

    /// 空状态
    static func idle() -> String {
        switch L.current {
        case .zh:   return "等待开始检测…"
        case .hant: return "等待開始偵測…"
        case .en:   return "Waiting to start…"
        }
    }
}

// MARK: - 面板

/// Ping 控制台：深色终端样式，逐行流式输出，带光标闪烁与自动滚动
struct PingConsoleView: View {
    let lines: [ConsoleLine]
    let running: Bool
    /// 复制按钮：把整段输出拼成纯文本
    var plainText: String

    @State private var copied = false

    var body: some View {
        VStack(spacing: 0) {
            titleBar
            terminal
        }
        .background(Color.termBg)
        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .strokeBorder(Color(white: 1, opacity: 0.10), lineWidth: 0.8)
        )
        .shadow(color: Color.gunmuShadow, radius: 14, x: 0, y: 8)
    }

    // 标题条：三个小圆点 + ping · wave-wifi + LIVE
    private var titleBar: some View {
        HStack(spacing: 8) {
            HStack(spacing: 5) {
                Circle().fill(Color(hex: 0xFF5F57)).frame(width: 7, height: 7)
                Circle().fill(Color(hex: 0xFEBC2E)).frame(width: 7, height: 7)
                Circle().fill(Color(hex: 0x28C840)).frame(width: 7, height: 7)
            }

            Text("ping — wave-wifi")
                .font(.system(size: 10.5, design: .monospaced))
                .foregroundStyle(Color.termDim)

            Spacer(minLength: 6)

            if running {
                HStack(spacing: 4) {
                    Circle()
                        .fill(Color.termGreen)
                        .frame(width: 5, height: 5)
                    Text(L.t("实时", "live").uppercased())
                        .font(.system(size: 9, weight: .bold, design: .monospaced))
                        .foregroundStyle(Color.termGreen)
                }
                .padding(.horizontal, 6)
                .padding(.vertical, 2.5)
                .background(Capsule().fill(Color.termGreen.opacity(0.14)))
            }

            Button {
                UIPasteboard.general.string = plainText
                Haptics.tap(.light)
                copied = true
                DispatchQueue.main.asyncAfter(deadline: .now() + 1.4) { copied = false }
            } label: {
                Image(systemName: copied ? "checkmark" : "doc.on.doc")
                    .font(.system(size: 10.5, weight: .medium))
                    .foregroundStyle(copied ? Color.termGreen : Color.termDim)
                    .frame(width: 22, height: 20)
            }
            .buttonStyle(.plain)
            .disabled(lines.isEmpty)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 9)
        .background(Color.termBar)
        .overlay(alignment: .bottom) {
            Rectangle()
                .fill(Color(white: 1, opacity: 0.07))
                .frame(height: 0.8)
        }
    }

    // 正文：等宽字体、逐行出现、自动滚到底
    private var terminal: some View {
        ScrollViewReader { proxy in
            ScrollView(.vertical, showsIndicators: false) {
                VStack(alignment: .leading, spacing: 3) {
                    if lines.isEmpty {
                        text(PingText.idle(), Color.termDim)
                    }
                    ForEach(lines) { line in
                        body(for: line)
                    }
                    cursorRow
                        .id("console-bottom")
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 12)
                .padding(.vertical, 11)
            }
            .frame(height: 226)
            .onChange(of: lines.count) { _ in
                withAnimation(.easeOut(duration: 0.18)) {
                    proxy.scrollTo("console-bottom", anchor: .bottom)
                }
            }
            .onAppear {
                proxy.scrollTo("console-bottom", anchor: .bottom)
            }
        }
    }

    private var cursorRow: some View {
        TimelineView(.periodic(from: .now, by: 0.55)) { ctx in
            let on = Int(ctx.date.timeIntervalSince1970 / 0.55) % 2 == 0
            HStack(spacing: 4) {
                if running && !on {
                    Color.clear.frame(width: 6, height: 13)
                } else {
                    RoundedRectangle(cornerRadius: 1, style: .continuous)
                        .fill(running ? Color.termGreen : Color.termDim.opacity(0.5))
                        .frame(width: 6, height: 13)
                }
            }
            .padding(.top, 1)
        }
    }

    // 按 kind 上色
    @ViewBuilder
    private func body(for line: ConsoleLine) -> some View {
        switch line.kind {
        case .cmd:
            text(line.head, Color.termDim)
        case .header:
            text(line.head, Color.termText)
        case .reply:
            (
                Text(line.head).foregroundColor(Color.termText)
                + Text(line.accent).foregroundColor(accent(for: line.ms))
                + Text(line.tail).foregroundColor(Color.termDim)
            )
            .font(.system(size: 11.5, design: .monospaced))
            .fixedSize(horizontal: false, vertical: true)
        case .timeout:
            text(line.head, Color.termRed)
        case .summary:
            (
                Text(line.head).foregroundColor(Color.termDim)
                + Text(line.accent).foregroundColor(Color.termText)
                + Text(line.tail).foregroundColor(Color.termDim)
            )
            .font(.system(size: 11.5, design: .monospaced))
            .fixedSize(horizontal: false, vertical: true)
        case .dim:
            text(line.head, Color.termDim)
        }
    }

    private func text(_ s: String, _ color: Color) -> some View {
        Text(s)
            .font(.system(size: 11.5, design: .monospaced))
            .foregroundStyle(color)
            .fixedSize(horizontal: false, vertical: true)
    }

    /// 耗时数字的颜色：<60 绿、<150 琥珀、其余红
    private func accent(for ms: Double?) -> Color {
        guard let ms = ms else { return Color.termDim }
        if ms < 60 { return Color.termGreen }
        if ms < 150 { return Color.termAmber }
        return Color.termRed
    }
}
