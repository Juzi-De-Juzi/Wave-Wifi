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
    @AppStorage("wave.tab") private var tab = 0

    private var scheme: ColorScheme? {
        switch appearance {
        case "light": return .light
        case "dark": return .dark
        default: return nil
        }
    }

    var body: some View {
        TabView(selection: $tab) {
            NavigationStack {
                HomeView()
            }
            .tabItem { Label("工具箱", systemImage: "square.grid.2x2") }
            .tag(0)

            NavigationStack {
                SettingsView()
            }
            .tabItem { Label("设置", systemImage: "gearshape") }
            .tag(1)
        }
        .tint(.gunmuPrimary)
        .preferredColorScheme(scheme)
    }
}
