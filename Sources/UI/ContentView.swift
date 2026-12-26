import SwiftUI
import UIKit

/// 首页与子页面之间的跳转目标
enum WaveRoute: Hashable {
    case tool(String)
    case qr
    case about
}

/// 首页：三列卡片墙 + 分类小标题 + 顶部搜索（照 Wave 工具箱安卓版 activity_toolbox.xml）
struct ContentView: View {
    @State private var query = ""
    @State private var path: [WaveRoute] = []

    private var trimmed: String { query.trimmingCharacters(in: .whitespaces) }
    private var searching: Bool { !trimmed.isEmpty }
    private var results: [ToolDef] { Tools.search(trimmed) }

    private let columns = Array(repeating: GridItem(.flexible(), spacing: 10), count: 3)

    var body: some View {
        NavigationStack(path: $path) {
            ZStack(alignment: .top) {
                Theme.bg.ignoresSafeArea()

                VStack(spacing: 0) {
                    header
                    subtitle
                    searchBox
                    gridScroll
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
                case .qr:
                    QRCodeToolView()
                case .about:
                    AboutView()
                }
            }
        }
        .tint(Theme.primary)
    }

    // MARK: - 顶部

    private var header: some View {
        HStack(spacing: 0) {
            Button {
                Haptics.tap()
                path.append(.about)
            } label: {
                Image(systemName: "slider.horizontal.3")
                    .font(.system(size: 20, weight: .regular))
                    .foregroundStyle(Theme.primary)
                    .frame(width: 40, height: 40)
                    .contentShape(Rectangle())
            }
            .buttonStyle(PressableCardStyle())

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
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .padding(.leading, 14)
        .padding(.trailing, 16)
        .padding(.top, 10)
        .padding(.bottom, 10)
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
        HStack(spacing: 6) {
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
        .frame(height: 42)
        .background(Theme.card)
        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 10, style: .continuous)
                .stroke(Theme.divider, lineWidth: 1)
        )
        .padding(.horizontal, 16)
        .padding(.top, 12)
    }

    // MARK: - 卡片墙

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
            .padding(.horizontal, 12)
            .padding(.top, 4)
            .padding(.bottom, 18)
        }
        .scrollDismissesKeyboard(.interactively)
    }

    private var emptyResult: some View {
        VStack(spacing: 6) {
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
                        .fill(Theme.iconBg)
                        .frame(width: 52, height: 52)
                    Image(systemName: lineIcon(def.icon))
                        .font(.system(size: 21, weight: .regular))
                        .foregroundStyle(Theme.primary)
                }

                Text(def.title)
                    .font(.system(size: 13))
                    .foregroundStyle(Theme.text)
                    .multilineTextAlignment(.center)
                    .lineLimit(2)
                    .frame(maxWidth: .infinity, minHeight: 34, alignment: .center)
                    .padding(.top, 10)
            }
            .padding(.horizontal, 6)
            .padding(.vertical, 14)
            .frame(maxWidth: .infinity)
            .waveCard()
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
