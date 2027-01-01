import SwiftUI

// MARK: - 关于 / 设置（照离线版 Wave 的 SettingsView）

struct SettingsView: View {
    @AppStorage("wave.haptics") private var haptics = true
    @AppStorage("wave.appearance") private var appearance = "system"
    @AppStorage("wave.lang") private var lang = "system"

    @State private var showLicenses = false
    @State private var showInstall = false
    @State private var showAgreement = false
    @State private var themeExpanded = false
    @State private var langExpanded = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                brandCard

                compatibilityCard
                footNote(L.t("Wave-Wifi 默认离线、不登录、无广告；只有「图片转二维码」会把选中的图片上传到公共图床。",
                             "Wave-Wifi works offline, needs no account and shows no ads. Only Image → QR uploads the picture you pick to a public image host."))

                SectionTitle(text: L.t("偏好", "Preferences"))
                preferencesCard
                footNote(L.t("主题可跟随系统；切换语言后，工具名称、字段名与按钮立即更新。",
                             "Theme can follow the system; switching language updates tool names, labels and buttons right away."))

                agreementCard
                licenseCard

                footerVersion
            }
            .padding(16)
        }
        .background(GunmuBackground())
        .navigationTitle(L.t("关于", "About"))
        .sheet(isPresented: $showLicenses) { LicenseSheet() }
        .sheet(isPresented: $showInstall) { InstallSheet() }
        .sheet(isPresented: $showAgreement) { UserAgreementSheet() }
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
                    Text(L.t("工具箱", "Toolbox"))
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
            rowLabel(L.t("兼容性", "Compatibility"), value: "iOS 16.0+", showChevron: true)

            Divider().opacity(0.35)

            Button {
                Haptics.tap()
                showInstall = true
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "questionmark.circle")
                        .font(.system(size: 18))
                        .foregroundStyle(Color.gunmuPrimary)
                    Text(L.t("安装指南", "Setup Guide"))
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
            rowLabel(L.t("主题", "Theme"),
                     value: (Appearance(rawValue: appearance) ?? .system).title,
                     dropArrow: true, expanded: themeExpanded)
                .contentShape(Rectangle())
                .onTapGesture {
                    Haptics.tap()
                    withAnimation(.easeInOut(duration: 0.22)) {
                        themeExpanded.toggle()
                        if themeExpanded { langExpanded = false }
                    }
                }

            if themeExpanded {
                optionStack {
                    ForEach(Appearance.allCases) { item in
                        optionRow(item.title, selected: appearance == item.rawValue,
                                  beta: item.isBeta) {
                            appearance = item.rawValue
                            withAnimation(.easeInOut(duration: 0.18)) { themeExpanded = false }
                        }
                    }
                }
            }

            Divider().opacity(0.35)

            HStack {
                Text(L.t("震动反馈", "Haptics"))
                    .font(.system(size: 15))
                    .foregroundStyle(Color.gunmuText)
                Spacer()
                Toggle("", isOn: $haptics)
                    .tint(.gunmuPrimary)
                    .labelsHidden()
            }
            .padding(18)

            Divider().opacity(0.35)

            rowLabel(L.t("语言", "Language"),
                     value: (AppLanguage(rawValue: lang) ?? .system).title,
                     dropArrow: true, expanded: langExpanded)
                .contentShape(Rectangle())
                .onTapGesture {
                    Haptics.tap()
                    withAnimation(.easeInOut(duration: 0.22)) {
                        langExpanded.toggle()
                        if langExpanded { themeExpanded = false }
                    }
                }

            if langExpanded {
                optionStack {
                    ForEach(AppLanguage.allCases) { item in
                        optionRow(item.title, selected: lang == item.rawValue) {
                            lang = item.rawValue
                            withAnimation(.easeInOut(duration: 0.18)) { langExpanded = false }
                        }
                    }
                }
            }
        }
        .gunmuGlass(corner: 18)
    }

    // MARK: 用户协议
    private var agreementCard: some View {
        Button {
            Haptics.tap()
            showAgreement = true
        } label: {
            HStack(spacing: 12) {
                Image(systemName: "doc.text")
                    .font(.system(size: 18))
                    .foregroundStyle(Color.gunmuPrimary)
                Text(L.t("用户协议", "Terms of Use"))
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
                Text(L.t("鸣谢与许可", "Credits & Licenses"))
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

    private func optionRow(_ title: String, selected: Bool, beta: Bool = false,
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
                if beta { BetaBadge() }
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
                    section(L.t("应用自有内容", "First-party"),
                            L.t("应用代码、工具图标、界面配色与布局均为作者自绘，随本项目以 MIT 许可证发布，许可证全文见仓库 LICENSE。",
                                "App code, tool icons, colors and layouts are original work, released under the MIT license; the full text is in the repository LICENSE."))
                    section(L.t("系统框架", "System frameworks"),
                            L.t("二维码生成使用 Apple CoreImage；图片压缩与相册读写使用 UIKit / PhotosUI，均为 Apple 提供的系统框架。",
                                "QR generation uses Apple CoreImage; image compression and photo access use UIKit / PhotosUI, all Apple system frameworks."))
                    section(L.t("第三方服务", "Third-party services"),
                            L.t("「图片转二维码」使用 BasePic、Catbox、Telegraph 三家免密钥公共图床，均为第三方免费服务，可用性与图片留存时间由各站点决定。",
                                "Image → QR relies on BasePic, Catbox and Telegraph, three free keyless image hosts. Availability and retention are up to each site."))
                    section(L.t("致谢", "Acknowledgments"),
                            L.t("@伦哥，梦想哭了等 4 名用户",
                                "@伦哥, 梦想哭了 and 3 other users"))
                }
                .padding(16)
            }
            .background(GunmuBackground())
            .navigationTitle(L.t("鸣谢与许可", "Credits & Licenses"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(L.t("关闭", "Close")) { dismiss() }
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
                    Text(L.t("这是未签名的 IPA，需要自己签名后才能装进 iPhone（iOS 16.0 及以上）。",
                             "This is an unsigned IPA — you need to sign it yourself before installing on iPhone (iOS 16.0+)."))
                        .font(.system(size: 13))
                        .foregroundStyle(Color.gunmuSub)
                        .lineSpacing(3)

                    step("1",
                         L.t("下载 IPA", "Download the IPA"),
                         L.t("把 Wave-Wifi 的 IPA 存到电脑或手机里。",
                             "Save the Wave-Wifi IPA to your computer or phone."))
                    step("2",
                         L.t("签名", "Sign it"),
                         L.t("电脑端可用 Sideloadly（Windows / macOS）；手机端可用 AltStore、eSign 等。填自己的 Apple ID 即可，免费账号签名有效期 7 天。",
                             "Use Sideloadly on Windows / macOS, or AltStore and eSign on the phone. Your own Apple ID is enough; free accounts expire in 7 days."))
                    step("3",
                         L.t("信任描述文件", "Trust the profile"),
                         L.t("装好后到「设置 → 通用 → VPN 与设备管理」里信任对应描述文件，才能打开。",
                             "After installing, trust the profile in Settings → General → VPN & Device Management."))
                    step("4",
                         L.t("联网说明", "About networking"),
                         L.t("50 个离线工具不联网也能用；只有「图片转二维码」需要网络，会把图片上传到公共图床。",
                             "The 50 offline tools work without a network. Only Image → QR needs it and uploads to a public image host."))
                }
                .padding(16)
            }
            .background(GunmuBackground())
            .navigationTitle(L.t("安装指南", "Setup Guide"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(L.t("关闭", "Close")) { dismiss() }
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
