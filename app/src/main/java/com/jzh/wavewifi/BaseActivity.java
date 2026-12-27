package com.jzh.wavewifi;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;

public abstract class BaseActivity extends Activity {

    /** 页面进入方向：0 = 从左侧进（向右落位），1 = 从右侧进（向左落位） */
    public static final String EXTRA_DIR = "wave_dir";
    protected int openDir = 0;

    /** 依据触发按钮在屏幕上的位置决定动画方向：偏左的从左侧进，偏右的从右侧进 */
    protected int dirOf(View trigger) {
        if (trigger == null) return 0;
        int[] loc = new int[2];
        trigger.getLocationOnScreen(loc);
        int centerX = loc[0] + trigger.getWidth() / 2;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        return centerX < screenW / 2 ? 0 : 1;
    }

    protected void openPage(View trigger, Intent intent) {
        int dir = dirOf(trigger);
        intent.putExtra(EXTRA_DIR, dir);
        startActivity(intent);
        if (dir == 0) {
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        } else {
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        }
    }

    protected void openPageForResult(View trigger, Intent intent, int requestCode) {
        int dir = dirOf(trigger);
        intent.putExtra(EXTRA_DIR, dir);
        startActivityForResult(intent, requestCode);
        if (dir == 0) {
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        } else {
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        }
    }

    /** 返回时严格反向播放：从左进的退出到左、原页面从右回来；反之亦然 */
    protected void closePage() {
        finish();
        if (openDir == 0) {
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        } else {
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        }
    }

    private int themeVer = -1;

    /** 深色模式切换后，已打开的页面在回到前台时自动重建 */
    @Override
    protected void onResume() {
        super.onResume();
        if (themeVer < 0) {
            themeVer = Theme.version();
        } else if (themeVer != Theme.version()) {
            themeVer = Theme.version();
            recreate();
        }
        // 深黑主题：把这一页的深色配色整体换成纯黑 + 香槟金
        Skin.apply(this);
        // 补丁覆盖：布局里用 @string 写死的文案、代码里 setText(R.string.*) 的文案
        // 都绕过 T.of()，只能在视图建好之后按"界面实际显示的文字"回填一次
        if (PatchManager.hasPatch()) {
            PatchManager.applyToTree(findViewById(android.R.id.content));
            // 逻辑补丁：把接管当前工具的补丁接进来（只有装了代码补丁才会真正做事）
            PatchManager.attachTool(this, getIntent().getStringExtra("tool"), findViewById(R.id.content));
        }
    }

    /** 补丁选图的回调走这里；子类覆盖时记得 super，否则补丁收不到图片 */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (PatchManager.deliverPick(requestCode, resultCode, data)) return;
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        closePage();
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    /** 按压反馈：缩放 + 触感 + 震动（受设置开关控制） */
    protected void pressFeedback(View v) {
        if (v == null) return;
        v.setScaleX(0.96f);
        v.setScaleY(0.96f);
        v.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
        boolean vibrateOn = getSharedPreferences("gunmu", MODE_PRIVATE).getBoolean("vibrate", true);
        if (!vibrateOn) return;
        try {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY,
                    android.view.HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
        } catch (Exception ignored) {
        }
        try {
            android.os.Vibrator vb = (android.os.Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vb != null && vb.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vb.vibrate(android.os.VibrationEffect.createOneShot(20, 70));
                } else {
                    vb.vibrate(20);
                }
            }
        } catch (Exception ignored) {
        }
    }

    protected int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        openDir = getIntent().getIntExtra(EXTRA_DIR, 0);
        PatchManager.init(this);
    }

    /** 让根布局避开状态栏 / 导航栏（Android 15 强制边到边时仍有正常留白） */
    protected void padSystemBars(int rootId) {
        final View root = findViewById(rootId);
        if (root == null) return;
        final int l = root.getPaddingLeft();
        final int t = root.getPaddingTop();
        final int r = root.getPaddingRight();
        final int b = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                v.setPadding(l, t + insets.getSystemWindowInsetTop(), r, b + insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        root.requestApplyInsets();
    }
}
