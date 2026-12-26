import SwiftUI

struct ContentView: View {
    @State private var query = ""
    @State private var showAbout = false

    var results: [ToolDef] { Tools.search(query) }
    var searching: Bool { !query.trimmingCharacters(in: .whitespaces).isEmpty }

    var body: some View {
        NavigationStack {
            ZStack {
                Theme.bg.ignoresSafeArea()
                ScrollView {
                    VStack(spacing: 18) {
                        header

                        if searching {
                            section(title: "搜索结果", list: results)
                        } else {
                            ForEach(Tools.groups, id: \.self) { g in
                                section(title: g, list: Tools.byGroup(g))
                            }
                        }

                        footer
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)
                    .padding(.bottom, 28)
                }
            }
            .searchable(text: $query, prompt: "搜工具、功能或编号")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button {
                        showAbout = true
                    } label: {
                        Image(systemName: "info.circle")
                            .foregroundStyle(Theme.sub)
                    }
                }
            }
            .sheet(isPresented: $showAbout) {
                AboutView()
            }
        }
        .tint(Theme.primary)
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .firstTextBaseline) {
                Text(Config.appName)
                    .font(.system(size: 30, weight: .heavy))
                    .foregroundStyle(Theme.text)
                Text(Config.versionLabel)
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(Theme.primary)
                Spacer()
            }
            Text("50 个离线工具 · 图片转二维码支持联网")
                .font(.system(size: 13))
                .foregroundStyle(Theme.sub)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.bottom, 2)
    }

    @ViewBuilder
    private func section(title: String, list: [ToolDef]) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 6) {
                Text(title)
                    .font(.system(size: 14, weight: .bold))
                    .foregroundStyle(Theme.text)
                Text("\(list.count)")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(Theme.sub)
                    .padding(.horizontal, 6)
                    .padding(.vertical, 1)
                    .background(Theme.fieldBg)
                    .clipShape(Capsule())
                Spacer()
            }
            .padding(.leading, 2)

            VStack(spacing: 8) {
                ForEach(list) { def in
                    NavigationLink {
                        if def.needsCustomScreen {
                            QRCodeToolView()
                        } else {
                            ToolView(def: def)
                        }
                    } label: {
                        row(def)
                    }
                    .buttonStyle(PressableCardStyle())
                }
            }
        }
    }

    private func row(_ def: ToolDef) -> some View {
        HStack(spacing: 12) {
            Image(systemName: def.icon)
                .font(.system(size: 16, weight: .semibold))
                .foregroundStyle(Theme.primary)
                .frame(width: 38, height: 38)
                .background(Theme.primarySoft.opacity(0.55))
                .clipShape(RoundedRectangle(cornerRadius: 11, style: .continuous))

            VStack(alignment: .leading, spacing: 2) {
                Text(def.title)
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(Theme.text)
                Text(def.desc)
                    .font(.system(size: 12))
                    .foregroundStyle(Theme.sub)
                    .lineLimit(1)
            }
            Spacer()
            Image(systemName: "chevron.right")
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(Theme.sub.opacity(0.6))
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .background(Theme.card)
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(Theme.stroke, lineWidth: 1)
        )
    }

    private var footer: some View {
        VStack(spacing: 4) {
            Text(Config.versionFull)
                .font(.system(size: 11, weight: .semibold))
                .foregroundStyle(Theme.sub.opacity(0.8))
            Text("离线工具不联网；仅「图片转二维码」会上传图片到公共图床")
                .font(.system(size: 10))
                .foregroundStyle(Theme.sub.opacity(0.6))
                .multilineTextAlignment(.center)
        }
        .padding(.top, 8)
    }
}

