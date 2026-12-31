import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

/// 视频上传：贴二维码用的直链必须能被微信扫码直接播放，
/// 所以走「免 token 公共文件托管」，拿到 https 直链再编码成二维码。
///
/// 依次尝试：envs.sh → Catbox → Litterbox（catbox 的临时站）。
/// 都是境外站，国内网络能不能连上取决于运营商/是否走代理；
/// 全部失败时把每个站点失败原因原样拼出来，不假装成功。
enum VideoUploader {

    struct Result {
        let url: String
        let host: String
    }

    struct Failure: Error {
        let msg: String
    }

    /// 单站超时：视频文件大，给足时间
    static let timeout: TimeInterval = 180

    static func mime(_ ext: String) -> String {
        switch ext.lowercased() {
        case "mp4": return "video/mp4"
        case "mov": return "video/quicktime"
        case "m4v": return "video/x-m4v"
        default: return "application/octet-stream"
        }
    }

    // MARK: - multipart 组装（写成临时文件，避免把几百 MB 塞进内存）

    private static func buildBody(fileURL: URL, field: String, name: String, mime: String,
                                  extras: [(String, String)]) throws -> (URL, String) {
        let boundary = "----WaveVideo" + String(UInt64(Date().timeIntervalSince1970 * 1000), radix: 16)
        let outURL = FileManager.default.temporaryDirectory
            .appendingPathComponent("wave-body-\(UUID().uuidString).bin")
        FileManager.default.createFile(atPath: outURL.path, contents: nil)

        guard let out = try? FileHandle(forWritingTo: outURL) else {
            throw Failure(msg: "无法创建临时文件")
        }
        defer { try? out.close() }

        var head = ""
        for kv in extras {
            head += "--\(boundary)\r\n"
            head += "Content-Disposition: form-data; name=\"\(kv.0)\"\r\n\r\n"
            head += "\(kv.1)\r\n"
        }
        head += "--\(boundary)\r\n"
        head += "Content-Disposition: form-data; name=\"\(field)\"; filename=\"\(name)\"\r\n"
        head += "Content-Type: \(mime)\r\n\r\n"
        try out.write(contentsOf: Data(head.utf8))

        let input = try FileHandle(forReadingFrom: fileURL)
        while true {
            let chunk = try input.read(upToCount: 1 << 20) ?? Data()
            if chunk.isEmpty { break }
            try out.write(contentsOf: chunk)
        }
        try? input.close()

        try out.write(contentsOf: Data("\r\n--\(boundary)--\r\n".utf8))
        return (outURL, boundary)
    }

    // MARK: - 单站上传

    private static func uploadOne(endpoint: String, extras: [(String, String)], field: String,
                                  fileURL: URL, name: String, ext: String,
                                  onProgress: @escaping (Double) -> Void) async throws -> String {
        guard let url = URL(string: endpoint) else { throw Failure(msg: "地址无效") }
        let (bodyURL, boundary) = try buildBody(fileURL: fileURL, field: field, name: name,
                                               mime: mime(ext), extras: extras)
        defer { try? FileManager.default.removeItem(at: bodyURL) }

        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.timeoutInterval = timeout
        req.setValue("multipart/form-data; boundary=\(boundary)", forHTTPHeaderField: "Content-Type")
        req.setValue("Wave-Wifi/1.1 (iOS)", forHTTPHeaderField: "User-Agent")
        req.setValue("*/*", forHTTPHeaderField: "Accept")

        let text: String = try await withCheckedThrowingContinuation { (cont: CheckedContinuation<String, Error>) in
            let task = URLSession.shared.uploadTask(with: req, fromFile: bodyURL) { data, resp, err in
                if let err = err {
                    cont.resume(throwing: Failure(msg: short(err)))
                    return
                }
                let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
                let body = String(decoding: data ?? Data(), as: UTF8.self)
                if code < 200 || code >= 300 {
                    cont.resume(throwing: Failure(msg: "HTTP \(code) " + oneLine(body)))
                    return
                }
                cont.resume(returning: body)
            }
            // 进度：URLSessionTask.progress 会随上传推进
            let timer = DispatchSource.makeTimerSource(queue: .main)
            timer.schedule(deadline: .now() + 0.3, repeating: .milliseconds(300))
            timer.setEventHandler {
                let p = task.progress.fractionCompleted
                if p > 0 { onProgress(min(p, 0.99)) }
            }
            timer.resume()
            task.resume()
            // 任务结束后由 completion 停掉定时器
            DispatchQueue.global().async {
                while task.state == .running { Thread.sleep(forTimeInterval: 0.3) }
                timer.cancel()
                DispatchQueue.main.async { onProgress(1) }
            }
        }

        guard let link = firstURL(text) else {
            throw Failure(msg: oneLine(text.isEmpty ? "返回为空" : text))
        }
        return link
    }

