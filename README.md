# Wave-Wifi（iOS）

Wave-Wifi 是 Wave 工具箱的独立分支：50 个工具默认全部离线，只有「图片转二维码」这一个功能需要联网。界面直接复用离线版 Wave iOS 2.2-beta 的 UI 代码：渐变光晕背景、玻璃卡片、系统 TabView（工具箱 / 设置），iOS 26+ 自动套 Liquid Glass。

- 版本：**Wave-Wifi For iOS Beta 0.4**（`CFBundleShortVersionString 0.4`，build 4）
- 最低系统：iOS 16.0
- 语言：简体中文
- 包名：`com.jzh.wavewifi`（本应用自己的标识，与 Wave 的 `com.jzh.wave` 不同，可与 Wave 同时安装）

## 功能

| 分组 | 工具 |
| --- | --- |
| 生活 | 睡眠周期、日期计算、生日/星座/生肖、单位换算、电阻色环、LED 限流电阻、景深与 ND、配速、BMI、工作日、房贷、折扣、时区、罗马数字、个税、AA 分账 |
| 编码 | 时间戳、Cron、正则、JSON、编解码、哈希、测试数据、颜色、全角半角、Markdown→HTML、HTML→文本、CSV↔JSON、XML↔JSON、YAML↔JSON、二进制/八进制/十六进制、位运算、子网、中文数字、人民币大写、编码转换、简繁转换、Luhn |
| 安全 | TOTP、密码生成、文本加密分享、身份证 |
| 图片 | 二维码生成 / 生成并保存 / **图片转二维码（联网，免 token）** |

「图片转二维码」会把压缩后的图片上传到公共图床（BasePic → Catbox → Telegraph 依次降级），成功后生成二维码并在弹窗里提示命中的图床名；微信扫码即可看图。全程不需要任何 token 或账号。

## 自建 IPA（未签名）

```bash
xcodegen generate
xcodebuild -project WaveWifi.xcodeproj -target WaveWifi -configuration Release \
  -sdk iphoneos CODE_SIGNING_ALLOWED=NO SYMROOT="$PWD/build" build
mkdir -p Payload && cp -R build/Release-iphoneos/WaveWifi.app Payload/
zip -qry Wave-Wifi-iOS-0.1-beta1.ipa Payload
```

也可以在仓库 `ios` 分支推代码，GitHub Actions（`.github/workflows/ios.yml`）会自动出无签名 IPA 并发到 `ios-v0.1-beta1` Release。

未签名 IPA 需自签后安装（Sideloadly / AltStore / eSign 等）。
