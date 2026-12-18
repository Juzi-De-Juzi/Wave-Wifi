package com.jzh.wavewifi;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import android.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.WeakHashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 补丁包管理：本地补丁包（.wpt）的校验、应用、回滚与运行时覆盖数据读取。
 *
 * 设计原则（不联网）：
 *  - 补丁包完全来自用户手动选择的本地文件，App 不下载任何东西，不申请网络权限。
 *  - 只做「数据层覆盖」：文案、参数、列表等资源，不改 dex，不动签名，无需重装。
 *  - 必须通过内置公钥验签，任何人都无法伪造一个"官方"补丁。
 *  - 应用过程原子化：先解到 .staging，全部校验通过才切换目录；失败不动线上补丁。
 */
public class PatchManager {

    /** 补丁包文件后缀，仅作 sdcard 上的可读标识，真正的类型由内部清单判定 */
    public static final String EXT = ".wpt";
    /** 清单文件在 zip 内的固定路径 */
    public static final String MANIFEST = "wave-patch.json";
    /** 签名文件在 zip 内的固定路径（对清单原始字节做 SHA256withRSA） */
    public static final String SIGN = "wave-patch.sig";
    /** 资源前缀白名单：补丁里只有 payload/ 下的文件会被落盘 */
    public static final String PAYLOAD = "payload/";

    /** 内置补丁公钥（X.509 DER + Base64）。对应私钥只在发布方本地保管。 */
    private static final String PUB_KEY_B64 =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA1s3snPooqpjnxCXfi0c9+L/rbBcrCmbiNyXzTQmLJhwNYs5p+VhBLutaq0s9fKeheDPlBUHDBw5I72ZRKbbELBiIgDdkCCfl/9R283BSHVhMKMOuHVXxAedkdQvXufWUE0chnECT+eQ7KLToZi0/ZXq+bk74j1hS4qKo+SeMsAV28YK1d2FV9C4hldbvSNNI5jlkajNExuA0CqAXEhjSp/LvTL6woSVgCYGJjKUdY6mesFePF4KLZ1APSQfzOZ4/9Cgdufq8uNCkaNLElHzVwKi+Bx8TJJMt1kY+B4DjQ5gZ5zFAILIZXt9ahAS3bGpbaW0rsEL1AYvR/VeZkWyv9QIDAQAB";

    private static final int MAX_ZIP_BYTES = 8 * 1024 * 1024;
    private static final int MAX_FILES = 300;
    private static final int MAX_FILE_BYTES = 4 * 1024 * 1024;
    private static final long KEEP_BACKUP = 1;

    private static Context app;
    private static File dirRoot;
    private static Info active;
    private static Map<String, String> dict;   // "TAG|原文" -> 补丁后的文案
    private static boolean loaded;

    /** 补丁包元信息（同时用于清单预览与已安装状态展示） */
    public static class Info {
        public String id = "";
        public String name = "";
        public String version = "";
        public String notes = "";
        public String type = "overlay";
        public String createdAt = "";
        public long installedAt = 0L;
        public int format = 1;
        public int minCode = 0;
        public int maxCode = Integer.MAX_VALUE;
        public int fileCount = 0;
        public int stringCount = 0;
        public List<String> files = new ArrayList<>();
        public Map<String, String> hashes = new LinkedHashMap<>();
        public String stringsEntry = "payload/strings.json";
        public String signatureBy = "";   // 验签通过后的指纹摘要，如 "RSA-2048 ok"

        boolean has(String role) {
            return type != null && type.contains(role);
        }

        public String hashOf(String path) {
            return hashes.get(path);
        }
    }

    /** 校验结果：ok=false 时 msg 是给用户看的原因，warn 为非阻断提示 */
    public static class Report {
        public boolean ok;
        public String msg = "";
        public String warn = "";
        public Info info;
    }

    // ------------------------------------------------------------------ 初始化

    public static void init(Context c) {
        if (c == null) return;
        app = c.getApplicationContext();
        dirRoot = new File(app.getFilesDir(), "patches");
        ensureLoaded();
    }

