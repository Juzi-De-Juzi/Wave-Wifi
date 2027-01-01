import Foundation

/// 表单字段类型（对照 Tools.java 的 TEXT / MULTI / NUM / CHOICE）
enum FieldType: Int {
    case text = 0
    case multi = 1
    case num = 2
    case choice = 3
}

struct ToolField {
    let label: String
    let hint: String
    let def: String
    let type: FieldType
    let opts: [String]

    init(_ label: String, _ hint: String, _ type: FieldType, _ opts: [String] = [], _ def: String = "") {
        self.label = label
        self.hint = hint
        self.type = type
        self.opts = opts
        self.def = def
    }
}

struct ToolDef: Identifiable {
    let id: String
    let title: String
    let desc: String
    let group: String
    let icon: String
    let fields: [ToolField]
    let actions: [String]

    var actionList: [String] { actions.isEmpty ? ["计算"] : actions }
    var needsCustomScreen: Bool { id == "19" || id == "100" || id == "200" }

    var inputCount: Int { fields.filter { $0.type != .choice }.count }
    var choiceCount: Int { fields.filter { $0.type == .choice }.count }
}

/// 50 个离线工具的注册表，字段顺序与安卓版完全一致
enum Tools {

    static let groups = ["生活", "编码", "安全", "游戏"]

    static func t(_ l: String, _ h: String, _ d: String = "") -> ToolField { ToolField(l, h, .text, [], d) }
    static func m(_ l: String, _ h: String, _ d: String = "") -> ToolField { ToolField(l, h, .multi, [], d) }
    static func n(_ l: String, _ h: String, _ d: String = "") -> ToolField { ToolField(l, h, .num, [], d) }
    static func c(_ l: String, _ o: [String]) -> ToolField { ToolField(l, "", .choice, o, o[0]) }

