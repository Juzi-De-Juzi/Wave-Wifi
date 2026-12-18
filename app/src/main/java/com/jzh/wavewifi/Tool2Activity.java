package com.jzh.wavewifi;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 2.1 通用工具页：按 Tool2.D 的形态渲染表单 / 资料 / 清单 / 计时 / 画板 / 小游戏 */
public class Tool2Activity extends BaseActivity {

    private Tool2.D d;
    private final List<EditText> inputs = new ArrayList<>();
    private Uri picked;
    private TextView tvPick, tvResult, tvTimer;
    private LinearLayout content;
    private Handler handler = new Handler();
    private long timerEnd;
    private Runnable ticker;
    private LinearLayout listBox;
    private SharedPreferences sp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tool2);
        padSystemBars(R.id.root);
        d = Tool2.find(getIntent().getIntExtra("tool_id", 0));
        if (d == null) {
            finish();
            return;
        }
        sp = getSharedPreferences("gunmu21", MODE_PRIVATE);
        content = (LinearLayout) findViewById(R.id.content);
        ((TextView) findViewById(R.id.header_title)).setText(T2.name(this, d.idx));
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        TextView tag = new TextView(this);
        String vn = "2.1";
        try {
            vn = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        tag.setText(T2.catName(this, d.cat) + "  ·  v" + vn);
        tag.setTextSize(12);
        tag.setTextColor(getResources().getColor(R.color.text_secondary));
        tag.setPadding(0, 0, 0, dp(14));
        content.addView(tag);

        try {
            if (d.op.equals("barcode")) {
                buildForm();
                Button b = addButton(T2.ui(Tool2Activity.this, "generate"));
                tvResult = new TextView(this);
                tvResult.setTextSize(14);
                tvResult.setPadding(dp(10), dp(12), dp(10), dp(12));
                tvResult.setTextColor(getResources().getColor(R.color.text));
                content.addView(tvResult);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        makeBarcode();
                    }
                });
            } else if (d.op.equals("vidclean")) {
                buildVidClean();
            } else if (d.op.equals("stitch")) {
                buildStitch();
            } else if (d.op.equals("games")) buildGame();
            else if (d.op.equals("typing")) buildTyping();
            else if (d.op.equals("reaction")) buildReaction();
            else switch (d.kind) {
                case Tool2.K_TABLE:
                    buildTable();
                    break;
                case Tool2.K_LIST:
                    buildList();
                    break;
                case Tool2.K_TIMER:
                    buildTimer();
                    break;
                case Tool2.K_DRAW:
                    buildDraw();
                    break;
                case Tool2.K_PICK:
                    buildPick();
                    break;
                case Tool2.K_GEN:
                    buildForm();
                    buildRun(T2.ui(Tool2Activity.this,"generate"));
                    break;
                case Tool2.K_TEXT:
                    buildTextArea();
                    buildRun(T2.ui(Tool2Activity.this,"run"));
                    break;
                default:
                    buildForm();
                    buildRun(T2.ui(Tool2Activity.this,"run"));
                    break;
            }
        } catch (Throwable e) {
            toast("⚠ " + e.getMessage());
        }
    }

    // ---------------- 基础控件 ----------------
    private EditText addField(String label, String def, boolean multi) {
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        l.setTextColor(getResources().getColor(R.color.text_secondary));
        l.setPadding(0, dp(10), 0, dp(5));
        content.addView(l);
        EditText e = new EditText(this);
        e.setText(def);
        e.setTextSize(14);
        e.setTextColor(getResources().getColor(R.color.text));
        e.setHintTextColor(getResources().getColor(R.color.muted));
        e.setBackgroundResource(R.drawable.field_bg);
        e.setPadding(dp(12), dp(9), dp(12), dp(9));
        if (multi) {
            e.setMinLines(5);
            e.setGravity(Gravity.TOP);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        }
        content.addView(e, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        inputs.add(e);
        return e;
    }

    private Button addButton(String txt) {
        Button b = new Button(this);
        b.setText(txt);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(Color.WHITE);
        b.setBackgroundResource(R.drawable.btn_primary);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        lp.topMargin = dp(14);
        content.addView(b, lp);
        return b;
    }

    private void buildTextArea() {
        String def = d.defs.length > 0 ? d.defs[0] : "";
        String[] lb = T2.labels(this, d.op);
        addField(lb != null && lb.length > 0 ? lb[0] : T2.field(this, "text"), def, true);
    }

    private void buildForm() {
        String[] lb = T2.labels(this, d.op);
        for (int i = 0; i < d.labels.length; i++) {
            String key = d.labels[i];
            String def = i < d.defs.length ? d.defs[i] : "";
            boolean multi = key.equals("text") && def.length() > 24;
            String label = lb != null && i < lb.length ? lb[i]
                    : T2.field(this, key.startsWith("date") ? "date" : key);
            addField(label, def, multi);
        }
    }

    private void buildRun(String label) {
        Button b = addButton(label);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runNow();
            }
        });
        tvResult = new TextView(this);
        tvResult.setTextSize(14);
        tvResult.setTextColor(getResources().getColor(R.color.text));
        tvResult.setTypeface(Typeface.MONOSPACE);
        tvResult.setBackgroundResource(R.drawable.card);
        tvResult.setPadding(dp(14), dp(14), dp(14), dp(14));
        tvResult.setTextIsSelectable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        content.addView(tvResult, lp);
    }

    private void runNow() {
        String[] v = new String[inputs.size()];
        for (int i = 0; i < v.length; i++) v[i] = inputs.get(i).getText().toString();
        tvResult.setText("…");
        try {
            String r = Engines.run(this, d, v, picked);
            tvResult.setText(r == null ? T2.ui(Tool2Activity.this,"not_ready") : r);
            if (tvResult.getText().length() > 0) pressFeedback(tvResult);
        } catch (Throwable e) {
            tvResult.setText("⚠ " + e.getMessage());
        }
    }

    // ---------------- 选文件 ----------------
    private void buildPick() {
        if (d.op.equals("qrscan")) {
            addPickRow("image/*");
            Button b = addButton(T2.ui(Tool2Activity.this,"scan"));
            tvResult = new TextView(this);
            tvResult.setTextSize(14);
            tvResult.setTextColor(getResources().getColor(R.color.text));
            tvResult.setPadding(dp(12), dp(12), dp(12), dp(12));
            tvResult.setTextIsSelectable(true);
            content.addView(tvResult);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    scanQr();
                }
            });
            return;
        }
        String[] lb = T2.labels(this, d.op);
        for (int i = 0; i < d.labels.length; i++) {
            if (d.labels[i].equals("pick")) continue;
            addField(lb != null && i < lb.length ? lb[i] : T2.field(this, d.labels[i]),
                    i < d.defs.length ? d.defs[i] : "", false);
        }
        String mime = d.cat == Tool2.C_IMG ? "image/*" : (d.op.equals("pdfbox") ? "application/pdf" : "*/*");
        addPickRow(mime);
        buildRun(T2.ui(Tool2Activity.this,"run"));
    }

    private void addPickRow(String mime) {
        tvPick = new TextView(this);
        tvPick.setText(T2.ui(Tool2Activity.this,"pick"));
        tvPick.setTextSize(14);
        tvPick.setTextColor(getResources().getColor(R.color.primary));
        tvPick.setBackgroundResource(R.drawable.card);
        tvPick.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        content.addView(tvPick, lp);
        tvPick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(mime);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                startActivityForResult(i, 21);
            }
        });
    }

    private final List<Uri> multi = new ArrayList<>();

    private void buildStitch() {
        tvPick = new TextView(this);
        tvPick.setText(T2.ui(Tool2Activity.this, "pick"));
        tvPick.setTextSize(14);
        tvPick.setTextColor(getResources().getColor(R.color.primary));
        tvPick.setBackgroundResource(R.drawable.card);
        tvPick.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        content.addView(tvPick, lp);
        tvPick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivityForResult(i, 22);
            }
        });
        Button b = addButton(T2.ui(Tool2Activity.this, "run"));
        tvResult = new TextView(this);
        tvResult.setTextSize(14);
        tvResult.setPadding(dp(10), dp(12), dp(10), dp(12));
        tvResult.setTextColor(getResources().getColor(R.color.text));
        tvResult.setTextIsSelectable(true);
        content.addView(tvResult);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    tvResult.setText(Engines2.stitch(Tool2Activity.this, multi));
                } catch (Throwable e) {
                    tvResult.setText("⚠ " + e.getMessage());
                }
            }
        });
    }

    // ---------------- 视频去水印 ----------------
    private Uri vidUri;
    private int vidMode = 0;
    private int vidWhere = 0;
    private final List<TextView> vidChips = new ArrayList<>();
    private EditText vidRatio;
    private TextView vidInfo;

    private TextView vidChip(String text, final int mode, final int where) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(8), dp(8), dp(8));
        t.setTag(mode * 100 + where);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.rightMargin = dp(6);
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vidMode = mode;
                vidWhere = where;
                paintVidChips();
            }
        });
        vidChips.add(t);
        return t;
    }

    private void paintVidChips() {
        for (TextView t : vidChips) {
            int tag = (Integer) t.getTag();
            boolean sel = tag == vidMode * 100 + vidWhere;
            t.setBackgroundResource(sel ? R.drawable.btn_primary : R.drawable.card);
            t.setTextColor(getResources().getColor(sel ? R.color.on_primary : R.color.text));
        }
    }

    private void buildVidClean() {
        vidChips.clear();
        final TextView pick = new TextView(this);
        pick.setText(T2.ui(Tool2Activity.this, "pick"));
        pick.setTextSize(14);
        pick.setTextColor(getResources().getColor(R.color.primary));
        pick.setBackgroundResource(R.drawable.card);
        pick.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        content.addView(pick, lp);
        pick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("video/*");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivityForResult(i, 23);
            }
        });

        TextView m1 = new TextView(this);
        m1.setText(T2.ui(Tool2Activity.this, "vid_method"));
        m1.setTextSize(13);
        m1.setTextColor(getResources().getColor(R.color.text_secondary));
        m1.setPadding(0, dp(18), 0, dp(8));
        content.addView(m1);

        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(vidChip(T2.ui(Tool2Activity.this, "vid_bottom"), 0, 0));
        r1.addView(vidChip(T2.ui(Tool2Activity.this, "vid_top"), 0, 1));
        r1.addView(vidChip(T2.ui(Tool2Activity.this, "vid_right"), 0, 2));
        r1.addView(vidChip(T2.ui(Tool2Activity.this, "vid_left"), 0, 3));
        content.addView(r1);

        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r2lp.topMargin = dp(8);
        r2.addView(vidChip(T2.ui(Tool2Activity.this, "vid_br"), 1, 4));
        r2.addView(vidChip(T2.ui(Tool2Activity.this, "vid_bl"), 1, 5));
        r2.addView(vidChip(T2.ui(Tool2Activity.this, "vid_tl"), 1, 6));
        r2.addView(vidChip(T2.ui(Tool2Activity.this, "vid_tr"), 1, 7));
        content.addView(r2, r2lp);

        vidRatio = addField(T2.ui(Tool2Activity.this, "vid_ratio"), "12", false);

        TextView tip = new TextView(this);
        tip.setText(T2.ui(Tool2Activity.this, "vid_tip"));
        tip.setTextSize(12);
        tip.setTextColor(getResources().getColor(R.color.text_secondary));
        tip.setLineSpacing(dp(3), 1f);
        tip.setPadding(0, dp(12), 0, dp(10));
        content.addView(tip);

        Button go = addButton(T2.ui(Tool2Activity.this, "run"));
        vidInfo = new TextView(this);
        vidInfo.setTextSize(13);
        vidInfo.setTextColor(getResources().getColor(R.color.text));
        vidInfo.setTextIsSelectable(true);
        vidInfo.setPadding(dp(10), dp(12), dp(10), dp(12));
        content.addView(vidInfo);

        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (vidUri == null) {
                    vidInfo.setText(T2.ui(Tool2Activity.this, "empty"));
                    return;
                }
                final int pct;
                try {
                    pct = (int) Double.parseDouble(vidRatio.getText().toString().trim());
                } catch (Exception e) {
                    vidInfo.setText(T2.ui(Tool2Activity.this, "vid_ratio"));
                    return;
                }
                final Uri in = vidUri;
                final int mode = vidMode, where = vidWhere;
                vidInfo.setText("…");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            String out = VideoClean.run(Tool2Activity.this, in, mode, where, pct,
                                    new VideoClean.Cb() {
                                        @Override
                                        public void on(final int p, final String msg) {
                                            runOnUiThread(new Runnable() {
                                                @Override
                                                public void run() {
                                                    vidInfo.setText(p + "%  " + msg);
                                                }
                                            });
                                        }
                                    });
                            final String o = out;
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    vidInfo.setText(o);
                                }
                            });
                        } catch (final Throwable e) {
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    vidInfo.setText("⚠ " + (e.getMessage() == null ? e.toString() : e.getMessage()));
                                }
                            });
                        }
                    }
                }).start();
            }
        });
        paintVidChips();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 22 && res == RESULT_OK && data != null) {
            multi.clear();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++)
                    multi.add(data.getClipData().getItemAt(i).getUri());
            } else if (data.getData() != null) {
                multi.add(data.getData());
            }
            if (tvPick != null) tvPick.setText(multi.size() + " 张");
            return;
        }
        if (req == 23 && res == RESULT_OK && data != null && data.getData() != null) {
            vidUri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(vidUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {
            }
            if (vidInfo != null) vidInfo.setText(U.displayName(this, vidUri));
            return;
        }
        if (req == 21 && res == RESULT_OK && data != null && data.getData() != null) {
            picked = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(picked, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {
            }
            tvPick.setText(U.displayName(this, picked));
            if (d.op.equals("qrscan")) scanQr();
        }
    }

    // ---------------- 资料表 ----------------
    private void buildTable() {
        EditText search = addField(T2.ui(Tool2Activity.this,"search"), "", false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        content.addView(box);
        renderTable(box, "");
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                renderTable(box, s.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
    }

    private void renderTable(LinearLayout box, String q) {
        box.removeAllViews();
        String data = Engines3.table(d.op);
        if (data == null || data.isEmpty()) {
            TextView t = new TextView(this);
            t.setText(T2.ui(Tool2Activity.this,"empty"));
            t.setTextColor(getResources().getColor(R.color.text_secondary));
            box.addView(t);
            return;
        }
        for (String row : data.split("\n")) {
            if (!q.isEmpty() && !row.toLowerCase().contains(q.toLowerCase())) continue;
            String[] p = row.split("\\|");
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setBackgroundResource(R.drawable.card);
            item.setPadding(dp(14), dp(11), dp(14), dp(11));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            TextView a = new TextView(this);
            a.setText(p[0]);
            a.setTextSize(15);
            a.setTextColor(getResources().getColor(R.color.text));
            a.setTypeface(Typeface.DEFAULT_BOLD);
            TextView b = new TextView(this);
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < p.length; i++) sb.append(i == 1 ? "" : "  ·  ").append(p[i]);
            b.setText(sb.toString());
            b.setTextSize(12);
            b.setTextColor(getResources().getColor(R.color.text_secondary));
            item.addView(a);
            item.addView(b);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    U.copy(Tool2Activity.this, p[0] + "  " + sb);
                }
            });
            box.addView(item, lp);
        }
    }

    // ---------------- 本地清单 ----------------
    private void buildList() {
        EditText in = addField(T2.ui(Tool2Activity.this,"add_item"), "", false);
        Button add = addButton(T2.ui(Tool2Activity.this,"add"));
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(listBox);
        renderList();
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s = in.getText().toString().trim();
                if (s.isEmpty()) return;
                String all = sp.getString("list_" + d.op, "");
                sp.edit().putString("list_" + d.op, all.isEmpty() ? s : all + "\n" + s).apply();
                in.setText("");
                renderList();
                pressFeedback(v);
            }
        });
    }

    private void renderList() {
        listBox.removeAllViews();
        String all = sp.getString("list_" + d.op, "");
        if (all.trim().isEmpty()) {
            TextView t = new TextView(this);
            t.setText(T2.ui(Tool2Activity.this,"list_empty"));
            t.setTextSize(13);
            t.setTextColor(getResources().getColor(R.color.text_secondary));
            t.setPadding(0, dp(16), 0, 0);
            listBox.addView(t);
            return;
        }
        String[] ls = all.split("\n");
        for (int idx = 0; idx < ls.length; idx++) {
            final int pos = idx;
            final String line = ls[idx];
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            row.setPadding(dp(12), dp(6), dp(8), dp(6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            CheckBox cb = new CheckBox(this);
            boolean done = line.startsWith("✓ ");
            cb.setChecked(done);
            cb.setText(done ? line.substring(2) : line);
            cb.setTextSize(14);
            cb.setTextColor(getResources().getColor(done ? R.color.muted : R.color.text));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            row.addView(cb, clp);
            TextView del = new TextView(this);
            del.setText("✕");
            del.setTextSize(16);
            del.setTextColor(getResources().getColor(R.color.muted));
            del.setPadding(dp(10), dp(4), dp(6), dp(4));
            row.addView(del);
            cb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    List<String> now = new ArrayList<>(java.util.Arrays.asList(sp.getString("list_" + d.op, "").split("\n")));
                    if (pos >= now.size()) return;
                    String raw = now.get(pos);
                    boolean was = raw.startsWith("✓ ");
                    now.set(pos, was ? raw.substring(2) : "✓ " + raw);
                    sp.edit().putString("list_" + d.op, android.text.TextUtils.join("\n", now)).apply();
                    renderList();
                }
            });
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    List<String> now = new ArrayList<>(java.util.Arrays.asList(sp.getString("list_" + d.op, "").split("\n")));
                    if (pos < now.size()) now.remove(pos);
                    sp.edit().putString("list_" + d.op, android.text.TextUtils.join("\n", now)).apply();
                    renderList();
                }
            });
            listBox.addView(row, lp);
        }
    }

    // ---------------- 计时 ----------------
    private void buildTimer() {
        addField(T2.ui(Tool2Activity.this,"minutes"), "25", false);
        tvTimer = new TextView(this);
        tvTimer.setText("25:00");
        tvTimer.setTextSize(52);
        tvTimer.setTypeface(Typeface.MONOSPACE);
        tvTimer.setGravity(Gravity.CENTER);
        tvTimer.setTextColor(getResources().getColor(R.color.primary));
        tvTimer.setPadding(0, dp(28), 0, dp(20));
        content.addView(tvTimer);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button start = new Button(this);
        start.setText(T2.ui(Tool2Activity.this,"start"));
        start.setAllCaps(false);
        start.setBackgroundResource(R.drawable.btn_primary);
        start.setTextColor(Color.WHITE);
        Button pause = new Button(this);
        pause.setText(T2.ui(Tool2Activity.this,"pause"));
        pause.setAllCaps(false);
        Button reset = new Button(this);
        reset.setText(T2.ui(Tool2Activity.this,"reset"));
        reset.setAllCaps(false);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(44), 1);
        blp.setMargins(dp(4), dp(6), dp(4), dp(6));
        row.addView(start, blp);
        row.addView(pause, blp);
        row.addView(reset, blp);
        content.addView(row);
        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long ms = (long) (Engines.num(inputs.get(0).getText().toString(), 25) * 60000);
                startTimer(tvTimer);
            }
        });
        pause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ticker != null) handler.removeCallbacks(ticker);
            }
        });
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ticker != null) handler.removeCallbacks(ticker);
                tvTimer.setText("25:00");
            }
        });
    }

    private void startTimer(TextView tv) {
        long ms = (long) (Engines.num(inputs.get(0).getText().toString(), 25) * 60000);
        timerEnd = System.currentTimeMillis() + ms;
        ticker = new Runnable() {
            @Override
            public void run() {
                long left = timerEnd - System.currentTimeMillis();
                if (left <= 0) {
                    tv.setText("00:00");
                    toast(T2.ui(Tool2Activity.this,"done"));
                    return;
                }
                tv.setText(String.format(java.util.Locale.US, "%02d:%02d", left / 60000, (left / 1000) % 60));
                handler.postDelayed(this, 250);
            }
        };
        handler.post(ticker);
    }

    // ---------------- 画板 ----------------
    private DrawingView dv;

    private void buildDraw() {
        dv = new DrawingView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(340));
        lp.topMargin = dp(12);
        dv.setBackgroundResource(R.drawable.card);
        dv.setColor(getResources().getColor(R.color.text));
        content.addView(dv, lp);
        LinearLayout colors = new LinearLayout(this);
        colors.setOrientation(LinearLayout.HORIZONTAL);
        int[] cs = {0xFF1B1B1F, 0xFF14367C, 0xFFB23A3A, 0xFF2E7D32, 0xFFED8B00, 0xFFFFFFFF};
        for (int col : cs) {
            View dot = new View(this);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            g.setColor(col);
            g.setStroke(dp(1), 0x33000000);
            dot.setBackground(g);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(30), dp(30));
            dlp.setMargins(dp(6), dp(12), dp(6), dp(6));
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dv.setColor(col);
                }
            });
            colors.addView(dot, dlp);
        }
        content.addView(colors);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button undo = new Button(this);
        undo.setText(T2.ui(Tool2Activity.this,"undo"));
        undo.setAllCaps(false);
        undo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dv.undo();
            }
        });
        Button clear = new Button(this);
        clear.setText(T2.ui(Tool2Activity.this,"clear"));
        clear.setAllCaps(false);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dv.clear();
            }
        });
        Button save = new Button(this);
        save.setText(T2.ui(Tool2Activity.this,"save"));
        save.setAllCaps(false);
        save.setBackgroundResource(R.drawable.btn_primary);
        save.setTextColor(Color.WHITE);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (dv.isEmpty()) {
                    toast(T2.ui(Tool2Activity.this,"empty"));
                    return;
                }
                String p = U.saveImage(Tool2Activity.this, dv.toBitmap(), U.name("wave_draw", ".png"), "image/png");
                toast(p == null ? "✕" : T2.ui(Tool2Activity.this,"saved"));
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(44), 1);
        blp.setMargins(dp(4), dp(8), dp(4), dp(8));
        row.addView(undo, blp);
        row.addView(clear, blp);
        row.addView(save, blp);
        content.addView(row);
    }

    // ---------------- 条形码 / 二维码 ----------------
    private void scanQr() {
        if (picked == null) {
            toast(T2.ui(Tool2Activity.this,"pick_first"));
            return;
        }
        try {
            Bitmap bmp = U.loadBitmap(this, picked, 1600);
            int w = bmp.getWidth(), h = bmp.getHeight();
            int[] px = new int[w * h];
            bmp.getPixels(px, 0, w, 0, 0, w, h);
            BinaryBitmap bb = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(w, h, px)));
            com.google.zxing.Result r = new MultiFormatReader().decode(bb);
            tvResult.setText(r.getText());
            U.copy(this, r.getText());
            toast(T2.ui(Tool2Activity.this,"copied"));
        } catch (Throwable e) {
            tvResult.setText(T2.ui(Tool2Activity.this,"no_code"));
        }
    }

    private void makeBarcode() {
        String s = inputs.isEmpty() ? "6901234567892" : inputs.get(0).getText().toString();
        try {
            BitMatrix m = new MultiFormatWriter().encode(s, BarcodeFormat.CODE_128, 900, 300);
            Bitmap b = Bitmap.createBitmap(m.getWidth(), m.getHeight(), Bitmap.Config.ARGB_8888);
            for (int x = 0; x < m.getWidth(); x++)
                for (int y = 0; y < m.getHeight(); y++) b.setPixel(x, y, m.get(x, y) ? Color.BLACK : Color.WHITE);
            String p = U.saveImage(this, b, U.name("wave_code", ".png"), "image/png");
            tvResult.setText(p == null ? "✕" : T2.ui(Tool2Activity.this,"saved") + "\n" + p);
        } catch (Throwable e) {
            tvResult.setText("⚠ " + e.getMessage());
        }
    }

    // ---------------- 小游戏 ----------------
    private void buildGame() {
        final int target = 1 + new Random().nextInt(100);
        TextView info = new TextView(this);
        info.setText(T2.ui(Tool2Activity.this,"guess_hint"));
        info.setTextSize(14);
        info.setTextColor(getResources().getColor(R.color.text_secondary));
        info.setPadding(0, 0, 0, dp(10));
        content.addView(info);
        EditText in = addField(T2.ui(Tool2Activity.this,"your_guess"), "", false);
        in.setInputType(InputType.TYPE_CLASS_NUMBER);
        Button b = addButton(T2.ui(Tool2Activity.this,"guess"));
        tvResult = new TextView(this);
        tvResult.setTextSize(16);
        tvResult.setPadding(dp(12), dp(14), dp(12), dp(14));
        tvResult.setTextColor(getResources().getColor(R.color.text));
        content.addView(tvResult);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    int g = Integer.parseInt(in.getText().toString().trim());
                    if (g == target) tvResult.setText(T2.ui(Tool2Activity.this,"win"));
                    else tvResult.setText(T2.ui(Tool2Activity.this, g < target ? "low" : "high"));
                } catch (Throwable e) {
                    tvResult.setText(T2.ui(Tool2Activity.this,"guess_hint"));
                }
            }
        });
    }

    private void buildTyping() {
        String[] pool = {"工具是用来省时间的，不是用来占时间的。", "把一件小事做完，比同时开始十件事更舒服。",
                "离线也能用的东西，才真正属于你。", "手机里少一点联网，心里就多一点安静。"};
        final String text = pool[new Random().nextInt(pool.length)];
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(18);
        t.setTextColor(getResources().getColor(R.color.text));
        t.setBackgroundResource(R.drawable.card);
        t.setPadding(dp(14), dp(16), dp(14), dp(16));
        content.addView(t);
        EditText in = addField(T2.ui(Tool2Activity.this,"type_here"), "", true);
        Button b = addButton(T2.ui(Tool2Activity.this,"start"));
        tvResult = new TextView(this);
        tvResult.setTextSize(16);
        tvResult.setPadding(dp(4), dp(14), dp(4), dp(14));
        tvResult.setTextColor(getResources().getColor(R.color.primary));
        content.addView(tvResult);
        final long[] st = {0};
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (st[0] == 0) {
                    st[0] = System.currentTimeMillis();
                    tvResult.setText(T2.ui(Tool2Activity.this,"typing"));
                    return;
                }
                long ms = System.currentTimeMillis() - st[0];
                String typed = in.getText().toString();
                int ok = 0;
                for (int i = 0; i < Math.min(typed.length(), text.length()); i++) if (typed.charAt(i) == text.charAt(i)) ok++;
                double cpm = typed.length() / (ms / 60000.0);
                tvResult.setText(String.format(java.util.Locale.US, T2.ui(Tool2Activity.this,"typing_result"), ms / 1000.0, cpm, ok * 100.0 / text.length()));
                st[0] = 0;
            }
        });
    }

    private void buildReaction() {
        final TextView pad = new TextView(this);
        pad.setText(T2.ui(Tool2Activity.this,"tap_start"));
        pad.setTextSize(20);
        pad.setGravity(Gravity.CENTER);
        pad.setTextColor(Color.WHITE);
        pad.setBackgroundColor(0xFF14367C);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(260));
        lp.topMargin = dp(10);
        content.addView(pad, lp);
        tvResult = new TextView(this);
        tvResult.setTextSize(16);
        tvResult.setPadding(dp(4), dp(16), dp(4), dp(16));
        tvResult.setTextColor(getResources().getColor(R.color.text));
        content.addView(tvResult);
        final int[] state = {0};
        final long[] t0 = {0};
        pad.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (state[0] == 0) {
                    state[0] = 1;
                    pad.setBackgroundColor(0xFFB23A3A);
                    pad.setText(T2.ui(Tool2Activity.this,"wait"));
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            state[0] = 2;
                            t0[0] = System.currentTimeMillis();
                            pad.setBackgroundColor(0xFF2E7D32);
                            pad.setText(T2.ui(Tool2Activity.this,"tap_now"));
                        }
                    }, 900 + new Random().nextInt(2200));
                } else if (state[0] == 2) {
                    long ms = System.currentTimeMillis() - t0[0];
                    state[0] = 0;
                    pad.setBackgroundColor(0xFF14367C);
                    pad.setText(T2.ui(Tool2Activity.this,"tap_start"));
                    tvResult.setText(String.format(java.util.Locale.US, T2.ui(Tool2Activity.this,"reaction_result"), (double) ms)
                            + (ms < 250 ? "  🔥" : ""));
                } else {
                    state[0] = 0;
                    pad.setText(T2.ui(Tool2Activity.this,"too_early"));
                }
            }
        });
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ticker != null) handler.removeCallbacks(ticker);
    }
}