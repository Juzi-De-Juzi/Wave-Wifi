import SwiftUI
import UIKit

/// 首页：照离线版 Wave 的 HomeView 搬过来，工具源换成 Wave-Wifi 的 50 个工具
struct HomeView: View {
    @State private var query = ""

    private let cols = [
        GridItem(.flexible(), spacing: 12),
        GridItem(.flexible(), spacing: 12),
        GridItem(.flexible(), spacing: 12)
    ]

    private var filtered: [ToolDef] {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if q.isEmpty { return Tools.all }
        return Tools.all.filter {
            $0.title.lowercased().contains(q)
                || L.d($0.title).lowercased().contains(q)
                || $0.id.contains(q)
                || $0.desc.lowercased().contains(q)
                || L.d($0.desc).lowercased().contains(q)
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                header
                searchBox
                HStack {
                    SectionTitle(text: query.isEmpty
                                 ? L.t("常用", "All tools")
                                 : L.t("搜索结果", "Results"))
                    Spacer()
                    Text("\(filtered.count) / \(Tools.all.count)")
                        .font(.system(size: 12))
                        .foregroundStyle(Color.gunmuSub)
                }
                .padding(.top, 2)

                LazyVGrid(columns: cols, spacing: 12) {
                    ForEach(filtered) { tool in
                        NavigationLink {
                            ToolDetailView(def: tool)
                        } label: {
                            ToolCard(tool: tool)
                        }
                        .buttonStyle(.plain)
                        .simultaneousGesture(TapGesture().onEnded { Haptics.tap() })
                    }
                }

                if filtered.isEmpty {
                    Text(L.t("没找到，换个关键词试试", "Nothing found — try another keyword"))
                        .font(.footnote)
                        .foregroundStyle(Color.gunmuSub)
                        .frame(maxWidth: .infinity)
                        .padding(.top, 40)
                }

                Text(L.t("50 个离线工具 · 仅「图片转二维码」联网",
                         "50 offline tools · only Image → QR uses the network"))
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuSub)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(.top, 18)
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 28)
        }
        .background(GunmuBackground())
        .navigationTitle(L.t("Wave-Wifi 工具箱", "Wave-Wifi"))
        .navigationBarTitleDisplayMode(.large)
    }

    private var header: some View {
        HStack(spacing: 12) {
            ZStack {
                Circle().fill(Color.gunmuPrimary.opacity(0.14))
                WaveMark()
                    .stroke(Color.gunmuPrimary, style: StrokeStyle(lineWidth: 2.6, lineCap: .round))
                    .frame(width: 24, height: 11)
            }
            .frame(width: 50, height: 50)

            VStack(alignment: .leading, spacing: 3) {
                Text(L.t("常用的小工具，都在这里", "All the little tools you need"))
                    .font(.system(size: 14, weight: .medium))
                    .foregroundStyle(Color.gunmuText)
                Text("iOS · \(Config.versionNumber)")
                    .font(.system(size: 11))
                    .foregroundStyle(Color.gunmuSub)
            }
            Spacer()
        }
        .padding(.top, 4)
    }

    private var searchBox: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(Color.gunmuSub)
            TextField(L.t("搜索工具名称…", "Search tools…"), text: $query)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .foregroundStyle(Color.gunmuText)
            if !query.isEmpty {
                Button {
                    query = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(Color.gunmuSub)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .gunmuGlass(corner: 16)
    }
}

struct ToolCard: View {
    let tool: ToolDef

    var body: some View {
        VStack(spacing: 10) {
            ZStack {
                Circle().fill(Color.gunmuPrimary.opacity(0.12))
                Image(systemName: lineIcon(tool.icon))
                    .font(.system(size: 19, weight: .regular))
                    .foregroundStyle(Color.gunmuPrimary)
            }
            .frame(width: 42, height: 42)

            Text(L.d(tool.title))
                .font(.system(size: 13, weight: .medium))
                .foregroundStyle(Color.gunmuText)
                .multilineTextAlignment(.center)
                .lineLimit(2)
                .minimumScaleFactor(0.75)
                .frame(height: 34, alignment: .top)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 14)
        .gunmuGlass(corner: 20)
    }

    /// 优先用描边（不带 .fill）的 SF Symbol，贴近离线版的线性图标
    private func lineIcon(_ name: String) -> String {
        let base = name.hasSuffix(".fill") ? String(name.dropLast(5)) : name
        if UIImage(systemName: base) != nil { return base }
        return name
    }
}
