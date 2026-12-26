import Foundation

/// AES-256（纯 Swift 实现），用于「文本加密分享」。
/// 密文格式与安卓版完全一致：GMU1:base64(salt16 + iv16 + AES/CBC/PKCS5 密文)
/// 密钥派生：PBKDF2-HMAC-SHA256，10000 轮，256 bit。
enum Vault {

    static let PREFIX = "GMU1:"
    static let ITER = 10000

    // MARK: - AES-256

    struct AES256 {
        private var roundKeys: [UInt8] = []   // 15 * 16 = 240

        static let sbox: [UInt8] = {
            var exp = [UInt8](repeating: 0, count: 256)
            var log = [UInt8](repeating: 0, count: 256)
            var x: UInt8 = 1
            for i in 0..<255 {
                exp[i] = x
                log[Int(x)] = UInt8(i)
                // x *= 3 in GF(2^8)
                let hi = x & 0x80
                x = x << 1
                if hi != 0 { x ^= 0x1B }
                x ^= exp[i]
            }
            var box = [UInt8](repeating: 0, count: 256)
            for a in 0..<256 {
                let inv: UInt8 = a == 0 ? 0 : exp[(255 - Int(log[a])) % 255]
                let r1: UInt8 = (inv << 1) | (inv >> 7)
                let r2: UInt8 = (inv << 2) | (inv >> 6)
                let r3: UInt8 = (inv << 3) | (inv >> 5)
                let r4: UInt8 = (inv << 4) | (inv >> 4)
                box[a] = inv ^ r1 ^ r2 ^ r3 ^ r4 ^ 0x63
            }
            return box
        }()

        static let invSbox: [UInt8] = {
            var box = [UInt8](repeating: 0, count: 256)
            for i in 0..<256 { box[Int(sbox[i])] = UInt8(i) }
            return box
        }()

        init(key: [UInt8]) {
            precondition(key.count == 32, "AES-256 需要 32 字节密钥")
            var w = key
            let rcon: [UInt8] = [0x01, 0x02, 0x04, 0x08, 0x10, 0x20, 0x40]
            var i = 8
            while i < 60 {
                var temp = Array(w[(i - 1) * 4..<i * 4])
                if i % 8 == 0 {
                    temp = [temp[1], temp[2], temp[3], temp[0]]
                    for j in 0..<4 { temp[j] = AES256.sbox[Int(temp[j])] }
                    temp[0] ^= rcon[i / 8 - 1]
                } else if i % 8 == 4 {
                    for j in 0..<4 { temp[j] = AES256.sbox[Int(temp[j])] }
                }
                for j in 0..<4 {
                    w.append(w[(i - 8) * 4 + j] ^ temp[j])
                }
                i += 1
            }
            roundKeys = w
        }

        private static func xtime(_ x: UInt8) -> UInt8 {
            (x << 1) ^ ((x & 0x80) != 0 ? 0x1B : 0)
        }

        private static func mul(_ a: UInt8, _ b: UInt8) -> UInt8 {
            var res: UInt8 = 0
            var x = a
            var y = b
            for _ in 0..<8 {
                if y & 1 != 0 { res ^= x }
                let hi = x & 0x80
                x = x << 1
                if hi != 0 { x ^= 0x1B }
                y >>= 1
            }
            return res
        }

        private func addRoundKey(_ s: inout [UInt8], _ round: Int) {
            for i in 0..<16 { s[i] ^= roundKeys[round * 16 + i] }
        }

        func encrypt(_ block: [UInt8]) -> [UInt8] {
            var s = block
            addRoundKey(&s, 0)
            for round in 1...14 {
                for i in 0..<16 { s[i] = AES256.sbox[Int(s[i])] }
                // ShiftRows（列主序：s[r + 4c]）
                var t = [UInt8](repeating: 0, count: 16)
                for r in 1..<4 {
                    for c in 0..<4 {
                        t[r + 4 * c] = s[r + 4 * ((c + r) % 4)]
                    }
                }
                for r in 0..<16 where r % 4 != 0 { s[r] = t[r] }
                // 第 0 行不动
                if round != 14 {
                    for c in 0..<4 {
                        let a0 = s[4 * c], a1 = s[4 * c + 1], a2 = s[4 * c + 2], a3 = s[4 * c + 3]
                        s[4 * c] = AES256.xtime(a0) ^ AES256.xtime(a1) ^ a1 ^ a2 ^ a3
                        s[4 * c + 1] = a0 ^ AES256.xtime(a1) ^ AES256.xtime(a2) ^ a2 ^ a3
                        s[4 * c + 2] = a0 ^ a1 ^ AES256.xtime(a2) ^ AES256.xtime(a3) ^ a3
                        s[4 * c + 3] = AES256.xtime(a0) ^ a0 ^ a1 ^ a2 ^ AES256.xtime(a3)
                    }
                }
                addRoundKey(&s, round)
            }
            return s
        }

