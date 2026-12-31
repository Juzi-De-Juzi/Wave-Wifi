import Foundation
import Network
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

/// 本机 HTTP 文件服务：手机自己当服务器，把选中的图片/视频在同一 Wi-Fi 下直接投给扫码设备。
/// 这样完全不需要任何公网托管，也不用代理——国内直连、断网也能用（只要两台设备在同一局域网）。
final class LocalFileServer {

    static let shared = LocalFileServer()

    private let queue = DispatchQueue(label: "wave.fileserver")
    private var listener: NWListener?
    private var fileURL: URL?
    private var mime = "application/octet-stream"
    private var fileName = "file"
    private(set) var port: UInt16 = 0

    var isRunning: Bool { listener != nil }

    // MARK: - 启停

    func start(fileURL: URL, mime: String,
               completion: @escaping (Result<(ip: String, port: UInt16), Error>) -> Void) {
        stop()
        self.fileURL = fileURL
        self.mime = mime
        self.fileName = fileURL.lastPathComponent

        do {
            let params = NWParameters.tcp
            params.allowLocalEndpointReuse = true
            params.includePeerToPeer = true
            let listener = try NWListener(using: params, on: NWEndpoint.Port(rawValue: 8089)!)
            self.listener = listener

            listener.stateUpdateHandler = { [weak self] state in
                guard let self = self else { return }
                switch state {
                case .ready:
                    let p = listener.port?.rawValue ?? 8089
                    self.port = p
                    let ip = LocalFileServer.deviceIPv4() ?? "127.0.0.1"
                    DispatchQueue.main.async { completion(.success((ip, p))) }
                case .failed(let err):
                    self.listener = nil
                    DispatchQueue.main.async { completion(.failure(err)) }
                default:
                    break
                }
            }
            listener.newConnectionHandler = { [weak self] conn in
                self?.handle(conn)
            }
            listener.start(queue: queue)
        } catch {
            completion(.failure(error))
        }
    }

    func stop() {
        listener?.cancel()
        listener = nil
        port = 0
        fileURL = nil
    }

    // MARK: - 处理请求

    private func handle(_ conn: NWConnection) {
        conn.stateUpdateHandler = { state in
            if case .failed = state { conn.cancel() }
        }
        var buffer = Data()

        func readMore() {
            conn.receive(minimumIncompleteLength: 1, maximumLength: 8192) { data, _, isComplete, error in
                if let data = data { buffer.append(data) }
                if let range = buffer.range(of: Data("\r\n\r\n".utf8)) {
                    let head = String(decoding: buffer[..<range.lowerBound], as: UTF8.self)
                    self.respond(conn, head: head)
                    return
                }
                if isComplete || error != nil {
                    conn.cancel()
                    return
                }
                readMore()
            }
        }
        readMore()
        conn.start(queue: queue)
    }

    private func respond(_ conn: NWConnection, head: String) {
        guard let fileURL = fileURL,
              let fh = try? FileHandle(forReadingFrom: fileURL) else {
            sendText(conn, status: "404 Not Found", body: "not found")
            return
        }
        let total = LocalFileServer.fileSize(fileURL)
        var start: Int64 = 0
        var end: Int64 = total - 1
        var status = "200 OK"
        var extra = ""

        if let r = LocalFileServer.parseRange(head, total: total) {
            start = r.0
            end = r.1
            status = "206 Partial Content"
            extra = "Content-Range: bytes \(start)-\(end)/\(total)\r\n"
        }

        let length = max(0, end - start + 1)
        var header = "HTTP/1.1 \(status)\r\n"
        header += "Content-Type: \(mime)\r\n"
        header += "Content-Length: \(length)\r\n"
        header += "Accept-Ranges: bytes\r\n"
        header += extra
        header += "Cache-Control: no-store\r\n"
        header += "Connection: close\r\n\r\n"

        conn.send(content: Data(header.utf8), completion: .contentProcessed { _ in
            try? fh.seek(toOffset: UInt64(start))
            self.stream(conn, handle: fh, remaining: length)
        })
    }

