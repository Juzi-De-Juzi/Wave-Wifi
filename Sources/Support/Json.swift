import Foundation

/// 极简 JSON 数据模型：保留键顺序（对照 Android 的 LinkedHashMap），
/// 输出格式与安卓版逐字符一致。
indirect enum JVal {
    case null
    case bool(Bool)
    case int(Int64)
    case num(Double)
    case str(String)
    case arr([JVal])
    case obj([(String, JVal)])

    var isContainer: Bool {
        switch self {
        case .arr, .obj: return true
        default: return false
        }
    }

    /// 对应 Java 的 Object.toString()，用于 CSL/CSV 单元格与取字段时的字符串化
    var text: String {
        switch self {
        case .null: return ""
        case .bool(let b): return b ? "true" : "false"
        case .int(let i): return String(i)
        case .num(let d): return Json.dbl(d)
        case .str(let s): return s
        case .arr(let a): return "[" + a.map { $0.text }.joined(separator: ", ") + "]"
        case .obj(let o): return "{" + o.map { "\($0.0)=\($0.1.text)" }.joined(separator: ", ") + "}"
        }
    }

    func value(_ key: String) -> JVal? {
        if case .obj(let o) = self {
            for kv in o where kv.0 == key { return kv.1 }
        }
        return nil
    }

    var arrayValue: [JVal]? {
        if case .arr(let a) = self { return a }
        return nil
    }

    var objValue: [(String, JVal)]? {
        if case .obj(let o) = self { return o }
        return nil
    }
}

enum Json {

    /// Java Double.toString 的近似：整数值补 .0
    static func dbl(_ v: Double) -> String {
        if v.isNaN { return "NaN" }
        if v.isInfinite { return v > 0 ? "Infinity" : "-Infinity" }
        if v == v.rounded() && abs(v) < 1e16 { return String(Int64(v)) + ".0" }
        return String(v)
    }

    struct ParseError: Error { let msg: String }

    static func parse(_ s: String) throws -> JVal {
        var p = Parser(s: Array(s))
        p.ws()
        return try p.value()
    }

    struct Parser {
        let s: [Character]
        var i = 0

        mutating func ws() {
            while i < s.count, s[i] == " " || s[i] == "\n" || s[i] == "\t" || s[i] == "\r" { i += 1 }
        }

        mutating func starts(_ w: String) -> Bool {
            let a = Array(w)
            guard i + a.count <= s.count else { return false }
            for k in 0..<a.count where s[i + k] != a[k] { return false }
            return true
        }

        mutating func value() throws -> JVal {
            ws()
            if i >= s.count { throw ParseError(msg: "JSON 为空") }
            let c = s[i]
            if c == "{" { return try obj() }
            if c == "[" { return try arr() }
            if c == "\"" { return .str(try str()) }
            if starts("true") { i += 4; return .bool(true) }
            if starts("false") { i += 5; return .bool(false) }
            if starts("null") { i += 4; return .null }
            return try num()
        }

        mutating func obj() throws -> JVal {
            var pairs: [(String, JVal)] = []
            i += 1
            ws()
            if i < s.count, s[i] == "}" { i += 1; return .obj(pairs) }
            while true {
                ws()
                let k = try str()
                ws()
                if i >= s.count || s[i] != ":" { throw ParseError(msg: "缺少冒号") }
                i += 1
                pairs.append((k, try value()))
                ws()
                if i >= s.count { throw ParseError(msg: "对象格式错误") }
                let c = s[i]
                if c == "," { i += 1; continue }
                if c == "}" { i += 1; break }
                throw ParseError(msg: "对象格式错误")
            }
            return .obj(pairs)
        }

        mutating func arr() throws -> JVal {
            var list: [JVal] = []
            i += 1
            ws()
            if i < s.count, s[i] == "]" { i += 1; return .arr(list) }
            while true {
                list.append(try value())
                ws()
                if i >= s.count { throw ParseError(msg: "数组格式错误") }
                let c = s[i]
                if c == "," { i += 1; continue }
                if c == "]" { i += 1; break }
                throw ParseError(msg: "数组格式错误")
            }
            return .arr(list)
        }

        mutating func str() throws -> String {
            if i >= s.count || s[i] != "\"" { throw ParseError(msg: "缺少引号") }
            i += 1
            var out = ""
            while i < s.count {
                let c = s[i]
                i += 1
                if c == "\"" { return out }
                if c == "\\" {
                    if i >= s.count { throw ParseError(msg: "字符串未闭合") }
                    let n = s[i]
                    i += 1
                    if n == "n" { out.append("\n") }
                    else if n == "t" { out.append("\t") }
                    else if n == "r" { out.append("\r") }
                    else if n == "b" { out.append("\u{08}") }
                    else if n == "f" { out.append("\u{0C}") }
                    else if n == "u" {
                        guard i + 4 <= s.count else { throw ParseError(msg: "字符串未闭合") }
                        let hex = String(s[i..<(i + 4)])
                        i += 4
                        if let v = UInt32(hex, radix: 16), let u = UnicodeScalar(v) {
                            out.append(Character(u))
                        } else {
                            out.append("?")
                        }
                    } else { out.append(n) }
                } else { out.append(c) }
            }
            throw ParseError(msg: "字符串未闭合")
        }

        mutating func num() throws -> JVal {
            let st = i
            while i < s.count, "-+.eE0123456789".contains(s[i]) { i += 1 }
            let t = String(s[st..<i])
            guard let d = Double(t) else { throw ParseError(msg: "数值格式错误") }
            if d == d.rounded(), !t.contains("."), !t.contains("e"), !t.contains("E") {
                return .int(Int64(d))
            }
            return .num(d)
        }
    }

    static func dump(_ o: JVal, _ ind: String) -> String {
        var sb = ""
        write(&sb, o, ind, 0)
        return sb
    }

    static func write(_ sb: inout String, _ o: JVal, _ ind: String, _ lv: Int) {
        let nl = ind.isEmpty ? "" : "\n"
        let pad = ind.isEmpty ? "" : String(repeating: ind, count: lv)
        switch o {
        case .obj(let m):
            if m.isEmpty { sb += "{}"; return }
            sb += "{" + nl
            var k = 0
            for e in m {
                sb += pad + ind + "\"" + esc(e.0) + "\": "
                write(&sb, e.1, ind, lv + 1)
                k += 1
                if k < m.count { sb += "," }
                sb += nl
            }
            sb += pad + "}"
        case .arr(let l):
            if l.isEmpty { sb += "[]"; return }
            sb += "[" + nl
            for j in 0..<l.count {
                sb += pad + ind
                write(&sb, l[j], ind, lv + 1)
                if j < l.count - 1 { sb += "," }
                sb += nl
            }
            sb += pad + "]"
        case .str(let s):
            sb += "\"" + esc(s) + "\""
        case .null:
            sb += "null"
        case .bool(let b):
            sb += b ? "true" : "false"
        case .int(let i):
            sb += String(i)
        case .num(let d):
            sb += dbl(d)
        }
    }

    static func esc(_ s: String) -> String {
        var out = ""
        for c in s {
            if c == "\\" { out += "\\\\" }
            else if c == "\"" { out += "\\\"" }
            else if c == "\n" { out += "\\n" }
            else if c == "\r" { continue }
            else { out.append(c) }
        }
        return out
    }
}
