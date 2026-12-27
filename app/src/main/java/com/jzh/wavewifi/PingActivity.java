package com.jzh.wavewifi;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ping 网络检测：输入域名 / 网址 / IP，用 TCP 握手耗时当 ping 值（安卓同样不允许原始 ICMP），
 * 连续探测若干次，给出延迟、丢包与图形化的柱状结果。
 */
public class PingActivity extends BaseActivity {

    private static final int[] PORTS = {443, 80, 22, 53};
    private static final int[] COUNTS = {2, 4, 6, 8};

    private EditText etHost;
    private int portIdx = 0;
    private int countIdx = 1;
    private boolean running = false;

    private final List<Integer> samples = new ArrayList<>();
    private final List<TextView> portChips = new ArrayList<>();
    private final List<TextView> countChips = new ArrayList<>();

    private TextView tvAvg;
    private TextView tvQuality;
    private TextView tvWait;
    private LinearLayout statsRow;
    private LinearLayout barsHolder;
    private TextView btnStart;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newSingleThreadExecutor();

    private int runningCount = 0;
    private int targetCount = 4;
    private int color = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tool);
        padSystemBars(R.id.root);
        ((TextView) findViewById(R.id.header_title)).setText(R.string.ping_title);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        color = Palette.primary(this);
        build();
    }

    @Override
    protected void onDestroy() {
        pool.shutdownNow();
        super.onDestroy();
    }

    // ---------------- 界面 ----------------

    private float dens() {
        return getResources().getDisplayMetrics().density;
    }

    private GradientDrawable round(int r) {
        return Palette.round(this, r, dens());
    }

    private GradientDrawable solid(int r, int c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(r * dens());
        d.setColor(c);
        return d;
    }

    private static int alpha(int c, float f) {
        return (c & 0x00FFFFFF) | ((int) (255 * f) << 24);
    }

    private void build() {
        LinearLayout content = (LinearLayout) findViewById(R.id.content);
        content.addView(headerCard());
        content.addView(hostCard());
        content.addView(optionCard());
        content.addView(startButton());
        content.addView(resultCard());

        TextView note = new TextView(this);
        note.setText(R.string.ping_note);
        note.setTextSize(11);
        note.setTextColor(Palette.sub(this));
        note.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(12);
        nlp.leftMargin = dp(4);
        nlp.rightMargin = dp(4);
        content.addView(note, nlp);
    }

    private View headerCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(15), dp(15), dp(15), dp(15));
        card.setBackground(round(20));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_ping);
        icon.setColorFilter(color);
        GradientDrawable badge = new GradientDrawable();
        badge.setCornerRadius(dp(15));
        badge.setColor(alpha(color, 0.14f));
        icon.setBackground(badge);
        icon.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.addView(icon, new LinearLayout.LayoutParams(dp(54), dp(54)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        tlp.leftMargin = dp(13);
        card.addView(texts, tlp);

        TextView title = new TextView(this);
        title.setText(R.string.ping_title);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Palette.text(this));
        texts.addView(title);

        TextView desc = new TextView(this);
        desc.setText(R.string.ping_desc);
        desc.setTextSize(12);
        desc.setTextColor(Palette.sub(this));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(3);
        texts.addView(desc, dlp);
        return card;
    }

    private View hostCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(12), dp(15), dp(13));
        card.setBackground(round(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(9);
        card.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        View dot = new View(this);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(alpha(color, 0.75f));
        dg.setSize(dp(6), dp(6));
        dot.setBackground(dg);
        head.addView(dot, new LinearLayout.LayoutParams(dp(6), dp(6)));

        TextView label = new TextView(this);
        label.setText(R.string.ping_host);
        label.setTextSize(12.5f);
        label.setTextColor(Palette.sub(this));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.leftMargin = dp(7);
        head.addView(label, llp);

        View sp = new View(this);
        head.addView(sp, new LinearLayout.LayoutParams(0, dp(1), 1));

        TextView online = new TextView(this);
        online.setText(R.string.ping_online);
        online.setTextSize(10);
        online.setTypeface(Typeface.DEFAULT_BOLD);
        online.setTextColor(color);
        online.setPadding(dp(6), dp(2), dp(6), dp(2));
        online.setBackground(solid(100, alpha(color, 0.14f)));
        head.addView(online);
        card.addView(head);

        etHost = new EditText(this);
        etHost.setHint(R.string.ping_host_hint);
        etHost.setTextSize(16);
        etHost.setSingleLine(true);
        etHost.setTextColor(Palette.text(this));
        etHost.setHintTextColor(alpha(Palette.sub(this), 0.7f));
        etHost.setBackground(null);
        etHost.setTypeface(Typeface.MONOSPACE);
        etHost.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        etHost.setPadding(dp(1), dp(9), dp(1), dp(2));
        card.addView(etHost);
        return card;
    }

    private View optionCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(12), dp(15), dp(13));
        card.setBackground(round(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(this);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(alpha(color, 0.75f));
        dg.setSize(dp(6), dp(6));
        dot.setBackground(dg);
        head.addView(dot, new LinearLayout.LayoutParams(dp(6), dp(6)));
        TextView label = new TextView(this);
        label.setText(R.string.ping_port_count);
        label.setTextSize(12.5f);
        label.setTextColor(Palette.sub(this));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.leftMargin = dp(7);
        head.addView(label, llp);
        card.addView(head);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < PORTS.length; i++) {
            final int idx = i;
            TextView c = chip(String.valueOf(PORTS[i]));
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pressFeedback(v);
                    portIdx = idx;
                    for (int k = 0; k < portChips.size(); k++) styleChip(portChips.get(k), k == portIdx);
                }
            });
            portChips.add(c);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = dp(8);
            row.addView(c, clp);
        }
        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(dp(6), dp(1)));

        for (int i = 0; i < COUNTS.length; i++) {
            final int idx = i;
            TextView c = chip("×" + COUNTS[i]);
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pressFeedback(v);
                    countIdx = idx;
                    for (int k = 0; k < countChips.size(); k++) styleChip(countChips.get(k), k == countIdx);
                }
            });
            countChips.add(c);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = dp(8);
            row.addView(c, clp);
        }
        for (int i = 0; i < portChips.size(); i++) styleChip(portChips.get(i), i == portIdx);
        for (int i = 0; i < countChips.size(); i++) styleChip(countChips.get(i), i == countIdx);
        hsv.addView(row);
        card.addView(hsv);
        return card;
    }

    private TextView chip(String text) {
        TextView c = new TextView(this);
        c.setText(text);
        c.setTextSize(13);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(15), dp(9), dp(15), dp(9));
        c.setBackground(solid(13, Palette.field(this)));
        c.setTextColor(Palette.text(this));
        return c;
    }

    private void styleChip(TextView c, boolean selected) {
        c.setBackground(solid(13, selected ? color : Palette.field(this)));
        c.getPaint().setFakeBoldText(selected);
        c.setTextColor(selected ? Palette.onPrimary(this) : Palette.text(this));
    }

    private View startButton() {
        btnStart = new TextView(this);
        btnStart.setText(R.string.ping_start);
        btnStart.setTextSize(16);
        btnStart.setTypeface(Typeface.DEFAULT_BOLD);
        btnStart.setTextColor(Palette.onPrimary(this));
        btnStart.setGravity(Gravity.CENTER);
        btnStart.setBackground(solid(16, color));
        btnStart.setPadding(0, dp(15), 0, dp(15));
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                start();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        btnStart.setLayoutParams(lp);
        return btnStart;
    }

    private View resultCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(13), dp(15), dp(15));
        card.setBackground(round(20));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText(R.string.ping_result);
        t.setTextSize(12);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Palette.sub(this));
        head.addView(t);
        View sp = new View(this);
        head.addView(sp, new LinearLayout.LayoutParams(0, dp(1), 1));
        TextView copy = new TextView(this);
        copy.setText(R.string.panel_copy);
        copy.setTextSize(12);
        copy.setTextColor(color);
        copy.setPadding(dp(8), dp(4), dp(4), dp(4));
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("Wave", summary()));
                Toast.makeText(PingActivity.this, T.of("已复制"), Toast.LENGTH_SHORT).show();
            }
        });
        head.addView(copy);
        card.addView(head);

        LinearLayout bigRow = new LinearLayout(this);
        bigRow.setOrientation(LinearLayout.HORIZONTAL);
        bigRow.setGravity(Gravity.BOTTOM);

        tvAvg = new TextView(this);
        tvAvg.setText("—");
        tvAvg.setTextSize(44);
        tvAvg.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        tvAvg.setTextColor(Palette.sub(this));
        bigRow.addView(tvAvg);

        TextView unit = new TextView(this);
        unit.setText("ms");
        unit.setTextSize(15);
        unit.setTypeface(Typeface.DEFAULT_BOLD);
        unit.setTextColor(Palette.sub(this));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = dp(6);
        ulp.bottomMargin = dp(8);
        bigRow.addView(unit, ulp);

        View sp2 = new View(this);
        bigRow.addView(sp2, new LinearLayout.LayoutParams(0, dp(1), 1));

        tvQuality = new TextView(this);
        tvQuality.setTextSize(13);
        tvQuality.setTypeface(Typeface.DEFAULT_BOLD);
        tvQuality.setTextColor(Palette.sub(this));
        tvQuality.setGravity(Gravity.END);
        tvQuality.setMaxLines(2);
        tvQuality.setMaxWidth(dp(170));
        bigRow.addView(tvQuality);
        card.addView(bigRow);

        tvWait = new TextView(this);
        tvWait.setText(R.string.panel_empty);
        tvWait.setTextSize(13);
        tvWait.setTextColor(Palette.sub(this));
        tvWait.setPadding(0, dp(8), 0, dp(4));
        card.addView(tvWait);

        barsHolder = new LinearLayout(this);
        barsHolder.setOrientation(LinearLayout.HORIZONTAL);
        barsHolder.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(110));
        blp.topMargin = dp(6);
        card.addView(barsHolder, blp);

        statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(10);
        card.addView(statsRow, slp);
        return card;
    }

    // ---------------- 探测 ----------------

    private void start() {
        String raw = etHost.getText().toString().trim();
        final String host = cleanHost(raw);
        if (host.isEmpty()) {
            Toast.makeText(this, T.of("内容不能为空"), Toast.LENGTH_SHORT).show();
            return;
        }
        final int port = PORTS[portIdx];
        targetCount = COUNTS[countIdx];

        running = true;
        runningCount = 0;
        samples.clear();
        btnStart.setEnabled(false);
        btnStart.setText(R.string.ping_running);
        btnStart.setBackground(solid(16, alpha(color, 0.55f)));
        tvAvg.setText("—");
        tvAvg.setTextColor(Palette.sub(this));
        tvQuality.setText("");
        tvWait.setText(R.string.ping_wait);
        tvWait.setVisibility(View.VISIBLE);
        barsHolder.removeAllViews();
        statsRow.removeAllViews();

        for (int i = 0; i < targetCount; i++) {
            samples.add(-1);
        }
        drawBars();

        for (int i = 0; i < targetCount; i++) {
            final int idx = i;
            ui.postDelayed(new Runnable() {
                @Override
                public void run() {
                    probe(host, port, idx);
                }
            }, i * 300L);
        }
    }

    private void probe(final String host, final int port, final int idx) {
        pool.execute(new Runnable() {
            @Override
            public void run() {
                long ms = -1;
                Socket socket = new Socket();
                long t0 = System.nanoTime();
                try {
                    socket.connect(new InetSocketAddress(host, port), 2500);
                    ms = (System.nanoTime() - t0) / 1000000L;
                } catch (Exception ignored) {
                } finally {
                    try {
                        socket.close();
                    } catch (Exception ignored) {
                    }
                }
                final long value = ms;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        onSample(idx, value);
                    }
                });
            }
        });
    }

    private void onSample(int idx, long ms) {
        if (idx < samples.size()) samples.set(idx, (int) ms);
        runningCount++;
        drawBars();
        updateStats();
        if (runningCount >= targetCount) {
            running = false;
            btnStart.setEnabled(true);
            btnStart.setText(R.string.ping_start);
            btnStart.setBackground(solid(16, color));
            tvWait.setVisibility(statsRow.getChildCount() > 0 ? View.GONE : View.VISIBLE);
        }
    }

    private void updateStats() {
        int ok = 0;
        long min = Long.MAX_VALUE, max = 0, sum = 0;
        for (int v : samples) {
            if (v >= 0) {
                ok++;
                min = Math.min(min, v);
                max = Math.max(max, v);
                sum += v;
            }
        }
        statsRow.removeAllViews();
        if (ok == 0) {
            if (!running) {
                tvAvg.setText("—");
                tvAvg.setTextColor(Palette.danger(this));
                tvQuality.setText(R.string.ping_fail);
                tvQuality.setTextColor(Palette.danger(this));
                tvWait.setVisibility(View.GONE);
            }
            return;
        }
        long avg = sum / ok;
        int c = avg < 60 ? 0xFF57C785 : avg < 150 ? 0xFFE7B84B : 0xFFD8624A;
        tvAvg.setText(String.valueOf(avg));
        tvAvg.setTextColor(c);
        tvQuality.setTextSize(13);
        tvQuality.setTextColor(c);
        int loss = samples.size() - ok;
        if (loss > 0) {
            tvQuality.setText(R.string.ping_lossy);
        } else {
            tvQuality.setText(avg < 60 ? R.string.ping_fast : avg < 150 ? R.string.ping_fair : R.string.ping_slow);
        }
        tvWait.setVisibility(ok > 0 ? View.GONE : View.VISIBLE);

        statsRow.addView(statBlock(getString(R.string.ping_min), min + " ms"));
        statsRow.addView(statBlock(getString(R.string.ping_max), max + " ms"));
        statsRow.addView(statBlock(getString(R.string.ping_loss), loss + "/" + samples.size()));
    }

    private View statBlock(String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, dp(8), 0, dp(8));
        box.setBackground(solid(12, Palette.field(this)));

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(13);
        v.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        v.setTextColor(Palette.text(this));
        box.addView(v);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(10);
        l.setTextColor(Palette.sub(this));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = dp(2);
        box.addView(l, llp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.rightMargin = dp(8);
        box.setLayoutParams(lp);
        return box;
    }

    private void drawBars() {
        barsHolder.removeAllViews();
        int n = Math.max(1, samples.size());
        for (int i = 0; i < samples.size(); i++) {
            barsHolder.addView(new Bar(this, samples.get(i), n));
        }
    }

    private String summary() {
        StringBuilder sb = new StringBuilder();
        sb.append(etHost.getText().toString().trim()).append(" · TCP ").append(PORTS[portIdx]).append('\n');
        for (int i = 0; i < samples.size(); i++) {
            int v = samples.get(i);
            sb.append(i + 1).append(": ").append(v >= 0 ? v + " ms" : "timeout").append('\n');
        }
        return sb.toString();
    }

    private static String cleanHost(String raw) {
        String s = raw;
        int idx = s.indexOf("://");
        if (idx >= 0) s = s.substring(idx + 3);
        int slash = s.indexOf('/');
        if (slash >= 0) s = s.substring(0, slash);
        int at = s.indexOf('@');
        if (at >= 0) s = s.substring(at + 1);
        // 带端口的写法：host:port（IPv6 的方括号交给系统解析）
        if (!s.startsWith("[") && s.indexOf(':') > 0 && s.indexOf(':') == s.lastIndexOf(':')) {
            String port = s.substring(s.indexOf(':') + 1);
            try {
                Integer.parseInt(port);
                s = s.substring(0, s.indexOf(':'));
            } catch (Exception ignored) {
            }
        }
        return s.trim();
    }

    @Override
    public void onBackPressed() {
        if (running) {
            running = false;
            ui.removeCallbacksAndMessages(null);
            pool.shutdownNow();
        }
        closePage();
    }

    /** 单根竖条：连通 = 按耗时取高，超时 = 矮灰条 + × */
    static class Bar extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int ms;
        private final int total;

        Bar(Context c, int ms, int total) {
            super(c);
            this.ms = ms;
            this.total = total;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec) / Math.max(1, total);
            setMeasuredDimension(w, dp(110));
        }

        private int dp(float v) {
            return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float barW = Math.max(dp(10), w - dp(10));
            float left = (w - barW) / 2f;
            float maxH = h - dp(22);
            float bh;
            int c;
            String label;
            if (ms < 0) {
                bh = dp(10);
                c = alpha(Palette.sub(getContext()), 0.25f);
                label = "×";
            } else {
                bh = Math.max(dp(14), Math.min(ms, 500) / 500f * maxH);
                int base = ms < 60 ? 0xFF57C785 : ms < 150 ? 0xFFE7B84B : 0xFFD8624A;
                c = base;
                label = String.valueOf(ms);
            }
            p.setColor(c);
            RectF rf = new RectF(left, h - dp(16) - bh, left + barW, h - dp(16));
            cv.drawRoundRect(rf, dp(4), dp(4), p);

            p.setColor(Palette.sub(getContext()));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(dp(10));
            cv.drawText(label, w / 2f, h - dp(3), p);
        }
    }
}
