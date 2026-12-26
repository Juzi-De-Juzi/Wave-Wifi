import Foundation

/// 纯计算引擎（对照 Extra.java）：输入 -> 文本结果，不碰文件与网络。
enum Extra {

    static func run(_ id: String, act: Int, _ c: Ctx) throws -> String {
        switch id {
        case "51": return fullHalf(c.s(0), act == 1)
        case "52": return md2html(c.s(0))
        case "53": return html2text(c.s(0))
        case "54": return act == 0 ? try csv2json(c.s(0), c.ci(0) == 0) : try json2csv(c.s(0))
        case "55": return act == 0 ? try xml2json(c.s(0)) : try json2xml(c.s(0))
        case "57": return cleanup(c.s(0))
        case "58": return stats(c.s(0))
        case "59": return rename(c.s(0), c.ci(0))
        case "60": return lines(c.s(0), act)
        case "61": return diff(c.s(0), c.s(1))
        case "62": return align(c.s(0))
        case "63": return try workday(c.s(0), Engine.toInt(c.d(1).rounded()))
        case "64": return mortgage(c.d(0), c.d(1), c.d(2), c.ci(0))
        case "65": return discount(c.d(0), c.d(1), c.d(2))
        case "67": return try tz(c.s(0), c.ci(0), c.ci(1))
        case "68": return act == 0 ? toRoman(Engine.toInt(c.d(0))) : fromRoman(c.s(0))
        case "75": return act == 0 ? try yaml2json(c.s(0)) : try json2yaml(c.s(0))
        case "81": return try baseConv(c.s(0), c.ci(0), c.ci(1))
        case "82": return try bitOp(c.s(0), c.s(1), c.ci(0))
        case "83": return try subnet(c.s(0))
        case "84": return try cnNum(c.s(0))
        case "85": return try rmb(c.s(0))
        case "86": return try maskText(c.s(0), c.ci(0))
        case "88": return try encConv(c.s(0), c.ci(0), c.ci(1))
        case "89": return try s2t(c.s(0), act == 1)
        case "91": return try idCard(c.s(0))
        case "92": return try luhn(c.s(0))
        case "93": return try tax(c.d(0), c.d(1))
        case "95": return try splitBill(c.d(0), c.d(1), c.d(2))
        default: throw ToolError("该工具尚未接入")
        }
    }

    // MARK: - 正则小工具

    static func re(_ pattern: String, _ options: NSRegularExpression.Options = []) -> NSRegularExpression? {
        try? NSRegularExpression(pattern: pattern, options: options)
    }

    static func replace(_ s: String, _ pattern: String, _ template: String,
                        options: NSRegularExpression.Options = []) -> String {
        guard let r = re(pattern, options) else { return s }
        let range = NSRange(s.startIndex..<s.endIndex, in: s)
        return r.stringByReplacingMatches(in: s, options: [], range: range, withTemplate: template)
    }

    static func matches(_ s: String, _ pattern: String) -> Bool {
        guard let r = re(pattern) else { return false }
        let range = NSRange(s.startIndex..<s.endIndex, in: s)
        return r.firstMatch(in: s, options: [], range: range) != nil
    }

    // MARK: - 51 全角半角

    static func fullHalf(_ input: String, _ toFull: Bool) -> String {
        var out = ""
        for c in input {
            if toFull {
                if c == " " { out.append("\u{3000}") }
                else if let a = c.asciiValue, a > 0x20, a < 0x7F, let u = UnicodeScalar(UInt32(a) + 0xFEE0) {
                    out.append(Character(u))
                } else { out.append(c) }
            } else {
                if c == "\u{3000}" { out.append(" ") }
                else if let v = c.unicodeScalars.first?.value, v >= 0xFF01, v <= 0xFF5E,
                        let u = UnicodeScalar(v - 0xFEE0) {
                    out.append(Character(u))
                } else { out.append(c) }
            }
        }
        return out
    }

