import Foundation

/// 极简 YAML <-> 结构，覆盖常见子集（缩进、键值、- 列表）。对照 Yaml.java。
enum Yaml {

    struct ParseError: Error { let msg: String }

    static func parse(_ input: String) throws -> JVal {
        var lines: [String] = []
        for raw in input.components(separatedBy: "\n") {
            let t = raw.replacingOccurrences(of: "\t", with: "  ")
            let trimmed = t.trimmingCharacters(in: .whitespaces)
            if trimmed.isEmpty || trimmed.hasPrefix("#") { continue }
            lines.append(t)
        }
        if lines.isEmpty { throw ParseError(msg: "YAML 为空") }
        var pos = 0
        return block(lines, &pos, indent(lines[0]))
    }

    static func indent(_ l: String) -> Int {
        var n = 0
        for c in l {
            if c == " " { n += 1 } else { break }
        }
        return n
    }

    static func block(_ lines: [String], _ pos: inout Int, _ ind: Int) -> JVal {
        var result: JVal = .null
        var initialized = false
        while pos < lines.count {
            let line = lines[pos]
            let cur = indent(line)
            if cur < ind { break }
            let body = line.trimmingCharacters(in: .whitespaces)
            if body.hasPrefix("- ") {
                if !initialized { result = .arr([]); initialized = true }
                guard case .arr(var list) = result else { break }
                pos += 1
                let item = String(body.dropFirst(2)).trimmingCharacters(in: .whitespaces)
                if item.isEmpty {
                    list.append(block(lines, &pos, cur + 2))
                } else if item.contains(": ") {
                    var pairs: [(String, JVal)] = []
                    let kv = splitFirst(item, ":")
                    pairs.append((kv.0, scalar(kv.1)))
                    if pos < lines.count, indent(lines[pos]) > cur {
                        let more = block(lines, &pos, indent(lines[pos]))
                        if case .obj(let o) = more { pairs.append(contentsOf: o) }
                    }
                    list.append(.obj(pairs))
                } else {
                    list.append(scalar(item))
                }
                result = .arr(list)
                continue
            }
            if body.contains(":") {
                if !initialized { result = .obj([]); initialized = true }
                guard case .obj(var pairs) = result else { break }
                pos += 1
                let kv = splitFirst(body, ":")
                let v = kv.1.trimmingCharacters(in: .whitespaces)
                if v.isEmpty {
                    pairs.append((kv.0.trimmingCharacters(in: .whitespaces), block(lines, &pos, cur + 1)))
                } else {
                    pairs.append((kv.0.trimmingCharacters(in: .whitespaces), scalar(v)))
                }
                result = .obj(pairs)
                continue
            }
            if !initialized { result = scalar(body); initialized = true }
            pos += 1
        }
        return result
    }

    /// 按第一个冒号切成两段（等价 Java 的 split(":", 2)）
    static func splitFirst(_ s: String, _ sep: Character) -> (String, String) {
        if let idx = s.firstIndex(of: sep) {
            return (String(s[s.startIndex..<idx]), String(s[s.index(after: idx)...]))
        }
        return (s, "")
    }

    static func scalar(_ v: String) -> JVal {
        if v.count > 1, v.hasPrefix("\""), v.hasSuffix("\"") { return .str(String(v.dropFirst().dropLast())) }
        if v.count > 1, v.hasPrefix("'"), v.hasSuffix("'") { return .str(String(v.dropFirst().dropLast())) }
        if v == "true" { return .bool(true) }
        if v == "false" { return .bool(false) }
        if v == "null" || v == "~" { return .null }
        if let l = Int64(v) { return .int(l) }
        if let d = Double(v) { return .num(d) }
        return .str(v)
    }

    static func write(_ o: JVal) -> String {
        var sb = ""
        write(&sb, o, 0)
        return sb
    }

    static func write(_ sb: inout String, _ o: JVal, _ lv: Int) {
        switch o {
        case .obj(let m):
            for e in m {
                sb += pad(lv) + e.0 + ":"
                switch e.1 {
                case .obj:
                    sb += "\n" + "\n"
                    write(&sb, e.1, lv + 1)
                case .arr:
                    sb += "\n" + "\n"
                    write(&sb, e.1, lv)
                default:
                    sb += " " + fmt(e.1) + "\n"
                }
            }
        case .arr(let l):
            for x in l {
                sb += pad(lv) + "-"
                switch x {
                case .obj, .arr:
                    sb += "\n"
                    write(&sb, x, lv + 1)
                default:
                    sb += " " + fmt(x) + "\n"
                }
            }
        default:
            sb += pad(lv) + fmt(o) + "\n"
        }
    }

    static func pad(_ n: Int) -> String {
        String(repeating: " ", count: n * 2)
    }

    static func fmt(_ v: JVal) -> String {
        switch v {
        case .null: return "null"
        case .str(let s):
            let special = s.contains(":") || s.contains("#") || s.contains("-") || s.contains("[")
                || s.contains("]") || s.contains("{") || s.contains("}")
            if special || s.trimmingCharacters(in: .whitespaces).isEmpty {
                return "\"" + s.replacingOccurrences(of: "\"", with: "\\\"") + "\""
            }
            return s
        case .bool(let b): return b ? "true" : "false"
        case .int(let i): return String(i)
        case .num(let d): return Json.dbl(d)
        default: return v.text
        }
    }
}
