import SwiftUI

// MARK: - 关于 / 设置（照离线版 Wave 的 SettingsView）

struct SettingsView: View {
    @AppStorage("wave.haptics") private var haptics = true
    @AppStorage("wave.appearance") private var appearance = "system"

    @State private var showLicenses = false
    @State private var showInstall = false
    @State private var themeExpanded = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                brandCard

                compatibilityCard
                footNote("Wave-Wifi 默认离线、不登录、无广告；只有「图片转二维码」会把选中的图片上传到公共图床。")

                SectionTitle(text: "偏好")
                preferencesCard
                footNote("主题可跟随系统；关闭震动反馈后，点击卡片与按钮不再有轻微震动。")

                licenseCard

                footerVersion
            }
            .padding(16)
        }
        .background(GunmuBackground())
        .navigationTitle("关于")
        .sheet(isPresented: $showLicenses) { LicenseSheet() }
        .sheet(isPresented: $showInstall) { InstallSheet() }
    }

    // MARK: 品牌卡
    private var brandCard: some View {
        VStack(spacing: 0) {
            HStack(spacing: 14) {
                ZStack {
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(Color.gunmuPrimary.opacity(0.14))
                    WaveMark()
                        .stroke(Color.gunmuPrimary, style: StrokeStyle(lineWidth: 3, lineCap: .round))
                        .frame(width: 26, height: 12)
                }
                .frame(width: 46, height: 46)

                VStack(alignment: .leading, spacing: 2) {
                    Text("Wave-Wifi")
                        .font(.system(size: 20, weight: .bold))
                        .foregroundStyle(Color.gunmuText)
                    Text("工具箱")
                        .font(.system(size: 12))
                        .foregroundStyle(Color.gunmuSub)
                }
                Spacer()
            }
            .padding(18)

            Divider().opacity(0.35)

            Link(destination: URL(string: Config.repoURL)!) {
                HStack(spacing: 12) {
                    Image(systemName: "chevron.left.forwardslash.chevron.right")
                        .font(.system(size: 16))
                        .foregroundStyle(Color.gunmuPrimary)
                    Text("Juzi-De-Juzi/Wave-Wifi")
                        .font(.system(size: 15, weight: .medium))
                        .foregroundStyle(Color.gunmuPrimary)
                    Spacer()
                    Image(systemName: "arrow.up.right")
                        .font(.system(size: 14))
                        .foregroundStyle(Color.gunmuSub)
                }
                .padding(18)
            }
            .buttonStyle(.plain)
        }
        .gunmuGlass(corner: 20)
    }

    // MARK: 兼容性卡
    private var compatibilityCard: some View {
        VStack(spacing: 0) {
            rowLabel("兼容性", value: "iOS 16.0+", showChevron: true)

            Divider().opacity(0.35)

            Button {
                Haptics.tap()
                showInstall = true
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "questionmark.circle")
                        .font(.system(size: 18))
                        .foregroundStyle(Color.gunmuPrimary)
                    Text("安装指南")
                        .font(.system(size: 15))
                        .foregroundStyle(Color.gunmuText)
                    Spacer()
                    chevron
                }
                .padding(18)
            }
            .buttonStyle(.plain)
        }
        .gunmuGlass(corner: 18)
    }

    // MARK: 偏好卡
    private var preferencesCard: some View {
        VStack(spacing: 0) {
            rowLabel("主题",
                     value: (Appearance(rawValue: appearance) ?? .system).title,
                     dropArrow: true, expanded: themeExpanded)
                .contentShape(Rectangle())
                .onTapGesture {
                    Haptics.tap()
                    withAnimation(.easeInOut(duration: 0.22)) {
                        themeExpanded.toggle()
                    }
                }

            if themeExpanded {
                optionStack {
                    ForEach(Appearance.allCases) { item in
                        optionRow(item.title, selected: appearance == item.rawValue) {
                            appearance = item.rawValue
                            withAnimation(.easeInOut(duration: 0.18)) { themeExpanded = false }
                        }
                    }
                }
            }

            Divider().opacity(0.35)

            HStack {
                Text("震动反馈")
                    .font(.system(size: 15))
                    .foregroundStyle(Color.gunmuText)
                Spacer()
                Toggle("", isOn: $haptics)
                    .tint(.gunmuPrimary)
                    .labelsHidden()
            }
            .padding(18)

            Divider().opacity(0.35)

            rowLabel("语言", value: "简体中文")
        }
        .gunmuGlass(corner: 18)
    }

    // MARK: 鸣谢与许可
    private var licenseCard: some View {
        Button {
            Haptics.tap()
            showLicenses = true
        } label: {
            HStack(spacing: 12) {
                Image(systemName: "book.closed")
                    .font(.system(size: 18))
                    .foregroundStyle(Color.gunmuPrimary)
                Text("鸣谢与许可")
                    .font(.system(size: 15))
                    .foregroundStyle(Color.gunmuText)
                Spacer()
                chevron
            }
            .padding(18)
        }
        .buttonStyle(.plain)
        .gunmuGlass(corner: 18)
    }

    // MARK: 底部版本信息
    private var footerVersion: some View {
        VStack(spacing: 4) {
            Text("Version \(Config.versionNumber) (\(Config.buildNumber))")
                .font(.system(size: 12, weight: .medium))
            Text("Developed by JZH")
            Text("© 2026 Juzi-De-Juzi")
        }
        .font(.system(size: 12))
        .foregroundStyle(Color.gunmuSub)
        .frame(maxWidth: .infinity)
        .padding(.top, 12)
    }

    private var chevron: some View {
        Image(systemName: "chevron.right")
            .font(.system(size: 13))
            .foregroundStyle(Color.gunmuSub)
    }

    private func rowLabel(_ title: String, value: String,
                          showChevron: Bool = false,
                          dropArrow: Bool = false,
                          expanded: Bool = false) -> some View {
        HStack(spacing: 12) {
            Text(title)
                .font(.system(size: 15))
                .foregroundStyle(Color.gunmuText)
            Spacer()
            Text(value)
                .font(.system(size: 14))
                .foregroundStyle(Color.gunmuSub)
            if dropArrow {
                Image(systemName: "chevron.down")
                    .font(.system(size: 12))
                    .foregroundStyle(Color.gunmuSub)
                    .rotationEffect(.degrees(expanded ? 180 : 0))
            }
            if showChevron { chevron }
        }
        .padding(18)
    }

    /// 行内展开的选项列表：内嵌在偏好卡内部，不弹系统浮层。
    private func optionStack<Content: View>(@ViewBuilder _ content: () -> Content) -> some View {
        VStack(spacing: 0) { content() }
            .padding(.vertical, 6)
            .padding(.horizontal, 6)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity(0.07))
            )
            .padding(.horizontal, 18)
            .padding(.bottom, 12)
    }

    private func optionRow(_ title: String, selected: Bool,
                           action: @escaping () -> Void) -> some View {
        Button(action: {
            Haptics.tap(.light)
            action()
        }) {
            HStack(spacing: 12) {
                Image(systemName: "checkmark")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .opacity(selected ? 1 : 0)
                Text(title)
                    .font(.system(size: 15))
                    .foregroundStyle(Color.gunmuText)
                Spacer()
            }
            .padding(.vertical, 11)
            .padding(.horizontal, 10)
        }
        .buttonStyle(.plain)
    }

    private func footNote(_ text: String) -> some View {
        Text(text)
            .font(.system(size: 12))
            .foregroundStyle(Color.gunmuSub)
            .lineSpacing(3)
            .padding(.horizontal, 6)
    }
}

