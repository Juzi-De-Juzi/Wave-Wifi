package com.jzh.wavewifi;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TextView;

public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        padSystemBars(R.id.root);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.settings_title);
        ((TextView) findViewById(R.id.tv_language_value)).setText(LocaleHelper.label(this, LocaleHelper.get(this)));

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        findViewById(R.id.item_version).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPage(v, new Intent(SettingsActivity.this, AboutActivity.class));
            }
        });
        findViewById(R.id.item_language).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLanguageDialog();
            }
        });
        findViewById(R.id.item_website).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openWebsite();
            }
        });
        findViewById(R.id.item_feedback).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMail();
            }
        });

        final TextView appearanceValue = findViewById(R.id.tv_appearance_value);
        appearanceValue.setText(appearanceLabel(Theme.appearance(this)));
        findViewById(R.id.item_appearance).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAppearanceDialog(appearanceValue);
            }
        });

        final Switch sw = findViewById(R.id.sw_vibration);
        sw.setChecked(getSharedPreferences("gunmu", MODE_PRIVATE).getBoolean("vibrate", true));
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                getSharedPreferences("gunmu", MODE_PRIVATE).edit().putBoolean("vibrate", isChecked).apply();
            }
        });
    }

    /** 外观名称（深黑带 Beta 标） */
    private String appearanceLabel(String key) {
        if (Theme.BLACK.equals(key)) return getString(R.string.theme_black) + " Beta";
        if (Theme.DARK.equals(key)) return getString(R.string.theme_dark);
        if (Theme.LIGHT.equals(key)) return getString(R.string.theme_light);
        return getString(R.string.theme_system);
    }

    private void showAppearanceDialog(final TextView value) {
        final String[] keys = {Theme.SYSTEM, Theme.LIGHT, Theme.DARK, Theme.BLACK};
        final String[] labels = {
                getString(R.string.theme_system),
                getString(R.string.theme_light),
                getString(R.string.theme_dark),
                getString(R.string.theme_black) + "（Beta）"
        };
        String cur = Theme.appearance(this);
        int checked = 0;
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(cur)) checked = i;
        new AlertDialog.Builder(this)
                .setTitle(R.string.appearance_title)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Theme.setAppearance(SettingsActivity.this, keys[which]);
                        value.setText(labels[which]);
                        dialog.dismiss();
                        recreate();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
    }

    /** 打开项目 GitHub 主页 */
    private void openWebsite() {
        Intent web = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Juzi-De-Juzi/Wave-Wifi"));
        web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(web);
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "github.com/Juzi-De-Juzi/Wave-Wifi", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** 唤起系统默认邮箱应用撰写反馈邮件；没有邮箱 app 时给出提示。*/
    private void openMail() {
        Intent mail = new Intent(Intent.ACTION_SENDTO);
        mail.setData(android.net.Uri.parse("mailto:jzh680313@163.com"));
        mail.putExtra(Intent.EXTRA_SUBJECT, "Wave-Wifi feedback");
        try {
            startActivity(Intent.createChooser(mail, getString(R.string.item_feedback)));
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "jzh680313@163.com", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void showLanguageDialog() {
        final String[] keys = {"", "zh-HK", "zh-TW", "en", "ja", "ko", "fr", "ru", "es"};
        final String[] labels = {
                getString(R.string.lang_zh),
                getString(R.string.lang_hk),
                getString(R.string.lang_tw),
                getString(R.string.lang_en),
                getString(R.string.lang_ja),
                getString(R.string.lang_ko),
                getString(R.string.lang_fr),
                getString(R.string.lang_ru),
                getString(R.string.lang_es)
        };
        String current = LocaleHelper.get(this);
        int checked = 0;
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(current)) checked = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.lang_title)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        LocaleHelper.set(SettingsActivity.this, keys[which]);
                        restartApp();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void restartApp() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finishAffinity();
    }
}
