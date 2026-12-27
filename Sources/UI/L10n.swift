import Foundation

/// 极简本地化：调用处直接写「中文 / English」，繁体由生成的对照表给出。
/// 语言选项存在 UserDefaults("wave.lang")，根视图监听它并整体重建。
enum L {
    enum Lang { case zh, en, hant }

    static var langCode: String {
        UserDefaults.standard.string(forKey: "wave.lang") ?? "system"
    }

    static var current: Lang {
        switch langCode {
        case "zh": return .zh
        case "en": return .en
        case "hant": return .hant
        default:
            let p = (Locale.preferredLanguages.first ?? "en").lowercased()
            if p.hasPrefix("zh") {
                return (p.contains("hant") || p.contains("tw") || p.contains("hk") || p.contains("mo"))
                    ? .hant : .zh
            }
            return .en
        }
    }

    /// 界面文案
    static func t(_ zh: String, _ en: String) -> String {
        switch current {
        case .zh: return zh
        case .en: return en
        case .hant: return HantTable.map[zh] ?? zh
        }
    }

    /// 数据文案（工具名、说明、字段名、按钮名、占位符）
    static func d(_ zh: String) -> String {
        switch current {
        case .zh: return zh
        case .en: return DataEN.map[zh] ?? zh
        case .hant: return HantTable.map[zh] ?? zh
        }
    }
}

/// 语言选项（与离线版同一个存在 wave.lang 里）
enum AppLanguage: String, CaseIterable, Identifiable {
    case system, zh, en, hant

    var id: String { rawValue }

    var title: String {
        switch self {
        case .system: return L.t("跟随系统", "System")
        case .zh: return "简体中文"
        case .en: return "English"
        case .hant: return "繁體中文"
        }
    }
}
