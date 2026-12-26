import Foundation

/// 纯 Swift 的散列实现（MD5 / SHA1 / SHA256 / HMAC-SHA1 / PBKDF2-HMAC-SHA256），
/// 不依赖 CryptoKit，便于在 Linux 上做与 Java 端逐字节对照验证。
enum Hash {

    static func hex(_ bytes: [UInt8]) -> String {
        var s = ""
        for b in bytes {
            s += String(format: "%02x", b)
        }
        return s
    }

    static func md5(_ input: [UInt8]) -> [UInt8] {
        var a0: UInt32 = 0x67452301
        var b0: UInt32 = 0xefcdab89
        var c0: UInt32 = 0x98badcfe
        var d0: UInt32 = 0x10325476

        let s: [UInt32] = [7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22,
                           5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20,
                           4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23,
                           6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21]
        var K = [UInt32](repeating: 0, count: 64)
        for i in 0..<64 {
            K[i] = UInt32(truncatingIfNeeded: UInt64(abs(sin(Double(i + 1))) * 4294967296.0))
        }

        var msg = input
        let bitLen = UInt64(msg.count) * 8
        msg.append(0x80)
        while msg.count % 64 != 56 { msg.append(0) }
        for i in 0..<8 { msg.append(UInt8((bitLen >> (8 * UInt64(i))) & 0xFF)) }

        var offset = 0
        while offset < msg.count {
            var m = [UInt32](repeating: 0, count: 16)
            for j in 0..<16 {
                let base = offset + j * 4
                m[j] = UInt32(msg[base]) | (UInt32(msg[base + 1]) << 8)
                    | (UInt32(msg[base + 2]) << 16) | (UInt32(msg[base + 3]) << 24)
            }
            var A = a0, B = b0, C = c0, D = d0
            for i in 0..<64 {
                var F: UInt32 = 0
                var g = 0
                if i < 16 { F = (B & C) | (~B & D); g = i }
                else if i < 32 { F = (D & B) | (~D & C); g = (5 * i + 1) % 16 }
                else if i < 48 { F = B ^ C ^ D; g = (3 * i + 5) % 16 }
                else { F = C ^ (B | ~D); g = (7 * i) % 16 }
                F = F &+ A &+ K[i] &+ m[g]
                A = D
                D = C
                C = B
                B = B &+ ((F << s[i]) | (F >> (32 - s[i])))
            }
            a0 = a0 &+ A
            b0 = b0 &+ B
            c0 = c0 &+ C
            d0 = d0 &+ D
            offset += 64
        }

        var out: [UInt8] = []
        for v in [a0, b0, c0, d0] {
            out.append(UInt8(v & 0xFF))
            out.append(UInt8((v >> 8) & 0xFF))
            out.append(UInt8((v >> 16) & 0xFF))
            out.append(UInt8((v >> 24) & 0xFF))
        }
        return out
    }

    static func sha1(_ input: [UInt8]) -> [UInt8] {
        var h: [UInt32] = [0x67452301, 0xEFCDAB89, 0x98BADCFE, 0x10325476, 0xC3D2E1F0]
        var msg = input
        let bitLen = UInt64(msg.count) * 8
        msg.append(0x80)
        while msg.count % 64 != 56 { msg.append(0) }
        for i in stride(from: 7, through: 0, by: -1) { msg.append(UInt8((bitLen >> (8 * UInt64(i))) & 0xFF)) }

        var offset = 0
        while offset < msg.count {
            var w = [UInt32](repeating: 0, count: 80)
            for j in 0..<16 {
                let base = offset + j * 4
                w[j] = (UInt32(msg[base]) << 24) | (UInt32(msg[base + 1]) << 16)
                    | (UInt32(msg[base + 2]) << 8) | UInt32(msg[base + 3])
            }
            for j in 16..<80 {
                w[j] = rotl(w[j - 3] ^ w[j - 8] ^ w[j - 14] ^ w[j - 16], 1)
            }
            var a = h[0], b = h[1], c = h[2], d = h[3], e = h[4]
            for i in 0..<80 {
                var f: UInt32 = 0
                var k: UInt32 = 0
                if i < 20 { f = (b & c) | (~b & d); k = 0x5A827999 }
                else if i < 40 { f = b ^ c ^ d; k = 0x6ED9EBA1 }
                else if i < 60 { f = (b & c) | (b & d) | (c & d); k = 0x8F1BBCDC }
                else { f = b ^ c ^ d; k = 0xCA62C1D6 }
                let temp = rotl(a, 5) &+ f &+ e &+ k &+ w[i]
                e = d
                d = c
                c = rotl(b, 30)
                b = a
                a = temp
            }
            h[0] = h[0] &+ a
            h[1] = h[1] &+ b
            h[2] = h[2] &+ c
            h[3] = h[3] &+ d
            h[4] = h[4] &+ e
            offset += 64
        }

        var out: [UInt8] = []
        for v in h {
            out.append(UInt8((v >> 24) & 0xFF))
            out.append(UInt8((v >> 16) & 0xFF))
            out.append(UInt8((v >> 8) & 0xFF))
            out.append(UInt8(v & 0xFF))
        }
        return out
    }