    private func stream(_ conn: NWConnection, handle: FileHandle, remaining: Int64) {
        if remaining <= 0 {
            conn.send(content: nil, contentContext: .finalMessage, isComplete: true,
                      completion: .contentProcessed { _ in
                conn.cancel()
                try? handle.close()
            })
            return
        }
        let want = Int(min(Int64(512 * 1024), remaining))
        let chunk = (try? handle.read(upToCount: want)) ?? Data()
        if chunk.isEmpty {
            conn.cancel()
            try? handle.close()
            return
        }
        conn.send(content: chunk, completion: .contentProcessed { err in
            if err != nil {
                conn.cancel()
                try? handle.close()
                return
            }
            self.stream(conn, handle: handle, remaining: remaining - Int64(chunk.count))
        })
    }

    private func sendText(_ conn: NWConnection, status: String, body: String) {
        let data = Data(body.utf8)
        var header = "HTTP/1.1 \(status)\r\nContent-Type: text/plain; charset=utf-8\r\n"
        header += "Content-Length: \(data.count)\r\nConnection: close\r\n\r\n"
        conn.send(content: Data(header.utf8), completion: .contentProcessed { _ in
            conn.send(content: data, contentContext: .finalMessage, isComplete: true,
                      completion: .contentProcessed { _ in conn.cancel() })
        })
    }

    // MARK: - 工具

    static func fileSize(_ url: URL) -> Int64 {
        let attrs = try? FileManager.default.attributesOfItem(atPath: url.path)
        return (attrs?[.size] as? NSNumber)?.int64Value ?? 0
    }

    static func parseRange(_ head: String, total: Int64) -> (Int64, Int64)? {
        for line in head.split(separator: "\r\n") {
            let lower = line.lowercased()
            guard lower.hasPrefix("range:") else { continue }
            guard let eq = line.firstIndex(of: "=") else { return nil }
            let spec = line[line.index(after: eq)...].trimmingCharacters(in: .whitespaces)
            let parts = spec.split(separator: "-", omittingEmptySubsequences: false)
            guard parts.count == 2 else { return nil }
            let startText = String(parts[0])
            let endText = String(parts[1])
            if startText.isEmpty, let suffix = Int64(endText) {      // bytes=-500
                return (max(0, total - suffix), total - 1)
            }
            guard let s = Int64(startText) else { return nil }
            var e = total - 1
            if !endText.isEmpty, let ee = Int64(endText) { e = min(ee, total - 1) }
            guard s <= e else { return nil }
            return (max(0, s), e)
        }
        return nil
    }

    /// 取本机 Wi-Fi/IPv4 地址（en0 优先）
    static func deviceIPv4() -> String? {
        var addrs: UnsafeMutablePointer<ifaddrs>?
        guard getifaddrs(&addrs) == 0, let first = addrs else { return nil }
        defer { freeifaddrs(addrs) }
        var fallback: String?
        var node: UnsafeMutablePointer<ifaddrs>? = first
        while let cur = node {
            let flags = Int32(cur.pointee.ifa_flags)
            if let sa = cur.pointee.ifa_addr, sa.pointee.sa_family == UInt8(AF_INET) {
                let name = String(cString: cur.pointee.ifa_name)
                var host = [CChar](repeating: 0, count: Int(NI_MAXHOST))
                if getnameinfo(sa, socklen_t(sa.pointee.sa_len), &host, socklen_t(host.count),
                               nil, 0, NI_NUMERICHOST) == 0 {
                    let ip = String(cString: host)
                    if (flags & IFF_LOOPBACK) == 0, !ip.hasPrefix("127.") {
                        if name == "en0" { return ip }
                        if fallback == nil { fallback = ip }
                    }
                }
            }
            node = cur.pointee.ifa_next
        }
        return fallback
    }
}
