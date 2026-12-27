import Foundation
import Network

/// TCP Ping：iOS 沙箱不允许发 raw ICMP 包，这里用 TCP 三次握手耗时当作 ping 往返，
/// 端口默认 443、兜底 80，跟主流 iOS 网络工具的探测方式一致。
final class TCPPinger {

    private let queue = DispatchQueue(label: "wave.ping")

    /// 单次探测：连通返回毫秒数，失败返回 nil
    func probe(host: String, port: UInt16, timeout: TimeInterval,
               done: @escaping (Double?) -> Void) {
        var finished = false
        let lock = NSLock()

        func finish(_ v: Double?) {
            lock.lock()
            if finished { lock.unlock(); return }
            finished = true
            lock.unlock()
            DispatchQueue.main.async { done(v) }
        }

        let hostPart = NWEndpoint.Host(host)
        guard let portPart = NWEndpoint.Port(rawValue: port) else {
            finish(nil)
            return
        }

        let conn = NWConnection(host: hostPart, port: portPart, using: .tcp)
        let start = Date()

        conn.stateUpdateHandler = { state in
            switch state {
            case .ready:
                let ms = Date().timeIntervalSince(start) * 1000
                conn.cancel()
                finish(ms)
            case .failed, .waiting:
                conn.cancel()
                finish(nil)
            default:
                break
            }
        }

        conn.start(queue: queue)

        queue.asyncAfter(deadline: .now() + timeout) {
            conn.cancel()
            finish(nil)
        }
    }

    /// 连续 count 次，间隔 0.25s，全部结束后回调
    func run(host: String, port: UInt16, count: Int, timeout: TimeInterval,
             each: @escaping (Int, Double?) -> Void,
             done: @escaping () -> Void) {
        var index = 0
        func step() {
            guard index < count else { done(); return }
            let i = index
            index += 1
            probe(host: host, port: port, timeout: timeout) { ms in
                each(i, ms)
                self.queue.asyncAfter(deadline: .now() + 0.25) { step() }
            }
        }
        step()
    }
}

/// 输入清洗：允许 example.com、1.1.1.1、https://example.com/path、带端口 example.com:8443
enum PingInput {
    static func hostAndPort(_ raw: String) -> (host: String, port: UInt16?) {
        var s = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        if let r = s.range(of: "://") { s = String(s[r.upperBound...]) }
        if let cut = s.firstIndex(of: "/") { s = String(s[s.startIndex..<cut]) }
        if let at = s.firstIndex(of: "@") { s = String(s[s.index(after: at)...]) }

        if s.hasPrefix("[") {                       // [IPv6]:443
            if let close = s.firstIndex(of: "]") {
                let host = String(s[s.index(after: s.startIndex)..<close])
                let rest = String(s[s.index(after: close)...])
                if rest.hasPrefix(":"), let p = UInt16(rest.dropFirst()) { return (host, p) }
                return (host, nil)
            }
        }

        let colons = s.filter { $0 == ":" }.count
        if colons == 1, let i = s.firstIndex(of: ":") {  // IPv4/域名:端口
            let host = String(s[s.startIndex..<i])
            let p = String(s[s.index(after: i)...])
            if let port = UInt16(p) { return (host, port) }
        }
        return (s, nil)
    }
}
