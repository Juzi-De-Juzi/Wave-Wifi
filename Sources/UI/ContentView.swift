import SwiftUI
import UIKit

/// 首页与子页面之间的跳转目标
enum WaveRoute: Hashable {
    case tool(String)
}

enum WaveTab {
    case tools
    case settings
}

/// 底部悬浮胶囊 Tab 栏（照离线版 Wave iOS「工具箱 / 设置」）
struct WaveTabBar: View {
    @Binding var tab: WaveTab

    var body: some View {
        HStack(spacing: 4) {
            item(.tools, icon: "square.grid.2x2.fill", label: "工具箱")
            item(.settings, icon: "gearshape.fill", label: "设置")
        }
        .padding(6)
        .background(
            ZStack {
                Capsule().fill(Theme.tabBarFill)
                Capsule().fill(.ultraThinMaterial)
            }
        )
        .overlay(Capsule().stroke(Theme.stroke, lineWidth: 1))
        .shadow(color: .black.opacity(0.28), radius: 18, y: 8)
        .padding(.bottom, 6)
    }

    private func item(_ target: WaveTab, icon: String, label: String) -> some View {
        let selected = tab == target
        return Button {
            Haptics.tap()
            withAnimation(.easeOut(duration: 0.18)) { tab = target }
        } label: {
            HStack(spacing: 7) {
                Image(systemName: icon)
                    .font(.system(size: 16, weight: .semibold))
                Text(label)
                    .font(.system(size: 15, weight: .semibold))
            }
            .foregroundStyle(selected ? Theme.accent : Theme.secondary)
            .padding(.horizontal, 20)
            .padding(.vertical, 11)
            .background(
                Capsule().fill(selected ? Theme.accent.opacity(0.16) : Color.clear)
            )
        }
        .buttonStyle(.plain)
    }
}

/// 根视图：工具箱 / 设置 两个 Tab
struct ContentView: View {
    @State private var tab: WaveTab = .tools
    @State private var path: [WaveRoute] = []

    var body: some View {
        NavigationStack(path: $path) {
            ZStack(alignment: .bottom) {
                WaveBackground()

                Group {
                    switch tab {
                    case .tools:
                        HomeView(path: $path)
                    case .settings:
                        SettingsView()
                    }
                }

                if path.isEmpty {
                    WaveTabBar(tab: $tab)
                }
            }
            .toolbar(.hidden, for: .navigationBar)
            .navigationDestination(for: WaveRoute.self) { route in
                switch route {
                case .tool(let id):
                    if let def = Tools.all.first(where: { $0.id == id }) {
                        if def.needsCustomScreen {
                            QRCodeToolView()
                        } else {
                            ToolView(def: def)
                        }
                    }
                }
            }
        }
        .tint(Theme.accent)
    }
}

/// 工具箱首页：顶部标题栏 + 搜索 + 三列玻璃卡片墙
struct HomeView: View {
    @Binding var path: [WaveRoute]

    @State private var query = ""

    private var trimmed: String { query.trimmingCharacters(in: .whitespaces) }
    private var searching: Bool { !trimmed.isEmpty }
    private var results: [ToolDef] { Tools.search(trimmed) }

    private let columns = Array(repeating: GridItem(.flexible(), spacing: 10), count: 3)

    var body: some View {
        VStack(spacing: 0) {
            header
            subtitle
            searchBox
            gridScroll
        }
    }

    private var header: some View {
        HStack(spacing: 0) {
            Image(systemName: "slider.horizontal.3")
                .font(.system(size: 19, weight: .regular))
                .foregroundStyle(Theme.accent)
                .frame(width: 40, height: 40)

            Text(Config.homeTitle)
                .font(.system(size: 20, weight: .bold))
                .foregroundStyle(Theme.text)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
                .padding(.horizontal, 10)
                .frame(maxWidth: .infinity, alignment: .trailing)

            Image("AppLogo")
                .resizable()
                .scaledToFill()
                .frame(width: 42, height: 42)
                .clipShape(RoundedRectangle(cornerRadius: 13, style: .continuous))
        }
        .padding(.leading, 14)
        .padding(.trailing, 16)
        .padding(.top, 6)
        .padding(.bottom, 8)
    }

    private var subtitle: some View {
        Text(Config.homeSubtitle)
            .font(.system(size: 13))
            .foregroundStyle(Theme.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.leading, 18)
            .padding(.top, 2)
    }

    private var searchBox: some View {
        HStack(spacing: 7) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(Theme.muted)
            TextField(Config.searchHint, text: $query)
                .font(.system(size: 14))
                .foregroundStyle(Theme.text)
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .submitLabel(.search)
            if !query.isEmpty {
                Button {
                    query = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .font(.system(size: 14))
                        .foregroundStyle(Theme.muted)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 14)
        .frame(height: 44)
        .background(Theme.card)
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(Theme.stroke, lineWidth: 1)
        )
        .padding(.horizontal, 16)
        .padding(.top, 12)
    }

    private var gridScroll: some View {
        ScrollView(showsIndicators: false) {
            VStack(spacing: 0) {
                if searching {
                    if results.isEmpty {
                        emptyResult
                    } else {
                        WaveCategoryHeader(name: "搜索结果", count: results.count)
                        grid(results)
                    }
                } else {
                    ForEach(Tools.groups, id: \.self) { g in
                        let list = Tools.byGroup(g)
                        WaveCategoryHeader(name: g, count: list.count)
                        grid(list)
                    }
                }
            }
            .padding(.horizontal, 14)
            .padding(.top, 2)
            .padding(.bottom, 120)
        }
        .scrollDismissesKeyboard(.interactively)
    }

    private var emptyResult: some View {
        VStack(spacing: 8) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 26))
                .foregroundStyle(Theme.muted)
            Text("没有找到「\(trimmed)」相关的工具")
                .font(.system(size: 13))
                .foregroundStyle(Theme.secondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.top, 60)
    }

    private func grid(_ list: [ToolDef]) -> some View {
        LazyVGrid(columns: columns, alignment: .center, spacing: 10) {
            ForEach(list) { def in
                card(def)
            }
        }
    }

    private func card(_ def: ToolDef) -> some View {
        Button {
            Haptics.tap()
            path.append(.tool(def.id))
        } label: {
            VStack(spacing: 0) {
                ZStack {
                    Circle()
                        .fill(Theme.accent.opacity(0.14))
                        .frame(width: 54, height: 54)
                    Image(systemName: lineIcon(def.icon))
                        .font(.system(size: 22, weight: .regular))
                        .foregroundStyle(Theme.accent)
                }

                Text(def.title)
                    .font(.system(size: 14, weight: .medium))
                    .foregroundStyle(Theme.text)
                    .multilineTextAlignment(.center)
                    .lineLimit(2)
                    .frame(maxWidth: .infinity, minHeight: 36, alignment: .center)
                    .padding(.top, 10)
            }
            .padding(.horizontal, 6)
            .padding(.vertical, 16)
            .frame(maxWidth: .infinity)
            .waveCard(radius: Theme.radius)
        }
        .buttonStyle(PressableCardStyle())
    }

    /// 安卓是描边线性图标，这里优先用不带 .fill 的 SF Symbol
    private func lineIcon(_ name: String) -> String {
        let base = name.hasSuffix(".fill") ? String(name.dropLast(5)) : name
        if UIImage(systemName: base) != nil { return base }
        return name
    }
}
