import SwiftUI

/// 用户协议（关于 → 用户协议）
struct UserAgreementSheet: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(AgreementText.title)
                            .font(.system(size: 20, weight: .bold))
                            .foregroundStyle(Color.gunmuText)
                        Text(AgreementText.updated)
                            .font(.system(size: 12))
                            .foregroundStyle(Color.gunmuSub)
                            .lineSpacing(3)
                    }

                    ForEach(AgreementText.blocks) { block in
                        VStack(alignment: .leading, spacing: 6) {
                            Text(block.title)
                                .font(.system(size: 14, weight: .semibold))
                                .foregroundStyle(Color.gunmuText)
                            Text(block.body)
                                .font(.system(size: 13))
                                .foregroundStyle(Color.gunmuSub)
                                .lineSpacing(4)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    }

                    Text(L.t("本协议随应用发布，最新版本以应用内展示为准。",
                             "This agreement ships with the App; the version shown in the App is current."))
                        .font(.system(size: 11))
                        .foregroundStyle(Color.gunmuSub)
                        .padding(.top, 6)
                }
                .padding(16)
            }
            .background(GunmuBackground())
            .navigationTitle(AgreementText.title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(L.t("关闭", "Close")) { dismiss() }
                }
            }
        }
        .tint(.gunmuPrimary)
    }
}