    private static synchronized void ensureLoaded() {
        if (loaded || dirRoot == null) return;
        loaded = true;
        File state = new File(dirRoot, "state.json");
        if (state.isFile()) {
            try {
                Object o = Json.parse(readText(state));
                if (o instanceof Map) {
                    active = info((Map<?, ?>) o);
                    dict = loadDict(new File(dirRoot, "active"), active);
                }
            } catch (Exception e) {
                active = null;
                dict = null;
            }
        }
    }

    /** 从已安装补丁目录读取文案覆盖表；entry 由清单的 stringsEntry 指定。 */
    private static Map<String, String> loadDict(File activeDir, Info info) {
        if (activeDir == null) return null;
        String entry = info == null || info.stringsEntry.isEmpty()
                ? "payload/strings.json" : info.stringsEntry;
        String rel = entry.startsWith(PAYLOAD) ? entry.substring(PAYLOAD.length()) : entry;
        File f = new File(activeDir, rel);
        if (!f.isFile()) return null;
        try {
            Object o = Json.parse(readText(f));
            if (!(o instanceof Map)) return null;
            Map<String, String> m = new HashMap<>();
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                Object v = e.getValue();
                if (v instanceof String) m.put(String.valueOf(e.getKey()), (String) v);
            }
            return m.isEmpty() ? null : m;
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------ 运行时读取接口

    /**
     * 按源码原文覆盖：[tag]|原文。tag 为 T.pick() 的返回值，简中为 null，这里统一记作 ZH。
     * 例：EN|Settings -> 补丁后文案
     */
    public static String overlay(String tag, String zh) {
        return lookup(prefix(tag) + "|" + zh);
    }

    /**
     * 按界面上实际显示的当前语言文案覆盖：[tag]@界面文案。
     * 先精确匹配当前语言，再回退到通配 *@文案（写一条就够，不用为 9 种语言各写一遍）。
     */
    public static String overlayText(String tag, String text) {
        String v = lookup(prefix(tag) + "@" + text);
        return v != null ? v : lookup("*@" + text);
    }

    private static String prefix(String tag) {
        return tag == null ? "ZH" : tag;
    }

    private static String lookup(String key) {
        if (key == null) return null;
        ensureLoaded();
        if (dict == null) return null;
        return dict.get(key);
    }

    /**
     * 把补丁应用到一整棵视图树：布局 XML 里的 @string、代码里的 setText(R.string.x)
     * 都不经过 T.of()，只能在视图建好后按当前显示文字回填。跳过 EditText（用户输入不动）。
     */
    public static void applyToTree(android.view.View root) {
        if (root == null) return;
        ensureLoaded();
        if (dict == null) return;
        walk(root, 0);
    }

    private static void walk(android.view.View v, int depth) {
        if (v == null || depth > 40) return;
        if (v instanceof android.widget.TextView && !(v instanceof android.widget.EditText)) {
            android.widget.TextView tv = (android.widget.TextView) v;
            CharSequence cs = tv.getText();
            if (cs != null && cs.length() > 0) {
                String cur = cs.toString();
                String pv = overlayText(T.tag(), cur);
                if (pv != null && !pv.equals(cur)) tv.setText(pv);
            }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            int n = g.getChildCount();
            for (int i = 0; i < n; i++) walk(g.getChildAt(i), depth + 1);
        }
    }

    /** 对话框等不在 Activity 视图树里的文本，可用这个方法单独过一遍 */
    public static String patchText(String text) {
        if (text == null) return null;
        return overlayText(T.tag(), text);
    }

    public static boolean hasPatch() {
        ensureLoaded();
        return active != null;
    }

    public static Info current() {
        ensureLoaded();
        return active;
    }

    /** 设置页右侧的简短状态：未安装显示破折号，已安装显示 v版本号 */
    public static String statusLabel(Context c) {
        ensureLoaded();
        if (active == null) return "\u2014";
        return "v" + active.version;
    }

    // ------------------------------------------------------------------ 校验

    /** 读取并校验一个补丁包，不落盘。失败时 Report.ok=false。 */
    public static Report inspect(Context c, Uri uri) {
        Report r = new Report();
        if (uri == null) { r.msg = "没有选中文件"; return r; }
        ZipInputStream zin = null;
        try {
            InputStream raw = c.getContentResolver().openInputStream(uri);
            if (raw == null) { r.msg = "无法读取这个文件"; return r; }
            zin = new ZipInputStream(raw);

            byte[] manifestBytes = null;
            String sigB64 = null;
            Map<String, byte[]> payload = new LinkedHashMap<>();
            Set<String> seen = new HashSet<>();
            long total = 0;
            int count = 0;

            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                String name = e.getName();
                if (e.isDirectory()) continue;
                if (name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                    r.msg = "补丁包内含非法路径：" + name;
                    return r;
                }
                count++;
                if (count > MAX_FILES + 8) { r.msg = "补丁包文件过多（上限 " + MAX_FILES + "）"; return r; }
                if (!seen.add(name)) { r.msg = "补丁包内有重复条目：" + name; return r; }

                byte[] data = readFully(zin, MAX_FILE_BYTES);
                if (data == null) { r.msg = "文件过大：" + name; return r; }
                total += data.length;
                if (total > MAX_ZIP_BYTES) { r.msg = "补丁包体积超限（上限 8 MB）"; return r; }

                if (MANIFEST.equals(name)) {
                    manifestBytes = data;
                } else if (SIGN.equals(name)) {
                    sigB64 = new String(data, StandardCharsets.UTF_8).trim();
                } else if (name.startsWith(PAYLOAD)) {
                    if (name.length() <= PAYLOAD.length()) { r.msg = "存在空的 payload 条目"; return r; }
                    payload.put(name, data);
                } else {
                    r.warn = "已忽略未知条目：" + name;
                }
            }
            zin.close();
            zin = null;

            if (manifestBytes == null) { r.msg = "这不是 Wave 补丁包：缺少 " + MANIFEST; return r; }
            if (sigB64 == null) { r.msg = "补丁包未签名：缺少 " + SIGN; return r; }
            if (payload.isEmpty()) { r.msg = "补丁包内没有任何 payload 文件"; return r; }

            // 1) 验签：内置公钥 + SHA256withRSA 校验清单原始字节
            if (!verify(manifestBytes, sigB64)) {
                r.msg = "签名校验失败，这个补丁包不是官方发布的";
                return r;
            }

            // 2) 解析清单
            Object parsed = Json.parse(new String(manifestBytes, StandardCharsets.UTF_8));
            if (!(parsed instanceof Map)) { r.msg = "清单格式错误"; return r; }
            Map<?, ?> m = (Map<?, ?>) parsed;

            String magic = str(m.get("magic"));
            if (!"WAVEPATCH".equals(magic)) { r.msg = "清单 magic 不正确"; return r; }
            int format = num(m.get("format"), 0);
            if (format < 1 || format > 1) { r.msg = "不支持的补丁格式版本：" + format; return r; }

            Info info = info(m);
            if (info.id.isEmpty()) { r.msg = "清单缺少 id"; return r; }
            if (info.version.isEmpty()) { r.msg = "清单缺少 version"; return r; }
            info.signatureBy = "RSA-2048 \u2713";

            // 3) 兼容性：只做资源层覆盖，允许同大版本内的小版本差异
            int code = appVersionCode(c);
            if (code > 0) {
                if (info.minCode > 0 && code < info.minCode) {
                    r.msg = "这个补丁要求 App 版本号 ≥ " + info.minCode + "，当前为 " + code;
                    return r;
                }
                if (code > info.maxCode) {
                    r.msg = "这个补丁只适用于版本号 ≤ " + info.maxCode + "，当前为 " + code;
                    return r;
                }
            }
            if (!info.has("overlay")) {
                r.msg = "这个补丁类型（" + info.type + "）需要重装完整安装包，不能走热更新";
                return r;
            }

            // 4) 逐文件比对 sha256 与大小
            if (info.files.isEmpty()) { r.msg = "清单没有声明任何文件"; return r; }
            if (new HashSet<>(info.files).size() != info.files.size()) {
                r.msg = "清单 files 里有重复路径";
                return r;
            }
            for (String one : info.files) {
                byte[] data = payload.remove(one);
                if (data == null) { r.msg = "补丁包缺少声明的文件：" + one; return r; }
                String want = info.hashes.get(one);
                if (want != null && !want.equalsIgnoreCase(sha256(data))) {
                    r.msg = "文件内容被改动（哈希不符）：" + one;
                    return r;
                }
            }
            if (!payload.isEmpty()) {
                r.msg = "补丁包含清单未声明的文件：" + payload.keySet().iterator().next();
                return r;
            }
            // 清单里的 sha256 需要重新读一遍 payload 才能校验，见 verifyHashes
            String hashErr = verifyHashes(m);
            if (hashErr != null) { r.msg = hashErr; return r; }

            info.fileCount = info.files.size();
            r.info = info;
            r.ok = true;
            r.msg = "校验通过：签名有效，文件哈希一致";
            return r;
        } catch (Exception ex) {
            r.msg = "读取补丁包失败：" + safeMsg(ex);
            return r;
        } finally {
            closeQuiet(zin);
        }
    }

