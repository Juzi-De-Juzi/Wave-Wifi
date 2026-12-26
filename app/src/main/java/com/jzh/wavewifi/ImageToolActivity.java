package com.jzh.wavewifi;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 图片类工具：19 二维码生成 / 20 扫码 / 32 压缩 / 33 转换 / 34 长图 / 35 证件照 / 36 打码 / 37 水印 / 38 PDF */
public class ImageToolActivity extends BaseActivity {

    private static final int REQ_ONE = 11;
    private static final int REQ_MANY = 12;

    private String tool;
    private LinearLayout content;
    private TextView result;
    private ImageView preview;
    private EditText input;
    private Uri current;
    private Bitmap currentBmp;
    private MosaicView mosaic;
    private List<Uri> picked = new ArrayList<>();
    private boolean imgQrMode = false;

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
        result.setTextIsSelectable(true);
        result.setVisibility(View.GONE);
        result.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (result != null) result.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        result.setTextColor(getResources().getColor(R.color.text));
        result.setPadding(dp(14), dp(12), dp(14), dp(12));
        result.setBackgroundResource(R.drawable.card);

        preview = new ImageView(this);
        preview.setId(R.id.patch_preview);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setVisibility(View.GONE);

        switch (tool) {
            case "19":
                buildQr();
                break;
            case "20":
                buildScan();
                break;
            case "32":
                buildCompress();
                break;
            case "33":
                buildConvert();
                break;
            case "34":
                buildStitch();
                break;
            case "35":
                buildIdPhoto();
                break;
            case "36":
                buildMosaic();
                break;
            case "37":
                buildWatermark();
                break;
            default:
                buildPdf();
        }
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

    private TextView button(String s, View.OnClickListener l) {
        s = T.of(s);
        TextView b = new TextView(this);
        b.setText(s);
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
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(0), ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.rightMargin = dp(8);
        LinearLayout row = (LinearLayout) content.getChildAt(content.getChildCount() - 1);
        row.addView(b, lp);
        return b;
    }

