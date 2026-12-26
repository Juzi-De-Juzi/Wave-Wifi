import Foundation

// MARK: - 63 ~ 95：生活与编码类工具（对照 Extra.java 后半段）

extension Extra {

    // MARK: 63 工作日

    static func workday(_ date: String, _ n: Int) throws -> String {
        let start = try Engine.parseDate(date)
        var cal = Calendar.current
        cal.timeZone = TimeZone.current
        var d = start
        let step = n >= 0 ? 1 : -1
        var left = abs(n)
        while left > 0 {
            d = cal.date(byAdding: .day, value: step, to: d) ?? d
            let w = cal.component(.weekday, from: d)
            if w != 1 && w != 7 { left -= 1 }
        }
        let out = Engine.df().string(from: d)
        return out + "\n跳过周末，未考虑法定节假日"
    }

    // MARK: 64 房贷

    static func mortgage(_ wan: Double, _ rate: Double, _ years: Double, _ mode: Int) -> String {
        let p = wan * 10000
        let months = Engine.toInt(years * 12)
        if months <= 0 { return "年限要大于 0" }
        let r = rate / 100 / 12
        var sb = ""
        if mode == 0 {
            let pay = r == 0 ? p / Double(months)
                             : p * r * pow(1 + r, Double(months)) / (pow(1 + r, Double(months)) - 1)
            sb = "月供：\(Fmt.money(pay))\n"
            sb += "总还款：\(Fmt.money(pay * Double(months)))\n"
            sb += "总利息：\(Fmt.money(pay * Double(months) - p))"
        } else {
            let per = p / Double(months)
            let first = per + p * r
            let last = per + per * r
            let total = p + r * p * Double(months + 1) / 2.0
            sb = "首月月供：\(Fmt.money(first))\n"
            sb += "末月月供：\(Fmt.money(last))\n"
            sb += "总还款：\(Fmt.money(total))\n"
            sb += "总利息：\(Fmt.money(total - p))"
        }
        return sb
    }

    // MARK: 65 折扣

    static func discount(_ price: Double, _ zhe: Double, _ off: Double) -> String {
        var pay = price * zhe / 10.0 - off
        if pay < 0 { pay = 0 }
        var sb = "到手价：\(Fmt.money(pay))\n"
        sb += "优惠：\(Fmt.money(price - pay))"
        if price > 0 {
            sb += "（\(String(format: "%.1f", (1 - pay / price) * 100))%）"
        }
        sb += "\n每 100 元实际付：\(Fmt.money(price > 0 ? pay / price * 100 : 0))"
        return sb
    }

    // MARK: 67 时区

    static func tz(_ time: String, _ from: Int, _ to: Int) throws -> String {
        let offs = [8, 9, 0, 1, 4, -5, -8, 10]
        let t = time.trimmingCharacters(in: .whitespaces).replacingOccurrences(of: "T", with: " ")
        let d = t.components(separatedBy: " ")
        let ymd = d[0].components(separatedBy: "-")
        guard ymd.count >= 3, let y = Int(ymd[0]), let mo = Int(ymd[1]), let da = Int(ymd[2]) else {
            throw ToolError("时间格式如 2026-12-09 12:00")
        }
        let hm = (d.count > 1 ? d[1] : "00:00").components(separatedBy: ":")
        let hh = Int(hm[0]) ?? 0
        let mi = hm.count > 1 ? (Int(hm[1]) ?? 0) : 0
        var comps = DateComponents()
        comps.year = y
        comps.month = mo
        comps.day = da
        comps.hour = hh
        comps.minute = mi
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(secondsFromGMT: 0)!
        guard let base = cal.date(from: comps) else { throw ToolError("时间格式如 2026-12-09 12:00") }
        let shifted = base.addingTimeInterval(Double(-offs[from] + offs[to]) * 3600)
        let c2 = cal.dateComponents([.year, .month, .day, .hour, .minute], from: shifted)
        let out = String(format: "%04d-%02d-%02d %02d:%02d", c2.year ?? 0, c2.month ?? 0, c2.day ?? 0, c2.hour ?? 0, c2.minute ?? 0)
        return "换算结果：\(out)\n时差：\(offs[to] - offs[from]) h"
    }

    // MARK: 68 罗马数字

