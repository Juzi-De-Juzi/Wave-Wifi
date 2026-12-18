package com.jzh.wavewifi;

import android.content.Context;

/** 彩蛋状态：本次运行内有效，退出 App 后失效，需重新连点头像解锁 */
public final class Egg {

    private static boolean active = false;

    public static boolean active(Context c) {
        return active;
    }

    public static void activate(Context c) {
        active = true;
    }

    public static void reset() {
        active = false;
    }
}