    // MARK: - 对外

    /// 上传本地视频文件，返回可扫码播放的直链
    static func upload(fileURL: URL, onProgress: @escaping (Double) -> Void,
                       onStage: @escaping (String) -> Void) async throws -> Result {
        let ext = fileURL.pathExtension.isEmpty ? "mp4" : fileURL.pathExtension
        let name = "wave_\(Int(Date().timeIntervalSince1970)).\(ext)"
        var errors: [String] = []

        // 1) envs.sh（0x0.st 分支站，直链 + inline，微信能直接播）
        do {
            onStage("envs.sh")
            let link = try await uploadOne(endpoint: "https://envs.sh", extras: [],
                                           field: "file", fileURL: fileURL, name: name, ext: ext,
                                           onProgress: onProgress)
            return Result(url: link, host: "envs.sh")
        } catch {
            errors.append("envs.sh: " + short(error))
        }

        // 2) Catbox
        do {
            onStage("Catbox")
            let link = try await uploadOne(endpoint: Config.hostCatbox,
                                           extras: [("reqtype", "fileupload")],
                                           field: "fileToUpload", fileURL: fileURL, name: name, ext: ext,
                                           onProgress: onProgress)
            return Result(url: link, host: "Catbox")
        } catch {
            errors.append("Catbox: " + short(error))
        }

        // 3) Litterbox（Catbox 的临时站，最长 72 小时）
        do {
            onStage("Litterbox")
            let link = try await uploadOne(endpoint: "https://litterbox.catbox.moe/resources/internals/api.php",
                                           extras: [("reqtype", "fileupload"), ("time", "72h")],
                                           field: "fileToUpload", fileURL: fileURL, name: name, ext: ext,
                                           onProgress: onProgress)
            return Result(url: link, host: "Litterbox")
        } catch {
            errors.append("Litterbox: " + short(error))
        }

        throw Failure(msg: errors.joined(separator: "；"))
    }

    // MARK: - 文本处理

    static func firstURL(_ text: String) -> String? {
        guard let re = try? NSRegularExpression(pattern: "https?://[^\\s\"'<>\\\\]+") else { return nil }
        let ns = text as NSString
        for m in re.matches(in: text, options: [], range: NSRange(location: 0, length: ns.length)) {
            let u = ns.substring(with: m.range)
            if u.contains(".") { return u }
        }
        return nil
    }

    static func oneLine(_ s: String) -> String {
        var t = s.replacingOccurrences(of: "\n", with: " ")
            .replacingOccurrences(of: "\r", with: " ")
            .trimmingCharacters(in: .whitespaces)
        if t.count > 50 { t = String(t.prefix(50)) }
        return t
    }

    static func short(_ e: Error) -> String {
        if let f = e as? Failure { return oneLine(f.msg) }
        let ns = e as NSError
        return oneLine(ns.localizedDescription.isEmpty ? ns.domain : ns.localizedDescription)
    }
}