    static func toRoman(_ n: Int) -> String {
        if n <= 0 || n > 3999 { return "仅支持 1-3999" }
        let sym = ["M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"]
        let val = [1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1]
        var x = n
        var sb = ""
        for i in 0..<val.count {
            while x >= val[i] { sb += sym[i]; x -= val[i] }
        }
        return sb
    }

    static func fromRoman(_ s: String) -> String {
        let u = s.trimmingCharacters(in: .whitespaces).uppercased()
        let v: [Character: Int] = ["I": 1, "V": 5, "X": 10, "L": 50, "C": 100, "D": 500, "M": 1000]
        var sum = 0
        let cs = Array(u)
        for i in 0..<cs.count {
            guard let a = v[cs[i]] else { return "含非法字符：\(cs[i])" }
            if i + 1 < cs.count, let next = v[cs[i + 1]], next > a { sum -= a } else { sum += a }
        }
        return String(sum)
    }

    // MARK: 75 YAML <-> JSON

    static func yaml2json(_ input: String) throws -> String {
        let o = try Yaml.parse(input)
        return Json.dump(o, "  ")
    }

    static func json2yaml(_ input: String) throws -> String {
        let o = try Json.parse(input.trimmingCharacters(in: .whitespacesAndNewlines))
        return Yaml.write(o).trimmingCharacters(in: .whitespacesAndNewlines)
    }

    // MARK: 81 进制转换（字符串大数，等价 BigInteger）

    static let sym36 = Array("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ")

    static func decMulAdd(_ dec: inout [Int], _ mul: Int, _ add: Int) {
        var carry = add
        for i in 0..<dec.count {
            let v = dec[i] * mul + carry
            dec[i] = v % 10
            carry = v / 10
        }
        while carry > 0 {
            dec.append(carry % 10)
            carry /= 10
        }
    }

    static func decDivMod(_ dec: inout [Int], _ d: Int) -> Int {
        var rem = 0
        var i = dec.count - 1
        while i >= 0 {
            let v = rem * 10 + dec[i]
            dec[i] = v / d
            rem = v % d
            i -= 1
        }
        while dec.count > 1 && dec.last == 0 { dec.removeLast() }
        return rem
    }

    static func decString(_ dec: [Int]) -> String {
        dec.reversed().map { String($0) }.joined()
    }

    static func baseConv(_ text: String, _ fromIdx: Int, _ toIdx: Int) throws -> String {
        let radices = [2, 8, 10, 16, 36]
        let fromBase = radices[fromIdx]
        let toBase = radices[toIdx]
        let v = text.trimmingCharacters(in: .whitespaces).lowercased()
        if v.isEmpty { throw ToolError("请输入数字") }
        var dec: [Int] = [0]
        for ch in v {
            let digit: Int
            if let d = ch.wholeNumberValue, ch.isNumber {
                digit = d
            } else if let a = ch.asciiValue, ch.isLetter {
                digit = Int(a - 97) + 10
            } else {
                throw ToolError("该进制下非法字符：\(v)")
            }
            if digit < 0 || digit >= fromBase { throw ToolError("该进制下非法字符：\(v)") }
            decMulAdd(&dec, fromBase, digit)
        }
        let decStr = decString(dec)
        // 转目标进制
        var out = ""
        var work = dec
        if work.count == 1 && work[0] == 0 {
            out = "0"
        } else {
            while !(work.count == 1 && work[0] == 0) {
                let r = decDivMod(&work, toBase)
                out = String(sym36[r]) + out
            }
        }
        // 二进制 / 十六进制附注
        func inBase(_ b: Int) -> String {
            var w = dec
            if w.count == 1 && w[0] == 0 { return "0" }
            var s = ""
            while !(w.count == 1 && w[0] == 0) {
                s = String(sym36[decDivMod(&w, b)]) + s
            }
            return s
        }
        var sb = "结果：\(out)\n"
        sb += "十进制：\(decStr)\n"
        sb += "二进制：\(inBase(2))\n"
        sb += "十六进制：\(inBase(16))"
        return sb
    }

    // MARK: 82 位运算

    static func parseLong(_ s: String) throws -> Int64 {
        let v = s.trimmingCharacters(in: .whitespaces)
        if v.hasPrefix("0x") || v.hasPrefix("0X"), let x = Int64(v.dropFirst(2), radix: 16) { return x }
        if v.hasPrefix("0b") || v.hasPrefix("0B"), let x = Int64(v.dropFirst(2), radix: 2) { return x }
        guard let x = Int64(v) else { throw ToolError("不是整数：\(v)") }
        return x
    }

