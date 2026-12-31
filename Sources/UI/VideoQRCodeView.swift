import SwiftUI
import PhotosUI
import UIKit
import AVFoundation
import UniformTypeIdentifiers
import CoreTransferable

/// 相册选出来的视频：立刻拷到 App 自己的临时目录（系统给的是会失效的沙盒路径）
struct PickedVideo: Transferable {
    let url: URL

    static var transferRepresentation: some TransferRepresentation {
        FileRepresentation(importedContentType: .movie) { received in
            let tmp = FileManager.default.temporaryDirectory
                .appendingPathComponent("wave-pick-\(UUID().uuidString).\(received.file.pathExtension.isEmpty ? "mov" : received.file.pathExtension)")
            try? FileManager.default.removeItem(at: tmp)
            try FileManager.default.copyItem(at: received.file, to: tmp)
            return PickedVideo(url: tmp)
        }
    }
}

/// 视频转二维码：选一段视频 → 压成 720p mp4 → 传公共托管 → 把直链编成二维码，微信扫码直接播
struct VideoQRCodeView: View {
    @State private var pickedItem: PhotosPickerItem?
    @State private var videoURL: URL?
    @State private var thumb: UIImage?
    @State private var duration: Double = 0
    @State private var sizeBytes: Int64 = 0
    @State private var compress = true

    @State private var busy = false
    @State private var stage = ""
    @State private var progress: Double = 0
    @State private var status: String?

    @State private var resultURL: String?
    @State private var resultHost: String?
    @State private var qrImage: UIImage?

    private let toolTitle = "视频转二维码"

    private var sizeText: String {
        let mb = Double(sizeBytes) / 1024 / 1024
        return mb >= 1 ? String(format: "%.1f MB", mb) : String(format: "%.0f KB", Double(sizeBytes) / 1024)
    }

    private var durationText: String {
        let s = Int(duration.rounded())
        return String(format: "%d:%02d", s / 60, s % 60)
    }

    private func fileSize(_ url: URL) -> Int64 {
        let attrs = try? FileManager.default.attributesOfItem(atPath: url.path)
        return (attrs?[.size] as? NSNumber)?.int64Value ?? 0
    }

