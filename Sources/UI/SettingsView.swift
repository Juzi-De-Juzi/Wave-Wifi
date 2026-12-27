import SwiftUI
import UIKit

/// 设置页（照离线版 Wave iOS「关于」页：大标题 + 玻璃卡片 + 偏好分组）
struct SettingsView: View {
    @AppStorage("themeMode") private var themeMode = 0
    @AppStorage("haptic") private var haptic = true

    @State private var showInstall = false
    @State private var showCredits = false

    private var themeText: String {
        switch themeMode {
        case 1: return "浅色"
        case 2: return "深色"
        default: return "跟随系统"
        }
    }

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(alignment: .leading, spacing: 0) {
                Text("关于")
                    .font(.system(size: 34, weight: .bold))
                    .foregroundStyle(Theme.text)
                    .padding(.top, 10)
                    .padding(.bottom, 18)

                appCard
                    .padding(.bottom, 14)

                infoCard
                    .padding(.bottom, 10)

                caption("Wave-Wifi 默认离线、不登录、无广告；只有「图片转二维码」会把选中的图片上传到公共图床。")

                sectionLabel("偏好")

                prefsCard
                    .padding(.bottom, 10)

                caption("主题可跟随系统；关闭震动反馈后，点击卡片不再有轻微震动。")

                creditsCard
                    .padding(.bottom, 18)

                VStack(spacing: 4) {
                    Text("Version \(Config.versionNumber) (\(Config.buildNumber))")
                        .font(.system(size: 13))
                        .foregroundStyle(Theme.secondary)
                    Text("Developed by JZH")
                        .font(.system(size: 13))
                        .foregroundStyle(Theme.secondary)
                }
                .frame(maxWidth: .infinity)
                .padding(.bottom, 120)
            }
            .padding(.horizontal, 16)
        }
        .sheet(isPresented: $showInstall) { InstallGuideView() }
        .sheet(isPresented: $showCredits) { CreditsView() }
    }

    // MARK: - 应用信息卡

    private var appCard: some View {
        VStack(spacing: 0) {
            HStack(spacing: 14) {
                Image("AppLogo")
                    .resizable()
                    .scaledToFill()
                    .frame(width: 56, height: 56)
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))

                VStack(alignment: .leading, spacing: 3) {
                    Text("Wave-Wifi")
                        .font(.system(size: 22, weight: .bold))
                        .foregroundStyle(Theme.text)
                    Text("工具箱")
                        .font(.system(size: 13))
                        .foregroundStyle(Theme.secondary)
                }

                Spacer(minLength: 0)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 16)

            divider

            if let url = URL(string: Config.repoURL) {
                Link(destination: url) {
                    HStack(spacing: 10) {
                        Image(systemName: "chevron.left.forwardslash.chevron.right")
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundStyle(Theme.accent)
                        Text("Juzi-De-Juzi/Wave-Wifi")
                            .font(.system(size: 17))
                            .foregroundStyle(Theme.accent)
                        Spacer(minLength: 0)
                        Image(systemName: "arrow.up.right")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundStyle(Theme.secondary)
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 16)
                    .contentShape(Rectangle())
                }
                .buttonStyle(PressableCardStyle())
            }
        }
        .waveCard()
    }

    // MARK: - 兼容性 / 安装指南

    private var infoCard: some View {
        VStack(spacing: 0) {
            HStack {
                Text("兼容性")
                    .font(.system(size: 17))
                    .foregroundStyle(Theme.text)
                Spacer()
                Text("iOS 16.0+")
                    .font(.system(size: 15))
                    .foregroundStyle(Theme.secondary)
                Image(systemName: "chevron.right")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(Theme.muted)
                    .padding(.leading, 4)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 16)

            divider

            Button {
                Haptics.tap()
                showInstall = true
            } label: {
                HStack(spacing: 10) {
                    Image(systemName: "questionmark.circle")
                        .font(.system(size: 17, weight: .regular))
                        .foregroundStyle(Theme.accent)
                    Text("安装指南")
                        .font(.system(size: 17))
                        .foregroundStyle(Theme.text)
                    Spacer()
                    Image(systemName: "chevron.right")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(Theme.muted)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 16)
                .contentShape(Rectangle())
            }
            .buttonStyle(PressableCardStyle())
        }
        .waveCard()
    }

    // MARK: - 偏好

    private var prefsCard: some View {
        VStack(spacing: 0) {
            Menu {
                Button("跟随系统") { themeMode = 0 }
                Button("浅色") { themeMode = 1 }
                Button("深色") { themeMode = 2 }
            } label: {
                HStack {
                    Text("主题")
                        .font(.system(size: 17))
                        .foregroundStyle(Theme.text)
                    Spacer()
                    Text(themeText)
                        .font(.system(size: 15))
                        .foregroundStyle(Theme.secondary)
                    Image(systemName: "chevron.down")
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundStyle(Theme.muted)
                        .padding(.leading, 4)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 16)
                .contentShape(Rectangle())
            }

            divider

            HStack {
                Text("震动反馈")
                    .font(.system(size: 17))
                    .foregroundStyle(Theme.text)
                Spacer()
                Toggle("", isOn: $haptic)
                    .labelsHidden()
                    .tint(Theme.accent)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)

            divider

            HStack {
                Text("语言")
                    .font(.system(size: 17))
                    .foregroundStyle(Theme.text)
                Spacer()
                Text("简体中文")
                    .font(.system(size: 15))
                    .foregroundStyle(Theme.secondary)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 16)
        }
        .waveCard()
    }

    // MARK: - 鸣谢与许可

    private var creditsCard: some View {
        Button {
            Haptics.tap()
            showCredits = true
        } label: {
            HStack(spacing: 10) {
                Image(systemName: "book.closed")
                    .font(.system(size: 17, weight: .regular))
                    .foregroundStyle(Theme.accent)
                Text("鸣谢与许可")
                    .font(.system(size: 17))
                    .foregroundStyle(Theme.text)
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(Theme.muted)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 16)
            .contentShape(Rectangle())
        }
        .buttonStyle(PressableCardStyle())
        .waveCard()
    }

    // MARK: - 小件

    private var divider: some View {
        Rectangle()
            .fill(Theme.divider)
            .frame(height: 1)
            .padding(.leading, 16)
    }

    private func caption(_ text: String) -> some View {
        Text(text)
            .font(.system(size: 12))
            .foregroundStyle(Theme.muted)
            .fixedSize(horizontal: false, vertical: true)
            .padding(.horizontal, 4)
            .padding(.bottom, 14)
    }

    private func sectionLabel(_ text: String) -> some View {
        Text(text)
            .font(.system(size: 13))
            .foregroundStyle(Theme.secondary)
            .padding(.horizontal, 4)
            .padding(.bottom, 8)
    }
}

