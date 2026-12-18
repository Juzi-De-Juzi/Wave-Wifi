# Wave-Wifi 更新日志（Android）

## v0.1 Beta · versionCode 1

### 新增
- 从 Wave 主工程独立出新分支，包名 `com.jzh.wavewifi`，应用名 Wave-Wifi。
- 首版内置 50 个离线常用工具：生活计算 16、编码 31、安全 3。
- **图片二维码（联网）**：选图压缩后上传独立公开图床仓库 `Wave-Wifi-img`，二维码编码图片 raw 链接，微信扫码直接打开图片。
- 接入 GitHub Contents API 上传器（`ImgUploader`）与集中配置（`Config`）。
- 申请 `INTERNET` 权限；移除主应用遗留的录音、定位、活动识别、使用统计、存储管理等敏感权限。

### 说明
- 其余计算、编码、加密、哈希工具均在本机完成，不联网。
- 图床 token 内置在 `Config.java`，公开分发前建议确认最小权限与仓库隔离。
- 剩余一百多个工具、iOS 端后续版本迁入。
- 本版仅完成静态构建与签名校验，未做真机 / 模拟器自动化测试。
