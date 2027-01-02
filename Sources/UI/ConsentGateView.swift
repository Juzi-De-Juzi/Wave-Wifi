import SwiftUI
import UIKit

// MARK: - 本地记录「读过的版本」

/// 只在本机记账：记录用户同意过的版本（版本号 + build）。
/// 换版本 / 重新安装后 key 变了，会重新弹一次。
enum AgreementStore {
    private static let key = "wave.agreedVersion"

    static var currentKey: String { "\(Config.versionNumber)#\(Config.buildNumber)" }

    static var needsConsent: Bool {
        UserDefaults.standard.string(forKey: key) != currentKey
    }

    static func accept() {
        UserDefaults.standard.set(currentKey, forKey: key)
    }

    static func reset() {
        UserDefaults.standard.removeObject(forKey: key)
    }
}

// MARK: - 首次启动 / 更新后首启的协议弹窗

struct ConsentGateView: View {
    var onAgree: () -> Void

    var body: some View {
        ZStack {
            GunmuBackground()

            VStack(spacing: 0) {
                header

                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        ForEach(AgreementText.blocks) { block in
                            VStack(alignment: .leading, spacing: 6) {
                                Text(block.title)
                                    .font(.system(size: 14, weight: .semibold))
                                    .foregroundStyle(Color.gunmuText)
                                Text(block.body)
                                    .font(.system(size: 12.5))
                                    .foregroundStyle(Color.gunmuSub)
                                    .lineSpacing(4)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .gunmuGlass(corner: 18)
                    .padding(.horizontal, 16)
                    .padding(.bottom, 12)
                }
                .scrollIndicators(.hidden)

                bottomBar
            }
            .padding(.top, 8)
        }
        .interactiveDismissDisabled(true)
    }

    private var header: some View {
        VStack(spacing: 10) {
            HStack(spacing: 10) {
                ZStack {
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(Color.gunmuPrimary.opacity(0.14))
                    WaveMark()
                        .stroke(Color.gunmuPrimary,
                                style: StrokeStyle(lineWidth: 2.4, lineCap: .round))
                        .frame(width: 22, height: 10)
                }
                .frame(width: 40, height: 40)
                VStack(alignment: .leading, spacing: 2) {
                    Text(L.t("用户协议", "Terms of Use"))
                        .font(.system(size: 20, weight: .bold))
                        .foregroundStyle(Color.gunmuText)
                    Text(Config.versionFull)
                        .font(.system(size: 11))
                        .foregroundStyle(Color.gunmuSub)
                }
                Spacer(minLength: 0)
            }

            Text(L.t("继续使用前，请阅读并同意以下条款。",
                     "Please read and accept the terms below before using the app."))
                .font(.system(size: 12.5))
                .foregroundStyle(Color.gunmuSub)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.horizontal, 20)
        .padding(.top, 12)
        .padding(.bottom, 14)
    }

    private var bottomBar: some View {
        VStack(spacing: 10) {
            Button {
                Haptics.success()
                AgreementStore.accept()
                onAgree()
            } label: {
                Text(L.t("已阅读并同意", "I have read and agree"))
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundStyle(Color.gunmuOnPrimary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 15)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(Color.gunmuPrimary)
                    )
                    .shadow(color: Color.gunmuPrimary.opacity(0.28), radius: 12, x: 0, y: 6)
            }
            .buttonStyle(.plain)

            Button {
                Haptics.tap(.light)
                leaveApp()
            } label: {
                Text(L.t("不同意并退出", "Disagree and quit"))
                    .font(.system(size: 15, weight: .medium))
                    .foregroundStyle(Color.gunmuSub)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 13)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .strokeBorder(Color.gunmuGlassEdge, lineWidth: 1)
                    )
            }
            .buttonStyle(.plain)

            Text(L.t("同意状态只记在这台手机上；更新应用后会再提示一次。",
                     "Your choice is stored on this device only; an app update asks again."))
                .font(.system(size: 10.5))
                .foregroundStyle(Color.gunmuSub.opacity(0.85))
                .multilineTextAlignment(.center)
                .padding(.top, 2)
        }
        .padding(.horizontal, 20)
        .padding(.bottom, 12)
    }

    /// 不同意：直接退出应用（下次打开会重新弹）
    private func leaveApp() {
        AgreementStore.reset()
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) {
            exit(0)
        }
    }
}
