package com.jzh.wavewifi;

import java.util.ArrayList;
import java.util.List;

/**
 * 工具注册表：只放元数据，计算逻辑在 ToolActivity / 各分组 Activity。
 * 50 个工具分 6 组：生活 / 编码 / 安全 / 文件图片 / 设备 / 趣味。
 */
public class Tools {

    public static final int TEXT = 0;   // 单行文本
    public static final int MULTI = 1;  // 多行文本
    public static final int NUM = 2;    // 数字
    public static final int CHOICE = 3; // 横向选择

    public static class Field {
        public String label;
        public String hint;
        public String def;
        public int type;
        public String[] opts;

        public Field(String label, String hint, int type, String[] opts, String def) {
            this.label = label;
            this.hint = hint == null ? "" : hint;
            this.type = type;
            this.opts = opts;
            this.def = def == null ? "" : def;
        }
    }

    /** 1-50 对应的线性图标 */
    public static final int[] ICONS = {
            R.drawable.ic_t1, R.drawable.ic_t2, R.drawable.ic_t3, R.drawable.ic_t4, R.drawable.ic_t5, R.drawable.ic_t6, R.drawable.ic_t7, R.drawable.ic_t8, R.drawable.ic_t9, R.drawable.ic_t10, R.drawable.ic_t11, R.drawable.ic_t12, R.drawable.ic_t13, R.drawable.ic_t14, R.drawable.ic_t15, R.drawable.ic_t16, R.drawable.ic_t17, R.drawable.ic_t18, R.drawable.ic_t19, R.drawable.ic_t20, R.drawable.ic_t21, R.drawable.ic_t22, R.drawable.ic_t23, R.drawable.ic_t24, R.drawable.ic_t25, R.drawable.ic_t26, R.drawable.ic_t27, R.drawable.ic_t28, R.drawable.ic_t29, R.drawable.ic_t30, R.drawable.ic_t31, R.drawable.ic_t32, R.drawable.ic_t33, R.drawable.ic_t34, R.drawable.ic_t35, R.drawable.ic_t36, R.drawable.ic_t37, R.drawable.ic_t38, R.drawable.ic_t39, R.drawable.ic_t40, R.drawable.ic_t41, R.drawable.ic_t42, R.drawable.ic_t43, R.drawable.ic_t44, R.drawable.ic_t45, R.drawable.ic_t46, R.drawable.ic_t47, R.drawable.ic_t48, R.drawable.ic_t49, R.drawable.ic_t50, R.drawable.ic_t51, R.drawable.ic_t52, R.drawable.ic_t53, R.drawable.ic_t54, R.drawable.ic_t55, R.drawable.ic_t56, R.drawable.ic_t57, R.drawable.ic_t58, R.drawable.ic_t59, R.drawable.ic_t60,
            R.drawable.ic_t61, R.drawable.ic_t62, R.drawable.ic_t63, R.drawable.ic_t64, R.drawable.ic_t65, R.drawable.ic_t66, R.drawable.ic_t67, R.drawable.ic_t68, R.drawable.ic_t69, R.drawable.ic_t70, R.drawable.ic_t71, R.drawable.ic_t72, R.drawable.ic_t73, R.drawable.ic_t74, R.drawable.ic_t75, R.drawable.ic_t76, R.drawable.ic_t77, R.drawable.ic_t78, R.drawable.ic_t79, R.drawable.ic_t80, R.drawable.ic_t81, R.drawable.ic_t82, R.drawable.ic_t83, R.drawable.ic_t84, R.drawable.ic_t85, R.drawable.ic_t86, R.drawable.ic_t87, R.drawable.ic_t88, R.drawable.ic_t89, R.drawable.ic_t90, R.drawable.ic_t91, R.drawable.ic_t92, R.drawable.ic_t93, R.drawable.ic_t94, R.drawable.ic_t95, R.drawable.ic_t96, R.drawable.ic_t97, R.drawable.ic_t98, R.drawable.ic_t99, R.drawable.ic_t100, R.drawable.ic_t101, R.drawable.ic_t102, R.drawable.ic_t103, R.drawable.ic_t104, R.drawable.ic_t105, R.drawable.ic_t106, R.drawable.ic_t107, R.drawable.ic_t108, R.drawable.ic_t109, R.drawable.ic_t110, R.drawable.ic_t111, R.drawable.ic_t112, R.drawable.ic_t113
    };

