package com.jzh.wavewifi;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.1 新增的 150 个工具注册表。
 * 只放元数据：类别 / 界面形态 / 执行算子 / 字段 / 默认值 / 多语言下标。
 */
public class Tool2 {

    // 类别
    public static final int C_MATH = 0;
    public static final int C_TEXT = 1;
    public static final int C_CODE = 2;
    public static final int C_IMG = 3;
    public static final int C_FILE = 4;
    public static final int C_TIME = 5;
    public static final int C_LIFE = 6;
    public static final int C_DEV = 7;
    public static final int C_DATA = 8;
    public static final int C_FUN = 9;

    // 界面形态
    public static final int K_FORM = 0;    // 若干输入 + 运行
    public static final int K_TEXT = 1;    // 多行文本 + 运行
    public static final int K_TABLE = 2;   // 静态资料，可搜索
    public static final int K_LIST = 3;    // 本地清单，可增删勾选
    public static final int K_TIMER = 4;   // 计时器
    public static final int K_PICK = 5;    // 选文件 / 图片
    public static final int K_GEN = 6;     // 一键生成
    public static final int K_DRAW = 7;    // 画板
    public static final int K_VID = 8;     // 视频处理（自定义界面）

    public static class D {
        public final int cat;
        public final int kind;
        public final String op;
        public final String[] labels;
        public final String[] defs;
        public int idx;   // 多语言下标，注册时自动填

        public D(int cat, int kind, String op, String labels, String defs) {
            this.cat = cat;
            this.kind = kind;
            this.op = op;
            this.labels = labels == null || labels.isEmpty() ? new String[0] : labels.split(",");
            this.defs = defs == null || defs.isEmpty() ? new String[0] : defs.split("\\|", -1);
        }
    }

    private static final List<D> L = new ArrayList<>();

    private static void add(int cat, int kind, String op, String labels, String defs) {
        L.add(new D(cat, kind, op, labels, defs));
    }

    private static void add(int cat, int kind, String op) {
        add(cat, kind, op, "", "");
    }

