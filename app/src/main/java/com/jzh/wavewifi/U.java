package com.jzh.wavewifi;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/** 各工具共用的小工具方法 */
public class U {

    public static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    public static void copy(Context c, String s) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Wave", s));
        toast(c, "已复制");
    }

    public static String size(long b) {
        if (b < 1024) return b + " B";
        if (b < 1048576) return String.format(Locale.CHINA, "%.1f KB", b / 1024.0);
        if (b < 1073741824L) return String.format(Locale.CHINA, "%.1f MB", b / 1048576.0);
        return String.format(Locale.CHINA, "%.2f GB", b / 1073741824.0);
    }

    public static Bitmap loadBitmap(Context c, Uri uri) {
        return loadBitmap(c, uri, 2048);
    }

    public static Bitmap loadBitmap(Context c, Uri uri, int maxSide) {
        try {
            InputStream in = c.getContentResolver().openInputStream(uri);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int scale = 1;
            int big = Math.max(o.outWidth, o.outHeight);
            while (big / scale > maxSide) scale *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = scale;
            in = c.getContentResolver().openInputStream(uri);
            Bitmap b = BitmapFactory.decodeStream(in, null, o2);
            in.close();
            return b;
        } catch (Exception e) {
            return null;
        }
    }

    /** 保存图片到相簿 Pictures/Wave，返回可读路径或 null */
    public static String saveImage(Context c, Bitmap bmp, String name, String mime) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver r = c.getContentResolver();
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wave");
                v.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (u == null) return null;
                OutputStream os = r.openOutputStream(u);
                if (mime.contains("png")) bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                else if (mime.contains("webp")) bmp.compress(Bitmap.CompressFormat.WEBP, 85, os);
                else bmp.compress(Bitmap.CompressFormat.JPEG, 92, os);
                os.close();
                v.clear();
                v.put(MediaStore.MediaColumns.IS_PENDING, 0);
                r.update(u, v, null, null);
                return "相簿/Pictures/Wave/" + name;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Wave");
            if (!dir.exists() && !dir.mkdirs()) return null;
            File f = new File(dir, name);
            FileOutputStream out = new FileOutputStream(f);
            if (mime.contains("png")) bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            else bmp.compress(Bitmap.CompressFormat.JPEG, 92, out);
            out.close();
            MediaScannerConnection.scanFile(c, new String[]{f.getAbsolutePath()}, null, null);
            return f.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    /** 保存任意字节到 Download/Wave（PDF 等） */
    public static String saveBytes(Context c, byte[] data, String name, String mime) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver r = c.getContentResolver();
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Wave");
                v.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri u = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (u == null) return null;
                OutputStream os = r.openOutputStream(u);
                os.write(data);
                os.close();
                v.clear();
                v.put(MediaStore.MediaColumns.IS_PENDING, 0);
                r.update(u, v, null, null);
                return "Download/Wave/" + name;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Wave");
            if (!dir.exists() && !dir.mkdirs()) return null;
            File f = new File(dir, name);
            FileOutputStream out = new FileOutputStream(f);
            out.write(data);
            out.close();
            MediaScannerConnection.scanFile(c, new String[]{f.getAbsolutePath()}, null, null);
            return f.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    /** 把生成的视频文件搬到相册 Movies/Wave */
    public static String saveVideo(Context c, java.io.File src, String name) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver r = c.getContentResolver();
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4");
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Wave");
                v.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri u = r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
                if (u == null) return null;
                java.io.OutputStream os = r.openOutputStream(u);
                java.io.InputStream in = new FileInputStream(src);
                byte[] b = new byte[64 * 1024];
                int n;
                while ((n = in.read(b)) > 0) os.write(b, 0, n);
                in.close();
                os.close();
                v.clear();
                v.put(MediaStore.MediaColumns.IS_PENDING, 0);
                r.update(u, v, null, null);
                return "Movies/Wave/" + name;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Wave");
            if (!dir.exists() && !dir.mkdirs()) return null;
            File f = new File(dir, name);
            java.io.FileInputStream in = new FileInputStream(src);
            FileOutputStream out = new FileOutputStream(f);
            byte[] b = new byte[64 * 1024];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            in.close();
            out.close();
            MediaScannerConnection.scanFile(c, new String[]{f.getAbsolutePath()}, null, null);
            return f.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] readAll(android.content.Context c, android.net.Uri uri) throws Exception {
        java.io.InputStream in = c.getContentResolver().openInputStream(uri);
        if (in == null) throw new Exception("打不开文件");
        byte[] d = readAll(in);
        in.close();
        return d;
    }

    public static String displayName(android.content.Context c, android.net.Uri uri) {
        try (android.database.Cursor cur = c.getContentResolver().query(uri, null, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                int i = cur.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (i >= 0) return cur.getString(i);
            }
        } catch (Throwable ignored) {
        }
        String p = uri.getLastPathSegment();
        return p == null ? "文件" : p;
    }

    public static String name(String prefix, String ext) {
        return prefix + "_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(new java.util.Date()) + ext;
    }

    public static byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) out.write(b, 0, n);
        return out.toByteArray();
    }

    public static byte[] readFile(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        byte[] d = readAll(in);
        in.close();
        return d;
    }

    /** 当前界面语种 */
    private static java.util.Locale uiLocale(android.content.Context c) {
        try {
            android.content.res.Configuration conf = c.getResources().getConfiguration();
            if (!conf.getLocales().isEmpty()) return conf.getLocales().get(0);
        } catch (Exception ignored) { }
        return java.util.Locale.getDefault();
    }

    private static boolean isChinese(java.util.Locale l) {
        return "zh".equals(l.getLanguage());
    }

    /** 日期时间：中文用「2026年12月7日 23:55」，其他语种按系统格式 */
    public static String dateTime(android.content.Context c, long t) {
        java.util.Locale l = uiLocale(c);
        java.text.DateFormat f = isChinese(l)
                ? new java.text.SimpleDateFormat("yyyy年M月d日 HH:mm", l)
                : java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT, l);
        return f.format(new java.util.Date(t));
    }

    /** 短日期：列表里用，中文「12月7日」，其他语种按系统短格式 */
    public static String shortDate(android.content.Context c, long t) {
        java.util.Locale l = uiLocale(c);
        java.text.DateFormat f = isChinese(l)
                ? new java.text.SimpleDateFormat("M月d日", l)
                : java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, l);
        return f.format(new java.util.Date(t));
    }
}
