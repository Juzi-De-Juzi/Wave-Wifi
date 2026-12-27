package com.jzh.wavewifi;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.VectorDrawable;
import android.util.SparseIntArray;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * 深黑主题的运行时换肤。
 *
 * 深黑模式下先用系统夜间资源把界面铺成深色，再把「深色」那一套颜色整体换成纯黑 + 香槟金。
 * 因为全应用的颜色都来自同一组命名色，按颜色值做精确替换是可靠的；
 * 新写的工具面板直接用 Palette 取色，不需要这一层。
 */
public final class Skin {

    private static final int GOLD = 0xFFC8A96B;
    private static final int GOLD_DARK = 0xFF0B0B0C;

    private static final SparseIntArray MAP = new SparseIntArray();

    static {
        // 深色（values-night）→ 深黑
        MAP.put(0xFF5C86DC, GOLD);          // primary
        MAP.put(0xFF26324A, 0xFF2A2418);    // primary_light
        MAP.put(0xFF101216, 0xFF000000);    // bg / on_primary
        MAP.put(0xFF1A1D23, 0xFF121214);    // card
        MAP.put(0xFFE7E9EE, 0xFFF3F1EB);    // text
        MAP.put(0xFF9AA2B3, 0xFF9C978C);    // text_secondary
        MAP.put(0xFF242A35, 0xFF221E16);    // icon_bg
        MAP.put(0xFF2A2F39, 0xFF26231D);    // divider
        MAP.put(0xFFF07B72, 0xFFE0776A);    // danger
        MAP.put(0xFF8D96A8, 0xFF8A857A);    // muted
        MAP.put(0xFF7FC98A, 0xFF8FBF7F);    // success
    }

    private Skin() {
    }

    public static void apply(Activity a) {
        if (!Theme.black(a)) return;
        try {
            a.getWindow().getDecorView().setBackgroundColor(0xFF000000);
            a.getWindow().setStatusBarColor(0xFF000000);
            a.getWindow().setNavigationBarColor(0xFF000000);
        } catch (Exception ignored) {
        }
        View root = a.findViewById(android.R.id.content);
        if (root != null) walk(root, a.getResources().getDisplayMetrics().density, 0);
    }

    private static void walk(View v, float density, int depth) {
        if (v == null || depth > 40) return;
        if (v.getTag(R.id.skin_mark) != null) return;   // 每页只换一次，避免重复 clone
        v.setTag(R.id.skin_mark, Boolean.TRUE);
        recolorBackground(v);
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            int c = t.getCurrentTextColor();
            int m = MAP.get(c, 0);
            if (m != 0) {
                t.setTextColor(m);
            } else if (c == 0xFFFFFFFF && solidOf(v.getBackground()) == GOLD) {
                // 金底白字对比太低，改成近黑
                t.setTextColor(GOLD_DARK);
            }
            if (t.getHintTextColors() != null) {
                int hc = t.getHintTextColors().getDefaultColor();
                int hm = MAP.get(hc, 0);
                if (hm != 0) t.setHintTextColor(hm);
            }
        }
        if (v instanceof android.widget.CompoundButton) {
            // 开关也换成香槟金（默认取的是主题蓝）
            android.widget.CompoundButton cb = (android.widget.CompoundButton) v;
            cb.setButtonTintList(ColorStateList.valueOf(GOLD));
        }
        if (v instanceof ImageView) {
            ImageView iv = (ImageView) v;
            Drawable d = iv.getDrawable();
            if (d instanceof VectorDrawable) iv.setColorFilter(GOLD);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), density, depth + 1);
        }
    }

    private static void recolorBackground(View v) {
        Drawable b = v.getBackground();
        if (b instanceof GradientDrawable) {
            b.mutate();
            GradientDrawable g = (GradientDrawable) b;
            ColorStateList cs = g.getColor();
            if (cs == null) return;
            int c = cs.getDefaultColor();
            int m = MAP.get(c, 0);
            if (m != 0) g.setColor(m);
        } else if (b instanceof ColorDrawable) {
            int c = ((ColorDrawable) b).getColor();
            int m = MAP.get(c, 0);
            if (m != 0) v.setBackgroundColor(m);
        } else if (b instanceof LayerDrawable) {
            b.mutate();
            LayerDrawable layer = (LayerDrawable) b;
            for (int i = 0; i < layer.getNumberOfLayers(); i++) {
                Drawable child = layer.getDrawable(i);
                if (child instanceof GradientDrawable) {
                    child.mutate();
                    GradientDrawable g = (GradientDrawable) child;
                    ColorStateList cs = g == null ? null : g.getColor();
                    if (cs == null) continue;
                    int c = cs.getDefaultColor();
                    int m = MAP.get(c, 0);
                    if (m != 0) g.setColor(m);
                } else if (child instanceof ColorDrawable) {
                    int c = ((ColorDrawable) child).getColor();
                    int m = MAP.get(c, 0);
                    if (m != 0) ((ColorDrawable) child).setColor(m);
                }
            }
        }
    }

    private static int solidOf(Drawable d) {
        if (d instanceof GradientDrawable) {
            ColorStateList cs = ((GradientDrawable) d).getColor();
            return cs == null ? 0 : cs.getDefaultColor();
        }
        if (d instanceof ColorDrawable) return ((ColorDrawable) d).getColor();
        return 0;
    }
}
