# 更新日志

## Wave-Wifi For iOS v0.1 beta1（2026-12-26）

首个 iOS 版本。

- 移植 Android 版 v0.2 Beta 的 50 个工具，逻辑逐条对照重写，51–95 号工具与 Java 实现做过逐字差分校验
- 纯 Swift 实现 MD5 / SHA-1 / SHA-256 / HMAC / PBKDF2 / AES-256-CBC，密文格式与 Android 完全一致（`GMU1:` 前缀可互解）
- 图片转二维码（联网）沿用免 token 公共图床链：BasePic → Catbox → Telegraph，失败自动降级并给出原因
- 深色界面、分组 + 搜索、复制结果、TOTP 每秒刷新
- 支持 iOS 16.0 及以上，仅竖屏
