import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

/// 免 token 图床上传（与安卓 ImgUploader.java 同一套策略）：
/// 依次尝试 BasePic → Catbox → Telegraph，第一个拿到直链就返回；
/// 全部失败时把每个站点失败原因汇总抛出。
enum ImgUploader {

    struct UploadResult {
        let url: String
        let host: String
    }

    struct UploadError: Error {
        let msg: String
    }

    static let connectTimeout: TimeInterval = 15
    static let readTimeout: TimeInterval = 30

    static func mimeOf(_ ext: String) -> String {
        switch ext.lowercased() {
        case "png": return "image/png"
        case "gif": return "image/gif"
        case "webp": return "image/webp"
        default: return "image/jpeg"
        }
    }

    static func buildMulti(field: String, fileName: String, mime: String, data: Data,
                           extras: [(String, String)]?) -> (Data, String) {
        let boundary = "----WaveBoundary" + String(UInt64(Date().timeIntervalSince1970 * 1000), radix: 16)
            + String(Int.random(in: 1000...9999))
        var body = Data()
        if let extras = extras {
            for kv in extras {
                body.append("--\(boundary)\r\n".data(using: .utf8)!)
                body.append("Content-Disposition: form-data; name=\"\(kv.0)\"\r\n\r\n".data(using: .utf8)!)
                body.append("\(kv.1)\r\n".data(using: .utf8)!)
            }
        }
        body.append("--\(boundary)\r\n".data(using: .utf8)!)
        body.append("Content-Disposition: form-data; name=\"\(field)\"; filename=\"\(fileName)\"\r\n".data(using: .utf8)!)
        body.append("Content-Type: \(mime)\r\n\r\n".data(using: .utf8)!)
        body.append(data)
        body.append("\r\n--\(boundary)--\r\n".data(using: .utf8)!)
        return (body, boundary)
    }

    static func post(_ endpoint: String, body: Data, boundary: String, accept: String) async throws -> String {
        guard let url = URL(string: endpoint) else { throw UploadError(msg: "地址无效") }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.timeoutInterval = readTimeout
        req.setValue("multipart/form-data; boundary=\(boundary)", forHTTPHeaderField: "Content-Type")
        req.setValue(accept, forHTTPHeaderField: "Accept")
        req.setValue("Wave-Wifi/0.1 (iOS)", forHTTPHeaderField: "User-Agent")
        req.httpBody = body

        let (respData, resp) = try await send(req)
        let code = resp?.statusCode ?? 0
        let text = String(decoding: respData, as: UTF8.self)
        if code < 200 || code >= 300 {
            var tip = text.replacingOccurrences(of: "\n", with: " ").trimmingCharacters(in: .whitespaces)
            if tip.count > 40 { tip = String(tip.prefix(40)) }
            throw UploadError(msg: "HTTP \(code)" + (tip.isEmpty ? "" : " " + tip))
        }
        return text
    }


    /// 兼容各平台的异步 POST（Linux 上没有 URLSession.data(for:)）
    static func send(_ req: URLRequest) async throws -> (Data, HTTPURLResponse?) {
        let session = URLSession.shared
        return try await withCheckedThrowingContinuation { cont in
            session.dataTask(with: req) { data, resp, err in
                if let err = err {
                    cont.resume(throwing: err)
                    return
                }
                cont.resume(returning: (data ?? Data(), resp as? HTTPURLResponse))
            }.resume()
        }
    }

    static func jsonField(_ resp: String, _ key: String) -> String? {
        if resp.isEmpty { return nil }
        if let v = try? Json.parse(resp) {
            var node = v
            if case .arr(let list) = v, let first = list.first { node = first }
            if case .obj(let pairs) = node, let hit = pairs.first(where: { $0.0 == key }) {
                return hit.1.text
            }
        }
        let pattern = "\"" + NSRegularExpression.escapedPattern(for: key) + "\"\\s*:\\s*\"([^\"]+)\""
        if let re = try? NSRegularExpression(pattern: pattern) {
            let ns = resp as NSString
            if let m = re.firstMatch(in: resp, options: [], range: NSRange(location: 0, length: ns.length)),
               m.numberOfRanges > 1 {
                return ns.substring(with: m.range(at: 1))
            }
        }
        return nil
    }

