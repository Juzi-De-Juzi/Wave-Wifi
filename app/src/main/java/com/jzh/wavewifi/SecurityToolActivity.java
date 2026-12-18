package com.jzh.wavewifi;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** 安全类工具：22 密码保险箱 / 26 权限审计 / 27 应用清单 */
public class SecurityToolActivity extends BaseActivity {

    private String tool;
    private LinearLayout content;
    private LinearLayout listBox;
    private TextView result;
    private SharedPreferences sp;

    private String master = null;
    private final List<String[]> entries = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tool);
        padSystemBars(R.id.root);
        tool = getIntent().getStringExtra("tool");
        content = (LinearLayout) findViewById(R.id.content);
        Tools.Def d = Tools.find(tool);
        ((TextView) findViewById(R.id.header_title)).setText(d == null ? "" : Tools.title(this, d));
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        sp = getSharedPreferences("gunmu", MODE_PRIVATE);

        if ("22".equals(tool)) buildVault();
        else if ("26".equals(tool)) buildAudit();
        else buildApps();
    }

    private void tip(String s) {
        s = T.of(s);
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text_secondary));
        t.setPadding(0, 0, 0, dp(12));
        content.addView(t);
    }

    private void button(String label, View.OnClickListener l) {
        label = T.of(label);
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextSize(14);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundResource(R.drawable.ripple_primary);
        b.setPadding(dp(18), dp(11), dp(18), dp(11));
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                l.onClick(v);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        content.addView(b, lp);
    }

    private void resultBox() {
        result = new TextView(this);
        result.setId(R.id.patch_result);
        result.setTextSize(14);
        result.setTextColor(getResources().getColor(R.color.text));
        result.setTextIsSelectable(true);
        result.setVisibility(View.GONE);
        result.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (result != null) result.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        result.setPadding(dp(14), dp(12), dp(14), dp(12));
        result.setBackgroundResource(R.drawable.card);
        result.setVisibility(View.GONE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        content.addView(result, lp);
    }

    private void setResult(String s) {
        result.setText(s);
        result.setVisibility(View.VISIBLE);
    }

    // ---------- 22 密码保险箱 ----------
    private void buildVault() {
        tip(T.of("条目用主口令加密后存在本机（PBKDF2 + AES），卸载 App 即清空。") + "\n" + T.of("主口令一旦忘记，数据无法恢复。"));
        button(T.of("添加一条"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addEntry();
            }
        });
        resultBox();
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(listBox);

        if (sp.contains("vault_data")) {
            askMaster(false);
        } else {
            askMaster(true);
        }
    }

    private void askMaster(final boolean create) {
        final EditText et = new EditText(this);
        et.setHint(create ? T.of("设置主口令（至少 4 位）") : T.of("输入主口令"));
        et.setSingleLine(true);
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(create ? T.of("创建密码保险箱") : T.of("解锁密码保险箱"))
                .setCancelable(false)
                .setView(et)
                .setPositiveButton(create ? T.of("创建") : T.of("解锁"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String p = et.getText().toString();
                        if (p.length() < 4) {
                            U.toast(SecurityToolActivity.this, T.of("口令至少 4 位"));
                            askMaster(create);
                            return;
                        }
                        if (create) {
                            master = p;
                            saveVault();
                            renderVault();
                        } else {
                            master = p;
                            loadVault();
                        }
                    }
                });
        if (create) {
            b.setNegativeButton(T.of("取消"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    finish();
                }
            });
        }
        b.show();
    }

    private void loadVault() {
        entries.clear();
        String data = sp.getString("vault_data", "");
        String json = Vault.decryptText(data, master);
        if (json == null) {
            U.toast(this, T.of("主口令不对"));
            master = null;
            askMaster(false);
            return;
        }
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONArray e = arr.getJSONArray(i);
                entries.add(new String[]{e.getString(0), e.getString(1), e.getString(2)});
            }
        } catch (Exception ignored) {
        }
        renderVault();
    }

    private void saveVault() {
        try {
            JSONArray arr = new JSONArray();
            for (String[] e : entries) {
                JSONArray one = new JSONArray();
                one.put(e[0]);
                one.put(e[1]);
                one.put(e[2]);
                arr.put(one);
            }
            String enc = Vault.encryptText(arr.toString(), master);
            sp.edit().putString("vault_data", enc).apply();
        } catch (Exception ignored) {
        }
    }

    private void renderVault() {
        if (listBox == null) return;
        listBox.removeAllViews();
        if (entries.isEmpty()) {
            TextView t = new TextView(this);
            t.setText(T.of("还没有条目，点上面添加"));
            t.setTextSize(13);
            t.setTextColor(getResources().getColor(R.color.text_secondary));
            listBox.addView(t);
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            final int idx = i;
            final String[] e = entries.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            TextView t = new TextView(this);
            t.setText(e[0]);
            t.setTextSize(15);
            t.setTextColor(getResources().getColor(R.color.text));
            TextView s = new TextView(this);
            s.setText(e[1] + " · ●●●●●●");
            s.setTextSize(12);
            s.setTextColor(getResources().getColor(R.color.text_secondary));
            row.addView(t);
            row.addView(s);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showEntry(idx);
                }
            });
            listBox.addView(row, lp);
        }
    }

    private void showEntry(final int idx) {
        final String[] e = entries.get(idx);
        new AlertDialog.Builder(this)
                .setTitle(e[0])
                .setMessage(T.of("账号：") + e[1] + T.of("密码：") + e[2])
                .setPositiveButton(T.of("复制密码"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        U.copy(SecurityToolActivity.this, e[2]);
                    }
                })
                .setNeutralButton(T.of("删除"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        entries.remove(idx);
                        saveVault();
                        renderVault();
                    }
                })
                .setNegativeButton(T.of("关闭"), null)
                .show();
    }

    private void addEntry() {
        if (master == null) {
            U.toast(this, T.of("请先解锁"));
            askMaster(false);
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), 0, dp(20), 0);
        final EditText n = new EditText(this);
        n.setHint(T.of("名称，如 邮箱"));
        final EditText a = new EditText(this);
        a.setHint(T.of("账号 / 用户名"));
        final EditText p = new EditText(this);
        p.setHint(T.of("密码"));
        box.addView(n);
        box.addView(a);
        box.addView(p);
        new AlertDialog.Builder(this)
                .setTitle(T.of("新条目"))
                .setView(box)
                .setPositiveButton(T.of("保存"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String nn = n.getText().toString().trim();
                        if (nn.isEmpty()) nn = T.of("未命名");
                        entries.add(new String[]{nn, a.getText().toString(), p.getText().toString()});
                        saveVault();
                        renderVault();
                    }
                })
                .setNegativeButton(T.of("取消"), null)
                .show();
    }

    // ---------- 26 权限审计 ----------
    private void buildAudit() {
        tip(T.of("列出Wave 自己申请的所有权限及授予状态，并统计本机可见应用里带敏感权限的数量。"));
        button(T.of("查看本机权限"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                auditSelf();
            }
        });
        button(T.of("打开系统权限设置"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent it = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()));
                    startActivity(it);
                } catch (Exception e) {
                    U.toast(SecurityToolActivity.this, T.of("打不开设置"));
                }
            }
        });
        resultBox();
    }

    private void auditSelf() {
        StringBuilder sb = new StringBuilder(T.of("Wave 申请权限："));
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), PackageManager.GET_PERMISSIONS);
            if (pi.requestedPermissions == null) {
                sb.append(T.of("没有申请权限"));
            } else {
                for (int i = 0; i < pi.requestedPermissions.length; i++) {
                    boolean granted = (pi.requestedPermissionsFlags[i] & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0;
                    sb.append(granted ? "✅ " : "⛔ ").append(pi.requestedPermissions[i].replace("android.permission.", "")).append("\n");
                }
            }
        } catch (Exception e) {
            sb.append(T.of("读取失败：")).append(e.getMessage());
        }
        setResult(sb.toString());
    }

    // ---------- 27 应用清单 ----------
    private void buildApps() {
        tip(T.of("导出本机可见应用清单（名称 / 包名 / 版本 / 是否系统应用）为 CSV，可直接粘贴进表格。"));
        button(T.of("生成 CSV 并复制"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportApps();
            }
        });
        resultBox();
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(listBox);
    }

    private void exportApps() {
        final StringBuilder csv = new StringBuilder(T.of("应用名称,包名,版本,类型"));
        final List<ApplicationInfo> apps;
        try {
            apps = getPackageManager().getInstalledApplications(0);
        } catch (Exception e) {
            setResult(T.of("读取失败"));
            return;
        }
        final List<String[]> rows = new ArrayList<>();
        for (ApplicationInfo ai : apps) {
            String name;
            try {
                name = String.valueOf(ai.loadLabel(getPackageManager()));
            } catch (Exception e) {
                name = ai.packageName;
            }
            String ver = "";
            try {
                ver = getPackageManager().getPackageInfo(ai.packageName, 0).versionName;
            } catch (Exception ignored) {
            }
            boolean sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            rows.add(new String[]{name, ai.packageName, ver == null ? "" : ver, sys ? T.of("系统") : T.of("用户")});
        }
        Collections.sort(rows, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                return a[0].compareToIgnoreCase(b[0]);
            }
        });
        for (String[] r : rows) {
            csv.append(escape(r[0])).append(",").append(r[1]).append(",")
                    .append(r[2]).append(",").append(r[3]).append("\n");
        }
        U.copy(this, csv.toString());
        setResult(T.of("共") + " " + rows.size() + " " + T.of("个应用，CSV 已复制到剪贴板。") + "\n" + T.of("前 10 行预览：")
                + csv.substring(0, Math.min(csv.length(), 260)) + "…");

        listBox.removeAllViews();
        int max = Math.min(30, rows.size());
        StringBuilder head = new StringBuilder();
        for (int i = 0; i < max; i++) {
            String[] r = rows.get(i);
            head.append(r[0]).append("  ").append(r[3]).append("\n").append(r[1]).append("\n\n");
            TextView t = new TextView(this);
            t.setText(r[0] + (r[3].equals(T.of("系统")) ? T.of("（系统）") : ""));
            t.setTextSize(14);
            t.setTextColor(getResources().getColor(R.color.text));
            t.setBackgroundResource(R.drawable.card);
            t.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            listBox.addView(t, lp);
        }
        if (rows.size() > 30) {
            TextView more = new TextView(this);
            more.setText(T.of("…共") + " " + rows.size() + " " + T.of("个，完整清单在剪贴板"));
            more.setTextSize(12);
            more.setTextColor(getResources().getColor(R.color.text_secondary));
            listBox.addView(more);
        }
    }

    private String escape(String s) {
        if (s.contains(",") || s.contains("\"")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }
}
