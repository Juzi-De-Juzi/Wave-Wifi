package com.jzh.wavewifi;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 毛玻璃底部 Tab 栏（v1.1 Beta 3）
 *
 * 宽度按内容自适应（wrap_content），紧凑胶囊尺寸对齐 iOS 端样式；
 * 将背后内容降采样截图并做盒式模糊，作为胶囊底色；再叠加半透明色调、
 * 左上角柔和反光与顶部高光边，模拟液态玻璃的质感。仅含「工具箱」「关于」两项。
 */
public class GlassTabBar extends FrameLayout {

    public interface Listener {
        void onTab(int index);
    }

    private static final int TAB_TOOLS = 0;
    private static final int TAB_ABOUT = 1;
    private static final int GOLD = 0xFFE4C78A;
    private static final int WHITE = 0xFFFFFFFF;

    // 紧凑尺寸（dp）：外胶囊 164 × 54，单个选中块 68 × 44
    private static final int TAB_W = 68;
    private static final int TAB_H = 44;
    private static final int TAB_GAP = 4;
    private static final int BAR_PAD = 6;
    private static final int BAR_H = 54;

    private View contentRoot;
    private Listener listener;
    private int selected = TAB_TOOLS;
    private Bitmap frost;
    private long lastFrost = 0;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pill = new Path();
    private final RectF rect = new RectF();
    private final ImageView[] icons = new ImageView[2];
    private final TextView[] labels = new TextView[2];
    private View hl;   // 滑动高亮块

    public GlassTabBar(Context c) {
        super(c);
        init();
    }

