import Foundation

// MARK: - 11 ~ 18：编码类工具（对照 ToolActivity 里的 timestamp / cron / regex / json / codec / gen / color）

extension Engine {

    static func fmt(_ date: Date, _ pattern: String, _ tz: TimeZone) -> String {
        let f = DateFormatter()
        f.dateFormat = pattern
        f.locale = Locale(identifier: "en_US_POSIX")
        f.timeZone = tz
        return f.string(from: date)
    }

    // MARK: 11 时间戳

    static func timestamp(_ c: Ctx) throws -> String {
        let v = c.s(0)
        let tz = TimeZone.current
        var sb = ""
        if Extra.matches(v, "^[0-9]+$") {
            var n = Int64(v) ?? 0
            if n < 100_000_000_000 { n *= 1000 }
            let d = Date(timeIntervalSince1970: Double(n) / 1000)
            sb += "本地：" + fmt(d, "yyyy-MM-dd HH:mm:ss", tz) + "\n"
            sb += "UTC：" + fmt(d, "yyyy-MM-dd HH:mm:ss", TimeZone(identifier: "UTC")!) + "\n"
            sb += "ISO：" + fmt(d, "yyyy-MM-dd'T'HH:mm:ss'Z'", tz) + "\n"
            let ms = Int64(Date().timeIntervalSince1970 * 1000)
            sb += "秒：\(n / 1000)毫秒：\(n)\n"
            sb += "距今：\(Fmt.num(Double(ms - n) / 86400000.0)) 天"
        } else {
            let norm = v.replacingOccurrences(of: "T", with: " ")
            let pats = ["yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd"]
            var parsed: Date?
            for p in pats {
                let f = DateFormatter()
                f.dateFormat = p
                f.locale = Locale(identifier: "en_US_POSIX")
                f.timeZone = tz
                f.isLenient = false
                if let d = f.date(from: norm) { parsed = d; break }
            }
            guard let d = parsed else {
                return "无法识别，请输入纯数字时间戳或 2026-12-08 12:00:00"
            }
            let ms = Int64(d.timeIntervalSince1970 * 1000)
            sb += "秒：\(ms / 1000)毫秒：\(ms)\n"
            let name = tz.localizedName(for: .standard, locale: Locale(identifier: "zh_CN")) ?? tz.identifier
            sb += "本地：" + fmt(d, "yyyy-MM-dd HH:mm:ss", tz) + "（\(name)）"
        }
        return sb
    }

    // MARK: 12 Cron

    static func cronPart(_ p: String, _ idx: Int) -> String {
        let units = ["分钟", "小时", "天", "月", "天"]
        if p == "*" { return "每" + units[idx] }
        if p.hasPrefix("*/") {
            let unit = idx == 0 ? "分钟" : (idx == 1 ? "小时" : "单位")
            return "每 \(p.dropFirst(2)) \(unit)"
        }
        if p.contains(",") { return p.replacingOccurrences(of: ",", with: "、") }
        if p.contains("-") { return p.replacingOccurrences(of: "-", with: " 到 ") }
        return p
    }

    static func fieldMatch(_ f: String, _ v: Int, _ lo: Int, _ hi: Int) -> Bool {
        if f == "*" { return true }
        if f.hasPrefix("*/") {
            guard let step = Int(f.dropFirst(2)) else { return false }
            return step > 0 && (v - lo) % step == 0
        }
        for part in f.components(separatedBy: ",") {
            if part.contains("-") {
                let r = part.components(separatedBy: "-")
                if r.count >= 2, let a = Int(r[0]), let b = Int(r[1]), v >= a, v <= b { return true }
            } else if Extra.matches(part, "^[0-9]+$") {
                if Int(part) == v { return true }
            }
        }
        return false
    }