    static func bitOp(_ sa: String, _ sb: String, _ op: Int) throws -> String {
        let x = try parseLong(sa)
        let y = try parseLong(sb)
        var r: Int64 = 0
        var name = ""
        switch op {
        case 0: r = x & y; name = "AND"
        case 1: r = x | y; name = "OR"
        case 2: r = x ^ y; name = "XOR"
        case 3: r = x << y; name = "SHL"
        default: r = x >> y; name = "SHR"
        }
        let bin = String(r, radix: 2)
        let hex = String(r, radix: 16).uppercased()
        return "结果：\(r)\n二进制：\(bin)\n十六进制：0x\(hex)（\(name)）"
    }

    // MARK: 83 子网

    static func ipOf(_ v: Int64) -> String {
        return "\(((v >> 24) & 0xFF)).\(((v >> 16) & 0xFF)).\(((v >> 8) & 0xFF)).\((v & 0xFF))"
    }

    static func subnet(_ input: String) throws -> String {
        let v = input.trimmingCharacters(in: .whitespaces)
        guard let slash = v.firstIndex(of: "/") else { throw ToolError("格式如 192.168.1.0/24") }
        let ip = String(v[v.startIndex..<slash])
        guard let prefix = Int(v[v.index(after: slash)...].trimmingCharacters(in: .whitespaces)) else {
            throw ToolError("掩码需在 0-32")
        }
        if prefix < 0 || prefix > 32 { throw ToolError("掩码需在 0-32") }
        let parts = ip.components(separatedBy: ".")
        if parts.count != 4 { throw ToolError("IP 格式不对") }
        var addr: Int64 = 0
        for s in parts {
            guard let b = Int64(s.trimmingCharacters(in: .whitespaces)), b >= 0, b <= 255 else {
                throw ToolError("IP 段需在 0-255")
            }
            addr = (addr << 8) | b
        }
        let mask: Int64 = prefix == 0 ? 0 : ((0xFFFFFFFF << (32 - prefix)) & 0xFFFFFFFF)
        let net = addr & mask
        let bcast = net | (~mask & 0xFFFFFFFF)
        let hosts: Int64 = prefix >= 31 ? (prefix == 32 ? 1 : 2) : (bcast - net - 1)
        var sb = "网络：\(ipOf(net))\n"
        sb += "掩码：\(ipOf(mask))  /\(prefix)\n"
        sb += "广播：\(ipOf(bcast))\n"
        sb += "可用主机：\(hosts)"
        return sb
    }

    // MARK: 84 中文数字

    static func cnNum(_ input: String) throws -> String {
        var s = input.trimmingCharacters(in: .whitespaces)
        if s.isEmpty { throw ToolError("请输入中文数字") }
        let digits = Array("零一二三四五六七八九")
        var total: Int64 = 0
        var section: Int64 = 0
        var cur: Int64 = 0
        let neg = s.hasPrefix("负")
        if neg { s = String(s.dropFirst()) }
        for c in s {
            if let idx = digits.firstIndex(of: c) {
                cur = Int64(idx)
            } else if c == "十" {
                section += (cur == 0 ? 1 : cur) * 10
                cur = 0
            } else if c == "百" {
                section += cur * 100
                cur = 0
            } else if c == "千" {
                section += cur * 1000
                cur = 0
            } else if c == "万" {
                total += (section + cur) * 10000
                section = 0
                cur = 0
            } else if c == "亿" {
                total = (total + section + cur) * 100000000
                section = 0
                cur = 0
            } else if c == "两" {
                cur = 2
            } else if c == " " || c == "," {
                continue
            } else {
                throw ToolError("含非法字符：\(c)")
            }
        }
        var v = total + section + cur
        if neg { v = -v }
        return "结果：\(v)"
    }

    // MARK: 85 人民币大写

