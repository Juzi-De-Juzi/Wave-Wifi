import SwiftUI
// 由脚本生成：简体 → opencc s2twp 繁体，英文手写。改动请重跑生成脚本。
enum AgreementText {
    struct Block: Identifiable {
        let id = UUID()
        let title: String
        let body: String
    }

    static var title: String { L.t("用户协议", "Terms of Use") }
    static var updated: String {
        switch L.current {
        case .zh: return "生效日期：2027 年 1 月 1 日 · 适用于 Wave-Wifi iOS 1.1 Beta 4 及后续版本"
        case .hant: return "生效日期：2027 年 1 月 1 日 · 適用於 Wave-Wifi iOS 1.1 Beta 4 及後續版本"
        case .en: return "Effective 1 January 2027 · applies to Wave-Wifi for iOS 1.1 Beta 4 and later"
        }
    }

    static var blocks: [Block] {
        switch L.current {
        case .zh:
            return zh
        case .hant:
            return hant
        case .en:
            return en
        }
    }

    private static let zh: [Block] = [
        Block(title: "一、协议说明", body: "1.1 Wave-Wifi（下称“本应用”）由 Juzi-De-Juzi（下称“作者”）开发并免费提供。你下载、安装或使用本应用，即表示已阅读并同意本协议；如不同意，请停止使用并删除本应用。\n1.2 本协议适用于 iOS 版本；安卓版本另有对应协议。"),
        Block(title: "二、服务内容", body: "2.1 本应用是本地工具箱，绝大多数工具（计算、编码、文本处理等）在设备本地运行，不联网。\n2.2 需要联网的只有三处：①「二维码」里的「上传公网」，会把选中的图片或视频上传到第三方公共图床；②「二维码」里的「本机直连」，在同一 Wi-Fi 下由本应用启动一个临时 HTTP 服务，把文件发给扫码设备；③「Ping 网络检测」，向目标地址发起 TCP 连接测试。\n2.3「光遇测身高」读取你提供的外观二维码链接，在本地按公开算法换算出身高值，不上传任何数据。"),
        Block(title: "三、账号与个人信息", body: "3.1 本应用不提供账号体系，不需要登录，不收集姓名、手机号、位置、通讯录等个人信息，也不含任何统计或广告 SDK。\n3.2 你的设置（主题、语言、震动、上次输入的链接）只保存在本机。\n3.3 使用「上传公网」时，文件会发送到 BasePic、Catbox、Telegraph 等第三方图床，其留存时间与隐私策略由各站点自行决定，与作者无关。\n3.4「本机直连」的文件只在你所在的局域网内传输，不会离开你的网络。"),
        Block(title: "四、使用规范", body: "4.1 你应遵守所在地区的法律法规，以及《光·遇》等第三方服务的用户协议。\n4.2 本应用不提供任何破解、外挂、自动化脚本、代练或影响游戏公平性的功能，也请勿将本应用用于上述目的。\n4.3 不得利用本应用侵犯他人权益、传播违法内容或进行商业转售。"),
        Block(title: "五、知识产权", body: "5.1 本应用的代码、图标、配色与界面均由作者原创，按 MIT 许可证开源，许可证全文见仓库 LICENSE。\n5.2 应用内出现的第三方名称与商标（包括《光·遇》/ Sky: Children of the Light 及相关标识）归各自权利人所有。本应用与 thatgamecompany 等官方不存在隶属或合作关系。"),
        Block(title: "六、免责声明", body: "6.1 本应用按“现状”提供，作者不对其可用性、稳定性或准确性作任何明示或默示担保。\n6.2 身高结果是对官方外观二维码的本地换算，仅供参考，可能与游戏内实际观感存在偏差；据此作出的任何判断由你自行承担。\n6.3 因使用「上传公网」或其他第三方服务导致的数据留存、链接失效、内容被拦截等问题，作者不承担责任。"),
        Block(title: "七、协议变更与终止", body: "7.1 作者可能随版本更新调整本协议，更新后的协议随新版本发布，继续使用即视为接受。\n7.2 你可以随时删除本应用，以终止本协议。"),
        Block(title: "八、联系方式", body: "问题、建议或侵权投诉请提交到 GitHub 仓库的 Issues：https://github.com/Juzi-De-Juzi/Wave-Wifi"),
    ]

