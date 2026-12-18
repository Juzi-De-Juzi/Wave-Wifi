package com.jzh.wavewifi;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** 趣味效率：47 计分板 / 48 随机点名 / 49 习惯打卡 / 50 时间胶囊 */
public class FunToolActivity extends BaseActivity {

    private String tool;
    private LinearLayout content;
    private LinearLayout listBox;
    private TextView big;
    private SharedPreferences sp;
    private final SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);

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
        sp = getSharedPreferences("gunmu", MODE_PRIVATE);

        big = new TextView(this);
        big.setTextSize(30);
        big.setTextColor(getResources().getColor(R.color.text));
        big.setTypeface(Typeface.DEFAULT_BOLD);
        big.setGravity(Gravity.CENTER);
        big.setPadding(0, dp(10), 0, dp(10));
        content.addView(big);

        if ("47".equals(tool)) buildScore();
        else if ("48".equals(tool)) buildPick();
        else if ("49".equals(tool)) buildHabit();
        else buildCapsule();
    }

    private void tip(String s) {
        s = T.of(s);
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text_secondary));
        t.setPadding(0, 0, 0, dp(10));
        content.addView(t);
    }

    private void button(String label, View.OnClickListener l) {
        label = T.of(label);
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
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        content.addView(b, lp);
    }

    // ---------- 47 计分板 ----------
    private void buildScore() {
        big.setVisibility(View.GONE);
        tip(T.of("桌游、球赛、卡牌通用；点 +/- 加减分，长按玩家可改名或删除。"));
        button(T.of("添加玩家"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addPlayer();
            }
        });
        button(T.of("全部清零"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                savePlayers(new ArrayList<String[]>());
                renderScore();
            }
        });
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(listBox);
        renderScore();
    }

    private List<String[]> players() {
        List<String[]> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString("score_players", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONArray p = arr.getJSONArray(i);
                out.add(new String[]{p.getString(0), p.getString(1)});
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void savePlayers(List<String[]> ps) {
        JSONArray arr = new JSONArray();
        for (String[] p : ps) {
            JSONArray one = new JSONArray();
            one.put(p[0]);
            one.put(p[1]);
            arr.put(one);
        }
        sp.edit().putString("score_players", arr.toString()).apply();
    }

    private void renderScore() {
        listBox.removeAllViews();
        List<String[]> ps = players();
        for (int i = 0; i < ps.size(); i++) {
            final int idx = i;
            final String[] p = ps.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            row.setPadding(dp(14), dp(10), dp(10), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);

            TextView name = new TextView(this);
            name.setText(p[0]);
            name.setTextSize(15);
            name.setTextColor(getResources().getColor(R.color.text));
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));

            TextView score = new TextView(this);
            score.setText(p[1]);
            score.setTextSize(22);
            score.setTypeface(Typeface.DEFAULT_BOLD);
            score.setGravity(Gravity.CENTER);
            score.setTextColor(getResources().getColor(R.color.primary));
            row.addView(score, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            row.addView(stepBtn("−", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    change(idx, -1);
                }
            }));
            row.addView(stepBtn("+", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    change(idx, 1);
                }
            }));

            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    longPressPlayer(idx);
                    return true;
                }
            });
            listBox.addView(row, lp);
        }
        if (ps.isEmpty()) {
            TextView t = new TextView(this);
            t.setText(T.of("还没有玩家，点上面添加"));
            t.setTextSize(13);
            t.setTextColor(getResources().getColor(R.color.text_secondary));
            listBox.addView(t);
        }
    }

    private TextView stepBtn(String s, View.OnClickListener l) {
        TextView b = new TextView(this);
        b.setText(s);
        b.setTextSize(18);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(getResources().getColor(R.color.primary));
        b.setBackgroundResource(R.drawable.card);
        b.setPadding(dp(14), dp(6), dp(14), dp(6));
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                l.onClick(v);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(36));
        lp.leftMargin = dp(6);
        b.setLayoutParams(lp);
        return b;
    }

    private void change(int idx, int delta) {
        List<String[]> ps = players();
        if (idx >= ps.size()) return;
        String[] p = ps.get(idx);
        p[1] = String.valueOf(Integer.parseInt(p[1]) + delta);
        savePlayers(ps);
        renderScore();
    }

    private void addPlayer() {
        final EditText et = new EditText(this);
        et.setHint(T.of("玩家名字"));
        new AlertDialog.Builder(this)
                .setTitle(T.of("添加玩家"))
                .setView(et)
                .setPositiveButton(T.of("添加"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String n = et.getText().toString().trim();
                        if (n.isEmpty()) n = T.of("玩家");
                        List<String[]> ps = players();
                        ps.add(new String[]{n, "0"});
                        savePlayers(ps);
                        renderScore();
                    }
                })
                .setNegativeButton(T.of("取消"), null)
                .show();
    }

    private void longPressPlayer(final int idx) {
        List<String[]> ps = players();
        final String[] p = ps.get(idx);
        new AlertDialog.Builder(this)
                .setTitle(p[0])
                .setItems(new String[]{T.of("改名"), T.of("删除")}, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 1) {
                            List<String[]> list = players();
                            list.remove(idx);
                            savePlayers(list);
                            renderScore();
                        } else {
                            final EditText et = new EditText(FunToolActivity.this);
                            et.setText(p[0]);
                            new AlertDialog.Builder(FunToolActivity.this)
                                    .setTitle(T.of("改名"))
                                    .setView(et)
                                    .setPositiveButton(T.of("保存"), new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface di, int w) {
                                            List<String[]> list = players();
                                            list.get(idx)[0] = et.getText().toString();
                                            savePlayers(list);
                                            renderScore();
                                        }
                                    })
                                    .setNegativeButton(T.of("取消"), null)
                                    .show();
                        }
                    }
                })
                .show();
    }

    // ---------- 48 随机点名 ----------
    private void buildPick() {
        tip(T.of("每行一个名字，点抽取随机挑一个。"));
        final EditText et = new EditText(this);
        et.setHint(T.of("小明") + "\n" + T.of("小红") + "\n" + T.of("小刚"));
        et.setMinLines(4);
        et.setGravity(Gravity.TOP);
        et.setTextSize(15);
        et.setBackgroundResource(R.drawable.card);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        content.addView(et, lp);

        button(T.of("抽取一个"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String[] names = et.getText().toString().split("\n");
                List<String> ok = new ArrayList<>();
                for (String n : names) {
                    if (!n.trim().isEmpty()) ok.add(n.trim());
                }
                if (ok.isEmpty()) {
                    big.setText(T.of("先写名字"));
                    return;
                }
                big.setText(ok.get(new Random().nextInt(ok.size())));
                big.setTextSize(40);
            }
        });
    }

    // ---------- 49 习惯打卡 ----------
    private void buildHabit() {
        big.setVisibility(View.GONE);
        tip(T.of("点一下卡片即完成今天打卡；连续天数按「有记录的天数」统计。"));
        button(T.of("添加习惯"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addHabit();
            }
        });
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(listBox);
        renderHabits();
    }

    private List<String[]> habits() {
        List<String[]> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString("habits", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONArray h = arr.getJSONArray(i);
                out.add(new String[]{h.getString(0), h.getString(1)});
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void saveHabits(List<String[]> hs) {
        JSONArray arr = new JSONArray();
        for (String[] h : hs) {
            JSONArray one = new JSONArray();
            one.put(h[0]);
            one.put(h[1]);
            arr.put(one);
        }
        sp.edit().putString("habits", arr.toString()).apply();
    }

    private void renderHabits() {
        listBox.removeAllViews();
        List<String[]> hs = habits();
        String today = day.format(new Date());
        for (int i = 0; i < hs.size(); i++) {
            final int idx = i;
            final String[] h = hs.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView t = new TextView(this);
            t.setText(h[0]);
            t.setTextSize(15);
            t.setTextColor(getResources().getColor(R.color.text));
            TextView s = new TextView(this);
            int streak = streak(h[1]);
            boolean done = h[1].contains(today);
            s.setText(done ? T.of("今天已打卡 · 连续") + " " + streak + " " + T.of("天") : T.of("今天未打卡 · 连续") + " " + streak + " " + T.of("天"));
            s.setTextSize(12);
            s.setTextColor(Color.parseColor(done ? "#2E7D32" : "#6B7280"));
            col.addView(t);
            col.addView(s);
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            TextView mark = new TextView(this);
            mark.setText(done ? "✓" : T.of("打卡"));
            mark.setTextSize(done ? 24 : 13);
            mark.setGravity(Gravity.CENTER);
            mark.setTextColor(done ? getResources().getColor(R.color.success) : Color.WHITE);
            mark.setBackgroundResource(done ? R.drawable.card : R.drawable.ripple_primary);
            mark.setPadding(dp(12), dp(8), dp(12), dp(8));
            mark.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pressFeedback(v);
                    List<String[]> list = habits();
                    list.get(idx)[1] = toggle(list.get(idx)[1], today);
                    saveHabits(list);
                    renderHabits();
                }
            });
            row.addView(mark);
            listBox.addView(row, lp);
        }
        if (hs.isEmpty()) {
            TextView t = new TextView(this);
            t.setText(T.of("还没有习惯，点上面添加"));
            t.setTextSize(13);
            t.setTextColor(getResources().getColor(R.color.text_secondary));
            listBox.addView(t);
        }
    }

    private String toggle(String dates, String today) {
        if (dates.contains(today)) {
            String[] p = dates.split(",");
            StringBuilder sb = new StringBuilder();
            for (String x : p) {
                if (x.equals(today) || x.isEmpty()) continue;
                if (sb.length() > 0) sb.append(",");
                sb.append(x);
            }
            return sb.toString();
        }
        return dates.isEmpty() ? today : dates + "," + today;
    }

    private int streak(String dates) {
        if (dates.isEmpty()) return 0;
        Calendar c = Calendar.getInstance();
        int n = 0;
        for (int i = 0; i < 400; i++) {
            String d = day.format(c.getTime());
            if (dates.contains(d)) {
                n++;
                c.add(Calendar.DAY_OF_YEAR, -1);
            } else if (i == 0) {
                c.add(Calendar.DAY_OF_YEAR, -1);
            } else break;
        }
        return n;
    }

    private void addHabit() {
        final EditText et = new EditText(this);
        et.setHint(T.of("习惯名，如 背单词"));
        new AlertDialog.Builder(this)
                .setTitle(T.of("添加习惯"))
                .setView(et)
                .setPositiveButton(T.of("添加"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String n = et.getText().toString().trim();
                        if (n.isEmpty()) return;
                        List<String[]> list = habits();
                        list.add(new String[]{n, ""});
                        saveHabits(list);
                        renderHabits();
                    }
                })
                .setNegativeButton(T.of("取消"), null)
                .show();
    }

    // ---------- 50 时间胶囊 ----------
    private void buildCapsule() {
        tip(T.of("写给未来的自己。到期前只有日期，看不到内容；到期后才能打开。"));
        big.setVisibility(View.GONE);
        button(T.of("写一封"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                writeCapsule();
            }
        });
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(listBox);
        renderCapsules();
    }

    private List<String[]> capsules() {
        List<String[]> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString("capsules", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONArray c = arr.getJSONArray(i);
                out.add(new String[]{c.getString(0), c.getString(1), c.getString(2)});
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void saveCapsules(List<String[]> cs) {
        JSONArray arr = new JSONArray();
        for (String[] c : cs) {
            JSONArray one = new JSONArray();
            one.put(c[0]);
            one.put(c[1]);
            one.put(c[2]);
            arr.put(one);
        }
        sp.edit().putString("capsules", arr.toString()).apply();
    }

    private void writeCapsule() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), 0, dp(20), 0);
        final EditText text = new EditText(this);
        text.setHint(T.of("想对未来说什么？"));
        text.setMinLines(4);
        text.setGravity(Gravity.TOP);
        final EditText days = new EditText(this);
        days.setHint(T.of("多少天后可以打开，如 365"));
        days.setText("30");
        box.addView(text);
        box.addView(days);
        new AlertDialog.Builder(this)
                .setTitle(T.of("封存时间胶囊"))
                .setView(box)
                .setPositiveButton(T.of("封存"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        int n = 30;
                        try {
                            n = Integer.parseInt(days.getText().toString().trim());
                        } catch (Exception ignored) {
                        }
                        Calendar c = Calendar.getInstance();
                        c.add(Calendar.DAY_OF_YEAR, Math.max(1, n));
                        String open = day.format(c.getTime());
                        List<String[]> list = capsules();
                        list.add(new String[]{text.getText().toString(), day.format(new Date()), open});
                        saveCapsules(list);
                        renderCapsules();
                    }
                })
                .setNegativeButton(T.of("取消"), null)
                .show();
    }

    private void renderCapsules() {
        listBox.removeAllViews();
        List<String[]> cs = capsules();
        String today = day.format(new Date());
        for (int i = 0; i < cs.size(); i++) {
            final int idx = i;
            final String[] c = cs.get(i);
            boolean open = c[2].compareTo(today) <= 0;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            TextView t = new TextView(this);
            t.setText(open ? T.of("🔓 可打开") : T.of("🔒 封存中"));
            t.setTextSize(14);
            t.setTextColor(Color.parseColor(open ? "#2E7D32" : "#6B7280"));
            TextView s = new TextView(this);
            if (open) {
                s.setText(c[0] + T.of("写于") + " " + c[1] + " " + T.of("· 可打开") + " " + c[2]);
                s.setTextSize(14);
                s.setTextColor(getResources().getColor(R.color.text));
            } else {
                Calendar due = Calendar.getInstance();
                try {
                    due.setTime(day.parse(c[2]));
                } catch (Exception ignored) {
                }
                long left = (due.getTimeInMillis() - System.currentTimeMillis()) / 86400000L;
                s.setText(T.of("还剩") + " " + Math.max(0, left) + " " + T.of("天 ·") + " " + c[2] + " " + T.of("才能打开"));
                s.setTextSize(12);
                s.setTextColor(getResources().getColor(R.color.text_secondary));
            }
            row.addView(t);
            row.addView(s);
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    List<String[]> list = capsules();
                    list.remove(idx);
                    saveCapsules(list);
                    renderCapsules();
                    U.toast(FunToolActivity.this, T.of("已删除"));
                    return true;
                }
            });
            listBox.addView(row, lp);
        }
        if (cs.isEmpty()) {
            TextView t = new TextView(this);
            t.setText(T.of("还没有时间胶囊"));
            t.setTextSize(13);
            t.setTextColor(getResources().getColor(R.color.text_secondary));
            listBox.addView(t);
        }
    }
}
