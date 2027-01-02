import SwiftUI

@main
struct WaveWifiApp: App {
    var body: some Scene {
        WindowGroup {
            RootView()
        }
    }
}

/// 与离线版 Wave 同一套结构：系统 TabView + 两个 NavigationStack
struct RootView: View {
    @AppStorage("wave.appearance") private var appearance = "system"
    /// 换版本或重装后需要重新同意一次用户协议
    @State private var needsConsent = AgreementStore.needsConsent
    @AppStorage("wave.lang") private var lang = "system"
    @AppStorage("wave.tab") private var tab = 0

    private var scheme: ColorScheme? {
        (Appearance(rawValue: appearance) ?? .system).scheme
    }

    var body: some View {
        TabView(selection: $tab) {
            NavigationStack {
                HomeView()
                    // 只重建页面内容，不动 TabView 本身：切语言后仍停在当前标签页
                    .id(lang)
            }
            .tabItem { Label(L.t("工具箱", "Tools"), systemImage: "square.grid.2x2") }
            .tag(0)

            NavigationStack {
                SettingsView()
                    .id(lang)
            }
            .tabItem { Label(L.t("关于", "About"), systemImage: "info.circle") }
            .tag(1)

            NavigationStack {
                BetaView()
                    .id(lang)
            }
            .tabItem { Label(L.t("内测", "Beta"), systemImage: "testtube.2") }
            .tag(2)
        }
        .tint(.gunmuPrimary)
        .preferredColorScheme(scheme)
        .fullScreenCover(isPresented: $needsConsent) {
            ConsentGateView {
                needsConsent = false
            }
        }
        // 主题色是运行时解析的调色板，换主题时整棵树重建一次才能全部重绘
        .id(appearance)
    }
}
