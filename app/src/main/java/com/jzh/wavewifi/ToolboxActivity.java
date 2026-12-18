package com.jzh.wavewifi;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 工具箱：常用 7 个 + 50 个新工具平铺在同一张卡片墙，3 个一行，分类小标题居左 */
public class ToolboxActivity extends BaseActivity {

    private LinearLayout grid;
    private LinearLayout row;
    private int inRow = 0;
    private int avatarTaps = 0;
    private boolean eggShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_toolbox);
        padSystemBars(R.id.root);
        grid = (LinearLayout) findViewById(R.id.tool_grid);

        findViewById(R.id.btn_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPage(v, new Intent(ToolboxActivity.this, SettingsActivity.class));
            }
        });

        findViewById(R.id.avatar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onAvatarTap();
            }
        });

        final android.widget.EditText es = (android.widget.EditText) findViewById(R.id.et_search);
        es.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                query = s.toString().trim().toLowerCase();
                rebuild();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
        rebuild();
        if (Egg.active(ToolboxActivity.this)) addEgg();
    }

    /** 退出主页（返回键 / 离开）时清掉彩蛋，下次进 App 需重新触发 */
    @Override
    protected void onDestroy() {
        if (isFinishing()) Egg.reset();
        super.onDestroy();
    }

    /** 头像连点五次触发彩蛋 */
    private void onAvatarTap() {
        pressFeedback(findViewById(R.id.avatar));
        avatarTaps++;
        if (avatarTaps >= 5) {
            avatarTaps = 0;
            if (Egg.active(this)) return;
            Egg.activate(this);
            android.widget.Toast.makeText(this, R.string.egg_activated, android.widget.Toast.LENGTH_SHORT).show();
            addEgg();
        }
    }

    /** 🪵 隐藏工具：只有激活后才出现在卡片墙末尾 */
    private void addEgg() {
        if (eggShown) return;
        eggShown = true;
        addCategory("🪵", 1);
        addIconCard("🪵", R.drawable.ic_egg, EggActivity.class);
        endRow();
    }


    private String query = "";

    private boolean hit(String text) {
        if (query.isEmpty()) return true;
        return text != null && text.toLowerCase().contains(query);
    }

    /** 整面卡片墙：搜索为空时按分类分组，搜索时只留命中的卡片 */
    private void rebuild() {
        if (grid == null) return;
        grid.removeAllViews();
        row = null;
        inRow = 0;

        if (query.isEmpty()) {
            addCategory(getString(R.string.group_common), 1);
            addIconCard(getString(R.string.tool_calc), R.drawable.ic_calc, CalculatorActivity.class);
            endRow();
        }

        for (String g : Tools.groups()) {
            List<Tools.Def> list = Tools.byGroup(g);
            List<Tools.Def> keep = new java.util.ArrayList<>();
            for (Tools.Def d : list) if (hit(Tools.title(ToolboxActivity.this, d))) keep.add(d);
            if (keep.isEmpty()) continue;
            addCategory(Tools.groupLabel(ToolboxActivity.this, g), keep.size());
            for (Tools.Def d : keep) addToolCard(d);
            endRow();
        }

        if (query.isEmpty() && Egg.active(ToolboxActivity.this)) addEgg();
    }

    private int iconOf(int cat) {
        switch (cat) {
            case Tool2.C_MATH:
                return R.drawable.ic_t2math;
            case Tool2.C_TEXT:
                return R.drawable.ic_t2text;
            case Tool2.C_CODE:
                return R.drawable.ic_t2code;
            case Tool2.C_IMG:
                return R.drawable.ic_t2img;
            case Tool2.C_FILE:
                return R.drawable.ic_t2file;
            case Tool2.C_TIME:
                return R.drawable.ic_t2time;
            case Tool2.C_LIFE:
                return R.drawable.ic_t2life;
            case Tool2.C_DEV:
                return R.drawable.ic_t2dev;
            case Tool2.C_DATA:
                return R.drawable.ic_t2data;
            default:
                return R.drawable.ic_t2fun;
        }
    }

    private void addT2Card(final Tool2.D d, int cat) {
        LinearLayout box = newCard();
        ImageView icon = new ImageView(this);
        icon.setImageResource(Icons2.of(d.idx));
        icon.setBackgroundResource(R.drawable.circle_icon);
        icon.setPadding(dp(13), dp(13), dp(13), dp(13));
        box.addView(icon, new LinearLayout.LayoutParams(dp(52), dp(52)));
        addTitle(box, T2.name(ToolboxActivity.this, d.idx));
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                Intent it = new Intent(ToolboxActivity.this, Tool2Activity.class);
                it.putExtra("tool_id", Tool2.idOf(d));
                openPage(v, it);
            }
        });
    }

    /** 分类小标题：小字在左，右侧一条细线延伸 */
    private void addCategory(String name, int count) {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(6), dp(16), dp(6), dp(8));
        TextView title = new TextView(this);
        title.setText(name);
        title.setTextSize(12);
        title.setTextColor(getResources().getColor(R.color.text_secondary));
        title.setLetterSpacing(0.06f);
        head.addView(title);
        TextView c = new TextView(this);
        c.setText("  " + count);
        c.setTextSize(11);
        c.setTextColor(getResources().getColor(R.color.muted));
        head.addView(c);
        View line = new View(this);
        line.setBackgroundColor(getResources().getColor(R.color.divider));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(1), 1);
        lp.leftMargin = dp(6);
        head.addView(line, lp);
        grid.addView(head);
    }

    /** 当前行 */
    private LinearLayout ensureRow() {
        if (row == null || inRow >= 3) {
            row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            grid.addView(row);
            inRow = 0;
        }
        return row;
    }

    /** 收尾：补透明占位，保证每行三等分 */
    private void endRow() {
        if (row != null && inRow > 0 && inRow < 3) {
            for (int i = inRow; i < 3; i++) {
                View sp = new View(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(1), 1);
                lp.leftMargin = dp(5);
                lp.rightMargin = dp(5);
                row.addView(sp, lp);
            }
        }
        row = null;
        inRow = 0;
    }

    private void addIconCard(String name, int iconRes, final Class<?> target) {
        LinearLayout box = newCard();
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setBackgroundResource(R.drawable.circle_icon);
        icon.setPadding(dp(12), dp(12), dp(12), dp(12));
        box.addView(icon, new LinearLayout.LayoutParams(dp(52), dp(52)));
        addTitle(box, name);
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                openPage(v, new Intent(ToolboxActivity.this, target));
            }
        });
    }

    private void addToolCard(final Tools.Def d) {
        LinearLayout box = newCard();
        ImageView icon = new ImageView(this);
        icon.setImageResource(d.icon);
        icon.setBackgroundResource(R.drawable.circle_icon);
        icon.setPadding(dp(13), dp(13), dp(13), dp(13));
        box.addView(icon, new LinearLayout.LayoutParams(dp(52), dp(52)));
        addTitle(box, Tools.title(ToolboxActivity.this, d));
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                Class<?> c = Tools.custom(d.id);
                Intent it = c != null
                        ? new Intent(ToolboxActivity.this, c)
                        : new Intent(ToolboxActivity.this, ToolActivity.class);
                it.putExtra("tool", d.id);
                openPage(v, it);
            }
        });
    }

    /** 卡片外壳：白底圆角，三等分宽 */
    private LinearLayout newCard() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundResource(R.drawable.card);
        box.setPadding(dp(6), dp(14), dp(6), dp(14));
        box.setClickable(true);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.leftMargin = dp(5);
        lp.rightMargin = dp(5);
        lp.bottomMargin = dp(10);
        box.setLayoutParams(lp);

        ensureRow().addView(box);
        inRow++;
        return box;
    }

    private void addTitle(LinearLayout box, String name) {
        TextView title = new TextView(this);
        title.setText(name);
        title.setTextSize(13);
        title.setTextColor(getResources().getColor(R.color.text));
        title.setGravity(Gravity.CENTER);
        title.setMaxLines(2);
        title.setMinHeight(dp(34));
        title.setGravity(Gravity.CENTER);
        title.setLineSpacing(dp(1), 1f);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = dp(10);
        box.addView(title, tp);
    }
}
