package com.jzh.wavewifi;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 设备类工具：39 传感器总览 / 40 分贝计 / 41 尺子量角器 / 42 水平仪 / 43 GPS / 44 指南针 / 45 计步 / 46 电池 */
public class SensorToolActivity extends BaseActivity implements SensorEventListener {

    private String tool;
    private LinearLayout content;
    private TextView big;
    private TextView sub;
    private GView canvasView;
    private SensorManager sm;

    private LinearLayout sensorList;
    private final Map<Integer, TextView> sensorRows = new HashMap<>();

    private AudioRecord recorder;
    private Thread audioThread;
    private volatile boolean recording;

    private LocationManager lm;
    private LocationListener ll;

    private BroadcastReceiver batteryRx;
    private final List<Integer> batterySamples = new ArrayList<>();
    private final List<String> batteryNotes = new ArrayList<>();

    private float[] gravity = new float[3];
    private float azimuth = 0, pitch = 0, roll = 0;
    private int stepBase = -1;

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
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        tip(d == null ? "" : Tools.desc(this, d));
        big = new TextView(this);
        big.setTextSize(30);
        big.setTextColor(getResources().getColor(R.color.text));
        big.setTypeface(Typeface.DEFAULT_BOLD);
        big.setPadding(0, dp(6), 0, dp(2));
        content.addView(big);
        sub = new TextView(this);
        sub.setTextSize(13);
        sub.setTextColor(getResources().getColor(R.color.text_secondary));
        sub.setPadding(0, 0, 0, dp(8));
        content.addView(sub);