    static let all: [ToolDef] = [
        // ---------- 置顶：唯一联网工具 ----------
        ToolDef(id: "19", title: "二维码", desc: "文字 / 图片 / 视频 都能转二维码", group: "编码", icon: "qrcode",
                fields: [m("内容", "文本或网址", "")], actions: ["生成"]),

        ToolDef(id: "100", title: "Ping 网络检测", desc: "检测域名/IP 的连通性与延迟", group: "安全", icon: "dot.radiowaves.left.and.right",
                fields: [t("主机", "如 example.com 或 1.1.1.1", "")], actions: []),

        // ---------- 游戏 ----------
        ToolDef(id: "200", title: "光遇测身高", desc: "粘贴外观二维码，算出身高与体型值", group: "游戏", icon: "figure.stand",
                fields: [t("外观二维码链接", "https://sky.thatg.co/o=…", "")], actions: ["解析"]),

        // ---------- 生活 ----------
        ToolDef(id: "1", title: "睡眠周期", desc: "按 90 分钟周期算最佳入睡/起床时间", group: "生活", icon: "moon.zzz.fill",
                fields: [t("起床时间", "07:00", "07:00")], actions: []),
        ToolDef(id: "2", title: "日期计算", desc: "日期间隔、推算某天", group: "生活", icon: "calendar",
                fields: [t("起始日期", "2026-12-08", "2026-12-08"), n("加/减天数", "可为负", "30"),
                         t("结束日期", "对比用，可留空", "")], actions: []),
        ToolDef(id: "3", title: "年龄与生日", desc: "周岁、下次生日倒计时", group: "生活", icon: "birthday.cake.fill",
                fields: [t("生日", "2008-05-20", "2008-05-20")], actions: []),
        ToolDef(id: "4", title: "单位换算", desc: "长度/面积/体积/重量/温度/数据/速度", group: "生活", icon: "arrow.left.arrow.right",
                fields: [c("类别", ["长度", "面积", "体积", "重量", "温度", "数据", "速度"]), n("数值", "输入数值", "1")], actions: []),
        ToolDef(id: "5", title: "电阻色环", desc: "四色环电阻阻值计算", group: "生活", icon: "bolt.circle.fill",
                fields: [c("第1环(十位)", ["黑", "棕", "红", "橙", "黄", "绿", "蓝", "紫", "灰", "白"]),
                         c("第2环(个位)", ["黑", "棕", "红", "橙", "黄", "绿", "蓝", "紫", "灰", "白"]),
                         c("第3环(倍率)", ["黑", "棕", "红", "橙", "黄", "绿", "蓝", "紫", "灰", "白"]),
                         c("第4环(误差)", ["金 5%", "银 10%", "棕 1%", "红 2%"])], actions: []),
        ToolDef(id: "6", title: "欧姆定律 / LED限流", desc: "算限流电阻、功率", group: "生活", icon: "bolt.fill",
                fields: [n("电源电压 V", "如 9", "9"), n("LED 压降 V", "红2.0 蓝3.2", "2.1"), n("目标电流 mA", "常用 20", "20")], actions: []),
        ToolDef(id: "7", title: "景深 / ND 计算", desc: "超焦距、景深范围、ND 减光档", group: "生活", icon: "camera.aperture",
                fields: [n("焦距 mm", "如 50", "50"), n("光圈 f/", "如 1.8", "1.8"),
                         n("对焦距离 m", "如 3", "3"), n("当前快门 秒", "如 1", "1")], actions: []),
        ToolDef(id: "8", title: "跑步配速", desc: "配速、时速、完赛预测", group: "生活", icon: "figure.run",
                fields: [n("距离 km", "如 5", "5"), t("用时", "分:秒 如 25:00", "25:00")], actions: []),
        ToolDef(id: "9", title: "BMI / BMR / TDEE", desc: "体重评估与每日消耗", group: "生活", icon: "heart.text.square.fill",
                fields: [n("身高 cm", "如 170", "170"), n("体重 kg", "如 60", "60"),
                         n("年龄", "如 15", "15"), c("性别", ["男", "女"])], actions: []),
        ToolDef(id: "63", title: "工作日推算", desc: "跳过周末，算第 N 个工作日", group: "生活", icon: "briefcase.fill",
                fields: [t("起始日期", "2026-12-09", "2026-12-09"), n("加几个工作日", "可为负", "5")], actions: ["推算"]),
        ToolDef(id: "64", title: "房贷计算", desc: "等额本息 / 等额本金", group: "生活", icon: "house.fill",
                fields: [n("贷款金额 万", "如 100", "100"), n("年利率 %", "如 3.5", "3.5"),
                         n("年限", "如 30", "30"), c("方式", ["等额本息", "等额本金"])], actions: ["计算"]),
        ToolDef(id: "65", title: "折扣与满减", desc: "到手价、每件均价", group: "生活", icon: "tag.fill",
                fields: [n("原价", "如 299", "299"), n("折扣 折", "8.5 表示 8.5 折", "8.5"), n("满减金额", "没有填 0", "0")], actions: ["计算"]),
        ToolDef(id: "67", title: "时区换算", desc: "多时区时间对照", group: "生活", icon: "globe.asia.australia.fill",
                fields: [t("时间", "2026-12-09 12:00", "2026-12-09 12:00"),
                         c("原时区", ["UTC+8", "UTC+9", "UTC+0", "UTC+1", "UTC+4", "UTC-5", "UTC-8", "UTC+10"]),
                         c("目标时区", ["UTC+8", "UTC+9", "UTC+0", "UTC+1", "UTC+4", "UTC-5", "UTC-8", "UTC+10"])], actions: ["换算"]),
        ToolDef(id: "68", title: "罗马数字", desc: "数字与罗马数字互转", group: "生活", icon: "textformat",
                fields: [t("数字或罗马", "如 2026 或 MMXXVI", "2026")], actions: ["转罗马", "转数字"]),
        ToolDef(id: "93", title: "个税计算", desc: "月度工资个税与税后收入", group: "生活", icon: "yensign.circle.fill",
                fields: [n("月收入 元", "如 15000", ""), n("五险一金 元", "没有填 0", "0")], actions: []),
        ToolDef(id: "95", title: "AA 分账", desc: "含小费人均分摊", group: "生活", icon: "person.2.fill",
                fields: [n("总额 元", "如 328", ""), n("人数", "如 4", ""), n("小费 %", "没有填 0", "0")], actions: []),

        // ---------- 编码 ----------
        ToolDef(id: "11", title: "时间戳转换", desc: "秒/毫秒、时间戳与日期互转", group: "编码", icon: "clock.fill",
                fields: [t("时间戳或日期", "1699999999 或 2026-12-08 12:00:00", "")], actions: []),
        ToolDef(id: "12", title: "Cron 解析", desc: "把表达式翻译成人话", group: "编码", icon: "calendar.badge.clock",
                fields: [t("Cron 表达式", "*/5 * * * *", "*/5 * * * *")], actions: ["解析", "下次 5 次"]),
        ToolDef(id: "13", title: "正则测试", desc: "查找匹配、分组、替换预览", group: "编码", icon: "magnifyingglass",
                fields: [t("正则", "如 \\d{3,4}", "(\\d{3,4})"), m("待测文本", "粘贴文本", "")], actions: ["测试匹配", "全部匹配"]),
        ToolDef(id: "14", title: "JSON 工具", desc: "格式化、压缩、校验", group: "编码", icon: "curlybraces",
                fields: [m("JSON 文本", "粘贴 JSON", "")], actions: ["格式化", "压缩", "校验"]),
        ToolDef(id: "15", title: "编解码", desc: "Base64 / URL / HTML", group: "编码", icon: "arrow.up.arrow.down.circle.fill",
                fields: [m("文本", "输入要处理的文本", "")],
                actions: ["Base64编码", "Base64解码", "URL编码", "URL解码", "HTML转义", "HTML反转义"]),
        ToolDef(id: "16", title: "哈希扩展", desc: "MD5 / SHA1 / SHA256", group: "编码", icon: "number",
                fields: [m("文本", "输入文本", "")], actions: ["MD5", "SHA1", "SHA256"]),
        ToolDef(id: "17", title: "UUID / 测试数据", desc: "批量造测试数据", group: "编码", icon: "wand.and.stars",
                fields: [n("生成数量", "1-100", "5")], actions: ["UUID", "手机号", "邮箱", "昵称"]),
        ToolDef(id: "18", title: "颜色工具", desc: "HEX/RGB 互转、配色变体", group: "编码", icon: "paintpalette.fill",
                fields: [t("HEX 颜色", "#14367C", "#14367C")], actions: ["转RGB", "反色", "互补色", "变亮", "变暗"]),
        ToolDef(id: "51", title: "全角半角", desc: "全角/半角标点数字互转", group: "编码", icon: "character",
                fields: [m("文本", "粘贴要转换的文本", "")], actions: ["转半角", "转全角"]),
        ToolDef(id: "52", title: "Markdown 转 HTML", desc: "标题、列表、代码块本地渲染", group: "编码", icon: "doc.richtext",
                fields: [m("文本", "粘贴 Markdown", "")], actions: ["转 HTML"]),
        ToolDef(id: "53", title: "HTML 转纯文本", desc: "去标签、保留段落与链接", group: "编码", icon: "doc.plaintext",
                fields: [m("文本", "粘贴 HTML", "")], actions: ["转文本"]),
        ToolDef(id: "54", title: "CSV 与 JSON", desc: "表格与结构化数据互转", group: "编码", icon: "tablecells",
                fields: [m("数据", "粘贴 CSV 或 JSON", ""), c("首行是表头", ["是", "否"])], actions: ["CSV→JSON", "JSON→CSV"]),
        ToolDef(id: "55", title: "XML 与 JSON", desc: "简易结构映射，双向转换", group: "编码", icon: "chevron.left.forwardslash.chevron.right",
                fields: [m("数据", "粘贴 XML 或 JSON", "")], actions: ["XML→JSON", "JSON→XML"]),
        ToolDef(id: "57", title: "文本清理", desc: "去空行、行尾空格、统一换行", group: "编码", icon: "sparkles",
                fields: [m("文本", "粘贴要清理的文本", "")], actions: ["清理"]),
        ToolDef(id: "58", title: "文本统计", desc: "字数、字符、行数、阅读时长", group: "编码", icon: "text.alignleft",
                fields: [m("文本", "粘贴文本", "")], actions: ["统计"]),
        ToolDef(id: "59", title: "命名风格", desc: "camel / snake / kebab 互转", group: "编码", icon: "textformat.abc",
                fields: [t("文本", "如 user_name", "user_name"),
                         c("目标风格", ["camelCase", "snake_case", "kebab-case", "Title Case"])], actions: ["转换"]),
        ToolDef(id: "60", title: "去重与排序", desc: "按行去重、排序、打乱", group: "编码", icon: "line.3.horizontal.decrease",
                fields: [m("文本", "每行一条", "")], actions: ["去重", "排序", "打乱"]),
        ToolDef(id: "61", title: "文本对比", desc: "两段文本逐行差异", group: "编码", icon: "rectangle.split.2x1",
                fields: [m("文本 A", "原文", ""), m("文本 B", "对比文本", "")], actions: ["对比"]),
        ToolDef(id: "62", title: "表格列对齐", desc: "CSV/TSV 按列等宽补齐", group: "编码", icon: "rectangle.grid.1x2",
                fields: [m("数据", "粘贴 CSV 或 TSV", "")], actions: ["对齐"]),
        ToolDef(id: "75", title: "YAML 与 JSON", desc: "常用子集，双向转换", group: "编码", icon: "list.bullet.indent",
                fields: [m("数据", "粘贴 YAML 或 JSON", "")], actions: ["YAML→JSON", "JSON→YAML"]),
        ToolDef(id: "81", title: "进制转换", desc: "2/8/10/16/36 进制互转", group: "编码", icon: "number.square.fill",
                fields: [t("数字", "如 FF 或 255", ""),
                         c("原进制", ["2 进制", "8 进制", "10 进制", "16 进制", "36 进制"]),
                         c("目标进制", ["2 进制", "8 进制", "10 进制", "16 进制", "36 进制"])], actions: []),
        ToolDef(id: "82", title: "位运算", desc: "与或异或、左右移位", group: "编码", icon: "cpu",
                fields: [t("数字 A", "如 12", ""), t("数字 B", "如 3", ""),
                         c("运算", ["与 AND", "或 OR", "异或 XOR", "左移 <<", "右移 >>"])], actions: []),
        ToolDef(id: "83", title: "子网计算", desc: "IPv4 网段、掩码与可用主机", group: "编码", icon: "network",
                fields: [t("网段", "192.168.1.0/24", "192.168.1.0/24")], actions: []),
        ToolDef(id: "84", title: "中文数字", desc: "一亿二千三百万 转阿拉伯数字", group: "编码", icon: "character.book.closed.fill",
                fields: [t("中文数字", "如 一千零二十", "")], actions: []),
        ToolDef(id: "85", title: "人民币大写", desc: "金额转银行大写", group: "编码", icon: "yensign",
                fields: [t("金额", "如 1234.56", "")], actions: []),
        ToolDef(id: "86", title: "文本脱敏", desc: "手机号/邮箱/证件号打码", group: "编码", icon: "eye.slash.fill",
                fields: [m("文本", "粘贴含敏感信息的文本", ""), c("类型", ["手机号", "邮箱", "身份证", "银行卡"])], actions: []),
        ToolDef(id: "88", title: "文本编码转换", desc: "UTF-8/GBK/Big5 互转", group: "编码", icon: "textformat.size",
                fields: [m("文本", "粘贴文本", ""),
                         c("原编码", ["UTF-8", "GBK", "GB18030", "Big5", "ISO-8859-1"]),
                         c("目标编码", ["UTF-8", "GBK", "GB18030", "Big5", "ISO-8859-1"])], actions: []),
        ToolDef(id: "89", title: "简繁转换", desc: "常用字简繁互转", group: "编码", icon: "character.cursor.ibeam",
                fields: [m("文本", "粘贴文本", "")], actions: ["转繁体", "转简体"]),
        ToolDef(id: "91", title: "身份证校验", desc: "校验位、生日、性别与地区", group: "编码", icon: "person.text.rectangle.fill",
                fields: [t("身份证号", "18 位", "")], actions: []),
        ToolDef(id: "92", title: "银行卡校验", desc: "Luhn 校验与卡组织识别", group: "编码", icon: "creditcard.fill",
                fields: [t("卡号", "可带空格", "")], actions: []),

        // ---------- 安全 ----------
        ToolDef(id: "21", title: "TOTP 验证码", desc: "两步验证 6 位动态码", group: "安全", icon: "lock.shield.fill",
                fields: [t("Base32 密钥", "JBSWY3DPEHPK3PXP", "JBSWY3DPEHPK3PXP")], actions: []),
        ToolDef(id: "23", title: "密码生成 / 强度", desc: "随机强密码 + 强度评估", group: "安全", icon: "key.fill",
                fields: [n("长度", "4-64", "16"), c("类型", ["字母数字", "纯数字", "含符号"]), t("评估已有密码", "可留空", "")],
                actions: ["生成", "评估强度"]),
        ToolDef(id: "25", title: "文本加密分享", desc: "口令加密，复制密文", group: "安全", icon: "envelope.badge.shield.half.filled.fill",
                fields: [m("文本", "要加密/解密的内容", ""), t("口令", "自定义口令", "")], actions: ["加密", "解密"])
    ]

    static func find(_ id: String) -> ToolDef? {
        all.first { $0.id == id }
    }

    static func byGroup(_ g: String) -> [ToolDef] {
        all.filter { $0.group == g }
    }

    /// 搜索结果：标题、说明、id 参与匹配
    static func search(_ q: String) -> [ToolDef] {
        let k = q.trimmingCharacters(in: .whitespaces)
        if k.isEmpty { return all }
        return all.filter { $0.title.contains(k) || $0.desc.contains(k) || $0.id == k }
    }
}
