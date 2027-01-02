import SwiftUI
import UIKit
import Combine

struct ToolDetailView: View {
    let def: ToolDef

    var body: some View {
        Group {
            if def.id == "19" {
                QRHubView()
            } else if def.id == "100" {
                PingToolView()
            } else if def.id == "200" {
                SkyHeightView()
            } else {
                FormToolView(def: def)
            }
        }
        .background(GunmuBackground())
        .navigationTitle(L.d(def.title))
        .navigationBarTitleDisplayMode(.inline)
    }
}

// MARK: - 普通表单工具

struct FormToolView: View {
    let def: ToolDef

    @State private var texts: [String]
    @State private var choices: [Int]
    @State private var result = ""
    @State private var now = Date()
    @FocusState private var focused: Int?

    private let textIndex: [Int: Int]
    private let choiceIndex: [Int: Int]

    private let ticker = Timer.publish(every: 1, on: .main, in: .common).autoconnect()

    init(def: ToolDef) {
        self.def = def
        var list: [String] = []
        var ti: [Int: Int] = [:]
        var ci: [Int: Int] = [:]
        var tc = 0
        var cc = 0
        for (i, f) in def.fields.enumerated() {
            if f.type == .choice {
                ci[i] = cc
                cc += 1
            } else {
                ti[i] = tc
                tc += 1
                list.append(f.def)
            }
        }
        _texts = State(initialValue: list)
        _choices = State(initialValue: Array(repeating: 0, count: cc))
        textIndex = ti
        choiceIndex = ci
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                toolbarHeader

                ForEach(Array(def.fields.indices), id: \.self) { index in
                    fieldCard(index)
                }

                actionBar

                if !result.isEmpty {
                    ResultPanel(def: def, result: result, texts: texts, choices: choices, now: now)
                        .transition(.opacity.combined(with: .move(edge: .bottom)))
                }

                footnote
            }
            .padding(.horizontal, 16)
            .padding(.top, 10)
            .padding(.bottom, 36)
        }
        .scrollDismissesKeyboard(.interactively)
        .animation(.easeInOut(duration: 0.22), value: result.isEmpty)
        .onAppear {
            if def.id == "21" { compute(act: 0) }
        }
        .onReceive(ticker) { date in
            now = date
            if def.id == "21" { compute(act: 0) }
        }
    }

    // MARK: 顶部工具卡

    private var toolbarHeader: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color.gunmuPrimary.opacity(0.14))
                Image(systemName: iconName(def.icon))
                    .font(.system(size: 24, weight: .regular))
                    .foregroundStyle(Color.gunmuPrimary)
            }
            .frame(width: 56, height: 56)

            VStack(alignment: .leading, spacing: 4) {
                Text(L.d(def.title))
                    .font(.system(size: 18, weight: .bold))
                    .foregroundStyle(Color.gunmuText)
                Text(L.d(def.desc))
                    .font(.system(size: 12))
                    .foregroundStyle(Color.gunmuSub)
                    .lineLimit(2)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 0)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 20)
    }

    private var footnote: some View {
        Text(L.t("全部计算都在本机完成，不联网、不上传。", "Everything is computed on-device. No network, no upload."))
            .font(.system(size: 11))
            .foregroundStyle(Color.gunmuSub)
            .frame(maxWidth: .infinity)
            .padding(.top, 4)
    }

    // MARK: 字段卡

    @ViewBuilder
    private func fieldCard(_ index: Int) -> some View {
        let field = def.fields[index]

        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: fieldIcon(field.type))
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Color.gunmuPrimary)
                    .frame(width: 20, height: 20)
                    .background(Circle().fill(Color.gunmuPrimary.opacity(0.12)))
                Text(L.d(field.label))
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Color.gunmuSub)
                Spacer()
            }

            if field.type == .choice {
                chipRow(field, choiceIdx: choiceIndex[index] ?? 0)
            } else if field.type == .multi {
                TextEditor(text: binding(textIndex[index] ?? 0))
                    .font(.system(size: 14, design: .monospaced))
                    .foregroundStyle(Color.gunmuText)
                    .scrollContentBackground(.hidden)
                    .focused($focused, equals: index)
                    .frame(minHeight: 112)
                    .padding(10)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color.gunmuField)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .strokeBorder(focused == index
                                          ? Color.gunmuPrimary.opacity(0.85)
                                          : Color.gunmuPrimary.opacity(0.16),
                                          lineWidth: focused == index ? 1.6 : 1)
                    )
                    .overlay(alignment: .topLeading) {
                        if (texts[safe: textIndex[index] ?? 0] ?? "").isEmpty, !field.hint.isEmpty {
                            Text(L.d(field.hint))
                                .font(.system(size: 13, design: .monospaced))
                                .foregroundStyle(Color.gunmuSub.opacity(0.65))
                                .padding(.horizontal, 16)
                                .padding(.vertical, 18)
                                .allowsHitTesting(false)
                        }
                    }
            } else {
                HStack(spacing: 10) {
                    Image(systemName: field.type == .num ? "number" : "character.cursor.ibeam")
                        .font(.system(size: 13))
                        .foregroundStyle(Color.gunmuSub)
                    TextField(field.hint.isEmpty ? "" : L.d(field.hint),
                              text: binding(textIndex[index] ?? 0))
                        .font(.system(size: field.type == .num ? 20 : 15,
                                      weight: field.type == .num ? .semibold : .regular,
                                      design: field.type == .num ? .rounded : .default))
                        .keyboardType(field.type == .num ? .numbersAndPunctuation : .default)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .foregroundStyle(Color.gunmuText)
                        .focused($focused, equals: index)
                        .monospacedDigit()
                }
                .padding(.horizontal, 14)
                .padding(.vertical, field.type == .num ? 10 : 13)
                .background(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(Color.gunmuField)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .strokeBorder(focused == index
                                      ? Color.gunmuPrimary.opacity(0.85)
                                      : Color.gunmuPrimary.opacity(0.16),
                                      lineWidth: focused == index ? 1.6 : 1)
                )
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .gunmuGlass(corner: 18)
    }

    // MARK: 选项

    private func chipRow(_ field: ToolField, choiceIdx: Int) -> some View {
        let selected = choices[safe: choiceIdx] ?? 0
        return ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(Array(field.opts.enumerated()), id: \.offset) { i, opt in
                    Button {
                        Haptics.tap(.light)
                        if choiceIdx < choices.count { choices[choiceIdx] = i }
                        if def.id != "21" { compute(act: 0) }
                    } label: {
                        Text(L.d(opt))
                            .font(.system(size: 13, weight: .medium))
                            .foregroundStyle(i == selected ? Color.gunmuOnPrimary : Color.gunmuText)
                            .padding(.horizontal, 15)
                            .padding(.vertical, 10)
                            .background(
                                RoundedRectangle(cornerRadius: 13, style: .continuous)
                                    .fill(i == selected ? Color.gunmuPrimary : Color.gunmuField)
                            )
                            .overlay(
                                RoundedRectangle(cornerRadius: 13, style: .continuous)
                                    .strokeBorder(Color.gunmuPrimary.opacity(i == selected ? 0 : 0.16),
                                                  lineWidth: 1)
                            )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.vertical, 2)
        }
    }

    // MARK: 主按钮

    private var actionBar: some View {
        let acts = def.actionList
        return Group {
            if acts.count <= 2 {
                // 一两个动作：均分整行
                HStack(spacing: 10) {
                    ForEach(Array(acts.enumerated()), id: \.offset) { i, name in
                        actionButton(name, index: i, expanded: true)
                            .frame(maxWidth: .infinity)
                    }
                }
            } else {
                // 三个以上：按宽度自动换行，按钮宽度跟着文字走，不再被压成「Bas…」
                FlowLayout(spacing: 10, rowSpacing: 10) {
                    ForEach(Array(acts.enumerated()), id: \.offset) { i, name in
                        actionButton(name, index: i, expanded: false)
                    }
                }
            }
        }
        .padding(.top, 2)
    }

    private func actionButton(_ name: String, index i: Int, expanded: Bool) -> some View {
        let acts = def.actionList
        return Button {
            hideKeyboard()
            Haptics.tap()
            compute(act: i)
        } label: {
            HStack(spacing: 7) {
                Image(systemName: acts.count > 1 && i > 0
                      ? "arrow.triangle.2.circlepath"
                      : "bolt.fill")
                    .font(.system(size: 13, weight: .semibold))
                Text(L.d(name))
                    .font(.system(size: 15, weight: .semibold))
                    .lineLimit(1)
                    .minimumScaleFactor(expanded ? 0.7 : 1)
                    .fixedSize(horizontal: !expanded, vertical: false)
            }
            .foregroundStyle(Color.gunmuOnPrimary)
            .frame(maxWidth: expanded ? .infinity : nil)
            .padding(.horizontal, expanded ? 0 : 16)
            .padding(.vertical, 14)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(i == 0 ? Color.gunmuPrimary
                          : Color.gunmuPrimary.opacity(0.85))
            )
            .overlay(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .strokeBorder(Color.white.opacity(0.18), lineWidth: 0.8)
            )
            .shadow(color: Color.gunmuPrimary.opacity(0.28), radius: 12, x: 0, y: 6)
        }
        .buttonStyle(.plain)
    }

    // MARK: 图标

    private func iconName(_ name: String) -> String {
        let base = name.hasSuffix(".fill") ? String(name.dropLast(5)) : name
        return UIImage(systemName: base) != nil ? base : name
    }

    private func fieldIcon(_ type: FieldType) -> String {
        switch type {
        case .text: return "text.cursor"
        case .num: return "number"
        case .multi: return "text.alignleft"
        case .choice: return "slider.horizontal.3"
        }
    }

    // MARK: 交互

    private func binding(_ index: Int) -> Binding<String> {
        Binding(
            get: { texts[safe: index] ?? "" },
            set: { if index < texts.count { texts[index] = $0 } }
        )
    }

    // MARK: 计算

    private func compute(act: Int) {
        let ctx = Ctx(texts: texts, choices: choices)
        do {
            result = try Engine.run(def.id, act: act, ctx)
        } catch let e as ToolError {
            result = L.t("计算失败：", "Failed: ") + e.msg
        } catch {
            result = L.t("计算失败：", "Failed: ") + error.localizedDescription
        }
    }
}

extension View {
    func hideKeyboard() {
        UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder),
                                        to: nil, from: nil, for: nil)
    }
}

extension Array {
    subscript(safe index: Int) -> Element? {
        index >= 0 && index < count ? self[index] : nil
    }
}
