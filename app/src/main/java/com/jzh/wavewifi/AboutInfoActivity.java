package com.jzh.wavewifi;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 「关于」里点开的三个说明页：兼容性 / 安装指南 / 鸣谢与许可。
 *
 * v1.1 Beta 5 起不再用弹窗：这三个都是独立的整页，和 iOS 端一样「点进去 → 返回」，
 * 页面骨架复用 activity_info（统一返回箭头 + 滚动列表），配色随主题走，
 * 深黑主题下会被 Skin 统一换成纯黑 + 香槟金。
 */
public class AboutInfoActivity extends BaseActivity {

    public static final String EXTRA_PAGE = "about_page";
    public static final String PAGE_COMPAT = "compat";
    public static final String PAGE_GUIDE = "guide";
    public static final String PAGE_CREDITS = "credits";

    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_info);
        padSystemBars(R.id.root);

        String page = getIntent().getStringExtra(EXTRA_PAGE);
        if (page == null) page = PAGE_COMPAT;

        if (PAGE_GUIDE.equals(page)) {
            ((TextView) findViewById(R.id.header_title)).setText(R.string.about_guide);
        } else if (PAGE_CREDITS.equals(page)) {
            ((TextView) findViewById(R.id.header_title)).setText(R.string.about_credits);
        } else {
            ((TextView) findViewById(R.id.header_title)).setText(R.string.about_compat);
        }
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        list = findViewById(R.id.list_info);
        if (PAGE_GUIDE.equals(page)) buildGuide();
        else if (PAGE_CREDITS.equals(page)) buildCredits();
        else buildCompat();
    }

    // ---------- 兼容性 ----------

    private void buildCompat() {
        section(getString(R.string.about_compat_sys_section));
        row(getString(R.string.about_compat_sys_min_label), getString(R.string.about_compat_sys_min_value));
        row(getString(R.string.about_compat_cur_label),
                Build.VERSION.RELEASE + "  (API " + Build.VERSION.SDK_INT + ")");

        section(getString(R.string.about_compat_cur_section));
        row(getString(R.string.about_compat_screen_label), getString(R.string.about_compat_screen_value));
        row(getString(R.string.about_compat_lang_label), getString(R.string.about_compat_lang_value));
        row(getString(R.string.about_compat_theme_label), getString(R.string.about_compat_theme_value));

        section(getString(R.string.about_compat_net_section));
        row(getString(R.string.about_compat_net_label), getString(R.string.about_compat_net_value));
        note(getString(R.string.about_compat_note));
    }

    // ---------- 安装指南 ----------

    private void buildGuide() {
        note(getString(R.string.about_guide_step1));
        note(getString(R.string.about_guide_step2));
        note(getString(R.string.about_guide_step3));
    }

    // ---------- 鸣谢与许可 ----------

    private void buildCredits() {
        section(getString(R.string.about_credits_thanks_section));
        row(getString(R.string.about_credits_thanks_label), getString(R.string.about_credits_thanks_value));

        section(getString(R.string.about_credits_oss_section));
        row(getString(R.string.about_credits_oss_label), getString(R.string.about_credits_oss_value));
        row(getString(R.string.about_credits_license_label), getString(R.string.about_credits_license_value));

        note(getString(R.string.about_credits_note));
    }

    // ---------- 小组件 ----------

    private void section(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(15);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(getResources().getColor(R.color.text));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        list.addView(tv);
    }

    private void row(String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackgroundResource(R.drawable.card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        box.setLayoutParams(lp);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(13);
        l.setTextColor(getResources().getColor(R.color.text_secondary));
        box.addView(l);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(13);
        v.setTextColor(getResources().getColor(R.color.text));
        v.setGravity(Gravity.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        vlp.leftMargin = dp(12);
        v.setLayoutParams(vlp);
        box.addView(v);

        list.addView(box);
    }

    private void note(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12.5f);
        tv.setLineSpacing(dp(3), 1f);
        tv.setTextColor(getResources().getColor(R.color.text_secondary));
        tv.setBackgroundResource(R.drawable.card);
        tv.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        list.addView(tv);
    }

    /** 从「关于」页跳进来时统一带页面标记 */
    public static Intent intent(BaseActivity from, String page) {
        Intent i = new Intent(from, AboutInfoActivity.class);
        i.putExtra(EXTRA_PAGE, page);
        return i;
    }
}