    static func sha256(_ input: [UInt8]) -> [UInt8] {
        var h: [UInt32] = [0x6A09E667, 0xBB67AE85, 0x3C6EF372, 0xA54FF53A,
                           0x510E527F, 0x9B05688C, 0x1F83D9AB, 0x5BE0CD19]
        let primes: [Double] = [2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53,
                                59, 61, 67, 71, 73, 79, 83, 89, 97, 101, 103, 107, 109, 113,
                                127, 131, 137, 139, 149, 151, 157, 163, 167, 173, 179, 181,
                                191, 193, 197, 199, 211, 223, 227, 229, 233, 239, 241, 251,
                                257, 263, 269, 271, 277, 281, 283, 293, 307, 311]
        var k = [UInt32](repeating: 0, count: 64)
        for i in 0..<64 {
            let cbrt = pow(primes[i], 1.0 / 3.0)
            let frac = cbrt - cbrt.rounded(.down)
            k[i] = UInt32(truncatingIfNeeded: UInt64((frac * 4294967296.0).rounded(.down)))
        }

        var msg = input
        let bitLen = UInt64(msg.count) * 8
        msg.append(0x80)
        while msg.count % 64 != 56 { msg.append(0) }
        for i in stride(from: 7, through: 0, by: -1) { msg.append(UInt8((bitLen >> (8 * UInt64(i))) & 0xFF)) }

        var offset = 0
        while offset < msg.count {
            var w = [UInt32](repeating: 0, count: 64)
            for j in 0..<16 {
                let base = offset + j * 4
                w[j] = (UInt32(msg[base]) << 24) | (UInt32(msg[base + 1]) << 16)
                    | (UInt32(msg[base + 2]) << 8) | UInt32(msg[base + 3])
            }
            for j in 16..<64 {
                let s0 = rotr(w[j - 15], 7) ^ rotr(w[j - 15], 18) ^ (w[j - 15] >> 3)
                let s1 = rotr(w[j - 2], 17) ^ rotr(w[j - 2], 19) ^ (w[j - 2] >> 10)
                w[j] = w[j - 16] &+ s0 &+ w[j - 7] &+ s1
            }
            var a = h[0], b = h[1], c = h[2], d = h[3]
            var e = h[4], f = h[5], g = h[6], hh = h[7]
            for i in 0..<64 {
                let S1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25)
                let ch = (e & f) ^ (~e & g)
                let t1 = hh &+ S1 &+ ch &+ k[i] &+ w[i]
                let S0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22)
                let maj = (a & b) ^ (a & c) ^ (b & c)
                let t2 = S0 &+ maj
                hh = g
                g = f
                f = e
                e = d &+ t1
                d = c
                c = b
                b = a
                a = t1 &+ t2
            }
            h[0] = h[0] &+ a
            h[1] = h[1] &+ b
            h[2] = h[2] &+ c
            h[3] = h[3] &+ d
            h[4] = h[4] &+ e
            h[5] = h[5] &+ f
            h[6] = h[6] &+ g
            h[7] = h[7] &+ hh
            offset += 64
        }

        var out: [UInt8] = []
        for v in h {
            out.append(UInt8((v >> 24) & 0xFF))
            out.append(UInt8((v >> 16) & 0xFF))
            out.append(UInt8((v >> 8) & 0xFF))
            out.append(UInt8(v & 0xFF))
        }
        return out
    }

    static func rotl(_ x: UInt32, _ n: UInt32) -> UInt32 {
        n == 0 ? x : (x << n) | (x >> (32 - n))
    }

    static func rotr(_ x: UInt32, _ n: UInt32) -> UInt32 {
        n == 0 ? x : (x >> n) | (x << (32 - n))
    }

    /// HMAC-SHA1，用于 TOTP
    static func hmacSHA1(key: [UInt8], message: [UInt8]) -> [UInt8] {
        var k = key
        if k.count > 64 { k = sha1(k) }
        while k.count < 64 { k.append(0) }
        var oInner = [UInt8](repeating: 0, count: 64)
        var oOuter = [UInt8](repeating: 0, count: 64)
        for i in 0..<64 {
            oInner[i] = k[i] ^ 0x36
            oOuter[i] = k[i] ^ 0x5C
        }
        return sha1(oOuter + sha1(oInner + message))
    }

    /// PBKDF2-HMAC-SHA256（对应 Java 的 PBEKeySpec + PBKDF2WithHmacSHA256）
    static func pbkdf2SHA256(password: [UInt8], salt: [UInt8], iterations: Int, keyLen: Int) -> [UInt8] {
        var out: [UInt8] = []
        var block: UInt32 = 1
        while out.count < keyLen {
            var msg = salt
            msg.append(UInt8((block >> 24) & 0xFF))
            msg.append(UInt8((block >> 16) & 0xFF))
            msg.append(UInt8((block >> 8) & 0xFF))
            msg.append(UInt8(block & 0xFF))
            var u = hmacSHA256(key: password, message: msg)
            var t = u
            for _ in 1..<iterations {
                u = hmacSHA256(key: password, message: u)
                for i in 0..<t.count { t[i] ^= u[i] }
            }
            out.append(contentsOf: t)
            block += 1
        }
        return Array(out.prefix(keyLen))
    }

    static func hmacSHA256(key: [UInt8], message: [UInt8]) -> [UInt8] {
        var k = key
        if k.count > 64 { k = sha256(k) }
        while k.count < 64 { k.append(0) }
        var oInner = [UInt8](repeating: 0, count: 64)
        var oOuter = [UInt8](repeating: 0, count: 64)
        for i in 0..<64 {
            oInner[i] = k[i] ^ 0x36
            oOuter[i] = k[i] ^ 0x5C
        }
        return sha256(oOuter + sha256(oInner + message))
    }
}