    static func rmb(_ input: String) throws -> String {
        let d = Double(input.trimmingCharacters(in: .whitespaces)) ?? 0
        if d < 0 { throw ToolError("金额不能为负") }
        let fen = Int64((d * 100).rounded())
        let yuan = fen / 100
        let jiao = (fen / 10) % 10
        let f = fen % 10
        if yuan > 999999999999 { throw ToolError("金额过大") }
        let digits = ["零", "壹", "贰", "叁", "肆", "伍", "陆", "柒", "捌", "玖"]
        let unit = ["", "拾", "佰", "仟"]
        let big = ["", "万", "亿"]
        var sb = ""
        let ys = String(yuan)
        let len = ys.count
        var zero = false
        for (i, ch) in ys.enumerated() {
            let d0 = Int(String(ch)) ?? 0
            let pos = len - 1 - i
            let u = pos % 4
            let b = pos / 4
            if d0 == 0 {
                zero = true
            } else {
                if zero && !sb.isEmpty { sb += "零" }
                zero = false
                sb += digits[d0] + unit[u]
            }
            if u == 0 && b > 0 { sb += big[b] }
        }
        let out = sb.isEmpty ? "零" : sb
        var r = out + "元"
        if jiao == 0 && f == 0 {
            r += "整"
        } else {
            if jiao > 0 { r += digits[Int(jiao)] + "角" }
            if f > 0 {
                if jiao == 0 { r += "零" }
                r += digits[Int(f)] + "分"
            }
        }
        return r
    }

    // MARK: 86 文本脱敏

    static func maskText(_ text: String, _ mode: Int) throws -> String {
        if text.trimmingCharacters(in: .whitespaces).isEmpty { throw ToolError("请输入文本") }
        var out = text
        switch mode {
        case 0: out = replace(text, "(1[3-9][0-9])([0-9]{4})([0-9]{4})", "$1****$3")
        case 1: out = replace(text, "([A-Za-z0-9._%+-])([A-Za-z0-9._%+-]*)(@[A-Za-z0-9.-]+)", "$1***$3")
        case 2: out = replace(text, "([0-9]{6})([0-9]{8})([0-9]{3}[0-9Xx])", "$1********$3")
        default: out = replace(text, "([0-9]{4})[0-9]{8,12}([0-9]{4})", "$1 **** **** $2")
        }
        var hits = 0
        let limit = min(text.count, out.count)
        for (i, ch) in out.enumerated() where i < limit && ch == "*" { hits += 1 }
        return out + "\n\n已打码：\(hits) 处"
    }

    // MARK: 88 编码转换

    static func encConv(_ text: String, _ from: Int, _ to: Int) throws -> String {
        #if os(iOS)
        let encs: [String.Encoding] = [
            .utf8,
            String.Encoding(rawValue: CFStringConvertEncodingToNSStringEncoding(CFStringEncoding(CFStringEncodings.GBK_95.rawValue))),
            String.Encoding(rawValue: CFStringConvertEncodingToNSStringEncoding(CFStringEncoding(CFStringEncodings.GB_18030_2000.rawValue))),
            String.Encoding(rawValue: CFStringConvertEncodingToNSStringEncoding(CFStringEncoding(CFStringEncodings.big5.rawValue))),
            .isoLatin1
        ]
        guard let data = text.data(using: encs[from]) else { throw ToolError("转换失败：源编码无法表示该文本") }
        guard let out = String(data: data, encoding: encs[to]) else { throw ToolError("转换失败：目标编码无法表示该文本") }
        return "结果：\n\(out)\n\n字节数：\(data.count)"
        #else
        // 非苹果平台没有 CF 编码表，仅在本地校验时跳过
        throw ToolError("当前平台不支持该编码")
        #endif
    }

    // MARK: 89 简繁

    static let S = "国门东车马长见说还岁飞为与专业业务丛丝两个丰临举义乐乔习乡书买乱争亏亚产亩亲亿仅从仑仓仪们价众优会伤伟传休伞伟舰爷"
    static let TRAD = "國門東車馬長見說還歲飛為與專業業務叢絲兩個豐臨舉義樂喬習鄉書買亂爭虧亞產畝親億僅從崙倉儀們價眾優會傷偉傳休傘偉艦爺"

    static func s2t(_ text: String, _ toTrad: Bool) throws -> String {
        if text.trimmingCharacters(in: .whitespaces).isEmpty { throw ToolError("请输入文本") }
        let from = Array(toTrad ? S : TRAD)
        let to = Array(toTrad ? TRAD : S)
        var out = ""
        for c in text {
            if let i = from.firstIndex(of: c), i < to.count {
                out.append(to[i])
            } else {
                out.append(c)
            }
        }
        return out
    }

    // MARK: 91 身份证

