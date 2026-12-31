# Wave-Wifi（iOS）

Wave-Wifi 是 Wave 工具箱的独立分支：52 个工具里 49 个完全离线，只有「图片转二维码」「视频转二维码」「Ping」三个功能需要联网。界面直接复用离线版 Wave iOS 2.2-beta 的 UI 代码：渐变光晕背景、玻璃卡片、系统 TabView（工具箱 / 关于 / 内测），iOS 26+ 自动套 Liquid Glass。

- 版本：**Wave-Wifi For iOS 1.1 Beta 2**（`CFBundleShortVersionString 1.1`，build 11）
- 最低系统：iOS 16.0
- 语言：简体中文 / English / 繁體中文
- 主题：跟随系统 / 浅色 / 深色 / 深黑（Beta）
- 包名：`com.jzh.wavewifi`（本应用自己的标识，与 Wave 的 `com.jzh.wave` 不同，可与 Wave 同时安装）

## 功能

| 分组 | 工具 |
| --- | --- |
| 生活 | 睡眠周期、日期计算、生日/星座/生肖、单位换算、电阻色环、LED 限流电阻、景深与 ND、配速、BMI、工作日、房贷、折扣、时区、罗马数字、个税、AA 分账 |
| 编码 | 二维码生成、**视频转二维码（联网）**、时间戳、Cron、正则、JSON、编解码、哈希、测试数据、颜色、全角半角、Markdown→HTML、HTML→文本、CSV↔JSON、XML↔JSON、YAML↔JSON、二进制/八进制/十六进制、位运算、子网、中文数字、人民币大写、编码转换、简繁转换、Luhn |
| 安全 | **Ping 网络检测（联网）**、TOTP、密码生成、文本加密分享、身份证 |

### 二维码相关

- **图片转二维码**：把压缩后的图片上传到公共图床（BasePic → Catbox → Telegraph 依次降级），成功后生成二维码并提示命中的图床名；微信扫码即可看图。全程不需要 token。
- **视频转二维码**：从相册选一段视频 → 默认压成 720p mp4（H.264）→ 上传免密钥公共文件托管（envs.sh → Catbox → Litterbox 依次降级）→ 把 https 直链编成二维码。二维码存不下视频字节，只能存链接，所以链接是公开的、可能按托管策略过期。

### 内测

底部第三页「内测」：输入内测码（当前内置 `GUNMU6767`）后解锁内部工具列表，这一版里面只有占位页「滚木 67」。内测码只在本机校验，不上传。

## 自建 IPA（未签名）

```bash
xcodegen generate
xcodebuild -project WaveWifi.xcodeproj -target WaveWifi -configuration Release \
  -sdk iphoneos CODE_SIGNING_ALLOWED=NO SYMROOT="$PWD/build" build
mkdir -p Payload && cp -R build/Release-iphoneos/WaveWifi.app Payload/
zip -qry Wave-Wifi-iOS-1.1-beta2.ipa Payload
```

也可以往仓库 `ios` 分支推代码，GitHub Actions（`.github/workflows/ios.yml`）会自动出无签名 IPA 并发到 `ios-v1.1-beta2` Release。

未签名 IPA 需自签后安装（Sideloadly / AltStore / eSign 等）。
