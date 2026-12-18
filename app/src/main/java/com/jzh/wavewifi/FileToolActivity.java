package com.jzh.wavewifi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.DialogInterface;
import android.database.Cursor;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.os.Environment;
import android.os.Handler;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 文件类工具：24 文件保险箱 / 28 EXIF / 29 大文件 / 30 重复照片 / 31 批量重命名 */
public class FileToolActivity extends BaseActivity {

    private static final int REQ_ONE = 21;
    private static final int REQ_MANY = 22;

    private String tool;
    private LinearLayout content;
    private TextView result;
    private LinearLayout listBox;
    private Handler ui = new Handler();
    private Uri pending;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tool);
        padSystemBars(R.id.root);
        tool = getIntent().getStringExtra("tool");
        content = (LinearLayout) findViewById(R.id.content);
        Tools.Def d = Tools.find(tool);
        ((TextView) findViewById(R.id.header_title)).setText(d == null ? "" : Tools.title(this, d));
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        result = new TextView(this);
        result.setId(R.id.patch_result);
        result.setTextSize(14);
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

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setPadding(0, dp(8), 0, 0);

        if ("24".equals(tool)) buildVault();
        else if ("28".equals(tool)) buildExif();
        else if ("29".equals(tool)) buildBig();
        else if ("30".equals(tool)) buildDup();
        else buildRename();
    }

    private void tip(String s) {
        s = T.of(s);
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text_secondary));
        t.setPadding(0, 0, 0, dp(12));
        content.addView(t);
    }

    private TextView buttonRow(String label, View.OnClickListener l) {
        label = T.of(label);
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
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                l.onClick(v);
            }
        });
        row.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        content.addView(row, lp);
        return b;
    }

    private void addResult() {
        if (result.getParent() == null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(10);
            content.addView(result, lp);
        }
        result.setVisibility(View.VISIBLE);
    }

    private void setResult(String s) {
        result.setText(s);
        addResult();
    }

    private void pick(boolean multi, String type) {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType(type);
        if (multi) it.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(it, multi ? REQ_MANY : REQ_ONE);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != Activity.RESULT_OK || data == null) return;
        if (req == REQ_ONE) {
            Uri u = data.getData();
            if (u == null) return;
            if ("24".equals(tool)) askVaultPass(u);
            else if ("28".equals(tool)) showExif(u);
        } else if (req == REQ_MANY) {
            List<Uri> uris = new ArrayList<>();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    uris.add(data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                uris.add(data.getData());
            }
            if ("31".equals(tool)) askRename(uris);
        }
    }

    private String displayName(Uri u) {
        try {
            Cursor c = getContentResolver().query(u, null, null, null, null);
            if (c != null) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int s = c.getColumnIndex(OpenableColumns.SIZE);
                if (c.moveToFirst()) {
                    String n = i >= 0 ? c.getString(i) : "file";
                    long size = s >= 0 ? c.getLong(s) : 0;
                    c.close();
                    lastSize = size;
                    return n;
                }
                c.close();
            }
        } catch (Exception ignored) {
        }
        return "file";
    }

    private long lastSize = 0;

    // ---------- 24 文件保险箱 ----------
    private File vaultDir() {
        File d = new File(getFilesDir(), "vault");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private void buildVault() {
        tip(T.of("选中文件后用口令加密，密文只存在 App 私有目录（卸载即清空）。解密会还原到 Download/Wave。") + "\n" + T.of("忘记口令无法恢复，请自行牢记。"));
        buttonRow(T.of("选择文件加密"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(false, "*/*");
            }
        });
        buttonRow(T.of("刷新清单"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listVault();
            }
        });
        addResult();
        content.addView(listBox);
        listVault();
    }

    private void askVaultPass(final Uri u) {
        final EditText et = new EditText(this);
        et.setHint(T.of("设置/输入口令"));
        et.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle(T.of("文件口令"))
                .setView(et)
                .setPositiveButton(T.of("加密保存"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String pass = et.getText().toString();
                        if (pass.length() < 4) {
                            U.toast(FileToolActivity.this, T.of("口令至少 4 位"));
                            return;
                        }
                        encryptFile(u, pass);
                    }
                })
                .setNegativeButton(T.of("取消"), null)
                .show();
    }

    private void encryptFile(Uri u, final String pass) {
        final String name = displayName(u);
        final long size = lastSize;
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                try {
                    InputStream in = getContentResolver().openInputStream(u);
                    File out = new File(vaultDir(), name + ".gmu");
                    FileOutputStream os = new FileOutputStream(out);
                    Vault.encryptStream(in, os, pass);
                    os.close();
                    in.close();
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String fe = err;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (fe != null) {
                            setResult(T.of("加密失败：") + fe);
                        } else {
                            setResult(T.of("已加密：") + name + "（" + U.size(size) + "）" + "\n" + T.of("保存在 App 私有保险箱"));
                            listVault();
                        }
                    }
                });
            }
        }).start();
    }

    private void listVault() {
        listBox.removeAllViews();
        File[] files = vaultDir().listFiles();
        if (files == null || files.length == 0) {
            TextView t = new TextView(this);
            t.setText(T.of("保险箱还是空的"));
            t.setTextSize(13);
            t.setTextColor(getResources().getColor(R.color.text_secondary));
            t.setPadding(dp(4), dp(12), 0, dp(4));
            listBox.addView(t);
            return;
        }
        for (File f : files) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.setBackgroundResource(R.drawable.card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            TextView t = new TextView(this);
            t.setText(f.getName().replace(".gmu", ""));
            t.setTextSize(14);
            t.setTextColor(getResources().getColor(R.color.text));
            TextView s = new TextView(this);
            s.setText(U.size(f.length()) + " " + T.of("· 点按解密"));
            s.setTextSize(12);
            s.setTextColor(getResources().getColor(R.color.text_secondary));
            row.addView(t);
            row.addView(s);
            final File file = f;
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    askDecrypt(file);
                }
            });
            listBox.addView(row, lp);
        }
    }

    private void askDecrypt(final File f) {
        final EditText et = new EditText(this);
        et.setHint(T.of("输入口令"));
        et.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle(T.of("解密") + " " + f.getName().replace(".gmu", ""))
                .setView(et)
                .setPositiveButton(T.of("解密"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        decryptFile(f, et.getText().toString());
                    }
                })
                .setNegativeButton(T.of("取消"), null)
                .show();
    }

    private void decryptFile(final File f, final String pass) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String out = null, err = null;
                try {
                    FileInputStream in = new FileInputStream(f);
                    byte[] data = new byte[(int) f.length()];
                    int off = 0;
                    while (off < data.length) {
                        int n = in.read(data, off, data.length - off);
                        if (n <= 0) break;
                        off += n;
                    }
                    in.close();
                    java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                    Vault.decryptStream(new java.io.ByteArrayInputStream(data), bos, pass);
                    String name = f.getName().replace(".gmu", "");
                    out = U.saveBytes(FileToolActivity.this, bos.toByteArray(), name, guessMime(name));
                } catch (Exception e) {
                    err = T.of("口令错或文件损坏");
                }
                final String fo = out, fe = err;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        setResult(fe != null ? T.of("解密失败：") + fe : T.of("已解密到：") + fo);
                    }
                });
            }
        }).start();
    }

    private String guessMime(String n) {
        String x = n.toLowerCase(Locale.CHINA);
        if (x.endsWith(".jpg") || x.endsWith(".jpeg")) return "image/jpeg";
        if (x.endsWith(".png")) return "image/png";
        if (x.endsWith(".pdf")) return "application/pdf";
        if (x.endsWith(".mp4")) return "video/mp4";
        if (x.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }

    // ---------- 28 EXIF ----------
    private void buildExif() {
        tip(T.of("选一张相机/手机拍的照片，读取拍摄参数；清除会去掉全部元数据并另存副本。"));
        buttonRow(T.of("选择图片"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(false, "image/*");
            }
        });
        addResult();
    }

    private void showExif(final Uri u) {
        final Bitmap bmp = U.loadBitmap(this, u, 2400);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final StringBuilder sb = new StringBuilder();
                try {
                    InputStream in = getContentResolver().openInputStream(u);
                    ExifInterface ex = new ExifInterface(in);
                    in.close();
                    sb.append(T.of("文件名：")).append(displayName(u)).append("（").append(U.size(lastSize)).append("）\n");
                    sb.append(T.of("尺寸：")).append(bmp == null ? "?" : bmp.getWidth() + "×" + bmp.getHeight()).append("\n");
                    add(sb, T.of("拍摄时间"), ex.getAttribute(ExifInterface.TAG_DATETIME));
                    add(sb, T.of("相机"), ex.getAttribute(ExifInterface.TAG_MAKE) + " " + s(ex.getAttribute(ExifInterface.TAG_MODEL)));
                    add(sb, T.of("光圈"), ex.getAttribute(ExifInterface.TAG_F_NUMBER));
                    add(sb, T.of("快门"), ex.getAttribute(ExifInterface.TAG_EXPOSURE_TIME));
                    add(sb, "ISO", ex.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS));
                    add(sb, T.of("焦距"), ex.getAttribute(ExifInterface.TAG_FOCAL_LENGTH));
                    add(sb, T.of("方向"), ex.getAttribute(ExifInterface.TAG_ORIENTATION));
                    add(sb, "GPS", ex.getAttribute(ExifInterface.TAG_GPS_LATITUDE) == null ? null
                            : ex.getAttribute(ExifInterface.TAG_GPS_LATITUDE) + "," + ex.getAttribute(ExifInterface.TAG_GPS_LONGITUDE));
                } catch (Exception e) {
                    sb.append(T.of("读取失败：")).append(e.getMessage());
                }
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        setResult(sb.toString().replace("null", "—"));
                        showCleanButton(u, bmp);
                    }
                });
            }
        }).start();
    }

    private String s(String x) {
        return x == null ? "" : x;
    }

    private void add(StringBuilder sb, String k, String v) {
        if (v != null && !v.trim().isEmpty() && !v.trim().equals("null")) {
            sb.append(k).append("：").append(v).append("\n");
        }
    }

    private void showCleanButton(final Uri u, final Bitmap bmp) {
        if (findViewById(99001) != null) return;
        TextView b = buttonRow(T.of("清除元数据并另存"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (bmp == null) {
                    U.toast(FileToolActivity.this, T.of("图片读不出来"));
                    return;
                }
                Bitmap out = bmp.copy(Bitmap.Config.ARGB_8888, true);
                String p = U.saveImage(FileToolActivity.this, out, U.name(T.of("已清理"), ".jpg"), "image/jpeg");
                setResult(p == null ? T.of("保存失败") : T.of("已清除全部 EXIF 并另存：") + p);
            }
        });
        b.setId(99001);
    }

    // ---------- 29 大文件 ----------
    private void buildBig() {
        tip(T.of("扫描 Download / DCIM / Pictures / Documents / Music / Movies，按体积排前 30。") + "\n" + T.of("需要「所有文件访问权限」，没有权限时请在设置里开启。"));
        buttonRow(T.of("开始扫描"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scanBig();
            }
        });
        buttonRow(T.of("去开权限"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAllFiles();
            }
        });
        addResult();
        content.addView(listBox);
    }

    private void openAllFiles() {
        try {
            Intent it = new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(it);
        } catch (Exception e) {
            U.toast(this, T.of("请在系统设置里手动开启"));
        }
    }

    private void scanBig() {
        setResult(T.of("扫描中…"));
        listBox.removeAllViews();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<File> all = new ArrayList<>();
                for (String d : new String[]{"Download", "DCIM", "Pictures", "Documents", "Music", "Movies"}) {
                    walk(new File(Environment.getExternalStorageDirectory(), d), all, 0);
                }
                Collections.sort(all, new Comparator<File>() {
                    @Override
                    public int compare(File a, File b) {
                        return Long.compare(b.length(), a.length());
                    }
                });
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (all.isEmpty()) {
                            setResult(T.of("没扫到文件。可能缺少「所有文件访问权限」。"));
                            return;
                        }
                        long total = 0;
                        for (File f : all) total += f.length();
                        setResult(T.of("共") + " " + all.size() + " " + T.of("个文件，") + U.size(total) + T.of("。前 30 名："));
                        fillFiles(all, 30);
                    }
                });
            }
        }).start();
    }

    private void walk(File dir, List<File> out, int depth) {
        if (dir == null || !dir.isDirectory() || depth > 6 || out.size() > 60000) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) walk(f, out, depth + 1);
            else if (f.length() > 1024 * 1024) out.add(f);
        }
    }

    private void fillFiles(List<File> all, int max) {
        listBox.removeAllViews();
        for (int i = 0; i < Math.min(max, all.size()); i++) {
            File f = all.get(i);
            listBox.addView(row(f.getName(), U.size(f.length()) + " · " + f.getParentFile().getName(), f.getAbsolutePath()));
        }
    }

    // ---------- 30 重复照片 ----------
    private void buildDup() {
        tip(T.of("在 DCIM / Pictures / Download 中按「体积 + MD5」找完全相同的图片（相似但不完全一样的不算）。"));
        buttonRow(T.of("开始扫描"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scanDup();
            }
        });
        addResult();
        content.addView(listBox);
    }

    private void scanDup() {
        setResult(T.of("扫描中，图片多时需要一会儿…"));
        listBox.removeAllViews();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<File> imgs = new ArrayList<>();
                for (String d : new String[]{"DCIM", "Pictures", "Download"}) {
                    walkImg(new File(Environment.getExternalStorageDirectory(), d), imgs, 0);
                }
                Map<Long, List<File>> bySize = new HashMap<>();
                for (File f : imgs) {
                    List<File> l = bySize.get(f.length());
                    if (l == null) {
                        l = new ArrayList<>();
                        bySize.put(f.length(), l);
                    }
                    l.add(f);
                }
                final Map<String, List<File>> groups = new HashMap<>();
                for (List<File> l : bySize.values()) {
                    if (l.size() < 2) continue;
                    Map<String, List<File>> byHash = new HashMap<>();
                    for (File f : l) {
                        String h = md5(f);
                        if (h == null) continue;
                        List<File> g = byHash.get(h);
                        if (g == null) {
                            g = new ArrayList<>();
                            byHash.put(h, g);
                        }
                        g.add(f);
                    }
                    for (List<File> g : byHash.values()) {
                        if (g.size() > 1) groups.put(g.get(0).getAbsolutePath(), g);
                    }
                }
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (groups.isEmpty()) {
                            setResult(T.of("没有发现完全相同的图片（共扫") + " " + imgs.size() + " " + T.of("张）。"));
                            return;
                        }
                        long waste = 0;
                        int extra = 0;
                        for (List<File> g : groups.values()) {
                            waste += g.get(0).length() * (g.size() - 1);
                            extra += g.size() - 1;
                        }
                        setResult(T.of("发现") + " " + groups.size() + " " + T.of("组重复，多余") + " " + extra + " " + T.of("张，可省") + " " + U.size(waste));
                        for (Map.Entry<String, List<File>> e : groups.entrySet()) {
                            final List<File> g = e.getValue();
                            LinearLayout box = new LinearLayout(FileToolActivity.this);
                            box.setOrientation(LinearLayout.VERTICAL);
                            box.setBackgroundResource(R.drawable.card);
                            box.setPadding(dp(14), dp(10), dp(14), dp(10));
                            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.bottomMargin = dp(8);
                            TextView t = new TextView(FileToolActivity.this);
                            t.setText(g.get(0).getName() + " ×" + g.size());
                            t.setTextSize(14);
                            t.setTextColor(getResources().getColor(R.color.text));
                            box.addView(t);
                            for (File f : g) {
                                TextView s = new TextView(FileToolActivity.this);
                                s.setText((f == g.get(0) ? T.of("保留") + "  " : T.of("删除") + "  ") + f.getAbsolutePath());
                                s.setTextSize(11);
                                s.setTextColor(Color.parseColor(f == g.get(0) ? "#6B7280" : "#B23A3A"));
                                box.addView(s);
                            }
                            TextView del = new TextView(FileToolActivity.this);
                            del.setText(T.of("删除多余副本"));
                            del.setTextSize(13);
                            del.setTextColor(getResources().getColor(R.color.danger));
                            del.setPadding(0, dp(6), 0, 0);
                            del.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    confirmDelete(g);
                                }
                            });
                            box.addView(del);
                            listBox.addView(box, lp);
                        }
                    }
                });
            }
        }).start();
    }

    private void walkImg(File dir, List<File> out, int depth) {
        if (dir == null || !dir.isDirectory() || depth > 6 || out.size() > 20000) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) walkImg(f, out, depth + 1);
            else {
                String n = f.getName().toLowerCase(Locale.CHINA);
                if (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")) out.add(f);
            }
        }
    }

    private void confirmDelete(final List<File> g) {
        new AlertDialog.Builder(this)
                .setTitle(T.of("删除") + " " + (g.size() - 1) + " " + T.of("个重复副本？"))
                .setMessage(T.of("保留第一张：") + g.get(0).getName() + T.of("删除后不可恢复。"))
                .setPositiveButton(T.of("删除"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        int ok = 0;
                        for (int i = 1; i < g.size(); i++) {
                            if (g.get(i).delete()) ok++;
                        }
                        U.toast(FileToolActivity.this, T.of("已删除") + " " + ok + " " + T.of("个"));
                        scanDup();
                    }
                })
                .setNegativeButton(T.of("取消"), null)
                .show();
    }

    private String md5(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) md.update(b, 0, n);
            in.close();
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- 31 批量重命名 ----------
    private void buildRename() {
        tip(T.of("按选择顺序，把文件重命名为「前缀_001.jpg」。使用系统改名接口，原文件会被直接改名（可撤销前请先备份）。"));
        buttonRow(T.of("选择多个文件"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(true, "*/*");
            }
        });
        addResult();
        content.addView(listBox);
    }

    private void askRename(final List<Uri> uris) {
        if (uris.isEmpty()) return;
        final EditText et = new EditText(this);
        et.setHint(T.of("前缀，如 旅行"));
        et.setText(T.of("Wave"));
        new AlertDialog.Builder(this)
                .setTitle(T.of("重命名") + " " + uris.size() + " " + T.of("个文件"))
                .setView(et)
                .setPositiveButton(T.of("开始"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        renameAll(uris, et.getText().toString().trim());
                    }
                })
                .setNegativeButton(T.of("取消"), null)
                .show();
    }

    private void renameAll(List<Uri> uris, String prefix) {
        if (prefix.isEmpty()) prefix = T.of("Wave");
        StringBuilder sb = new StringBuilder();
        int ok = 0;
        for (int i = 0; i < uris.size(); i++) {
            Uri u = uris.get(i);
            String name = displayName(u);
            String ext = "";
            int dot = name.lastIndexOf('.');
            if (dot > 0) ext = name.substring(dot);
            String newName = prefix + "_" + String.format(Locale.CHINA, "%03d", i + 1) + ext;
            try {
                DocumentsContract.renameDocument(getContentResolver(), u, newName);
                ok++;
                sb.append("✓ ").append(name).append(" → ").append(newName).append("\n");
            } catch (Exception e) {
                sb.append("✗ ").append(name).append("：").append(e.getMessage()).append("\n");
            }
        }
        sb.insert(0, T.of("成功") + " " + ok + "/" + uris.size() + "\n\n");
        setResult(sb.toString());
    }

    // 通用列表行
    private View row(final String title, final String sub, final String full) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundResource(R.drawable.card);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(14);
        t.setTextColor(getResources().getColor(R.color.text));
        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextSize(11);
        s.setTextColor(getResources().getColor(R.color.text_secondary));
        row.addView(t);
        row.addView(s);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                U.copy(FileToolActivity.this, full);
            }
        });
        return row;
    }
}
