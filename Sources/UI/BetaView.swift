import SwiftUI

/// 「内测」标签页：输入内测码解锁内部工具
struct BetaView: View {
    @AppStorage("wave.beta.unlocked") private var unlocked = false
    @State private var code = ""
    @State private var errorText: String?

    /// 内置内测码（不区分大小写、忽略首尾空格）
    private let builtinCode = "GUNMU6767"

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                header
                if unlocked { unlockedCard } else { lockCard }
                footnote
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 34)
        }
        .background(GunmuBackground())
        .navigationTitle(L.t("内测", "Beta"))
        .navigationBarTitleDisplayMode(.inline)
        .scrollDismissesKeyboard(.interactively)
    }

    // MARK: 头部

    private var header: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity(0.14))
                Image(systemName: "testtube.2")
                    .font(.system(size: 22))
                    .foregroundStyle(Color.gunmuPrimary)
            }
            .frame(width: 52, height: 52)

            VStack(alignment: .leading, spacing: 3) {
                HStack(spacing: 6) {
                    Text(L.t("内测", "Beta"))
                        .font(.system(size: 17, weight: .bold))
                        .foregroundStyle(Color.gunmuText)
                    BetaBadge()
                }
                Text(L.t("输入内测码，提前试用内部工具", "Enter a beta code to try internal tools"))
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuSub)
            }
            Spacer(minLength: 0)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: 未解锁

    private var lockCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Image(systemName: "lock.fill")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .frame(width: 20, height: 20)
                    .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                Text(L.t("内测码", "Beta code"))
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
            }

            HStack(spacing: 10) {
                Image(systemName: "key.fill")
                    .font(.system(size: 13))
                    .foregroundStyle(Color.gunmuSub)
                TextField(L.t("请输入内测码", "Enter beta code"), text: $code)
                    .font(.system(size: 16, weight: .medium, design: .monospaced))
                    .textInputAutocapitalization(.characters)
                    .autocorrectionDisabled()
                    .foregroundStyle(Color.gunmuText)
                    .onSubmit { verify() }
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 13)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(Color.gunmuField)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .strokeBorder(Color.gunmuPrimary.opacity(0.16), lineWidth: 1)
            )

            if let err = errorText {
                HStack(spacing: 6) {
                    Image(systemName: "exclamationmark.circle.fill")
                        .font(.system(size: 11))
                    Text(err)
                        .font(.system(size: 12))
                }
                .foregroundStyle(Color(hex: 0xD8624A))
            }

            Button {
                hideKeyboard()
                Haptics.tap()
                verify()
            } label: {
                Text(L.t("验证内测码", "Verify"))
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
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: 已解锁

    private var unlockedCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: "checkmark.seal.fill")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .frame(width: 20, height: 20)
                    .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                Text(L.t("内测工具", "Beta tools"))
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
                Text(L.t("已解锁", "Unlocked"))
                    .font(.system(size: 10, weight: .bold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .padding(.horizontal, 6)
                    .padding(.vertical, 2)
                    .background(Capsule().fill(Color.gunmuPrimary.opacity(0.14)))
            }

            NavigationLink {
                GunmuBetaView()
            } label: {
                HStack(spacing: 12) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 13, style: .continuous)
                            .fill(Color.gunmuPrimary.opacity(0.14))
                        Image(systemName: "waveform.path")
                            .font(.system(size: 18, weight: .semibold))
                            .foregroundStyle(Color.gunmuPrimary)
                    }
                    .frame(width: 44, height: 44)

                    VStack(alignment: .leading, spacing: 2) {
                        HStack(spacing: 6) {
                            Text("滚木")
                                .font(.system(size: 15, weight: .semibold))
                                .foregroundStyle(Color.gunmuText)
                            BetaBadge()
                        }
                        Text(L.t("内部构建，功能陆续加入", "Internal build, features coming"))
                            .font(.system(size: 11))
                            .foregroundStyle(Color.gunmuSub)
                    }
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.right")
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundStyle(Color.gunmuSub.opacity(0.7))
                }
                .padding(12)
                .background(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(Color.gunmuField)
                )
            }
            .buttonStyle(.plain)

            Button {
                Haptics.tap(.light)
                withAnimation(.easeOut(duration: 0.2)) {
                    unlocked = false
                    code = ""
                    errorText = nil
                }
            } label: {
                Text(L.t("退出内测（清空内测码）", "Leave beta (clear code)"))
                    .font(.system(size: 12))
                    .foregroundStyle(Color.gunmuSub)
            }
            .buttonStyle(.plain)
            .padding(.top, 2)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    private var footnote: some View {
        Text(L.t("内测码只在本机校验，不上传、不联网。内测工具可能不稳定，别拿它处理重要数据。",
                 "The code is checked on-device only — nothing is uploaded. Beta tools may be unstable; avoid using them on important data."))
            .font(.system(size: 11))
            .foregroundStyle(Color.gunmuSub)
            .lineSpacing(3)
            .padding(.horizontal, 2)
            .padding(.top, 4)
    }

    // MARK: 校验

    private func verify() {
        let input = code.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
        if input.isEmpty {
            errorText = L.t("请输入内测码", "Enter a beta code")
            return
        }
        if input == builtinCode {
            errorText = nil
            code = ""
            withAnimation(.easeOut(duration: 0.22)) { unlocked = true }
            Haptics.tap()
        } else {
            errorText = L.t("内测码不正确", "That code is not valid")
        }
    }
}

/// 内测工具占位页：这一版只显示名称
struct GunmuBetaView: View {
    var body: some View {
        ZStack {
            GunmuBackground()
            VStack(spacing: 10) {
                Text("滚木 67")
                    .font(.system(size: 42, weight: .bold, design: .rounded))
                    .foregroundStyle(Color.gunmuText)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .navigationTitle("滚木")
        .navigationBarTitleDisplayMode(.inline)
    }
}
