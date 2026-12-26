import Foundation

/// 独立自检：哈希 / AES / TOTP 与 JVM（javax.crypto / MessageDigest）逐字节对照
@main
struct SelfCheck {
    static func hex(_ b: [UInt8]) -> String { b.map { String(format: "%02x", $0) }.joined() }

    static func main() {
        let abc = Array("abc".utf8)
        print("MD5 " + hex(Hash.md5(abc)))
        print("SHA-1 " + hex(Hash.sha1(abc)))
        print("SHA-256 " + hex(Hash.sha256(abc)))
        let fox = Array("The quick brown fox jumps over the lazy dog".utf8)
        print("HMAC " + hex(Hash.hmacSHA1(key: Array("key".utf8), message: fox)))

        // AES-256-CBC + PKCS5，固定 salt=1..16, iv=0xA0..0xAF
        let salt: [UInt8] = (1...16).map { UInt8($0) }
        let iv: [UInt8] = (0..<16).map { UInt8(0xA0 + $0) }
        let key = Hash.pbkdf2SHA256(password: Array("1234".utf8), salt: salt, iterations: 10000, keyLen: 32)
        let ct = Vault.cbcEncrypt(Array("测试文本 hello 123".utf8), key: key, iv: iv)
        let all = salt + iv + ct
        print("GMU1:" + Data(all).base64EncodedString())

        // 解密 JVM 产出的密文
        let javaCt = "AQIDBAUGBwgJCgsMDQ4PEKChoqOkpaanqKmqq6ytrq8x6l56mGWIlfYElz2Nw4UTJ17FcXDIApt3IKkka6gnjA=="
        if let plain = Vault.decryptText("GMU1:" + javaCt, "1234") {
            print("DEC " + plain)
        } else {
            print("DEC FAIL")
        }

        // 自加自解 + 跨语言
        if let enc = Vault.encryptText("中文 ABC 1234567890!@#", "pass123") {
            print("RT " + (Vault.decryptText(enc, "pass123") ?? "FAIL"))
            FileHandle.standardError.write((enc + "\n").data(using: .utf8)!)
        }

        // TOTP 固定时间戳
        print("TOTP " + (Engine.totpCode(key: "JBSWY3DPEHPK3PXP", at: 1700000000)?.0 ?? "FAIL"))
    }
}
