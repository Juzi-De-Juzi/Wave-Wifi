import SwiftUI
import PhotosUI
import UIKit
import CoreImage
import Vision

// MARK: - 解析结果

/// 光遇身高：官方「外观二维码」里带着角色的身高值 H 与体型值 S。
/// 换算公式（与社区通用算法一致，数字越小角色越高）：
///   当前 = 7.6 − 8.3·S − 3·H
///   最高 = 7.6 − 8.3·S − 6     最矮 = 7.6 − 8.3·S + 6
struct SkyHeightResult: Equatable {
    let h: Double
    let s: Double

    var current: Double { 7.6 - 8.3 * s - 3 * h }
    var tallest: Double { 7.6 - 8.3 * s - 6 }
    var shortest: Double { 7.6 - 8.3 * s + 6 }

    /// 当前身高在可重塑区间里的位置：0% = 最矮、100% = 最高（越靠右越高）
    var heightPercent: Double {
        let span = shortest - tallest
        guard span > 0.001 else { return 50 }
        return min(max((shortest - current) / span, 0), 1) * 100
    }

    var valid: Bool { current >= -1 && current <= 15 }
}

// MARK: - 解析器

enum SkyHeightParseError: Error {
    case notLink     // 里面根本没有外观二维码
    case badBase64   // 有链接但数据没复制全 / 解不开
    case noData      // 解开了，但没有身高字段
}

enum SkyHeightParser {

