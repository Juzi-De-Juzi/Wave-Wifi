import Foundation

struct ToolError: Error {
    let msg: String
    init(_ m: String) { msg = m }
}

/// 工具页的输入容器：texts 是「非选择类」字段（按出现顺序），choices 是每组选择的下标
struct Ctx {
    var texts: [String] = []
    var choices: [Int] = []

    func s(_ i: Int) -> String {
        i < texts.count ? texts[i].trimmingCharacters(in: .whitespacesAndNewlines) : ""
    }

    func raw(_ i: Int) -> String {
        i < texts.count ? texts[i] : ""
    }

    /// 与安卓 Engines.num(s, 0) 一致：空值、非法值都按 0 处理，并容忍「1,000」「20%」这类输入
    func d(_ i: Int) -> Double {
        let t = s(i).replacingOccurrences(of: "%", with: "").replacingOccurrences(of: ",", with: "")
        return Double(t) ?? 0
    }

    func ci(_ k: Int) -> Int {
        k < choices.count ? choices[k] : 0
    }
}

/// 与安卓版 ToolActivity.calc() 一一对应的分发器
enum Engine {

    static func toInt(_ v: Double) -> Int {
        if v.isNaN || v.isInfinite { return 0 }
        return Int(v)
    }

    static func run(_ id: String, act: Int, _ c: Ctx) throws -> String {
        if let tid = Int(id), tid >= 51, tid <= 99, ![71, 72, 73, 74, 76, 77, 80].contains(tid) {
            return try Extra.run(id, act: act, c)
        }
        switch id {
        case "1": return try sleepTool(c)
        case "2": return try dateCalc(c)
        case "3": return try birthday(c)
        case "4": return try units(c)
        case "5": return try resistor(c)
        case "6": return try ohm(c)
        case "7": return try dof(c)
        case "8": return try pace(c)
        case "9": return try bmi(c)
        case "11": return try timestamp(c)
        case "12": return try cron(c, act: act)
        case "13": return try regex(c, act: act)
        case "14": return try jsonTool(c, act: act)
        case "15": return try codec(c, act: act)
        case "16": return try hashTool(c, act: act)
        case "17": return gen(c, act: act)
        case "18": return try colorTool(c, act: act)
        case "21": return try totp(c)
        case "23": return try password(c, act: act)
        case "25": return try textSecret(c, act: act)
        default: return "该工具尚未接入"
        }
    }

    // MARK: - 日期小工具

    static func df() -> DateFormatter {
        let f = DateFormatter()
        f.dateFormat = "yyyy-MM-dd"
        f.locale = Locale(identifier: "en_US_POSIX")
        f.timeZone = TimeZone.current
        f.isLenient = false
        return f
    }

    static func parseDate(_ s: String) throws -> Date {
        if let d = df().date(from: s.trimmingCharacters(in: .whitespaces)) { return d }
        throw ToolError("日期格式如 2026-12-08")
    }

