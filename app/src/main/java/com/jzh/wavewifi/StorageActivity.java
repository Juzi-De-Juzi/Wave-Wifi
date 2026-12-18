package com.jzh.wavewifi;

import android.Manifest;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Process;
import android.os.StatFs;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class StorageActivity extends BaseActivity {

    private static final int REQ_PERM = 1001;
    private static final long MIN_SIZE = 512 * 1024;

    private TextView tvStorage;
    private TextView tvBig;
    private TextView tvDetail;
    private TextView tvProgress;
    private TextView tvResult;
    private TextView tvUsageHint;
    private TextView tvManualHint;
    private Button btnGrant;
    private Button btnScan;
    private Button btnDeleteAll;
    private Button btnUsageGrant;
    private LinearLayout listApps;
    private LinearLayout listDup;

    private final List<List<File>> groups = new ArrayList<>();
    private final List<Object[]> appCacheList = new ArrayList<>();  // {label, bytes, pkg}
    private long ownCache = 0;
    private long totalCache = 0;
    private Thread worker;
    private Thread cacheWorker;
    private volatile boolean alive = true;
    private boolean scannedCaches = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_storage);
        padSystemBars(R.id.root);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.tool_clean);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        tvStorage = findViewById(R.id.tv_storage_detail);
        tvBig = findViewById(R.id.tv_cache_big);
        tvDetail = findViewById(R.id.tv_cache_detail);
        tvProgress = findViewById(R.id.tv_dup_progress);
        tvResult = findViewById(R.id.tv_dup_result);
        tvUsageHint = findViewById(R.id.tv_usage_hint);
        tvManualHint = findViewById(R.id.tv_manual_hint);
        listApps = findViewById(R.id.list_apps);
        listDup = findViewById(R.id.list_dup);
        btnGrant = findViewById(R.id.btn_grant);
        btnScan = findViewById(R.id.btn_scan);
        btnDeleteAll = findViewById(R.id.btn_delete_all);
        btnUsageGrant = findViewById(R.id.btn_usage_grant);

        btnGrant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestAllFiles();
            }
        });
        btnUsageGrant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestUsageAccess();
            }
        });
        btnScan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!hasAllFiles()) {
                    Toast.makeText(StorageActivity.this, R.string.dup_need_perm, Toast.LENGTH_LONG).show();
                    requestAllFiles();
                    return;
                }
                startScan();
            }
        });
        btnDeleteAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDeleteAll();
            }
        });
        findViewById(R.id.btn_scan_cache).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scanCaches(true);
            }
        });
        findViewById(R.id.btn_clear_all).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClearAll();
            }
        });

        btnDeleteAll.setEnabled(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        btnGrant.setVisibility(hasAllFiles() ? View.GONE : View.VISIBLE);
        boolean usage = hasUsageAccess();
        tvUsageHint.setVisibility(usage ? View.GONE : View.VISIBLE);
        btnUsageGrant.setVisibility(usage ? View.GONE : View.VISIBLE);
        updateStorage();
        scanCaches(scannedCaches);
    }

    @Override
    protected void onDestroy() {
        alive = false;
        super.onDestroy();
    }

    // ---------- 权限 ----------

    private boolean hasAllFiles() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAllFiles() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                } catch (Exception ignored) {
                    Toast.makeText(this, R.string.perm_all_files_msg, Toast.LENGTH_LONG).show();
                }
            }
        } else {
            requestPermissions(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
            }, REQ_PERM);
        }
    }

    private boolean hasUsageAccess() {
        try {
            AppOpsManager ops = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            if (ops == null) return false;
            int mode;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(), getPackageName());
            } else {
                mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(), getPackageName());
            }
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private void requestUsageAccess() {
        try {
            Intent i = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            } catch (Exception ignored) {
                Toast.makeText(this, R.string.cache_usage_need, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM) {
            btnGrant.setVisibility(hasAllFiles() ? View.GONE : View.VISIBLE);
        }
    }

    // ---------- 存储与缓存 ----------

    private String fmt(long bytes) {
        if (bytes <= 0) return "0 B";
        double v = bytes;
        String[] u = {"B", "KB", "MB", "GB", "TB"};
        int i = 0;
        while (v >= 1024 && i < u.length - 1) {
            v /= 1024;
            i++;
        }
        return String.format(java.util.Locale.US, "%.1f %s", v, u[i]);
    }

    private void updateStorage() {
        try {
            File ext = Environment.getExternalStorageDirectory();
            StatFs fs = new StatFs(ext.getAbsolutePath());
            tvStorage.setText(getString(R.string.storage_detail,
                    fmt(fs.getAvailableBytes()), fmt(fs.getTotalBytes())));
        } catch (Exception e) {
            tvStorage.setText("-");
        }
    }

    private long sizeOf(File dir) {
        if (dir == null || !dir.exists()) return 0;
        if (dir.isFile()) return dir.length();
        long sum = 0;
        File[] kids = dir.listFiles();
        if (kids == null) return 0;
        for (File f : kids) sum += sizeOf(f);
        return sum;
    }

    private long ownCacheSize() {
        return sizeOf(getCacheDir()) + sizeOf(getExternalCacheDir()) + sizeOf(getCodeCacheDir());
    }

    /** 统计本应用 + 所有其他应用的缓存；需要“使用情况访问权限”才能读别的应用 */
    private void scanCaches(final boolean force) {
        if (cacheWorker != null && cacheWorker.isAlive()) return;
        scannedCaches = true;
        tvDetail.setText(R.string.cache_scanning);
        cacheWorker = new Thread(new Runnable() {
            @Override
            public void run() {
                ownCache = ownCacheSize();
                appCacheList.clear();
                long total = ownCache;
                boolean canRead = hasUsageAccess() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O;
                if (canRead) {
                    StorageStatsManager ssm = null;
                    try {
                        ssm = (StorageStatsManager) getSystemService(Context.STORAGE_STATS_SERVICE);
                    } catch (Exception ignored) {
                    }
                    PackageManager pm = getPackageManager();
                    List<ApplicationInfo> apps = pm.getInstalledApplications(0);
                    for (ApplicationInfo ai : apps) {
                        if (!alive) return;
                        if (ai.packageName.equals(getPackageName())) continue;
                        long cb = 0;
                        try {
                            StorageStats st = ssm.queryStatsForPackage(
                                    StorageManager.UUID_DEFAULT, ai.packageName, Process.myUserHandle());
                            cb = st.getCacheBytes();
                        } catch (Exception ignored) {
                        }
                        if (cb > 0) {
                            total += cb;
                            if (cb >= 1024 * 1024) {
                                String label;
                                try {
                                    label = pm.getApplicationLabel(ai).toString();
                                } catch (Exception e) {
                                    label = ai.packageName;
                                }
                                appCacheList.add(new Object[]{label, cb, ai.packageName});
                            }
                        }
                    }
                    Collections.sort(appCacheList, new Comparator<Object[]>() {
                        @Override
                        public int compare(Object[] a, Object[] b) {
                            return Long.compare((Long) b[1], (Long) a[1]);
                        }
                    });
                }
                totalCache = total;
                final boolean readable = canRead;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        tvBig.setText(fmt(totalCache));
                        tvDetail.setText(getString(R.string.own_cache) + " " + fmt(ownCache)
                                + "  ·  " + getString(R.string.cache_apps_count, appCacheList.size()));
                        showApps();
                        if (!readable) {
                            tvUsageHint.setVisibility(View.VISIBLE);
                            btnUsageGrant.setVisibility(View.VISIBLE);
                        } else {
                            tvUsageHint.setVisibility(View.GONE);
                            btnUsageGrant.setVisibility(View.GONE);
                        }
                    }
                });
            }
        });
        cacheWorker.start();
    }

    private void showApps() {
        listApps.removeAllViews();
        for (final Object[] row : appCacheList) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.HORIZONTAL);
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setPadding(dp(4), dp(9), dp(4), dp(9));
            box.setBackgroundResource(android.R.drawable.list_selector_background);

            TextView name = new TextView(this);
            name.setText((String) row[0]);
            name.setTextSize(13);
            name.setTextColor(getResources().getColor(R.color.text));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            name.setLayoutParams(lp);
            box.addView(name);

            TextView size = new TextView(this);
            size.setText(fmt((Long) row[1]));
            size.setTextSize(12);
            size.setTextColor(getResources().getColor(R.color.primary));
            box.addView(size);

            box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        i.setData(Uri.parse("package:" + row[2]));
                        startActivity(i);
                    } catch (Exception e) {
                        Toast.makeText(StorageActivity.this, R.string.cache_manual_hint, Toast.LENGTH_SHORT).show();
                    }
                }
            });
            listApps.addView(box);
        }
        if (appCacheList.isEmpty()) {
            TextView hint = new TextView(this);
            hint.setText(R.string.cache_none_app);
            hint.setTextSize(12);
            hint.setTextColor(getResources().getColor(R.color.text_secondary));
            hint.setPadding(0, dp(8), 0, 0);
            listApps.addView(hint);
        }
        tvManualHint.setVisibility(appCacheList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void confirmClearAll() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.cache_clear_all_msg)
                .setPositiveButton(R.string.cache_clear_all, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        clearAll();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void clearAll() {
        long before = ownCacheSize();
        deleteChildren(getCacheDir());
        deleteChildren(getExternalCacheDir());
        deleteChildren(getCodeCacheDir());
        long after = ownCacheSize();
        long freed = Math.max(before - after, 0);
        Toast.makeText(this, getString(R.string.cache_clear_all_done, fmt(freed), appCacheList.size()),
                Toast.LENGTH_LONG).show();
        scanCaches(true);
    }

    private void deleteChildren(File dir) {
        if (dir == null) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File f : kids) {
            if (f.isDirectory()) deleteChildren(f);
            f.delete();
        }
    }

    // ---------- 重复文件扫描 ----------

    private void startScan() {
        if (worker != null && worker.isAlive()) return;
        listDup.removeAllViews();
        groups.clear();
        btnDeleteAll.setEnabled(false);
        tvResult.setText("");
        tvProgress.setText("");
        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                scan();
            }
        });
        worker.start();
    }

    private void scan() {
        Map<Long, List<File>> bySize = new HashMap<>();
        File root = Environment.getExternalStorageDirectory();
        if (root == null || !root.exists()) {
            toast(R.string.dup_none);
            return;
        }
        File[] top = root.listFiles();
        if (top == null) {
            toast(R.string.dup_none);
            return;
        }
        for (File d : top) {
            if (!alive) return;
            if (d.isDirectory() && !d.getName().equalsIgnoreCase("Android")
                    && !d.getName().startsWith(".")) {
                collect(d, bySize);
            }
        }
        int done = 0;
        int found = 0;
        for (Map.Entry<Long, List<File>> e : bySize.entrySet()) {
            if (!alive) return;
            List<File> same = e.getValue();
            if (same.size() < 2) continue;
            Map<String, List<File>> byHash = new HashMap<>();
            for (File f : same) {
                if (!alive) return;
                String h = md5(f);
                done++;
                if (h != null) {
                    List<File> l = byHash.get(h);
                    if (l == null) {
                        l = new ArrayList<>();
                        byHash.put(h, l);
                    }
                    l.add(f);
                }
                if (done % 20 == 0) {
                    final int dpv = done;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            tvProgress.setText(getString(R.string.dup_scanning, dpv));
                        }
                    });
                }
            }
            for (List<File> l : byHash.values()) {
                if (l.size() >= 2) {
                    groups.add(l);
                    found++;
                }
            }
        }
        final int n = found;
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                tvProgress.setText("");
                if (n == 0) {
                    tvResult.setText(R.string.dup_none);
                    btnDeleteAll.setEnabled(false);
                } else {
                    long reclaim = 0;
                    for (List<File> g : groups) reclaim += g.get(0).length() * (g.size() - 1);
                    tvResult.setText(getString(R.string.dup_result, n, fmt(reclaim)));
                    btnDeleteAll.setEnabled(true);
                    showGroups();
                }
            }
        });
    }

    private void collect(File dir, Map<Long, List<File>> bySize) {
        if (!alive) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File f : kids) {
            if (!alive) return;
            if (f.isDirectory()) {
                String n = f.getName();
                if (!n.equalsIgnoreCase("Android") && !n.startsWith(".")) collect(f, bySize);
            } else if (f.length() >= MIN_SIZE) {
                List<File> l = bySize.get(f.length());
                if (l == null) {
                    l = new ArrayList<>();
                    bySize.put(f.length(), l);
                }
                l.add(f);
            }
        }
    }

    private String md5(File f) {
        InputStream is = null;
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            is = new FileInputStream(f);
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) > 0) md.update(buf, 0, r);
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            try {
                if (is != null) is.close();
            } catch (Exception ignored) {
            }
        }
    }

    private void showGroups() {
        listDup.removeAllViews();
        for (final List<File> g : groups) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackgroundResource(R.drawable.chip_bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            box.setLayoutParams(lp);
            box.setPadding(dp(12), dp(10), dp(12), dp(10));

            TextView info = new TextView(this);
            info.setText(getString(R.string.dup_group, g.size(), fmt(g.get(0).length()))
                    + "\n" + g.get(0).getName());
            info.setTextSize(12);
            info.setTextColor(getResources().getColor(R.color.text));
            box.addView(info);

            TextView del = new TextView(this);
            del.setText(R.string.dup_delete);
            del.setTextSize(12);
            del.setTextColor(getResources().getColor(R.color.primary));
            del.setGravity(Gravity.END);
            del.setPadding(0, dp(6), 0, 0);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(g);
                }
            });
            box.addView(del);
            listDup.addView(box);
        }
    }

    private void confirmDelete(final List<File> g) {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.dup_delete_msg, g.size() - 1))
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteExtras(g);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private long[] extrasOf(List<File> g) {
        File keep = g.get(0);
        for (File f : g) {
            if (f.lastModified() > keep.lastModified()) keep = f;
        }
        long bytes = 0;
        int count = 0;
        for (File f : g) {
            if (!f.equals(keep)) {
                bytes += f.length();
                count++;
            }
        }
        return new long[]{count, bytes, keep.lastModified()};
    }

    private void deleteExtras(List<File> g) {
        File keep = g.get(0);
        for (File f : g) if (f.lastModified() > keep.lastModified()) keep = f;
        long freed = 0;
        int count = 0;
        for (File f : g) {
            if (f.equals(keep)) continue;
            long len = f.length();
            if (f.delete()) {
                freed += len;
                count++;
            }
        }
        Toast.makeText(this, getString(R.string.dup_deleted, count, fmt(freed)), Toast.LENGTH_SHORT).show();
        groups.remove(g);
        refreshDupResult();
    }

    private void confirmDeleteAll() {
        int totalCount = 0;
        long totalBytes = 0;
        for (List<File> g : groups) {
            long[] e = extrasOf(g);
            totalCount += (int) e[0];
            totalBytes += e[1];
        }
        if (totalCount == 0) {
            Toast.makeText(this, R.string.dup_none, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.dup_delete_all_msg, totalCount, fmt(totalBytes)))
                .setPositiveButton(R.string.dup_delete_all, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteAll();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteAll() {
        long freed = 0;
        int count = 0;
        for (List<File> g : groups) {
            File keep = g.get(0);
            for (File f : g) if (f.lastModified() > keep.lastModified()) keep = f;
            for (File f : g) {
                if (f.equals(keep)) continue;
                long len = f.length();
                if (f.delete()) {
                    freed += len;
                    count++;
                }
            }
        }
        groups.clear();
        listsClear();
        Toast.makeText(this, getString(R.string.dup_delete_all_done, count, fmt(freed)), Toast.LENGTH_LONG).show();
    }

    private void listsClear() {
        listDup.removeAllViews();
        btnDeleteAll.setEnabled(false);
        tvResult.setText(R.string.dup_none);
    }

    private void refreshDupResult() {
        listDup.removeAllViews();
        if (groups.isEmpty()) {
            btnDeleteAll.setEnabled(false);
            tvResult.setText(R.string.dup_none);
            return;
        }
        long reclaim = 0;
        for (List<File> gg : groups) reclaim += gg.get(0).length() * (gg.size() - 1);
        tvResult.setText(getString(R.string.dup_result, groups.size(), fmt(reclaim)));
        btnDeleteAll.setEnabled(true);
        showGroups();
    }

    private void toast(final int res) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(StorageActivity.this, res, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
