import Foundation

// 最小验证入口：从 stdin 读取一行 JSON 形式的用例，逐条跑引擎并输出结果
while let line = readLine() {
    let parts = line.components(separatedBy: "\u{1F}")
    if parts.count < 4 { continue }
    let id = parts[0]
    let act = Int(parts[1]) ?? 0
    let texts = parts[2].isEmpty ? [] : parts[2].components(separatedBy: "\u{1E}")
    let choicesRaw = parts[3].isEmpty ? [] : parts[3].components(separatedBy: ",")
    let choices = choicesRaw.compactMap { Int($0) }
    let ctx = Ctx(texts: texts, choices: choices)
    do {
        let r = try Engine.run(id, act: act, ctx)
        print("OK\u{1F}" + r.replacingOccurrences(of: "\n", with: "\\n"))
    } catch let e as ToolError {
        print("ERR\u{1F}" + e.msg.replacingOccurrences(of: "\n", with: "\\n"))
    } catch {
        print("ERR\u{1F}其他错误")
    }
}