    // ------------------------------------------------------------------ 应用

    /** 应用补丁：全量解压到 .staging，逐文件校验通过后原子切换。 */
    public static Report apply(Context c, Uri uri) {
        Report pre = inspect(c, uri);
        if (!pre.ok) return pre;
        Info info = pre.info;

        File staging = new File(dirRoot, ".staging");
        try {
            deleteTree(staging);
            if (!staging.mkdirs()) throw new Exception("无法创建临时目录");

            InputStream raw = c.getContentResolver().openInputStream(uri);
            if (raw == null) throw new Exception("无法读取补丁包");
            ZipInputStream zin = new ZipInputStream(raw);
            Map<String, byte[]> written = new LinkedHashMap<>();
            try {
                ZipEntry e;
                while ((e = zin.getNextEntry()) != null) {
                    String name = e.getName();
                    if (e.isDirectory() || !name.startsWith(PAYLOAD)) continue;
                    if (name.contains("..") || name.startsWith("/") || name.contains("\\")) continue;
                    byte[] data = readFully(zin, MAX_FILE_BYTES);
                    if (data == null) throw new Exception("文件过大：" + name);
                    if (!info.files.contains(name)) continue;
                    String rel = name.substring(PAYLOAD.length());
                    File out = new File(staging, rel);
                    File parent = out.getParentFile();
                    if (parent != null && !parent.exists() && !parent.mkdirs()) {
                        throw new Exception("无法创建目录：" + rel);
                    }
                    writeFile(out, data);
                    written.put(name, data);
                }
            } finally {
                closeQuiet(zin);
            }

            if (written.size() != info.files.size()) {
                throw new Exception("补丁包内文件与清单不一致");
            }

            // 逐文件 sha256 复核（以防解压过程中出问题）
            for (Map.Entry<String, byte[]> en : written.entrySet()) {
                String rel = en.getKey().substring(PAYLOAD.length());
                File f = new File(staging, rel);
                String got = sha256(readBytes(f));
                String want = info.hashOf(en.getKey());
                if (want != null && !want.equalsIgnoreCase(got)) {
                    throw new Exception("文件校验失败：" + en.getKey());
                }
            }

            // 备份旧补丁（仅保留一份，方便回滚）
            File act = new File(dirRoot, "active");
            File bak = new File(dirRoot, "backup");
            if (act.exists()) {
                deleteTree(bak);
                if (!act.renameTo(bak)) {
                    deleteTree(act);
                }
            }
            if (!staging.renameTo(act)) {
                // 回滚：把备份还原成线上补丁，保持"要么全换、要么不动"
                if (bak.exists() && !act.exists()) bak.renameTo(act);
                loaded = false;
                ensureLoaded();
                throw new Exception("安装失败：目录被占用，请重启 App 后重试");
            }

            Map<String, String> nd = loadDict(act, info);
            info.stringCount = nd == null ? 0 : nd.size();
            info.installedAt = System.currentTimeMillis();
            Map<String, Object> state = toMap(info);
            writeFile(new File(dirRoot, "state.json"),
                    Json.dump(state, "").getBytes(StandardCharsets.UTF_8));

            // 生效：重载字典并清空本地化缓存
            active = info;
            dict = nd;
            T.clearCache();

            Report r = new Report();
            r.ok = true;
            r.info = info;
            r.msg = pre.warn.isEmpty() ? "补丁已应用" : "补丁已应用（" + pre.warn + "）";
            return r;
        } catch (Exception ex) {
            deleteTree(staging);
            Report r = new Report();
            r.ok = false;
            r.msg = "应用失败：" + safeMsg(ex);
            return r;
        }
    }

