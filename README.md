# Wave-Wifi（Android）

Wave-Wifi 是 Wave 工具箱的**联网版**分支：内置 50 个常用的生活计算、编码与安全小工具，以及两个联网功能——**图片二维码**（选一张图片上传到公开图床，二维码编码图片直链，微信扫码直接打开图片）与 **Ping 网络检测**（输入域名/网址/IP，用 TCP 握手耗时探测连通性与延迟）。

> 当前版本：**v1.1 Beta 5（Android）**（versionCode 7，固定签名密钥）
> 包名：`com.jzh.wavewifi` · minSdk 24 · targetSdk 35
> 界面语言：简体中文 / 繁體中文（香港）/ 繁體中文（台灣）/ English / 日本語 / 한국어 / Français / Русский / Español

---

## 本版新增（v1.1 Beta 1）

- **Ping 网络检测**：端口 443/80/22/53、次数 ×2/×4/×6/×8；结果为大号平均延迟 + 每次探测竖条 + 最小/最大/丢包。安卓不允许原始 ICMP，这里测的是 TCP 三次握手耗时，全部超时会明确提示不可达。
- **深黑主题（Beta）**：外观四选一（跟随系统 / 浅色 / 深色 / 深黑），深黑 = 纯黑底 + 香槟金 #C8A96B + 暖白文字，卡片带极淡金边，图标与按钮全部换金色系。
- **工具面板重做（51 个工具全适配）**：顶部工具卡 + 字段卡 + 整宽主按钮 + 结果卡；结果图像化——TOTP 大圆环、BMI 分区量表、颜色大色块、电阻实物图、密码强度条、睡眠时间轴，其余工具按「键：值」逐行排，长文本保留等宽原文块。

## 功能一览

首版共 **50 个工具**，分三组平铺在同一张卡片墙，顶部搜索框可按名字筛选：

- **生活计算（16）** 睡眠周期、日期计算、年龄与生日、单位换算、电阻色环、欧姆定律 / LED 限流、景深 / ND、跑步配速、BMI / BMR / TDEE、工作日推算、房贷计算、折扣与满减、时区换算、罗马数字、个税计算、AA 分账
- **编码（31）** 时间戳、Cron 解析、正则测试、JSON、编解码（Base64/URL/HTML）、哈希、UUID / 测试数据、颜色工具、二维码生成、全角半角、Markdown→HTML、HTML→纯文本、CSV↔JSON、XML↔JSON、文本清理、文本统计、命名风格、去重与排序、文本对比、表格列对齐、YAML↔JSON、进制转换、位运算、子网计算、中文数字、人民币大写、文本脱敏、文本编码转换、简繁转换、身份证校验、银行卡校验
- **安全（3）** TOTP 验证码、密码生成 / 强度、文本加密分享

### 图片二维码（联网）

在「二维码生成」页点「图片转二维码（联网）」：

1. 从相册选一张图片；
2. 压缩到长边 ≤1000、JPEG 82%，后台线程上传到免密钥公共图床（依次尝试 BasePic → Catbox → Telegraph，任一成功即用）；
3. 取图片 raw 链接，把链接编码成 720×720 二维码；
4. 微信或任意扫码器扫这个二维码，直接打开图片，不再受二维码容量和扫码器只显示文本的限制。

> 其余工具（计算、编码、加密、哈希等）全部在本机完成，不联网。

---

## 权限说明

| 权限 | 用在哪 |
| --- | --- |
| `INTERNET` | 图片二维码上传图床 |
| `VIBRATE` | 按键反馈 |

除图片二维码上传外，应用不要求注册账号，不做后台埋点。

---

## 构建

不需要 Gradle，工具链三件：`aapt2`、`javac`、`d8`（Android SDK build-tools 34 + platform android-35 + JDK 17）。

```bash
export SDK=/path/to/android-sdk
export BT=$SDK/build-tools/34.0.0
export JAR=$SDK/platforms/android-35/android.jar
bash build.sh
```

`build.sh` 七步：`aapt2 compile` → `aapt2 link`（生成 `R.java`）→ `javac`（classpath 含 `libs/zxing-core-3.5.3.jar`）→ `d8 --min-api 24` → 合并 `classes.dex` → `zipalign -p 4` → `apksigner` 签名，产物为 `Wave-Wifi-0.1-beta.apk`。

签名：脚本默认使用仓库不包含的调试密钥。自行构建时请生成自己的密钥，并把 `*.keystore` 排除在版本控制外。

---

## 目录结构

```
.
├── build.sh
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/jzh/wavewifi/   # 页面、工具引擎、加密、语言、多语言查表
│   └── res/
│       ├── layout/              # 页面布局
│       ├── drawable/            # 自绘线性图标 + 卡片 / 波纹
│       ├── mipmap-*/            # 启动图标
│       ├── values*/             # 9 套文案
│       └── anim/                # 转场动画
└── libs/zxing-core-3.5.3.jar    # 本地二维码编码 / 识别
```

### 联网相关类

- `Config.java`：图床端点、压缩参数集中配置；`ImgUploader.java`：多图床自动降级上传。
- `ImgUploader.java`：GitHub Contents API 上传，返回 raw 链接。

---

## 已知限制

- v0.2 起不再需要任何 token 或账号：上传走免密钥公共图床链，装好就能用；图片会公开在公网，别用它传私人照片。
- 本版只在静态层面校验过（清单、资源、dex、签名），没有真机 / 模拟器自动化测试。
- 剩余一百多个工具（文档解析、图片处理、文件管理、设备传感器、趣味工具等）沿用主工程，后续版本再迁入。
- iOS 端本版未做，仅预留 `ios` 分支。

---

## 隐私

除图片二维码主动上传图床外，所有计算都在本机完成；不要求登录、不上传其他数据。

## 许可证

代码与自绘图标以 [MIT](LICENSE) 发布。内置的 ZXing core 为 Apache-2.0，见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 更新日志

见 [CHANGELOG.md](CHANGELOG.md)。