    /// 从「sky.thatg.co/o=…」链接、二维码原文或扫码结果里取值
    static func parse(_ raw: String) -> Result<SkyHeightResult, SkyHeightParseError> {
        // 链接经常被换行、被复制带空格，先全部去掉
        var text = raw
            .replacingOccurrences(of: " ", with: "")
            .replacingOccurrences(of: "\n", with: "")
            .replacingOccurrences(of: "\r", with: "")
            .replacingOccurrences(of: "\t", with: "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else { return .failure(.notLink) }

        // 1) 定位 base64 段：优先内嵌的 body 标记，其次 o= 之后
        if let r = text.range(of: "ImJvZHki") {
            text = String(text[r.lowerBound...])
        } else if let r = text.range(of: "o=") {
            text = String(text[r.upperBound...])
        } else {
            return .failure(.notLink)
        }
        text = text.trimmingCharacters(in: CharacterSet(charactersIn: "\"'”’>},;)"))

        // 2) base64url → base64，遇非 base64 字符就截断（有的人会连着前后文一起复制）
        var b64 = text
            .replacingOccurrences(of: "-", with: "+")
            .replacingOccurrences(of: "_", with: "/")
        if let cut = b64.firstIndex(where: { !isBase64Char($0) }) {
            b64 = String(b64[..<cut])
        }
        let pad = b64.count % 4
        if pad > 0 { b64 += String(repeating: "=", count: 4 - pad) }

        guard b64.count >= 8,
              let data = Data(base64Encoded: b64, options: .ignoreUnknownCharacters),
              !data.isEmpty else { return .failure(.badBase64) }

        // 3) 数据里混着二进制片段（0x94 之类），严格 UTF-8 会直接解成 nil，
        //    所以用宽松解码：非法字节替换掉，ASCII 部分原样保留 —— 照旧能抓到 height / scale
        let payload = String(decoding: data, as: UTF8.self)
        guard !payload.isEmpty else { return .failure(.noData) }

        // 4) 身高值：eigh(t) 之后第一个数字
        guard let hr = payload.range(of: "eigh", options: .caseInsensitive),
              let h = firstNumber(String(payload[hr.upperBound...])) else { return .failure(.noData) }

        // 5) 体型值：scale 之后第一个带小数的数；没有小数就取 ≥1000 的整数按 1e9 归一
        guard let sr = payload.range(of: "scale", options: .caseInsensitive) else { return .failure(.noData) }
        let tail = String(payload[sr.upperBound...])
        var s: Double?
        if let decimal = firstDecimal(tail) {
            s = decimal
        } else if let big = firstNumber(tail), abs(big) >= 1000 {
            s = big / 1_000_000_000.0
        }
        guard let scale = s else { return .failure(.noData) }

        let result = SkyHeightResult(h: h, s: scale)
        return result.valid ? .success(result) : .failure(.noData)
    }

    private static func isBase64Char(_ c: Character) -> Bool {
        c.isLetter || c.isNumber || c == "+" || c == "/" || c == "="
    }

    /// 第一个数字（可带负号、小数）
    private static func firstNumber(_ text: String) -> Double? {
        let pattern = "-?\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?"
        guard let regex = try? NSRegularExpression(pattern: pattern),
              let match = regex.firstMatch(in: text, range: NSRange(text.startIndex..., in: text)),
              let range = Range(match.range, in: text) else { return nil }
        return Double(text[range])
    }

    /// 第一个「明确带小数点或科学计数法」的数
    private static func firstDecimal(_ text: String) -> Double? {
        let pattern = "-?\\d+\\.\\d+(?:[eE][-+]?\\d+)?|-?\\d+(?:[eE][-+]?\\d+)"
        guard let regex = try? NSRegularExpression(pattern: pattern),
              let match = regex.firstMatch(in: text, range: NSRange(text.startIndex..., in: text)),
              let range = Range(match.range, in: text) else { return nil }
        return Double(text[range])
    }

    /// 从截图里识别二维码（外观二维码本身就是普通 QR）
    /// 先用 Vision（识别率高、能扛低对比度），再退回 CoreImage；小图先放大
    static func decodeQRLink(in image: UIImage) -> String? {
        let prepared = upscaled(image)

        if let ci = CIImage(image: prepared) {
            let request = VNDetectBarcodesRequest()
            request.symbologies = [.qr]
            let handler = VNImageRequestHandler(ciImage: ci, options: [:])
            if (try? handler.perform([request])) != nil {
                for r in request.results ?? [] {
                    if let s = r.payloadStringValue, !s.isEmpty { return s }
                }
            }

            let detector = CIDetector(ofType: CIDetectorTypeQRCode,
                                      context: nil,
                                      options: [CIDetectorAccuracy: CIDetectorAccuracyHigh])
            if let features = detector?.features(in: ci) as? [CIQRCodeFeature] {
                for f in features {
                    if let s = f.messageString, !s.isEmpty { return s }
                }
            }
        }
        return nil
    }

    /// 截图里二维码常常只有两三百像素，放大到 1000 宽再让识别器看
    private static func upscaled(_ image: UIImage) -> UIImage {
        let side = max(image.size.width, image.size.height)
        guard side > 0, side < 1000 else { return image }
        let factor = 1000 / side
        let size = CGSize(width: image.size.width * factor, height: image.size.height * factor)
        let format = UIGraphicsImageRendererFormat.default()
        format.scale = 1
        return UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
    }
}

// MARK: - 页面

struct SkyHeightView: View {
    @State private var link = ""
    @State private var result: SkyHeightResult?
    @State private var errorText: String?
    @State private var picked: PhotosPickerItem?
    @State private var showTutorial = true
    @FocusState private var typing: Bool

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                header
                inputCard
                if let r = result {
                    resultCard(r)
                } else if errorText != nil {
                    errorCard
                } else {
                    hintCard
                }
                tutorialCard
                footNote
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 34)
        }
        .scrollDismissesKeyboard(.interactively)
        .onChange(of: picked) { item in
            guard let item else { return }
            Task { await load(item) }
        }
    }

    // MARK: 头部

    private var header: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity(0.14))
                Image(systemName: "figure.stand")
                    .font(.system(size: 22))
                    .foregroundStyle(Color.gunmuPrimary)
            }
            .frame(width: 52, height: 52)

            VStack(alignment: .leading, spacing: 3) {
                Text(L.t("光遇测身高", "Sky Height"))
                    .font(.system(size: 16, weight: .bold))
                    .foregroundStyle(Color.gunmuText)
                Text(L.t("粘贴外观二维码链接，本地算出身高与体型值",
                         "Paste your Outfit QR link to read height and scale"))
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuSub)
                    .lineLimit(2)
            }
            Spacer(minLength: 0)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: 输入

    private var inputCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L.t("外观二维码链接", "Outfit QR link"))
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(Color.gunmuSub)

            TextField("https://sky.thatg.co/o=…", text: $link, axis: .vertical)
                .lineLimit(1...4)
                .font(.system(size: 13, design: .monospaced))
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .focused($typing)
                .padding(12)
                .background(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(Color.gunmuPrimary.opacity(0.07))
                )
                .foregroundStyle(Color.gunmuText)

            HStack(spacing: 8) {
                actionButton(L.t("粘贴", "Paste"), icon: "doc.on.clipboard") {
                    if let s = UIPasteboard.general.string, !s.isEmpty {
                        link = s.trimmingCharacters(in: .whitespacesAndNewlines)
                        Haptics.tap(.light)
                        run()
                    }
                }

                PhotosPicker(selection: $picked, matching: .images) {
                    label(L.t("选二维码截图", "Pick screenshot"), icon: "photo.on.rectangle")
                }
                .buttonStyle(.plain)

                Spacer(minLength: 0)
            }

            Button {
                typing = false
                Haptics.tap()
                run()
            } label: {
                Text(L.t("解析身高", "Read height"))
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 13)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.gunmuPrimary)
                    )
            }
            .buttonStyle(.plain)
            .opacity(link.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? 0.45 : 1)
            .disabled(link.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
        }
        .padding(16)
        .gunmuGlass(corner: 18)
    }

    private func actionButton(_ title: String, icon: String, action: @escaping () -> Void) -> some View {
        Button {
            action()
        } label: {
            label(title, icon: icon)
        }
        .buttonStyle(.plain)
    }

    private func label(_ title: String, icon: String) -> some View {
        HStack(spacing: 6) {
            Image(systemName: icon).font(.system(size: 12))
            Text(title).font(.system(size: 13, weight: .medium))
        }
        .foregroundStyle(Color.gunmuPrimary)
        .padding(.horizontal, 12)
        .padding(.vertical, 9)
        .background(
            Capsule().fill(Color.gunmuPrimary.opacity(0.12))
        )
    }

    // MARK: 结果

    private func resultCard(_ r: SkyHeightResult) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text(L.t("当前身高", "Height now"))
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
                Text(L.t("数字越小，角色越高", "Smaller means taller"))
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuSub)
            }

            Text(String(format: "%.2f", r.current))
                .font(.system(size: 46, weight: .bold, design: .rounded))
                .foregroundStyle(Color.gunmuText)
                .contentTransition(.numericText())

            gauge(r)

            HStack {
                Text(String(format: L.t("最矮 %.2f", "shortest %.2f"), r.shortest))
                Spacer()
                Text(String(format: L.t("最高 %.2f", "tallest %.2f"), r.tallest))
            }
            .font(.system(size: 11))
            .foregroundStyle(Color.gunmuSub)

            Divider().opacity(0.3)

            VStack(spacing: 10) {
                kv(L.t("体型值 S", "Scale S"), String(format: "%.4f", r.s))
                kv(L.t("身高值 H", "Height H"), String(format: "%.3f", r.h))
                kv(L.t("区间位置（越右越高）", "Range position (right = taller)"), String(format: "%.1f%%", r.heightPercent))
            }
        }
        .padding(16)
        .gunmuGlass(corner: 18)
    }

    private func gauge(_ r: SkyHeightResult) -> some View {
        GeometryReader { g in
            let w = g.size.width
            let x = w * r.heightPercent / 100
            ZStack(alignment: .leading) {
                Capsule()
                    .fill(
                        LinearGradient(colors: [
                            Color.gunmuPrimary.opacity(0.35),
                            Color.gunmuPrimary.opacity(0.9)
                        ], startPoint: .leading, endPoint: .trailing)
                    )
                    .frame(height: 10)

                Circle()
                    .fill(Color.gunmuText)
                    .frame(width: 16, height: 16)
                    .overlay(Circle().strokeBorder(Color.gunmuPrimary, lineWidth: 2.5))
                    .offset(x: min(max(x - 8, 0), max(w - 16, 0)))
            }
            .frame(height: 16)
        }
        .frame(height: 16)
    }

    private func kv(_ title: String, _ value: String) -> some View {
        HStack {
            Text(title)
                .font(.system(size: 13))
                .foregroundStyle(Color.gunmuSub)
            Spacer()
            Text(value)
                .font(.system(size: 14, weight: .medium, design: .rounded))
                .foregroundStyle(Color.gunmuText)
        }
    }

    private var errorCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                Image(systemName: "exclamationmark.triangle.fill")
                    .font(.system(size: 14))
                    .foregroundStyle(.orange)
                Text(L.t("没读出数据", "Could not read it"))
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(Color.gunmuText)
            }
            Text(errorText ?? "")
                .font(.system(size: 12))
                .foregroundStyle(Color.gunmuSub)
                .lineSpacing(3)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    private var hintCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(L.t("还没有测量结果", "No result yet"))
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(Color.gunmuText)
            Text(L.t("按下面的教程截一张外观二维码，回到这里粘贴链接或选截图就行。全程在手机本地计算，不会上传。",
                     "Follow the steps below to capture your Outfit QR, then paste the link or pick the screenshot. Everything is computed on this phone and never uploaded."))
                .font(.system(size: 12))
                .foregroundStyle(Color.gunmuSub)
                .lineSpacing(3)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: 教程

    private var tutorialCard: some View {
        VStack(alignment: .leading, spacing: 0) {
            Button {
                Haptics.tap(.light)
                withAnimation(.easeInOut(duration: 0.2)) { showTutorial.toggle() }
            } label: {
                HStack(spacing: 10) {
                    Image(systemName: "list.number")
                        .font(.system(size: 15))
                        .foregroundStyle(Color.gunmuPrimary)
                    Text(L.t("怎么拿到外观二维码", "How to get the Outfit QR"))
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(Color.gunmuText)
                    Spacer()
                    Image(systemName: "chevron.down")
                        .font(.system(size: 12))
                        .foregroundStyle(Color.gunmuSub)
                        .rotationEffect(.degrees(showTutorial ? 180 : 0))
                }
                .padding(16)
            }
            .buttonStyle(.plain)

            if showTutorial {
                VStack(alignment: .leading, spacing: 12) {
                    step("1", L.t("打开游戏右上角设置", "Open in-game settings"),
                         L.t("点右上角齿轮 → 「更多」，在「更多」页往下滑。",
                             "Tap the gear at the top right → More, then scroll down on that page."))
                    step("2", L.t("找到外观二维码", "Find the Outfit QR"),
                         L.t("国服叫「线下活动外观二维码」；国际服在 设置 → 账号 → 账号信息 → 「造型 QR code」。点开后会显示一个二维码。",
                             "Global version: Settings → Account → Account Info → Outfit QR. Tapping it shows a QR code."))
                    step("3", L.t("截图，或把二维码读成链接", "Screenshot it, or read it as a link"),
                         L.t("把二维码画面截图；也可以用另一台手机 / 扫码工具读出二维码，得到一串以 https://sky.thatg.co/o= 开头的网址。",
                             "Take a screenshot of the QR, or scan it with another phone to get a link starting with https://sky.thatg.co/o=."))
                    step("4", L.t("回到这里解析", "Read it here"),
                         L.t("点「选二维码截图」直接识别截图，或把链接粘贴到输入框再点「解析身高」。",
                             "Tap Pick screenshot to read the image directly, or paste the link and tap Read height."))

                    VStack(alignment: .leading, spacing: 6) {
                        noteLine(L.t("别用「加好友二维码」，那个里面没有身高数据，会解析失败。",
                                     "Don’t use the friend QR — it carries no height data and will fail."))
                        noteLine(L.t("身高范围 0–14，数字越小角色越高；结果只描述当前角色，换体型药水后要重新截图。",
                                     "Height runs 0–14 and smaller means taller; the result is for the current body — re-capture after using a resize potion."))
                        noteLine(L.t("关于「好友码」：像 KFC0-VIVO-50TT 这种好友码要靠第三方「检查员」账号加你好友才能读到数据，必须有付费密钥和服务器，App 端做不到，所以这里走官方外观二维码这条免费路线。",
                                     "About friend codes (like KFC0-VIVO-50TT): reading them requires a third-party inspector account to add you as a friend, which needs a paid key and a server. That can’t be done inside an app, so this tool uses the official Outfit QR, which is free."))
                    }
                    .padding(12)
                    .background(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .fill(Color.gunmuPrimary.opacity(0.06))
                    )
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 16)
            }
        }
        .gunmuGlass(corner: 18)
    }

    private func step(_ n: String, _ title: String, _ body: String) -> some View {
        HStack(alignment: .top, spacing: 10) {
            Text(n)
                .font(.system(size: 12, weight: .bold))
                .foregroundStyle(Color.gunmuPrimary)
                .frame(width: 22, height: 22)
                .background(Circle().fill(Color.gunmuPrimary.opacity(0.14)))

            VStack(alignment: .leading, spacing: 3) {
                Text(title)
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(Color.gunmuText)
                Text(body)
                    .font(.system(size: 12))
                    .foregroundStyle(Color.gunmuSub)
                    .lineSpacing(3)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 0)
        }
    }

    private func noteLine(_ text: String) -> some View {
        HStack(alignment: .top, spacing: 6) {
            Text("·").foregroundStyle(Color.gunmuPrimary)
            Text(text)
                .font(.system(size: 11))
                .foregroundStyle(Color.gunmuSub)
                .lineSpacing(3)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private var footNote: some View {
        Text(L.t("本地解析：不上传、不登录、不需要密钥。",
                 "Parsed on device: nothing is uploaded, no account, no key."))
            .font(.system(size: 11))
            .foregroundStyle(Color.gunmuSub)
            .padding(.horizontal, 6)
    }

    // MARK: 逻辑

    private func run() {
        let raw = link.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !raw.isEmpty else { return }
        switch SkyHeightParser.parse(raw) {
        case .success(let r):
            result = r
            errorText = nil
            Haptics.success()
        case .failure(let e):
            result = nil
            errorText = Self.message(for: e)
            Haptics.tap(.light)
        }
    }

    private static func message(for error: SkyHeightParseError) -> String {
        switch error {
        case .notLink:
            return L.t("这串内容里找不到外观二维码数据。要的是以 https://sky.thatg.co/o= 开头的链接，不是加好友码。",
                       "No Outfit QR data here. Paste a link starting with https://sky.thatg.co/o=, not a friend code.")
        case .badBase64:
            return L.t("链接读不完整，数据解不开。回到二维码那一屏重新复制一遍整串链接（很长，注意别漏掉尾巴）。",
                       "The link is incomplete and can’t be decoded. Copy the whole link again, it is long — mind the tail.")
        case .noData:
            return L.t("二维码解开了，但里面没有身高字段。确认用的是「线下活动外观二维码 / 造型 QR code」，而不是加好友二维码。",
                       "The QR decoded but carries no height field. Make sure it is the Outfit QR, not the friend QR.")
        }
    }

    @MainActor
    private func load(_ item: PhotosPickerItem) async {
        do {
            guard let data = try await item.loadTransferable(type: Data.self),
                  let image = UIImage(data: data) else {
                result = nil
                errorText = L.t("这张图片读不出来，换一张试试。", "That image can’t be opened. Try another one.")
                return
            }
            if let decoded = SkyHeightParser.decodeQRLink(in: image) {
                link = decoded
                run()
            } else {
                result = nil
                errorText = L.t("图片里没找到二维码。请截到二维码完整、清晰的那一屏。",
                                "No QR found in the image. Capture the screen where the code is fully visible.")
            }
        } catch {
            result = nil
            errorText = L.t("读取图片失败，换一张试试。", "Reading the image failed. Try another one.")
        }
    }
}