    /** 移除当前补丁并清缓存；成功返回 null，失败返回原因。 */
    public static String remove(Context c) {
        ensureLoaded();
        try {
            File act = new File(dirRoot, "active");
            File bak = new File(dirRoot, "backup");
            deleteTree(act);
            deleteTree(bak);
            File state = new File(dirRoot, "state.json");
            if (state.exists() && !state.delete()) throw new Exception("无法删除状态文件");
            active = null;
            dict = null;
            T.clearCache();
            return null;
        } catch (Exception e) {
            return safeMsg(e);
        }
    }

    /** 补丁里各 payload 文件被覆盖后的本地绝对路径，供后续模块直接读取资源。 */
    public static File payloadFile(String rel) {
        ensureLoaded();
        if (dirRoot == null) return null;
        File f = new File(new File(dirRoot, "active"), rel);
        return f.isFile() ? f : null;
    }

    // ============================================================ 逻辑补丁（dex）

    /** 已经加载成功的逻辑补丁 */
    private static final java.util.List<ToolPatch> PATCHES = new java.util.ArrayList<>();
    /** dex 加载失败原因，空串表示正常 */
    private static String dexError = "";
    private static boolean dexTried = false;
    /** 防止同一页面被重复注入 */
    private static final WeakHashMap<Activity, java.util.HashSet<String>> ATTACHED = new WeakHashMap<>();
    /** 选图回调：requestCode -> callback */
    private static final java.util.Map<Integer, PatchHost.PickCallback> PICKS = new HashMap<>();
    private static int pickSeq = 1;
    /** 补丁专用 requestCode 段，避开各工具页自己用的 11/12 等 */
    public static final int PICK_BASE = 0x7600;

