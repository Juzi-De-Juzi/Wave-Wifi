import Foundation

/// 图床配置（与安卓 v0.2 Beta 保持一致，不需要任何 token / 账号）
enum Config {

    /// 1) BasePic：免密钥 JSON 接口，返回 image_url
    static let hostBasePic = "https://basepic.com/api/v1/images"
    /// 2) Catbox：免密钥，返回纯文本直链
    static let hostCatbox = "https://catbox.moe/user/api.php"
    /// 3) Telegraph：免密钥，返回 /file/xxx 相对路径
    static let hostEnvs = "https://envs.sh"
    static let hostTelegraph = "https://telegra.ph/upload"

    /// 上传前把图片长边压到这个像素
    static let maxSide: Double = 1000
    /// JPEG 压缩质量
    static let jpegQuality: Double = 0.82

    /// 版本标识（界面与关于页显示）
    static let appName = "Wave-Wifi"
    static let versionLabel = "1.1 Beta 4"
    static let versionFull = "Wave-Wifi For iOS 1.1 Beta 4"
    static let versionNumber = "1.1-beta4"
    static let buildNumber = "14"
    static let homeTitle = "Wave-Wifi 工具箱"
    static let homeSubtitle = "常用的小工具，都在这里"
    static let searchHint = "搜索工具名称…"
    static let copyright = "Wave 工具箱 · 纯离线 · 首个联网版本"
    static let repoURL = "https://github.com/Juzi-De-Juzi/Wave-Wifi"
}
