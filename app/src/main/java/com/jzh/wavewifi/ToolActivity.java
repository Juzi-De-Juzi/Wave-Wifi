package com.jzh.wavewifi;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;

/** 通用工具页：按 Tools 里的元数据搭表单，compute() 负责 21 个公式/文本类工具 */
public class ToolActivity extends BaseActivity {

    private Tools.Def def;
    private final List<View> inputs = new ArrayList<>();
    private final List<int[]> choiceIdx = new ArrayList<>();
    private TextView tvResult;
    private Handler handler = new Handler();
    private Runnable ticker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tool);
        padSystemBars(R.id.root);
        String id = getIntent().getStringExtra("tool");
        def = Tools.find(id);
        if (def == null) {
            finish();
            return;
        }
        ((TextView) findViewById(R.id.header_title)).setText(Tools.title(this, def));
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        build();
    }

    private void build() {
        LinearLayout content = (LinearLayout) findViewById(R.id.content);

        TextView desc = new TextView(this);
        desc.setText(Tools.desc(this, def));
        desc.setTextSize(13);
        desc.setTextColor(getResources().getColor(R.color.text_secondary));
        desc.setPadding(0, 0, 0, dp(12));
        content.addView(desc);

        for (Tools.Field f : def.fields) {
            addLabel(content, f.label);
            if (f.type == Tools.CHOICE) {
                addChips(content, f);
            } else {
                EditText et = new EditText(this);
                et.setTextSize(15);
                et.setText(f.def);
                et.setHint(T.of(f.hint));
                et.setSingleLine(f.type != Tools.MULTI);
                if (f.type == Tools.MULTI) {
                    et.setMinLines(3);
                    et.setGravity(Gravity.TOP);
                }
                if (f.type == Tools.NUM) {
                    et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                            | InputType.TYPE_NUMBER_FLAG_SIGNED);
                }
                et.setBackgroundResource(R.drawable.card);
                et.setPadding(dp(12), dp(10), dp(12), dp(10));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(10);
                content.addView(et, lp);
                inputs.add(et);
            }
        }

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        String[] acts = def.actions != null ? def.actions : new String[]{T.of("计算")};
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < acts.length; i++) {
            final int act = i;
            TextView b = new TextView(this);
            b.setText(T.of(acts[i]));
            b.setTextSize(14);
            b.setTextColor(Color.WHITE);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setGravity(Gravity.CENTER);
            b.setBackgroundResource(R.drawable.ripple_primary);
            b.setPadding(dp(16), dp(10), dp(16), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pressFeedback(v);
                    compute(act);
                }
            });
            row.addView(b, lp);
        }
        hsv.addView(row);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(14);
        content.addView(hsv, hlp);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.card);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        tvResult = new TextView(this);
        tvResult.setTextSize(15);
        tvResult.setTextColor(getResources().getColor(R.color.text));
        tvResult.setTextIsSelectable(true);
        tvResult.setText(T.of(T.of("结果会显示在这里")));
        card.addView(tvResult);

        TextView copy = new TextView(this);
        copy.setText(T.of("复制结果"));
        copy.setTextSize(13);
        copy.setTextColor(getResources().getColor(R.color.primary));
        copy.setPadding(0, dp(10), 0, 0);
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText(T.of("Wave"), tvResult.getText().toString()));
                toast(T.of("已复制"));
            }
        });
        card.addView(copy);
        content.addView(card);

        // TOTP 每 30 秒跳一次
        if ("21".equals(def.id)) {
            ticker = new Runnable() {
                @Override
                public void run() {
                    compute(0);
                    handler.postDelayed(this, 1000);
                }
            };
            handler.post(ticker);
        }
    }

    private void addLabel(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(T.of(text));
        tv.setTextSize(13);
        tv.setTextColor(getResources().getColor(R.color.text_secondary));
        tv.setPadding(dp(2), dp(2), 0, dp(6));
        parent.addView(tv);
    }

    private void addChips(LinearLayout parent, Tools.Field f) {
        final int[] sel = {0};
        choiceIdx.add(sel);
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final List<TextView> chips = new ArrayList<>();
        for (int i = 0; i < f.opts.length; i++) {
            final int idx = i;
            TextView c = new TextView(this);
            c.setText(T.of(f.opts[i]));
            c.setTextSize(13);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(14), dp(8), dp(14), dp(8));
            c.setBackgroundResource(R.drawable.chip_unsel);
            c.setTextColor(getResources().getColor(R.color.text));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sel[0] = idx;
                    for (int k = 0; k < chips.size(); k++) {
                        chips.get(k).setBackgroundResource(k == idx ? R.drawable.chip_sel : R.drawable.chip_unsel);
                        chips.get(k).setTextColor(k == idx ? Color.WHITE : getResources().getColor(R.color.text));
                    }
                }
            });
            chips.add(c);
            row.addView(c, lp);
        }
        chips.get(0).setBackgroundResource(R.drawable.chip_sel);
        chips.get(0).setTextColor(Color.WHITE);
        hsv.addView(row);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        parent.addView(hsv, lp);
    }

    /** 第 i 个输入框（跳过 CHOICE） */
    private String s(int i) {
        int seen = 0;
        for (int f = 0; f < def.fields.length; f++) {
            if (def.fields[f].type == Tools.CHOICE) continue;
            if (seen == i) return ((EditText) inputs.get(seen)).getText().toString().trim();
            seen++;
        }
        return "";
    }

    private double d(int i) {
        try {
            return Double.parseDouble(s(i));
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    private void toast(String t) {
        Toast.makeText(this, t, Toast.LENGTH_SHORT).show();
    }

    private void show(String t) {
        tvResult.setText(t);
    }

    private String f2(double v) {
        return String.format(Locale.CHINA, "%.2f", v);
    }

    private String num(double v) {
        if (Math.abs(v - Math.round(v)) < 0.0001) return String.valueOf((long) Math.round(v));
        return String.format(Locale.CHINA, "%.4f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private void compute(int act) {
        String r;
        try {
            r = calc(act);
        } catch (Exception e) {
            r = T.of("计算失败：") + e.getMessage();
        }
        show(r);
    }

    /** 供 Extra 引擎取输入 */
    String in(int i) { return s(i); }

    /** 供 Extra 引擎取第 k 组选择 */
    int ci(int k) { return choiceIdx.get(k)[0]; }

    private String calc(int act) throws Exception {
        String id = def.id;
        int tid;
        try { tid = Integer.parseInt(id); } catch (Exception e) { tid = 0; }
        if (tid >= 51 && tid <= 99 && !"71".equals(id) && !"72".equals(id) && !"73".equals(id)
                && !"74".equals(id) && !"76".equals(id) && !"77".equals(id) && !"80".equals(id))
            return Extra.run(id, act, this);
        if ("1".equals(id)) return sleep();
        if ("2".equals(id)) return dateCalc();
        if ("3".equals(id)) return birthday();
        if ("4".equals(id)) return units();
        if ("5".equals(id)) return resistor();
        if ("6".equals(id)) return ohm();
        if ("7".equals(id)) return dof();
        if ("8".equals(id)) return pace();
        if ("9".equals(id)) return bmi();
        if ("10".equals(id)) return sunmoon();
        if ("11".equals(id)) return timestamp();
        if ("12".equals(id)) return cron(act);
        if ("13".equals(id)) return regex(act);
        if ("14".equals(id)) return json(act);
        if ("15".equals(id)) return codec(act);
        if ("16".equals(id)) return hash(act);
        if ("17".equals(id)) return gen(act);
        if ("18".equals(id)) return color(act);
        if ("21".equals(id)) return totp();
        if ("23".equals(id)) return password(act);
        if ("25".equals(id)) return textSecret(act);
        return T.of("该工具尚未接入");
    }

    // ---------- 1 睡眠 ----------
    private String sleep() {
        String w = s(0);
        int h = Integer.parseInt(w.split(":")[0]);
        int m = Integer.parseInt(w.split(":")[1]);
        int wake = h * 60 + m;
        StringBuilder sb = new StringBuilder();
        sb.append(T.of("按 90 分钟一个睡眠周期、预留 15 分钟入睡："));
        for (int c = 6; c >= 3; c--) {
            int t = wake - (c * 90 + 15);
            sb.append(c).append(" " + T.of("个周期（")).append(c * 90 / 60).append("h").append(c * 90 % 60 == 0 ? "" : (c * 90 % 60) + "m")
                    .append("）→ ").append(hm(t)).append(" " + T.of("入睡"));
        }
        Calendar now = Calendar.getInstance();
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        sb.append(T.of("现在（")).append(hm(nowMin)).append(T.of("）入睡，建议起床："));
        for (int c = 3; c <= 6; c++) {
            sb.append(hm(nowMin + c * 90 + 15)).append("（").append(c).append(" " + T.of("周期）"));
        }
        return sb.toString();
    }

    private String hm(int total) {
        total = ((total % 1440) + 1440) % 1440;
        return String.format(Locale.CHINA, "%02d:%02d", total / 60, total % 60);
    }

    // ---------- 2 日期 ----------
    private SimpleDateFormat df() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
    }

    private String dateCalc() throws Exception {
        Date start = df().parse(s(0));
        int add = (int) d(1);
        Calendar c = Calendar.getInstance();
        c.setTime(start);
        c.add(Calendar.DAY_OF_YEAR, add);
        String plus = df().format(c.getTime());
        StringBuilder sb = new StringBuilder();
        sb.append(s(0)).append(" " + T.of("加") + " ").append(add).append(" " + T.of("天 =") + " ").append(plus)
                .append("（").append(week(c)).append("）\n");
        if (!s(2).isEmpty()) {
            Date end = df().parse(s(2));
            long diff = (end.getTime() - start.getTime()) / 86400000L;
            sb.append(T.of("与") + " ").append(s(2)).append(" " + T.of("相差") + " ").append(diff).append(" " + T.of("天"))
                    .append(diff < 0 ? T.of("（过去）") : T.of("（未来）")).append("\n");
        }
        Calendar c2 = Calendar.getInstance();
        c2.setTime(start);
        sb.append(T.of("当年第") + " ").append(c2.get(Calendar.DAY_OF_YEAR)).append(" " + T.of("天"));
        long ms = start.getTime() - System.currentTimeMillis();
        sb.append(T.of("距今天") + " ").append(Math.abs(ms / 86400000L)).append(ms >= 0 ? " " + T.of("天后") : " " + T.of("天前"));
        return sb.toString();
    }

    private String week(Calendar c) {
        String[] w = {T.of("周日"), T.of("周一"), T.of("周二"), T.of("周三"), T.of("周四"), T.of("周五"), T.of("周六")};
        return w[c.get(Calendar.DAY_OF_WEEK) - 1];
    }

    // ---------- 3 生日 ----------
    private String birthday() throws Exception {
        Date b = df().parse(s(0));
        Calendar born = Calendar.getInstance();
        born.setTime(b);
        Calendar now = Calendar.getInstance();
        int age = now.get(Calendar.YEAR) - born.get(Calendar.YEAR);
        Calendar thisYear = (Calendar) born.clone();
        thisYear.set(Calendar.YEAR, now.get(Calendar.YEAR));
        if (thisYear.getTimeInMillis() < midnight(now)) {
            age--;
            thisYear.add(Calendar.YEAR, 1);
        }
        long days = (midnight(thisYear) - midnight(now)) / 86400000L;
        StringBuilder sb = new StringBuilder();
        sb.append(T.of("出生日期：")).append(s(0)).append("（").append(week(born)).append("）\n");
        sb.append(T.of("周岁：")).append(Math.max(0, age)).append(" " + T.of("岁"));
        sb.append(T.of("已出生：")).append((midnight(now) - midnight(born)) / 86400000L).append(" " + T.of("天"));
        if (days == 0) {
            sb.append(T.of("今天就是生日，生日快乐！"));
        } else {
            sb.append(T.of("下一个生日：")).append(df().format(thisYear.getTime()))
                    .append("（").append(week(thisYear)).append("）\n");
            sb.append(T.of("还有") + " ").append(days).append(" " + T.of("天"));
        }
        sb.append(T.of("星座：")).append(zodiac(born)).append("\n");
        sb.append(T.of("生肖：")).append(shengxiao(born.get(Calendar.YEAR)));
        return sb.toString();
    }

    private long midnight(Calendar c) {
        Calendar x = (Calendar) c.clone();
        x.set(Calendar.HOUR_OF_DAY, 0);
        x.set(Calendar.MINUTE, 0);
        x.set(Calendar.SECOND, 0);
        x.set(Calendar.MILLISECOND, 0);
        return x.getTimeInMillis();
    }

    private String zodiac(Calendar b) {
        int m = b.get(Calendar.MONTH) + 1;
        int d = b.get(Calendar.DAY_OF_MONTH);
        int[] cut = {20, 19, 21, 20, 21, 22, 23, 23, 23, 24, 23, 22};
        String[] z = {T.of("摩羯"), T.of("水瓶"), T.of("双鱼"), T.of("白羊"), T.of("金牛"), T.of("双子"), T.of("巨蟹"), T.of("狮子"), T.of("处女"), T.of("天秤"), T.of("天蝎"), T.of("射手"), T.of("摩羯")};
        return z[m - 1 + (d >= cut[m - 1] ? 1 : 0)];
    }

    private String shengxiao(int y) {
        String[] a = {T.of("鼠"), T.of("牛"), T.of("虎"), T.of("兔"), T.of("龙"), T.of("蛇"), T.of("马"), T.of("羊"), T.of("猴"), T.of("鸡"), T.of("狗"), T.of("猪")};
        return a[((y - 4) % 12 + 12) % 12];
    }

    // ---------- 4 单位 ----------
    private String units() {
        int cat = choiceIdx.get(0)[0];
        double v = d(0);
        StringBuilder sb = new StringBuilder();
        switch (cat) {
            case 0:
                sb.append(T.of("米") + " ").append(num(v)).append(T.of("毫米") + " ").append(num(v * 1000))
                        .append(T.of("厘米") + " ").append(num(v * 100)).append(T.of("千米") + " ").append(num(v / 1000))
                        .append(T.of("英寸") + " ").append(num(v / 0.0254)).append(T.of("英尺") + " ").append(num(v / 0.3048))
                        .append(T.of("英里") + " ").append(num(v / 1609.344));
                break;
            case 1:
                sb.append(T.of("平方米") + " ").append(num(v)).append(T.of("平方厘米") + " ").append(num(v * 10000))
                        .append(T.of("平方千米") + " ").append(num(v / 1e6)).append(T.of("亩") + " ").append(num(v / 666.6667))
                        .append(T.of("公顷") + " ").append(num(v / 10000)).append(T.of("平方英尺") + " ").append(num(v / 0.092903));
                break;
            case 2:
                sb.append(T.of("升") + " ").append(num(v)).append(T.of("毫升") + " ").append(num(v * 1000))
                        .append(T.of("立方米") + " ").append(num(v / 1000)).append(T.of("加仑(美)") + " ").append(num(v / 3.78541))
                        .append(T.of("立方英尺") + " ").append(num(v / 28.3168));
                break;
            case 3:
                sb.append(T.of("千克") + " ").append(num(v)).append(T.of("克") + " ").append(num(v * 1000))
                        .append(T.of("吨") + " ").append(num(v / 1000)).append(T.of("斤") + " ").append(num(v * 2))
                        .append(T.of("磅") + " ").append(num(v * 2.20462)).append(T.of("盎司") + " ").append(num(v * 35.274));
                break;
            case 4:
                sb.append(T.of("摄氏度") + " ").append(num(v)).append(T.of("华氏度") + " ").append(num(v * 9 / 5 + 32))
                        .append(T.of("开尔文") + " ").append(num(v + 273.15));
                break;
            case 5:
                sb.append(T.of("字节 B") + " ").append(num(v)).append("\nKB ").append(num(v / 1024))
                        .append("\nMB ").append(num(v / 1048576)).append("\nGB ").append(num(v / 1073741824.0))
                        .append("\nTB ").append(num(v / 1099511627776.0));
                break;
            default:
                sb.append(T.of("米/秒") + " ").append(num(v)).append(T.of("千米/小时") + " ").append(num(v * 3.6))
                        .append(T.of("英里/小时") + " ").append(num(v * 2.23694)).append(T.of("节") + " ").append(num(v * 1.94384));
        }
        return sb.toString();
    }

    // ---------- 5 电阻色环 ----------
    private String resistor() {
        int a = choiceIdx.get(0)[0];
        int b = choiceIdx.get(1)[0];
        int m = choiceIdx.get(2)[0];
        double val = (a * 10 + b) * Math.pow(10, m);
        String[] tol = {T.of("±5%（金）"), T.of("±10%（银）"), T.of("±1%（棕）"), T.of("±2%（红）")};
        StringBuilder sb = new StringBuilder();
        sb.append(T.of("阻值：")).append(ohmText(val)).append("\n");
        sb.append(T.of("误差：")).append(tol[choiceIdx.get(3)[0]]).append("\n");
        sb.append(T.of("范围：")).append(ohmText(val * 0.95)).append(" ~ ").append(ohmText(val * 1.05));
        return sb.toString();
    }

    private String ohmText(double r) {
        if (r >= 1e6) return num(r / 1e6) + " MΩ";
        if (r >= 1e3) return num(r / 1e3) + " kΩ";
        return num(r) + " Ω";
    }

    // ---------- 6 LED ----------
    private String ohm() {
        double vs = d(0), vf = d(1), ma = d(2);
        double i = ma / 1000.0;
        if (i <= 0) return T.of("电流要大于 0");
        double r = (vs - vf) / i;
        if (r <= 0) return T.of("电源电压必须高于 LED 压降！");
        double p = (vs - vf) * i;
        double[] e24 = {10, 11, 12, 13, 15, 16, 18, 20, 22, 24, 27, 30, 33, 36, 39, 43, 47, 51, 56, 62, 68, 75, 82, 91};
        double best = 0;
        for (double x : e24) {
            if (x >= r) {
                best = x;
                break;
            }
        }
        if (best == 0) best = 100;
        double mult = Math.pow(10, Math.floor(Math.log10(best)));
        while (best < r) {
            mult *= 10;
            best = e24[0] * mult;
            for (double x : e24) {
                best = x * mult;
                if (best >= r) break;
            }
            if (best >= r) break;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(T.of("理论电阻：")).append(ohmText(r)).append("\n");
        sb.append(T.of("常用 E24 取值：")).append(ohmText(best)).append("\n");
        sb.append(T.of("取该值后实际电流：")).append(f2((vs - vf) / best * 1000)).append(" mA\n");
        sb.append(T.of("电阻功耗：")).append(f2(p)).append(" " + T.of("W → 选") + " ").append(p > 0.125 ? T.of("1/4W 或更大") : "1/4W").append(" " + T.of("足够"));
        return sb.toString();
    }

    // ---------- 7 景深 ----------
    private String dof() {
        double f = d(0), N = d(1), dist = d(2) * 1000, shutter = d(3);
        double c = 0.03;
        double H = f * f / (N * c) + f;
        double near = dist * (H - f) / (H + dist - 2 * f);
        double far = dist < H ? dist * (H - f) / (H - dist) : Double.POSITIVE_INFINITY;
        StringBuilder sb = new StringBuilder();
        sb.append(T.of("超焦距：")).append(num(H / 1000)).append(" m\n");
        sb.append(T.of("景深范围：")).append(num(near / 1000)).append(" m ~ ")
                .append(far == Double.POSITIVE_INFINITY ? "∞" : num(far / 1000) + " m").append("\n");
        sb.append(T.of("景深总深度：")).append(far == Double.POSITIVE_INFINITY ? T.of("无限远") : num((far - near) / 1000) + " m").append("\n\n");
        sb.append(T.of("ND 减光后快门（从") + " ").append(num(shutter)).append(" " + T.of("s 起）："));
        String[] nd = {"ND2", "ND4", "ND8", "ND16", "ND64", "ND1000"};
        int[] stops = {1, 2, 3, 4, 6, 10};
        for (int i = 0; i < nd.length; i++) {
            sb.append(nd[i]).append("（").append(stops[i]).append(T.of("档）：")).append(num(shutter * Math.pow(2, stops[i]))).append(" s\n");
        }
        return sb.toString();
    }

    // ---------- 8 配速 ----------
    private String pace() {
        double km = d(0);
        String t = s(1);
        int sec;
        if (t.contains(":")) {
            String[] p = t.split(":");
            sec = Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
        } else {
            sec = Integer.parseInt(t);
        }
        if (km <= 0) return T.of("距离要大于 0");
        double perKm = sec / km;
        StringBuilder sb = new StringBuilder();
        sb.append(T.of("配速：")).append(hm((int) perKm)).append(" /km\n");
        sb.append(T.of("时速：")).append(f2(km / (sec / 3600.0))).append(" km/h\n");
        sb.append(T.of("总时长：")).append(hm(sec)).append(T.of("预测："));
        String[] names = {T.of("5 公里"), T.of("10 公里"), T.of("半马 21.1"), T.of("全马 42.2")};
        double[] ds = {5, 10, 21.0975, 42.195};
        for (int i = 0; i < ds.length; i++) {
            sb.append(names[i]).append("：").append(hm((int) (perKm * ds[i]))).append("\n");
        }
        return sb.toString();
    }

    // ---------- 9 BMI ----------
    private String bmi() {
        double h = d(0) / 100, w = d(1), age = d(2);
        int male = choiceIdx.get(0)[0] == 0 ? 1 : 0;
        double v = w / (h * h);
        String cat;
        if (v < 18.5) cat = T.of("偏瘦");
        else if (v < 24) cat = T.of("正常");
        else if (v < 28) cat = T.of("超重");
        else cat = T.of("肥胖");
        double bmr = male == 1
                ? 10 * w + 6.25 * (h * 100) - 5 * age + 5
                : 10 * w + 6.25 * (h * 100) - 5 * age - 161;
        StringBuilder sb = new StringBuilder();
        sb.append("BMI：").append(f2(v)).append("（").append(cat).append("）\n");
        sb.append(T.of("理想体重：")).append(num(18.5 * h * h)).append(" ~ ").append(num(24 * h * h)).append(" kg\n\n");
        sb.append(T.of("基础代谢 BMR：")).append(num(bmr)).append(" " + T.of("kcal/天"));
        sb.append(T.of("久坐 TDEE：")).append(num(bmr * 1.2)).append(" kcal\n");
        sb.append(T.of("中等运动：")).append(num(bmr * 1.55)).append(" kcal\n");
        sb.append(T.of("高强度：")).append(num(bmr * 1.9)).append(" kcal");
        return sb.toString();
    }

    // ---------- 10 月相 / 日月 ----------
    private String sunmoon() throws Exception {
        Date day = df().parse(s(0));
        double lat = d(1), lon = d(2);
        Calendar c = Calendar.getInstance();
        c.setTime(day);
        int n = c.get(Calendar.DAY_OF_YEAR);
        double decl = 23.44 * Math.sin(Math.toRadians(360.0 / 365 * (n - 81)));
        double latR = Math.toRadians(lat);
        double cosH = -Math.tan(latR) * Math.tan(Math.toRadians(decl));
        StringBuilder sb = new StringBuilder();
        // 月相
        long days = (day.getTime() / 86400000L);
        double age = ((days - 9479) % 29.530588 + 29.530588) % 29.530588;
        String[] phases = {T.of("新月"), T.of("娥眉月"), T.of("上弦月"), T.of("盈凸月"), T.of("满月"), T.of("亏凸月"), T.of("下弦月"), T.of("残月")};
        String ph = phases[(int) Math.round(age / 29.530588 * 8) % 8];
        sb.append(T.of("月相：")).append(ph).append(T.of("（月龄") + " ").append(f2(age)).append(" " + T.of("天）"));
        sb.append(T.of("照亮比例：")).append(num((1 - Math.cos(Math.toRadians(age / 29.530588 * 360))) / 2 * 100)).append("%\n\n");
        // 日出日落
        double B = Math.toRadians(360.0 / 364 * (n - 81));
        double eq = 9.87 * Math.sin(2 * B) - 7.53 * Math.cos(B) - 1.5 * Math.sin(B);
        double solarNoon = 12 - (lon - 120) / 15 - eq / 60;
        if (cosH > 1) {
            sb.append(T.of("该纬度当天极夜，太阳不升起"));
        } else if (cosH < -1) {
            sb.append(T.of("该纬度当天极昼，太阳不落下"));
        } else {
            double H = Math.toDegrees(Math.acos(cosH)) / 15;
            sb.append(T.of("日出：")).append(hm((int) Math.round((solarNoon - H) * 60))).append("\n");
            sb.append(T.of("正午：")).append(hm((int) Math.round(solarNoon * 60))).append("\n");
            sb.append(T.of("日落：")).append(hm((int) Math.round((solarNoon + H) * 60))).append("\n");
            sb.append(T.of("昼长：")).append(f2(H * 2)).append(" " + T.of("小时"));
        }
        return sb.toString();
    }

    // ---------- 11 时间戳 ----------
    private String timestamp() throws Exception {
        String v = s(0);
        TimeZone tz = TimeZone.getDefault();
        SimpleDateFormat full = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
        StringBuilder sb = new StringBuilder();
        if (v.matches("[0-9]+")) {
            long n = Long.parseLong(v);
            if (n < 100000000000L) n *= 1000;
            Date d = new Date(n);
            sb.append(T.of("本地：")).append(full.format(d)).append("\n");
            SimpleDateFormat u = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
            u.setTimeZone(TimeZone.getTimeZone("UTC"));
            sb.append("UTC：").append(u.format(d)).append("\n");
            sb.append("ISO：").append(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.CHINA).format(d)).append("\n");
            sb.append(T.of("秒：")).append(n / 1000).append(T.of("毫秒：")).append(n).append("\n");
            sb.append(T.of("距今：")).append(num((System.currentTimeMillis() - n) / 86400000.0)).append(" " + T.of("天"));
        } else {
            String norm = v.replace("T", " ");
            String[] pats = {"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd"};
            Date d = null;
            for (String p : pats) {
                try {
                    SimpleDateFormat f = new SimpleDateFormat(p, Locale.CHINA);
                    f.setLenient(false);
                    d = f.parse(norm);
                    if (d != null) break;
                } catch (Exception ignored) {
                }
            }
            if (d == null) return T.of("无法识别，请输入纯数字时间戳或 2026-12-08 12:00:00");
            sb.append(T.of("秒：")).append(d.getTime() / 1000).append(T.of("毫秒：")).append(d.getTime()).append("\n");
            sb.append(T.of("本地：")).append(full.format(d)).append("（").append(tz.getDisplayName()).append("）");
        }
        return sb.toString();
    }

    // ---------- 12 Cron ----------
    private String cron(int act) {
        String e = s(0).trim();
        String[] p = e.split(" ");
        if (p.length < 5) return T.of("标准 5 段：分 时 日 月 周");
        String[] names = {T.of("分钟"), T.of("小时"), T.of("日"), T.of("月"), T.of("星期")};
        StringBuilder sb = new StringBuilder();
        sb.append(T.of("表达式：")).append(e).append("\n\n");
        for (int i = 0; i < 5; i++) {
            sb.append(names[i]).append("：").append(cronPart(p[i], i)).append("\n");
        }
        if (act == 1) {
            sb.append(T.of("接下来 5 次："));
            Calendar c = Calendar.getInstance();
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            c.add(Calendar.MINUTE, 1);
            int found = 0;
            for (int i = 0; i < 525600 && found < 5; i++) {
                if (cronMatch(p, c)) {
                    sb.append(new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(c.getTime())).append("\n");
                    found++;
                }
                c.add(Calendar.MINUTE, 1);
            }
            if (found == 0) sb.append(T.of("一年内没有匹配时间（检查表达式）"));
        }
        return sb.toString();
    }

    private String cronPart(String p, int idx) {
        if (p.equals("*")) return T.of("每") + (idx == 0 ? T.of("分钟") : idx == 1 ? T.of("小时") : idx == 2 ? T.of("天") : idx == 3 ? T.of("月") : T.of("天"));
        if (p.startsWith("*/")) return T.of("每") + " " + p.substring(2) + " " + (idx == 0 ? T.of("分钟") : idx == 1 ? T.of("小时") : T.of("单位"));
        if (p.contains(",")) return p.replace(",", "、");
        if (p.contains("-")) return p.replace("-", " " + T.of("到") + " ");
        return p;
    }

    private boolean cronMatch(String[] p, Calendar c) {
        return fieldMatch(p[0], c.get(Calendar.MINUTE), 0, 59)
                && fieldMatch(p[1], c.get(Calendar.HOUR_OF_DAY), 0, 23)
                && fieldMatch(p[2], c.get(Calendar.DAY_OF_MONTH), 1, 31)
                && fieldMatch(p[3], c.get(Calendar.MONTH) + 1, 1, 12)
                && fieldMatch(p[4], c.get(Calendar.DAY_OF_WEEK) - 1, 0, 6);
    }

    private boolean fieldMatch(String f, int v, int lo, int hi) {
        if (f.equals("*")) return true;
        if (f.startsWith("*/")) {
            int step = Integer.parseInt(f.substring(2));
            return step > 0 && (v - lo) % step == 0;
        }
        for (String part : f.split(",")) {
            if (part.contains("-")) {
                String[] r = part.split("-");
                int a = Integer.parseInt(r[0]), b = Integer.parseInt(r[1]);
                if (v >= a && v <= b) return true;
            } else if (part.matches("[0-9]+")) {
                if (Integer.parseInt(part) == v) return true;
            }
        }
        return false;
    }

    // ---------- 13 正则 ----------
    private String regex(int act) throws Exception {
        String pat = s(0), text = s(1);
        if (pat.isEmpty()) return T.of("先填正则");
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pat);
        java.util.regex.Matcher mm = p.matcher(text);
        StringBuilder sb = new StringBuilder();
        int count = 0;
        while (mm.find()) {
            count++;
            sb.append(count).append(". \"").append(mm.group()).append("\" @").append(mm.start())
                    .append("-").append(mm.end());
            if (mm.groupCount() > 0) {
                sb.append("  " + T.of("分组："));
                for (int g = 1; g <= mm.groupCount(); g++) {
                    sb.append("$").append(g).append("=").append(mm.group(g)).append(" ");
                }
            }
            sb.append("\n");
            if (act == 0 && count >= 20) {
                sb.append(T.of("…（只显示前 20 个）"));
                break;
            }
            if (count > 2000) break;
        }
        if (count == 0) return T.of("没有匹配（共 0 处）");
        sb.insert(0, T.of("共匹配") + " " + count + " " + T.of("处："));
        return sb.toString();
    }

    // ---------- 14 JSON ----------
    private String json(int act) throws Exception {
        String t = s(0).trim();
        if (t.isEmpty()) return T.of("先粘贴 JSON");
        if (act == 2) {
            try {
                if (t.startsWith("{")) new JSONObject(t);
                else new JSONArray(t);
                return T.of("✅ 结构合法");
            } catch (Exception e) {
                return T.of("❌ 不合法：") + e.getMessage();
            }
        }
        if (act == 1) {
            if (t.startsWith("{")) return new JSONObject(t).toString();
            return new JSONArray(t).toString();
        }
        if (t.startsWith("{")) return pretty(new JSONObject(t).toString(), 0);
        return pretty(new JSONArray(t).toString(), 0);
    }

    private String pretty(String compact, int indent) {
        StringBuilder sb = new StringBuilder();
        boolean inStr = false, esc = false;
        int lvl = indent;
        for (char ch : compact.toCharArray()) {
            if (inStr) {
                sb.append(ch);
                if (esc) esc = false;
                else if (ch == '\\') esc = true;
                else if (ch == '"') inStr = false;
                continue;
            }
            if (ch == '"') {
                inStr = true;
                sb.append(ch);
            } else if (ch == '{' || ch == '[') {
                sb.append(ch).append('\n');
                lvl++;
                pad(sb, lvl);
            } else if (ch == '}' || ch == ']') {
                sb.append('\n');
                lvl--;
                pad(sb, lvl);
                sb.append(ch);
            } else if (ch == ',') {
                sb.append(",\n");
                pad(sb, lvl);
            } else if (ch == ':') {
                sb.append(": ");
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    private void pad(StringBuilder sb, int lvl) {
        for (int i = 0; i < lvl; i++) sb.append("  ");
    }

    // ---------- 15 编解码 ----------
    private String codec(int act) throws Exception {
        String t = s(0);
        switch (act) {
            case 0:
                return android.util.Base64.encodeToString(t.getBytes("UTF-8"), android.util.Base64.NO_WRAP);
            case 1:
                return new String(android.util.Base64.decode(t, android.util.Base64.DEFAULT), "UTF-8");
            case 2:
                return URLEncoder.encode(t, "UTF-8");
            case 3:
                return URLDecoder.decode(t, "UTF-8");
            case 4:
                return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                        .replace("\"", "&quot;").replace("'", "&#39;");
            default:
                return t.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                        .replace("&#39;", "'").replace("&amp;", "&").replace("&nbsp;", " ");
        }
    }

    // ---------- 16 哈希 ----------
    private String hash(int act) throws Exception {
        String[] alg = {"MD5", "SHA-1", "SHA-256"};
        MessageDigest md = MessageDigest.getInstance(alg[act]);
        byte[] out = md.digest(s(0).getBytes("UTF-8"));
        StringBuilder sb = new StringBuilder(alg[act]).append("\n");
        for (byte b : out) sb.append(String.format("%02x", b));
        sb.append("\n\n").append(alg[act]).append(" " + T.of("大写")).append(sb.toString().split("\n")[1].toUpperCase());
        return sb.toString();
    }

    // ---------- 17 测试数据 ----------
    private String gen(int act) {
        int n = Math.max(1, Math.min(100, (int) d(0)));
        Random r = new Random();
        String[] nic = {T.of("晴天"), T.of("小鹿"), T.of("阿木"), T.of("夜航"), T.of("山楂"), T.of("海盐"), T.of("拾光"), T.of("松子"), T.of("白桃"), T.of("远山")};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            switch (act) {
                case 0:
                    sb.append(java.util.UUID.randomUUID().toString()).append("\n");
                    break;
                case 1:
                    sb.append("1").append(3 + r.nextInt(6)).append(9).append(String.format("%08d", r.nextInt(100000000))).append("\n");
                    break;
                case 2:
                    sb.append("user").append(1000 + r.nextInt(9000)).append("@").append(new String[]{"qq.com", "163.com", "gmail.com", "126.com"}[r.nextInt(4)]).append("\n");
                    break;
                default:
                    sb.append(nic[r.nextInt(nic.length)]).append("_").append(100 + r.nextInt(900)).append("\n");
            }
        }
        return sb.toString();
    }

    // ---------- 18 颜色 ----------
    private String color(int act) {
        String h = s(0).trim();
        if (!h.startsWith("#")) h = "#" + h;
        if (h.length() == 4) {
            h = "#" + h.substring(1, 2) + h.substring(1, 2) + h.substring(2, 3) + h.substring(2, 3) + h.substring(3, 4) + h.substring(3, 4);
        }
        int c = (int) Long.parseLong(h.substring(1), 16);
        int r = (c >> 16) & 0xff, g = (c >> 8) & 0xff, b = c & 0xff;
        switch (act) {
            case 0:
                return "HEX " + h.toUpperCase() + "\nRGB " + r + ", " + g + ", " + b
                        + "\nRGBA " + r + ", " + g + ", " + b + ", 255";
            case 1:
                return String.format(Locale.CHINA, "#%06X", c ^ 0xFFFFFF);
            case 2:
                return String.format(Locale.CHINA, "#%06X", complement(c));
            case 3:
                return lighten(c, 0.25);
            default:
                return lighten(c, -0.25);
        }
    }

    private int complement(int c) {
        int r = (c >> 16) & 0xff, g = (c >> 8) & 0xff, b = c & 0xff;
        double hue = rgbToHue(r, g, b);
        hue = (hue + 180) % 360;
        return hsvToRgb(hue, 1, 1);
    }

    private double rgbToHue(int r, int g, int b) {
        float[] hsv = new float[3];
        android.graphics.Color.RGBToHSV(r, g, b, hsv);
        return hsv[0];
    }

    private int hsvToRgb(double h, double s, double v) {
        return android.graphics.Color.HSVToColor(new float[]{(float) h, (float) s, (float) v});
    }

    private String lighten(int c, double f) {
        int r = (c >> 16) & 0xff, g = (c >> 8) & 0xff, b = c & 0xff;
        int nr = (int) Math.max(0, Math.min(255, r + 255 * f));
        int ng = (int) Math.max(0, Math.min(255, g + 255 * f));
        int nb = (int) Math.max(0, Math.min(255, b + 255 * f));
        return String.format(Locale.CHINA, "#%02X%02X%02X", nr, ng, nb);
    }

    // ---------- 21 TOTP ----------
    private String totp() throws Exception {
        String key = s(0).replace(" ", "").toUpperCase();
        byte[] k = base32(key);
        long t = System.currentTimeMillis() / 1000 / 30;
        byte[] data = new byte[8];
        for (int i = 7; i >= 0; i--) {
            data[i] = (byte) (t & 0xff);
            t >>= 8;
        }
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA1");
        mac.init(new javax.crypto.spec.SecretKeySpec(k, "HmacSHA1"));
        byte[] h = mac.doFinal(data);
        int off = h[19] & 0x0f;
        int code = ((h[off] & 0x7f) << 24 | (h[off + 1] & 0xff) << 16 | (h[off + 2] & 0xff) << 8 | (h[off + 3] & 0xff)) % 1000000;
        long left = 30 - (System.currentTimeMillis() / 1000 % 30);
        return String.format(Locale.CHINA, "%06d", code) + T.of("剩余") + " " + left + " " + T.of("秒刷新");
    }

    private byte[] base32(String s) {
        String abc = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        int[] bits = new int[s.length() * 5];
        int n = 0;
        for (char ch : s.toCharArray()) {
            int v = abc.indexOf(ch);
            if (v < 0) throw new IllegalArgumentException(T.of("密钥含非法字符"));
            for (int i = 4; i >= 0; i--) bits[n++] = (v >> i) & 1;
        }
        byte[] out = new byte[bits.length / 8];
        for (int i = 0; i < out.length; i++) {
            int b = 0;
            for (int j = 0; j < 8; j++) b = (b << 1) | bits[i * 8 + j];
            out[i] = (byte) b;
        }
        return out;
    }

    // ---------- 23 密码 ----------
    private String password(int act) {
        if (act == 1) {
            String pw = s(1);
            if (pw.isEmpty()) return T.of("在“评估已有密码”里输入要评估的密码");
            return strength(pw);
        }
        int len = Math.max(4, Math.min(64, (int) d(0)));
        int type = choiceIdx.get(0)[0];
        String pool = type == 1 ? "0123456789"
                : type == 2 ? "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789!@#$%^&*()-_=+"
                : "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append(pool.charAt(r.nextInt(pool.length())));
        return sb.toString() + "\n\n" + strength(sb.toString());
    }

    private String strength(String pw) {
        int kinds = 0;
        if (pw.matches(".*[a-z].*")) kinds++;
        if (pw.matches(".*[A-Z].*")) kinds++;
        if (pw.matches(".*[0-9].*")) kinds++;
        if (pw.matches(".*[^a-zA-Z0-9].*")) kinds++;
        double entropy = pw.length() * Math.log(Math.pow(2, kinds == 0 ? 1 : kinds * 1.5)) / Math.log(2);
        String level = entropy < 28 ? T.of("很弱") : entropy < 36 ? T.of("弱") : entropy < 60 ? T.of("中等") : entropy < 80 ? T.of("强") : T.of("很强");
        return String.format(Locale.CHINA, T.of("长度 %d，字符种类 %d") + "\n" + T.of("估算强度：%s（约 %.0f bit 熵）"), pw.length(), kinds, level, entropy);
    }

    // ---------- 25 文本加密 ----------
    private String textSecret(int act) {
        String text = s(0), pass = s(1);
        if (pass.isEmpty()) return T.of("口令不能为空");
        if (act == 0) {
            String out = Vault.encryptText(text, pass);
            return out == null ? T.of("加密失败") : out;
        }
        String out = Vault.decryptText(text, pass);
        return out == null ? T.of("解密失败：口令错或密文不完整") : out;
    }

    @Override
    protected void onDestroy() {
        if (ticker != null) handler.removeCallbacks(ticker);
        super.onDestroy();
    }
}