    static {
        // ================= 数值与换算（15） =================
        add(C_MATH, K_FORM, "sci", "text", "1+2*3");
        add(C_MATH, K_FORM, "base", "text,num,num", "FF|16|10");
        add(C_MATH, K_FORM, "bignum", "text", "2^100");
        add(C_MATH, K_FORM, "fraction", "text", "1/3+1/6");
        add(C_MATH, K_FORM, "percent", "num,num", "200|15");
        add(C_MATH, K_FORM, "unit", "text,num,text", "长度|1|米");
        add(C_MATH, K_FORM, "currency", "num,num", "1000|7.2");
        add(C_MATH, K_FORM, "fuel", "num,num", "420|32");
        add(C_MATH, K_FORM, "loan", "num,num,num", "1000000|30|3.85");
        add(C_MATH, K_FORM, "compound", "num,num,num,num", "100000|1000|10|3.5");
        add(C_MATH, K_FORM, "tip", "num,num,num", "300|3|10");
        add(C_MATH, K_FORM, "discount", "num,num,num", "599|20|50");
        add(C_MATH, K_FORM, "geometry", "num,num,num", "3|4|5");
        add(C_MATH, K_FORM, "matrix", "text,text", "1,2;3,4|5,6;7,8");
        add(C_MATH, K_FORM, "stats", "text", "1,2,3,4,5");

        // ================= 文本与排版（15） =================
        add(C_TEXT, K_TEXT, "wc", "text", "");
        add(C_TEXT, K_FORM, "case", "text,text", "helloWorld|upper");
        add(C_TEXT, K_TEXT, "dedupe");
        add(C_TEXT, K_FORM, "lineops", "text,text", "b,a,c|sort");
        add(C_TEXT, K_FORM, "regex", "text,text", "\\d+|13800138000");
        add(C_TEXT, K_TEXT, "diff");
        add(C_TEXT, K_TEXT, "fullwidth");
        add(C_TEXT, K_TEXT, "zhconv");
        add(C_TEXT, K_TEXT, "pinyin");
        add(C_TEXT, K_TEXT, "swear");
        add(C_TEXT, K_TEXT, "markdown");
        add(C_TEXT, K_TEXT, "tabletxt");
        add(C_TEXT, K_FORM, "lorem", "num,text", "3|para");
        add(C_TEXT, K_FORM, "encnote", "text,text", "密码|内容");
        add(C_TEXT, K_TEXT, "typo");

        // ================= 编码与加密（15） =================
        add(C_CODE, K_FORM, "basefam", "text,text", "hello|64");
        add(C_CODE, K_FORM, "urlcode", "text,text", "a b&c|enc");
        add(C_CODE, K_FORM, "htmlent", "text,text", "<b>&|enc");
        add(C_CODE, K_FORM, "hexstr", "text,text", "48656c6c6f|dec");
        add(C_CODE, K_TEXT, "jwt");
        add(C_CODE, K_FORM, "timestamp", "text", "1700000000");
        add(C_CODE, K_FORM, "uuid", "num", "5");
        add(C_CODE, K_FORM, "pwd", "num,num", "16|1");
        add(C_CODE, K_FORM, "hash", "text,text", "hello|md5");
        add(C_CODE, K_FORM, "filehash", "pick", "md5");
        add(C_CODE, K_FORM, "aes", "text,text,text", "hello|pass|enc");
        add(C_CODE, K_FORM, "morse", "text,text", "SOS|enc");
        add(C_CODE, K_GEN, "barcode", "text", "6901234567892");
        add(C_CODE, K_PICK, "qrscan");
        add(C_CODE, K_TEXT, "charset");

        // ================= 图片与色彩（15） =================
        add(C_IMG, K_PICK, "imgcompress", "num", "80");
        add(C_IMG, K_PICK, "imgresize", "num", "1080");
        add(C_IMG, K_PICK, "grid9");
        add(C_IMG, K_PICK, "stitch");
        add(C_IMG, K_PICK, "watermark", "text", "Wave");
        add(C_IMG, K_PICK, "imgcrop", "num,num", "1|1");
        add(C_IMG, K_PICK, "imrotate", "num", "90");
        add(C_IMG, K_PICK, "imgformat", "text", "jpg");
        add(C_IMG, K_PICK, "colorpick");
        add(C_IMG, K_FORM, "palette", "text", "#14367C");
        add(C_IMG, K_FORM, "gradient", "text,text,num", "#14367C|#5C86DC|8");
        add(C_IMG, K_FORM, "contrast", "text,text", "#14367C|#FFFFFF");
        add(C_IMG, K_FORM, "colorblind", "text,text", "#B23A3A|deuter");
        add(C_IMG, K_PICK, "exif");
        add(C_IMG, K_DRAW, "pixelcanvas");

        // ================= 文件与媒体（15） =================
        add(C_FILE, K_PICK, "filefp");
        add(C_FILE, K_FORM, "rename", "text,text", "IMG_001.jpg|旅行_##");
        add(C_FILE, K_PICK, "classify");
        add(C_FILE, K_PICK, "bigfiles");
        add(C_FILE, K_PICK, "dupfiles");
        add(C_FILE, K_PICK, "emptydirs");
        add(C_FILE, K_TEXT, "textsplit");
        add(C_FILE, K_PICK, "csvview");
        add(C_FILE, K_PICK, "pdfbox");
        add(C_FILE, K_PICK, "img2pdf");
        add(C_FILE, K_PICK, "audiotrim", "num,num", "0|30");
        add(C_FILE, K_PICK, "audiospeed", "num", "1.25");
        add(C_FILE, K_FORM, "transcript", "text", "");
        add(C_FILE, K_PICK, "vframes", "num", "5");
        add(C_FILE, K_PICK, "zippeek");

        // ================= 时间与日程（15） =================
        add(C_TIME, K_FORM, "datecalc", "date,date", "2026-12-13|2027-01-01");
        add(C_TIME, K_FORM, "countdown", "date", "2027-01-01");
        add(C_TIME, K_TIMER, "pomodoro");
        add(C_TIME, K_LIST, "habit");
        add(C_TIME, K_TABLE, "worldclock");
        add(C_TIME, K_FORM, "tzconv", "text,text", "2026-12-13 20:00|Tokyo");
        add(C_TIME, K_FORM, "lunar", "date", "2026-12-13");
        add(C_TIME, K_FORM, "birthday", "date", "2008-05-20");
        add(C_TIME, K_FORM, "workhours", "text,text", "09:00|18:30");
        add(C_TIME, K_FORM, "shift", "num,text", "14|白白夜夜休");
        add(C_TIME, K_GEN, "alarms", "text", "07:00,12:30,22:00");
        add(C_TIME, K_TIMER, "interval", "num,num,num", "20|10|8");
        add(C_TIME, K_FORM, "age", "date", "2008-05-20");
        add(C_TIME, K_FORM, "weeknum", "date", "2026-12-13");
        add(C_TIME, K_TIMER, "timeledger");

        // ================= 生活与健康（15） =================
        add(C_LIFE, K_FORM, "calorie", "text,num", "米饭|200");
        add(C_LIFE, K_FORM, "macros", "num,text", "2000|均衡");
        add(C_LIFE, K_FORM, "water", "num,num", "65|0");
        add(C_LIFE, K_FORM, "pace", "num,num", "5|30");
        add(C_LIFE, K_FORM, "hrzones", "num", "18");
        add(C_LIFE, K_FORM, "bmi", "num,num", "170|60");
        add(C_LIFE, K_LIST, "meds");
        add(C_LIFE, K_LIST, "vitals");
        add(C_LIFE, K_LIST, "period");
        add(C_LIFE, K_LIST, "sleep");
        add(C_LIFE, K_FORM, "recipe", "text,num,num", "红烧肉|2|4");
        add(C_LIFE, K_FORM, "caffeine", "text,num", "美式|300");
        add(C_LIFE, K_FORM, "alcohol", "num,num,num", "500|5|60");
        add(C_LIFE, K_TABLE, "sizes");
        add(C_LIFE, K_TABLE, "idphoto");

        // ================= 开发与调试（15） =================
        add(C_DEV, K_TEXT, "json");
        add(C_DEV, K_TEXT, "yaml");
        add(C_DEV, K_TEXT, "xml");
        add(C_DEV, K_TEXT, "sql");
        add(C_DEV, K_FORM, "cron", "text", "*/5 * * * *");
        add(C_DEV, K_TABLE, "regexcheat");
        add(C_DEV, K_TEXT, "http");
        add(C_DEV, K_FORM, "ua", "text", "Mozilla/5.0");
        add(C_DEV, K_TABLE, "mime");
        add(C_DEV, K_TABLE, "ports");
        add(C_DEV, K_TABLE, "git");
        add(C_DEV, K_FORM, "naming", "text,text", "hello world|snake");
        add(C_DEV, K_FORM, "colorcode", "text", "#14367C");
        add(C_DEV, K_TEXT, "diff2");
        add(C_DEV, K_GEN, "fake", "num,text", "5|all");

        // ================= 数据与统计（15） =================
        add(C_DATA, K_FORM, "tablecalc", "text", "1,2,3,4");
        add(C_DATA, K_FORM, "crosstab", "text,text", "男,A\n女,B\n男,A|0,1");
        add(C_DATA, K_FORM, "sampling", "text,num", "1,2,3,4,5|2");
        add(C_DATA, K_FORM, "normal", "num,num,num", "0|1|95");
        add(C_DATA, K_FORM, "ttest", "text,text", "1,2,3|2,3,4");
        add(C_DATA, K_FORM, "corr", "text,text", "1,2,3|2,4,7");
        add(C_DATA, K_FORM, "regress", "text,text", "1,2,3|2,4,7");
        add(C_DATA, K_FORM, "growth", "text", "100,120,150");
        add(C_DATA, K_TEXT, "clean");
        add(C_DATA, K_FORM, "dummy", "text", "A,B,A,C");
        add(C_DATA, K_FORM, "hist", "text,num", "1,2,2,3,5|5");
        add(C_DATA, K_FORM, "lottery", "text,num", "张三,李四,王五|1");
        add(C_DATA, K_FORM, "groupshuffle", "text,num", "1,2,3,4,5,6|2");
        add(C_DATA, K_FORM, "roster", "text,num", "张三,李四,王五|7");
        add(C_DATA, K_TEXT, "mask");

        // ================= 趣味与生成（15） =================
        add(C_FUN, K_GEN, "holiday");
        add(C_FUN, K_GEN, "eat", "text", "");
        add(C_FUN, K_GEN, "namegen", "text", "cn");
        add(C_FUN, K_FORM, "namescore", "text", "李小明");
        add(C_FUN, K_GEN, "dailycard");
        add(C_FUN, K_GEN, "jokes");
        add(C_FUN, K_GEN, "games");
        add(C_FUN, K_LIST, "notes");
        add(C_FUN, K_DRAW, "sketch");
        add(C_FUN, K_GEN, "pixelavatar");
        add(C_FUN, K_FORM, "danmaku", "text", "Wave 2.1");
        add(C_FUN, K_FORM, "typing", "num", "30");
        add(C_FUN, K_GEN, "reaction");
        add(C_FUN, K_GEN, "noise");
        add(C_FUN, K_LIST, "mood");
        add(C_FILE, K_VID, "vidclean");

        for (int i = 0; i < L.size(); i++) L.get(i).idx = i;
    }

    public static D[] all() {
        return L.toArray(new D[0]);
    }

    public static List<D> byCat(int cat) {
        List<D> out = new ArrayList<>();
        for (D d : L) if (d.cat == cat) out.add(d);
        return out;
    }

    public static int count() {
        return L.size();
    }

    public static int[] CATS = {C_MATH, C_TEXT, C_CODE, C_IMG, C_FILE, C_TIME, C_LIFE, C_DEV, C_DATA, C_FUN};

    public static int idBase() {
        return 113;
    }

    public static int idOf(D d) {
        return 114 + d.idx;
    }

    public static D find(int toolId) {
        int i = toolId - 114;
        if (i < 0 || i >= L.size()) return null;
        return L.get(i);
    }
}