    private LinearLayout buttonRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        content.addView(row, lp);
        return row;
    }

    private EditText inputBox(String hint, String def) {
        EditText et = new EditText(this);
        et.setText(def);
        et.setHint(hint);
        et.setTextSize(15);
        et.setBackgroundResource(R.drawable.card);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        content.addView(et, lp);
        return et;
    }

    private void addResult() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        content.addView(result, lp);
    }

    private void addPreview() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        content.addView(preview, lp);
    }

    private void pick(boolean multi) {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("image/*");
        if (multi) it.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(it, multi ? REQ_MANY : REQ_ONE);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != Activity.RESULT_OK || data == null) return;
        if (req == REQ_ONE) {
            current = data.getData();
            currentBmp = current == null ? null : U.loadBitmap(this, current, 2600);
            if (currentBmp == null) {
                result.setText(T.of("这张图片读不出来，换一张试试"));
                return;
            }
            if ("36".equals(tool)) {
                mosaic.setBitmap(currentBmp);
            } else if ("32".equals(tool)) {
                doCompress();
            } else if ("33".equals(tool)) {
                doConvert();
            } else if ("35".equals(tool)) {
                doIdPhoto();
            } else if ("20".equals(tool)) {
                doScan();
            } else if ("19".equals(tool) && imgQrMode) {
                imgQrMode = false;
                doImgQr();
            }
        } else if (req == REQ_MANY) {
            picked.clear();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    picked.add(data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                picked.add(data.getData());
            }
            if ("34".equals(tool)) doStitch();
            else if ("37".equals(tool)) doWatermark();
            else if ("38".equals(tool)) doPdf();
        }
    }

    // ---------- 19 ----------
    private void buildQr() {
        tip(T.of("输入网址或任意文字，生成二维码后自动存到相簿。"));
        input = inputBox(T.of("内容"), "");
        input.setId(R.id.patch_input);
        buttonRow();
        button(T.of("生成"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                makeQr(false);
            }
        });
        button(T.of("生成并保存"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                makeQr(true);
            }
        });
        buttonRow();
        button(T.of("图片转二维码（联网）"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                imgQrMode = true;
                pick(false);
            }
        });
        addPreview();
        addResult();
    }

    private Bitmap renderQr(String text) throws Exception {
        BitMatrix m = new MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, 720, 720);
        Bitmap bmp = Bitmap.createBitmap(720, 720, Bitmap.Config.RGB_565);
        for (int x = 0; x < 720; x++) {
            for (int y = 0; y < 720; y++) {
                bmp.setPixel(x, y, m.get(x, y) ? Color.BLACK : Color.WHITE);
            }
        }
        preview.setImageBitmap(bmp);
        preview.setVisibility(View.VISIBLE);
        return bmp;
    }

    private void makeQr(boolean save) {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            result.setText(T.of("先输入内容"));
            return;
        }
        try {
            Bitmap bmp = renderQr(text);
            StringBuilder sb = new StringBuilder(T.of("已生成 720×720 二维码") + "\n" + T.of("内容：") + text);
            if (save) {
                String p = U.saveImage(this, bmp, U.name("QR", ".png"), "image/png");
                sb.append(p == null ? T.of("保存失败") : T.of("已保存：") + p);
            }
            result.setText(sb.toString());
        } catch (Exception e) {
            result.setText(T.of("生成失败：") + e.getMessage());
        }
    }

    /** 选图 → 压缩 → 上传公开图床 → 用图片直链生成二维码。在 onActivityResult 后调用。 */
    private void doImgQr() {
        if (currentBmp == null) {
            result.setText(T.of("这张图片读不出来，换一张试试"));
            return;
        }
        Bitmap scaled = scaleToMax(currentBmp, Config.MAX_SIDE);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        scaled.compress(Bitmap.CompressFormat.JPEG, Config.JPEG_QUALITY, bos);
        final byte[] data = bos.toByteArray();
        result.setText(T.of("正在上传图床…"));
        new Thread(new Runnable() {
            @Override
            public void run() {
                String url = null, host = null, err = null;
                try {
                    ImgUploader.Result r = ImgUploader.upload(data, "jpg");
                    url = r.url;
                    host = r.host;
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String fUrl = url, fHost = host, fErr = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (fErr != null) {
                            result.setText(T.of("上传失败：") + fErr
                                    + "\n" + T.of("可换网络（WiFi/流量）后重试"));
                            return;
                        }
                        try {
                            renderQr(fUrl);
                            result.setText(T.of("已上传到 ") + fHost
                                    + T.of("，微信扫码即可看图")
                                    + "\n" + T.of("链接：") + fUrl);
                        } catch (Exception e) {
                            result.setText(T.of("生成二维码失败：") + e.getMessage());
                        }
                    }
                });
            }
        }).start();
    }

    private Bitmap scaleToMax(Bitmap src, int maxSide) {
        int w = src.getWidth(), h = src.getHeight();
        int big = Math.max(w, h);
        if (big <= maxSide) return src;
        float s = (float) maxSide / big;
        Matrix m = new Matrix();
        m.postScale(s, s);
        return Bitmap.createBitmap(src, 0, 0, w, h, m, true);
    }

    // ---------- 20 ----------
    private void buildScan() {
        tip(T.of("从相册选一张带二维码/条码的图片，本地识别，不上传。"));
        buttonRow();
        button(T.of("选择图片"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(false);
            }
        });
        addPreview();
        LinearLayout row = buttonRow();
        TextView copyBtn = new TextView(this);
        copyBtn.setText(T.of("复制识别结果"));
        copyBtn.setTextSize(14);
        copyBtn.setTextColor(getResources().getColor(R.color.primary));
        copyBtn.setGravity(Gravity.CENTER);
        copyBtn.setPadding(dp(6), dp(8), dp(6), dp(8));
        copyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                U.copy(ImageToolActivity.this, result.getText().toString());
            }
        });
        row.addView(copyBtn);
        addResult();
    }

    private void doScan() {
        preview.setImageBitmap(currentBmp);
        preview.setVisibility(View.VISIBLE);
        int w = currentBmp.getWidth(), h = currentBmp.getHeight();
        int[] px = new int[w * h];
        currentBmp.getPixels(px, 0, w, 0, 0, w, h);
        RGBLuminanceSource src = new RGBLuminanceSource(w, h, px);
        BinaryBitmap bb = new BinaryBitmap(new HybridBinarizer(src));
        try {
            MultiFormatReader reader = new MultiFormatReader();
            reader.setHints(new java.util.HashMap<>());
            Result r = reader.decodeWithState(bb);
            result.setText(T.of("识别成功（") + r.getBarcodeFormat() + "）\n\n" + r.getText());
        } catch (Exception e) {
            result.setText(T.of("没识别出来。试试更清晰、二维码更完整的图。"));
        }
    }

    // ---------- 32 ----------
    private void buildCompress() {
        tip(T.of("选一张图，压成质量 60 的 JPG 另存副本，原图不动。"));
        buttonRow();
        button(T.of("选择图片"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(false);
            }
        });
        addPreview();
        addResult();
    }

    private void doCompress() {
        preview.setImageBitmap(currentBmp);
        preview.setVisibility(View.VISIBLE);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        currentBmp.compress(Bitmap.CompressFormat.JPEG, 60, out);
        byte[] data = out.toByteArray();
        String p = U.saveImage(this, BitmapFactory.decodeByteArray(data, 0, data.length), U.name(T.of("压缩"), ".jpg"), "image/jpeg");
        long origin = querySize(current);
        String msg = T.of("原图：") + U.size(origin) + T.of("压缩后：") + U.size(data.length) + T.of("分辨率：") + currentBmp.getWidth() + "×" + currentBmp.getHeight();
        if (origin > 0) msg += T.of("节省：") + (100 - data.length * 100 / origin) + "%";
        msg += p == null ? T.of("保存失败") : T.of("已保存：") + p;
        result.setText(msg);
    }

    private long querySize(Uri uri) {
        try {
            Cursor c = getContentResolver().query(uri, null, null, null, null);
            if (c != null) {
                int i = c.getColumnIndex(OpenableColumns.SIZE);
                if (c.moveToFirst() && i >= 0) {
                    long s = c.getLong(i);
                    c.close();
                    return s;
                }
                c.close();
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    // ---------- 33 ----------
    private void buildConvert() {
        tip(T.of("选一张图，同时导出 PNG 与 JPG 两份（WEBP 视系统支持）。"));
        buttonRow();
        button(T.of("选择图片"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(false);
            }
        });
        addPreview();
        addResult();
    }

    private void doConvert() {
        preview.setImageBitmap(currentBmp);
        preview.setVisibility(View.VISIBLE);
        StringBuilder sb = new StringBuilder(T.of("原图：") + currentBmp.getWidth() + "×" + currentBmp.getHeight() + "\n");
        String a = U.saveImage(this, currentBmp, U.name(T.of("转换"), ".png"), "image/png");
        sb.append(a == null ? T.of("PNG 保存失败") : "PNG：" + a + "\n");
        String b = U.saveImage(this, currentBmp, U.name(T.of("转换"), ".jpg"), "image/jpeg");
        sb.append(b == null ? T.of("JPG 保存失败") : "JPG：" + b + "\n");
        result.setText(sb.toString());
    }

    // ---------- 34 ----------
    private void buildStitch() {
        tip(T.of("按顺序选多张图（最多 10 张），纵向拼成一张长图，宽度统一 720。"));
        buttonRow();
        button(T.of("选择多张"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(true);
            }
        });
        addPreview();
        addResult();
    }

    private void doStitch() {
        if (picked.size() < 2) {
            result.setText(T.of("至少选 2 张"));
            return;
        }
        if (picked.size() > 10) {
            result.setText(T.of("最多 10 张，当前") + " " + picked.size() + " " + T.of("张"));
            return;
        }
        List<Bitmap> bmps = new ArrayList<>();
        int targetW = 720;
        int totalH = 0;
        for (Uri u : picked) {
            Bitmap b = U.loadBitmap(this, u, 1200);
            if (b == null) continue;
            float sc = targetW / (float) b.getWidth();
            int h = (int) (b.getHeight() * sc);
            bmps.add(Bitmap.createScaledBitmap(b, targetW, h, true));
            totalH += h;
        }
        if (totalH > 12000) {
            result.setText(T.of("拼出来太长（") + totalH + T.of("px），请少选几张或选窄图"));
            return;
        }
        Bitmap out = Bitmap.createBitmap(targetW, totalH, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        cv.drawColor(Color.WHITE);
        int y = 0;
        for (Bitmap b : bmps) {
            cv.drawBitmap(b, 0, y, null);
            y += b.getHeight();
        }
        preview.setImageBitmap(Bitmap.createScaledBitmap(out, targetW / 3, totalH / 3, true));
        preview.setVisibility(View.VISIBLE);
        String p = U.saveImage(this, out, U.name(T.of("长图"), ".jpg"), "image/jpeg");
        result.setText(T.of("已拼接") + " " + bmps.size() + " " + T.of("张") + "\n" + T.of("尺寸：") + targetW + "×" + totalH
                + (p == null ? T.of("保存失败") : T.of("已保存：") + p));
    }

    // ---------- 35 ----------
    private void buildIdPhoto() {
        tip(T.of("选一张正面人像，按 1 寸（295×413）与 2 寸（413×626）居中裁切。") + "\n" + T.of("注：只做裁切缩放，不自动换背景。"));
        buttonRow();
        button(T.of("选择图片"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(false);
            }
        });
        addPreview();
        addResult();
    }

    private void doIdPhoto() {
        preview.setImageBitmap(currentBmp);
        preview.setVisibility(View.VISIBLE);
        String a = U.saveImage(this, cropTo(currentBmp, 295, 413), U.name(T.of("证件照1寸"), ".jpg"), "image/jpeg");
        String b = U.saveImage(this, cropTo(currentBmp, 413, 626), U.name(T.of("证件照2寸"), ".jpg"), "image/jpeg");
        StringBuilder sb = new StringBuilder();
        sb.append(a == null ? T.of("1 寸保存失败") : T.of("1 寸 295×413：") + a + "\n");
        sb.append(b == null ? T.of("2 寸保存失败") : T.of("2 寸 413×626：") + b);
        result.setText(sb.toString());
    }

    private Bitmap cropTo(Bitmap src, int w, int h) {
        float target = w / (float) h;
        float cur = src.getWidth() / (float) src.getHeight();
        int cw, ch;
        if (cur > target) {
            ch = src.getHeight();
            cw = (int) (ch * target);
        } else {
            cw = src.getWidth();
            ch = (int) (cw / target);
        }
        int x = (src.getWidth() - cw) / 2;
        int y = (int) ((src.getHeight() - ch) * 0.15);
        return Bitmap.createScaledBitmap(Bitmap.createBitmap(src, x, y, cw, ch), w, h, true);
    }

    // ---------- 36 ----------
    private void buildMosaic() {
        tip(T.of("选图后，用手指在画面上涂抹需要遮挡的区域，再点保存。"));
        buttonRow();
        button(T.of("选择图片"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(false);
            }
        });
        mosaic = new MosaicView();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420));
        lp.topMargin = dp(8);
        content.addView(mosaic, lp);
        buttonRow();
        button(T.of("撤销"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mosaic.undo();
            }
        });
        button(T.of("保存"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Bitmap out = mosaic.export();
                if (out == null) {
                    result.setText(T.of("先选图片并涂抹"));
                    return;
                }
                String p = U.saveImage(ImageToolActivity.this, out, U.name(T.of("打码"), ".jpg"), "image/jpeg");
                result.setText(p == null ? T.of("保存失败") : T.of("已保存：") + p);
            }
        });
        addResult();
    }

    /** 手指涂抹即打码的视图 */
    class MosaicView extends View {
        Bitmap src;
        Bitmap scaled;
        final List<RectF> marks = new ArrayList<>();
        Paint p = new Paint();

        MosaicView() {
            super(ImageToolActivity.this);
            p.setColor(Color.parseColor("#99FFFFFF"));
            setBackgroundResource(R.drawable.card);
        }

        void setBitmap(Bitmap b) {
            src = b;
            marks.clear();
            invalidate();
        }

        void undo() {
            if (!marks.isEmpty()) {
                marks.remove(marks.size() - 1);
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (src == null) {
                p.setColor(getResources().getColor(R.color.text_secondary));
                p.setTextSize(dp(14));
                canvas.drawText(T.of("选图后可在这里涂抹"), dp(16), dp(30), p);
                return;
            }
            float sc = Math.min(getWidth() / (float) src.getWidth(), getHeight() / (float) src.getHeight());
            int w = (int) (src.getWidth() * sc), h = (int) (src.getHeight() * sc);
            if (scaled == null || scaled.getWidth() != w) scaled = Bitmap.createScaledBitmap(src, w, h, true);
            int ox = (getWidth() - w) / 2, oy = (getHeight() - h) / 2;
            canvas.drawBitmap(scaled, ox, oy, null);
            p.setColor(Color.parseColor("#99000000"));
            for (RectF r : marks) canvas.drawRect(r, p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (src == null) return true;
            if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
                float r = dp(26);
                marks.add(new RectF(e.getX() - r, e.getY() - r, e.getX() + r, e.getY() + r));
                invalidate();
            }
            return true;
        }

        Bitmap export() {
            if (src == null || marks.isEmpty()) return null;
            float sc = Math.min(getWidth() / (float) src.getWidth(), getHeight() / (float) src.getHeight());
            int w = (int) (src.getWidth() * sc), h = (int) (src.getHeight() * sc);
            int ox = (getWidth() - w) / 2, oy = (getHeight() - h) / 2;
            Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
            Canvas cv = new Canvas(out);
            Paint bp = new Paint();
            bp.setColor(getResources().getColor(R.color.text));
            for (RectF r : marks) {
                RectF m = new RectF((r.left - ox) / sc, (r.top - oy) / sc, (r.right - ox) / sc, (r.bottom - oy) / sc);
                cv.drawRect(m, bp);
            }
            return out;
        }
    }

    // ---------- 37 ----------
    private void buildWatermark() {
        tip(T.of("选多张图，给每张右下角加半透明文字水印。"));
        input = inputBox(T.of("水印文字"), T.of("© Wave"));
        buttonRow();
        button(T.of("选择多张"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(true);
            }
        });
        addResult();
    }

    private void doWatermark() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) text = T.of("© Wave");
        int ok = 0;
        String last = null;
        for (Uri u : picked) {
            Bitmap b = U.loadBitmap(this, u, 2400);
            if (b == null) continue;
            Bitmap out = b.copy(Bitmap.Config.ARGB_8888, true);
            Canvas cv = new Canvas(out);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(Color.WHITE);
            p.setAlpha(170);
            p.setTextSize(out.getWidth() / 22f);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setShadowLayer(4, 1, 1, Color.BLACK);
            float tw = p.measureText(text);
            cv.drawText(text, out.getWidth() - tw - out.getWidth() / 40f, out.getHeight() - out.getHeight() / 40f, p);
            String path = U.saveImage(this, out, U.name(T.of("水印"), ".jpg"), "image/jpeg");
            if (path != null) {
                ok++;
                last = path;
            }
        }
        result.setText(T.of("处理") + " " + ok + "/" + picked.size() + " " + T.of("张") + "\n" + T.of("最后一张：") + (last == null ? T.of("未保存成功") : last));
    }

    // ---------- 38 ----------
    private void buildPdf() {
        tip(T.of("选多张图，每张一页 A4 合成 PDF，存到 Download/Wave。"));
        buttonRow();
        button(T.of("选择多张"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(true);
            }
        });
        addResult();
    }

    private void doPdf() {
        PdfDocument doc = new PdfDocument();
        int pageNo = 1, ok = 0;
        for (Uri u : picked) {
            Bitmap b = U.loadBitmap(this, u, 2000);
            if (b == null) continue;
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, pageNo).create();
            PdfDocument.Page page = doc.startPage(info);
            Canvas cv = page.getCanvas();
            cv.drawColor(Color.WHITE);
            float sc = Math.min(575f / b.getWidth(), 822f / b.getHeight());
            float dw = b.getWidth() * sc, dh = b.getHeight() * sc;
            cv.drawBitmap(b, (595 - dw) / 2, (842 - dh) / 2, null);
            doc.finishPage(page);
            pageNo++;
            ok++;
        }
        if (ok == 0) {
            result.setText(T.of("没有可用图片"));
            doc.close();
            return;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            doc.writeTo(out);
        } catch (Exception e) {
            doc.close();
            result.setText(T.of("PDF 生成失败：") + e.getMessage());
            return;
        }
        doc.close();
        byte[] data = out.toByteArray();
        String p = U.saveBytes(this, data, U.name(T.of("图片集"), ".pdf"), "application/pdf");
        result.setText(T.of("已合成") + " " + ok + " " + T.of("页，文件") + " " + U.size(data.length)
                + (p == null ? T.of("保存失败") : T.of("已保存：") + p));
    }
}