    static func cron(_ c: Ctx, act: Int) throws -> String {
        let e = c.s(0)
        let p = e.components(separatedBy: " ").filter { !$0.isEmpty }
        if p.count < 5 { return "标准 5 段：分 时 日 月 周" }
        let names = ["分钟", "小时", "日", "月", "星期"]
        var sb = "表达式：\(e)\n\n"
        for i in 0..<5 {
            sb += "\(names[i])：\(cronPart(p[i], i))\n"
        }
        if act == 1 {
            sb += "接下来 5 次：\n"
            var cal = Calendar.current
            cal.timeZone = TimeZone.current
            var d = Date(timeIntervalSince1970: (Date().timeIntervalSince1970 / 60).rounded(.down) * 60 + 60)
            var found = 0
            var i = 0
            while i < 525_600 && found < 5 {
                let comps = cal.dateComponents([.minute, .hour, .day, .month, .weekday], from: d)
                let ok = fieldMatch(p[0], comps.minute ?? 0, 0, 59)
                    && fieldMatch(p[1], comps.hour ?? 0, 0, 23)
                    && fieldMatch(p[2], comps.day ?? 0, 1, 31)
                    && fieldMatch(p[3], comps.month ?? 0, 1, 12)
                    && fieldMatch(p[4], (comps.weekday ?? 1) - 1, 0, 6)
                if ok {
                    sb += fmt(d, "yyyy-MM-dd HH:mm", TimeZone.current) + "\n"
                    found += 1
                }
                d = d.addingTimeInterval(60)
                i += 1
            }
            if found == 0 { sb += "一年内没有匹配时间（检查表达式）" }
        }
        return sb.trimmingCharacters(in: .newlines)
    }

    // MARK: 13 正则

    static func regex(_ c: Ctx, act: Int) throws -> String {
        let pat = c.s(0)
        let text = c.s(1)
        if pat.isEmpty { return "先填正则" }
        guard let re = try? NSRegularExpression(pattern: pat) else { return "正则语法有误" }
        var sb = ""
        var count = 0
        let ns = text as NSString
        let all = re.matches(in: text, options: [], range: NSRange(location: 0, length: ns.length))
        for m in all {
            count += 1
            sb += "\(count). \"\(ns.substring(with: m.range))\" @\(m.range.location)-\(m.range.location + m.range.length)"
            if m.numberOfRanges > 1 {
                sb += "  分组："
                for g in 1..<m.numberOfRanges {
                    let r = m.range(at: g)
                    let val = r.location == NSNotFound ? "null" : ns.substring(with: r)
                    sb += "$\(g)=\(val) "
                }
            }
            sb += "\n"
            if act == 0 && count >= 20 {
                sb += "…（只显示前 20 个）"
                break
            }
            if count > 2000 { break }
        }
        if count == 0 { return "没有匹配（共 0 处）" }
        return "共匹配 \(count) 处：\n" + sb.trimmingCharacters(in: .newlines)
    }

    // MARK: 14 JSON

    static func compact(_ v: JVal) -> String {
        switch v {
        case .obj(let pairs):
            return "{" + pairs.map { "\"" + Json.esc($0.0) + "\":" + compact($0.1) }.joined(separator: ",") + "}"
        case .arr(let list):
            return "[" + list.map { compact($0) }.joined(separator: ",") + "]"
        case .str(let s): return "\"" + Json.esc(s) + "\""
        case .null: return "null"
        case .bool(let b): return b ? "true" : "false"
        case .int(let i): return String(i)
        case .num(let d): return Json.dbl(d)
        }
    }

    static func pretty(_ c: String) -> String {
        var sb = ""
        var inStr = false
        var esc = false
        var lvl = 0
        for ch in c {
            if inStr {
                sb.append(ch)
                if esc { esc = false }
                else if ch == "\\" { esc = true }
                else if ch == "\"" { inStr = false }
                continue
            }
            if ch == "\"" {
                inStr = true
                sb.append(ch)
            } else if ch == "{" || ch == "[" {
                sb.append(ch)
                sb += "\n"
                lvl += 1
                sb += String(repeating: "  ", count: lvl)
            } else if ch == "}" || ch == "]" {
                sb.append("\n")
                lvl -= 1
                sb += String(repeating: "  ", count: max(0, lvl))
                sb.append(ch)
            } else if ch == "," {
                sb += ",\n"
                sb += String(repeating: "  ", count: lvl)
            } else if ch == ":" {
                sb += ": "
            } else {
                sb.append(ch)
            }
        }
        return sb
    }

