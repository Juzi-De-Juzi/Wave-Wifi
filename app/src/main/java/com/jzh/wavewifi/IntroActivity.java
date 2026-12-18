package com.jzh.wavewifi;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;

/** 首次安装后的三页导览：简介、工具、深色模式（Beta），最后一页进入主页 */
public class IntroActivity extends BaseActivity {

    private int page = 0;
    private View[] pages;
    private View[] dots;
    private Button next;
    private boolean binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyLightSystemBars();
        setContentView(R.layout.activity_intro);
        padSystemBars(R.id.root);

        pages = new View[]{
                findViewById(R.id.page1), findViewById(R.id.page2), findViewById(R.id.page3),
                findViewById(R.id.page4), findViewById(R.id.page5)};
        dots = new View[]{
                findViewById(R.id.dot1), findViewById(R.id.dot2), findViewById(R.id.dot3),
                findViewById(R.id.dot4), findViewById(R.id.dot5)};
        next = (Button) findViewById(R.id.btn_next);

        if (savedInstanceState != null) page = savedInstanceState.getInt("page", 0);
        if (page < 0 || page > 4) page = 0;

        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                if (page < 4) {
                    page++;
                    showPage(true);
                } else {
                    start();
                }
            }
        });

        final Switch dark = (Switch) findViewById(R.id.sw_intro_dark);
        binding = true;
        dark.setChecked(Theme.dark(this));
        binding = false;
        dark.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (binding) return;
                Theme.setDark(IntroActivity.this, isChecked);
                recreate();
            }
        });

        showPage(false);
    }

    /** 翻页：旧页左移淡出，新页从右侧滑入淡入 */
    /** 导览页状态栏/导航栏与页面同色：亮色下白底深色图标，不再用主题的深蓝条 */
    private void applyLightSystemBars() {
        int bg = getResources().getColor(R.color.bg);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        View decor = getWindow().getDecorView();
        int flags = decor.getSystemUiVisibility();
        int mask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Theme.dark(this)) {
            flags &= ~mask;
        } else {
            flags |= mask;
        }
        decor.setSystemUiVisibility(flags);
    }

    private void showPage(boolean animate) {
        int shift = dp(26);
        for (int i = 0; i < pages.length; i++) {
            final View v = pages[i];
            v.animate().cancel();
            if (i == page) {
                v.setVisibility(View.VISIBLE);
                if (animate) {
                    v.setAlpha(0f);
                    v.setTranslationX(shift);
                    v.animate().alpha(1f).translationX(0f)
                            .setDuration(320)
                            .setInterpolator(new DecelerateInterpolator(1.6f))
                            .start();
                } else {
                    v.setAlpha(1f);
                    v.setTranslationX(0f);
                }
            } else if (v.getVisibility() == View.VISIBLE) {
                if (animate) {
                    v.animate().alpha(0f).translationX(-shift)
                            .setDuration(220)
                            .setInterpolator(new AccelerateInterpolator())
                            .withEndAction(new Runnable() {
                                @Override
                                public void run() {
                                    v.setVisibility(View.GONE);
                                    v.setAlpha(1f);
                                    v.setTranslationX(0f);
                                }
                            })
                            .start();
                } else {
                    v.setVisibility(View.GONE);
                }
            }
        }

        for (int i = 0; i < dots.length; i++) {
            dots[i].setBackgroundResource(i == page ? R.drawable.dot_on : R.drawable.dot_off);
            dots[i].animate().cancel();
            if (animate && i == page) {
                dots[i].setAlpha(0.3f);
                dots[i].animate().alpha(1f).setDuration(260)
                        .setInterpolator(new DecelerateInterpolator()).start();
            } else {
                dots[i].setAlpha(1f);
            }
        }

        next.setText(page == 4 ? R.string.intro_start : R.string.intro_next);
        if (animate && page == 4) {
            next.animate().cancel();
            next.setAlpha(0.45f);
            next.animate().alpha(1f).setDuration(320).start();
        }
    }

    /** 切换深色时保留当前页，重建后再次补偿一次淡入，避免闪白 */
    @Override
    protected void onResume() {
        super.onResume();
        if (page != 0 && pages != null) {
            View cur = pages[page];
            if (cur.getAlpha() < 1f) cur.animate().alpha(1f).setDuration(200).start();
        }
    }

    /** 标记导览已看过，此后启动直接进主页 */
    private void start() {
        if (next != null) {
            next.animate().cancel();
            next.setAlpha(1f);
        }
        getSharedPreferences("gunmu", MODE_PRIVATE).edit().putBoolean("intro_done", true).apply();
        startActivity(new Intent(this, ToolboxActivity.class));
        finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page);
    }

    /** 导览页不允许返回跳过 */
    @Override
    public void onBackPressed() {
    }
}