    // MARK: - 52 Markdown -> HTML

    static func esc(_ s: String) -> String {
        s.replacingOccurrences(of: "&", with: "&amp;")
            .replacingOccurrences(of: "<", with: "&lt;")
            .replacingOccurrences(of: ">", with: "&gt;")
    }

    static func inlineMd(_ s: String) -> String {
        var x = esc(s)
        x = replace(x, "\\*\\*([^\\*]+)\\*\\*", "<strong>$1</strong>")
        x = replace(x, "`([^`]+)`", "<code style=\"background:#f3f4f8;padding:1px 4px;border-radius:4px\">$1</code>")
        x = replace(x, "\\[([^\\]]+)\\]\\(([^\\)]+)\\)", "<a href=\"$2\">$1</a>")
        x = replace(x, "(?<!\\*)\\*([^\\*]+)\\*", "<em>$1</em>")
        return x
    }

    static func md2html(_ input: String) -> String {
        var sb = "<div style=\"font-family:system-ui;-webkit-text-size-adjust:100%;line-height:1.7;padding:12px\">\n"
        var inCode = false
        var inList = false
        for raw in input.components(separatedBy: "\n") {
            let line = raw.trimmingCharacters(in: .whitespaces)
            if line.hasPrefix("```") {
                if inList { sb += "</ul>\n"; inList = false }
                sb += inCode ? "</pre>\n"
                             : "<pre style=\"background:#f3f4f8;padding:9px;border-radius:8px;overflow:auto\">\n"
                inCode.toggle()
                continue
            }
            if inCode { sb += esc(line) + "\n"; continue }
            if line.isEmpty {
                if inList { sb += "</ul>\n"; inList = false }
                continue
            }
            var h = 0
            let chars = Array(line)
            while h < 6 && h < chars.count && chars[h] == "#" { h += 1 }
            if h > 0 && h < chars.count && chars[h] == " " {
                if inList { sb += "</ul>\n"; inList = false }
                let body = String(chars[(h + 1)...])
                sb += "<h\(h)>\(inlineMd(body))</h\(h)>\n"
                continue
            }
            if line.hasPrefix("- ") || line.hasPrefix("* ") {
                if !inList { sb += "<ul>\n"; inList = true }
                sb += "<li>\(inlineMd(String(line.dropFirst(2))))</li>\n"
                continue
            }
            if inList { sb += "</ul>\n"; inList = false }
            sb += "<p>\(inlineMd(line))</p>\n"
        }
        if inList { sb += "</ul>\n" }
        sb += "</div>"
        return sb
    }

    // MARK: - 53 HTML -> 文本