// MARK: - 鸣谢与许可（弹层）

struct LicenseSheet: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    section("应用自有内容",
                            "应用代码、工具图标、界面配色与布局均为作者自绘，随本项目以 MIT 许可证发布，许可证全文见仓库 LICENSE。")
                    section("系统框架",
                            "二维码生成使用 Apple CoreImage；图片压缩与相册读写使用 UIKit / PhotosUI，均为 Apple 提供的系统框架。")
                    section("第三方服务",
                            "「图片转二维码」使用 BasePic、Catbox、Telegraph 三家免密钥公共图床，均为第三方免费服务，可用性与图片留存时间由各站点决定。")
                    section("致谢",
                            "感谢所有试用与反馈的用户。")
                }
                .padding(16)
            }
            .background(GunmuBackground())
            .navigationTitle("鸣谢与许可")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("关闭") { dismiss() }
                }
            }
        }
        .tint(.gunmuPrimary)
    }

    private func section(_ title: String, _ body: String) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(Color.gunmuText)
            Text(body)
                .font(.system(size: 13))
                .foregroundStyle(Color.gunmuSub)
                .lineSpacing(3)
        }
    }
}

// MARK: - 安装指南（弹层）

struct InstallSheet: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("这是未签名的 IPA，需要自己签名后才能装进 iPhone（iOS 16.0 及以上）。")
                        .font(.system(size: 13))
                        .foregroundStyle(Color.gunmuSub)
                        .lineSpacing(3)

                    step("1", "下载 IPA", "把 Wave-Wifi 的 IPA 存到电脑或手机里。")
                    step("2", "签名", "电脑端可用 Sideloadly（Windows / macOS）；手机端可用 AltStore、eSign 等。填自己的 Apple ID 即可，免费账号签名有效期 7 天。")
                    step("3", "信任描述文件", "装好后到「设置 → 通用 → VPN 与设备管理」里信任对应描述文件，才能打开。")
                    step("4", "联网说明", "50 个离线工具不联网也能用；只有「图片转二维码」需要网络，会把图片上传到公共图床。")
                }
                .padding(16)
            }
            .background(GunmuBackground())
            .navigationTitle("安装指南")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("关闭") { dismiss() }
                }
            }
        }
        .tint(.gunmuPrimary)
    }

    private func step(_ n: String, _ title: String, _ body: String) -> some View {
        HStack(alignment: .top, spacing: 12) {
            Text(n)
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(Color.gunmuPrimary)
                .frame(width: 26, height: 26)
                .background(Circle().fill(Color.gunmuPrimary.opacity(0.14)))

            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(Color.gunmuText)
                Text(body)
                    .font(.system(size: 13))
                    .foregroundStyle(Color.gunmuSub)
                    .lineSpacing(3)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 0)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }
}
