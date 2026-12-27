import SwiftUI
import UIKit
import Foundation

/// Ping 网络检测：输入域名或 IP，跑 4 次 TCP 握手，给出延迟、抖动、丢包
struct PingToolView: View {
    @State private var input = ""
    @State private var port: UInt16 = 443
    @State private var count = 4
    @State private var running = false
    @State private var samples: [Double?] = []
    @State private var startedAt: Date?
    @State private var console: [ConsoleLine] = []

    private let pinger = TCPPinger()

    private var consoleText: String {
        console.map { $0.head + $0.accent + $0.tail }.joined(separator: "\n")
    }

    private var stats: (min: Double, avg: Double, max: Double, loss: Int)? {
        let ok = samples.compactMap { $0 }
        guard !ok.isEmpty else { return nil }
        let loss = samples.count - ok.count
        return (ok.min() ?? 0, ok.reduce(0, +) / Double(ok.count), ok.max() ?? 0, loss)
    }

    private var bandColor: Color {
        guard let s = stats else { return .gunmuSub }
        if s.avg < 60 { return Color(hex: 0x57C785) }
        if s.avg < 150 { return Color(hex: 0xE7B84B) }
        return Color(hex: 0xD8624A)
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                header

                VStack(alignment: .leading, spacing: 10) {
                    HStack(spacing: 8) {
                        Image(systemName: "globe")
                            .font(.system(size: 11, weight: .semibold))
                            .foregroundStyle(Color.gunmuPrimary)
                            .frame(width: 20, height: 20)
                            .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                        Text(L.t("网址或 IP", "Host or IP"))
                            .font(.system(size: 13, weight: .medium))
                            .foregroundStyle(Color.gunmuSub)
                        Spacer()
                        Text(L.t("联网", "Online"))
                            .font(.system(size: 10, weight: .bold))
                            .foregroundStyle(Color.gunmuPrimary)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .background(Capsule().fill(Color.gunmuPrimary.opacity(0.14)))
                    }

                    HStack(spacing: 10) {
                        Image(systemName: "network")
                            .font(.system(size: 13))
                            .foregroundStyle(Color.gunmuSub)
                        TextField("example.com / 1.1.1.1", text: $input)
                            .font(.system(size: 16, design: .monospaced))
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                            .keyboardType(.URL)
                            .foregroundStyle(Color.gunmuText)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 13)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.gunmuField)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(Color.gunmuPrimary.opacity(0.16), lineWidth: 1)
                    )
                }
                .padding(14)
                .frame(maxWidth: .infinity, alignment: .leading)
                .gunmuGlass(corner: 18)

                optionCard

                Button {
                    hideKeyboard()
                    start()
                } label: {
                    HStack(spacing: 7) {
                        if running {
                            ProgressView().tint(Color.gunmuOnPrimary)
                        } else {
                            Image(systemName: "dot.radiowaves.left.and.right")
                                .font(.system(size: 13, weight: .semibold))
                        }
                        Text(running ? L.t("正在检测…", "Pinging…") : L.t("开始 Ping", "Start Ping"))
                            .font(.system(size: 16, weight: .semibold))
                    }
                    .foregroundStyle(Color.gunmuOnPrimary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 15)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(Color.gunmuPrimary.opacity(running ? 0.55 : 1))
                    )
                    .shadow(color: Color.gunmuPrimary.opacity(0.28), radius: 12, x: 0, y: 6)
                }
                .buttonStyle(.plain)
                .disabled(running)

                if !console.isEmpty {
                    PingConsoleView(lines: console, running: running, plainText: consoleText)
                }

                if !samples.isEmpty || running {
                    resultCard
                }

                Text(L.t("iOS 不允许发送原始 ICMP 包，这里用 TCP 握手耗时（443/80）当 ping 值；结果取决于本机网络与目标端口是否开放。",
                         "iOS blocks raw ICMP, so this measures the TCP handshake (443/80) instead; results depend on your network and whether the port is open."))
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuSub)
                    .lineSpacing(3)
                    .padding(.horizontal, 4)
            }
            .padding(.horizontal, 16)
            .padding(.top, 10)
            .padding(.bottom, 36)
        }
        .background(GunmuBackground())
        .navigationTitle(L.t("Ping 网络检测", "Ping"))
        .navigationBarTitleDisplayMode(.inline)
        .scrollDismissesKeyboard(.interactively)
    }

    // MARK: 顶部

    private var header: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity(0.14))
                Image(systemName: "dot.radiowaves.left.and.right")
                    .font(.system(size: 24))
                    .foregroundStyle(Color.gunmuPrimary)
            }
            .frame(width: 56, height: 56)

            VStack(alignment: .leading, spacing: 4) {
                Text(L.t("Ping 网络检测", "Ping"))
                    .font(.system(size: 18, weight: .bold))
                    .foregroundStyle(Color.gunmuText)
                Text(L.t("域名或 IP 的连通性与延迟", "Reachability and latency"))
                    .font(.system(size: 12))
                    .foregroundStyle(Color.gunmuSub)
            }
            Spacer(minLength: 0)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 20)
    }

    // MARK: 端口 / 次数

    private var optionCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: "slider.horizontal.3")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .frame(width: 20, height: 20)
                    .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                Text(L.t("端口与次数", "Port & count"))
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach([UInt16(443), UInt16(80), UInt16(22), UInt16(53)], id: \.self) { p in
                        chip("\(p)", selected: port == p) { port = p }
                    }
                    Divider().frame(height: 18)
                    ForEach([2, 4, 6, 8], id: \.self) { n in
                        chip("×\(n)", selected: count == n) { count = n }
                    }
                }
                .padding(.vertical, 2)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    private func chip(_ text: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button {
            Haptics.tap(.light)
            action()
        } label: {
            Text(text)
                .font(.system(size: 13, weight: .medium))
                .foregroundStyle(selected ? Color.gunmuOnPrimary : Color.gunmuText)
                .padding(.horizontal, 15)
                .padding(.vertical, 9)
                .background(
                    RoundedRectangle(cornerRadius: 13, style: .continuous)
                        .fill(selected ? Color.gunmuPrimary : Color.gunmuField)
                )
        }
        .buttonStyle(.plain)
    }

    // MARK: 结果

    private var resultCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Text(L.t("结果", "Result"))
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
                if running {
                    Text(L.t("检测中…", "running…"))
                        .font(.system(size: 11))
                        .foregroundStyle(Color.gunmuSub)
                }
            }

            if let s = stats {
                HStack(alignment: .firstTextBaseline, spacing: 6) {
                    Text(String(format: "%.0f", s.avg))
                        .font(.system(size: 46, weight: .bold, design: .rounded))
                        .monospacedDigit()
                        .foregroundStyle(bandColor)
                    Text("ms")
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundStyle(Color.gunmuSub)
                    Spacer()
                    Text(qualityText(s))
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(bandColor)
                }
            } else if running {
                Text(L.t("等待第一个响应…", "waiting for the first reply…"))
                    .font(.system(size: 13))
                    .foregroundStyle(Color.gunmuSub)
            } else {
                Text(L.t("全部超时：目标不可达，或该端口没开放", "All timed out — host unreachable or port closed"))
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Color(hex: 0xD8624A))
            }

            // 每次探测一根竖条
            HStack(alignment: .bottom, spacing: 8) {
                ForEach(Array(samples.enumerated()), id: \.offset) { _, v in
                    VStack(spacing: 6) {
                        RoundedRectangle(cornerRadius: 4, style: .continuous)
                            .fill(v == nil ? Color.gunmuSub.opacity(0.22) : bandColor.opacity(0.85))
                            .frame(height: barHeight(v))
                        Text(v == nil ? "×" : String(format: "%.0f", v!))
                            .font(.system(size: 10, weight: .medium, design: .rounded))
                            .monospacedDigit()
                            .foregroundStyle(Color.gunmuSub)
                    }
                    .frame(maxWidth: .infinity)
                }
            }
            .frame(height: 96, alignment: .bottom)

            if let s = stats {
                HStack(spacing: 8) {
                    statChip(L.t("最小", "min"), String(format: "%.0f ms", s.min))
                    statChip(L.t("最大", "max"), String(format: "%.0f ms", s.max))
                    statChip(L.t("丢包", "loss"), "\(s.loss)/\(samples.count)")
                }
            }

            if startedAt != nil {
                Text("\(input.trimmingCharacters(in: .whitespaces)) · TCP \(port)")
                    .font(.system(size: 11, design: .monospaced))
                    .foregroundStyle(Color.gunmuSub)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 20)
    }

    private func barHeight(_ v: Double?) -> CGFloat {
        guard let v = v else { return 10 }
        let capped = min(v, 500)
        return max(14, CGFloat(capped / 500) * 70)
    }

    private func statChip(_ label: String, _ value: String) -> some View {
        VStack(spacing: 2) {
            Text(value)
                .font(.system(size: 13, weight: .semibold, design: .rounded))
                .monospacedDigit()
                .foregroundStyle(Color.gunmuText)
            Text(label)
                .font(.system(size: 10))
                .foregroundStyle(Color.gunmuSub)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 8)
        .background(
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(Color.gunmuField)
        )
    }

    private func qualityText(_ s: (min: Double, avg: Double, max: Double, loss: Int)) -> String {
        if s.loss > 0 { return L.t("有丢包", "packet loss") }
        if s.avg < 60 { return L.t("很快", "fast") }
        if s.avg < 150 { return L.t("一般", "fair") }
        return L.t("较慢", "slow")
    }

    // MARK: 逻辑

    private func start() {
        let parsed = PingInput.hostAndPort(input)
        let host = parsed.host
        guard !host.isEmpty else {
            samples = []
            console = [ConsoleLine(kind: .timeout,
                                   head: L.t("请先输入网址或 IP", "Enter a host or IP first"))]
            return
        }
        let usePort = parsed.port ?? port
        running = true
        samples = Array(repeating: nil, count: count)
        startedAt = Date()
        Haptics.tap()

        // 控制台：先回显命令，再逐行流式输出探测结果
        console = [ConsoleLine(kind: .cmd,
                               head: PingText.command(host, count: count, port: usePort))]
        var results: [Double?] = Array(repeating: nil, count: count)

        PingResolver.resolve(host) { ip in
            let shown = ip ?? host
            if ip == nil {
                console.append(ConsoleLine(kind: .timeout, head: PingText.unresolvable(host)))
            }
            console.append(ConsoleLine(kind: .header, head: PingText.header(host, shown)))

            pinger.run(host: host, port: usePort, count: count, timeout: 2.0,
                       each: { i, ms in
                if i < samples.count { samples[i] = ms }
                if i < results.count { results[i] = ms }
                if let ms = ms {
                    console.append(ConsoleLine(kind: .reply,
                                               head: PingText.replyHead(shown),
                                               accent: PingText.replyAccent(ms),
                                               tail: PingText.replyTail(),
                                               ms: ms))
                } else {
                    console.append(ConsoleLine(kind: .timeout, head: PingText.timeout(shown)))
                }
            }, done: {
                let ok = results.compactMap { $0 }
                console.append(ConsoleLine(kind: .dim, head: ""))
                console.append(ConsoleLine(kind: .summary, head: PingText.summaryHeader(shown)))
                console.append(PingText.packets(sent: results.count, received: ok.count,
                                                loss: results.count - ok.count))
                if !ok.isEmpty {
                    console.append(contentsOf: PingText.rtt(min: ok.min() ?? 0,
                                                            avg: ok.reduce(0, +) / Double(ok.count),
                                                            max: ok.max() ?? 0))
                }
                console.append(ConsoleLine(kind: .dim, head: PingText.ttlNote()))
                running = false
                Haptics.tap(.light)
            })
        }
    }
}
