import SwiftUI
import PhotosUI
import UIKit

/// 二维码工具（对应安卓的 ImageToolActivity）
struct QRCodeToolView: View {
    @Environment(\.dismiss) private var dismiss

    @State private var content = ""
    @State private var qrImage: UIImage?
    @State private var status: String?
    @State private var sourceHost: String?
    @State private var busy = false
    @State private var pickedItem: PhotosPickerItem?

    var body: some View {
        ZStack(alignment: .top) {
            Theme.bg.ignoresSafeArea()
            VStack(spacing: 0) {
                WavePageHeader(title: "二维码生成") { dismiss() }

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 0) {
                        Text("输入网址或任意文字，生成二维码后自动存到相簿。")
                            .font(.system(size: 13))
                            .foregroundStyle(Theme.secondary)
                            .padding(.bottom, 12)

                        Text("内容")
                            .font(.system(size: 13))
                            .foregroundStyle(Theme.secondary)
                            .padding(.leading, 2)
                            .padding(.bottom, 6)

                        TextEditor(text: $content)
                            .font(.system(size: 15))
                            .foregroundStyle(Theme.text)
                            .scrollContentBackground(.hidden)
                            .frame(minHeight: 96)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .waveCard()
                            .padding(.bottom, 12)

                        HStack(spacing: 8) {
                            actionButton("生成") { generate(save: false) }
                            actionButton("生成并保存") { generate(save: true) }
                        }
                        .padding(.bottom, 8)

                        PhotosPicker(selection: $pickedItem, matching: .images, photoLibrary: .shared()) {
                            HStack(spacing: 6) {
                                if busy {
                                    ProgressView().tint(.white)
                                }
                                Text(busy ? "正在上传…" : "图片转二维码（联网）")
                                    .font(.system(size: 14, weight: .bold))
                                    .foregroundStyle(.white)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 11)
                            .background(Theme.primary)
                            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                        }
                        .disabled(busy)
                        .padding(.bottom, 14)

                        if let status = status {
                            Text(status)
                                .font(.system(size: 13))
                                .foregroundStyle(Theme.text)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 12)
                                .waveCard()
                                .padding(.bottom, 12)
                        }

                        if let img = qrImage {
                            VStack(spacing: 10) {
                                Image(uiImage: img)
                                    .resizable()
                                    .interpolation(.none)
                                    .scaledToFit()
                                    .frame(maxWidth: 260)
                                    .padding(12)
                                    .waveCard(radius: 18)

                                if let host = sourceHost {
                                    Text("图片已上传到 \(host)，微信扫码即可看图")
                                        .font(.system(size: 12))
                                        .foregroundStyle(Theme.secondary)
                                        .multilineTextAlignment(.center)
                                }
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.bottom, 12)
                        }

                        Text("「图片转二维码」会把图片上传到免密钥公共图床（BasePic / Catbox / Telegraph），拿到直链后再编码成二维码；图片会公开在公网，任何拿到链接的人都能访问。")
                            .font(.system(size: 11))
                            .foregroundStyle(Theme.muted)
                            .padding(.bottom, 8)
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 4)
                    .padding(.bottom, 28)
                }
                .scrollDismissesKeyboard(.interactively)
            }
        }
        .toolbar(.hidden, for: .navigationBar)
        .onChange(of: pickedItem) { _ in
            guard let item = pickedItem else { return }
            handlePicked(item)
        }
    }

    private func actionButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button {
            Haptics.tap()
            action()
        } label: {
            Text(title)
                .font(.system(size: 14, weight: .bold))
                .foregroundStyle(.white)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 11)
                .background(Theme.primary)
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        }
        .buttonStyle(PressableCardStyle())
    }

    private func generate(save: Bool) {
        let text = content.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else {
            status = "先输入内容"
            return
        }
        guard let img = QR.makeImage(text) else {
            status = "生成失败"
            return
        }
        qrImage = img
        sourceHost = nil
        status = "已生成二维码"
        if save {
            QR.saveToAlbum(img) { ok in
                status = ok ? "已生成并保存到相簿" : "生成成功，但保存到相簿失败（检查相册权限）"
            }
        }
    }

    private func handlePicked(_ item: PhotosPickerItem) {
        busy = true
        status = "正在读取图片…"
        Task {
            defer {
                DispatchQueue.main.async {
                    busy = false
                    pickedItem = nil
                }
            }
            guard let data = try? await item.loadTransferable(type: Data.self),
                  let ui = UIImage(data: data) else {
                await MainActor.run { status = "读取图片失败" }
                return
            }
            guard let jpeg = QR.compress(ui, maxSide: Config.maxSide, quality: Config.jpegQuality) else {
                await MainActor.run { status = "图片压缩失败" }
                return
            }
            await MainActor.run { status = "正在上传（BasePic → Catbox → Telegraph）…" }
            do {
                let result = try await ImgUploader.upload(data: jpeg, ext: "jpg")
                await MainActor.run {
                    sourceHost = result.host
                    if let img = QR.makeImage(result.url) {
                        qrImage = img
                        status = "上传成功，已生成二维码"
                        QR.saveToAlbum(img) { ok in
                            if ok { status = "上传成功，二维码已存到相簿" }
                        }
                    } else {
                        status = "上传成功，但二维码生成失败"
                    }
                }
            } catch {
                let msg = ImgUploader.short(error)
                await MainActor.run {
                    status = "上传失败：\(msg)\n可换网络（WiFi / 流量）后重试"
                }
            }
        }
    }
}