    private var isError: Bool {
        (status ?? "").contains(L.t("失败", "failed")) || (status ?? "").contains("failed")
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                header
                videoCard
                if videoURL != nil { optionCard }
                mainButton
                if busy { progressCard }
                if let status = status, !busy { statusCard(status) }
                if let url = resultURL { resultCard(url) }
                footnote
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 34)
        }
        .background(GunmuBackground())
        .navigationTitle(L.d(toolTitle))
        .navigationBarTitleDisplayMode(.inline)
        .onChange(of: pickedItem) { _ in
            guard let item = pickedItem else { return }
            load(item)
        }
    }

    // MARK: - 头部

    private var header: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity(0.14))
                Image(systemName: "play.rectangle")
                    .font(.system(size: 22))
                    .foregroundStyle(Color.gunmuPrimary)
            }
            .frame(width: 52, height: 52)

            VStack(alignment: .leading, spacing: 3) {
                Text(L.d(toolTitle))
                    .font(.system(size: 16, weight: .bold))
                    .foregroundStyle(Color.gunmuText)
                Text(L.t("选一段视频，扫码就能直接播放", "Pick a video; scanning plays it"))
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuSub)
            }
            Spacer(minLength: 0)

            Text(L.t("联网", "Online"))
                .font(.system(size: 10, weight: .bold))
                .foregroundStyle(Color.gunmuPrimary)
                .padding(.horizontal, 6)
                .padding(.vertical, 2)
                .background(Capsule().fill(Color.gunmuPrimary.opacity(0.14)))
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: - 选视频

    private var videoCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Image(systemName: "film")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .frame(width: 20, height: 20)
                    .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                Text(L.t("视频", "Video"))
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
                if sizeBytes > 0 {
                    Text("\(durationText) · \(sizeText)")
                        .font(.system(size: 11, design: .monospaced))
                        .foregroundStyle(Color.gunmuSub)
                }
            }

            if let thumb = thumb {
                HStack(spacing: 12) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.black.opacity(0.6))
                        Image(uiImage: thumb)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 108, height: 76)
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }
                    .frame(width: 108, height: 76)
                    .overlay(
                        Image(systemName: "play.circle.fill")
                            .font(.system(size: 24))
                            .foregroundStyle(.white.opacity(0.92))
                    )

                    VStack(alignment: .leading, spacing: 6) {
                        Text(videoURL?.lastPathComponent ?? "")
                            .font(.system(size: 12, design: .monospaced))
                            .foregroundStyle(Color.gunmuText)
                            .lineLimit(1)
                        PhotosPicker(selection: $pickedItem, matching: .videos, photoLibrary: .shared()) {
                            Text(L.t("重新选择", "Choose another"))
                                .font(.system(size: 12, weight: .semibold))
                                .foregroundStyle(Color.gunmuPrimary)
                        }
                    }
                    Spacer(minLength: 0)
                }
            } else {
                PhotosPicker(selection: $pickedItem, matching: .videos, photoLibrary: .shared()) {
                    HStack(spacing: 8) {
                        Image(systemName: "video.badge.plus")
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundStyle(Color.gunmuPrimary)
                        Text(L.t("从相册选择视频", "Choose a video from Photos"))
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
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: - 选项

    private var optionCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Toggle(isOn: $compress) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(L.t("上传前压成 720p mp4", "Compress to 720p mp4 before upload"))
                        .font(.system(size: 14, weight: .medium))
                        .foregroundStyle(Color.gunmuText)
                    Text(L.t("体积小、上传快，微信兼容性最好", "Smaller, faster, best WeChat compatibility"))
                        .font(.system(size: 11))
                        .foregroundStyle(Color.gunmuSub)
                }
            }
            .tint(Color.gunmuPrimary)
            .disabled(busy)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: - 主按钮

    private var mainButton: some View {
        Button {
            Haptics.tap()
            start()
        } label: {
            HStack(spacing: 8) {
                if busy {
                    ProgressView().tint(Color.gunmuOnPrimary)
                } else {
                    Image(systemName: "qrcode")
                        .font(.system(size: 15, weight: .semibold))
                }
                Text(busy ? L.t("正在处理…", "Working…") : L.t("上传并生成二维码", "Upload & make QR"))
                    .font(.system(size: 16, weight: .semibold))
            }
            .foregroundStyle(Color.gunmuOnPrimary)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 15)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity((videoURL == nil || busy) ? 0.45 : 1))
            )
            .shadow(color: Color.gunmuPrimary.opacity(0.28), radius: 12, x: 0, y: 6)
        }
        .buttonStyle(.plain)
        .disabled(videoURL == nil || busy)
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

    private func statusCard(_ text: String) -> some View {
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

    // MARK: - 结果

    private func resultCard(_ url: String) -> some View {
        VStack(spacing: 14) {
            if let img = qrImage {
                ZStack {
                    RoundedRectangle(cornerRadius: 22, style: .continuous)
                        .fill(Color.white)
                    Image(uiImage: img)
                        .resizable()
                        .interpolation(.none)
                        .scaledToFit()
                        .padding(18)
                }
                .frame(width: 268, height: 268)
                .shadow(color: Color.gunmuShadow, radius: 18, x: 0, y: 10)
            }

            Text(L.t("微信扫码即可播放", "Scan with WeChat to play"))
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(Color.gunmuText)

            if let host = resultHost {
                Text(host + " · " + url)
                    .font(.system(size: 10, design: .monospaced))
                    .foregroundStyle(Color.gunmuSub)
                    .lineLimit(2)
                    .truncationMode(.middle)
                    .multilineTextAlignment(.center)
            }

            HStack(spacing: 8) {
                smallButton(L.t("复制链接", "Copy link"), "doc.on.doc") {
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
            HStack(spacing: 5) {
                Image(systemName: icon).font(.system(size: 11, weight: .semibold))
                Text(title).font(.system(size: 12, weight: .medium))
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

    private var footnote: some View {
        Text(L.t("视频会上传到免密钥公共托管（envs.sh / Catbox），拿到 https 直链后再编成二维码——二维码本身存不下视频，只能存链接。所以链接是公开的，任何人拿到都能看；托管站的链接可能按体积或时间过期。国内网络若连不上境外托管，会提示失败，建议换网络重试。",
                 "The video is uploaded to a key-free public host (envs.sh / Catbox) and the https link is encoded into the QR — a QR cannot hold video bytes, only a link. The link is public, and hosts may expire files by size or age. If the host is unreachable on your network, the upload reports failure; try another network."))
            .font(.system(size: 11))
            .foregroundStyle(Color.gunmuSub)
            .lineSpacing(3)
            .padding(.horizontal, 2)
            .padding(.top, 4)
    }

    // MARK: - 逻辑

    private func load(_ item: PhotosPickerItem) {
        busy = true
        stage = L.t("读取视频…", "Reading video…")
        progress = 0
        status = nil
        resultURL = nil
        qrImage = nil
        Task {
            do {
                guard let picked = try await item.loadTransferable(type: PickedVideo.self) else {
                    throw NSError(domain: "wave", code: 1)
                }
                let url = picked.url
                let asset = AVURLAsset(url: url)
                var dur = 0.0
                if let d = try? await asset.load(.duration) { dur = CMTimeGetSeconds(d) }
                let size = fileSize(url)

                let image = await thumbnail(of: asset)
                await MainActor.run {
                    videoURL = url
                    thumb = image
                    duration = dur.isFinite ? dur : 0
                    sizeBytes = size
                    busy = false
                    stage = ""
                    status = nil
                }
            } catch {
                await MainActor.run {
                    busy = false
                    stage = ""
                    status = L.t("读取视频失败，换一个视频试试", "Could not read that video — try another")
                    pickedItem = nil
                }
            }
        }
    }

    private func thumbnail(of asset: AVAsset) async -> UIImage? {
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

    private func start() {
        guard let src = videoURL, !busy else { return }
        busy = true
        progress = 0
        status = nil
        resultURL = nil
        qrImage = nil
        resultHost = nil

        Task {
            // 1) 压缩成 720p mp4
            var uploadURL = src
            if compress {
                await MainActor.run { stage = L.t("压缩到 720p…", "Compressing to 720p…"); progress = 0 }
                if let out = await compressToMP4(src, onProgress: { p in
                    DispatchQueue.main.async { self.progress = p * 0.35 }
                }) {
                    uploadURL = out
                }
            } else {
                await MainActor.run { progress = 0.35 }
            }

            let bytes = fileSize(uploadURL)
            if bytes > Int64(200 * 1024 * 1024) {
                await MainActor.run {
                    busy = false
                    stage = ""
                    status = L.t("视频超过 200MB，托管站不收；请选短一点的视频，或打开 720p 压缩", "Video is over 200 MB — the host will reject it. Choose a shorter clip or enable 720p compression.")
                }
                return
            }

            // 2) 上传
            do {
                let result = try await VideoUploader.upload(fileURL: uploadURL, onProgress: { p in
                    DispatchQueue.main.async { self.progress = 0.35 + p * 0.65 }
                }, onStage: { host in
                    DispatchQueue.main.async { self.stage = L.t("上传到 ", "Uploading to ") + host + "…" }
                })

                await MainActor.run {
                    resultHost = result.host
                    resultURL = result.url
                    qrImage = QR.makeImage(result.url)
                    busy = false
                    stage = ""
                    progress = 1
                    status = L.t("完成：二维码已生成，微信扫码就能播", "Done — QR generated; scan with WeChat to play")
                    if let img = qrImage {
                        QR.saveToAlbum(img) { ok in
                            if ok { status = L.t("完成，二维码已存到相簿", "Done — QR saved to Photos") }
                        }
                    }
                }
            } catch {
                let msg = VideoUploader.short(error)
                await MainActor.run {
                    busy = false
                    stage = ""
                    status = L.t("上传失败：", "Upload failed: ") + msg + "\n"
                        + L.t("可换网络（Wi-Fi / 流量）后重试，或关掉压缩用原视频再试", "Try another network, or turn off compression and retry")
                }
            }
        }
    }

    /// 导出 720p mp4（H.264），失败返回 nil 让调用方退回原文件
    private func compressToMP4(_ src: URL, onProgress: @escaping (Double) -> Void) async -> URL? {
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
                if session.status == .completed, fileSize(out) > Int64(1024) {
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