    /** 50 个工具的本地化标题 / 说明 */
    public static final int[] TITLES = {
            R.string.t_title_1, R.string.t_title_2, R.string.t_title_3, R.string.t_title_4, R.string.t_title_5,
            R.string.t_title_6, R.string.t_title_7, R.string.t_title_8, R.string.t_title_9, R.string.t_title_10,
            R.string.t_title_11, R.string.t_title_12, R.string.t_title_13, R.string.t_title_14, R.string.t_title_15,
            R.string.t_title_16, R.string.t_title_17, R.string.t_title_18, R.string.t_title_19, R.string.t_title_20,
            R.string.t_title_21, R.string.t_title_22, R.string.t_title_23, R.string.t_title_24, R.string.t_title_25,
            R.string.t_title_26, R.string.t_title_27, R.string.t_title_28, R.string.t_title_29, R.string.t_title_30,
            R.string.t_title_31, R.string.t_title_32, R.string.t_title_33, R.string.t_title_34, R.string.t_title_35,
            R.string.t_title_36, R.string.t_title_37, R.string.t_title_38, R.string.t_title_39, R.string.t_title_40,
            R.string.t_title_41, R.string.t_title_42, R.string.t_title_43, R.string.t_title_44, R.string.t_title_45,
            R.string.t_title_46, R.string.t_title_47, R.string.t_title_48, R.string.t_title_49, R.string.t_title_50, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0
    };

    /** 50 个工具的本地化标题 / 说明 */
    public static final int[] DESCS = {
            R.string.t_desc_1, R.string.t_desc_2, R.string.t_desc_3, R.string.t_desc_4, R.string.t_desc_5,
            R.string.t_desc_6, R.string.t_desc_7, R.string.t_desc_8, R.string.t_desc_9, R.string.t_desc_10,
            R.string.t_desc_11, R.string.t_desc_12, R.string.t_desc_13, R.string.t_desc_14, R.string.t_desc_15,
            R.string.t_desc_16, R.string.t_desc_17, R.string.t_desc_18, R.string.t_desc_19, R.string.t_desc_20,
            R.string.t_desc_21, R.string.t_desc_22, R.string.t_desc_23, R.string.t_desc_24, R.string.t_desc_25,
            R.string.t_desc_26, R.string.t_desc_27, R.string.t_desc_28, R.string.t_desc_29, R.string.t_desc_30,
            R.string.t_desc_31, R.string.t_desc_32, R.string.t_desc_33, R.string.t_desc_34, R.string.t_desc_35,
            R.string.t_desc_36, R.string.t_desc_37, R.string.t_desc_38, R.string.t_desc_39, R.string.t_desc_40,
            R.string.t_desc_41, R.string.t_desc_42, R.string.t_desc_43, R.string.t_desc_44, R.string.t_desc_45,
            R.string.t_desc_46, R.string.t_desc_47, R.string.t_desc_48, R.string.t_desc_49, R.string.t_desc_50, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0
    };

    public static class Def {
        public String id;
        public String title;
        public String desc;
        public String group;
        public Field[] fields;
        public String[] actions;
        public int icon;
        public int titleRes;
        public int descRes;

        public Def(String id, String title, String desc, String group, Field[] fields, String[] actions) {
            this.id = id;
            this.title = title;
            this.desc = desc;
            this.group = group;
            this.fields = fields == null ? new Field[0] : fields;
            this.actions = actions;
            try {
                int idx = Integer.parseInt(id) - 1;
                this.icon = (idx >= 0 && idx < ICONS.length) ? ICONS[idx] : 0;
                this.titleRes = (idx >= 0 && idx < TITLES.length) ? TITLES[idx] : 0;
                this.descRes = (idx >= 0 && idx < DESCS.length) ? DESCS[idx] : 0;
            } catch (Exception e) {
                this.icon = 0;
                this.titleRes = 0;
                this.descRes = 0;
            }
            // 联网工具使用专门的图标与文案（不走 1..113 那套线性图标）
            if ("100".equals(id)) {
                this.icon = R.drawable.ic_ping;
                this.titleRes = R.string.ping_title;
                this.descRes = R.string.ping_desc;
            }
        }
    }