    static func firstURL(_ resp: String) -> String? {
        guard let re = try? NSRegularExpression(pattern: "https?://[^\\s\"'<>\\\\]+") else { return nil }
        let ns = resp as NSString
        for m in re.matches(in: resp, options: [], range: NSRange(location: 0, length: ns.length)) {
            let u = ns.substring(with: m.range)
            if u.contains(".") { return u }
        }
        return nil
    }

    static func telegraphFile(_ resp: String) -> String? {
        guard let re = try? NSRegularExpression(pattern: "/file/[A-Za-z0-9_.\\-]+\\.(jpg|jpeg|png|gif|webp)",
                                                options: [.caseInsensitive]) else { return nil }
        let ns = resp as NSString
        if let m = re.firstMatch(in: resp, options: [], range: NSRange(location: 0, length: ns.length)) {
            return ns.substring(with: m.range)
        }
        return nil
    }

    /// 上传压缩后的 JPEG 数据，返回直链；全部图床失败时抛异常。
    static func upload(data: Data, ext: String) async throws -> UploadResult {
        let mime = mimeOf(ext)
        let name = "wave_\(Int(Date().timeIntervalSince1970 * 1000)).\(ext)"
        var errors: [String] = []

        // 1) BasePic
        do {
            let (body, boundary) = buildMulti(field: "image", fileName: name, mime: mime, data: data, extras: nil)
            let resp = try await post(Config.hostBasePic, body: body, boundary: boundary, accept: "application/json")
            var url = jsonField(resp, "image_url")
            if url == nil || url!.isEmpty { url = firstURL(resp) }
            if let u = url, !u.isEmpty { return UploadResult(url: u, host: "BasePic") }
            throw UploadError(msg: "返回内容里没有图片链接")
        } catch {
            errors.append("BasePic: " + short(error))
        }

        // 2) Catbox
        do {
            let (body, boundary) = buildMulti(field: "fileToUpload", fileName: name, mime: mime, data: data,
                                              extras: [("reqtype", "fileupload")])
            let resp = try await post(Config.hostCatbox, body: body, boundary: boundary, accept: "text/plain")
            if let u = firstURL(resp), !u.isEmpty { return UploadResult(url: u, host: "Catbox") }
            throw UploadError(msg: "返回内容里没有图片链接")
        } catch {
            errors.append("Catbox: " + short(error))
        }

        // 3) Telegraph
        do {
            let (body, boundary) = buildMulti(field: "file", fileName: name, mime: mime, data: data, extras: nil)
            let resp = try await post(Config.hostTelegraph, body: body, boundary: boundary, accept: "application/json")
            var src = jsonField(resp, "src")
            if src == nil { src = telegraphFile(resp) }
            if let s = src, !s.isEmpty {
                if s.hasPrefix("http") { return UploadResult(url: s, host: "Telegraph") }
                let path = s.hasPrefix("/") ? s : "/" + s
                return UploadResult(url: "https://telegra.ph" + path, host: "Telegraph")
            }
            throw UploadError(msg: "返回内容里没有图片链接")
        } catch {
            errors.append("Telegraph: " + short(error))
        }

        throw UploadError(msg: errors.joined(separator: "；"))
    }

    static func short(_ e: Error) -> String {
        var msg: String
        if let u = e as? UploadError {
            msg = u.msg
        } else {
            let ns = e as NSError
            msg = ns.localizedDescription
            if msg.isEmpty { msg = ns.domain }
        }
        msg = msg.replacingOccurrences(of: "\n", with: " ").replacingOccurrences(of: "\r", with: " ")
            .trimmingCharacters(in: .whitespaces)
        if msg.count > 60 { msg = String(msg.prefix(60)) }
        return msg
    }
}
