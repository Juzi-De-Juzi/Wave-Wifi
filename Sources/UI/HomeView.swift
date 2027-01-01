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

                // 置顶：唯一联网工具单独做一张大卡
                if query.isEmpty, let pinned = filtered.first {
                    NavigationLink {
                        ToolDetailView(def: pinned)
                    } label: {
                        FeaturedCard(tool: pinned)
                    }
                    .buttonStyle(.plain)
                    .simultaneousGesture(TapGesture().onEnded { Haptics.tap() })
                }

                LazyVGrid(columns: cols, spacing: 12) {
                    ForEach(query.isEmpty ? Array(filtered.dropFirst()) : filtered) { tool in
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

                Text(L.t("52 个工具 · 二维码可用「本机直连」不联网，只有「上传公网」和「Ping」走网络",
                       "52 tools · QR works over local Wi-Fi with no network; only Upload and Ping go online"))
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

/// 置顶大卡：图标 + 标题 + 说明 + 联网标记
struct FeaturedCard: View {
    let tool: ToolDef

    var body: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary)
                Image(systemName: "qrcode")
                    .font(.system(size: 26, weight: .regular))
                    .foregroundStyle(Color.gunmuOnPrimary)
            }
            .frame(width: 56, height: 56)

            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 6) {
                    Text(L.d(tool.title))
                        .font(.system(size: 17, weight: .bold))
                        .foregroundStyle(Color.gunmuText)
                    Text(L.t("联网", "Online"))
                        .font(.system(size: 10, weight: .bold))
                        .foregroundStyle(Color.gunmuPrimary)
                        .padding(.horizontal, 6)
                        .padding(.vertical, 2)
                        .background(Capsule().fill(Color.gunmuPrimary.opacity(0.14)))
                }
                Text(L.d(tool.desc))
                    .font(.system(size: 12))
                    .foregroundStyle(Color.gunmuSub)
                    .lineLimit(1)
            }
            Spacer(minLength: 0)
            Image(systemName: "chevron.right")
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(Color.gunmuSub)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 20)
    }
}
