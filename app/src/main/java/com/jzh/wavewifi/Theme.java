package com.jzh.wavewifi;

import android.content.Context;
import android.content.res.Configuration;

/** 外观：跟随系统 / 浅色 / 深色 / 深黑（Beta）。偏好 + 全局版本号（用于让已打开的页面重建） */
public final class Theme {

    public static final String SYSTEM = "system";
    public static final String LIGHT = "light";
    public static final String DARK = "dark";
    public static final String BLACK = "black";

    private static int VERSION = 0;

    public static String appearance(Context c) {
        String v = c.getSharedPreferences("gunmu", Context.MODE_PRIVATE).getString("appearance", null);
        if (v != null) return v;
        // 兼容旧版只有「深色开关」的存储
        boolean old = c.getSharedPreferences("gunmu", Context.MODE_PRIVATE).getBoolean("dark", false);
        return old ? DARK : SYSTEM;
    }

    public static void setAppearance(Context c, String a) {
        c.getSharedPreferences("gunmu", Context.MODE_PRIVATE).edit()
                .putString("appearance", a)
                .putBoolean("dark", DARK.equals(a) || BLACK.equals(a))
                .apply();
        VERSION++;
    }

    /** 深黑主题（香槟金） */
    public static boolean black(Context c) {
        return BLACK.equals(appearance(c));
    }

    public static boolean dark(Context c) {
        String a = appearance(c);
        if (DARK.equals(a) || BLACK.equals(a)) return true;
        if (SYSTEM.equals(a)) {
            int m = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            return m == Configuration.UI_MODE_NIGHT_YES;
        }
        return false;
    }

    /** 旧接口：开关式深色 */
    public static void setDark(Context c, boolean dark) {
        setAppearance(c, dark ? DARK : LIGHT);
    }

    public static int version() {
        return VERSION;
    }
}