    static func idCard(_ input: String) throws -> String {
        let id = input.trimmingCharacters(in: .whitespaces).uppercased()
        if !matches(id, "^[0-9]{17}[0-9X]$") { throw ToolError("需 18 位身份证号") }
        let w = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]
        let chk: [Character] = ["1", "0", "X", "9", "8", "7", "6", "5", "4", "3", "2"]
        let cs = Array(id)
        var sum = 0
        for i in 0..<17 { sum += (Int(String(cs[i])) ?? 0) * w[i] }
        let ok = chk[sum % 11] == cs[17]
        let birth = "\(String(cs[6...9]))-\(String(cs[10...11]))-\(String(cs[12...13]))"
        let male = ((Int(String(cs[16])) ?? 0) % 2) == 1
        let region = province(String(cs[0...1]))
        return "校验位：\(ok ? "正确" : "错误")\n出生日期：\(birth)\n性别：\(male ? "男" : "女")\n地区：\(region)"
    }

    static func province(_ code: String) -> String {
        let m: [String: String] = ["11": "北京", "12": "天津", "13": "河北", "14": "山西", "15": "内蒙古",
                                   "21": "辽宁", "22": "吉林", "23": "黑龙江", "31": "上海", "32": "江苏",
                                   "33": "浙江", "34": "安徽", "35": "福建", "36": "江西", "37": "山东",
                                   "41": "河南", "42": "湖北", "43": "湖南", "44": "广东", "45": "广西",
                                   "46": "海南", "50": "重庆", "51": "四川", "52": "贵州", "53": "云南",
                                   "54": "西藏", "61": "陕西", "62": "甘肃", "63": "青海", "64": "宁夏",
                                   "65": "新疆", "71": "台湾", "81": "香港", "82": "澳门"]
        return m[code] ?? "未知"
    }

    // MARK: 92 Luhn

    static func luhn(_ input: String) throws -> String {
        let card = input.filter { $0.isNumber }
        if card.count < 12 { throw ToolError("卡号至少 12 位") }
        var sum = 0
        var dbl = false
        for ch in card.reversed() {
            var d = Int(String(ch)) ?? 0
            if dbl {
                d *= 2
                if d > 9 { d -= 9 }
            }
            sum += d
            dbl.toggle()
        }
        let ok = sum % 10 == 0
        let brand: String
        if card.hasPrefix("4") { brand = "Visa" }
        else if card.hasPrefix("5") { brand = "MasterCard" }
        else if card.hasPrefix("62") { brand = "UnionPay" }
        else if card.hasPrefix("34") || card.hasPrefix("37") { brand = "Amex" }
        else { brand = "未知" }
        return "校验：\(ok ? "通过" : "不通过")\n卡组织：\(brand)\n位数：\(card.count)"
    }

    // MARK: 93 个税

    static func tax(_ income: Double, _ deduct: Double) throws -> String {
        if income <= 0 { throw ToolError("收入需大于 0") }
        let taxable = income - 5000 - deduct
        var rate = 0.0
        var quick = 0.0
        if taxable <= 0 { rate = 0; quick = 0 }
        else if taxable <= 3000 { rate = 0.03; quick = 0 }
        else if taxable <= 12000 { rate = 0.1; quick = 210 }
        else if taxable <= 25000 { rate = 0.2; quick = 1410 }
        else if taxable <= 35000 { rate = 0.25; quick = 2660 }
        else if taxable <= 55000 { rate = 0.3; quick = 4410 }
        else if taxable <= 80000 { rate = 0.35; quick = 7160 }
        else { rate = 0.45; quick = 15160 }
        let t = max(0, taxable * rate - quick)
        var sb = "应纳税所得额：\(Fmt.money(max(0, taxable)))\n"
        sb += "税率：\(String(format: "%.0f", rate * 100))%\n"
        sb += "个税：\(Fmt.money(t))\n"
        sb += "税后：\(Fmt.money(income - t - deduct))\n"
        sb += "速算扣除：\(Fmt.money(quick))"
        return sb
    }

    // MARK: 95 AA 分账

    static func splitBill(_ total: Double, _ people: Double, _ tip: Double) throws -> String {
        if people < 1 { throw ToolError("人数至少 1") }
        let t = total * (1 + tip / 100)
        let per = t / people
        return "含小费总额：\(Fmt.money(t))\n人均：\(Fmt.money(per))\n小费：\(Fmt.money(total * tip / 100))"
    }
}