/// 安装指南
struct InstallGuideView: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ZStack {
                WaveBackground()
                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 14) {
                        Text("这是未签名的 IPA，需要自己签名后才能装进 iPhone。")
                            .font(.system(size: 14))
                            .foregroundStyle(Theme.text)

                        step("1", "下载 IPA", "把 Wave-Wifi 的 IPA 存到电脑或手机里（iOS 16.0 及以上）。")
                        step("2", "用工具签名", "电脑端可用 Sideloadly（Windows / macOS）；手机端可用 AltStore、eSign 等。填自己的 Apple ID 即可，免费账号签名有效期 7 天，过期需重新签。")
                        step("3", "安装并信任", "装好后在「设置 → 通用 → VPN 与设备管理」里信任对应描述文件，才能打开。")
                        step("4", "注意联网功能", "50 个离线工具不联网也能用；只有「图片转二维码」需要网络，会把图片上传到公共图床。")

                        Text("正式上架 App Store 之前，分发都只能走这种方式；本应用不上架、不收集任何账号信息。")
                            .font(.system(size: 12))
                            .foregroundStyle(Theme.muted)
                            .padding(.top, 4)
                    }
                    .padding(16)
                }
            }
            .navigationTitle("安装指南")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("完成") { dismiss() }
                }
            }
        }
        .tint(Theme.accent)
    }

    private func step(_ n: String, _ title: String, _ body: String) -> some View {
        HStack(alignment: .top, spacing: 12) {
            Text(n)
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(Theme.accent)
                .frame(width: 24, height: 24)
                .background(Circle().fill(Theme.accent.opacity(0.15)))

            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(Theme.text)
                Text(body)
                    .font(.system(size: 13))
                    .foregroundStyle(Theme.secondary)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 0)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .waveCard(radius: 20)
    }
}

/// 鸣谢与许可
struct CreditsView: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ZStack {
                WaveBackground()
                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 12) {
                        item("Wave 工具箱", "界面与工具设计的母本，由 JZH 开发；Wave-Wifi 是它的联网分支。")
                        item("SF Symbols", "图标来自 Apple 的系统符号库，按 Apple 的许可在应用内使用。")
                        item("BasePic / Catbox / Telegraph", "图片转二维码使用的三家免密钥公共图床，均为第三方免费服务，可用性与留存时间由站点决定。")
                        item("开源协议", "本项目以 MIT 协议开源，许可证全文见仓库 LICENSE 文件。")
                        Text("Version \(Config.versionNumber) (\(Config.buildNumber)) · Developed by JZH")
                            .font(.system(size: 12))
                            .foregroundStyle(Theme.muted)
                            .padding(.top, 6)
                    }
                    .padding(16)
                }
            }
            .navigationTitle("鸣谢与许可")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("完成") { dismiss() }
                }
            }
        }
        .tint(Theme.accent)
    }

    private func item(_ title: String, _ body: String) -> some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(title)
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(Theme.text)
            Text(body)
                .font(.system(size: 13))
                .foregroundStyle(Theme.secondary)
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .waveCard(radius: 20)
    }
}
