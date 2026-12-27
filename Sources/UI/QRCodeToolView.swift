import SwiftUI
import PhotosUI
import UIKit

/// 二维码工具（含「图片转二维码」联网功能）
struct QRCodeToolView: View {
    @State private var content = ""
    @State private var qrImage: UIImage?
    @State private var status: String?
    @State private var sourceHost: String?
    @State private var busy = false
    @State private var pickedItem: PhotosPickerItem?

    private var toolTitle: String { Tools.find("19")?.title ?? "二维码生成" }

    /// 状态文案是不是失败/提示（引擎文案是中文，简单判断）
    private var isError: Bool {
        let t = status ?? ""
        return t.contains("失败") || t.contains("错误") || t.contains("先输入") || t.contains("检查")
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                if let img = qrImage {
                    VStack(spacing: 12) {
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

                        Text(L.t("点住二维码可保存 / 直接截屏也行", "Long-press to save, or just take a screenshot"))
                            .font(.system(size: 11))
                            .foregroundStyle(Color.gunmuSub)

                        if let host = sourceHost {
                            Text(L.t("图片已上传，微信扫码即可看图", "Uploaded — scan with WeChat to view") + " · " + host)
                                .font(.system(size: 11))
                                .foregroundStyle(Color.gunmuSub)
                                .multilineTextAlignment(.center)
                        }
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                }

                HStack(spacing: 12) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.gunmuPrimary.opacity(0.14))
                        Image(systemName: "qrcode")
                            .font(.system(size: 22))
                            .foregroundStyle(Color.gunmuPrimary)
                    }
                    .frame(width: 48, height: 48)

                    VStack(alignment: .leading, spacing: 3) {
                        Text(L.d(toolTitle))
                            .font(.system(size: 16, weight: .bold))
                            .foregroundStyle(Color.gunmuText)
                        Text(L.t("输入网址或任意文字，生成后自动存到相簿",
                                 "Type a link or text; QR is saved to Photos"))
                            .font(.system(size: 11))
                            .foregroundStyle(Color.gunmuSub)
                            .lineLimit(2)
                    }
                    Spacer(minLength: 0)
                }
                .padding(14)
                .frame(maxWidth: .infinity, alignment: .leading)
                .gunmuGlass(corner: 18)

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
                    actionButton(L.t("生成", "Generate")) { generate(save: false) }
                    actionButton(L.t("生成并保存", "Generate & Save")) { generate(save: true) }
                }

                PhotosPicker(selection: $pickedItem, matching: .images, photoLibrary: .shared()) {
                    HStack(spacing: 8) {
                        if busy {
                            ProgressView().tint(Color.gunmuOnPrimary)
                        } else {
                            Image(systemName: "photo.badge.plus")
                                .font(.system(size: 15, weight: .semibold))
                                .foregroundStyle(Color.gunmuOnPrimary)
                        }
                        Text(busy ? L.t("正在上传…", "Uploading…") : L.t("图片转二维码（联网）", "Image → QR (online)"))
                            .font(.system(size: 16, weight: .semibold))
                            .foregroundStyle(Color.gunmuOnPrimary)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(Color.gunmuPrimary)
                    )
                }
                .disabled(busy)

                if let status = status {
                    HStack(alignment: .top, spacing: 10) {
                        Image(systemName: busy ? "arrow.triangle.2.circlepath"
                              : (isError ? "exclamationmark.triangle.fill" : "checkmark.circle.fill"))
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundStyle(busy || !isError ? Color.gunmuPrimary : Color(hex: 0xD8624A))
                        Text(status)
                            .font(.system(size: 13))
                            .foregroundStyle(Color.gunmuText)
                            .fixedSize(horizontal: false, vertical: true)
                        Spacer(minLength: 0)
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .gunmuGlass(corner: 18)
                }


                Text(L.t("「图片转二维码」会把图片上传到免密钥公共图床（BasePic / Catbox / Telegraph），拿到直链后再编码成二维码；图片会公开在公网，任何拿到链接的人都能访问。",
                          "Image → QR uploads your picture to public image hosts (BasePic / Catbox / Telegraph) that need no key, then encodes the direct link into a QR code. The image is publicly reachable by anyone with the link."))
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuSub)
                    .lineSpacing(3)
                    .padding(.horizontal, 2)
                    .padding(.top, 4)
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 30)
        }
        .scrollDismissesKeyboard(.interactively)
        .onChange(of: pickedItem) { _ in
            guard let item = pickedItem else { return }
            handlePicked(item)
        }
    }

    private func actionButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button {
            hideKeyboard()
            Haptics.tap()
            action()
        } label: {
            Text(title)
                .font(.system(size: 16, weight: .semibold))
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
        sourceHost = nil
        status = L.t("已生成二维码", "QR code generated")
        if save {
            QR.saveToAlbum(img) { ok in
                status = ok ? L.t("已生成并保存到相簿", "Generated and saved to Photos")
                              : L.t("生成成功，但保存到相簿失败（检查相册权限）", "Generated, but saving to Photos failed (check permission)")
            }
        }
    }

    private func handlePicked(_ item: PhotosPickerItem) {
        busy = true
        status = L.t("正在读取图片…", "Reading image…")
        Task {
            defer {
                DispatchQueue.main.async {
                    busy = false
                    pickedItem = nil
                }
            }
            guard let data = try? await item.loadTransferable(type: Data.self),
                  let ui = UIImage(data: data) else {
                await MainActor.run { status = L.t("读取图片失败", "Could not read the image") }
                return
            }
            guard let jpeg = QR.compress(ui, maxSide: Config.maxSide, quality: Config.jpegQuality) else {
                await MainActor.run { status = L.t("图片压缩失败", "Could not compress the image") }
                return
            }
            await MainActor.run { status = L.t("正在上传（BasePic → Catbox → Telegraph）…", "Uploading (BasePic → Catbox → Telegraph)…") }
            do {
                let result = try await ImgUploader.upload(data: jpeg, ext: "jpg")
                await MainActor.run {
                    sourceHost = result.host
                    if let img = QR.makeImage(result.url) {
                        qrImage = img
                        status = L.t("上传成功，已生成二维码", "Uploaded — QR code generated")
                        QR.saveToAlbum(img) { ok in
                            if ok { status = L.t("上传成功，二维码已存到相簿", "Uploaded — QR code saved to Photos") }
                        }
                    } else {
                        status = L.t("上传成功，但二维码生成失败", "Uploaded, but QR generation failed")
                    }
                }
            } catch {
                let msg = ImgUploader.short(error)
                await MainActor.run {
                    status = L.t("上传失败：", "Upload failed: ") + msg + "\n" + L.t("可换网络（WiFi / 流量）后重试", "Try again on another network (Wi-Fi / cellular)")
                }
            }
        }
    }
}