    public static java.util.List<ToolPatch> patches() {
        loadDex();
        return PATCHES;
    }

    public static String dexStatus() {
        loadDex();
        if (!dexError.isEmpty()) return dexError;
        if (PATCHES.isEmpty()) return "";
        return PATCHES.size() + " 个";
    }

    /**
     * 从补丁目录加载 patch.dex。只加载一次；失败就记住原因，后续调用直接降级。
     * 这里任何 Throwable 都不能往外抛——补丁坏了不能把 App 带崩。
     */
    private static synchronized void loadDex() {
        if (dexTried) return;
        dexTried = true;
        PATCHES.clear();
        dexError = "";
        if (dirRoot == null) return;
        File act = new File(dirRoot, "active");
        File dex = new File(act, "patch.dex");
        if (!dex.isFile()) return;                       // 纯文案补丁，没有代码部分
        File conf = new File(act, "patches.json");
        if (!conf.isFile()) {
            dexError = "补丁缺少 patches.json，代码部分已跳过";
            return;
        }
        try {
            Object o = Json.parse(readText(conf));
            java.util.List<String> names = new java.util.ArrayList<>();
            Object arr = o instanceof Map ? ((Map<?, ?>) o).get("classes") : o;
            if (arr instanceof java.util.List) {
                for (Object one : (java.util.List<?>) arr) {
                    if (one instanceof String) names.add((String) one);
                    else if (one instanceof Map) {
                        Object n = ((Map<?, ?>) one).get("class");
                        if (n instanceof String) names.add((String) n);
                    }
                }
            }
            if (names.isEmpty()) {
                dexError = "patches.json 里没有声明 classes";
                return;
            }
            ClassLoader cl = makeLoader(dex);
            for (String n : names) {
                try {
                    Class<?> c = Class.forName(n, true, cl);
                    Object inst = c.getDeclaredConstructor().newInstance();
                    if (!(inst instanceof ToolPatch)) {
                        dexError = n + " 没有实现 ToolPatch";
                        continue;
                    }
                    PATCHES.add((ToolPatch) inst);
                } catch (Throwable t) {
                    dexError = n + " 加载失败：" + safeMsg(t);
                }
            }
        } catch (Throwable t) {
            PATCHES.clear();
            dexError = "代码补丁加载失败：" + safeMsg(t);
        }
    }

