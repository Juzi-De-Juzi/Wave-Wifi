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

    private static final String KEY_PAGE = "wave_page";

    private LinearLayout grid;
    private LinearLayout row;
    private int inRow = 0;
    private int avatarTaps = 0;
    private boolean eggShown = false;

    private GlassTabBar tabs;
    private View pagesContainer;
    private View toolboxPage;
    private View aboutPage;
    private int currentPage = 0;
    private boolean switching = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_toolbox);
        padSystemBars(R.id.root);
        grid = (LinearLayout) findViewById(R.id.tool_grid);
        pagesContainer = findViewById(R.id.pages);
        toolboxPage = findViewById(R.id.toolbox_page);
        aboutPage = findViewById(R.id.about_scroll);

        new AboutPanel(this, aboutPage).bind();

        // v1.1 Beta 4：底部毛玻璃 Tab 栏固定在页面顶层，只切换内容视图
        tabs = (GlassTabBar) findViewById(R.id.glass_tabs);
        if (savedInstanceState != null) currentPage = savedInstanceState.getInt(KEY_PAGE, 0);
        applyInitialPage();
        tabs.bind(findViewById(R.id.pages), currentPage, new GlassTabBar.Listener() {
            @Override
            public void onTab(int index) {
                pressFeedback(tabs);
                switchTo(index);
            }
        });
        ((android.widget.ScrollView) findViewById(R.id.tool_scroll))
                .setOnScrollChangeListener(new View.OnScrollChangeListener() {
                    @Override
                    public void onScrollChange(View v, int scrollX, int scrollY, int oldScrollX, int oldScrollY) {
                        // 切换画面时滚动事件也会因为页面重新可见而冒出来，这里直接忽略，
                        // 否则会在动画中途触发一次整页重绘的毛玻璃计算，表现就是「卡一下」
                        if (!switching) tabs.refreshFrost();
                    }
                });
        ((android.widget.ScrollView) aboutPage)
                .setOnScrollChangeListener(new View.OnScrollChangeListener() {
                    @Override
                    public void onScrollChange(View v, int scrollX, int scrollY, int oldScrollX, int oldScrollY) {
                        // 切换画面时滚动事件也会因为页面重新可见而冒出来，这里直接忽略，
                        // 否则会在动画中途触发一次整页重绘的毛玻璃计算，表现就是「卡一下」
                        if (!switching) tabs.refreshFrost();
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

    /** 主题切换后重绘毛玻璃背景 */
    @Override
    protected void onResume() {
        super.onResume();
        final GlassTabBar tabs = (GlassTabBar) findViewById(R.id.glass_tabs);
        if (tabs != null) tabs.post(new Runnable() {
            @Override
            public void run() {
                tabs.refreshFrost();
            }
        });
    }

    /** 恢复或被重建时直接呈现当前页，不播动画 */
    private void applyInitialPage() {
        if (currentPage == 1) {
            toolboxPage.setVisibility(View.INVISIBLE);
            aboutPage.setVisibility(View.VISIBLE);
        } else {
            toolboxPage.setVisibility(View.VISIBLE);
            aboutPage.setVisibility(View.INVISIBLE);
        }
        toolboxPage.setTranslationX(0);
        aboutPage.setTranslationX(0);
        toolboxPage.setAlpha(1f);
        aboutPage.setAlpha(1f);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            toolboxPage.setTranslationZ(0f);
            aboutPage.setTranslationZ(0f);
        }
    }

    /** 内容页水平滑动切换；Tab 栏在 pages 容器之外，位置与高亮都不随画面滑动 */
    private void switchTo(final int index) {
        if (switching) return;
        if (index == currentPage) {
            ((android.widget.ScrollView) (index == 1 ? aboutPage : findViewById(R.id.tool_scroll)))
                    .smoothScrollTo(0, 0);
            return;
        }
        switching = true;
        tabs.setSelected(index);
        final int w = pagesContainer.getWidth();
        final boolean toAbout = index == 1;
        final View in = toAbout ? aboutPage : toolboxPage;
        final View out = toAbout ? toolboxPage : aboutPage;
        in.setVisibility(View.VISIBLE);
        out.setVisibility(View.VISIBLE);
        // FrameLayout 按子视图顺序绘制：工具箱是第 0 个、关于是第 1 个（总在上面）。
        // 于是「关于→工具箱」时进入页一直被关于页盖住，只在左边缝里露出一条，
        // 看着就是「先顿一下、然后突然切过去」。把进入页抬到最上层（只改绘制顺序，不触发布局），
        // 两个方向就都是「新页从侧面推上来」。
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            in.setTranslationZ(dp(2));
            out.setTranslationZ(0f);
        } else {
            ((android.view.ViewGroup) pagesContainer).bringChildToFront(in);
        }
        in.setTranslationX(toAbout ? w : -w);
        out.setTranslationX(0);
        // 两页都保持不透明：半透明会让下面那页透出来（之前切换时看到的「镂空」就是这个）
        in.setAlpha(1f);
        out.setAlpha(1f);
        // 工具墙有几十张卡片，整页每帧重新栅格化很吃 GPU；滑入期间给进入页套一层硬件图层，
        // 只在开始栅格化一次，之后每帧只是平移这张纹理
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            in.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(230);
        anim.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
        anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(android.animation.ValueAnimator a) {
                float t = (Float) a.getAnimatedValue();
                in.setTranslationX((toAbout ? 1 : -1) * w * (1f - t));
                // 旧页面反向轻移，做出层次感；位移小，几乎不额外开销
                out.setTranslationX((toAbout ? -1 : 1) * w * 0.16f * t);
                // 注意：这里不再每帧 tabs.refreshFrost()——那等于每帧重绘整页 + 两遍模糊，正是顿一下的原因
            }
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator a) {
                // INVISIBLE：仍然参与测量和布局（只是不绘制），下次切回来不必重新排版
                out.setVisibility(View.INVISIBLE);
                out.setTranslationX(0);
                out.setAlpha(1f);
                in.setTranslationX(0);
                in.setAlpha(1f);
                if (android.os.Build.VERSION.SDK_INT >= 21) {
                    in.setTranslationZ(0f);
                    out.setTranslationZ(0f);
                }
                if (android.os.Build.VERSION.SDK_INT >= 21) {
                    // 落地这一帧先复用图层纹理，下一帧再交还给普通绘制
                    in.post(new Runnable() {
                        @Override
                        public void run() {
                            in.setLayerType(View.LAYER_TYPE_NONE, null);
                        }
                    });
                }
                currentPage = index;
                switching = false;
                // 毛玻璃挪到落地之后 100ms 再算，不占落地那一帧
                tabs.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        tabs.refreshFrost();
                    }
                }, 100);
            }
        });
        anim.start();
        // 不再在动画第一帧同步重算毛玻璃：那一次要把整页（含几十个工具卡）重新录进 bitmap 再模糊，
        // 正好压在这一帧上。动画期间沿用上一张快照（230ms 内看不出差别），动画结束再刷新。
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_PAGE, currentPage);
    }

    @Override
    public void onBackPressed() {
        if (currentPage == 1) {
            switchTo(0);
            return;
        }
        super.onBackPressed();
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