    static func html2text(_ input: String) -> String {
        var s = input
        s = replace(s, "(?is)<script.*?</script>", "")
        s = replace(s, "(?is)<style.*?</style>", "")
        s = replace(s, "(?i)<br\\s*/?>", "\n")
        s = replace(s, "(?i)</p>", "\n\n")
        s = replace(s, "(?i)</div>", "\n")
        s = replace(s, "(?i)</li>", "\n")
        s = replace(s, "(?i)<(h1|h2|h3|h4|h5|h6)>", "\n\n")
        s = replace(s, "<[^>]+>", "")
        s = s.replacingOccurrences(of: "&nbsp;", with: " ")
            .replacingOccurrences(of: "&lt;", with: "<")
            .replacingOccurrences(of: "&gt;", with: ">")
            .replacingOccurrences(of: "&quot;", with: "\"")
            .replacingOccurrences(of: "&#39;", with: "'")
            .replacingOccurrences(of: "&amp;", with: "&")
        s = replace(s, "[\\t ]+\\n", "\n")
        s = replace(s, "\\n{3,}", "\n\n")
        return s.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    // MARK: - 54 CSV <-> JSON

    static func parseCsv(_ input: String) -> [[String]] {
        var rows: [[String]] = []
        var cur: [String] = []
        var cell = ""
        var q = false
        let cs = Array(input)
        var i = 0
        while i < cs.count {
            let c = cs[i]
            if q {
                if c == "\"" {
                    if i + 1 < cs.count && cs[i + 1] == "\"" { cell.append("\""); i += 1 }
                    else { q = false }
                } else { cell.append(c) }
                i += 1
                continue
            }
            if c == "\"" { q = true; i += 1; continue }
            if c == "," || c == "\t" { cur.append(cell); cell = ""; i += 1; continue }
            if c == "\n" || c == "\r" {
                if c == "\r" && i + 1 < cs.count && cs[i + 1] == "\n" { i += 1 }
                cur.append(cell)
                cell = ""
                if !(cur.count == 1 && cur[0].isEmpty) { rows.append(cur) }
                cur = []
                i += 1
                continue
            }
            cell.append(c)
            i += 1
        }
        if !cell.isEmpty || !cur.isEmpty {
            cur.append(cell)
            rows.append(cur)
        }
        return rows
    }

    static func jesc(_ s: String) -> String {
        s.replacingOccurrences(of: "\\", with: "\\\\")
            .replacingOccurrences(of: "\"", with: "\\\"")
            .replacingOccurrences(of: "\n", with: "\\n")
            .replacingOccurrences(of: "\r", with: "")
    }

    static func numOrStr(_ v: String) -> String {
        let t = v.trimmingCharacters(in: .whitespaces)
        if t.isEmpty { return "\"\"" }
        if matches(t, "^-?[0-9]+(.[0-9]+)?$") { return t }
        if t == "true" || t == "false" || t == "null" { return t }
        return "\"" + jesc(t) + "\""
    }

    static func csv2json(_ input: String, _ header: Bool) throws -> String {
        let rows = parseCsv(input.trimmingCharacters(in: .whitespacesAndNewlines))
        if rows.isEmpty { return "[]" }
        var sb = "["
        if header && rows.count >= 2 {
            let keys = rows[0]
            for r in 1..<rows.count {
                if r > 1 { sb += "," }
                sb += "\n  {"
                for cIdx in 0..<keys.count {
                    if cIdx > 0 { sb += ", " }
                    let v = cIdx < rows[r].count ? rows[r][cIdx] : ""
                    sb += "\"" + jesc(keys[cIdx]) + "\": " + numOrStr(v)
                }
                sb += "}"
            }
        } else {
            for r in 0..<rows.count {
                if r > 0 { sb += "," }
                sb += "\n  ["
                let row = rows[r]
                for cIdx in 0..<row.count {
                    if cIdx > 0 { sb += ", " }
                    sb += numOrStr(row[cIdx])
                }
                sb += "]"
            }
        }
        sb += "\n]"
        return sb
    }

    static func csvCell(_ v: JVal?) -> String {
        guard let v = v else { return "" }
        switch v {
        case .null: return ""
        case .arr, .obj: return Json.dump(v, "")
        default: return v.text
        }
    }

    static func quoteCell(_ s: String) -> String {
        if s.contains(",") || s.contains("\"") || s.contains("\n") {
            return "\"" + s.replacingOccurrences(of: "\"", with: "\"\"") + "\""
        }
        return s
    }

    static func json2csv(_ input: String) throws -> String {
        let o = try Json.parse(input.trimmingCharacters(in: .whitespacesAndNewlines))
        var rows: [[String]] = []
        if case .arr(let arr) = o {
            if let first = arr.first, case .obj = first {
                var keys: [String] = []
                for x in arr {
                    if case .obj(let pairs) = x {
                        for kv in pairs where !keys.contains(kv.0) { keys.append(kv.0) }
                    }
                }
                rows.append(keys)
                for x in arr {
                    var row: [String] = []
                    for k in keys {
                        if case .obj(let pairs) = x {
                            let v = pairs.first { $0.0 == k }?.1
                            row.append(csvCell(v))
                        } else {
                            row.append("")
                        }
                    }
                    rows.append(row)
                }
            } else {
                for x in arr {
                    var row: [String] = []
                    if case .arr(let inner) = x {
                        for v in inner { row.append(csvCell(v)) }
                    } else {
                        row.append(csvCell(x))
                    }
                    rows.append(row)
                }
            }
        } else if case .obj(let pairs) = o {
            for e in pairs {
                rows.append([e.0, csvCell(e.1)])
            }
        }
        var sb = ""
        for row in rows {
            for i in 0..<row.count {
                if i > 0 { sb += "," }
                sb += quoteCell(row[i])
            }
            sb += "\n"
        }
        return sb.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    // MARK: - 55 XML <-> JSON

    static func xml2json(_ input: String) throws -> String {
        var s = input
        s = replace(s, "(?s)<!DOCTYPE[^>]*>", "")
        s = replace(s, "(?s)<!--.*?-->", "")
        s = replace(s, "(?s)<?xml[^>]*>", "")
        let root = try Xml.parse(s.trimmingCharacters(in: .whitespacesAndNewlines))
        return Json.dump(.obj([("root", root)]), "  ")
    }

    static func json2xml(_ input: String) throws -> String {
        let o = try Json.parse(input.trimmingCharacters(in: .whitespacesAndNewlines))
        var sb = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
        if case .obj(let pairs) = o, pairs.count == 1, pairs[0].0 == "root" {
            xmlWrite(&sb, "root", pairs[0].1, "")
        } else {
            xmlWrite(&sb, "root", o, "")
        }
        return sb.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    static func xmlWrite(_ sb: inout String, _ tag: String, _ v: JVal, _ ind: String) {
        switch v {
        case .obj(let pairs):
            sb += ind + "<" + tag + ">\n"
            for e in pairs { xmlWrite(&sb, e.0, e.1, ind + "  ") }
            sb += ind + "</" + tag + ">\n"
        case .arr(let list):
            for x in list { xmlWrite(&sb, tag, x, ind) }
        case .null:
            sb += ind + "<" + tag + ">" + "</" + tag + ">\n"
        default:
            sb += ind + "<" + tag + ">" + esc(v.text) + "</" + tag + ">\n"
        }
    }

    // MARK: - 57 清理 / 58 统计

    static func cleanup(_ input: String) -> String {
        var s = input.replacingOccurrences(of: "\r\n", with: "\n").replacingOccurrences(of: "\r", with: "\n")
        s = replace(s, "[\\t ]+\\n", "\n")
        s = replace(s, "\\n{3,}", "\n\n")
        return s.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    static func stats(_ input: String) -> String {
        let chars = input.count
        let noSpace = input.filter { !$0.isWhitespace }.count
        let lines = input.isEmpty ? 0 : input.components(separatedBy: "\n").count
        var cjk = 0
        var words = 0
        var inWord = false
        for scalar in input.unicodeScalars {
            let v = scalar.value
            if v >= 0x4E00 && v <= 0x9FFF {
                cjk += 1
                inWord = false
            } else if CharacterSet.alphanumerics.contains(scalar) {
                if !inWord { words += 1 }
                inWord = true
            } else {
                inWord = false
            }
        }
        let total = cjk + words
        var sb = "字符数：\(chars)\n"
        sb += "不含空格：\(noSpace)\n"
        sb += "行数：\(lines)\n"
        sb += "汉字：\(cjk)\n"
        sb += "英文词：\(words)\n"
        sb += "字数合计：\(total)\n"
        sb += "预计阅读：\(max(1, total / 300)) 分钟"
        return sb
    }

    // MARK: - 59 命名风格

    static func cap(_ s: String) -> String {
        s.isEmpty ? s : s.prefix(1).uppercased() + s.dropFirst()
    }

    static func rename(_ input: String, _ style: Int) -> String {
        let trimmed = input.trimmingCharacters(in: .whitespaces)
        var parts: [String] = []
        var buf = ""
        let cs = Array(trimmed)
        let sep: (Character) -> Bool = { c in !(c.isLetter || c.isNumber) || (c.unicodeScalars.first.map { $0.value > 0x7F } ?? true) }
        for i in 0..<cs.count {
            let c = cs[i]
            if sep(c) {
                if !buf.isEmpty { parts.append(buf); buf = "" }
                continue
            }
            // 小写/数字后接大写，切一刀
            if c.isUppercase, i > 0, let prev = cs[i - 1] as Character?, prev.isLowercase || prev.isNumber, !buf.isEmpty {
                parts.append(buf)
                buf = ""
            }
            buf.append(c)
        }
        if !buf.isEmpty { parts.append(buf) }
        let w = parts.map { $0.lowercased() }.filter { !$0.isEmpty }
        if w.isEmpty { return input }
        var sb = ""
        for i in 0..<w.count {
            let x = w[i]
            if style == 0 { sb += i == 0 ? x : cap(x) }
            else if style == 2 { sb += i == 0 ? x : "-" + x }
            else if style == 3 { sb += (i == 0 ? "" : " ") + cap(x) }
            else { sb += (i == 0 ? "" : "_") + x }
        }
        return sb
    }

    // MARK: - 60 去重排序

    static func lines(_ input: String, _ act: Int) -> String {
        var list = input.components(separatedBy: "\n")
        if act == 0 {
            var out: [String] = []
            for s in list where !out.contains(s) { out.append(s) }
            list = out
        } else if act == 1 {
            list.sort()
        } else {
            list.shuffle()
        }
        return list.joined(separator: "\n").trimmingCharacters(in: .whitespacesAndNewlines)
    }

    // MARK: - 61 文本对比

    static func diff(_ a: String, _ b: String) -> String {
        let x = a.components(separatedBy: "\n")
        let y = b.components(separatedBy: "\n")
        var sb = ""
        var same = 0
        var chg = 0
        let n = max(x.count, y.count)
        for i in 0..<n {
            let l: String? = i < x.count ? x[i] : nil
            let r: String? = i < y.count ? y[i] : nil
            if let l = l, let r = r, l == r { same += 1; continue }
            chg += 1
            if let l = l { sb += "- " + l + "\n" }
            if let r = r { sb += "+ " + r + "\n" }
        }
        sb += "\n相同行：\(same)  差异行：\(chg)"
        return sb
    }

    // MARK: - 62 表格对齐

    static func width(_ s: String) -> Int {
        var w = 0
        for scalar in s.unicodeScalars {
            w += scalar.value > 0x2E80 ? 2 : 1
        }
        return w
    }

    static func align(_ input: String) -> String {
        let sepIsTab = input.contains("\t")
        var rows: [[String]] = []
        var cols = 0
        for line in input.components(separatedBy: "\n") {
            if line.trimmingCharacters(in: .whitespaces).isEmpty { continue }
            var c: [String]
            if sepIsTab {
                c = line.components(separatedBy: "\t")
            } else {
                let parsed = parseCsv(line)
                c = parsed.isEmpty ? [] : parsed[0]
            }
            cols = max(cols, c.count)
            rows.append(c)
        }
        var w = [Int](repeating: 0, count: max(cols, 1))
        for r in rows {
            for i in 0..<r.count {
                w[i] = max(w[i], width(r[i].trimmingCharacters(in: .whitespaces)))
            }
        }
        var sb = ""
        for r in rows {
            var line = ""
            for i in 0..<cols {
                let cell = i < r.count ? r[i].trimmingCharacters(in: .whitespaces) : ""
                line += cell
                let pad = w[i] - width(cell)
                if i < cols - 1 {
                    for _ in 0..<(pad + 1) { line += " " }
                }
            }
            line = replace(line, " +$", "")
            sb += line + "\n"
        }
        return sb.trimmingCharacters(in: .whitespacesAndNewlines)
    }
}
