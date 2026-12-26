import SwiftUI

struct AboutView: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ZStack {
                Theme.bg.ignoresSafeArea()
                ScrollView {
                    VStack(spacing: 18) {
                        VStack(spacing: 10) {
                            Image(systemName: "wifi")
                                .font(.system(size: 34, weight: .bold))
                                .foregroundStyle(.white)
                                .frame(width: 76, height: 76)
                                .background(Theme.primary)
                                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))

                            Text(Config.appName)
                                .font(.system(size: 22, weight: .heavy))
                                .foregroundStyle(Theme.text)
                            Text(Config.versionFull)
                                .font(.system(size: 13, weight: .semibold))
                                .foregroundStyle(Theme.primary)
                        }
                        .padding(.top, 8)

                        card {
                            infoRow("工具数量", "50 个")
                            divider
                            infoRow("分类", "生活 / 编码 / 安全")
                            divider
                            infoRow("联网能力", "仅图片转二维码")
                            divider
                            infoRow("需要登录", "不需要")
                        }

                        card {
                            VStack(alignment: .leading, spacing: 8) {
                                Text("关于隐私")
                                    .font(.system(size: 13, weight: .bold))
                                    .foregroundStyle(Theme.text)
                                Text("除「图片转二维码」以外，所有工具都在本机计算，不联网、不上传、不收集任何信息。\n\n图片转二维码会把压缩后的图片上传到公共图床（BasePic / Catbox / Telegraph，都不需要账号与密钥），成功后把图片直链编进二维码，微信扫码可直接看图；图片会公开在公网，留存时间与大小限制由各站点决定。")
                                    .font(.system(size: 12))
                                    .foregroundStyle(Theme.sub)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }

                        if let url = URL(string: Config.repoURL) {
                            Link(destination: url) {
                                HStack {
                                    Text("GitHub 仓库")
                                        .font(.system(size: 14, weight: .semibold))
                                        .foregroundStyle(Theme.text)
                                    Spacer()
                                    Image(systemName: "arrow.up.right")
                                        .font(.system(size: 12, weight: .semibold))
                                        .foregroundStyle(Theme.sub)
                                }
                                .padding(14)
                                .background(Theme.card)
                                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                                        .stroke(Theme.stroke, lineWidth: 1)
                                )
                            }
                        }

                        Text(Config.copyright)
                            .font(.system(size: 11))
                            .foregroundStyle(Theme.sub.opacity(0.7))
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 28)
                }
            }
            .navigationTitle("关于")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("完成") { dismiss() }
                        .foregroundStyle(Theme.primary)
                }
            }
        }
        .tint(Theme.primary)
    }

    private var divider: some View {
        Rectangle().fill(Theme.stroke).frame(height: 1)
    }

    private func card<Content: View>(@ViewBuilder _ content: () -> Content) -> some View {
        VStack(spacing: 10) { content() }
            .padding(14)
            .frame(maxWidth: .infinity)
            .background(Theme.card)
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(Theme.stroke, lineWidth: 1)
            )
    }

    private func infoRow(_ k: String, _ v: String) -> some View {
        HStack {
            Text(k)
                .font(.system(size: 13))
                .foregroundStyle(Theme.sub)
            Spacer()
            Text(v)
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(Theme.text)
        }
    }
}