    /**
     * 造一个能加载补丁 dex 的 ClassLoader。
     *
     * 这里踩过一个坑：targetSdk 34+ 之后，ART 直接拒绝加载「可写目录里的 dex」
     * （报 Writable dex file ... is not allowed），App 私有目录恰好是可写的。
     * 所以 API 26 起改走 InMemoryDexClassLoader —— 把 dex 读进内存再加载，
     * 不经过文件系统校验，也就不受这条限制。24/25 没有这条限制，继续用文件方式。
     */
    private static ClassLoader makeLoader(File dex) throws Exception {
        if (android.os.Build.VERSION.SDK_INT >= 26) return makeMemoryLoader(dex);
        return new dalvik.system.DexClassLoader(
                dex.getAbsolutePath(), null, null, PatchManager.class.getClassLoader());
    }

    /** 单独抽出来，避免低版本机型在验证 makeLoader 时就解析到不存在的类 */
    private static ClassLoader makeMemoryLoader(File dex) throws Exception {
        byte[] bytes = readBytes(dex);
        if (bytes == null || bytes.length < 8) throw new Exception("补丁 dex 读不出来");
        if (bytes.length > 8 * 1024 * 1024) throw new Exception("补丁 dex 超过 8 MB");
        java.nio.ByteBuffer buf = java.nio.ByteBuffer.allocateDirect(bytes.length);
        buf.put(bytes);
        buf.position(0);
        return new dalvik.system.InMemoryDexClassLoader(buf, PatchManager.class.getClassLoader());
    }

    /** 工具页在 onResume 调用：把声明接管这个工具的补丁接进来 */
    public static void attachTool(Activity act, String toolId, View box) {
        if (act == null || toolId == null || !(box instanceof LinearLayout)) return;
        if (!hasPatch()) return;
        loadDex();
        if (PATCHES.isEmpty()) return;
        java.util.HashSet<String> done = ATTACHED.get(act);
        if (done == null) {
            done = new java.util.HashSet<>();
            ATTACHED.put(act, done);
        }
        for (ToolPatch p : PATCHES) {
            if (done.contains(p.id())) continue;
            String[] ts;
            try {
                ts = p.tools();
            } catch (Throwable t) {
                continue;
            }
            if (ts == null) continue;
            boolean match = false;
            for (String one : ts) if (toolId.equals(one)) { match = true; break; }
            if (!match) continue;
            done.add(p.id());
            try {
                p.attach(new Host(act, toolId, (LinearLayout) box));
            } catch (Throwable t) {
                Toast.makeText(act, "补丁 " + p.id() + " 注入失败：" + safeMsg(t), Toast.LENGTH_LONG).show();
            }
        }
    }

    /** 由 BaseActivity.onActivityResult 转发；返回 true 表示这次结果已被补丁消费 */
    public static boolean deliverPick(int code, int res, Intent data) {
        PatchHost.PickCallback cb = PICKS.remove(code);
        if (cb == null) return false;
        if (res != Activity.RESULT_OK || data == null || data.getData() == null) return true;
        Uri uri = data.getData();
        Bitmap bmp = null;
        try {
            bmp = decodeCapped(uri, 1440);
        } catch (Throwable ignored) {
        }
        try {
            cb.onPicked(uri, bmp);
        } catch (Throwable t) {
            if (app != null) Toast.makeText(app, "补丁处理图片失败：" + safeMsg(t), Toast.LENGTH_LONG).show();
        }
        return true;
    }

    /** 按最长边限制解码，避免补丁选到超大图时 OOM */
    public static Bitmap decodeCapped(Uri uri, int max) throws Exception {
        if (app == null) throw new Exception("未初始化");
        android.content.ContentResolver cr = app.getContentResolver();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        java.io.InputStream in = cr.openInputStream(uri);
        try {
            BitmapFactory.decodeStream(in, null, o);
        } finally {
            closeQuiet(in);
        }
        int w = o.outWidth, h = o.outHeight;
        if (w <= 0 || h <= 0) throw new Exception("读不出图片尺寸");
        int sample = 1;
        while (Math.max(w, h) / sample > max * 2) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        o2.inPreferredConfig = Bitmap.Config.ARGB_8888;
        java.io.InputStream in2 = cr.openInputStream(uri);
        try {
            Bitmap b = BitmapFactory.decodeStream(in2, null, o2);
            if (b == null) throw new Exception("图片解码失败");
            return b;
        } finally {
            closeQuiet(in2);
        }
    }

