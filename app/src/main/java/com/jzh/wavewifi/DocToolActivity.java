package com.jzh.wavewifi;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** 文档类工具：71 Word→文本 / 72 Word→Markdown / 73 Excel→CSV / 74 EPUB→TXT / 76 PDF 体检 / 77 RTF→文本 / 80 文件类型。 */
public class DocToolActivity extends BaseActivity {

    private static final int REQ_FILE = 31;

    private String tool;
    private LinearLayout content;
    private TextView result;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tool);
        padSystemBars(R.id.root);
        tool = getIntent().getStringExtra("tool");
        content = findViewById(R.id.content);
        Tools.Def d = Tools.find(tool);
        ((TextView) findViewById(R.id.header_title)).setText(d == null ? "" : Tools.title(this, d));
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { closePage(); }
        });

        result = new TextView(this);
        result.setId(R.id.patch_result);
        result.setTextSize(13);
        result.setTextColor(getResources().getColor(R.color.text));
        result.setTextIsSelectable(true);
        result.setVisibility(View.GONE);
        result.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (result != null) result.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        result.setPadding(dp(14), dp(12), dp(14), dp(12));
        result.setBackgroundResource(R.drawable.card);
        result.setVisibility(View.GONE);
        result.setTypeface(Typeface.MONOSPACE);

        tip(tipOf(tool));
        buttonRow(T.of(T.of("选择文件")), new View.OnClickListener() {
            @Override
            public void onClick(View v) { pick(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        content.addView(result, lp);
    }

    private String tipOf(String id) {
        if ("71".equals(id)) return T.of("选择 .docx 文件，本地解析正文，不上传");
        if ("72".equals(id)) return T.of("选择 .docx 文件，转成 Markdown：标题、加粗、列表尽量还原");
        if ("73".equals(id)) return T.of("选择 .xlsx 文件，导出首个工作表的 CSV 文本");
        if ("74".equals(id)) return T.of("选择 .epub 电子书，按章顺序提取纯文本");
        if ("76".equals(id)) return T.of("选择 .pdf 文件，读取页数、页面尺寸与加密状态");
        if ("77".equals(id)) return T.of("选择 .rtf 文件，去掉控制符取正文");
        return T.of("选择任意文件，读取文件头判断真实格式");
    }

    private void tip(String s) {
        TextView t = new TextView(this);
        t.setText(T.of(s));
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text_secondary));
        t.setPadding(0, 0, 0, dp(12));
        content.addView(t);
    }

    private void buttonRow(String label, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextSize(14);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundResource(R.drawable.ripple_primary);
        b.setPadding(dp(18), dp(11), dp(18), dp(11));
        b.setOnClickListener(l);
        row.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        content.addView(row, lp);
    }

    private void pick() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        String mime = mimeOf(tool);
        if (mime != null) i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{mime});
        try {
            startActivityForResult(i, REQ_FILE);
        } catch (Exception e) {
            Toast.makeText(this, T.of(T.of("打不开文件选择器")), Toast.LENGTH_SHORT).show();
        }
    }

    private String mimeOf(String id) {
        if ("71".equals(id) || "72".equals(id)) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if ("73".equals(id)) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if ("74".equals(id)) return "application/epub+zip";
        if ("76".equals(id)) return "application/pdf";
        if ("77".equals(id)) return "application/rtf";
        return null;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_FILE || resultCode != Activity.RESULT_OK || data == null) return;
        final Uri u = data.getData();
        if (u == null) return;
        result.setText(T.of(T.of("解析中…")));
        result.setVisibility(View.VISIBLE);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String out;
                try {
                    out = parse(u);
                } catch (Exception e) {
                    out = T.of(T.of("解析失败：")) + e.getMessage();
                }
                final String text = out;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        result.setText(text);
                        result.setVisibility(View.VISIBLE);
                    }
                });
            }
        }).start();
    }

    private String parse(Uri u) throws Exception {
        if ("71".equals(tool)) return docxText(u);
        if ("72".equals(tool)) return docxMd(u);
        if ("73".equals(tool)) return xlsxCsv(u);
        if ("74".equals(tool)) return epubText(u);
        if ("76".equals(tool)) return pdfInfo(u);
        if ("77".equals(tool)) return rtfText(u);
        return fileType(u);
    }

    // ---------- IO ----------
    private InputStream open(Uri u) throws Exception { return getContentResolver().openInputStream(u); }

    private byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return bo.toByteArray();
    }

    private byte[] zipEntry(Uri u, String name) throws Exception {
        InputStream in = open(u);
        ZipInputStream z = new ZipInputStream(in);
        ZipEntry e;
        while ((e = z.getNextEntry()) != null) {
            String n = e.getName();
            if (n.equalsIgnoreCase(name) || (name.endsWith("/") && n.startsWith(name))) {
                byte[] b = readAll(z);
                z.close();
                in.close();
                return b;
            }
        }
        z.close();
        in.close();
        return null;
    }

    private List<String> zipNames(Uri u, String suffix) throws Exception {
        List<String> names = new ArrayList<>();
        InputStream in = open(u);
        ZipInputStream z = new ZipInputStream(in);
        ZipEntry e;
        while ((e = z.getNextEntry()) != null) {
            if (e.getName().toLowerCase().endsWith(suffix)) names.add(e.getName());
        }
        z.close();
        in.close();
        return names;
    }

    // ---------- 71 / 72 docx ----------
    private String docxXml(Uri u) throws Exception {
        byte[] b = zipEntry(u, "word/document.xml");
        if (b == null) throw new Exception(T.of(T.of("不是标准的 .docx 文件")));
        return new String(b, StandardCharsets.UTF_8);
    }

    private String docxText(Uri u) throws Exception {
        String xml = docxXml(u);
        String s = xml.replaceAll("<w:tab[^>]*/>", "\t")
                .replaceAll("<w:br[^>]*/>", "\n")
                .replaceAll("<w:cr[^>]*/>", "\n")
                .replaceAll("</w:p>", "\n")
                .replaceAll("<[^>]+>", "");
        s = unescape(s).replaceAll("[\\t ]+\\n", "\n").replaceAll("\\n{3,}", "\n\n");
        return s.trim();
    }

    private String docxMd(Uri u) throws Exception {
        String xml = docxXml(u);
        StringBuilder sb = new StringBuilder();
        String[] paras = xml.split("</w:p>");
        for (String p : paras) {
            String text = unescape(p.replaceAll("<w:tab[^>]*/>", "\t").replaceAll("<[^>]+>", "")).trim();
            if (text.isEmpty()) continue;
            int level = 0;
            String ps = null;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("w:pStyle w:val=\"([^\"]+)\"").matcher(p);
            if (m.find()) ps = m.group(1);
            if (ps != null) {
                if (ps.matches("(?i).*heading\\s*([1-6]).*")) {
                    java.util.regex.Matcher h = java.util.regex.Pattern.compile("(?i)heading\\s*([1-6])").matcher(ps);
                    if (h.find()) level = Integer.parseInt(h.group(1));
                } else if (ps.matches("(?i)heading([1-6])")) {
                    level = Integer.parseInt(ps.replaceAll("(?i)heading", ""));
                }
            }
            boolean bold = p.contains("<w:b/>") || p.contains("<w:b w:val=\"1\"") || p.contains("<w:b w:val=\"true\"");
            boolean list = p.contains("<w:numPr>") || p.contains("w:numPr");
            StringBuilder line = new StringBuilder();
            if (level > 0) {
                for (int i = 0; i < level; i++) line.append('#');
                line.append(' ');
            } else if (list) line.append("- ");
            if (bold && level == 0) line.append("**").append(text).append("**");
            else line.append(text);
            sb.append(line).append("\n\n");
        }
        return sb.toString().trim();
    }

    private static String unescape(String s) {
        return s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&apos;", "'").replace("&amp;", "&");
    }

    // ---------- 73 xlsx ----------
    private String xlsxCsv(Uri u) throws Exception {
        List<String> shared = new ArrayList<>();
        byte[] ss = zipEntry(u, "xl/sharedStrings.xml");
        if (ss != null) {
            String x = new String(ss, StandardCharsets.UTF_8);
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?s)<si>(.*?)</si>").matcher(x);
            while (m.find()) {
                StringBuilder t = new StringBuilder();
                java.util.regex.Matcher tm = java.util.regex.Pattern.compile("(?s)<t[^>]*>(.*?)</t>").matcher(m.group(1));
                while (tm.find()) t.append(unescape(tm.group(1)));
                shared.add(t.toString());
            }
        }
        String sheetName = "xl/worksheets/sheet1.xml";
        byte[] sh = zipEntry(u, sheetName);
        if (sh == null) {
            List<String> names = zipNames(u, ".xml");
            for (String n : names) if (n.startsWith("xl/worksheets/")) { sheetName = n; break; }
            sh = zipEntry(u, sheetName);
        }
        if (sh == null) throw new Exception(T.of(T.of("找不到工作表数据")));
        String xml = new String(sh, StandardCharsets.UTF_8);
        StringBuilder out = new StringBuilder();
        java.util.regex.Matcher rows = java.util.regex.Pattern.compile("(?s)<row[^>]*>(.*?)</row>").matcher(xml);
        while (rows.find()) {
            String rowXml = rows.group(1);
            StringBuilder line = new StringBuilder();
            int col = 0;
            java.util.regex.Matcher cm = java.util.regex.Pattern.compile("(?s)<c ([^>]*)>(.*?)</c>").matcher(rowXml);
            while (cm.find()) {
                String attr = cm.group(1);
                String body = cm.group(2);
                java.util.regex.Matcher rm = java.util.regex.Pattern.compile("r=\"([A-Z]+)\\d+\"").matcher(attr);
                if (rm.find()) {
                    int target = colIndex(rm.group(1));
                    while (col < target) { line.append(','); col++; }
                }
                String v = "";
                java.util.regex.Matcher vm = java.util.regex.Pattern.compile("(?s)<v>(.*?)</v>").matcher(body);
                java.util.regex.Matcher is = java.util.regex.Pattern.compile("(?s)<t[^>]*>(.*?)</t>").matcher(body);
                if (attr.contains("t=\"s\"") && vm.find()) {
                    int idx = (int) Double.parseDouble(vm.group(1));
                    v = idx >= 0 && idx < shared.size() ? shared.get(idx) : "";
                } else if (is.find()) {
                    v = unescape(is.group(1));
                } else if (vm.find()) {
                    v = vm.group(1);
                }
                if (v.contains(",") || v.contains("\"") || v.contains("\n"))
                    v = "\"" + v.replace("\"", "\"\"") + "\"";
                if (col > 0) line.append(',');
                line.append(v);
                col++;
            }
            out.append(line).append('\n');
        }
        return out.toString().trim();
    }

    private int colIndex(String letters) {
        int n = 0;
        for (char c : letters.toCharArray()) n = n * 26 + (c - 'A' + 1);
        return n - 1;
    }

    // ---------- 74 epub ----------
    private String epubText(Uri u) throws Exception {
        StringBuilder sb = new StringBuilder();
        List<String> names = zipNames(u, ".xhtml");
        names.addAll(zipNames(u, ".html"));
        names.addAll(zipNames(u, ".htm"));
        if (names.isEmpty()) throw new Exception(T.of(T.of("不是标准的 .epub 文件")));
        java.util.Collections.sort(names);
        for (String n : names) {
            byte[] b = zipEntry(u, n);
            if (b == null) continue;
            String html = new String(b, StandardCharsets.UTF_8);
            String text = html.replaceAll("(?is)<script.*?</script>", "")
                    .replaceAll("(?is)<style.*?</style>", "")
                    .replaceAll("(?i)<br\\s*/?>", "\n")
                    .replaceAll("(?i)</p>", "\n\n")
                    .replaceAll("(?i)<h[1-6][^>]*>", "\n\n")
                    .replaceAll("<[^>]+>", "");
            text = unescape(text).replaceAll("[\\t ]+\\n", "\n").replaceAll("\\n{3,}", "\n\n").trim();
            if (!text.isEmpty()) sb.append(text).append("\n\n");
        }
        return sb.toString().trim();
    }

    // ---------- 76 pdf ----------
    private String pdfInfo(Uri u) throws Exception {
        byte[] b = readAll(open(u));
        String s = new String(b, StandardCharsets.ISO_8859_1);
        StringBuilder sb = new StringBuilder();
        java.util.regex.Matcher v = java.util.regex.Pattern.compile("%PDF-(\\d\\.\\d)").matcher(s);
        sb.append(T.of(T.of("版本")) + "：").append(v.find() ? "PDF " + v.group(1) : T.of(T.of("未知"))).append("\n");
        int pages = 0;
        java.util.regex.Matcher pm = java.util.regex.Pattern.compile("/Type\\s*/Page[^s]").matcher(s);
        while (pm.find()) pages++;
        if (pages == 0) {
            java.util.regex.Matcher cnt = java.util.regex.Pattern.compile("/Count\\s+(\\d+)").matcher(s);
            if (cnt.find()) pages = Integer.parseInt(cnt.group(1));
        }
        sb.append(T.of(T.of("页数")) + "：").append(pages).append("\n");
        java.util.regex.Matcher mb = java.util.regex.Pattern.compile("/MediaBox\\s*\\[\\s*([\\d\\.]+)\\s+([\\d\\.]+)\\s+([\\d\\.]+)\\s+([\\d\\.]+)").matcher(s);
        if (mb.find()) {
            double w = Double.parseDouble(mb.group(3)) - Double.parseDouble(mb.group(1));
            double h = Double.parseDouble(mb.group(4)) - Double.parseDouble(mb.group(2));
            double wmm = w / 72 * 25.4, hmm = h / 72 * 25.4;
            sb.append(T.of(T.of("页面尺寸")) + "：").append(String.format(java.util.Locale.US, "%.0f × %.0f pt", w, h))
                    .append(String.format(java.util.Locale.US, "（%.0f × %.0f mm）", wmm, hmm)).append("\n");
            String paper = Math.abs(wmm - 210) < 6 && Math.abs(hmm - 297) < 6 ? "A4" : Math.abs(wmm - 297) < 6 && Math.abs(hmm - 420) < 6 ? "A3" : T.of(T.of("自定义"));
            sb.append(T.of(T.of("纸张")) + "：").append(paper).append("\n");
        }
        sb.append(T.of(T.of("加密")) + "：").append(s.contains("/Encrypt") ? T.of(T.of("是（可能打不开）")) : T.of(T.of("否"))).append("\n");
        sb.append(T.of(T.of("体积")) + "：").append(String.format(java.util.Locale.US, "%.1f", b.length / 1024.0)).append(" KB");
        return sb.toString();
    }

    // ---------- 77 rtf ----------
    private String rtfText(Uri u) throws Exception {
        String raw = new String(readAll(open(u)), StandardCharsets.ISO_8859_1);
        StringBuilder sb = new StringBuilder();
        StringBuilder hexBuf = new StringBuilder();
        int depth = 0;
        boolean skip = false;
        int skipDepth = 0;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '{') {
                depth++;
                if (!skip && i + 1 < raw.length() && raw.charAt(i + 1) == '*') {
                    skip = true;
                    skipDepth = depth;
                    i++;
                }
                continue;
            }
            if (c == '}') {
                flushHex(sb, hexBuf);
                if (skip && depth == skipDepth) skip = false;
                depth--;
                continue;
            }
            if (skip) continue;
            if (c == '\\') {
                if (i + 1 >= raw.length()) break;
                char n = raw.charAt(i + 1);
                if (n == '\'') {
                    if (i + 3 < raw.length()) {
                        try {
                            hexBuf.append((char) Integer.parseInt(raw.substring(i + 2, i + 4), 16));
                        } catch (Exception ignored) { }
                        i += 3;
                    }
                    continue;
                }
                if (n == '\\' || n == '{' || n == '}') { sb.append(n); i++; continue; }
                if (Character.isLetter(n)) {
                    int j = i + 1;
                    StringBuilder word = new StringBuilder();
                    while (j < raw.length() && Character.isLetter(raw.charAt(j))) word.append(raw.charAt(j++));
                    while (j < raw.length() && (Character.isDigit(raw.charAt(j)) || raw.charAt(j) == '-')) j++;
                    String w = word.toString();
                    if ("par".equals(w) || "line".equals(w)) { flushHex(sb, hexBuf); sb.append('\n'); }
                    else if ("tab".equals(w)) sb.append('\t');
                    else if ("u".equals(w)) {
                        int st = i + 2 + w.length();
                        int en = st;
                        while (en < raw.length() && (Character.isDigit(raw.charAt(en)) || raw.charAt(en) == '-')) en++;
                        try {
                            int cp = Integer.parseInt(raw.substring(st, en));
                            if (cp < 0) cp += 65536;
                            sb.append((char) cp);
                        } catch (Exception ignored) { }
                        j = en;
                        if (j < raw.length() && raw.charAt(j) == ' ') j++;
                        i = j - 1;
                        continue;
                    }
                    if (j < raw.length() && raw.charAt(j) == ' ') j++;
                    i = j - 1;
                    continue;
                }
                i++;
                continue;
            }
            if (c == '\n' || c == '\r') continue;
            flushHex(sb, hexBuf);
            sb.append(c);
        }
        flushHex(sb, hexBuf);
        return sb.toString().replaceAll("\n{3,}", "\n\n").trim();
    }

    private void flushHex(StringBuilder sb, StringBuilder hexBuf) {
        if (hexBuf.length() == 0) return;
        byte[] bytes = new byte[hexBuf.length()];
        for (int k = 0; k < hexBuf.length(); k++) bytes[k] = (byte) hexBuf.charAt(k);
        String txt;
        try {
            txt = new String(bytes, Charset.forName("GBK"));
        } catch (Exception e) {
            txt = new String(bytes, StandardCharsets.ISO_8859_1);
        }
        sb.append(txt);
        hexBuf.setLength(0);
    }

    // ---------- 80 文件类型 ----------
    private String fileType(Uri u) throws Exception {
        InputStream in = open(u);
        byte[] head = new byte[64];
        int n = in.read(head);
        in.close();
        if (n <= 0) throw new Exception(T.of(T.of("读不到文件内容")));
        String hex = "";
        for (int i = 0; i < Math.min(n, 16); i++) hex += String.format(java.util.Locale.US, "%02X", head[i]);
        String name = T.of("未知");
        String desc = "";
        if (hex.startsWith("25504446")) { name = "PDF"; desc = T.of("文档"); }
        else if (hex.startsWith("504B0304")) { name = "ZIP"; desc = T.of("压缩包 / Office 文档 / APK"); }
        else if (hex.startsWith("89504E47")) { name = "PNG"; desc = T.of("图片"); }
        else if (hex.startsWith("FFD8FF")) { name = "JPEG"; desc = T.of("图片"); }
        else if (hex.startsWith("47494638")) { name = "GIF"; desc = T.of("图片"); }
        else if (hex.startsWith("52494646")) { name = "RIFF"; desc = "WEBP / WAV / AVI"; }
        else if (hex.startsWith("52617221")) { name = "RAR"; desc = T.of("压缩包"); }
        else if (hex.startsWith("377ABCAF")) { name = "7Z"; desc = T.of("压缩包"); }
        else if (hex.startsWith("000001BA") || hex.startsWith("000001B3")) { name = "MPEG"; desc = T.of("视频"); }
        else if (hex.startsWith("494433") || hex.startsWith("FFFB")) { name = "MP3"; desc = T.of("音频"); }
        else if (hex.startsWith("4F676753")) { name = "OGG"; desc = T.of("音频 / 视频"); }
        else if (hex.startsWith("664C6143")) { name = "FLAC"; desc = T.of("音频"); }
        else if (hex.startsWith("7F454C46")) { name = "ELF"; desc = T.of("Linux 可执行文件"); }
        else if (hex.startsWith("6465780A")) { name = "DEX"; desc = T.of("Android 字节码"); }
        else if (hex.contains("66747970")) { name = "MP4"; desc = T.of("视频 / HEIC"); }
        else if (hex.startsWith("D0CF11E0")) { name = "OLE2"; desc = T.of("旧版 Office（.doc/.xls）"); }
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of("类型")) + "：").append(name).append("\n");
        sb.append(T.of(T.of("说明")) + "：").append(desc).append("\n");
        sb.append(T.of(T.of("文件头")) + "：").append(hex.substring(0, Math.min(hex.length(), 32))).append("\n");
        sb.append(T.of(T.of("体积")) + "：").append(String.format(java.util.Locale.US, "%.1f", readAll(open(u)).length / 1024.0)).append(" KB");
        return sb.toString();
    }
}
