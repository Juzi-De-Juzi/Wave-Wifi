package com.jzh.wavewifi;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

/** 应用内语言：默认简体中文，另可选 8 种 */
public class LocaleHelper {

    public static final String KEY = "lang";

    public static String get(Context c) {
        SharedPreferences sp = c.getSharedPreferences("gunmu", Context.MODE_PRIVATE);
        return sp.getString(KEY, "");
    }

    public static void set(Context c, String lang) {
        c.getSharedPreferences("gunmu", Context.MODE_PRIVATE).edit().putString(KEY, lang).apply();
    }

    public static Locale localeOf(String lang) {
        if (lang == null) return null;
        switch (lang) {
            case "en": return Locale.ENGLISH;
            case "zh-HK": return new Locale("zh", "HK");
            case "zh-TW": return new Locale("zh", "TW");
            case "ja": return Locale.JAPANESE;
            case "ko": return Locale.KOREAN;
            case "fr": return Locale.FRENCH;
            case "ru": return new Locale("ru", "RU");
            case "es": return new Locale("es", "ES");
            default: return null;
        }
    }

    public static Context wrap(Context base) {
        Configuration conf = new Configuration(base.getResources().getConfiguration());
        boolean changed = false;
        Locale locale = localeOf(get(base));
        if (locale != null) {
            Locale.setDefault(locale);
            conf.setLocale(locale);
            changed = true;
        }
        int night = Theme.dark(base) ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
        if ((conf.uiMode & Configuration.UI_MODE_NIGHT_MASK) != night) {
            conf.uiMode = (conf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | night;
            changed = true;
        }
        return changed ? base.createConfigurationContext(conf) : base;
    }

    public static String label(Context c, String lang) {
        if (lang == null) return c.getString(R.string.lang_zh);
        switch (lang) {
            case "en": return c.getString(R.string.lang_en);
            case "zh-HK": return c.getString(R.string.lang_hk);
            case "zh-TW": return c.getString(R.string.lang_tw);
            case "ja": return c.getString(R.string.lang_ja);
            case "ko": return c.getString(R.string.lang_ko);
            case "fr": return c.getString(R.string.lang_fr);
            case "ru": return c.getString(R.string.lang_ru);
            case "es": return c.getString(R.string.lang_es);
            default: return c.getString(R.string.lang_zh);
        }
    }
}
