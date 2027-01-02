# Wave-Wifi（iOS）

> **这个 App 也有安卓版。** 安卓版在同一仓库的 [`android` 分支](https://github.com/Juzi-De-Juzi/Wave-Wifi/tree/android)，界面按安卓原生重写、工具清单与本版基本一致，安装包见 [Android Release](https://github.com/Juzi-De-Juzi/Wave-Wifi/releases?q=android)。

Wave-Wifi 是 Wave 工具箱的独立分支：52 个工具里 51 个完全离线；置顶的「二维码」默认用「本机直连」（手机自己发文件，不上传、不用代理），只有主动选「上传公网」或使用「Ping」时才走网络。界面直接复用离线版 Wave iOS 2.2-beta 的 UI 代码：渐变光晕背景、玻璃卡片、系统 TabView（工具箱 / 关于 / 内测），iOS 26+ 自动套 Liquid Glass。

- 版本：**Wave-Wifi For iOS 1.1 Beta 4**（`CFBundleShortVersionString 1.1`，build 14）
- 最低系统：iOS 16.0
- 语言：简体中文 / English / 繁體中文
- 主题：跟随系统 / 浅色 / 深色 / 深黑（Beta）
- 包名：`com.jzh.wavewifi`（本应用自己的标识，与 Wave 的 `com.jzh.wave` 不同，可与 Wave 同时安装）

## 功能

| 分组 | 工具 |
| --- | --- |
| 生活 | 睡眠周期、日期计算、生日/星座/生肖、单位换算、电阻色环、LED 限流电阻、景深与 ND、配速、BMI、工作日、房贷、折扣、时区、罗马数字、个税、AA 分账 |
| 编码 | **二维码（文字 / 图片 / 视频，置顶）**、时间戳、Cron、正则、JSON、编解码、哈希、测试数据、颜色、全角半角、Markdown→HTML、HTML→文本、CSV↔JSON、XML↔JSON、YAML↔JSON、二进制/八进制/十六进制、位运算、子网、中文数字、人民币大写、编码转换、简繁转换、Luhn |
| 安全 | **Ping 网络检测（联网）**、TOTP、密码生成、文本加密分享、身份证 |
| 游戏 | **光遇测身高**（粘贴外观二维码链接或直接选二维码截图，本地算出身高与体型值） |

### 二维码相关

- **图片转二维码**：把压缩后的图片上传到公共图床（BasePic → Catbox → Telegraph 依次降级），成功后生成二维码并提示命中的图床名；微信扫码即可看图。全程不需要 token。
- **二维码**（置顶，三种输入合一）：文字 / 图片 / 视频。图片与视频有两出口：
  - **本机直连**（推荐，国内零障碍）：App 用 Network.framework 起本机 HTTP 服务（支持 Range/206），把文件直接发给扫码设备，二维码为 `http://手机IP:8089/f`，同一 Wi-Fi 下微信扫码即可播放/看图；不上传、不经过第三方、不需要代理，服务期间保持屏幕常亮。
  - **上传公网**（异地分享用）：图片走 BasePic → Catbox，视频走 envs.sh → Catbox → Litterbox；境外托管在部分网络会被 WAF 拦（403），失败时提示改用本机直连。
  - **已有直链直接编码**：粘贴自己的国内服务器 / 阿里云 OSS / 腾讯云 COS / NAS 直链即可，完全离线。

### 光遇测身高

- 输入游戏内「外观二维码」：设置 →「更多」→ 线下活动外观二维码（国际服：设置 → 账号 → 账号信息 → 造型 QR code），截图后用「选二维码截图」识别，或扫码得到 `https://sky.thatg.co/o=…` 链接直接粘贴。
- 本地换算，不上传、不登录、不需要密钥：当前身高 = `7.6 − 8.3·S − 3·H`，可塑区间为 `7.6 − 8.3·S ± 6`（数字越小角色越高）。
- 官方二维码的数据里混有二进制片段，解析时按 ASCII 片段抓 `height` / `scale`，严格 UTF-8 解码会失败，这里走的是宽松解码。
- 「好友码」（如 `KFC0-VIVO-50TT`）需要第三方检查员账号加你为好友才能读到数据，依赖付费密钥与服务器，App 端无法实现，因此本工具只做官方外观二维码。

### 内测

底部第三页「内测」：输入内测码（当前内置 `GUNMU6767`）后解锁内部工具列表，这一版里面只有占位页「滚木 67」。内测码只在本机校验，不上传。

### 启动协议

首次安装后打开、以及每次更新完成后第一次打开，会全屏弹出用户协议：「已阅读并同意」记在本机（版本号 + build），同版本内不再提示；「不同意并退出」直接退出应用，下次打开重新弹出。记录只存本机 UserDefaults，不上传。

### 关于

「关于」页含主题 / 震动 / 语言偏好、**用户协议**（简繁英三语整页，八节）与「鸣谢与许可」，底部显示版本号。

## 自建 IPA（未签名）

```bash
xcodegen generate
xcodebuild -project WaveWifi.xcodeproj -target WaveWifi -configuration Release \
  -sdk iphoneos CODE_SIGNING_ALLOWED=NO SYMROOT="$PWD/build" build
mkdir -p Payload && cp -R build/Release-iphoneos/WaveWifi.app Payload/
zip -qry Wave-Wifi-iOS-1.1-beta4.ipa Payload
```

也可以往仓库 `ios` 分支推代码，GitHub Actions（`.github/workflows/ios.yml`）会自动出无签名 IPA 并发到 `ios-v1.1-beta4` Release。

未签名 IPA 需自签后安装（Sideloadly / AltStore / eSign 等）。
