package com.jzh.wavewifi;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;

/**
 * v1.1 Beta 4：「关于」页控制器（iOS 风格）。
 * 与工具箱页同处一个 Activity，切换时只滑动内容视图，底部毛玻璃 Tab 栏始终固定。
 */
public class AboutPanel {

    private final BaseActivity act;
    private final View root;

    public AboutPanel(BaseActivity act, View root) {
        this.act = act;
        this.root = root;
    }

    public void bind() {
        String ver = "1.1 Beta 5";
        int code = 7;
        try {
            PackageInfo info = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
            if (info.versionName != null) ver = info.versionName;
            code = info.versionCode;
        } catch (Exception ignored) {
        }
        ((TextView) root.findViewById(R.id.tv_version))
                .setText(act.getString(R.string.about_version_line, ver, code));

        final TextView appearanceValue = (TextView) root.findViewById(R.id.tv_appearance_value);
        appearanceValue.setText(appearanceLabel(Theme.appearance(act)));
        root.findViewById(R.id.about_theme).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.pressFeedback(v);
                showAppearanceDialog(appearanceValue);
            }
        });

        final Switch sw = (Switch) root.findViewById(R.id.sw_vibration);
        sw.setChecked(act.getSharedPreferences("gunmu", BaseActivity.MODE_PRIVATE).getBoolean("vibrate", true));
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                act.getSharedPreferences("gunmu", BaseActivity.MODE_PRIVATE)
                        .edit().putBoolean("vibrate", isChecked).apply();
            }
        });

        ((TextView) root.findViewById(R.id.tv_language_value))
                .setText(LocaleHelper.label(act, LocaleHelper.get(act)));
        root.findViewById(R.id.about_language).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.pressFeedback(v);
                showLanguageDialog();
            }
        });

        root.findViewById(R.id.about_github).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.pressFeedback(v);
                openUrl("https://github.com/Juzi-De-Juzi/Wave-Wifi");
            }
        });

        root.findViewById(R.id.about_compat).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.pressFeedback(v);
                act.openPage(v, AboutInfoActivity.intent(act, AboutInfoActivity.PAGE_COMPAT));
            }
        });

        root.findViewById(R.id.about_guide).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.pressFeedback(v);
                act.openPage(v, AboutInfoActivity.intent(act, AboutInfoActivity.PAGE_GUIDE));
            }
        });

        root.findViewById(R.id.about_credits).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.pressFeedback(v);
                act.openPage(v, AboutInfoActivity.intent(act, AboutInfoActivity.PAGE_CREDITS));
            }
        });
    }

    private String appearanceLabel(String key) {
        if (Theme.BLACK.equals(key)) return act.getString(R.string.theme_black) + " Beta";
        if (Theme.DARK.equals(key)) return act.getString(R.string.theme_dark);
        if (Theme.LIGHT.equals(key)) return act.getString(R.string.theme_light);
        return act.getString(R.string.theme_system);
    }

    private void showAppearanceDialog(final TextView value) {
        final String[] keys = {Theme.SYSTEM, Theme.LIGHT, Theme.DARK, Theme.BLACK};
        final String[] labels = {
                act.getString(R.string.theme_system),
                act.getString(R.string.theme_light),
                act.getString(R.string.theme_dark),
                act.getString(R.string.theme_black) + "（Beta）"
        };
        String cur = Theme.appearance(act);
        int checked = 0;
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(cur)) checked = i;
        new AlertDialog.Builder(act)
                .setTitle(R.string.appearance_title)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Theme.setAppearance(act, keys[which]);
                        value.setText(labels[which]);
                        dialog.dismiss();
                        act.recreate();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showLanguageDialog() {
        final String[] keys = {"", "zh-HK", "zh-TW", "en", "ja", "ko", "fr", "ru", "es"};
        final String[] labels = {
                act.getString(R.string.lang_zh),
                act.getString(R.string.lang_hk),
                act.getString(R.string.lang_tw),
                act.getString(R.string.lang_en),
                act.getString(R.string.lang_ja),
                act.getString(R.string.lang_ko),
                act.getString(R.string.lang_fr),
                act.getString(R.string.lang_ru),
                act.getString(R.string.lang_es)
        };
        String current = LocaleHelper.get(act);
        int checked = 0;
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(current)) checked = i;
        }
        new AlertDialog.Builder(act)
                .setTitle(R.string.lang_title)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        LocaleHelper.set(act, keys[which]);
                        restartApp();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void openUrl(String url) {
        Intent web = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
        web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            act.startActivity(web);
        } catch (Exception e) {
            android.widget.Toast.makeText(act, url, android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void restartApp() {
        Intent i = new Intent(act, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        act.startActivity(i);
        act.finishAffinity();
    }
}