        if ("39".equals(tool)) buildSensors();
        else if ("40".equals(tool)) buildSound();
        else if ("41".equals(tool)) buildRuler();
        else if ("42".equals(tool)) buildLevel();
        else if ("43".equals(tool)) buildGps();
        else if ("44".equals(tool)) buildCompass();
        else if ("45".equals(tool)) buildSteps();
        else buildBattery();
    }

    private void tip(String s) {
        s = T.of(s);
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text_secondary));
        t.setPadding(0, 0, 0, dp(8));
        content.addView(t);
    }

    private void addCanvas(int heightDp) {
        canvasView = new GView();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp));
        lp.topMargin = dp(8);
        content.addView(canvasView, lp);
    }

    // ---------- 39 ----------
    private void buildSensors() {
        big.setText("—");
        sub.setText(T.of("逐个开启各传感器并显示实时值"));
        sensorList = new LinearLayout(this);
        sensorList.setOrientation(LinearLayout.VERTICAL);
        content.addView(sensorList);
        List<Sensor> list = sm.getSensorList(Sensor.TYPE_ALL);
        for (Sensor s : list) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            TextView n = new TextView(this);
            n.setText(s.getName());
            n.setTextSize(13);
            n.setTextColor(getResources().getColor(R.color.text));
            TextView v = new TextView(this);
            v.setText(T.of("等待数据 ·") + " " + s.getVendor());
            v.setTextSize(12);
            v.setTextColor(getResources().getColor(R.color.text_secondary));
            row.addView(n);
            row.addView(v);
            sensorList.addView(row, lp);
            sensorRows.put(s.getType(), v);
            sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
        }
        if (list.isEmpty()) big.setText(T.of("本机没有传感器"));
        else big.setText(list.size() + " " + T.of("个"));
    }

    // ---------- 40 分贝 ----------
    private void buildSound() {
        big.setText("— dB");
        sub.setText(T.of("麦克风实时声压级（近似值，未做专业校准）"));
        addCanvas(120);
        canvasView.mode = 1;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 40);
        } else {
            startAudio();
        }
    }

    private void startAudio() {
        int rate = 16000;
        int min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        int buf = Math.max(min, 4096);
        try {
            recorder = new AudioRecord(MediaRecorder.AudioSource.MIC, rate,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, buf);
            recorder.startRecording();
            recording = true;
            final short[] data = new short[2048];
            audioThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    while (recording) {
                        int n = recorder.read(data, 0, data.length);
                        if (n <= 0) continue;
                        double sum = 0;
                        for (int i = 0; i < n; i++) sum += data[i] * (double) data[i];
                        double rms = Math.sqrt(sum / n);
                        final double dbf = Math.max(0, 20 * Math.log10(Math.max(rms, 1) / 32768.0) + 100);
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                big.setText(String.format(Locale.CHINA, "%.0f dB", dbf));
                                sub.setText(dbf < 40 ? T.of("很安静") : dbf < 60 ? T.of("正常交谈") : dbf < 80 ? T.of("偏吵") : T.of("很吵，注意护耳"));
                                canvasView.level = (float) Math.min(1, dbf / 100.0);
                                canvasView.invalidate();
                            }
                        });
                    }
                }
            });
            audioThread.start();
        } catch (Exception e) {
            big.setText(T.of("无法录音"));
            sub.setText(e.getMessage());
        }
    }

    // ---------- 41 尺子 ----------
    private void buildRuler() {
        big.setText(T.of("触摸屏幕量角"));
        sub.setText(T.of("横向刻度为真实厘米（按屏幕 xdpi 换算，误差约 ±2mm）"));
        addCanvas(400);
        canvasView.mode = 2;
    }

    // ---------- 42 水平仪 ----------
    private void buildLevel() {
        big.setText("0.0°");
        sub.setText(T.of("把手机平放，气泡居中即水平"));
        addCanvas(320);
        canvasView.mode = 3;
        sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI);
    }

    // ---------- 43 GPS ----------
    private void buildGps() {
        big.setText(T.of("等待定位"));
        sub.setText(T.of("室外更快。数据只在本机显示，不上传。"));
        lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 43);
            return;
        }
        startGps();
    }

    private void startGps() {
        ll = new LocationListener() {
            @Override
            public void onLocationChanged(Location loc) {
                big.setText(String.format(Locale.CHINA, "%.6f, %.6f", loc.getLatitude(), loc.getLongitude()));
                sub.setText(T.of("海拔") + " " + (loc.hasAltitude() ? String.format(Locale.CHINA, "%.0f m", loc.getAltitude()) : "—")
                        + " " + T.of("· 精度 ±") + String.format(Locale.CHINA, "%.0f m", loc.getAccuracy())
                        + T.of("速度") + " " + String.format(Locale.CHINA, "%.1f km/h", loc.getSpeed() * 3.6)
                        + " " + T.of("· 时间") + " " + new java.text.SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new java.util.Date(loc.getTime())));
                if (canvasView != null) {
                    canvasView.lat = loc.getLatitude();
                    canvasView.lon = loc.getLongitude();
                    canvasView.invalidate();
                }
            }

            @Override
            public void onStatusChanged(String p, int s, Bundle b) {
            }

            @Override
            public void onProviderEnabled(String p) {
            }

            @Override
            public void onProviderDisabled(String p) {
            }
        };
        try {
            Location last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last == null) last = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (last != null) ll.onLocationChanged(last);
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 1, ll);
            lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000, 1, ll);
        } catch (Exception e) {
            sub.setText(T.of("定位不可用：") + e.getMessage());
        }
        addCanvas(140);
        canvasView.mode = 4;
    }

    // ---------- 44 指南针 ----------
    private void buildCompass() {
        big.setText("—");
        sub.setText(T.of("方位角：0° 正北，90° 正东。远离磁铁和手机壳磁扣。"));
        addCanvas(360);
        canvasView.mode = 5;
        sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR), SensorManager.SENSOR_DELAY_UI);
    }

    // ---------- 45 计步 ----------
    private void buildSteps() {
        big.setText("—");
        sub.setText(T.of("读取系统计步器（开机以来累计）。需要「身体活动」权限。"));
        if (Build.VERSION.SDK_INT >= 29
                && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, 45);
        }
        Sensor s = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (s == null) {
            big.setText(T.of("不支持"));
            sub.setText(T.of("这台设备没有计步传感器"));
            return;
        }
        sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
        TextView reset = new TextView(this);
        reset.setText(T.of("今天清零（只清显示，不动系统数据）"));
        reset.setTextSize(13);
        reset.setTextColor(getResources().getColor(R.color.primary));
        reset.setPadding(0, dp(10), 0, 0);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stepBase = -1;
                U.toast(SensorToolActivity.this, T.of("已重新计数"));
            }
        });
        content.addView(reset);
    }

    // ---------- 46 电池 ----------
    private void buildBattery() {
        big.setText("—%");
        sub.setText(T.of("记录电量与温度的采样曲线，每 5 秒一个点"));
        addCanvas(240);
        canvasView.mode = 6;
        batteryRx = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent it) {
                int level = it.getIntExtra("level", 0);
                int scale = it.getIntExtra("scale", 100);
                int temp = it.getIntExtra("temperature", 0);
                int volt = it.getIntExtra("voltage", 0);
                int pct = (int) (level * 100.0 / (scale == 0 ? 100 : scale));
                big.setText(pct + "%");
                sub.setText(T.of("温度") + " " + (temp / 10.0) + T.of("℃ · 电压") + " " + (volt / 1000.0) + " V"
                        + " · " + (it.getIntExtra("plugged", 0) != 0 ? T.of("充电中") : T.of("未充电")));
                if (batterySamples.isEmpty() || batterySamples.get(batterySamples.size() - 1) != pct) {
                    batterySamples.add(pct);
                }
                canvasView.samples = batterySamples;
                canvasView.invalidate();
            }
        };
        registerReceiver(batteryRx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    // ---------- sensor callbacks ----------
    @Override
    public void onSensorChanged(SensorEvent e) {
        if ("39".equals(tool)) {
            TextView tv = sensorRows.get(e.sensor.getType());
            if (tv != null) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < Math.min(3, e.values.length); i++) {
                    sb.append(String.format(Locale.CHINA, "%.4f", e.values[i])).append(i < 2 ? "  " : "");
                }
                tv.setText(sb.toString());
            }
            return;
        }
        if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            gravity[0] = e.values[0];
            gravity[1] = e.values[1];
            gravity[2] = e.values[2];
            float tiltX = (float) Math.toDegrees(Math.atan2(gravity[0], Math.sqrt(gravity[1] * gravity[1] + gravity[2] * gravity[2])));
            float tiltY = (float) Math.toDegrees(Math.atan2(gravity[1], Math.sqrt(gravity[0] * gravity[0] + gravity[2] * gravity[2])));
            if ("42".equals(tool)) {
                float max = Math.max(Math.abs(tiltX), Math.abs(tiltY));
                big.setText(String.format(Locale.CHINA, "%.1f°", max));
                sub.setText(Math.abs(tiltX) < 0.8 && Math.abs(tiltY) < 0.8 ? T.of("✅ 已经水平") : T.of("调整手机角度，让气泡进圈"));
                canvasView.bx = tiltX;
                canvasView.by = tiltY;
                canvasView.invalidate();
            }
        }
        if (e.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] r = new float[9];
            float[] o = new float[3];
            SensorManager.getRotationMatrixFromVector(r, e.values);
            SensorManager.getOrientation(r, o);
            azimuth = (float) (((Math.toDegrees(o[0]) + 360) % 360));
            if ("44".equals(tool)) {
                String[] dirs = {T.of("北"), T.of("东北"), T.of("东"), T.of("东南"), T.of("南"), T.of("西南"), T.of("西"), T.of("西北")};
                int di = (int) Math.round(azimuth / 45) % 8;
                big.setText(String.format(Locale.CHINA, "%.0f° %s", azimuth, dirs[di]));
                canvasView.angle = azimuth;
                canvasView.invalidate();
            }
        }
        if (e.sensor.getType() == Sensor.TYPE_STEP_COUNTER && "45".equals(tool)) {
            int total = (int) e.values[0];
            if (stepBase < 0) stepBase = total;
            int today = total - stepBase;
            big.setText(String.valueOf(today));
            sub.setText(T.of("系统累计") + " " + total + " " + T.of("步 · 本次会话基准") + " " + stepBase);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
        if (!ok) {
            big.setText(T.of("未授权"));
            sub.setText(T.of("这个工具需要相应权限，可在系统设置里开启"));
            return;
        }
        if (code == 40) startAudio();
        else if (code == 43) startGps();
        else if (code == 45) buildSteps();
    }

    @Override
    protected void onPause() {
        super.onPause();
        sm.unregisterListener(this);
        stopAudio();
        stopGps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if ("42".equals(tool)) sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI);
        if ("44".equals(tool)) sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR), SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAudio();
        stopGps();
        if (batteryRx != null) unregisterReceiver(batteryRx);
    }

    private void stopAudio() {
        recording = false;
        if (recorder != null) {
            try {
                recorder.stop();
                recorder.release();
            } catch (Exception ignored) {
            }
            recorder = null;
        }
    }

    private void stopGps() {
        if (lm != null && ll != null) {
            try {
                lm.removeUpdates(ll);
            } catch (Exception ignored) {
            }
        }
    }

    /** 简易绘图：1 声波条 2 尺子+量角器 3 水平仪 4 GPS 5 指南针 6 电池曲线 */
    class GView extends View {
        int mode = 0;
        float level = 0, bx = 0, by = 0, angle = 0;
        double lat = 0, lon = 0;
        List<Integer> samples;
        float touchAngle = -1;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);

        GView() {
            super(SensorToolActivity.this);
            setBackgroundResource(R.drawable.card);
            t.setColor(getResources().getColor(R.color.text_secondary));
            t.setTextSize(dp(12));
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            p.setColor(getResources().getColor(R.color.primary));
            if (mode == 1) {
                p.setColor(getResources().getColor(R.color.primary_light));
                cv.drawRect(0, 0, w, h, p);
                p.setColor(Color.parseColor(level > 0.8 ? "#B23A3A" : "#14367C"));
                cv.drawRect(0, 0, w * level, h, p);
                t.setColor(getResources().getColor(R.color.text));
                t.setTextSize(dp(22));
                cv.drawText(String.format(Locale.CHINA, "%.0f", level * 100) + "%", dp(16), h / 2 + dp(8), t);
            } else if (mode == 2) {
                float xdpi = getResources().getDisplayMetrics().xdpi;
                float pxPerCm = xdpi / 2.54f;
                int maxCm = (int) (w / pxPerCm);
                p.setColor(getResources().getColor(R.color.text));
                p.setStrokeWidth(2);
                for (int cm = 0; cm <= maxCm; cm++) {
                    float x = cm * pxPerCm;
                    cv.drawLine(x, 40, x, cm % 5 == 0 ? 110 : 80, p);
                    for (int mm = 1; mm < 10; mm++) {
                        float xx = x + mm * pxPerCm / 10;
                        if (xx > w) break;
                        cv.drawLine(xx, 40, xx, mm == 5 ? 70 : 55, p);
                    }
                    if (cm % 1 == 0) cv.drawText(String.valueOf(cm), x + 2, 130, t);
                    if (cm == 0) cv.drawText("cm", x + 2, 148, t);
                }
                // 量角器
                float cx = w / 2, cy = h - 20, r = Math.min(w / 2 - 16, h - 190);
                p.setColor(getResources().getColor(R.color.primary));
                p.setStrokeWidth(3);
                cv.drawArc(cx - r, cy - r, cx + r, cy + r, 180, 180, false, p);
                for (int d = 0; d <= 180; d += 10) {
                    double rad = Math.toRadians(180 - d);
                    float x1 = cx + (float) (r * Math.cos(rad)), y1 = cy - (float) (r * Math.sin(rad));
                    float x2 = cx + (float) ((r - (d % 30 == 0 ? 22 : 12)) * Math.cos(rad));
                    float y2 = cy - (float) ((r - (d % 30 == 0 ? 22 : 12)) * Math.sin(rad));
                    cv.drawLine(x1, y1, x2, y2, p);
                    if (d % 30 == 0) cv.drawText(String.valueOf(d), x2 - 8, y2 - 6, t);
                }
                if (touchAngle >= 0) {
                    double rad = Math.toRadians(180 - touchAngle);
                    p.setColor(getResources().getColor(R.color.danger));
                    cv.drawLine(cx, cy, cx + (float) (r * Math.cos(rad)), cy - (float) (r * Math.sin(rad)), p);
                    t.setColor(getResources().getColor(R.color.danger));
                    t.setTextSize(dp(16));
                    cv.drawText(String.format(Locale.CHINA, "%.0f°", touchAngle), cx + 8, cy - 8, t);
                }
            } else if (mode == 3) {
                float cx = w / 2, cy = h / 2, r = Math.min(w, h) / 2 - 20;
                p.setColor(getResources().getColor(R.color.icon_bg));
                cv.drawCircle(cx, cy, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2);
                p.setColor(getResources().getColor(R.color.primary));
                cv.drawCircle(cx, cy, r, p);
                cv.drawCircle(cx, cy, r / 2, p);
                p.setStyle(Paint.Style.FILL);
                float maxA = 12;
                float px = cx + Math.max(-1, Math.min(1, bx / maxA)) * (r - 30);
                float py = cy + Math.max(-1, Math.min(1, by / maxA)) * (r - 30);
                p.setColor(Math.abs(bx) < 0.8 && Math.abs(by) < 0.8 ? 0xFF2E7D32 : 0xFFB23A3A);
                cv.drawCircle(px, py, 22, p);
            } else if (mode == 4) {
                t.setColor(getResources().getColor(R.color.text));
                t.setTextSize(dp(14));
                cv.drawText(String.format(Locale.CHINA, "%.6f, %.6f", lat, lon), dp(12), h / 2, t);
                t.setTextSize(dp(11));
                t.setColor(getResources().getColor(R.color.text_secondary));
                cv.drawText(T.of("点击复制坐标"), dp(12), h / 2 + dp(20), t);
            } else if (mode == 5) {
                float cx = w / 2, cy = h / 2, r = Math.min(w, h) / 2 - 24;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2);
                p.setColor(getResources().getColor(R.color.divider));
                cv.drawCircle(cx, cy, r, p);
                p.setStyle(Paint.Style.FILL);
                for (int d = 0; d < 360; d += 30) {
                    double rad = Math.toRadians(d - 90);
                    float x = cx + (float) (r * Math.cos(rad)), y = cy + (float) (r * Math.sin(rad));
                    p.setColor(d % 90 == 0 ? 0xFF14367C : 0xFF9AA3B2);
                    p.setStrokeWidth(d % 90 == 0 ? 3 : 2);
                    cv.drawLine(cx + (float) ((r - 16) * Math.cos(rad)), cy + (float) ((r - 16) * Math.sin(rad)), x, y, p);
                }
                double rad = Math.toRadians(azimuth - 90);
                float nx = cx + (float) ((r - 36) * Math.cos(rad));
                float ny = cy + (float) ((r - 36) * Math.sin(rad));
                p.setColor(getResources().getColor(R.color.primary));
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(6);
                cv.drawLine(cx, cy, nx, ny, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, 8, p);
                t.setColor(getResources().getColor(R.color.text));
                t.setTextSize(dp(24));
                cv.drawText(String.format(Locale.CHINA, "%.0f°", azimuth), cx - dp(24), cy + dp(10), t);
            } else if (mode == 6 && samples != null && !samples.isEmpty()) {
                p.setColor(getResources().getColor(R.color.primary));
                p.setStrokeWidth(3);
                float step = w / Math.max(1, samples.size() - 1);
                for (int i = 1; i < samples.size(); i++) {
                    float x1 = (i - 1) * step, y1 = h - samples.get(i - 1) * h / 100f;
                    float x2 = i * step, y2 = h - samples.get(i) * h / 100f;
                    cv.drawLine(x1, y1, x2, y2, p);
                }
                for (int lv = 0; lv <= 100; lv += 25) {
                    t.setColor(getResources().getColor(R.color.muted));
                    cv.drawText(lv + "", 2, h - lv * h / 100f - 2, t);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (mode == 2) {
                float cx = getWidth() / 2, cy = getHeight() - 20;
                double deg = Math.toDegrees(Math.atan2(cy - e.getY(), e.getX() - cx));
                deg = Math.max(0, Math.min(180, deg));
                touchAngle = (float) deg;
                invalidate();
                return true;
            }
            if (mode == 4 && e.getAction() == MotionEvent.ACTION_DOWN) {
                U.copy(SensorToolActivity.this, String.format(Locale.CHINA, "%.6f,%.6f", lat, lon));
                return true;
            }
            return super.onTouchEvent(e);
        }
    }
}
