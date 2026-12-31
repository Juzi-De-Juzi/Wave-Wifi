import SwiftUI
import PhotosUI
import UIKit
import AVFoundation

/// 二维码工具：文字 / 图片 / 视频 三种输入合到一个页面里（置顶工具）
struct QRHubView: View {
    @State private var mode: QRMode = .text

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                header
                segmented
                switch mode {
                case .text:  TextQRSection()
                case .image: MediaQRSection(kind: .image)
                case .video: MediaQRSection(kind: .video)
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 34)
        }
        .scrollDismissesKeyboard(.interactively)
    }

    private var header: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity(0.14))
                Image(systemName: "qrcode")
                    .font(.system(size: 22))
                    .foregroundStyle(Color.gunmuPrimary)
            }
            .frame(width: 52, height: 52)

            VStack(alignment: .leading, spacing: 3) {
                Text(L.t("二维码", "QR Code"))
                    .font(.system(size: 16, weight: .bold))
                    .foregroundStyle(Color.gunmuText)
                Text(L.t("文字、图片、视频都能变成二维码", "Text, images and videos — all into one QR"))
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

    private var segmented: some View {
        HStack(spacing: 6) {
            ForEach(QRMode.allCases, id: \.self) { m in
                Button {
                    Haptics.tap(.light)
                    withAnimation(.easeOut(duration: 0.18)) { mode = m }
                } label: {
                    HStack(spacing: 5) {
                        Image(systemName: m.icon).font(.system(size: 11, weight: .semibold))
                        Text(L.d(m.title)).font(.system(size: 13, weight: .medium))
                    }
                    .foregroundStyle(mode == m ? Color.gunmuOnPrimary : Color.gunmuText)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 13, style: .continuous)
                            .fill(mode == m ? Color.gunmuPrimary : Color.gunmuField)
                    )
                }
                .buttonStyle(.plain)
            }
        }
        .padding(5)
        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.gunmuField))
    }
}

enum QRMode: String, CaseIterable {
    case text, image, video

    var title: String {
        switch self {
        case .text:  return "文字"
        case .image: return "图片"
        case .video: return "视频"
        }
    }

    var icon: String {
        switch self {
        case .text:  return "text.alignleft"
        case .image: return "photo"
        case .video: return "play.rectangle"
        }
    }
}

// MARK: - 文字

struct TextQRSection: View {
    @State private var content = ""
    @State private var qrImage: UIImage?
    @State private var status: String?

    private var isError: Bool {
        let t = status ?? ""
        return t.contains("失败") || t.contains("错误") || t.contains("先输入") || t.contains("failed")
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            if let img = qrImage {
                QRPreviewCard(image: img, caption: L.t("点住二维码可保存 / 直接截屏也行",
                                                       "Long-press to save, or just take a screenshot"))
            }

            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 8) {
                    Image(systemName: "text.alignleft")
                        .font(.system(size: 11, weight: .semibold))
                        .foregroundStyle(Color.gunmuPrimary)
                        .frame(width: 20, height: 20)
                        .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                    Text(L.t("内容", "Content"))
                        .font(.system(size: 13, weight: .medium))
                        .foregroundStyle(Color.gunmuSub)
                    Spacer()
                    Text("\(content.count)")
                        .font(.system(size: 11, design: .rounded))
                        .foregroundStyle(Color.gunmuSub)
                        .monospacedDigit()
                }

                TextEditor(text: $content)
                    .font(.system(size: 14, design: .monospaced))
                    .foregroundStyle(Color.gunmuText)
                    .scrollContentBackground(.hidden)
                    .frame(minHeight: 104)
                    .padding(8)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.gunmuField)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(Color.gunmuPrimary.opacity(0.18), lineWidth: 1)
                    )
            }

            HStack(spacing: 10) {
                primaryButton(L.t("生成", "Generate"), "qrcode") { generate(save: false) }
                primaryButton(L.t("生成并保存", "Generate & Save"), "square.and.arrow.down") { generate(save: true) }
            }

            if let status = status {
                StatusCard(text: status, isError: isError)
            }
        }
    }

    private func primaryButton(_ title: String, _ icon: String, action: @escaping () -> Void) -> some View {
        Button {
            hideKeyboard()
            Haptics.tap()
            action()
        } label: {
            HStack(spacing: 7) {
                Image(systemName: icon).font(.system(size: 14, weight: .semibold))
                Text(title).font(.system(size: 15, weight: .semibold))
            }
            .foregroundStyle(Color.gunmuOnPrimary)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 14)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary)
            )
        }
        .buttonStyle(.plain)
    }

    private func generate(save: Bool) {
        let text = content.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else {
            status = L.t("先输入内容", "Enter something first")
            return
        }
        guard let img = QR.makeImage(text) else {
            status = L.t("生成失败", "Generation failed")
            return
        }
        qrImage = img
        status = L.t("已生成二维码", "QR code generated")
        if save {
            QR.saveToAlbum(img) { ok in
                status = ok ? L.t("已生成并保存到相簿", "Generated and saved to Photos")
                              : L.t("生成成功，但保存到相簿失败（检查相册权限）",
                                    "Generated, but saving to Photos failed (check permission)")
            }
        }
    }
}