    static func weekdayName(_ d: Date) -> String {
        let names = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]
        var cal = Calendar.current
        cal.timeZone = TimeZone.current
        let w = cal.component(.weekday, from: d)
        return names[(w - 1 + 7) % 7]
    }

    static func midnight(_ d: Date) -> Date {
        var cal = Calendar.current
        cal.timeZone = TimeZone.current
        return cal.startOfDay(for: d)
    }

    // MARK: - 1 睡眠

    static func sleepTool(_ c: Ctx) throws -> String {
        let w = c.s(0)
        let parts = w.split(separator: ":")
        guard parts.count >= 2, let h = Int(parts[0]), let m = Int(parts[1]) else {
            throw ToolError("时间格式如 07:00")
        }
        let wake = h * 60 + m
        var sb = "按 90 分钟一个睡眠周期、预留 15 分钟入睡：\n"
        for cyc in stride(from: 6, through: 3, by: -1) {
            let t = wake - (cyc * 90 + 15)
            let rest = cyc * 90 % 60
            sb += "\(cyc) 个周期（\(cyc * 90 / 60)h\(rest == 0 ? "" : "\(rest)m")）→ \(Fmt.hm(t)) 入睡\n"
        }
        var cal = Calendar.current
        cal.timeZone = TimeZone.current
        let now = Date()
        let nowMin = cal.component(.hour, from: now) * 60 + cal.component(.minute, from: now)
        sb += "现在（\(Fmt.hm(nowMin))）入睡，建议起床：\n"
        for cyc in 3...6 {
            sb += "\(Fmt.hm(nowMin + cyc * 90 + 15))（\(cyc) 周期）\n"
        }
        return sb.trimmingCharacters(in: .newlines)
    }

    // MARK: - 2 日期

    static func dateCalc(_ c: Ctx) throws -> String {
        let start = try parseDate(c.s(0))
        let add = toInt(c.d(1))
        let cal = Calendar.current
        let plusDate = cal.date(byAdding: .day, value: add, to: start) ?? start
        var sb = "\(c.s(0)) 加 \(add) 天 = \(df().string(from: plusDate))（\(weekdayName(plusDate))）\n"
        if !c.s(2).isEmpty {
            let end = try parseDate(c.s(2))
            let diff = Int64((end.timeIntervalSince(start) / 86400).rounded(.towardZero))
            sb += "与 \(c.s(2)) 相差 \(diff) 天\(diff < 0 ? "（过去）" : "（未来）")\n"
        }
        let dayOfYear = cal.ordinality(of: .day, in: .year, for: start) ?? 1
        sb += "当年第 \(dayOfYear) 天"
        let ms = start.timeIntervalSinceNow
        let days = Int64((ms / 86400).rounded(.towardZero))
        sb += "距今天 \(abs(days)) \(days >= 0 ? "天后" : "天前")"
        return sb
    }

    // MARK: - 3 生日

    static func birthday(_ c: Ctx) throws -> String {
        let b = try parseDate(c.s(0))
        var cal = Calendar.current
        cal.timeZone = TimeZone.current
        let now = Date()
        var age = cal.component(.year, from: now) - cal.component(.year, from: b)
        var thisYear = cal.date(bySetting: .year, value: cal.component(.year, from: now), of: b) ?? b
        // 若今年生日已过，周岁减一、下次生日推到明年
        if midnight(thisYear) < midnight(now) {
            age -= 1
            thisYear = cal.date(byAdding: .year, value: 1, to: thisYear) ?? thisYear
        }
        let days = Int64(((midnight(thisYear).timeIntervalSince1970 - midnight(now).timeIntervalSince1970) / 86400).rounded())
        var sb = "出生日期：\(c.s(0))（\(weekdayName(b))）\n"
        sb += "周岁：\(max(0, age)) 岁\n"
        sb += "已出生：\(Int64(((midnight(now).timeIntervalSince1970 - midnight(b).timeIntervalSince1970) / 86400).rounded())) 天\n"
        if days == 0 {
            sb += "今天就是生日，生日快乐！\n"
        } else {
            sb += "下一个生日：\(df().string(from: thisYear))（\(weekdayName(thisYear))）\n"
            sb += "还有 \(days) 天\n"
        }
        sb += "星座：\(zodiac(b))\n"
        sb += "生肖：\(shengxiao(cal.component(.year, from: b)))"
        return sb
    }

    static func zodiac(_ b: Date) -> String {
        var cal = Calendar.current
        cal.timeZone = TimeZone.current
        let m = cal.component(.month, from: b)
        let d = cal.component(.day, from: b)
        let cut = [20, 19, 21, 20, 21, 22, 23, 23, 23, 24, 23, 22]
        let z = ["摩羯", "水瓶", "双鱼", "白羊", "金牛", "双子", "巨蟹", "狮子", "处女", "天秤", "天蝎", "射手", "摩羯"]
        return z[m - 1 + (d >= cut[m - 1] ? 1 : 0)]
    }

    static func shengxiao(_ y: Int) -> String {
        let a = ["鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪"]
        return a[(((y - 4) % 12) + 12) % 12]
    }

    // MARK: - 4 单位

    static func units(_ c: Ctx) throws -> String {
        let cat = c.ci(0)
        let v = c.d(0)
        var sb = ""
        switch cat {
        case 0:
            sb = "米 \(Fmt.num(v))　毫米 \(Fmt.num(v * 1000))　厘米 \(Fmt.num(v * 100))　千米 \(Fmt.num(v / 1000))"
                + "　英寸 \(Fmt.num(v / 0.0254))　英尺 \(Fmt.num(v / 0.3048))　英里 \(Fmt.num(v / 1609.344))"
        case 1:
            sb = "平方米 \(Fmt.num(v))　平方厘米 \(Fmt.num(v * 10000))　平方千米 \(Fmt.num(v / 1e6))"
                + "　亩 \(Fmt.num(v / 666.6667))　公顷 \(Fmt.num(v / 10000))　平方英尺 \(Fmt.num(v / 0.092903))"
        case 2:
            sb = "升 \(Fmt.num(v))　毫升 \(Fmt.num(v * 1000))　立方米 \(Fmt.num(v / 1000))"
                + "　加仑(美) \(Fmt.num(v / 3.78541))　立方英尺 \(Fmt.num(v / 28.3168))"
        case 3:
            sb = "千克 \(Fmt.num(v))　克 \(Fmt.num(v * 1000))　吨 \(Fmt.num(v / 1000))"
                + "　斤 \(Fmt.num(v * 2))　磅 \(Fmt.num(v * 2.20462))　盎司 \(Fmt.num(v * 35.274))"
        case 4:
            sb = "摄氏度 \(Fmt.num(v))　华氏度 \(Fmt.num(v * 9 / 5 + 32))　开尔文 \(Fmt.num(v + 273.15))"
        case 5:
            sb = "字节 B \(Fmt.num(v))\nKB \(Fmt.num(v / 1024))\nMB \(Fmt.num(v / 1048576))"
                + "\nGB \(Fmt.num(v / 1073741824.0))\nTB \(Fmt.num(v / 1099511627776.0))"
        default:
            sb = "米/秒 \(Fmt.num(v))　千米/小时 \(Fmt.num(v * 3.6))　英里/小时 \(Fmt.num(v * 2.23694))　节 \(Fmt.num(v * 1.94384))"
        }
        return sb
    }

    // MARK: - 5 电阻色环

    static func ohmText(_ r: Double) -> String {
        if r >= 1e6 { return Fmt.num(r / 1e6) + " MΩ" }
        if r >= 1e3 { return Fmt.num(r / 1e3) + " kΩ" }
        return Fmt.num(r) + " Ω"
    }

    static func resistor(_ c: Ctx) throws -> String {
        let a = c.ci(0), b = c.ci(1), m = c.ci(2)
        let val = Double(a * 10 + b) * pow(10, Double(m))
        let tol = ["±5%（金）", "±10%（银）", "±1%（棕）", "±2%（红）"]
        var sb = "阻值：\(ohmText(val))\n"
        sb += "误差：\(tol[c.ci(3)])\n"
        sb += "范围：\(ohmText(val * 0.95)) ~ \(ohmText(val * 1.05))"
        return sb
    }

    // MARK: - 6 LED 限流

    static func ohm(_ c: Ctx) throws -> String {
        let vs = c.d(0), vf = c.d(1), ma = c.d(2)
        let i = ma / 1000.0
        if i <= 0 { return "电流要大于 0" }
        let r = (vs - vf) / i
        if r <= 0 { return "电源电压必须高于 LED 压降！" }
        let p = (vs - vf) * i
        let e24: [Double] = [10, 11, 12, 13, 15, 16, 18, 20, 22, 24, 27, 30, 33, 36, 39, 43, 47, 51, 56, 62, 68, 75, 82, 91]
        var best: Double = 0
        for x in e24 where x >= r { best = x; break }
        if best == 0 { best = 100 }
        var mult = pow(10, floor(log10(best)))
        while best < r {
            mult *= 10
            best = e24[0] * mult
            for x in e24 {
                best = x * mult
                if best >= r { break }
            }
            if best >= r { break }
        }
        var sb = "理论电阻：\(ohmText(r))\n"
        sb += "常用 E24 取值：\(ohmText(best))\n"
        sb += "取该值后实际电流：\(Fmt.f2((vs - vf) / best * 1000)) mA\n"
        sb += "电阻功耗：\(Fmt.f2(p)) W → 选\(p > 0.125 ? "1/4W 或更大" : "1/4W") 足够"
        return sb
    }

    // MARK: - 7 景深

    static func dof(_ c: Ctx) throws -> String {
        let f = c.d(0), N = c.d(1), dist = c.d(2) * 1000, shutter = c.d(3)
        let cc = 0.03
        let H = f * f / (N * cc) + f
        let near = dist * (H - f) / (H + dist - 2 * f)
        let far = dist < H ? dist * (H - f) / (H - dist) : Double.infinity
        var sb = "超焦距：\(Fmt.num(H / 1000)) m\n"
        sb += "景深范围：\(Fmt.num(near / 1000)) m ~ \(far.isInfinite ? "∞" : Fmt.num(far / 1000) + " m")\n"
        sb += "景深总深度：\(far.isInfinite ? "无限远" : Fmt.num((far - near) / 1000) + " m")\n\n"
        sb += "ND 减光后快门（从 \(Fmt.num(shutter)) s 起）：\n"
        let nd = ["ND2", "ND4", "ND8", "ND16", "ND64", "ND1000"]
        let stops = [1, 2, 3, 4, 6, 10]
        for i in 0..<nd.count {
            sb += "\(nd[i])（\(stops[i])档）：\(Fmt.num(shutter * pow(2, Double(stops[i])))) s\n"
        }
        return sb.trimmingCharacters(in: .newlines)
    }

    // MARK: - 8 配速

    static func pace(_ c: Ctx) throws -> String {
        let km = c.d(0)
        let t = c.s(1)
        var sec = 0
        if t.contains(":") {
            let p = t.split(separator: ":")
            guard p.count >= 2, let m = Int(p[0]), let s = Int(p[1]) else { throw ToolError("用时如 25:00") }
            sec = m * 60 + s
        } else {
            guard let v = Int(t) else { throw ToolError("用时如 25:00") }
            sec = v
        }
        if km <= 0 { return "距离要大于 0" }
        let perKm = Double(sec) / km
        var sb = "配速：\(Fmt.hm(Int(perKm))) /km\n"
        sb += "时速：\(Fmt.f2(km / (Double(sec) / 3600.0))) km/h\n"
        sb += "总时长：\(Fmt.hm(sec))\n预测：\n"
        let names = ["5 公里", "10 公里", "半马 21.1", "全马 42.2"]
        let ds: [Double] = [5, 10, 21.0975, 42.195]
        for i in 0..<ds.count {
            sb += "\(names[i])：\(Fmt.hm(Int(perKm * ds[i]))) \n"
        }
        return sb.trimmingCharacters(in: .newlines)
    }

    // MARK: - 9 BMI

    static func bmi(_ c: Ctx) throws -> String {
        let h = c.d(0) / 100
        let w = c.d(1)
        if h <= 0 || w <= 0 { throw ToolError("先填身高和体重") }
        let age = c.d(2)
        let male = c.ci(0) == 0
        let v = w / (h * h)
        var cat: String
        if v < 18.5 { cat = "偏瘦" }
        else if v < 24 { cat = "正常" }
        else if v < 28 { cat = "超重" }
        else { cat = "肥胖" }
        let bmr = male ? 10 * w + 6.25 * (h * 100) - 5 * age + 5
                       : 10 * w + 6.25 * (h * 100) - 5 * age - 161
        var sb = "BMI：\(Fmt.f2(v))（\(cat)）\n"
        sb += "理想体重：\(Fmt.num(18.5 * h * h)) ~ \(Fmt.num(24 * h * h)) kg\n\n"
        sb += "基础代谢 BMR：\(Fmt.num(bmr)) kcal/天\n"
        sb += "久坐 TDEE：\(Fmt.num(bmr * 1.2)) kcal\n"
        sb += "中等运动：\(Fmt.num(bmr * 1.55)) kcal\n"
        sb += "高强度：\(Fmt.num(bmr * 1.9)) kcal"
        return sb
    }
}
