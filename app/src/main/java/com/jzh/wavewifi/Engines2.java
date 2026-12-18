package com.jzh.wavewifi;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.pdf.PdfRenderer;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** 算子第二部分：图片与文件 */
public class Engines2 {

    static String run(Context c, Tool2.D d, String[] v, Uri uri) throws Exception {
        String op = d.op;

        // ---------------- 图片 ----------------
        if ("imgcompress".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap b = U.loadBitmap(c, uri, 2400);
            int q = (int) Math.max(10, Math.min(100, Engines.num(v.length > 0 ? v[0] : "80", 80)));
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG, q, bo);
            String p = U.saveBytes(c, bo.toByteArray(), U.name("wave_zip", ".jpg"), "image/jpeg");
            return "原图 " + b.getWidth() + "×" + b.getHeight() + "  " + U.size(bo.size())
                    + "\n已保存：" + p;
        }
        if ("imgresize".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap b = U.loadBitmap(c, uri, 4096);
            int side = (int) Math.max(64, Engines.num(v.length > 0 ? v[0] : "1080", 1080));
            int w = b.getWidth(), h = b.getHeight();
            float s = Math.min(1f, (float) side / Math.max(w, h));
            Bitmap out = Bitmap.createScaledBitmap(b, Math.max(1, (int) (w * s)), Math.max(1, (int) (h * s)), true);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            out.compress(Bitmap.CompressFormat.JPEG, 92, bo);
            String p = U.saveBytes(c, bo.toByteArray(), U.name("wave_sz", ".jpg"), "image/jpeg");
            return "原图 " + w + "×" + h + "\n输出 " + out.getWidth() + "×" + out.getHeight()
                    + "  " + U.size(bo.size()) + "\n已保存：" + p;
        }
        if ("grid9".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap b = U.loadBitmap(c, uri, 3000);
            int w = b.getWidth() / 3, h = b.getHeight() / 3;
            for (int r = 0; r < 3; r++)
                for (int col = 0; col < 3; col++) {
                    Bitmap part = Bitmap.createBitmap(b, col * w, r * h, w, h);
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    part.compress(Bitmap.CompressFormat.JPEG, 95, bo);
                    U.saveBytes(c, bo.toByteArray(), U.name("wave_9_" + (r * 3 + col + 1), ".jpg"), "image/jpeg");
                }
            return "已切 9 张，都在相册「Wave」里";
        }
        if ("watermark".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap src = U.loadBitmap(c, uri, 2400).copy(Bitmap.Config.ARGB_8888, true);
            Canvas cv = new Canvas(src);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(Color.WHITE);
            p.setTextSize(Math.max(24, src.getWidth() / 18f));
            p.setShadowLayer(6, 2, 2, Color.BLACK);
            String txt = v.length > 0 && !v[0].isEmpty() ? v[0] : "Wave";
            float tw = p.measureText(txt);
            cv.drawText(txt, src.getWidth() - tw - 40, src.getHeight() - 48, p);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            src.compress(Bitmap.CompressFormat.JPEG, 94, bo);
            U.saveBytes(c, bo.toByteArray(), U.name("wave_wm", ".jpg"), "image/jpeg");
            return "水印已加在右下角，输出 " + src.getWidth() + "×" + src.getHeight();
        }
        if ("imgcrop".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap b = U.loadBitmap(c, uri, 3000);
            double ra = Engines.num(v.length > 0 ? v[0] : "1", 1), rb = Engines.num(v.length > 1 ? v[1] : "1", 1);
            if (ra <= 0 || rb <= 0) return "比例要大于 0";
            int cw = b.getWidth(), ch = (int) (cw * rb / ra);
            if (ch > b.getHeight()) {
                ch = b.getHeight();
                cw = (int) (ch * ra / rb);
            }
            Bitmap out = Bitmap.createBitmap(b, (b.getWidth() - cw) / 2, (b.getHeight() - ch) / 2, cw, ch);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            out.compress(Bitmap.CompressFormat.JPEG, 95, bo);
            U.saveBytes(c, bo.toByteArray(), U.name("wave_crop", ".jpg"), "image/jpeg");
            return "已居中裁成 " + cw + "×" + ch;
        }
        if ("imrotate".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap b = U.loadBitmap(c, uri, 3000);
            int deg = (int) Engines.num(v.length > 0 ? v[0] : "90", 90);
            Matrix m = new Matrix();
            m.postRotate(deg);
            Bitmap out = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            out.compress(Bitmap.CompressFormat.JPEG, 95, bo);
            U.saveBytes(c, bo.toByteArray(), U.name("wave_rot", ".jpg"), "image/jpeg");
            return "已旋转 " + deg + "°，尺寸 " + out.getWidth() + "×" + out.getHeight();
        }
        if ("imgformat".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap b = U.loadBitmap(c, uri, 3000);
            String t = (v.length > 0 ? v[0] : "png").toLowerCase(Locale.US);
            Bitmap.CompressFormat f = t.contains("png") ? Bitmap.CompressFormat.PNG
                    : t.contains("webp") ? Bitmap.CompressFormat.WEBP : Bitmap.CompressFormat.JPEG;
            String ext = t.contains("png") ? ".png" : t.contains("webp") ? ".webp" : ".jpg";
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            b.compress(f, 95, bo);
            U.saveBytes(c, bo.toByteArray(), U.name("wave_fmt", ext), f == Bitmap.CompressFormat.PNG ? "image/png" : "image/jpeg");
            return "已转成 " + ext + "，" + U.size(bo.size());
        }
        if ("colorpick".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap b = U.loadBitmap(c, uri, 1200);
            StringBuilder sb = new StringBuilder("尺寸 " + b.getWidth() + "×" + b.getHeight() + "\n\n");
            int[][] pts = {{1, 1}, {1, 2}, {2, 1}, {2, 2}, {12, 12}, {12, 24}, {24, 12}, {24, 24}, {20, 20}};
            for (int[] p : pts) {
                int x = Math.min(b.getWidth() - 1, b.getWidth() * p[0] / 24);
                int y = Math.min(b.getHeight() - 1, b.getHeight() * p[1] / 24);
                int col = b.getPixel(x, y);
                sb.append(String.format("#%06X", 0xFFFFFF & col)).append("   ")
                        .append(String.format("rgb(%d,%d,%d)", Color.red(col), Color.green(col), Color.blue(col)))
                        .append("\n");
            }
            return sb.toString();
        }
        if ("palette".equals(op)) {
            int base = Color.parseColor(normHex(v.length > 0 ? v[0] : "#14367C"));
            StringBuilder sb = new StringBuilder();
            for (int i = 4; i >= 0; i--) sb.append("浅 ").append(i).append(" ").append(hex(mix(base, Color.WHITE, i / 5f))).append("\n");
            sb.append("原色 ").append(hex(base)).append("\n");
            for (int i = 1; i <= 4; i++) sb.append("深 ").append(i).append(" ").append(hex(mix(base, Color.BLACK, i / 5f))).append("\n");
            sb.append("互补 ").append(hex(comp(base)));
            return sb.toString();
        }
        if ("gradient".equals(op)) {
            int a = Color.parseColor(normHex(v.length > 0 ? v[0] : "#14367C"));
            int b = Color.parseColor(normHex(v.length > 1 ? v[1] : "#5C86DC"));
            int n = (int) Math.max(2, Math.min(12, Engines.num(v.length > 2 ? v[2] : "6", 6)));
            StringBuilder sb = new StringBuilder("linear-gradient(135deg,\n");
            for (int i = 0; i < n; i++) {
                int col = mix(a, b, i / (float) (n - 1));
                sb.append("  ").append(hex(col)).append(i < n - 1 ? ",\n" : "\n");
            }
            sb.append(");");
            return sb.toString();
        }
        if ("contrast".equals(op)) {
            int a = Color.parseColor(normHex(v.length > 0 ? v[0] : "#FFFFFF"));
            int b = Color.parseColor(normHex(v.length > 1 ? v[1] : "#101216"));
            double l1 = lum(a), l2 = lum(b);
            double hi = Math.max(l1, l2), lo = Math.min(l1, l2);
            double ratio = (hi + 0.05) / (lo + 0.05);
            String lvl = ratio >= 7 ? "AAA 正文可用" : ratio >= 4.5 ? "AA 正文可用" : ratio >= 3 ? "AA 大字可用" : "不达标";
            return String.format(Locale.US, "对比度 %.2f : 1\n%s", ratio, lvl);
        }
        if ("colorblind".equals(op)) {
            int a = Color.parseColor(normHex(v.length > 0 ? v[0] : "#B23A3A"));
            String t = v.length > 1 ? v[1].toLowerCase(Locale.US) : "deuter";
            float[] m;
            if (t.contains("prot")) m = new float[]{0.567f, 0.433f, 0, 0.558f, 0.442f, 0, 0, 0.242f, 0.758f};
            else if (t.contains("trit")) m = new float[]{0.95f, 0.05f, 0, 0, 0.433f, 0.567f, 0, 0.475f, 0.525f};
            else m = new float[]{0.625f, 0.375f, 0, 0.7f, 0.3f, 0, 0, 0.3f, 0.7f};
            int r = Color.red(a), gg = Color.green(a), bb = Color.blue(a);
            int nr = clamp255(m[0] * r + m[1] * gg + m[2] * bb);
            int ng = clamp255(m[3] * r + m[4] * gg + m[5] * bb);
            int nb = clamp255(m[6] * r + m[7] * gg + m[8] * bb);
            return "原色 " + hex(a) + "\n模拟 " + hex(Color.rgb(nr, ng, nb));
        }
        if ("exif".equals(op)) {
            if (uri == null) return "先选择一张图片";
            StringBuilder sb = new StringBuilder();
            try (java.io.InputStream in = c.getContentResolver().openInputStream(uri)) {
                android.media.ExifInterface ex = new android.media.ExifInterface(in);
                sb.append("宽度 ").append(ex.getAttribute(android.media.ExifInterface.TAG_IMAGE_WIDTH)).append("\n");
                sb.append("高度 ").append(ex.getAttribute(android.media.ExifInterface.TAG_IMAGE_LENGTH)).append("\n");
                sb.append("方向 ").append(ex.getAttribute(android.media.ExifInterface.TAG_ORIENTATION)).append("\n");
                sb.append("机型 ").append(ex.getAttribute(android.media.ExifInterface.TAG_MODEL)).append("\n");
                sb.append("厂商 ").append(ex.getAttribute(android.media.ExifInterface.TAG_MAKE)).append("\n");
                sb.append("时间 ").append(ex.getAttribute(android.media.ExifInterface.TAG_DATETIME)).append("\n");
                sb.append("光圈 ").append(ex.getAttribute(android.media.ExifInterface.TAG_F_NUMBER)).append("\n");
                sb.append("ISO  ").append(ex.getAttribute("PhotographicSensitivity"));
            }
            return sb.toString();
        }

