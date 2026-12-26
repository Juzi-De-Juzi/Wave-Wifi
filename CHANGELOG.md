# 更新日志

## Wave-Wifi For iOS v0.1 beta2（2026-12-26）

界面与 Wave 工具箱（Android）完全对齐，包名确认为 `com.jzh.wavewifi`（独立应用，不沿用 Wave 的 `com.jzh.wave`）。

- 首页重做：顶部「设置图标 + 右对齐标题 + 圆角头像」、副标题、42 高搜索框，下面按分类的三列卡片墙（卡片圆角 22、52 圆形浅蓝底图标、13 号两行标题、每行三等分）
- 分类小标题改为「小字 + 数量 + 右侧细分隔线」，与 Android 首页一致
- 色板整套换成 Wave 的 `colors.xml` / `values-night` 双套值：浅色 `#F6F7FB` 底、白卡、`#14367C` 主色；深色 `#101216` 底、`#1A1D23` 卡、`#5C86DC` 主色，跟随系统外观（去掉强制深色）
- 卡片按压反馈改为 0.96 缩放 + 110ms 回弹 + 轻触震动，同 Android `pressFeedback`
- 工具页、二维码页、关于页统一成「返回 + 19 号加粗标题」的自定义头部，输入框 / 选项胶囊 / 主按钮圆角与 Android 一致

## Wave-Wifi For iOS v0.1 beta1（2026-12-26）

首个 iOS 版本。

- 移植 Android 版 v0.2 Beta 的 50 个工具，逻辑逐条对照重写，51–95 号工具与 Java 实现做过逐字差分校验
- 纯 Swift 实现 MD5 / SHA-1 / SHA-256 / HMAC / PBKDF2 / AES-256-CBC，密文格式与 Android 完全一致（`GMU1:` 前缀可互解）
- 图片转二维码（联网）沿用免 token 公共图床链：BasePic → Catbox → Telegraph，失败自动降级并给出原因
- 深色界面、分组 + 搜索、复制结果、TOTP 每秒刷新
- 支持 iOS 16.0 及以上，仅竖屏