        func decrypt(_ block: [UInt8]) -> [UInt8] {
            var s = block
            addRoundKey(&s, 14)
            for round in stride(from: 13, through: 0, by: -1) {
                // InvShiftRows
                var t = [UInt8](repeating: 0, count: 16)
                for r in 1..<4 {
                    for c in 0..<4 {
                        t[r + 4 * c] = s[r + 4 * ((c - r + 4) % 4)]
                    }
                }
                for r in 0..<16 where r % 4 != 0 { s[r] = t[r] }
                for i in 0..<16 { s[i] = AES256.invSbox[Int(s[i])] }
                addRoundKey(&s, round)
                if round != 0 {
                    for c in 0..<4 {
                        let a0 = s[4 * c], a1 = s[4 * c + 1], a2 = s[4 * c + 2], a3 = s[4 * c + 3]
                        s[4 * c] = AES256.mul(a0, 14) ^ AES256.mul(a1, 11) ^ AES256.mul(a2, 13) ^ AES256.mul(a3, 9)
                        s[4 * c + 1] = AES256.mul(a0, 9) ^ AES256.mul(a1, 14) ^ AES256.mul(a2, 11) ^ AES256.mul(a3, 13)
                        s[4 * c + 2] = AES256.mul(a0, 13) ^ AES256.mul(a1, 9) ^ AES256.mul(a2, 14) ^ AES256.mul(a3, 11)
                        s[4 * c + 3] = AES256.mul(a0, 11) ^ AES256.mul(a1, 13) ^ AES256.mul(a2, 9) ^ AES256.mul(a3, 14)
                    }
                }
            }
            return s
        }
    }

    // MARK: - CBC

    static func cbcEncrypt(_ data: [UInt8], key: [UInt8], iv: [UInt8]) -> [UInt8] {
        let aes = AES256(key: key)
        var pad = 16 - data.count % 16
        if pad == 0 { pad = 16 }
        var buf = data
        buf.append(contentsOf: [UInt8](repeating: UInt8(pad), count: pad))
        var prev = iv
        var out: [UInt8] = []
        var offset = 0
        while offset < buf.count {
            var block = Array(buf[offset..<(offset + 16)])
            for i in 0..<16 { block[i] ^= prev[i] }
            let enc = aes.encrypt(block)
            out.append(contentsOf: enc)
            prev = enc
            offset += 16
        }
        return out
    }

    static func cbcDecrypt(_ data: [UInt8], key: [UInt8], iv: [UInt8]) -> [UInt8]? {
        if data.isEmpty || data.count % 16 != 0 { return nil }
        let aes = AES256(key: key)
        var prev = iv
        var out: [UInt8] = []
        var offset = 0
        while offset < data.count {
            let block = Array(data[offset..<(offset + 16)])
            var dec = aes.decrypt(block)
            for i in 0..<16 { dec[i] ^= prev[i] }
            out.append(contentsOf: dec)
            prev = block
            offset += 16
        }
        guard let pad = out.last, pad >= 1, pad <= 16 else { return nil }
        return Array(out.dropLast(Int(pad)))
    }

    // MARK: - 对外接口

    static func randomBytes(_ n: Int) -> [UInt8] {
        var rng = SystemRandomNumberGenerator()
        return (0..<n).map { _ in UInt8.random(in: 0...255, using: &rng) }
    }

    static func encryptText(_ text: String, _ pass: String) -> String? {
        let salt = randomBytes(16)
        let iv = randomBytes(16)
        let key = Hash.pbkdf2SHA256(password: Array(pass.utf8), salt: salt, iterations: ITER, keyLen: 32)
        let ct = cbcEncrypt(Array(text.utf8), key: key, iv: iv)
        return PREFIX + Data(salt + iv + ct).base64EncodedString()
    }

    static func decryptText(_ data: String, _ pass: String) -> String? {
        let d = data.trimmingCharacters(in: .whitespacesAndNewlines)
        guard d.hasPrefix(PREFIX) else { return nil }
        guard let raw = Data(base64Encoded: String(d.dropFirst(PREFIX.count)), options: .ignoreUnknownCharacters) else {
            return nil
        }
        let all = [UInt8](raw)
        if all.count < 33 { return nil }
        let salt = Array(all[0..<16])
        let iv = Array(all[16..<32])
        let ct = Array(all[32...])
        let key = Hash.pbkdf2SHA256(password: Array(pass.utf8), salt: salt, iterations: ITER, keyLen: 32)
        guard let plain = cbcDecrypt(ct, key: key, iv: iv) else { return nil }
        return String(decoding: plain, as: UTF8.self)
    }
}