    private static let hant: [Block] = [
        Block(title: "一、協議說明", body: "1.1 Wave-Wifi（下稱“本應用”）由 Juzi-De-Juzi（下稱“作者”）開發並免費提供。你下載、安裝或使用本應用，即表示已閱讀並同意本協議；如不同意，請停止使用並刪除本應用。\n1.2 本協議適用於 iOS 版本；安卓版本另有對應協議。"),
        Block(title: "二、服務內容", body: "2.1 本應用是本地工具箱，絕大多數工具（計算、編碼、文字處理等）在裝置本地執行，不聯網。\n2.2 需要聯網的只有三處：①「二維碼」裡的「上傳公網」，會把選中的圖片或影片上傳到第三方公共圖床；②「二維碼」裡的「本機直連」，在同一 Wi-Fi 下由本應用啟動一個臨時 HTTP 服務，把檔案發給掃碼裝置；③「Ping 網路檢測」，向目標地址發起 TCP 連線測試。\n2.3「光遇測身高」讀取你提供的外觀二維碼連結，在本地按公開演算法換算出身高值，不上傳任何資料。"),
        Block(title: "三、賬號與個人資訊", body: "3.1 本應用不提供賬號體系，不需要登入，不收集姓名、手機號、位置、通訊錄等個人資訊，也不含任何統計或廣告 SDK。\n3.2 你的設定（主題、語言、震動、上次輸入的連結）只儲存在本機。\n3.3 使用「上傳公網」時，檔案會傳送到 BasePic、Catbox、Telegraph 等第三方圖床，其留存時間與隱私策略由各站點自行決定，與作者無關。\n3.4「本機直連」的檔案只在你所在的區域網內傳輸，不會離開你的網路。"),
        Block(title: "四、使用規範", body: "4.1 你應遵守所在地區的法律法規，以及《光·遇》等第三方服務的使用者協議。\n4.2 本應用不提供任何破解、外掛、自動化指令碼、代練或影響遊戲公平性的功能，也請勿將本應用用於上述目的。\n4.3 不得利用本應用侵犯他人權益、傳播違法內容或進行商業轉售。"),
        Block(title: "五、智慧財產權", body: "5.1 本應用的程式碼、圖示、配色與介面均由作者原創，按 MIT 許可證開源，許可證全文見倉庫 LICENSE。\n5.2 應用內出現的第三方名稱與商標（包括《光·遇》/ Sky: Children of the Light 及相關標識）歸各自權利人所有。本應用與 thatgamecompany 等官方不存在隸屬或合作關係。"),
        Block(title: "六、免責宣告", body: "6.1 本應用按“現狀”提供，作者不對其可用性、穩定性或準確性作任何明示或默示擔保。\n6.2 身高結果是對官方外觀二維碼的本地換算，僅供參考，可能與遊戲內實際觀感存在偏差；據此作出的任何判斷由你自行承擔。\n6.3 因使用「上傳公網」或其他第三方服務導致的資料留存、連結失效、內容被攔截等問題，作者不承擔責任。"),
        Block(title: "七、協議變更與終止", body: "7.1 作者可能隨版本更新調整本協議，更新後的協議隨新版本釋出，繼續使用即視為接受。\n7.2 你可以隨時刪除本應用，以終止本協議。"),
        Block(title: "八、聯絡方式", body: "問題、建議或侵權投訴請提交到 GitHub 倉庫的 Issues：https://github.com/Juzi-De-Juzi/Wave-Wifi"),
    ]

    private static let en: [Block] = [
        Block(title: "1. About this agreement", body: "1.1 Wave-Wifi (“the App”) is developed and offered for free by Juzi-De-Juzi (“the author”). By downloading, installing or using the App you confirm that you have read and accept this agreement; if you do not, please stop using it and delete it.\n1.2 This agreement covers the iOS version; the Android version has its own."),
        Block(title: "2. What the App does", body: "2.1 The App is a local toolbox: almost every tool (calculators, encoding, text utilities and so on) runs on your device and needs no network.\n2.2 Only three things go online: (a) Upload in the QR tool, which sends the picture or video you pick to a third-party public image host; (b) Local Direct in the QR tool, which starts a temporary HTTP server on your Wi-Fi so a scanning device can fetch the file; (c) Ping, which opens a TCP connection to the address you enter.\n2.3 Sky Height reads the Outfit QR link you provide and converts it locally with a public algorithm. Nothing is uploaded."),
        Block(title: "3. Accounts and personal data", body: "3.1 The App has no accounts, no sign-in, and collects no personal information such as name, phone number, location or contacts. It contains no analytics or advertising SDK.\n3.2 Your settings (theme, language, haptics, last link you typed) stay on this device only.\n3.3 With Upload, files go to third-party hosts such as BasePic, Catbox and Telegraph; retention and privacy policies there are set by those sites, not by the author.\n3.4 Files sent through Local Direct travel only inside your own local network."),
        Block(title: "4. Acceptable use", body: "4.1 You must comply with the laws of your region and with the terms of any third-party service you use, including Sky: Children of the Light.\n4.2 The App provides no cheats, mods, automation scripts, boosting or anything else that affects game fairness, and must not be used for those purposes.\n4.3 Do not use the App to infringe the rights of others, spread unlawful content or resell it commercially."),
        Block(title: "5. Intellectual property", body: "5.1 The App’s code, icons, colours and layouts are original work by the author and are released under the MIT license; the full text is in the repository LICENSE.\n5.2 Third-party names and marks shown in the App (including Sky: Children of the Light and related logos) belong to their respective owners. The App is not affiliated with or endorsed by thatgamecompany."),
        Block(title: "6. Disclaimer", body: "6.1 The App is provided “as is”, without warranties of any kind, express or implied, regarding availability, stability or accuracy.\n6.2 Height results are a local conversion of the official Outfit QR and are for reference only; they may differ from how your character looks in game, and any decision based on them is your own.\n6.3 The author is not liable for data retention, expired links or blocked content caused by Upload or any other third-party service."),
        Block(title: "7. Changes and termination", body: "7.1 The author may update this agreement together with new versions; continuing to use the App after an update means you accept it.\n7.2 You may terminate this agreement at any time by deleting the App."),
        Block(title: "8. Contact", body: "Questions, suggestions or takedown requests: open an issue at https://github.com/Juzi-De-Juzi/Wave-Wifi"),
    ]
}
