package com.jzh.wavewifi;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;

/**
 * 三套配色：浅色 / 深色 / 深黑（Beta）。
 * 深黑采用纯黑底 + 香槟金主色 + 暖白文字，其余两套沿用资源里的原有配色。
 */
public final class Palette {

    // 浅色
    private static final int L_PRIMARY = 0xFF14367C, L_PRIMARY_LIGHT = 0xFFDCE5F7, L_BG = 0xFFF6F7FB,
            L_CARD = 0xFFFFFFFF, L_TEXT = 0xFF1B1B1F, L_SUB = 0xFF6B7280, L_ICON_BG = 0xFFE9EFFB,
            L_DIVIDER = 0xFFE7E9EF, L_DANGER = 0xFFB23A3A, L_MUTED = 0xFF9AA3B2, L_SUCCESS = 0xFF2E7D32,
            L_ON_PRIMARY = 0xFFFFFFFF, L_FIELD = 0xFFF2F4F8;
    // 深黑（Beta）
    private static final int B_PRIMARY = 0xFFC8A96B, B_PRIMARY_LIGHT = 0xFF2A2418, B_BG = 0xFF000000,
            B_CARD = 0xFF121214, B_TEXT = 0xFFF3F1EB, B_SUB = 0xFF9C978C, B_ICON_BG = 0xFF221E16,
            B_DIVIDER = 0xFF26231D, B_DANGER = 0xFFE0776A, B_MUTED = 0xFF8A857A, B_SUCCESS = 0xFF8FBF7F,
            B_ON_PRIMARY = 0xFF0B0B0C, B_FIELD = 0xFF17171A;

    private Palette() {
    }

    private static int res(Context c, int id) {
        try {
            return c.getResources().getColor(id);
        } catch (Exception e) {
            return 0xFF808080;
        }
    }

    public static int primary(Context c) {
        return Theme.black(c) ? B_PRIMARY : res(c, R.color.primary);
    }

    public static int primaryLight(Context c) {
        return Theme.black(c) ? B_PRIMARY_LIGHT : res(c, R.color.primary_light);
    }

    public static int bg(Context c) {
        return Theme.black(c) ? B_BG : res(c, R.color.bg);
    }

    public static int card(Context c) {
        return Theme.black(c) ? B_CARD : res(c, R.color.card);
    }

    public static int text(Context c) {
        return Theme.black(c) ? B_TEXT : res(c, R.color.text);
    }

    public static int sub(Context c) {
        return Theme.black(c) ? B_SUB : res(c, R.color.text_secondary);
    }

    public static int iconBg(Context c) {
        return Theme.black(c) ? B_ICON_BG : res(c, R.color.icon_bg);
    }

    public static int divider(Context c) {
        return Theme.black(c) ? B_DIVIDER : res(c, R.color.divider);
    }

    public static int danger(Context c) {
        return Theme.black(c) ? B_DANGER : res(c, R.color.danger);
    }

    public static int muted(Context c) {
        return Theme.black(c) ? B_MUTED : res(c, R.color.muted);
    }

    public static int success(Context c) {
        return Theme.black(c) ? B_SUCCESS : res(c, R.color.success);
    }

    public static int onPrimary(Context c) {
        return Theme.black(c) ? B_ON_PRIMARY : res(c, R.color.on_primary);
    }

    /** 输入框 / 次级块的底色 */
    public static int field(Context c) {
        return Theme.black(c) ? B_FIELD : res(c, R.color.icon_bg);
    }

    /** 卡片描边：深黑下一圈极淡的金，其余模式没有 */
    public static int cardStroke(Context c) {
        return Theme.black(c) ? 0x33C8A96B : 0x00000000;
    }

    public static ColorStateList cs(int color) {
        return ColorStateList.valueOf(color);
    }

    /** 圆角卡片底 */
    public static GradientDrawable round(Context c, int radiusDp, float density) {
        return round(c, radiusDp, density, 0);
    }

    public static GradientDrawable round(Context c, int radiusDp, float density, int fillOverride) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(radiusDp * density);
        d.setColor(fillOverride != 0 ? fillOverride : card(c));
        int stroke = cardStroke(c);
        if (stroke != 0) d.setStroke(Math.max(1, (int) (0.7f * density)), stroke);
        return d;
    }

    public static GradientDrawable pill(Context c, int color, float density) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(100 * density);
        d.setColor(color);
        return d;
    }
}
