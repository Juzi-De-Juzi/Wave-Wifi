import SwiftUI
import UIKit
import Combine

/// 通用工具页：按 ToolDef 里的字段自动搭表单，动作按钮调用 Engine
/// 视觉照 Wave 安卓版 activity_tool.xml + ToolActivity.build()
struct ToolView: View {
    let def: ToolDef

    @Environment(\.dismiss) private var dismiss

    @State private var texts: [String]
    @State private var choices: [Int]
    @State private var result: String?
    @State private var copied = false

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
        ZStack(alignment: .top) {
            Theme.bg.ignoresSafeArea()
            VStack(spacing: 0) {
                WavePageHeader(title: def.title) { dismiss() }

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 0) {
                        Text(def.desc)
                            .font(.system(size: 13))
                            .foregroundStyle(Theme.secondary)
                            .padding(.bottom, 12)

                        ForEach(Array(def.fields.enumerated()), id: \.offset) { idx, field in
                            if field.type == .choice {
                                chipRow(field, choiceIdx: choiceIndex[idx] ?? 0)
                            } else {
                                inputField(field, index: textIndex[idx] ?? 0)
                            }
                        }

                        actionRow
                        resultCard
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 4)
                    .padding(.bottom, 28)
                }
                .scrollDismissesKeyboard(.interactively)
            }
        }
        .toolbar(.hidden, for: .navigationBar)
        .onAppear {
            if def.id == "21" { compute(act: 0) }
        }
        .onReceive(ticker) { _ in
            if def.id == "21" { compute(act: 0) }
        }
    }

    // MARK: - 输入

    private func label(_ text: String) -> some View {
        Text(text)
            .font(.system(size: 13))
            .foregroundStyle(Theme.secondary)
            .padding(.leading, 2)
            .padding(.top, 2)
            .padding(.bottom, 6)
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func inputField(_ field: ToolField, index: Int) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            label(field.label)

            if field.type == .multi {
                TextEditor(text: Binding(
                    get: { texts[safe: index] ?? "" },
                    set: { if index < texts.count { texts[index] = $0 } }
                ))
                .font(.system(size: 15))
                .foregroundStyle(Theme.text)
                .scrollContentBackground(.hidden)
                .frame(minHeight: 96)
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .waveCard()
                .padding(.bottom, 10)
            } else {
                TextField(field.hint, text: Binding(
                    get: { texts[safe: index] ?? "" },
                    set: { if index < texts.count { texts[index] = $0 } }
                ))
                .font(.system(size: 15))
                .foregroundStyle(Theme.text)
                .keyboardType(field.type == .num ? .numbersAndPunctuation : .default)
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .padding(.horizontal, 12)
                .padding(.vertical, 11)
                .waveCard()
                .padding(.bottom, 10)
            }
        }
    }

    private func chipRow(_ field: ToolField, choiceIdx: Int) -> some View {
        let selected = choices[safe: choiceIdx] ?? 0
        return VStack(alignment: .leading, spacing: 0) {
            label(field.label)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Array(field.opts.enumerated()), id: \.offset) { i, opt in
                        Button {
                            Haptics.tap()
                            setChoice(choiceIdx, value: i)
                        } label: {
                            Text(opt)
                                .font(.system(size: 13))
                                .foregroundStyle(i == selected ? .white : Theme.text)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 8)
                                .background(i == selected ? Theme.primary : Theme.iconBg)
                                .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                        }
                        .buttonStyle(PressableCardStyle())
                    }
                }
                .padding(.vertical, 1)
            }
            .padding(.bottom, 10)
        }
    }

    private func setChoice(_ ci: Int, value: Int) {
        if ci < choices.count { choices[ci] = value }
    }

    // MARK: - 动作

    private var actionRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(Array(def.actionList.enumerated()), id: \.offset) { i, name in
                    Button {
                        Haptics.tap()
                        compute(act: i)
                    } label: {
                        Text(name)
                            .font(.system(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 10)
                            .background(Theme.primary)
                            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                    }
                    .buttonStyle(PressableCardStyle())
                }
            }
            .padding(.vertical, 2)
        }
        .padding(.bottom, 14)
    }

    private var resultCard: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(result ?? "结果会显示在这里")
                .font(.system(size: 15))
                .foregroundStyle(result == nil ? Theme.secondary : Theme.text)
                .textSelection(.enabled)
                .frame(maxWidth: .infinity, alignment: .leading)

            if result != nil {
                Button {
                    UIPasteboard.general.string = result ?? ""
                    Haptics.tap()
                    copied = true
                    DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) { copied = false }
                } label: {
                    Text(copied ? "已复制" : "复制结果")
                        .font(.system(size: 13))
                        .foregroundStyle(Theme.primary)
                        .padding(.top, 10)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .waveCard()
    }

    private func compute(act: Int) {
        let ctx = Ctx(texts: texts, choices: choices)
        do {
            result = try Engine.run(def.id, act: act, ctx)
        } catch let e as ToolError {
            result = "计算失败：\(e.msg)"
        } catch {
            result = "计算失败：\(error.localizedDescription)"
        }
    }
}

extension Array {
    subscript(safe index: Int) -> Element? {
        index >= 0 && index < count ? self[index] : nil
    }
}
