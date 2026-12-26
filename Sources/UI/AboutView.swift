import SwiftUI

/// 设置 / 关于页（照 Wave 安卓版的卡片式设置页风格）
struct AboutView: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ZStack(alignment: .top) {
            Theme.bg.ignoresSafeArea()
            VStack(spacing: 0) {
                WavePageHeader(title: "关于") { dismiss() }

                ScrollView(showsIndicators: false) {
                    VStack(spacing: 12) {
                        VStack(spacing: 10) {
                            Image("AppLogo")
                                .resizable()
                                .scaledToFill()
                                .frame(width: 76, height: 76)
                                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))

                            Text(Config.appName)
                                .font(.system(size: 22, weight: .bold))
                                .foregroundStyle(Theme.text)
                            Text(Config.versionFull)
                                .font(.system(size: 13))
                                .foregroundStyle(Theme.primary)
                        }
                        .padding(.top, 8)
                        .padding(.bottom, 4)

                        card {
                            infoRow("工具数量", "50 个")
                            divider
                            infoRow("分类", "生活 / 编码 / 安全")
                            divider
                            infoRow("联网能力", "仅图片转二维码")
                            divider
                            infoRow("需要登录", "不需要")
                            divider
                            infoRow("深浅色", "跟随系统")
                        }

                        card(alignment: .leading) {
                            Text("关于隐私")
                                .font(.system(size: 13, weight: .bold))
                                .foregroundStyle(Theme.text)
                            Text("除「图片转二维码」以外，所有工具都在本机计算，不联网、不上传、不收集任何信息。\n\n图片转二维码会把压缩后的图片上传到公共图床（BasePic / Catbox / Telegraph，都不需要账号与密钥），成功后把图片直链编进二维码，微信扫码可直接看图；图片会公开在公网，留存时间与大小限制由各站点决定。")
                                .font(.system(size: 12))
                                .foregroundStyle(Theme.secondary)
                                .fixedSize(horizontal: false, vertical: true)
                        }

                        if let url = URL(string: Config.repoURL) {
                            Link(destination: url) {
                                HStack {
                                    Text("GitHub 仓库")
                                        .font(.system(size: 14))
                                        .foregroundStyle(Theme.text)
                                    Spacer()
                                    Image(systemName: "arrow.up.right")
                                        .font(.system(size: 12, weight: .semibold))
                                        .foregroundStyle(Theme.secondary)
                                }
                                .padding(.horizontal, 16)
                                .padding(.vertical, 14)
                                .frame(maxWidth: .infinity)
                                .waveCard()
                            }
                        }

                        Text(Config.copyright)
                            .font(.system(size: 11))
                            .foregroundStyle(Theme.muted)
                            .padding(.top, 4)
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 4)
                    .padding(.bottom, 28)
                }
            }
        }
        .toolbar(.hidden, for: .navigationBar)
    }

    private var divider: some View {
        Rectangle().fill(Theme.divider).frame(height: 1)
    }

    private func card<Content: View>(alignment: HorizontalAlignment = .center,
                                     @ViewBuilder _ content: () -> Content) -> some View {
        VStack(alignment: alignment, spacing: 10) { content() }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
            .frame(maxWidth: .infinity, alignment: alignment == .leading ? .leading : .center)
            .waveCard()
    }

    private func infoRow(_ k: String, _ v: String) -> some View {
        HStack {
            Text(k)
                .font(.system(size: 13))
                .foregroundStyle(Theme.secondary)
            Spacer()
            Text(v)
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(Theme.text)
        }
    }
}