    static func jsonTool(_ c: Ctx, act: Int) throws -> String {
        let t = c.s(0)
        if t.isEmpty { return "先粘贴 JSON" }
        if act == 2 {
            do {
                _ = try Json.parse(t)
                return "✅ 结构合法"
            } catch let e as Json.ParseError {
                return "❌ 不合法：\(e.msg)"
            } catch {
                return "❌ 不合法：格式错误"
            }
        }
        let v = try Json.parse(t)
        let cp = compact(v)
        if act == 1 { return cp }
        return pretty(cp)
    }

    // MARK: 15 编解码

    static func urlEncode(_ s: String) -> String {
        var out = ""
        for byte in s.utf8 {
            let c = Character(UnicodeScalar(byte))
            if (c >= "a" && c <= "z") || (c >= "A" && c <= "Z") || (c >= "0" && c <= "9")
                || c == "." || c == "-" || c == "*" || c == "_" {
                out.append(c)
            } else if c == " " {
                out.append("+")
            } else {
                out += String(format: "%%%02X", byte)
            }
        }
        return out
    }

    static func urlDecode(_ s: String) throws -> String {
        var bytes: [UInt8] = []
        let cs = Array(s)
        var i = 0
        while i < cs.count {
            let c = cs[i]
            if c == "+" {
                bytes.append(32)
                i += 1
                continue
            }
            if c == "%" {
                if i + 2 >= cs.count { throw ToolError("URL 编码不完整") }
                let hex = String(cs[(i + 1)...(i + 2)])
                guard let v = UInt8(hex, radix: 16) else { throw ToolError("URL 编码不完整") }
                bytes.append(v)
                i += 3
                continue
            }
            bytes.append(contentsOf: String(c).utf8)
            i += 1
        }
        return String(decoding: bytes, as: UTF8.self)
    }

    static func codec(_ c: Ctx, act: Int) throws -> String {
        let t = c.s(0)
        switch act {
        case 0:
            return Data(t.utf8).base64EncodedString()
        case 1:
            guard let d = Data(base64Encoded: t, options: .ignoreUnknownCharacters) else {
                throw ToolError("不是合法的 Base64")
            }
            return String(decoding: d, as: UTF8.self)
        case 2:
            return urlEncode(t)
        case 3:
            return try urlDecode(t)
        case 4:
            return t.replacingOccurrences(of: "&", with: "&amp;")
                .replacingOccurrences(of: "<", with: "&lt;")
                .replacingOccurrences(of: ">", with: "&gt;")
                .replacingOccurrences(of: "\"", with: "&quot;")
                .replacingOccurrences(of: "'", with: "&#39;")
        default:
            return t.replacingOccurrences(of: "&lt;", with: "<")
                .replacingOccurrences(of: "&gt;", with: ">")
                .replacingOccurrences(of: "&quot;", with: "\"")
                .replacingOccurrences(of: "&#39;", with: "'")
                .replacingOccurrences(of: "&amp;", with: "&")
                .replacingOccurrences(of: "&nbsp;", with: " ")
        }
    }

    // MARK: 17 测试数据

    static func gen(_ c: Ctx, act: Int) -> String {
        let n = max(1, min(100, toInt(c.d(0))))
        let nic = ["晴天", "小鹿", "阿木", "夜航", "山楂", "海盐", "拾光", "松子", "白桃", "远山"]
        var sb = ""
        for _ in 0..<n {
            switch act {
            case 0:
                sb += UUID().uuidString.lowercased() + "\n"
            case 1:
                sb += "1\(3 + Int.random(in: 0..<6))9" + String(format: "%08d", Int.random(in: 0..<100_000_000)) + "\n"
            case 2:
                let domains = ["qq.com", "163.com", "gmail.com", "126.com"]
                sb += "user\(1000 + Int.random(in: 0..<9000))@\(domains[Int.random(in: 0..<4)])\n"
            default:
                sb += "\(nic[Int.random(in: 0..<nic.count)])_\(100 + Int.random(in: 0..<900))\n"
            }
        }
        return sb.trimmingCharacters(in: .newlines)
    }