// MARK: - 图片 / 视频

enum QRMediaKind { case image, video }

struct MediaQRSection: View {
    let kind: QRMediaKind

    @State private var pickedItem: PhotosPickerItem?
    @State private var fileURL: URL?
    @State private var preview: UIImage?
    @State private var meta: String = ""
    @State private var compress = true

    @State private var busy = false
    @State private var stage = ""
    @State private var progress: Double = 0
    @State private var status: String?

    @State private var qrImage: UIImage?
    @State private var resultURL: String?
    @State private var resultHost: String?      // nil 表示本机直连
    @State private var linkInput = ""

    private var isError: Bool {
        let t = status ?? ""
        return t.contains("失败") || t.contains("failed") || t.contains("错误")
    }

    private var hasFile: Bool { fileURL != nil }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            pickCard

            if hasFile {
                if kind == .video {
                    Toggle(isOn: $compress) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(L.t("压成 720p mp4（推荐）", "Compress to 720p mp4 (recommended)"))
                                .font(.system(size: 14, weight: .medium))
                                .foregroundStyle(Color.gunmuText)
                            Text(L.t("体积小、微信播放最稳；本机直连和上传都用它",
                                     "Smaller and most reliable in WeChat — used for both modes"))
                                .font(.system(size: 11))
                                .foregroundStyle(Color.gunmuSub)
                        }
                    }
                    .tint(Color.gunmuPrimary)
                    .disabled(busy)
                    .padding(14)
                    .gunmuGlass(corner: 18)
                }

                HStack(spacing: 10) {
                    actionButton(L.t("本机直连", "Local Wi-Fi"), "wifi",
                                 enabled: !busy) { startLocal() }
                    actionButton(L.t("上传公网", "Upload"), "icloud.and.arrow.up",
                                 enabled: !busy) { startUpload() }
                }

                if busy { progressCard }
            }

            if let status = status, !busy {
                StatusCard(text: status, isError: isError)
            }

            if let url = resultURL {
                resultCard(url)
            }

            linkCard
            footnote
        }
        .onChange(of: pickedItem) { _ in
            guard let item = pickedItem else { return }
            load(item)
        }
        .onDisappear {
            if resultHost == nil { stopLocal() }
        }
    }

    // MARK: 选择文件

    private var pickCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Image(systemName: kind == .video ? "film" : "photo")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .frame(width: 20, height: 20)
                    .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                Text(kind == .video ? L.t("视频", "Video") : L.t("图片", "Image"))
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
                if !meta.isEmpty {
                    Text(meta)
                        .font(.system(size: 11, design: .monospaced))
                        .foregroundStyle(Color.gunmuSub)
                }
            }

            if let preview = preview {
                HStack(spacing: 12) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.black.opacity(0.55))
                        Image(uiImage: preview)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 108, height: 76)
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }
                    .frame(width: 108, height: 76)
                    .overlay(
                        Group {
                            if kind == .video {
                                Image(systemName: "play.circle.fill")
                                    .font(.system(size: 24))
                                    .foregroundStyle(.white.opacity(0.92))
                            }
                        }
                    )

                    VStack(alignment: .leading, spacing: 6) {
                        Text(fileURL?.lastPathComponent ?? "")
                            .font(.system(size: 11, design: .monospaced))
                            .foregroundStyle(Color.gunmuText)
                            .lineLimit(1)
                        PhotosPicker(selection: $pickedItem,
                                     matching: kind == .video ? .videos : .images,
                                     photoLibrary: .shared()) {
                            Text(L.t("重新选择", "Choose another"))
                                .font(.system(size: 12, weight: .semibold))
                                .foregroundStyle(Color.gunmuPrimary)
                        }
                    }
                    Spacer(minLength: 0)
                }
            } else {
                PhotosPicker(selection: $pickedItem,
                             matching: kind == .video ? .videos : .images,
                             photoLibrary: .shared()) {
                    HStack(spacing: 8) {
                        Image(systemName: kind == .video ? "video.badge.plus" : "photo.badge.plus")
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundStyle(Color.gunmuPrimary)
                        Text(kind == .video
                             ? L.t("从相册选择视频", "Choose a video from Photos")
                             : L.t("从相册选择图片", "Choose an image from Photos"))
                            .font(.system(size: 14, weight: .medium))
                            .foregroundStyle(Color.gunmuText)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 26)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.gunmuField)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(Color.gunmuPrimary.opacity(0.22),
                                          style: StrokeStyle(lineWidth: 1, dash: [5, 4]))
                    )
                }
                .disabled(busy)
            }

            Text(kind == .video
                 ? L.t("「本机直连」：手机自己当服务器，同一 Wi-Fi 下扫码直接播放，不上传、不用代理；「上传公网」：传免密钥托管拿链接，别人异地也能看。",
                       "Local Wi-Fi: your phone serves the file — same Wi-Fi, no upload, no proxy. Upload: goes to a key-free host so others can watch remotely.")
                 : L.t("「本机直连」：同一 Wi-Fi 下扫码直接看图，不上传、不用代理；「上传公网」：传免密钥图床拿直链，别人异地也能看。",
                       "Local Wi-Fi: served by your phone on the same network, no upload. Upload: to a key-free image host so others can view remotely."))
                .font(.system(size: 11))
                .foregroundStyle(Color.gunmuSub)
                .lineSpacing(2)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: 按钮 / 进度

    private func actionButton(_ title: String, _ icon: String,
                              enabled: Bool, action: @escaping () -> Void) -> some View {
        Button {
            Haptics.tap()
            action()
        } label: {
            HStack(spacing: 6) {
                Image(systemName: icon).font(.system(size: 13, weight: .semibold))
                Text(title).font(.system(size: 14, weight: .semibold))
            }
            .foregroundStyle(enabled ? Color.gunmuOnPrimary : Color.gunmuSub)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 14)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity(enabled ? 1 : 0.4))
            )
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }

    private var progressCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(stage.isEmpty ? L.t("准备中…", "Preparing…") : stage)
                    .font(.system(size: 12, weight: .medium))
                    .foregroundStyle(Color.gunmuText)
                    .lineLimit(1)
                Spacer()
                Text("\(Int(progress * 100))%")
                    .font(.system(size: 12, weight: .semibold, design: .monospaced))
                    .foregroundStyle(Color.gunmuSub)
            }
            ProgressView(value: min(max(progress, 0), 1))
                .tint(Color.gunmuPrimary)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: 结果

    private func resultCard(_ url: String) -> some View {
        VStack(spacing: 14) {
            if let img = qrImage {
                QRPreviewCard(image: img, caption: kind == .video
                              ? L.t("微信扫码即可播放", "Scan with WeChat to play")
                              : L.t("微信扫码即可看图", "Scan with WeChat to view"))
            }

            Text(url)
                .font(.system(size: 10, design: .monospaced))
                .foregroundStyle(Color.gunmuSub)
                .lineLimit(2)
                .truncationMode(.middle)
                .multilineTextAlignment(.center)

            if resultHost == nil {
                Text(L.t("本机直连：保持 App 在前台，扫码设备需连同一个 Wi-Fi",
                         "Local mode: keep this app in the foreground; the scanning device must share the same Wi-Fi"))
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuPrimary)
                    .multilineTextAlignment(.center)
            }

            HStack(spacing: 8) {
                smallButton(L.t("复制链接", "Copy"), "doc.on.doc") {
                    UIPasteboard.general.string = url
                    Haptics.tap(.light)
                    status = L.t("链接已复制", "Link copied")
                }
                smallButton(L.t("浏览器打开", "Open"), "safari") {
                    if let u = URL(string: url) { UIApplication.shared.open(u) }
                }
                smallButton(L.t("存到相簿", "Save QR"), "square.and.arrow.down") {
                    if let img = qrImage {
                        QR.saveToAlbum(img) { ok in
                            status = ok ? L.t("二维码已存到相簿", "QR code saved to Photos")
                                        : L.t("保存失败，检查相册权限", "Save failed — check Photos permission")
                        }
                    }
                }
                if resultHost == nil {
                    smallButton(L.t("停止", "Stop"), "stop.circle") { stopLocal() }
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity)
        .gunmuGlass(corner: 20)
    }

    private func smallButton(_ title: String, _ icon: String, action: @escaping () -> Void) -> some View {
        Button {
            Haptics.tap(.light)
            action()
        } label: {
            VStack(spacing: 4) {
                Image(systemName: icon).font(.system(size: 13, weight: .semibold))
                Text(title).font(.system(size: 10, weight: .medium)).lineLimit(1)
            }
            .foregroundStyle(Color.gunmuText)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 9)
            .background(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(Color.gunmuField)
            )
        }
        .buttonStyle(.plain)
    }

    // MARK: 已有链接

    private var linkCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: "link")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .frame(width: 20, height: 20)
                    .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                Text(L.t("已经有直链？直接编码", "Already have a link? Encode it"))
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
            }

            HStack(spacing: 8) {
                TextField(L.t("粘贴任何 https 直链（自己的服务器、网盘都行）",
                              "Paste any https link (your own server works)"),
                          text: $linkInput)
                    .font(.system(size: 12, design: .monospaced))
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .foregroundStyle(Color.gunmuText)
                    .padding(10)
                    .background(RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(Color.gunmuField))

                Button {
                    hideKeyboard()
                    let text = linkInput.trimmingCharacters(in: .whitespacesAndNewlines)
                    guard !text.isEmpty, let img = QR.makeImage(text) else {
                        status = L.t("先粘贴一个链接", "Paste a link first")
                        return
                    }
                    Haptics.tap()
                    qrImage = img
                    resultURL = text
                    resultHost = URL(string: text)?.host
                    status = L.t("已生成二维码", "QR code generated")
                } label: {
                    Image(systemName: "qrcode")
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(Color.gunmuOnPrimary)
                        .frame(width: 44, height: 40)
                        .background(RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .fill(Color.gunmuPrimary))
                }
                .buttonStyle(.plain)
            }

            Text(L.t("这一步不联网、不依赖任何托管：你有国内服务器 / 阿里云 OSS / 腾讯云 COS / 家里 NAS，把直链贴进来就行。",
                     "Offline and host-agnostic: if you have a China-hosted server, OSS bucket or NAS, just paste its direct link."))
                .font(.system(size: 10))
                .foregroundStyle(Color.gunmuSub)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    private var footnote: some View {
        Text(L.t("二维码本身存不下文件，只能存链接。默认用「本机直连」——手机直接发文件，零上传、零代理，国内网络最稳；「上传公网」走境外免密钥托管（envs.sh / Catbox 等），部分网络可能被拦（403），失败就换本机直连或粘贴自己的国内直链。",
                 "A QR can only hold a link. Local Wi-Fi mode serves the file from your phone — no upload, no proxy, most reliable in China. Upload mode uses key-free foreign hosts (envs.sh / Catbox …) which some networks block (403); fall back to local mode or paste your own China-hosted link."))
            .font(.system(size: 11))
            .foregroundStyle(Color.gunmuSub)
            .lineSpacing(3)
            .padding(.horizontal, 2)
            .padding(.top, 4)
    }

    // MARK: 逻辑

    private func load(_ item: PhotosPickerItem) {
        busy = true
        stage = L.t("读取文件…", "Reading file…")
        progress = 0.1
        status = nil
        resultURL = nil
        qrImage = nil
        resultHost = nil

        Task {
            defer {
                DispatchQueue.main.async { pickedItem = nil }
            }
            if kind == .video {
                guard let picked = try? await item.loadTransferable(type: PickedVideo.self) else {
                    await MainActor.run {
                        busy = false; stage = ""; progress = 0
                        status = L.t("读取视频失败，换一个视频试试", "Could not read that video — try another")
                    }
                    return
                }
                let url = picked.url
                let asset = AVURLAsset(url: url)
                var dur = 0.0
                if let d = try? await asset.load(.duration) { dur = CMTimeGetSeconds(d) }
                let bytes = LocalFileServer.fileSize(url)
                let thumb = await VideoThumbnail.make(asset)
                await MainActor.run {
                    fileURL = url
                    preview = thumb
                    meta = String(format: "%d:%02d · %@", Int(dur) / 60, Int(dur) % 60, MediaQRSection.sizeText(bytes))
                    busy = false; stage = ""; progress = 0
                }
            } else {
                guard let data = try? await item.loadTransferable(type: Data.self),
                      let ui = UIImage(data: data),
                      let jpeg = QR.compress(ui, maxSide: Config.maxSide, quality: Config.jpegQuality) else {
                    await MainActor.run {
                        busy = false; stage = ""; progress = 0
                        status = L.t("读取图片失败", "Could not read the image")
                    }
                    return
                }
                let url = FileManager.default.temporaryDirectory
                    .appendingPathComponent("wave-img-\(UUID().uuidString).jpg")
                try? jpeg.write(to: url)
                await MainActor.run {
                    fileURL = url
                    preview = UIImage(data: jpeg)
                    meta = MediaQRSection.sizeText(Int64(jpeg.count))
                    busy = false; stage = ""; progress = 0
                }
            }
        }
    }

    private func startLocal() {
        guard let src = fileURL, !busy else { return }
        busy = true
        progress = 0
        stage = L.t("准备文件…", "Preparing file…")
        status = nil
        resultURL = nil
        qrImage = nil
        resultHost = nil

        Task {
            var serveURL = src
            if kind == .video {
                let isMP4 = src.pathExtension.lowercased() == "mp4"
                if compress || !isMP4 {
                    await MainActor.run { stage = L.t("压成 720p mp4…", "Compressing to 720p mp4…"); progress = 0.2 }
                    if let out = await MediaQRSection.compressToMP4(src, onProgress: { p in
                        DispatchQueue.main.async { self.progress = 0.2 + p * 0.6 }
                    }) {
                        serveURL = out
                    }
                }
            }

            let mime = kind == .video ? "video/mp4" : "image/jpeg"
            LocalFileServer.shared.start(fileURL: serveURL, mime: mime) { result in
                DispatchQueue.main.async {
                    busy = false
                    stage = ""
                    progress = 1
                    switch result {
                    case .success(let addr):
                        let url = "http://\(addr.ip):\(addr.port)/f"
                        resultURL = url
                        resultHost = nil
                        qrImage = QR.makeImage(url)
                        status = L.t("已开启本机直连：同一 Wi-Fi 下扫码即可打开",
                                     "Local Wi-Fi serving is on — scan on the same Wi-Fi")
                        UIApplication.shared.isIdleTimerDisabled = true
                    case .failure:
                        status = L.t("开启失败：请确认已允许「本地网络」权限，然后重试",
                                     "Could not start: allow Local Network permission and retry")
                    }
                }
            }
        }
    }

    private func stopLocal() {
        LocalFileServer.shared.stop()
        UIApplication.shared.isIdleTimerDisabled = false
        if resultHost == nil {
            resultURL = nil
            qrImage = nil
        }
        status = L.t("已停止本机直连", "Local serving stopped")
    }

    private func startUpload() {
        guard let src = fileURL, !busy else { return }
        busy = true
        progress = 0
        stage = ""
        status = nil
        resultURL = nil
        qrImage = nil
        resultHost = nil

        Task {
            if kind == .image {
                guard let data = try? Data(contentsOf: src) else {
                    await MainActor.run { busy = false; status = L.t("读取图片失败", "Could not read the image") }
                    return
                }
                await MainActor.run { stage = L.t("上传图片…", "Uploading image…"); progress = 0.3 }
                do {
                    let result = try await ImgUploader.upload(data: data, ext: "jpg")
                    await MainActor.run {
                        finish(url: result.url, host: result.host)
                    }
                } catch {
                    await MainActor.run {
                        busy = false; stage = ""
                        status = L.t("上传失败：", "Upload failed: ") + ImgUploader.short(error) + "\n"
                            + L.t("可改用「本机直连」，或粘贴自己的国内直链",
                                  "Try Local Wi-Fi mode, or paste your own China-hosted link")
                    }
                }
                return
            }

            var uploadURL = src
            if compress || src.pathExtension.lowercased() != "mp4" {
                await MainActor.run { stage = L.t("压成 720p mp4…", "Compressing to 720p mp4…"); progress = 0 }
                if let out = await MediaQRSection.compressToMP4(src, onProgress: { p in
                    DispatchQueue.main.async { self.progress = p * 0.35 }
                }) {
                    uploadURL = out
                }
            }

            let bytes = LocalFileServer.fileSize(uploadURL)
            if bytes > Int64(200 * 1024 * 1024) {
                await MainActor.run {
                    busy = false; stage = ""
                    status = L.t("视频超过 200MB，托管站不收；请选短一点的视频",
                                 "Video is over 200 MB — hosts will reject it; pick a shorter clip")
                }
                return
            }

            do {
                let result = try await VideoUploader.upload(fileURL: uploadURL, onProgress: { p in
                    DispatchQueue.main.async { self.progress = 0.35 + p * 0.65 }
                }, onStage: { host in
                    DispatchQueue.main.async { self.stage = L.t("上传到 ", "Uploading to ") + host + "…" }
                })
                await MainActor.run { finish(url: result.url, host: result.host) }
            } catch {
                await MainActor.run {
                    busy = false; stage = ""
                    status = L.t("上传失败：", "Upload failed: ") + VideoUploader.short(error) + "\n"
                        + L.t("可改用「本机直连」，或粘贴自己的国内直链",
                              "Try Local Wi-Fi mode, or paste your own China-hosted link")
                }
            }
        }
    }

    private func finish(url: String, host: String) {
        busy = false
        stage = ""
        progress = 1
        resultHost = host
        resultURL = url
        qrImage = QR.makeImage(url)
        status = L.t("完成：二维码已生成，微信扫码就能看", "Done — QR generated; scan with WeChat")
        if let img = qrImage {
            QR.saveToAlbum(img) { ok in
                if ok { status = L.t("完成，二维码已存到相簿", "Done — QR saved to Photos") }
            }
        }
    }

    static func sizeText(_ bytes: Int64) -> String {
        let mb = Double(bytes) / 1024 / 1024
        return mb >= 1 ? String(format: "%.1f MB", mb) : String(format: "%.0f KB", Double(bytes) / 1024)
    }

    static func compressToMP4(_ src: URL, onProgress: @escaping (Double) -> Void) async -> URL? {
        let asset = AVURLAsset(url: src)
        guard let session = AVAssetExportSession(asset: asset, presetName: AVAssetExportPreset1280x720) else {
            return nil
        }
        let out = FileManager.default.temporaryDirectory
            .appendingPathComponent("wave-720p-\(UUID().uuidString).mp4")
        try? FileManager.default.removeItem(at: out)
        session.outputURL = out
        session.outputFileType = .mp4
        session.shouldOptimizeForNetworkUse = true

        return await withCheckedContinuation { (cont: CheckedContinuation<URL?, Never>) in
            let timer = DispatchSource.makeTimerSource(queue: .main)
            timer.schedule(deadline: .now() + 0.3, repeating: .milliseconds(300))
            timer.setEventHandler { onProgress(Double(session.progress)) }
            timer.resume()

            session.exportAsynchronously {
                timer.cancel()
                if session.status == .completed, LocalFileServer.fileSize(out) > Int64(1024) {
                    onProgress(1)
                    cont.resume(returning: out)
                } else {
                    try? FileManager.default.removeItem(at: out)
                    cont.resume(returning: nil)
                }
            }
        }
    }
}

