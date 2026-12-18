package com.jzh.wavewifi;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Point;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;

public class DeviceInfoActivity extends BaseActivity {

    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_info);
        padSystemBars(R.id.root);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.tool_info);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        list = findViewById(R.id.list_info);
        buildSystem();
        buildHardware();
        buildCamera();
        buildChecks();
    }

    // ---------- 工具 ----------

    private void section(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(15);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(getResources().getColor(R.color.text));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        list.addView(tv);
    }

    private void row(String label, String value) {
        row(label, value, 0);
    }

    private void row(String label, String value, int color) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackgroundResource(R.drawable.card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        box.setLayoutParams(lp);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        l.setTextColor(getResources().getColor(R.color.text_secondary));
        l.setLayoutParams(new LinearLayout.LayoutParams(dp(86), LinearLayout.LayoutParams.WRAP_CONTENT));
        box.addView(l);

        TextView v = new TextView(this);
        v.setText(value == null || value.isEmpty() ? "-" : value);
        v.setTextSize(13);
        v.setTextColor(color != 0 ? color : getResources().getColor(R.color.text));
        v.setGravity(Gravity.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        v.setLayoutParams(vlp);
        box.addView(v);

        list.addView(box);
    }

    private String fmt(long bytes) {
        double v = bytes;
        String[] u = {"B", "KB", "MB", "GB", "TB"};
        int i = 0;
        while (v >= 1024 && i < u.length - 1) {
            v /= 1024;
            i++;
        }
        return String.format(Locale.US, "%.1f %s", v, u[i]);
    }

    // ---------- 系统 ----------

    private void buildSystem() {
        section(getString(R.string.info_sys));
        row(getString(R.string.info_brand), Build.BRAND);
        row(getString(R.string.info_model), Build.MODEL);
        row(getString(R.string.info_device), Build.DEVICE);
        row(getString(R.string.info_manufacturer), Build.MANUFACTURER);
        row(getString(R.string.info_android), Build.VERSION.RELEASE + "  (API " + Build.VERSION.SDK_INT + ")");
        String patch = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? Build.VERSION.SECURITY_PATCH : "-";
        row(getString(R.string.info_patch), patch);
        String kernel = System.getProperty("os.version");
        row(getString(R.string.info_kernel), kernel);
    }

    // ---------- 硬件 ----------

    private void buildHardware() {
        section(getString(R.string.info_hw));

        StringBuilder abi = new StringBuilder();
        for (int i = 0; i < Build.SUPPORTED_ABIS.length; i++) {
            if (i > 0) abi.append(", ");
            abi.append(Build.SUPPORTED_ABIS[i]);
        }
        row(getString(R.string.info_cpu), abi.toString());
        row(getString(R.string.info_cores), String.valueOf(Runtime.getRuntime().availableProcessors()));

        String gpu = "-";
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                gpu = "OpenGL ES " + am.getDeviceConfigurationInfo().getGlEsVersion();
            }
        } catch (Exception ignored) {
        }
        row(getString(R.string.info_gpu), gpu);

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int wDp = (int) (dm.widthPixels / dm.density);
        int hDp = (int) (dm.heightPixels / dm.density);
        row(getString(R.string.info_screen), dm.widthPixels + " × " + dm.heightPixels + " px  ·  "
                + wDp + " × " + hDp + " dp");
        row(getString(R.string.info_density), dm.densityDpi + " dpi");
        float refresh = 60f;
        try {
            refresh = getWindowManager().getDefaultDisplay().getRefreshRate();
        } catch (Exception ignored) {
        }
        row(getString(R.string.info_refresh), String.format(Locale.US, "%.0f Hz", refresh));

        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ActivityManager am2 = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (am2 != null) am2.getMemoryInfo(mi);
        row(getString(R.string.info_ram), fmt(mi.availMem) + " / " + fmt(mi.totalMem));

        try {
            StatFs data = new StatFs(Environment.getDataDirectory().getAbsolutePath());
            row(getString(R.string.info_storage), getString(R.string.storage_detail,
                    fmt(data.getAvailableBytes()), fmt(data.getTotalBytes())));
        } catch (Exception e) {
            row(getString(R.string.info_storage), "-");
        }

        buildBattery();
    }

    private void buildBattery() {
        try {
            Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b == null) {
                row(getString(R.string.info_battery), "-");
                return;
            }
            int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            int volt = b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            int temp = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            String tech = b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY);
            int pct = scale > 0 ? (int) (level * 100f / scale) : -1;
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            String s = pct + "%" + (charging ? "  ⚡" : "")
                    + "  ·  " + volt + " mV"
                    + "  ·  " + String.format(Locale.US, "%.1f", temp / 10f) + "℃"
                    + (tech == null ? "" : "  ·  " + tech);
            row(getString(R.string.info_battery), s);
        } catch (Exception e) {
            row(getString(R.string.info_battery), "-");
        }
    }

    // ---------- 摄像头 ----------

    private void buildCamera() {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) {
                row(getString(R.string.info_camera), "-");
                return;
            }
            String[] ids = cm.getCameraIdList();
            if (ids.length == 0) {
                row(getString(R.string.info_camera), "-");
                return;
            }
            for (String id : ids) {
                String label = getString(R.string.info_camera);
                String value;
                try {
                    CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                    Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                    if (facing != null) {
                        if (facing == CameraCharacteristics.LENS_FACING_BACK) label = getString(R.string.info_back);
                        else if (facing == CameraCharacteristics.LENS_FACING_FRONT) label = getString(R.string.info_front);
                        else label = getString(R.string.info_external);
                    }
                    Point size = null;
                    try {
                        android.util.Size s = cc.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                        if (s != null) size = new Point(s.getWidth(), s.getHeight());
                    } catch (Exception ignored) {
                    }
                    float[] focal = cc.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
                    StringBuilder sb = new StringBuilder();
                    sb.append("ID ").append(id);
                    if (size != null) sb.append("  ·  ").append(size.x).append(" × ").append(size.y);
                    if (focal != null && focal.length > 0) {
                        sb.append("  ·  ").append(String.format(Locale.US, "%.1f", focal[0])).append(" mm");
                    }
                    sb.append("  ·  ").append(getString(R.string.info_camera));
                    value = sb.toString();
                } catch (Exception e) {
                    value = "ID " + id + "  ·  -";
                }
                row(label, value);
            }
        } catch (Exception e) {
            row(getString(R.string.info_camera), "-");
        }
    }

    // ---------- 真伪体检 ----------

    private void buildChecks() {
        section(getString(R.string.info_check));

        boolean emulator = false;
        String fp = (Build.FINGERPRINT == null ? "" : Build.FINGERPRINT).toLowerCase(Locale.US);
        String hw = (Build.HARDWARE == null ? "" : Build.HARDWARE).toLowerCase(Locale.US);
        if (fp.contains("generic") || fp.contains("emulator") || fp.contains("unknown")
                || hw.contains("goldfish") || hw.contains("ranchu")) {
            emulator = true;
        }
        boolean any = false;
        any |= checkLine(R.string.info_emu, emulator);

        boolean testKeys = Build.TAGS != null && Build.TAGS.contains("test-keys");
        any |= checkLine(R.string.info_testkeys, testKeys);

        boolean hasCam = false;
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            hasCam = cm != null && cm.getCameraIdList().length > 0;
        } catch (Exception ignored) {
        }
        any |= checkLine(R.string.info_nocam, !hasCam);

        String model = Build.MODEL == null ? "" : Build.MODEL.trim();
        String brand = Build.BRAND == null ? "" : Build.BRAND.trim();
        boolean badModel = model.isEmpty() || brand.isEmpty()
                || model.equalsIgnoreCase("Android") || model.equalsIgnoreCase("unknown");
        any |= checkLine(R.string.info_badmodel, badModel);

        if (!any) {
            checkLine2(R.string.info_good);
        }
    }

    private boolean checkLine(int msgRes, boolean suspicious) {
        if (!suspicious) return false;
        TextView tv = new TextView(this);
        tv.setText("⚠  " + getString(msgRes));
        tv.setTextSize(13);
        tv.setTextColor(0xFFC62828);
        tv.setBackgroundResource(R.drawable.card);
        tv.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        list.addView(tv);
        return true;
    }

    /** 全部检查通过时的结论行 */
    private void checkLine2(int msgRes) {
        TextView tv = new TextView(this);
        tv.setText("✓  " + getString(msgRes));
        tv.setTextSize(13);
        tv.setTextColor(0xFF2E7D32);
        tv.setBackgroundResource(R.drawable.card);
        tv.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        list.addView(tv);
    }
}