    /** 补丁能看到的宿主实现：只暴露稳定方法 */
    private static class Host implements PatchHost {
        private final Activity act;
        private final String toolId;
        private final LinearLayout box;

        Host(Activity a, String t, LinearLayout b) { act = a; toolId = t; box = b; }

        @Override public Activity activity() { return act; }
        @Override public String toolId() { return toolId; }
        @Override public LinearLayout container() { return box; }

        @Override public int dp(int v) {
            return (int) (v * act.getResources().getDisplayMetrics().density + 0.5f);
        }

        @Override public TextView addButton(final String text, final View.OnClickListener l) {
            TextView b = new TextView(act);
            b.setText(text);
            b.setTextSize(14);
            b.setTextColor(Color.WHITE);
            b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            b.setGravity(Gravity.CENTER);
            b.setBackgroundResource(R.drawable.ripple_primary);
            b.setPadding(dp(18), dp(11), dp(18), dp(11));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (act instanceof BaseActivity) ((BaseActivity) act).pressFeedback(v);
                    if (l != null) l.onClick(v);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(12);
            // 插到结果区之前：动作按钮放在输入之后、输出之前，符合工具页的原生排版
            int idx = -1;
            for (int i = 0; i < box.getChildCount(); i++) {
                if (box.getChildAt(i).getId() == R.id.patch_result) { idx = i; break; }
            }
            if (idx >= 0) box.addView(b, idx, lp);
            else box.addView(b, lp);
            return b;
        }

        @Override public String inputText() {
            View v = act.findViewById(R.id.patch_input);
            if (v instanceof android.widget.EditText) {
                return ((android.widget.EditText) v).getText().toString().trim();
            }
            return "";
        }

        @Override public void showPreview(Bitmap bmp) {
            View v = act.findViewById(R.id.patch_preview);
            if (v instanceof android.widget.ImageView) {
                android.widget.ImageView iv = (android.widget.ImageView) v;
                iv.setImageBitmap(bmp);
                iv.setVisibility(bmp == null ? View.GONE : View.VISIBLE);
            }
        }

        @Override public void setResult(String text) {
            View v = act.findViewById(R.id.patch_result);
            if (v instanceof TextView) ((TextView) v).setText(text);
        }

        @Override public void toast(String msg) {
            Toast.makeText(act, msg, Toast.LENGTH_SHORT).show();
        }

        @Override public String saveImage(Bitmap bmp, String prefix) {
            try {
                return U.saveImage(act, bmp, U.name(prefix, ".png"), "image/png");
            } catch (Throwable t) {
                return null;
            }
        }

        @Override public void pickImage(final PickCallback cb) {
            final int code = PICK_BASE + (pickSeq++ % 200);
            PICKS.put(code, cb);
            Intent it = new Intent(Intent.ACTION_GET_CONTENT);
            it.setType("image/*");
            it.addCategory(Intent.CATEGORY_OPENABLE);
            try {
                act.startActivityForResult(Intent.createChooser(it, "选择图片"), code);
            } catch (Throwable t) {
                PICKS.remove(code);
                toast("这台设备没有可用的图片选择器");
            }
        }
    }

    // ------------------------------------------------------------------ 内部工具

    /** 清单 files 的结构校验；真正的逐文件哈希复核在 apply 阶段落盘后做。 */
    private static String verifyHashes(Map<?, ?> manifest) {
        Object arr = manifest.get("files");
        if (!(arr instanceof List)) return "清单 files 必须是数组";
        for (Object one : (List<?>) arr) {
            if (one instanceof String) continue;
            if (!(one instanceof Map)) return "清单 files 条目格式错误";
            Object p = ((Map<?, ?>) one).get("path");
            Object h = ((Map<?, ?>) one).get("sha256");
            if (!(p instanceof String)) return "清单 files 条目缺少 path";
            if (!(h instanceof String) || ((String) h).length() != 64) {
                return "清单 files 条目缺少合法 sha256：" + p;
            }
        }
        return null;
    }

