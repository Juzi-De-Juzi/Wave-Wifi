import Foundation

/// 数字与格式化的公共实现，逐条对照 ToolActivity 里的 num() / f2() / hm() / money()。
enum Fmt {

    /// 整数不带小数点，否则最多 4 位小数并去掉尾随 0
    static func num(_ v: Double) -> String {
        if v.isNaN { return "NaN" }
        if v.isInfinite { return v > 0 ? "∞" : "-∞" }
        if abs(v - v.rounded()) < 0.0001 { return String(Int64(v.rounded())) }
        var s = String(format: "%.4f", v)
        while s.hasSuffix("0") { s.removeLast() }
        if s.hasSuffix(".") { s.removeLast() }
        return s
    }

    /// 两位小数
    static func f2(_ v: Double) -> String {
        guard v.isFinite else { return "—" }
        return String(format: "%.2f", v)
    }

    /// 金额：千分位 + 两位小数（与 Java 的 "%,.2f" 完全一致）
    static func money(_ v: Double) -> String {
        guard v.isFinite else { return "—" }
        let neg = v < 0
        let s = String(format: "%.2f", abs(v))
        let parts = s.components(separatedBy: ".")
        var head = parts[0]
        var grouped = ""
        while head.count > 3 {
            let cut = head.index(head.endIndex, offsetBy: -3)
            grouped = "," + String(head[cut...]) + grouped
            head = String(head[..<cut])
        }
        grouped = head + grouped
        return (neg ? "-" : "") + grouped + "." + parts[1]
    }

    /// 分钟数转 HH:mm（自动按 24 小时折回）
    static func hm(_ total: Int) -> String {
        let t = ((total % 1440) + 1440) % 1440
        return String(format: "%02d:%02d", t / 60, t % 60)
    }

    static func pad2(_ v: Int) -> String {
        String(format: "%02d", v)
    }
}
