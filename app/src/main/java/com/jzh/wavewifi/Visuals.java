package com.jzh.wavewifi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** 图像化结果：圆环 / 量表 / 色板 / 电阻实物 / 强度条 / 睡眠时间轴 */
final class Visuals {

    private Visuals() {
    }

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static int alpha(int color, float f) {
        int a = (int) (255 * f);
        return (color & 0x00FFFFFF) | (a << 24);
    }

    static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return 0xFF000000
                | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8)
                | (int) (ab + (bb - ab) * t);
    }

    /** TOTP：验证码在环心，秒数在码下，弧长 = 剩余时间 */
    static class TotpRing extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String code;
        private final int left;
        private final String suffix;

        TotpRing(Context c, String code, int left, String suffix) {
            super(c);
            this.code = code == null ? "" : code;
            this.left = left;
            this.suffix = suffix == null ? "" : suffix;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 260);
            setMeasuredDimension(w, dp(getContext(), 230));
        }

        @Override
        protected void onDraw(Canvas cv) {
            Context c = getContext();
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            float r = Math.min(w * 0.35f, h * 0.42f);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(dp(c, 7));
            p.setColor(alpha(Palette.divider(c), 0.9f));
            cv.drawCircle(cx, cy, r, p);

            float sweep = 360f * Math.max(0f, Math.min(1f, left / 30f));
            p.setColor(Palette.primary(c));
            cv.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), -90, sweep, false, p);

            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            p.setColor(Palette.text(c));
            p.setTextSize(dp(c, 31));
            String shown = code.length() == 6 ? code.substring(0, 3) + " " + code.substring(3) : code;
            cv.drawText(shown, cx, cy + dp(c, 8), p);

            p.setTypeface(Typeface.DEFAULT);
            p.setTextSize(dp(c, 12.5f));
            p.setColor(Palette.sub(c));
            cv.drawText(left + " " + suffix, cx, cy + dp(c, 29), p);
        }
    }

    /** BMI：分区色带 + 指针 */
    static class BmiGauge extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final double bmi;
        private final String cat;

        BmiGauge(Context c, double bmi, String cat) {
            super(c);
            this.bmi = bmi;
            this.cat = cat == null ? "" : cat;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 260);
            setMeasuredDimension(w, dp(getContext(), 96));
        }

        @Override
        protected void onDraw(Canvas cv) {
            Context c = getContext();
            int w = getWidth(), h = getHeight();
            float pad = dp(c, 6);
            float top = dp(c, 18);
            float barH = dp(c, 12);
            float left = pad, right = w - pad;
            float min = 15f, max = 34f;

            int[] bands = {0xFF5B8DEF, 0xFF2E9E5B, 0xFFE7B84B, 0xFFD8624A};
            float[] cuts = {15f, 18.5f, 24f, 28f, 34f};
            for (int i = 0; i < 4; i++) {
                float x0 = left + (right - left) * (cuts[i] - min) / (max - min);
                float x1 = left + (right - left) * (cuts[i + 1] - min) / (max - min);
                p.setColor(alpha(bands[i], 0.85f));
                p.setStyle(Paint.Style.FILL);
                RectF rf = new RectF(x0, top, x1, top + barH);
                cv.drawRoundRect(rf, barH / 2, barH / 2, p);
            }

            float pos = (float) Math.max(min, Math.min(max, bmi));
            float x = left + (right - left) * (pos - min) / (max - min);

            Path tri = new Path();
            tri.moveTo(x, top + barH + dp(c, 8));
            tri.lineTo(x - dp(c, 5), top + barH + dp(c, 1));
            tri.lineTo(x + dp(c, 5), top + barH + dp(c, 1));
            tri.close();
            p.setColor(Palette.text(c));
            cv.drawPath(tri, p);

            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            p.setTextSize(dp(c, 19));
            p.setColor(Palette.text(c));
            String val = String.format(java.util.Locale.CHINA, "%.1f", bmi);
            cv.drawText(val, x, top - dp(c, 4), p);

            p.setTypeface(Typeface.DEFAULT);
            p.setTextSize(dp(c, 11));
            p.setColor(Palette.sub(c));
            cv.drawText(cat, x, top + barH + dp(c, 21), p);

            p.setTextSize(dp(c, 9.5f));
            p.setColor(alpha(Palette.sub(c), 0.85f));
            String[] marks = {"18.5", "24", "28"};
            for (int i = 0; i < 3; i++) {
                float mx = left + (right - left) * (cuts[i + 1] - min) / (max - min);
                cv.drawText(marks[i], mx, h - dp(c, 2), p);
            }
        }
    }

    /** 颜色：大色块 + HEX */
    static class ColorBoard extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String hex;
        private final int color;

        ColorBoard(Context c, String hex) {
            super(c);
            this.hex = hex == null ? "#FFFFFF" : hex;
            int v = 0xFFFFFFFF;
            try {
                v = (int) Long.parseLong(this.hex.replace("#", "").trim(), 16) | 0xFF000000;
            } catch (Exception ignored) {
            }
            this.color = v;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 260);
            setMeasuredDimension(w, dp(getContext(), 120));
        }

        @Override
        protected void onDraw(Canvas cv) {
            Context c = getContext();
            int w = getWidth(), h = getHeight();
            RectF box = new RectF(dp(c, 2), dp(c, 4), w - dp(c, 2), h - dp(c, 4));
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            cv.drawRoundRect(box, dp(c, 16), dp(c, 16), p);

            // 亮度决定字色，保证可读
            double lum = 0.2126 * ((color >> 16) & 0xFF) + 0.7152 * ((color >> 8) & 0xFF) + 0.0722 * (color & 0xFF);
            p.setColor(lum > 150 ? 0xDD111111 : 0xEEFFFFFF);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            p.setTextSize(dp(c, 18));
            cv.drawText(hex.toUpperCase(), w / 2f, h / 2f + dp(c, 6), p);
        }
    }

    /** 电阻：本体 + 引脚 + 四道色环 */
    static class ResistorGraphic extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] rings;
        private final String value;

        ResistorGraphic(Context c, int[] rings, String value) {
            super(c);
            this.rings = rings;
            this.value = value == null ? "" : value;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 260);
            setMeasuredDimension(w, dp(getContext(), 118));
        }

        @Override
        protected void onDraw(Canvas cv) {
            Context c = getContext();
            int w = getWidth(), h = getHeight();
            float cy = dp(c, 44);
            float bodyW = w * 0.62f;
            float bodyH = dp(c, 42);
            float bx = (w - bodyW) / 2f;

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(c, 3));
            p.setColor(alpha(Palette.sub(c), 0.8f));
            cv.drawLine(dp(c, 2), cy, bx, cy, p);
            cv.drawLine(bx + bodyW, cy, w - dp(c, 2), cy, p);

            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFD9C6A5);
            RectF body = new RectF(bx, cy - bodyH / 2f, bx + bodyW, cy + bodyH / 2f);
            cv.drawRoundRect(body, dp(c, 12), dp(c, 12), p);

            float[] pos = {0.18f, 0.34f, 0.60f, 0.80f};
            for (int i = 0; i < 4; i++) {
                float rx = bx + bodyW * pos[i];
                float rw = dp(c, i == 3 ? 7 : 9);
                p.setColor(rings != null && i < rings.length ? rings[i] : 0xFF333333);
                RectF rf = new RectF(rx - rw / 2, cy - bodyH / 2f, rx + rw / 2, cy + bodyH / 2f);
                cv.drawRect(rf, p);
            }

            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            p.setTextSize(dp(c, 19));
            p.setColor(Palette.text(c));
            cv.drawText(value, w / 2f, h - dp(c, 8), p);
        }
    }

    /** 密码：大号密码 + 5 段强度条 */
    static class PasswordBoard extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String pw;
        private final int strength;

        PasswordBoard(Context c, String pw, int strength) {
            super(c);
            this.pw = pw == null ? "" : pw;
            this.strength = strength;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 260);
            setMeasuredDimension(w, dp(getContext(), 112));
        }

        @Override
        protected void onDraw(Canvas cv) {
            Context c = getContext();
            int w = getWidth(), h = getHeight();

            // 密码：先按 22sp 排，超宽就缩字号
            String text = pw.isEmpty() ? "—" : pw;
            p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            p.setTextAlign(Paint.Align.CENTER);
            float size = 22;
            p.setTextSize(dp(c, size));
            float maxW = w - dp(c, 8);
            while (p.measureText(text) > maxW && size > 10) {
                size -= 1;
                p.setTextSize(dp(c, size));
            }
            p.setColor(Palette.text(c));
            cv.drawText(text, w / 2f, dp(c, 34), p);

            int[] cols = {0xFFD8624A, 0xFFE7B84B, 0xFFE7B84B, 0xFF57C785, 0xFF2E9E5B};
            float barW = (w - dp(c, 8) * 4) / 5f;
            for (int i = 0; i < 5; i++) {
                float left = (barW + dp(c, 8)) * i;
                RectF rf = new RectF(left, dp(c, 56), left + barW, dp(c, 56) + dp(c, 7));
                p.setColor(i < strength ? cols[Math.max(0, Math.min(4, strength - 1))] : alpha(Palette.divider(c), 0.9f));
                cv.drawRoundRect(rf, dp(c, 4), dp(c, 4), p);
            }

            String label = strength <= 1 ? "1/5" : strength + "/5";
            p.setTextSize(dp(c, 12));
            p.setTypeface(Typeface.DEFAULT);
            p.setColor(Palette.sub(c));
            cv.drawText(label, w / 2f, h - dp(c, 6), p);
        }
    }

    /** 睡眠：每个周期一根胶囊，长度 = 周期数 */
    static class SleepTimeline extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] minutes;
        private final String[] labels;

        SleepTimeline(Context c, int[] minutes, String[] labels) {
            super(c);
            this.minutes = minutes == null ? new int[0] : minutes;
            this.labels = labels == null ? new String[0] : labels;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 260);
            int rows = Math.max(1, minutes.length);
            setMeasuredDimension(w, rows * dp(getContext(), 30) + dp(getContext(), 6));
        }

        @Override
        protected void onDraw(Canvas cv) {
            Context c = getContext();
            int w = getWidth();
            float labelW = dp(c, 46);
            float right = w - dp(c, 4);
            for (int i = 0; i < minutes.length; i++) {
                float top = dp(c, 4) + i * dp(c, 30);
                float frac = 1f - i * 0.17f;

                p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
                p.setTextSize(dp(c, 13));
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(Palette.text(c));
                String hm = String.format(java.util.Locale.CHINA, "%02d:%02d", minutes[i] / 60, minutes[i] % 60);
                cv.drawText(hm, dp(c, 2), top + dp(c, 17), p);

                float barLeft = labelW;
                float barRight = barLeft + (right - barLeft) * frac;
                p.setColor(alpha(Palette.primary(c), 0.16f));
                RectF track = new RectF(barLeft, top + dp(c, 6), right, top + dp(c, 22));
                cv.drawRoundRect(track, dp(c, 8), dp(c, 8), p);

                p.setColor(alpha(Palette.primary(c), 0.85f - i * 0.15f));
                RectF bar = new RectF(barLeft, top + dp(c, 6), barRight, top + dp(c, 22));
                cv.drawRoundRect(bar, dp(c, 8), dp(c, 8), p);

                p.setTypeface(Typeface.DEFAULT);
                p.setTextSize(dp(c, 10));
                p.setTextAlign(Paint.Align.RIGHT);
                p.setColor(Palette.sub(c));
                String lab = i < labels.length ? labels[i] : "";
                cv.drawText(lab, right - dp(c, 6), top + dp(c, 17), p);
            }
        }
    }
}
