import SwiftUI
import UIKit
import Combine

/// 通用工具页：按 ToolDef 里的字段自动搭表单，动作按钮调用 Engine
struct ToolView: View {
    let def: ToolDef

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
        ZStack {
            Theme.bg.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text(def.desc)
                        .font(.system(size: 13))
                        .foregroundStyle(Theme.sub)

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
                .padding(.top, 12)
                .padding(.bottom, 28)
            }
        }
        .navigationTitle(def.title)
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            if def.id == "21" { compute(act: 0) }
        }
        .onReceive(ticker) { _ in
            if def.id == "21" { compute(act: 0) }
        }
    }

    // MARK: - 输入

    private func inputField(_ field: ToolField, index: Int) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(field.label)
                .font(.system(size: 12))
                .foregroundStyle(Theme.sub)

            if field.type == .multi {
                TextEditor(text: Binding(
                    get: { texts[safe: index] ?? "" },
                    set: { if index < texts.count { texts[index] = $0 } }
                ))
                .font(.system(size: 14))
                .foregroundStyle(Theme.text)
                .scrollContentBackground(.hidden)
                .frame(minHeight: 110)
                .padding(10)
                .background(Theme.fieldBg)
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .stroke(Theme.stroke, lineWidth: 1)
                )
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
                .background(Theme.fieldBg)
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .stroke(Theme.stroke, lineWidth: 1)
                )
            }
        }
    }

    private func chipRow(_ field: ToolField, choiceIdx: Int) -> some View {
        let selected = choices[safe: choiceIdx] ?? 0
        return VStack(alignment: .leading, spacing: 6) {
            Text(field.label)
                .font(.system(size: 12))
                .foregroundStyle(Theme.sub)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Array(field.opts.enumerated()), id: \.offset) { i, opt in
                        Button {
                            setChoice(choiceIdx, value: i)
                        } label: {
                            Text(opt)
                                .font(.system(size: 13, weight: .medium))
                                .foregroundStyle(i == selected ? .white : Theme.text)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 8)
                                .background(i == selected ? Theme.primary : Theme.fieldBg)
                                .clipShape(Capsule())
                                .overlay(
                                    Capsule().stroke(i == selected ? Color.clear : Theme.stroke, lineWidth: 1)
                                )
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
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
                        compute(act: i)
                    } label: {
                        Text(name)
                            .font(.system(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 10)
                            .background(Theme.primary)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    }
                    .buttonStyle(PressableCardStyle())
                }
            }
            .padding(.vertical, 2)
        }
    }

    private var resultCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(result ?? "结果会显示在这里")
                .font(.system(size: 15))
                .foregroundStyle(result == nil ? Theme.sub : Theme.text)
                .textSelection(.enabled)
                .frame(maxWidth: .infinity, alignment: .leading)

            if result != nil {
                HStack(spacing: 14) {
                    Button {
                        UIPasteboard.general.string = result ?? ""
                        copied = true
                        DispatchQueue.main.asyncAfter(deadline: .now() + 1.2) { copied = false }
                    } label: {
                        Text(copied ? "已复制" : "复制结果")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(Theme.primary)
                    }
                    Spacer()
                }
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Theme.card)
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(Theme.stroke, lineWidth: 1)
        )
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
