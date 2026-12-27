import SwiftUI
import UIKit
import Combine

struct ToolDetailView: View {
    let def: ToolDef

    var body: some View {
        Group {
            if def.needsCustomScreen {
                QRCodeToolView()
            } else {
                FormToolView(def: def)
            }
        }
        .background(GunmuBackground())
        .navigationTitle(L.d(def.title))
        .navigationBarTitleDisplayMode(.inline)
    }
}

// MARK: - 普通表单工具（照离线版 FormToolView）

struct FormToolView: View {
    let def: ToolDef

    @State private var texts: [String]
    @State private var choices: [Int]
    @State private var result = ""
    @State private var showCopied = false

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
            VStack(alignment: .leading, spacing: 14) {
                Text(L.d(def.desc))
                    .font(.system(size: 13))
                    .foregroundStyle(Color.gunmuSub)
                    .padding(.horizontal, 2)

                ForEach(Array(def.fields.indices), id: \.self) { index in
                    let field = def.fields[index]
                    VStack(alignment: .leading, spacing: 6) {
                        Text(L.d(field.label))
                            .font(.system(size: 12))
                            .foregroundStyle(Color.gunmuSub)
                            .padding(.leading, 2)

                        if field.type == .choice {
                            chipRow(field, choiceIdx: choiceIndex[index] ?? 0)
                        } else if field.type == .multi {
                            TextEditor(text: binding(textIndex[index] ?? 0))
                                .font(.system(size: 14, design: .monospaced))
                                .foregroundStyle(Color.gunmuText)
                                .scrollContentBackground(.hidden)
                                .frame(minHeight: 104)
                                .padding(8)
                                .background(
                                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                                        .fill(Color.gunmuField)
                                )
                                .overlay(
                                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                                        .strokeBorder(Color.gunmuPrimary.opacity(0.18), lineWidth: 1)
                                )
                        } else {
                            TextField(field.hint.isEmpty ? "" : L.d(field.hint), text: binding(textIndex[index] ?? 0))
                                .font(.system(size: 15))
                                .keyboardType(field.type == .num ? .numbersAndPunctuation : .default)
                                .textInputAutocapitalization(.never)
                                .autocorrectionDisabled()
                                .foregroundStyle(Color.gunmuText)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 12)
                                .background(
                                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                                        .fill(Color.gunmuField)
                                )
                                .overlay(
                                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                                        .strokeBorder(Color.gunmuPrimary.opacity(0.18), lineWidth: 1)
                                )
                        }
                    }
                }

                actionButtons

                if !result.isEmpty {
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            Text(L.t("结果", "Result"))
                                .font(.system(size: 12, weight: .semibold))
                                .foregroundStyle(Color.gunmuSub)
                            Spacer()
                            Button {
                                UIPasteboard.general.string = result
                                showCopied = true
                                Haptics.tap(.light)
                                DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) {
                                    showCopied = false
                                }
                            } label: {
                                Label(showCopied ? L.t("已复制", "Copied") : L.t("复制", "Copy"),
                                      systemImage: showCopied ? "checkmark" : "doc.on.doc")
                                    .font(.system(size: 12))
                                    .foregroundStyle(Color.gunmuPrimary)
                            }
                            .buttonStyle(.plain)
                        }
                        Text(result)
                            .font(.system(size: 14, design: .monospaced))
                            .foregroundStyle(Color.gunmuText)
                            .textSelection(.enabled)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .padding(14)
                    .gunmuGlass(corner: 18)
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 30)
        }
        .scrollDismissesKeyboard(.interactively)
        .onAppear {
            if def.id == "21" { compute(act: 0) }
        }
        .onReceive(ticker) { _ in
            if def.id == "21" { compute(act: 0) }
        }
    }

    // MARK: 控件

    private func binding(_ index: Int) -> Binding<String> {
        Binding(
            get: { texts[safe: index] ?? "" },
            set: { if index < texts.count { texts[index] = $0 } }
        )
    }

    private func chipRow(_ field: ToolField, choiceIdx: Int) -> some View {
        let selected = choices[safe: choiceIdx] ?? 0
        return ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(Array(field.opts.enumerated()), id: \.offset) { i, opt in
                    Button {
                        Haptics.tap(.light)
                        if choiceIdx < choices.count { choices[choiceIdx] = i }
                    } label: {
                        Text(L.d(opt))
                            .font(.system(size: 13, weight: .medium))
                            .foregroundStyle(i == selected ? Color.gunmuOnPrimary : Color.gunmuText)
                            .padding(.horizontal, 14)
                            .padding(.vertical, 9)
                            .background(
                                RoundedRectangle(cornerRadius: 14, style: .continuous)
                                    .fill(i == selected ? Color.gunmuPrimary : Color.gunmuField)
                            )
                            .overlay(
                                RoundedRectangle(cornerRadius: 14, style: .continuous)
                                    .strokeBorder(Color.gunmuPrimary.opacity(i == selected ? 0 : 0.18), lineWidth: 1)
                            )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.vertical, 1)
        }
    }

    private var actionButtons: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                ForEach(Array(def.actionList.enumerated()), id: \.offset) { i, name in
                    Button {
                        hideKeyboard()
                        Haptics.tap()
                        compute(act: i)
                    } label: {
                        Text(L.d(name))
                            .font(.system(size: 16, weight: .semibold))
                            .foregroundStyle(Color.gunmuOnPrimary)
                            .padding(.horizontal, 22)
                            .padding(.vertical, 14)
                            .background(
                                RoundedRectangle(cornerRadius: 16, style: .continuous)
                                    .fill(Color.gunmuPrimary)
                            )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.vertical, 2)
        }
        .padding(.top, 4)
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