    private static Field t(String label, String hint) {
        return new Field(label, hint, TEXT, null, "");
    }

    private static Field t(String label, String hint, String def) {
        return new Field(label, hint, TEXT, null, def);
    }

    private static Field m(String label, String hint) {
        return new Field(label, hint, MULTI, null, "");
    }

    private static Field m(String label, String hint, String def) {
        return new Field(label, hint, MULTI, null, def);
    }

    private static Field n(String label, String hint, String def) {
        return new Field(label, hint, NUM, null, def);
    }

    private static Field c(String label, String[] opts) {
        return new Field(label, "", CHOICE, opts, opts[0]);
    }

    public static Def[] ALL() {
        List<Def> l = new ArrayList<>();
        l.add(new Def("1", "睡眠周期", "按 90 分钟周期算最佳入睡/起床时间", "生活",
                new Field[]{t("起床时间", "07:00", "07:00")}, null));
        l.add(new Def("2", "日期计算", "日期间隔、推算某天", "生活",
                new Field[]{t("起始日期", "2026-12-08", "2026-12-08"), n("加/减天数", "可为负", "30"),
                        t("结束日期", "对比用，可留空", "")}, null));
        l.add(new Def("3", "年龄与生日", "周岁、下次生日倒计时", "生活",
                new Field[]{t("生日", "2008-05-20", "2008-05-20")}, null));
        l.add(new Def("4", "单位换算", "长度/面积/体积/重量/温度/数据/速度", "生活",
                new Field[]{c("类别", new String[]{"长度", "面积", "体积", "重量", "温度", "数据", "速度"}),
                        n("数值", "输入数值", "1")}, null));
        String[] colors = {"黑", "棕", "红", "橙", "黄", "绿", "蓝", "紫", "灰", "白"};
        l.add(new Def("5", "电阻色环", "四色环电阻阻值计算", "生活",
                new Field[]{c("第1环(十位)", colors), c("第2环(个位)", colors), c("第3环(倍率)", colors),
                        c("第4环(误差)", new String[]{"金 5%", "银 10%", "棕 1%", "红 2%"})}, null));
        l.add(new Def("6", "欧姆定律 / LED限流", "算限流电阻、功率", "生活",
                new Field[]{n("电源电压 V", "如 9", "9"), n("LED 压降 V", "红2.0 蓝3.2", "2.1"),
                        n("目标电流 mA", "常用 20", "20")}, null));
        l.add(new Def("7", "景深 / ND 计算", "超焦距、景深范围、ND 减光档", "生活",
                new Field[]{n("焦距 mm", "如 50", "50"), n("光圈 f/", "如 1.8", "1.8"),
                        n("对焦距离 m", "如 3", "3"), n("当前快门 秒", "如 1", "1")}, null));
        l.add(new Def("8", "跑步配速", "配速、时速、完赛预测", "生活",
                new Field[]{n("距离 km", "如 5", "5"), t("用时", "分:秒 如 25:00", "25:00")}, null));
        l.add(new Def("9", "BMI / BMR / TDEE", "体重评估与每日消耗", "生活",
                new Field[]{n("身高 cm", "如 170", "170"), n("体重 kg", "如 60", "60"),
                        n("年龄", "如 15", "15"), c("性别", new String[]{"男", "女"})}, null));
        l.add(new Def("63", "工作日推算", "跳过周末，算第 N 个工作日", "生活",
                new Field[]{t("起始日期", "2026-12-09", "2026-12-09"), n("加几个工作日", "可为负", "5")},
                new String[]{"推算"}));
        l.add(new Def("64", "房贷计算", "等额本息 / 等额本金", "生活",
                new Field[]{n("贷款金额 万", "如 100", "100"), n("年利率 %", "如 3.5", "3.5"),
                        n("年限", "如 30", "30"), c("方式", new String[]{"等额本息", "等额本金"})},
                new String[]{"计算"}));
        l.add(new Def("65", "折扣与满减", "到手价、每件均价", "生活",
                new Field[]{n("原价", "如 299", "299"), n("折扣 折", "8.5 表示 8.5 折", "8.5"),
                        n("满减金额", "没有填 0", "0")},
                new String[]{"计算"}));
        l.add(new Def("67", "时区换算", "多时区时间对照", "生活",
                new Field[]{t("时间", "2026-12-09 12:00", "2026-12-09 12:00"),
                        c("原时区", new String[]{"UTC+8", "UTC+9", "UTC+0", "UTC+1", "UTC+4", "UTC-5", "UTC-8", "UTC+10"}),
                        c("目标时区", new String[]{"UTC+8", "UTC+9", "UTC+0", "UTC+1", "UTC+4", "UTC-5", "UTC-8", "UTC+10"})},
                new String[]{"换算"}));
        l.add(new Def("68", "罗马数字", "数字与罗马数字互转", "生活",
                new Field[]{t("数字或罗马", "如 2026 或 MMXXVI", "2026")},
                new String[]{"转罗马", "转数字"}));
        l.add(new Def("93", "个税计算", "月度工资个税与税后收入", "生活",
                new Field[]{n("月收入 元", "如 15000", ""), n("五险一金 元", "没有填 0", "0")}, null));
        l.add(new Def("95", "AA 分账", "含小费人均分摊", "生活",
                new Field[]{n("总额 元", "如 328", ""), n("人数", "如 4", ""), n("小费 %", "没有填 0", "0")}, null));
        l.add(new Def("11", "时间戳转换", "秒/毫秒、时间戳与日期互转", "编码",
                new Field[]{t("时间戳或日期", "1699999999 或 2026-12-08 12:00:00", "")}, null));
        l.add(new Def("12", "Cron 解析", "把表达式翻译成人话", "编码",
                new Field[]{t("Cron 表达式", "*/5 * * * *", "*/5 * * * *")},
                new String[]{"解析", "下次 5 次"}));
        l.add(new Def("13", "正则测试", "查找匹配、分组、替换预览", "编码",
                new Field[]{t("正则", "如 \\d{3,4}", "(\\d{3,4})"), m("待测文本", "粘贴文本", "")},
                new String[]{"测试匹配", "全部匹配"}));
        l.add(new Def("14", "JSON 工具", "格式化、压缩、校验", "编码",
                new Field[]{m("JSON 文本", "粘贴 JSON", "")},
                new String[]{"格式化", "压缩", "校验"}));
        l.add(new Def("15", "编解码", "Base64 / URL / HTML", "编码",
                new Field[]{m("文本", "输入要处理的文本", "")},
                new String[]{"Base64编码", "Base64解码", "URL编码", "URL解码", "HTML转义", "HTML反转义"}));
        l.add(new Def("16", "哈希扩展", "MD5 / SHA1 / SHA256", "编码",
                new Field[]{m("文本", "输入文本", "")},
                new String[]{"MD5", "SHA1", "SHA256"}));
        l.add(new Def("17", "UUID / 测试数据", "批量造测试数据", "编码",
                new Field[]{n("生成数量", "1-100", "5")},
                new String[]{"UUID", "手机号", "邮箱", "昵称"}));
        l.add(new Def("18", "颜色工具", "HEX/RGB 互转、配色变体", "编码",
                new Field[]{t("HEX 颜色", "#14367C", "#14367C")},
                new String[]{"转RGB", "反色", "互补色", "变亮", "变暗"}));
        l.add(new Def("19", "二维码生成", "文本/链接转二维码", "编码",
                new Field[]{m("内容", "文本或网址", "")},
                new String[]{"生成"}));
        l.add(new Def("100", "Ping 网络检测", "检测域名/IP 的连通性与延迟", "编码",
                new Field[]{t("网址或 IP", "example.com / 1.1.1.1", "")}, null));
        l.add(new Def("51", "全角半角", "全角/半角标点数字互转", "编码",
                new Field[]{m("文本", "粘贴要转换的文本", "")},
                new String[]{"转半角", "转全角"}));
        l.add(new Def("52", "Markdown 转 HTML", "标题、列表、代码块本地渲染", "编码",
                new Field[]{m("文本", "粘贴 Markdown", "")},
                new String[]{"转 HTML"}));
        l.add(new Def("53", "HTML 转纯文本", "去标签、保留段落与链接", "编码",
                new Field[]{m("文本", "粘贴 HTML", "")},
                new String[]{"转文本"}));
        l.add(new Def("54", "CSV 与 JSON", "表格与结构化数据互转", "编码",
                new Field[]{m("数据", "粘贴 CSV 或 JSON", ""), c("首行是表头", new String[]{"是", "否"})},
                new String[]{"CSV→JSON", "JSON→CSV"}));
        l.add(new Def("55", "XML 与 JSON", "简易结构映射，双向转换", "编码",
                new Field[]{m("数据", "粘贴 XML 或 JSON", "")},
                new String[]{"XML→JSON", "JSON→XML"}));
        l.add(new Def("57", "文本清理", "去空行、行尾空格、统一换行", "编码",
                new Field[]{m("文本", "粘贴要清理的文本", "")},
                new String[]{"清理"}));
        l.add(new Def("58", "文本统计", "字数、字符、行数、阅读时长", "编码",
                new Field[]{m("文本", "粘贴文本", "")},
                new String[]{"统计"}));
        l.add(new Def("59", "命名风格", "camel / snake / kebab 互转", "编码",
                new Field[]{t("文本", "如 user_name", "user_name"),
                        c("目标风格", new String[]{"camelCase", "snake_case", "kebab-case", "Title Case"})},
                new String[]{"转换"}));
        l.add(new Def("60", "去重与排序", "按行去重、排序、打乱", "编码",
                new Field[]{m("文本", "每行一条", "")},
                new String[]{"去重", "排序", "打乱"}));
        l.add(new Def("61", "文本对比", "两段文本逐行差异", "编码",
                new Field[]{m("文本 A", "原文", ""), m("文本 B", "对比文本", "")},
                new String[]{"对比"}));
        l.add(new Def("62", "表格列对齐", "CSV/TSV 按列等宽补齐", "编码",
                new Field[]{m("数据", "粘贴 CSV 或 TSV", "")},
                new String[]{"对齐"}));
        l.add(new Def("75", "YAML 与 JSON", "常用子集，双向转换", "编码",
                new Field[]{m("数据", "粘贴 YAML 或 JSON", "")},
                new String[]{"YAML→JSON", "JSON→YAML"}));
        l.add(new Def("81", "进制转换", "2/8/10/16/36 进制互转", "编码",
                new Field[]{t("数字", "如 FF 或 255", ""), c("原进制", new String[]{"2 进制", "8 进制", "10 进制", "16 进制", "36 进制"}),
                        c("目标进制", new String[]{"2 进制", "8 进制", "10 进制", "16 进制", "36 进制"})}, null));
        l.add(new Def("82", "位运算", "与或异或、左右移位", "编码",
                new Field[]{t("数字 A", "如 12", ""), t("数字 B", "如 3", ""),
                        c("运算", new String[]{"与 AND", "或 OR", "异或 XOR", "左移 <<", "右移 >>"})}, null));
        l.add(new Def("83", "子网计算", "IPv4 网段、掩码与可用主机", "编码",
                new Field[]{t("网段", "192.168.1.0/24", "192.168.1.0/24")}, null));
        l.add(new Def("84", "中文数字", "一亿二千三百万 转阿拉伯数字", "编码",
                new Field[]{t("中文数字", "如 一千零二十", "")}, null));
        l.add(new Def("85", "人民币大写", "金额转银行大写", "编码",
                new Field[]{t("金额", "如 1234.56", "")}, null));
        l.add(new Def("86", "文本脱敏", "手机号/邮箱/证件号打码", "编码",
                new Field[]{m("文本", "粘贴含敏感信息的文本", ""),
                        c("类型", new String[]{"手机号", "邮箱", "身份证", "银行卡"})}, null));
        l.add(new Def("88", "文本编码转换", "UTF-8/GBK/Big5 互转", "编码",
                new Field[]{m("文本", "粘贴文本", ""),
                        c("原编码", new String[]{"UTF-8", "GBK", "GB18030", "Big5", "ISO-8859-1"}),
                        c("目标编码", new String[]{"UTF-8", "GBK", "GB18030", "Big5", "ISO-8859-1"})}, null));
        l.add(new Def("89", "简繁转换", "常用字简繁互转", "编码",
                new Field[]{m("文本", "粘贴文本", "")}, new String[]{"转繁体", "转简体"}));
        l.add(new Def("91", "身份证校验", "校验位、生日、性别与地区", "编码",
                new Field[]{t("身份证号", "18 位", "")}, null));
        l.add(new Def("92", "银行卡校验", "Luhn 校验与卡组织识别", "编码",
                new Field[]{t("卡号", "可带空格", "")}, null));
        l.add(new Def("21", "TOTP 验证码", "两步验证 6 位动态码", "安全",
                new Field[]{t("Base32 密钥", "JBSWY3DPEHPK3PXP", "JBSWY3DPEHPK3PXP")}, null));
        l.add(new Def("23", "密码生成 / 强度", "随机强密码 + 强度评估", "安全",
                new Field[]{n("长度", "4-64", "16"), c("类型", new String[]{"字母数字", "纯数字", "含符号"}),
                        t("评估已有密码", "可留空", "")},
                new String[]{"生成", "评估强度"}));
        l.add(new Def("25", "文本加密分享", "口令加密，复制密文", "安全",
                new Field[]{m("文本", "要加密/解密的内容", ""), t("口令", "自定义口令", "")},
                new String[]{"加密", "解密"}));
        return l.toArray(new Def[0]);
    }

