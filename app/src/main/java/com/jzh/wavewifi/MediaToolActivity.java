package com.jzh.wavewifi;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.pdf.PdfRenderer;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** 100-113：压缩包、文档生成、PDF 渲染、图片处理与媒体信息。 */
public class MediaToolActivity extends BaseActivity {

    private static final int REQ_PICK = 41;
    private static final int REQ_CREATE = 42;
    private static final int REQ_TREE = 43;

    private String tool;
    private LinearLayout content;
    private TextView result;
    private EditText input;
    private List<Uri> picked = new ArrayList<>();
    private String pending = "";
    private int filterMode = 0;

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

        tip(tipOf());
        if ("107".equals(tool) || "103".equals(tool)) {
            input = new EditText(this);
            input.setHint(T.of("107".equals(tool) ? T.of("输入要写入 Word 的文本") : T.of("每块大小 MB，默认 4")));
            input.setMinLines(4);
            input.setGravity(Gravity.TOP);
            input.setTextSize(14);
            input.setPadding(dp(12), dp(10), dp(12), dp(10));
            input.setBackgroundResource(R.drawable.card);
            content.addView(input, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(140)));
        }
        buttons();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        content.addView(result, lp);
    }

    private String tipOf() {
        if ("100".equals(tool)) return T.of("选择多个文件，打包成 zip 保存到指定位置");
        if ("101".equals(tool)) return T.of("选择 zip，解压到指定文件夹（同名文件会覆盖）");
        if ("102".equals(tool)) return T.of("选择文件夹，统计总大小与前 20 大文件");
        if ("103".equals(tool)) return T.of("选择大文件，按每块大小切成多个分片");
        if ("104".equals(tool)) return T.of("选择多个文件，按顺序拼接成一个");
        if ("105".equals(tool)) return T.of("选择多个文件，逐个计算 MD5 清单");
        if ("106".equals(tool)) return T.of("选择 CSV，生成可打开的 xlsx 表格");
        if ("107".equals(tool)) return T.of("输入文本，生成 docx 文档");
        if ("108".equals(tool)) return T.of("选择 PDF，逐页渲染成 PNG 并打包");
        if ("109".equals(tool)) return T.of("选择 PDF，每页转成图片写入 docx");
        if ("110".equals(tool)) return T.of("选择图片，读取尺寸、格式与体积");
        if ("111".equals(tool)) return T.of("选择图片，提取占比最高的几种颜色");
        if ("112".equals(tool)) return T.of("选择图片，套用滤镜后另存");
        return T.of("选择音视频，读取时长、码率与分辨率");
    }

    private void tip(String s) {
        TextView t = new TextView(this);
        t.setText(T.of(s));
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text_secondary));
        t.setPadding(0, 0, 0, dp(12));
        content.addView(t);
    }

    private void buttons() {
        if ("112".equals(tool)) {
            buttonRow(T.of(T.of("选择图片")), new View.OnClickListener() {
                @Override public void onClick(View v) { pick(false, "application/*"); }
            });
            buttonRow(T.of(T.of("灰度")), new View.OnClickListener() {
                @Override public void onClick(View v) { filterMode = 0; create("image/png", "filter.png"); }
            });
            buttonRow(T.of(T.of("复古")), new View.OnClickListener() {
                @Override public void onClick(View v) { filterMode = 1; create("image/png", "filter.png"); }
            });
            buttonRow(T.of(T.of("模糊")), new View.OnClickListener() {
                @Override public void onClick(View v) { filterMode = 2; create("image/png", "filter.png"); }
            });
            buttonRow(T.of(T.of("像素化")), new View.OnClickListener() {
                @Override public void onClick(View v) { filterMode = 3; create("image/png", "filter.png"); }
            });
            return;
        }
        if (!"102".equals(tool)) {
            String label = "100".equals(tool) || "104".equals(tool) || "105".equals(tool) ? T.of(T.of("选择文件（可多选）")) : T.of(T.of("选择文件"));
            buttonRow(label, new View.OnClickListener() {
                @Override public void onClick(View v) { pick("100".equals(tool) || "104".equals(tool) || "105".equals(tool), mime()); }
            });
        }
        if ("102".equals(tool)) buttonRow(T.of(T.of("选择文件夹")), new View.OnClickListener() {
            @Override public void onClick(View v) { pickTree("size"); }
        });
        if ("103".equals(tool)) buttonRow(T.of(T.of("开始分割")), new View.OnClickListener() {
            @Override public void onClick(View v) { pickTree("split"); }
        });
        if ("107".equals(tool)) buttonRow(T.of(T.of("生成 docx")), new View.OnClickListener() {
            @Override public void onClick(View v) { create("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text.docx"); }
        });
    }

    private String mime() {
        if ("101".equals(tool)) return "application/zip";
        if ("106".equals(tool)) return "text/*";
        if ("108".equals(tool) || "109".equals(tool)) return "application/pdf";
        if ("110".equals(tool) || "111".equals(tool)) return "image/*";
        if ("113".equals(tool)) return "*/*";
        return "*/*";
    }

    private void pick(boolean multi, String mime) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(mime);
        if (multi) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(i, REQ_PICK);
        } catch (Exception e) {
            Toast.makeText(this, T.of(T.of("打不开文件选择器")), Toast.LENGTH_SHORT).show();
        }
    }

    private void pickTree(String action) {
        pending = action;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        try {
            startActivityForResult(i, REQ_TREE);
        } catch (Exception e) {
            Toast.makeText(this, T.of(T.of("打不开文件夹选择器")), Toast.LENGTH_SHORT).show();
        }
    }

    private void create(String mime, String name) {
        if ("107".equals(tool)) {
            if (input == null || input.getText().toString().trim().isEmpty()) {
                Toast.makeText(this, T.of(T.of("请输入文本")), Toast.LENGTH_SHORT).show();
                return;
            }
        } else if (picked.isEmpty()) {
            Toast.makeText(this, T.of(T.of("请先选择文件")), Toast.LENGTH_SHORT).show();
            return;
        }
        pending = "create";
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_TITLE, name);
        try {
            startActivityForResult(i, REQ_CREATE);
        } catch (Exception e) {
            Toast.makeText(this, T.of(T.of("打不开保存对话框")), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null) return;
        if (requestCode == REQ_PICK) {
            picked.clear();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++)
                    picked.add(data.getClipData().getItemAt(i).getUri());
            } else if (data.getData() != null) {
                picked.add(data.getData());
            }
            if (picked.isEmpty()) return;
            onPicked();
            return;
        }
        if (requestCode == REQ_CREATE) {
            final Uri out = data.getData();
            if (out == null) return;
            run(out, null);
            return;
        }
        if (requestCode == REQ_TREE) {
            final Uri tree = data.getData();
            if (tree == null) return;
            run(null, tree);
        }
    }

    private void onPicked() {
        if ("100".equals(tool)) { create("application/zip", "archive.zip"); return; }
        if ("101".equals(tool)) { pickTree("unzip"); return; }
        if ("103".equals(tool)) { showText(T.of(T.of("已选择文件")) + "：" + nameOf(picked.get(0)) + "\n" + T.of(T.of("请选择输出文件夹"))); return; }
        if ("104".equals(tool)) { create("application/octet-stream", "merged.bin"); return; }
        if ("105".equals(tool)) { run(null, null); return; }
        if ("106".equals(tool)) { create("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "table.xlsx"); return; }
        if ("108".equals(tool)) { create("application/zip", "pages.zip"); return; }
        if ("109".equals(tool)) { create("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "pdf.docx"); return; }
        if ("110".equals(tool) || "111".equals(tool) || "113".equals(tool)) { run(null, null); return; }
        if ("102".equals(tool)) { pickTree("size"); return; }
        showText(T.of(T.of("请先选择文件")));
    }

    private void run(final Uri out, final Uri tree) {
        result.setText(T.of(T.of("处理中…")));
        result.setVisibility(View.VISIBLE);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String text;
                try {
                    text = work(out, tree);
                } catch (Exception e) {
                    text = T.of(T.of("处理失败：")) + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                }
                final String t = text;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() { showText(t); }
                });
            }
        }).start();
    }

    private void showText(String s) {
        result.setText(s);
        result.setVisibility(View.VISIBLE);
    }

    private String work(Uri out, Uri tree) throws Exception {
        if ("100".equals(tool)) return zip(out);
        if ("101".equals(tool)) return unzip(tree);
        if ("102".equals(tool)) return treeSize(tree);
        if ("103".equals(tool)) return split(tree);
        if ("104".equals(tool)) return merge(out);
        if ("105".equals(tool)) return hashes();
        if ("106".equals(tool)) return csvXlsx(out);
        if ("107".equals(tool)) return docx(out);
        if ("108".equals(tool)) return pdfZip(out);
        if ("109".equals(tool)) return pdfDocx(out);
        if ("110".equals(tool)) return imageInfo();
        if ("111".equals(tool)) return imageColors();
        if ("112".equals(tool)) return imageFilter(out);
        return mediaInfo();
    }

    // ---------- 工具 ----------
    private String zip(Uri out) throws Exception {
        OutputStream os = getContentResolver().openOutputStream(out);
        ZipOutputStream z = new ZipOutputStream(os);
        int n = 0;
        for (Uri u : picked) {
            String name = nameOf(u);
            if (name == null) name = "file" + n;
            z.putNextEntry(new ZipEntry(name));
            InputStream in = getContentResolver().openInputStream(u);
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) z.write(buf, 0, r);
            in.close();
            z.closeEntry();
            n++;
        }
        z.close();
        os.close();
        return T.of(T.of("已压缩")) + "：" + n + " " + T.of(T.of("个文件")) + "\n" + T.of(T.of("输出")) + "：" + nameOf(out);
    }

    private String unzip(Uri tree) throws Exception {
        String rootId = DocumentsContract.getTreeDocumentId(tree);
        Uri root = DocumentsContract.buildDocumentUriUsingTree(tree, rootId);
        ZipInputStream z = new ZipInputStream(getContentResolver().openInputStream(picked.get(0)));
        ZipEntry e;
        int n = 0;
        while ((e = z.getNextEntry()) != null) {
            if (e.isDirectory()) continue;
            String name = e.getName();
            int slash = name.lastIndexOf('/');
            if (slash >= 0) name = name.substring(slash + 1);
            Uri f = DocumentsContract.createDocument(getContentResolver(), root, "application/octet-stream", name);
            OutputStream os = getContentResolver().openOutputStream(f);
            byte[] buf = new byte[8192];
            int r;
            while ((r = z.read(buf)) > 0) os.write(buf, 0, r);
            os.close();
            n++;
        }
        z.close();
        return T.of(T.of("已解压")) + "：" + n + " " + T.of(T.of("个文件"));
    }

    private String treeSize(Uri tree) throws Exception {
        String id = DocumentsContract.getTreeDocumentId(tree);
        long[] total = new long[1];
        int[] count = new int[1];
        List<String> big = new ArrayList<>();
        walk(tree, id, total, count, big, 0);
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of("总大小")) + "：").append(size(total[0])).append("\n");
        sb.append(T.of(T.of("文件数")) + "：").append(count[0]);
        return sb.toString();
    }

    private void walk(Uri tree, String docId, long[] total, int[] count, List<String> big, int depth) throws Exception {
        if (depth > 12) return;
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId);
        Cursor c = getContentResolver().query(children, new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null);
        if (c == null) return;
        while (c.moveToNext()) {
            String id = c.getString(0);
            String name = c.getString(1);
            long size = c.getLong(2);
            String mime = c.getString(3);
            if (mime != null && mime.startsWith("vnd.android.document/directory")) {
                walk(tree, id, total, count, big, depth + 1);
            } else {
                total[0] += size;
                count[0]++;
                if (size > 1024 * 1024) big.add(size(size) + "  " + name);
            }
        }
        c.close();
    }

    private String split(Uri tree) throws Exception {
        long mb = 4;
        if (input != null) {
            try { mb = Math.max(1, Math.round(Double.parseDouble(input.getText().toString().trim()))); } catch (Exception ignored) { }
        }
        InputStream in = getContentResolver().openInputStream(picked.get(0));
        long total = sizeOf(picked.get(0));
        long chunk = (long) mb * 1024 * 1024;
        String base = nameOf(picked.get(0));
        String rootId = DocumentsContract.getTreeDocumentId(tree);
        Uri root = DocumentsContract.buildDocumentUriUsingTree(tree, rootId);
        int parts = 0;
        byte[] buf = new byte[8192];
        while (true) {
            Uri f = DocumentsContract.createDocument(getContentResolver(), root, "application/octet-stream", base + ".part" + (parts + 1));
            OutputStream os = getContentResolver().openOutputStream(f);
            long written = 0;
            boolean any = false;
            while (written < chunk) {
                int r = in.read(buf, 0, (int) Math.min(buf.length, chunk - written));
                if (r <= 0) break;
                os.write(buf, 0, r);
                written += r;
                any = true;
            }
            os.close();
            if (!any) break;
            parts++;
            if (written < chunk) break;
        }
        in.close();
        return T.of(T.of("已分割")) + "：" + parts + " " + T.of(T.of("块，每块")) + " " + mb + " MB\n" + T.of(T.of("原大小")) + "：" + size(total);
    }

    private String merge(Uri out) throws Exception {
        OutputStream os = getContentResolver().openOutputStream(out);
        int n = 0;
        for (Uri u : picked) {
            InputStream in = getContentResolver().openInputStream(u);
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) os.write(buf, 0, r);
            in.close();
            n++;
        }
        os.close();
        return T.of(T.of("已合并")) + "：" + n + " " + T.of(T.of("个文件"));
    }

    private String hashes() throws Exception {
        StringBuilder sb = new StringBuilder();
        for (Uri u : picked) {
            sb.append(nameOf(u)).append("\n").append(md5(u)).append("\n\n");
        }
        return sb.toString().trim();
    }

    private String md5(Uri u) throws Exception {
        InputStream in = getContentResolver().openInputStream(u);
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
        byte[] buf = new byte[8192];
        int r;
        while ((r = in.read(buf)) > 0) md.update(buf, 0, r);
        in.close();
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format(Locale.US, "%02x", b));
        return sb.toString();
    }

    private String csvXlsx(Uri out) throws Exception {
        List<List<String>> rows = new ArrayList<>();
        InputStream in = getContentResolver().openInputStream(picked.get(0));
        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
        String line;
        while ((line = br.readLine()) != null) {
            if (line.isEmpty()) continue;
            rows.add(splitCsv(line));
        }
        br.close();
        if (rows.isEmpty()) throw new Exception(T.of(T.of("CSV 没有内容")));
        StringBuilder sheet = new StringBuilder();
        sheet.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
        for (int r = 0; r < rows.size(); r++) {
            sheet.append("<row r=\"").append(r + 1).append("\">");
            List<String> cells = rows.get(r);
            for (int c = 0; c < cells.size(); c++) {
                sheet.append("<c r=\"").append(colName(c)).append(r + 1).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(esc(cells.get(c))).append("</t></is></c>");
            }
            sheet.append("</row>");
        }
        sheet.append("</sheetData></worksheet>");
        OutputStream os = getContentResolver().openOutputStream(out);
        ZipOutputStream z = new ZipOutputStream(os);
        put(z, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>");
        put(z, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
        put(z, "xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Sheet1\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
        put(z, "xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/></Relationships>");
        put(z, "xl/worksheets/sheet1.xml", sheet.toString());
        z.close();
        os.close();
        return T.of(T.of("已生成")) + "：" + rows.size() + " " + T.of(T.of("行")) + "\n" + T.of(T.of("输出")) + "：" + nameOf(out);
    }

    private List<String> splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (q) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { sb.append('"'); i++; }
                    else q = false;
                } else sb.append(c);
            } else {
                if (c == '"') q = true;
                else if (c == ',') { out.add(sb.toString()); sb.setLength(0); }
                else sb.append(c);
            }
        }
        out.add(sb.toString());
        return out;
    }

    private String colName(int i) {
        StringBuilder sb = new StringBuilder();
        int n = i;
        do { sb.insert(0, (char) ('A' + n % 26)); n = n / 26 - 1; } while (n >= 0);
        return sb.toString();
    }

    private String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void put(ZipOutputStream z, String name, String content) throws Exception {
        z.putNextEntry(new ZipEntry(name));
        z.write(content.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }

    private String docx(Uri out) throws Exception {
        String text = input == null ? "" : input.getText().toString();
        if (text.trim().isEmpty()) throw new Exception(T.of(T.of("请输入文本")));
        StringBuilder body = new StringBuilder();
        for (String line : text.split("\n")) {
            body.append("<w:p><w:r><w:t xml:space=\"preserve\">").append(esc(line)).append("</w:t></w:r></w:p>");
        }
        OutputStream os = getContentResolver().openOutputStream(out);
        ZipOutputStream z = new ZipOutputStream(os);
        docxParts(z, body.toString(), null, null);
        z.close();
        os.close();
        return T.of(T.of("已生成")) + "：" + nameOf(out) + "\n" + T.of(T.of("段落数")) + "：" + text.split("\n").length;
    }

    private void docxParts(ZipOutputStream z, String body, List<byte[]> images, List<int[]> sizes) throws Exception {
        put(z, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Default Extension=\"png\" ContentType=\"image/png\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>");
        put(z, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>");
        String doc = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" "
                + "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\" "
                + "xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" "
                + "xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"><w:body>"
                + body + "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1134\"/></w:sectPr></w:body></w:document>";
        put(z, "word/document.xml", doc);
        if (images != null && !images.isEmpty()) {
            StringBuilder rels = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
            for (int i = 0; i < images.size(); i++) {
                rels.append("<Relationship Id=\"rId").append(i + 1).append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/image")
                        .append(i + 1).append(".png\"/>");
                z.putNextEntry(new ZipEntry("word/media/image" + (i + 1) + ".png"));
                z.write(images.get(i));
                z.closeEntry();
            }
            rels.append("</Relationships>");
            put(z, "word/_rels/document.xml.rels", rels.toString());
        }
    }

    private String pdfZip(Uri out) throws Exception {
        ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(picked.get(0), "r");
        if (pfd == null) throw new Exception(T.of(T.of("打不开 PDF")));
        PdfRenderer r = new PdfRenderer(pfd);
        int pages = r.getPageCount();
        OutputStream os = getContentResolver().openOutputStream(out);
        ZipOutputStream z = new ZipOutputStream(os);
        for (int i = 0; i < pages; i++) {
            PdfRenderer.Page p = r.openPage(i);
            Bitmap b = Bitmap.createBitmap(p.getWidth() * 2, p.getHeight() * 2, Bitmap.Config.ARGB_8888);
            b.eraseColor(Color.WHITE);
            p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            p.close();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.PNG, 100, bo);
            b.recycle();
            z.putNextEntry(new ZipEntry("page-" + (i + 1) + ".png"));
            z.write(bo.toByteArray());
            z.closeEntry();
        }
        z.close();
        os.close();
        r.close();
        pfd.close();
        return T.of(T.of("已渲染")) + "：" + pages + " " + T.of(T.of("页")) + "\n" + T.of(T.of("输出")) + "：" + nameOf(out);
    }

    private String pdfDocx(Uri out) throws Exception {
        ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(picked.get(0), "r");
        if (pfd == null) throw new Exception(T.of(T.of("打不开 PDF")));
        PdfRenderer r = new PdfRenderer(pfd);
        int pages = r.getPageCount();
        List<byte[]> imgs = new ArrayList<>();
        List<int[]> dims = new ArrayList<>();
        for (int i = 0; i < pages; i++) {
            PdfRenderer.Page p = r.openPage(i);
            Bitmap b = Bitmap.createBitmap(p.getWidth() * 2, p.getHeight() * 2, Bitmap.Config.ARGB_8888);
            b.eraseColor(Color.WHITE);
            p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            int w = b.getWidth(), h = b.getHeight();
            p.close();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.PNG, 100, bo);
            b.recycle();
            imgs.add(bo.toByteArray());
            dims.add(new int[]{w, h});
        }
        r.close();
        pfd.close();
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < imgs.size(); i++) {
            int w = imgs.get(i).length > 0 ? dims.get(i)[0] : 1;
            int h = dims.get(i).length > 0 ? dims.get(i)[1] : 1;
            long cx = (long) 6.0 * 914400;
            long cy = cx * h / Math.max(1, w);
            body.append("<w:p><w:r><w:drawing><wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\"><wp:extent cx=\"")
                    .append(cx).append("\" cy=\"").append(cy).append("\"/><wp:docPr id=\"").append(i + 1)
                    .append("\" name=\"Pic").append(i + 1).append("\"/><a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"><pic:pic><pic:nvPicPr><pic:cNvPr id=\"")
                    .append(i + 1).append("\" name=\"image").append(i + 1).append(".png\"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed=\"rId")
                    .append(i + 1).append("\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"")
                    .append(cx).append("\" cy=\"").append(cy).append("\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>");
        }
        OutputStream os = getContentResolver().openOutputStream(out);
        ZipOutputStream z = new ZipOutputStream(os);
        docxParts(z, body.toString(), imgs, dims);
        z.close();
        os.close();
        return T.of(T.of("已生成")) + "：" + pages + " " + T.of(T.of("页")) + "\n" + T.of(T.of("输出")) + "：" + nameOf(out);
    }

    private String imageInfo() throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        InputStream in = getContentResolver().openInputStream(picked.get(0));
        BitmapFactory.decodeStream(in, null, o);
        in.close();
        long size = sizeOf(picked.get(0));
        return T.of(T.of("尺寸")) + "：" + o.outWidth + " × " + o.outHeight + " px\n"
                + T.of(T.of("格式")) + "：" + (o.outMimeType == null ? T.of(T.of("未知")) : o.outMimeType) + "\n"
                + T.of(T.of("体积")) + "：" + size(size) + "\n"
                + T.of(T.of("百万像素")) + "：" + String.format(Locale.US, "%.1f", o.outWidth * (double) o.outHeight / 1000000) + " MP";
    }

    private String imageColors() throws Exception {
        InputStream in = getContentResolver().openInputStream(picked.get(0));
        Bitmap b = BitmapFactory.decodeStream(in);
        in.close();
        if (b == null) throw new Exception(T.of(T.of("读不到图片")));
        int w = 32, h = 32;
        Bitmap small = Bitmap.createScaledBitmap(b, w, h, true);
        Map<Integer, Integer> map = new HashMap<>();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = small.getPixel(x, y);
                int key = ((c >> 20) & 0xF) << 8 | ((c >> 12) & 0xF) << 4 | ((c >> 4) & 0xF);
                Integer n = map.get(key);
                map.put(key, n == null ? 1 : n + 1);
            }
        }
        List<Map.Entry<Integer, Integer>> list = new ArrayList<>(map.entrySet());
        java.util.Collections.sort(list, new java.util.Comparator<Map.Entry<Integer, Integer>>() {
            @Override public int compare(Map.Entry<Integer, Integer> a, Map.Entry<Integer, Integer> b2) {
                return b2.getValue() - a.getValue();
            }
        });
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(6, list.size()); i++) {
            int key = list.get(i).getKey();
            int r = ((key >> 8) & 0xF) * 17, g = ((key >> 4) & 0xF) * 17, bl = (key & 0xF) * 17;
            int pct = list.get(i).getValue() * 100 / (w * h);
            sb.append(String.format(Locale.US, "#%02X%02X%02X", r, g, bl)).append("   ").append(pct).append("%\n");
        }
        return sb.toString().trim();
    }

    private String imageFilter(Uri out) throws Exception {
        InputStream in = getContentResolver().openInputStream(picked.get(0));
        Bitmap src = BitmapFactory.decodeStream(in);
        in.close();
        if (src == null) throw new Exception(T.of(T.of("读不到图片")));
        int w = src.getWidth(), h = src.getHeight();
        Bitmap dst = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        if (filterMode == 0) {
            for (int i = 0; i < px.length; i++) {
                int c = px[i];
                int g = (int) (Color.red(c) * 0.299 + Color.green(c) * 0.587 + Color.blue(c) * 0.114);
                px[i] = Color.rgb(g, g, g);
            }
        } else if (filterMode == 1) {
            for (int i = 0; i < px.length; i++) {
                int c = px[i];
                int r = Math.min(255, (int) (Color.red(c) * 1.1 + 20));
                int g = Math.min(255, (int) (Color.green(c) * 1.05 + 10));
                int b = Math.min(255, (int) (Color.blue(c) * 0.85));
                px[i] = Color.rgb(r, g, b);
            }
        } else if (filterMode == 2) {
            int[] tmp = new int[px.length];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int r = 0, g = 0, b = 0, n = 0;
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            int yy = y + dy, xx = x + dx;
                            if (yy < 0 || yy >= h || xx < 0 || xx >= w) continue;
                            int c = px[yy * w + xx];
                            r += Color.red(c); g += Color.green(c); b += Color.blue(c); n++;
                        }
                    }
                    tmp[y * w + x] = Color.rgb(r / n, g / n, b / n);
                }
            }
            System.arraycopy(tmp, 0, px, 0, px.length);
        } else {
            int block = Math.max(6, w / 80);
            for (int y = 0; y < h; y += block) {
                for (int x = 0; x < w; x += block) {
                    int c = px[Math.min(h - 1, y) * w + Math.min(w - 1, x)];
                    for (int dy = 0; dy < block && y + dy < h; dy++)
                        for (int dx = 0; dx < block && x + dx < w; dx++)
                            px[(y + dy) * w + x + dx] = c;
                }
            }
        }
        dst.setPixels(px, 0, w, 0, 0, w, h);
        OutputStream os = getContentResolver().openOutputStream(out);
        dst.compress(Bitmap.CompressFormat.PNG, 100, os);
        os.close();
        int sw = src.getWidth(), sh = src.getHeight();
        src.recycle();
        dst.recycle();
        return T.of(T.of("已完成")) + "：" + sw + " × " + sh + " px\n" + T.of(T.of("输出")) + "：" + nameOf(out);
    }

    private String mediaInfo() throws Exception {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        r.setDataSource(this, picked.get(0));
        String dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
        String bw = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
        String w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
        String h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
        String mime = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE);
        String hasAudio = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO);
        String hasVideo = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO);
        r.release();
        StringBuilder sb = new StringBuilder();
        if (dur != null) {
            long ms = Long.parseLong(dur);
            sb.append(T.of(T.of("时长")) + "：").append(String.format(Locale.US, "%d:%02d", ms / 60000, (ms / 1000) % 60)).append("\n");
        }
        if (bw != null) sb.append(T.of(T.of("码率")) + "：").append(String.format(Locale.US, "%.2f Mbps", Long.parseLong(bw) / 1000000.0)).append("\n");
        if (w != null && h != null) sb.append(T.of(T.of("分辨率")) + "：").append(w).append(" × ").append(h).append("\n");
        if (mime != null) sb.append(T.of(T.of("格式")) + "：").append(mime).append("\n");
        sb.append(T.of(T.of("含视频")) + "：").append("yes".equals(hasVideo) ? T.of(T.of("是")) : T.of(T.of("否"))).append("\n");
        sb.append(T.of(T.of("含音频")) + "：").append("yes".equals(hasAudio) ? T.of(T.of("是")) : T.of(T.of("否"))).append("\n");
        sb.append(T.of(T.of("体积")) + "：").append(size(sizeOf(picked.get(0))));
        return sb.toString();
    }

    // ---------- 辅助 ----------
    private long sizeOf(Uri u) {
        Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.SIZE}, null, null, null);
        if (c != null) {
            long v = c.moveToFirst() ? c.getLong(0) : 0;
            c.close();
            return v;
        }
        return 0;
    }

    private String nameOf(Uri u) {
        if (u == null) return "";
        Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
        if (c != null) {
            String v = c.moveToFirst() ? c.getString(0) : null;
            c.close();
            if (v != null) return v;
        }
        String s = u.getLastPathSegment();
        return s == null ? "" : s;
    }

    private String size(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024);
        return String.format(Locale.US, "%.2f GB", bytes / 1024.0 / 1024 / 1024);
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
        lp.bottomMargin = dp(8);
        content.addView(row, lp);
    }
}
