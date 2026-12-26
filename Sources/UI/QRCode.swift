import Photos
import Foundation
import CoreImage
import CoreImage.CIFilterBuiltins
import UIKit

enum QR {

    /// 生成二维码（带白色静区，纠错等级 H，像素放大后微信扫码更稳）
    static func makeImage(_ text: String, moduleSize: CGFloat = 8, quietModules: CGFloat = 4) -> UIImage? {
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(text.utf8)
        filter.correctionLevel = "H"
        guard let out = filter.outputImage else { return nil }

        let scaled = out.transformed(by: CGAffineTransform(scaleX: moduleSize, y: moduleSize))
        let ctx = CIContext(options: nil)
        guard let cg = ctx.createCGImage(scaled, from: scaled.extent) else { return nil }
        let core = UIImage(cgImage: cg)

        let pad = moduleSize * quietModules
        let size = CGSize(width: core.size.width + pad * 2, height: core.size.height + pad * 2)
        let fmt = UIGraphicsImageRendererFormat.default()
        fmt.scale = 1
        fmt.opaque = true
        return UIGraphicsImageRenderer(size: size, format: fmt).image { context in
            UIColor.white.setFill()
            context.fill(CGRect(origin: .zero, size: size))
            core.draw(in: CGRect(x: pad, y: pad, width: core.size.width, height: core.size.height))
        }
    }

    /// 压缩到长边 maxSide 的 JPEG，供上传用
    static func compress(_ image: UIImage, maxSide: Double, quality: Double) -> Data? {
        let size = image.size
        guard size.width > 0, size.height > 0 else { return nil }
        let scale = min(1.0, maxSide / Double(max(size.width, size.height)))
        let target = CGSize(width: Double(size.width) * scale, height: Double(size.height) * scale)
        let fmt = UIGraphicsImageRendererFormat.default()
        fmt.scale = 1
        let resized = UIGraphicsImageRenderer(size: target, format: fmt).image { _ in
            image.draw(in: CGRect(origin: .zero, size: target))
        }
        return resized.jpegData(compressionQuality: quality)
    }

    static func saveToAlbum(_ image: UIImage, completion: @escaping (Bool) -> Void) {
        PHPhotoLibrary.requestAuthorization(for: .addOnly) { status in
            guard status == .authorized || status == .limited else {
                DispatchQueue.main.async { completion(false) }
                return
            }
            PHPhotoLibrary.shared().performChanges {
                PHAssetChangeRequest.creationRequestForAsset(from: image)
            } completionHandler: { ok, _ in
                DispatchQueue.main.async { completion(ok) }
            }
        }
    }
}