    public static Def find(String id) {
        for (Def d : ALL()) {
            if (d.id.equals(id)) return d;
        }
        return null;
    }

    public static String[] groups() {
        return new String[]{"生活", "编码", "安全"};
    }

    public static List<Def> byGroup(String g) {
        List<Def> out = new ArrayList<>();
        for (Def d : ALL()) {
            if (d.group.equals(g)) out.add(d);
        }
        return out;
    }

    /** 工具标题（跟随界面语言，取不到资源时回退中文） */
    public static String title(android.content.Context c, Def d) {
        if (d == null) return "";
        if (d.titleRes != 0) {
            try { return c.getString(d.titleRes); } catch (Exception ignored) { }
        }
        return T.of(d.title);
    }

    public static String desc(android.content.Context c, Def d) {
        if (d == null) return "";
        if (d.descRes != 0) {
            try { return c.getString(d.descRes); } catch (Exception ignored) { }
        }
        return T.of(d.desc);
    }

    /** 分类名（分组内部仍用中文键） */
    public static String groupLabel(android.content.Context c, String g) {
        int r = 0;
        if ("生活".equals(g)) r = R.string.group_life;
        else if ("编码".equals(g)) r = R.string.group_code;
        else if ("安全".equals(g)) r = R.string.group_sec;
        else if ("文件图片".equals(g)) r = R.string.group_file;
        else if ("设备".equals(g)) r = R.string.group_dev;
        else if ("趣味".equals(g)) r = R.string.group_fun;
        return r == 0 ? g : c.getString(r);
    }


    /** 仅 19 二维码生成需要专门 Activity */
    public static Class<?> custom(String id) {
        int v;
        try {
            v = Integer.parseInt(id);
        } catch (Exception e) {
            return null;
        }
        if (v == 19) return ImageToolActivity.class;
        if (v == 100) return PingActivity.class;
        return null;
    }

}