    public GlassTabBar(Context c, AttributeSet a) {
        super(c, a);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        setBackground(null);
        // 让 Skin 跳过整棵子树：毛玻璃栏的配色由本类按主题自行管理
        setTag(R.id.skin_mark, Boolean.TRUE);

        // 选中高亮：一个会在两个 tab 之间滑动的胶囊，替代过去「每个 tab 各自一块」
        hl = new View(getContext());
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                dp(TAB_W + TAB_GAP * 2), dp(TAB_H), Gravity.TOP);
        hlp.topMargin = dp((BAR_H - TAB_H) / 2);
        if (android.os.Build.VERSION.SDK_INT >= 21) hl.setElevation(dp(1));
        addView(hl, hlp);

        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(BAR_PAD), 0, dp(BAR_PAD), 0);
        addView(row, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        String[] texts = {
                getContext().getString(R.string.tab_tools),
                getContext().getString(R.string.tab_about)
        };
        for (int i = 0; i < 2; i++) {
            LinearLayout tab = new LinearLayout(getContext());
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setClickable(true);
            tab.setBackground(null);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(TAB_W), dp(TAB_H));
            lp.leftMargin = dp(TAB_GAP);
            lp.rightMargin = dp(TAB_GAP);
            row.addView(tab, lp);

            ImageView icon = new ImageView(getContext());
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            tab.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));

            TextView label = new TextView(getContext());
            label.setText(texts[i]);
            label.setTextSize(11);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = dp(3);
            tab.addView(label, tlp);

            icons[i] = icon;
            labels[i] = label;
            final int index = i;
            tab.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onTab(index);
                }
            });
        }
        applySelection();
    }

    /** 宽度按两个 tab 内容计算，避免 wrap_content 时铺满父容器 */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredW = dp(TAB_W * 2 + TAB_GAP * 4 + BAR_PAD * 2);
        int desiredH = dp(BAR_H);
        int wMode = MeasureSpec.getMode(widthMeasureSpec);
        int wSize = MeasureSpec.getSize(widthMeasureSpec);
        int hMode = MeasureSpec.getMode(heightMeasureSpec);
        int hSize = MeasureSpec.getSize(heightMeasureSpec);
        int w = wMode == MeasureSpec.EXACTLY ? wSize
                : (wMode == MeasureSpec.AT_MOST ? Math.min(desiredW, wSize) : desiredW);
        int h = hMode == MeasureSpec.EXACTLY ? hSize
                : (hMode == MeasureSpec.AT_MOST ? Math.min(desiredH, hSize) : desiredH);
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    /** 绑定需要被模糊的底层内容视图（通常是页面根布局）以及点击回调 */
    public void bind(View root, int initialTab, Listener l) {
        contentRoot = root;
        listener = l;
        selected = initialTab;
        applySelection();
        post(new Runnable() {
            @Override
            public void run() {
                refreshFrost();
            }
        });
    }

    public void setSelected(int index) {
        if (selected == index) return;
        selected = index;
        applySelection(true);
        invalidate();
    }

    private void applySelection() {
        applySelection(false);
    }

    /**
     * 刷新选中态。animate=true 时：高亮胶囊从旧位置滑到新位置（iOS 那种 0.24s 阻尼曲线），
     * 新选中的图标做一次轻微回弹；首帧/重建时不播动画，避免页面一进来就抖一下。
     */
    private void applySelection(boolean animate) {
        boolean black = Theme.black(getContext());
        boolean dark = Theme.dark(getContext());
        int accent = black ? GOLD : getResources().getColor(R.color.primary);
        int inactive = dark ? 0xB3FFFFFF : 0x993C3C43;
        int hlColor = black ? 0xF2121214 : (dark ? 0x26FFFFFF : 0xFFFFFFFF);

        if (hl != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(dp(TAB_H / 2f));
            bg.setColor(hlColor);
            hl.setBackground(bg);
            float target = dp(BAR_PAD + selected * (TAB_W + TAB_GAP * 2));
            if (animate) {
                hl.animate().translationX(target)
                        .setDuration(240)
                        .setInterpolator(new android.view.animation.PathInterpolator(0.22f, 0.61f, 0.36f, 1f))
                        .start();
            } else {
                hl.setTranslationX(target);
            }
        }

        for (int i = 0; i < 2; i++) {
            boolean on = (i == selected);
            // 金色图标只在「深黑」主题下出现；深色/浅色都用主题蓝
            if (i == TAB_TOOLS) {
                icons[i].setImageResource(on && black ? R.drawable.ic_tab_tools_gold : R.drawable.ic_tab_tools);
            } else {
                icons[i].setImageResource(on && black ? R.drawable.ic_tab_about_gold : R.drawable.ic_tab_about);
            }
            if (black) icons[i].clearColorFilter();
            else icons[i].setColorFilter(on ? accent : inactive);
            labels[i].setTextColor(on ? accent : inactive);
            if (animate && on) bounce(icons[i]);
        }
    }

    /** 选中图标的小回弹：缩小 → 略放大 → 归位 */
    private void bounce(final View v) {
        v.animate().cancel();
        v.setScaleX(0.88f);
        v.setScaleY(0.88f);
        v.animate().scaleX(1.06f).scaleY(1.06f).setDuration(110)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(150)
                                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                .start();
                    }
                }).start();
    }

    /** 节流刷新毛玻璃背景，供滚动时调用 */
    public void refreshFrost() {
        long now = System.currentTimeMillis();
        if (now - lastFrost < 90) return;
        lastFrost = now;
        computeFrost();
        invalidate();
    }

    private void computeFrost() {
        if (contentRoot == null || getWidth() <= 0 || getHeight() <= 0) return;
        int scale = 4;
        int bw = Math.max(1, getWidth() / scale);
        int bh = Math.max(1, getHeight() / scale);
        Bitmap small = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(small);
        c.scale(1f / scale, 1f / scale);
        int[] loc = new int[2];
        int[] rootLoc = new int[2];
        getLocationOnScreen(loc);
        contentRoot.getLocationOnScreen(rootLoc);
        c.translate(-(loc[0] - rootLoc[0]), -(loc[1] - rootLoc[1]));

        int wasVisible = getVisibility();
        setVisibility(INVISIBLE);
        try {
            contentRoot.draw(c);
        } catch (Exception ignored) {
        } finally {
            setVisibility(wasVisible);
        }
        if (frost != null) frost.recycle();
        frost = boxBlur(small, 3);
        small.recycle();
    }

    /** 两遍一维盒式模糊，近似高斯模糊；小尺寸位图上开销很低 */
    private static Bitmap boxBlur(Bitmap src, int radius) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        int[] out = new int[w * h];

        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int r = 0, g = 0, b = 0, a = 0, n = 0;
                for (int k = -radius; k <= radius; k++) {
                    int xx = x + k;
                    if (xx < 0 || xx >= w) continue;
                    int p = px[row + xx];
                    r += (p >> 16) & 0xFF;
                    g += (p >> 8) & 0xFF;
                    b += p & 0xFF;
                    a += (p >>> 24);
                    n++;
                }
                tmp[row + x] = (a / n << 24) | (r / n << 16) | (g / n << 8) | (b / n);
            }
        }
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int r = 0, g = 0, b = 0, a = 0, n = 0;
                for (int k = -radius; k <= radius; k++) {
                    int yy = y + k;
                    if (yy < 0 || yy >= h) continue;
                    int p = tmp[yy * w + x];
                    r += (p >> 16) & 0xFF;
                    g += (p >> 8) & 0xFF;
                    b += p & 0xFF;
                    a += (p >>> 24);
                    n++;
                }
                out[y * w + x] = (a / n << 24) | (r / n << 16) | (g / n << 8) | (b / n);
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            pill.reset();
            rect.set(0, 0, w, h);
            pill.addRoundRect(rect, h / 2f, h / 2f, Path.Direction.CW);
            post(new Runnable() {
                @Override
                public void run() {
                    refreshFrost();
                }
            });
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (pill.isEmpty() && getWidth() > 0 && getHeight() > 0) {
            rect.set(0, 0, getWidth(), getHeight());
            pill.addRoundRect(rect, getHeight() / 2f, getHeight() / 2f, Path.Direction.CW);
        }
        boolean dark = Theme.dark(getContext());
        canvas.save();
        canvas.clipPath(pill);

        // 1. 背后内容的毛玻璃
        if (frost != null && !frost.isRecycled()) {
            canvas.drawBitmap(frost, null, rect, null);
        } else {
            canvas.drawColor(dark ? 0xFF1A1A1D : 0xFFECECF1);
        }

        // 2. 半透明深色 / 浅色叠加，保证图标文字对比度
        paint.setShader(new LinearGradient(0, 0, 0, getHeight(),
                dark ? 0xA8121215 : 0xCCF2F2F7,
                dark ? 0xD008080A : 0xE0E2E2E8,
                Shader.TileMode.CLAMP));
        canvas.drawRect(rect, paint);

        // 3. 左上角柔和反光（液态玻璃高光）
        paint.setShader(new RadialGradient(
                getWidth() * 0.14f, -getHeight() * 0.15f, getHeight() * 1.15f,
                new int[]{
                        dark ? 0x45FFFFFF : 0x70FFFFFF,
                        dark ? 0x12FFFFFF : 0x20FFFFFF,
                        0x00000000
                },
                new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(rect, paint);

        // 4. 顶部细高光线
        paint.setShader(new LinearGradient(0, 0, getWidth(), 0,
                new int[]{0x00000000, dark ? 0x5AFFFFFF : 0x90FFFFFF, 0x00000000},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        paint.setStrokeWidth(dp(1));
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawLine(getWidth() * 0.12f, dp(0.5f), getWidth() * 0.88f, dp(0.5f), paint);
        canvas.restore();

        // 5. 胶囊外缘高光描边
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(dark ? 0x52FFFFFF : 0x66FFFFFF);
        canvas.drawPath(pill, paint);
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