        // ---------------- 文件 ----------------
        if ("filefp".equals(op)) {
            if (uri == null) return "先选择一个文件";
            byte[] data = U.readAll(c, uri);
            String name = U.displayName(c, uri);
            return "文件 " + name + "\n大小 " + U.size(data.length)
                    + "\nMD5 " + Codec.hash("md5", data)
                    + "\nSHA1 " + Codec.hash("sha1", data)
                    + "\nSHA256 " + Codec.hash("sha256", data);
        }
        if ("rename".equals(op)) {
            String name = v.length > 0 ? v[0] : "IMG_001.jpg";
            String rule = v.length > 1 ? v[1] : "旅行_##";
            String base = name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name;
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
            StringBuilder sb = new StringBuilder("规则预览（只生成名字，不动文件）\n\n");
            for (int i = 1; i <= 8; i++) {
                sb.append(rule.replace("#", String.valueOf(i))).append(i == 1 ? "  ← 示例" : "").append("\n");
            }
            sb.append("\n原文件：").append(base).append(ext);
            return sb.toString();
        }
        if ("bigfiles".equals(op) || "dupfiles".equals(op) || "emptydirs".equals(op) || "classify".equals(op)) {
            if (uri == null) return "先选择一个文件夹";
            List<FileItem> items = Tree.list(c, uri, 4000);
            if (items.isEmpty()) return "这个文件夹里没读到内容";
            return Tree.report(op, items);
        }
        if ("textsplit".equals(op)) {
            String s = v.length > 0 ? v[0] : "";
            String[] lines = s.split("\n");
            StringBuilder sb = new StringBuilder();
            int chunk = Math.max(1, (int) Engines.num(v.length > 1 ? v[1] : "50", 50));
            for (int i = 0; i < lines.length; i += chunk) {
                sb.append("— 第 ").append(i / chunk + 1).append(" 段（行 ").append(i + 1).append("-")
                        .append(Math.min(lines.length, i + chunk)).append("）\n");
            }
            sb.append("\n共 ").append(lines.length).append(" 行，按 ").append(chunk).append(" 行切分");
            return sb.toString();
        }
        if ("csvview".equals(op)) {
            if (uri == null) return "先选择一个 CSV 文件";
            String text = new String(U.readAll(c, uri), "UTF-8");
            return Text2.tableText(limit(text, 30));
        }
        if ("pdfbox".equals(op)) {
            if (uri == null) return "先选择一个 PDF";
            ParcelFileDescriptor fd = c.getContentResolver().openFileDescriptor(uri, "r");
            if (fd == null) return "打不开这个文件";
            PdfRenderer r = new PdfRenderer(fd);
            StringBuilder sb = new StringBuilder("共 " + r.getPageCount() + " 页\n");
            int pages = Math.min(3, r.getPageCount());
            for (int i = 0; i < pages; i++) {
                PdfRenderer.Page p = r.openPage(i);
                sb.append("第 ").append(i + 1).append(" 页 ").append(p.getWidth()).append("×").append(p.getHeight()).append("\n");
                Bitmap bmp = Bitmap.createBitmap(p.getWidth() * 2, p.getHeight() * 2, Bitmap.Config.ARGB_8888);
                Canvas cv = new Canvas(bmp);
                cv.drawColor(Color.WHITE);
                p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                p.close();
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                bmp.compress(Bitmap.CompressFormat.PNG, 100, bo);
                U.saveBytes(c, bo.toByteArray(), U.name("wave_pdf_p" + (i + 1), ".png"), "image/png");
            }
            r.close();
            fd.close();
            sb.append("\n前 ").append(pages).append(" 页已导出到相册");
            return sb.toString();
        }
        if ("img2pdf".equals(op)) {
            if (uri == null) return "先选择一张图片";
            Bitmap b = U.loadBitmap(c, uri, 2400);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG, 92, bo);
            byte[] pdf = Pdf.make(bo.toByteArray(), b.getWidth(), b.getHeight());
            String p = U.saveBytes(c, pdf, U.name("wave_img", ".pdf"), "application/pdf");
            return "已生成 PDF：" + p + "\n大小 " + U.size(pdf.length);
        }
        if ("audiotrim".equals(op)) {
            if (uri == null) return "先选择一个音频";
            double from = Engines.num(v.length > 0 ? v[0] : "0", 0);
            double to = Engines.num(v.length > 1 ? v[1] : "30", 30);
            String out = Audio2.trim(c, uri, (long) (from * 1000), (long) (to * 1000));
            return out;
        }
        if ("audiospeed".equals(op)) {
            if (uri == null) return "先选择一个音频";
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(c, uri);
            String dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String br = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);
            r.release();
            if (dur == null) return "读不到时长";
            double sec = Long.parseLong(dur) / 1000.0;
            double want = Engines.num(v.length > 0 ? v[0] : "1.25", 1.25);
            StringBuilder sb = new StringBuilder();
            sb.append("原时长 ").append(Engines.fmt2(sec)).append(" 秒");
            if (br != null) sb.append("，码率 ").append(Integer.parseInt(br) / 1000).append(" kbps");
            sb.append("\n\n倍速换算：\n");
            double[] sp = {0.5, 0.75, 1.0, 1.25, 1.5, 2.0};
            for (double x : sp)
                sb.append(String.format(Locale.US, "%.2fx → %.1f 秒%s\n", x, sec / x, Math.abs(x - want) < 0.01 ? "  ← 你要的" : ""));
            sb.append("\n重编码变速变调要音视频编解码器，本机只做时长换算；裁剪和提取元信息可以直接用");
            return sb.toString();
        }
        if ("vframes".equals(op)) {
            if (uri == null) return "先选择一个视频";
            int n = (int) Math.max(1, Math.min(9, Engines.num(v.length > 0 ? v[0] : "5", 5)));
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(c, uri);
            String dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long total = dur == null ? 0 : Long.parseLong(dur) * 1000;
            for (int i = 0; i < n; i++) {
                long t = total / (n + 1) * (i + 1);
                Bitmap f = r.getFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                if (f == null) continue;
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                f.compress(Bitmap.CompressFormat.JPEG, 92, bo);
                U.saveBytes(c, bo.toByteArray(), U.name("wave_frame" + (i + 1), ".jpg"), "image/jpeg");
            }
            r.release();
            return "已抽 " + n + " 帧，存在相册「Wave」";
        }
        if ("zippeek".equals(op)) {
            if (uri == null) return "先选择一个压缩包";
            byte[] data = U.readAll(c, uri);
            ZipInputStream z = new ZipInputStream(new java.io.ByteArrayInputStream(data));
            StringBuilder sb = new StringBuilder();
            ZipEntry e;
            int n = 0;
            while ((e = z.getNextEntry()) != null && n < 60) {
                n++;
                sb.append(e.isDirectory() ? "📁 " : "📄 ").append(e.getName())
                        .append(e.getSize() > 0 ? "  " + U.size(e.getSize()) : "").append("\n");
            }
            z.close();
            return "共 " + n + " 项（最多显示 60）\n\n" + sb;
        }

        return Engines3.run(c, d, v, uri);
    }

    /** 多张图片竖向拼接 */
    static String stitch(Context c, List<Uri> uris) throws Exception {
        if (uris == null || uris.isEmpty()) return "先选择图片（可多选）";
        List<Bitmap> bs = new ArrayList<>();
        int w = 0, h = 0;
        for (Uri u : uris) {
            Bitmap b = U.loadBitmap(c, u, 1600);
            if (b == null) continue;
            bs.add(b);
            w = Math.max(w, b.getWidth());
            h += b.getHeight();
        }
        if (bs.isEmpty()) return "没读到图片";
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        cv.drawColor(Color.WHITE);
        int y = 0;
        for (Bitmap b : bs) {
            cv.drawBitmap(b, (w - b.getWidth()) / 2f, y, null);
            y += b.getHeight();
        }
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        out.compress(Bitmap.CompressFormat.JPEG, 95, bo);
        String p = U.saveBytes(c, bo.toByteArray(), U.name("wave_stitch", ".jpg"), "image/jpeg");
        return "拼接 " + bs.size() + " 张 → " + w + "×" + h + "\n" + p;
    }

    static String normHex(String s) {
        String t = s.trim();
        if (!t.startsWith("#")) t = "#" + t;
        if (t.length() == 4) {
            t = "#" + t.charAt(1) + t.charAt(1) + t.charAt(2) + t.charAt(2) + t.charAt(3) + t.charAt(3);
        }
        return t;
    }

    static String hex(int c) {
        return String.format("#%06X", 0xFFFFFF & c);
    }

    static int mix(int a, int b, float p) {
        return Color.rgb(
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * p),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * p),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * p));
    }

    static int comp(int c) {
        return Color.rgb(255 - Color.red(c), 255 - Color.green(c), 255 - Color.blue(c));
    }

    static int clamp255(double v) {
        return (int) Math.max(0, Math.min(255, v));
    }

    static double lum(int c) {
        double[] ch = {Color.red(c) / 255.0, Color.green(c) / 255.0, Color.blue(c) / 255.0};
        for (int i = 0; i < 3; i++) ch[i] = ch[i] <= 0.03928 ? ch[i] / 12.92 : Math.pow((ch[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * ch[0] + 0.7152 * ch[1] + 0.0722 * ch[2];
    }

    static String limit(String s, int lines) {
        String[] ls = s.split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(lines, ls.length); i++) sb.append(ls[i]).append("\n");
        if (ls.length > lines) sb.append("… 共 ").append(ls.length).append(" 行");
        return sb.toString();
    }

    static class FileItem {
        String name;
        long size;
        boolean dir;

        FileItem(String n, long s, boolean d) {
            name = n;
            size = s;
            dir = d;
        }
    }

    static class Tree {
        static List<FileItem> list(Context c, Uri tree, int max) {
            List<FileItem> out = new ArrayList<>();
            try {
                String docId = android.provider.DocumentsContract.getTreeDocumentId(tree);
                Uri children = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId);
                walk(c, children, out, max, 0);
            } catch (Throwable ignored) {
            }
            return out;
        }

        private static void walk(Context c, Uri children, List<FileItem> out, int max, int depth) {
            if (out.size() >= max || depth > 3) return;
            try (android.database.Cursor cur = c.getContentResolver().query(children,
                    new String[]{"document_id", "display_name", "mime_type", "size"}, null, null, null)) {
                if (cur == null) return;
                while (cur.moveToNext() && out.size() < max) {
                    String id = cur.getString(0);
                    String name = cur.getString(1);
                    String mime = cur.getString(2);
                    long size = cur.getLong(3);
                    boolean dir = mime != null && mime.contains("directory");
                    out.add(new FileItem(name, size, dir));
                    if (dir) {
                        Uri sub = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(children, id);
                        walk(c, sub, out, max, depth + 1);
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        static String report(String op, List<FileItem> items) {
            if ("bigfiles".equals(op)) {
                List<FileItem> fs = new ArrayList<>();
                for (FileItem i : items) if (!i.dir) fs.add(i);
                fs.sort((a, b) -> Long.compare(b.size, a.size));
                StringBuilder sb = new StringBuilder("最大的文件：\n\n");
                for (int i = 0; i < Math.min(20, fs.size()); i++)
                    sb.append(U.size(fs.get(i).size)).append("  ").append(fs.get(i).name).append("\n");
                return sb.toString();
            }
            if ("dupfiles".equals(op)) {
                java.util.HashMap<Long, List<String>> map = new java.util.HashMap<>();
                for (FileItem i : items)
                    if (!i.dir && i.size > 0) {
                        List<String> l = map.get(i.size);
                        if (l == null) map.put(i.size, l = new ArrayList<>());
                        l.add(i.name);
                    }
                StringBuilder sb = new StringBuilder("大小相同的文件（重复候选）：\n\n");
                int n = 0;
                for (Long k : map.keySet()) {
                    List<String> l = map.get(k);
                    if (l.size() > 1 && n < 15) {
                        n++;
                        sb.append(U.size(k)).append("  ").append(android.text.TextUtils.join(" / ", l)).append("\n");
                    }
                }
                if (n == 0) sb.append("没发现大小重复的文件");
                return sb.toString();
            }
            if ("emptydirs".equals(op)) {
                StringBuilder sb = new StringBuilder("空文件夹：\n\n");
                int n = 0;
                for (FileItem i : items) if (i.dir && i.size <= 0) {
                    n++;
                    if (n <= 30) sb.append(i.name).append("\n");
                }
                if (n == 0) sb.append("没有空文件夹");
                return sb.toString();
            }
            java.util.HashMap<String, Integer> cnt = new java.util.HashMap<>();
            for (FileItem i : items) {
                if (i.dir) continue;
                int p = i.name.lastIndexOf('.');
                String ext = p > 0 ? i.name.substring(p + 1).toLowerCase(Locale.US) : "无后缀";
                Integer v = cnt.get(ext);
                cnt.put(ext, v == null ? 1 : v + 1);
            }
            StringBuilder sb = new StringBuilder("类型分布：\n\n");
            for (java.util.Map.Entry<String, Integer> e : cnt.entrySet())
                sb.append(e.getKey()).append("  ").append(e.getValue()).append(" 个\n");
            sb.append("\n合计 ").append(items.size()).append(" 项");
            return sb.toString();
        }
    }

    static class Pdf {
        static byte[] make(byte[] jpg, int w, int h) throws Exception {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            List<Integer> offs = new ArrayList<>();
            StringBuilder xref = new StringBuilder();
            java.io.ByteArrayOutputStream body = new java.io.ByteArrayOutputStream();
            o.write("%PDF-1.4\n".getBytes("ISO-8859-1"));
            String[] objs = new String[5];
            byte[][] streams = new byte[5][];
            objs[0] = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
            objs[1] = "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n";
            objs[2] = "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + w + " " + h
                    + "] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n";
            objs[3] = "4 0 obj\n<< /Type /XObject /Subtype /Image /Width " + w + " /Height " + h
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length " + jpg.length + " >>\nstream\n";
            streams[3] = jpg;
            String content = "q " + w + " 0 0 " + h + " 0 0 cm /Im0 Do Q";
            objs[4] = "5 0 obj\n<< /Length " + content.length() + " >>\nstream\n" + content + "\nendstream\nendobj\n";
            for (int i = 0; i < 5; i++) {
                xref.append(o.size()).append(" 00000 n \n");
                o.write(objs[i].getBytes("ISO-8859-1"));
                if (streams[i] != null) {
                    o.write(streams[i]);
                    o.write("\nendstream\nendobj\n".getBytes("ISO-8859-1"));
                }
            }
            int xrefPos = o.size();
            String x = "xref\n0 6\n0000000000 65535 f \n" + xref + "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF";
            o.write(x.getBytes("ISO-8859-1"));
            return o.toByteArray();
        }
    }

    static class Audio2 {
        static String trim(Context c, Uri uri, long fromMs, long toMs) throws Exception {
            File tmp = new File(c.getCacheDir(), "wave_trim.m4a");
            MediaExtractor ex = new MediaExtractor();
            android.content.res.AssetFileDescriptor afd = c.getContentResolver().openAssetFileDescriptor(uri, "r");
            if (afd == null) return "打不开这个文件";
            ex.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            int track = -1;
            MediaFormat fmt = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    track = i;
                    fmt = f;
                    break;
                }
            }
            if (track < 0) return "这个文件里没有音频轨";
            ex.selectTrack(track);
            ex.seekTo(Math.max(0, fromMs) * 1000, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
            MediaMuxer mx = new MediaMuxer(tmp.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int outTrack = mx.addTrack(fmt);
            mx.start();
            ByteBuffer buf = ByteBuffer.allocate(512 * 1024);
            android.media.MediaCodec.BufferInfo info = new android.media.MediaCodec.BufferInfo();
            long endUs = toMs * 1000;
            while (true) {
                int size = ex.readSampleData(buf, 0);
                if (size < 0) break;
                long pts = ex.getSampleTime();
                if (pts > endUs) break;
                info.offset = 0;
                info.size = size;
                info.presentationTimeUs = Math.max(0, pts - fromMs * 1000);
                info.flags = ex.getSampleFlags();
                mx.writeSampleData(outTrack, buf, info);
                ex.advance();
            }
            mx.stop();
            mx.release();
            ex.release();
            byte[] data = U.readFile(tmp);
            String p = U.saveBytes(c, data, U.name("wave_cut", ".m4a"), "audio/mp4");
            return "已截取 " + Engines.fmt((toMs - fromMs) / 1000.0) + " 秒\n输出 " + U.size(data.length) + "\n" + p;
        }
    }
}