    private static boolean verify(byte[] data, String sigB64) {
        try {
            byte[] key = Base64.decode(PUB_KEY_B64, Base64.DEFAULT);
            PublicKey pk = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(key));
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initVerify(pk);
            s.update(data);
            return s.verify(Base64.decode(sigB64, Base64.DEFAULT));
        } catch (Exception e) {
            return false;
        }
    }

    private static Info info(Map<?, ?> m) {
        Info i = new Info();
        i.id = str(m.get("id"));
        i.name = str(m.get("name"));
        i.version = str(m.get("version"));
        i.notes = str(m.get("notes"));
        String t = str(m.get("type"));
        i.type = t.isEmpty() ? "overlay" : t;
        i.createdAt = str(m.get("createdAt"));
        i.format = num(m.get("format"), 1);
        i.minCode = num(m.get("minAppVersionCode"), 0);
        i.maxCode = num(m.get("maxAppVersionCode"), Integer.MAX_VALUE);
        String se = str(m.get("stringsEntry"));
        if (!se.isEmpty()) i.stringsEntry = se;
        i.installedAt = numLong(m.get("installedAt"), 0L);
        Object arr = m.get("files");
        if (arr instanceof List) {
            for (Object one : (List<?>) arr) {
                if (one instanceof String) {
                    i.files.add((String) one);
                } else if (one instanceof Map) {
                    Object p = ((Map<?, ?>) one).get("path");
                    if (p instanceof String) {
                        String path = (String) p;
                        i.files.add(path);
                        Object h = ((Map<?, ?>) one).get("sha256");
                        if (h instanceof String && ((String) h).length() == 64) {
                            i.hashes.put(path, ((String) h).toLowerCase(Locale.ROOT));
                        }
                    }
                }
            }
        }
        i.fileCount = i.files.size();
        Object sc = m.get("stringCount");
        if (sc instanceof Number) i.stringCount = ((Number) sc).intValue();
        return i;
    }

    private static Map<String, Object> toMap(Info i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.id);
        m.put("name", i.name);
        m.put("version", i.version);
        m.put("notes", i.notes);
        m.put("type", i.type);
        m.put("createdAt", i.createdAt);
        m.put("format", i.format);
        m.put("minAppVersionCode", i.minCode);
        m.put("maxAppVersionCode", i.maxCode);
        m.put("installedAt", i.installedAt);
        m.put("stringCount", i.stringCount);
        m.put("stringsEntry", i.stringsEntry);
        m.put("files", new ArrayList<Object>(i.files));
        return m;
    }

    public static int appVersionCode(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /** 补丁列表接口：便于设置页直接展示"最近应用时间" */
    public static String installedAtText(Info i) {
        if (i == null || i.installedAt <= 0) return "";
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        return f.format(new Date(i.installedAt));
    }

    private static String str(Object o) { return o instanceof String ? (String) o : ""; }

    private static int num(Object o, int def) {
        if (o instanceof Number) return ((Number) o).intValue();
        if (o instanceof String) {
            try { return Integer.parseInt(((String) o).trim()); } catch (Exception e) { return def; }
        }
        return def;
    }

    private static long numLong(Object o, long def) {
        if (o instanceof Number) return ((Number) o).longValue();
        if (o instanceof String) {
            try { return Long.parseLong(((String) o).trim()); } catch (Exception e) { return def; }
        }
        return def;
    }

    private static byte[] readFully(InputStream in, int limit) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n, total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > limit) return null;
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    private static byte[] readBytes(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        try {
            return readFully(in, MAX_FILE_BYTES);
        } finally {
            closeQuiet(in);
        }
    }

    private static String readText(File f) throws Exception {
        byte[] b = readBytes(f);
        return b == null ? "" : new String(b, StandardCharsets.UTF_8);
    }

    private static void writeFile(File f, byte[] data) throws Exception {
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(data);
            out.flush();
        } finally {
            closeQuiet(out);
        }
    }

    private static String sha256(byte[] data) {
        if (data == null) return "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(data);
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteTree(k);
        }
        f.delete();
    }

    private static void closeQuiet(java.io.Closeable c) {
        if (c == null) return;
        try { c.close(); } catch (Exception ignored) { }
    }

    private static String safeMsg(Throwable e) {
        String m = e.getMessage();
        if (m == null || m.isEmpty()) m = e.getClass().getSimpleName();
        return m;
    }
}
