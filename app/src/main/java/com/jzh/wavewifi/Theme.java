package com.jzh.wavewifi;

import android.content.Context;

/** 深色模式开关：偏好 + 全局版本号（用于通知已打开的页面重建） */
public final class Theme {

    private static int VERSION = 0;

    public static boolean dark(Context c) {
        return c.getSharedPreferences("gunmu", Context.MODE_PRIVATE).getBoolean("dark", false);
    }

    public static void setDark(Context c, boolean dark) {
        c.getSharedPreferences("gunmu", Context.MODE_PRIVATE).edit().putBoolean("dark", dark).apply();
        VERSION++;
    }

    public static int version() {
        return VERSION;
    }
}