    // MARK: 18 颜色

    static func hsv2rgb(_ h: Double, _ s: Double, _ v: Double) -> (Int, Int, Int) {
        if s <= 0 {
            let x = Int((v * 255).rounded())
            return (x, x, x)
        }
        var hh = h.truncatingRemainder(dividingBy: 360)
        if hh < 0 { hh += 360 }
        let sector = hh / 60
        let i = Int(sector)
        let f = sector - Double(i)
        let p = v * (1 - s)
        let q = v * (1 - s * f)
        let t = v * (1 - s * (1 - f))
        let rgb: (Double, Double, Double)
        switch i % 6 {
        case 0: rgb = (v, t, p)
        case 1: rgb = (q, v, p)
        case 2: rgb = (p, v, t)
        case 3: rgb = (p, q, v)
        case 4: rgb = (t, p, v)
        default: rgb = (v, p, q)
        }
        return (Int((rgb.0 * 255).rounded()), Int((rgb.1 * 255).rounded()), Int((rgb.2 * 255).rounded()))
    }

    static func rgb2hsv(_ r: Int, _ g: Int, _ b: Int) -> (Double, Double, Double) {
        let rf = Double(r) / 255, gf = Double(g) / 255, bf = Double(b) / 255
        let mx = max(rf, gf, bf)
        let mn = min(rf, gf, bf)
        let delta = mx - mn
        var h = 0.0
        if delta != 0 {
            if mx == rf { h = 60 * ((gf - bf) / delta) }
            else if mx == gf { h = 60 * ((bf - rf) / delta + 2) }
            else { h = 60 * ((rf - gf) / delta + 4) }
        }
        if h < 0 { h += 360 }
        let s = mx == 0 ? 0 : delta / mx
        return (h, s, mx)
    }

    static func colorTool(_ c: Ctx, act: Int) throws -> String {
        var h = c.s(0)
        if !h.hasPrefix("#") { h = "#" + h }
        if h.count == 4 {
            let cs = Array(h)
            h = "#\(cs[1])\(cs[1])\(cs[2])\(cs[2])\(cs[3])\(cs[3])"
        }
        guard h.count == 7, let value = Int(h.dropFirst(), radix: 16) else {
            throw ToolError("HEX 形如 #14367C")
        }
        let r = (value >> 16) & 0xFF
        let g = (value >> 8) & 0xFF
        let b = value & 0xFF
        switch act {
        case 0:
            return "HEX \(h.uppercased())\nRGB \(r), \(g), \(b)\nRGBA \(r), \(g), \(b), 255"
        case 1:
            return String(format: "#%06X", value ^ 0xFFFFFF)
        case 2:
            let hsv = rgb2hsv(r, g, b)
            var hue = (hsv.0 + 180).truncatingRemainder(dividingBy: 360)
            if hue < 0 { hue += 360 }
            let rgb = hsv2rgb(hue, 1, 1)
            return String(format: "#%02X%02X%02X", rgb.0, rgb.1, rgb.2)
        case 3:
            return lighten(value, 0.25)
        default:
            return lighten(value, -0.25)
        }
    }

    static func lighten(_ c: Int, _ f: Double) -> String {
        let r = (c >> 16) & 0xFF
        let g = (c >> 8) & 0xFF
        let b = c & 0xFF
        let nr = Int(max(0, min(255, Double(r) + 255 * f)))
        let ng = Int(max(0, min(255, Double(g) + 255 * f)))
        let nb = Int(max(0, min(255, Double(b) + 255 * f)))
        return String(format: "#%02X%02X%02X", nr, ng, nb)
    }
}
