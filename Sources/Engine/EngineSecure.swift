import Foundation

// MARK: - 16 哈希 / 21 TOTP / 23 密码 / 25 文本加密

extension Engine {

    static func hashTool(_ c: Ctx, act: Int) throws -> String {
        let alg = ["MD5", "SHA-1", "SHA-256"]
        let idx = max(0, min(2, act))
        let data = Array(c.s(0).utf8)
        let out: [UInt8]
        switch idx {
        case 0: out = Hash.md5(data)
        case 1: out = Hash.sha1(data)
        default: out = Hash.sha256(data)
        }
        let hex = Hash.hex(out)
        return "\(alg[idx])\n\(hex)\n\n\(alg[idx]) 大写\(hex.uppercased())"
    }

    // MARK: 21 TOTP

    static func base32(_ s: String) -> [UInt8] {
        let abc = Array("ABCDEFGHIJKLMNOPQRSTUVWXYZ234567")
        var bits: [Int] = []
        for ch in s {
            guard let v = abc.firstIndex(of: ch) else { return [] }
            for i in stride(from: 4, through: 0, by: -1) { bits.append((v >> i) & 1) }
        }
        var out = [UInt8](repeating: 0, count: bits.count / 8)
        for i in 0..<out.count {
            var b = 0
            for j in 0..<8 { b = (b << 1) | bits[i * 8 + j] }
            out[i] = UInt8(b)
        }
        return out
    }

    /// 指定时间点算动态码，返回（6 位码, 剩余秒数）；密钥非法返回 nil
    static func totpCode(key rawKey: String, at now: Double) -> (String, Int)? {
        let key = rawKey.replacingOccurrences(of: " ", with: "").uppercased()
        if key.isEmpty { return nil }
        let k = base32(key)
        if k.isEmpty { return nil }
        var t = UInt64(now / 30)
        var data = [UInt8](repeating: 0, count: 8)
        for i in stride(from: 7, through: 0, by: -1) {
            data[i] = UInt8(t & 0xFF)
            t >>= 8
        }
        let h = Hash.hmacSHA1(key: k, message: data)
        let off = Int(h[19] & 0x0F)
        let bin = (Int(h[off] & 0x7F) << 24) | (Int(h[off + 1]) << 16) | (Int(h[off + 2]) << 8) | Int(h[off + 3])
        let code = bin % 1_000_000
        let left = 30 - Int(now) % 30
        return (String(format: "%06d", code), left)
    }

    static func totpDigits(_ c: Ctx) throws -> (String, Int) {
        let key = c.s(0)
        if key.replacingOccurrences(of: " ", with: "").isEmpty { throw ToolError("先填 Base32 密钥") }
        guard let r = totpCode(key: key, at: Date().timeIntervalSince1970) else {
            throw ToolError("密钥含非法字符")
        }
        return r
    }

    static func totp(_ c: Ctx) throws -> String {
        let (code, left) = try totpDigits(c)
        return "\(code)剩余 \(left) 秒刷新"
    }

    // MARK: 23 密码

    static func strength(_ pw: String) -> String {
        var kinds = 0
        if Extra.matches(pw, ".*[a-z].*") { kinds += 1 }
        if Extra.matches(pw, ".*[A-Z].*") { kinds += 1 }
        if Extra.matches(pw, ".*[0-9].*") { kinds += 1 }
        if Extra.matches(pw, ".*[^a-zA-Z0-9].*") { kinds += 1 }
        let entropy = Double(pw.count) * (kinds == 0 ? 1.0 : Double(kinds) * 1.5)
        let level: String
        if entropy < 28 { level = "很弱" }
        else if entropy < 36 { level = "弱" }
        else if entropy < 60 { level = "中等" }
        else if entropy < 80 { level = "强" }
        else { level = "很强" }
        return "长度 \(pw.count)，字符种类 \(kinds)\n估算强度：\(level)（约 \(String(format: "%.0f", entropy)) bit 熵）"
    }

    static func password(_ c: Ctx, act: Int) throws -> String {
        if act == 1 {
            let pw = c.s(1)
            if pw.isEmpty { return "在“评估已有密码”里输入要评估的密码" }
            return strength(pw)
        }
        let len = max(4, min(64, toInt(c.d(0))))
        let type = c.ci(0)
        let pool: [Character]
        if type == 1 {
            pool = Array("0123456789")
        } else if type == 2 {
            pool = Array("abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789!@#$%^&*()-_=+")
        } else {
            pool = Array("abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789")
        }
        var pw = ""
        for _ in 0..<len { pw.append(pool[Int.random(in: 0..<pool.count)]) }
        return pw + "\n\n" + strength(pw)
    }

    // MARK: 25 文本加密

    static func textSecret(_ c: Ctx, act: Int) throws -> String {
        let text = c.s(0)
        let pass = c.s(1)
        if pass.isEmpty { return "口令不能为空" }
        if act == 0 {
            guard let out = Vault.encryptText(text, pass) else { return "加密失败" }
            return out
        }
        guard let out = Vault.decryptText(text, pass) else { return "解密失败：口令错或密文不完整" }
        return out
    }
}
