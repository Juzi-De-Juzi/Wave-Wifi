import SwiftUI

@main
struct WaveWifiApp: App {
    @AppStorage("themeMode") private var themeMode = 0

    private var scheme: ColorScheme? {
        switch themeMode {
        case 1: return .light
        case 2: return .dark
        default: return nil
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .preferredColorScheme(scheme)
        }
    }
}