// MARK: - 公用小组件

struct QRPreviewCard: View {
    let image: UIImage
    let caption: String

    var body: some View {
        VStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 22, style: .continuous)
                    .fill(Color.white)
                Image(uiImage: image)
                    .resizable()
                    .interpolation(.none)
                    .scaledToFit()
                    .padding(18)
            }
            .frame(width: 268, height: 268)
            .shadow(color: Color.gunmuShadow, radius: 18, x: 0, y: 10)

            Text(caption)
                .font(.system(size: 12))
                .foregroundStyle(Color.gunmuSub)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 6)
    }
}

struct StatusCard: View {
    let text: String
    let isError: Bool

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: isError ? "exclamationmark.triangle.fill" : "checkmark.circle.fill")
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(isError ? Color(hex: 0xD8624A) : Color.gunmuPrimary)
            Text(text)
                .font(.system(size: 13))
                .foregroundStyle(Color.gunmuText)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: 0)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }
}

enum VideoThumbnail {
    static func make(_ asset: AVAsset) async -> UIImage? {
        await withCheckedContinuation { (cont: CheckedContinuation<UIImage?, Never>) in
            DispatchQueue.global(qos: .userInitiated).async {
                let gen = AVAssetImageGenerator(asset: asset)
                gen.appliesPreferredTrackTransform = true
                gen.maximumSize = CGSize(width: 480, height: 480)
                let time = CMTime(seconds: 0.2, preferredTimescale: 600)
                if let cg = try? gen.copyCGImage(at: time, actualTime: nil) {
                    cont.resume(returning: UIImage(cgImage: cg))
                } else {
                    cont.resume(returning: nil)
                }
            }
        }
    }
}
