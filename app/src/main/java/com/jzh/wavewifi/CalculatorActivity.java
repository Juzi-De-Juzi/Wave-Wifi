package com.jzh.wavewifi;

import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CalculatorActivity extends BaseActivity {

    private TextView display;
    private TextView exprView;

    private String current = "0";
    private String exprStr = "";
    private double acc = 0;
    private String op = null;
    private boolean fresh = true;
    private boolean error = false;
    private boolean justEvaluated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calculator);
        padSystemBars(R.id.root);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.calc_title);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        display = findViewById(R.id.display);
        exprView = findViewById(R.id.expr);
        LinearLayout grid = findViewById(R.id.grid);
        for (int i = 0; i < grid.getChildCount(); i++) {
            View rowView = grid.getChildAt(i);
            if (!(rowView instanceof LinearLayout)) continue;
            LinearLayout row = (LinearLayout) rowView;
            for (int j = 0; j < row.getChildCount(); j++) {
                View child = row.getChildAt(j);
                if (child instanceof Button) {
                    Button b = (Button) child;
                    b.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            pressFeedback(v);
                            onKey(((Button) v).getText().toString());
                        }
                    });
                }
            }
        }
        refresh();
    }

    /** 震动 + 缩放 + 系统触感，确保不同机型都能感受到反馈 */
    @Override
    protected void pressFeedback(View v) {
        v.setScaleX(0.94f);
        v.setScaleY(0.94f);
        v.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
        boolean vibrateOn = getSharedPreferences("gunmu", MODE_PRIVATE).getBoolean("vibrate", true);
        if (!vibrateOn) return;
        try {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
        } catch (Exception ignored) {
        }
        try {
            Vibrator vb = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vb != null && vb.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vb.vibrate(VibrationEffect.createOneShot(20, 70));
                } else {
                    vb.vibrate(20);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void onKey(String k) {
        if ("C".equals(k)) {
            reset();
        } else if ("⌫".equals(k)) {
            backspace();
        } else if ("%".equals(k)) {
            percent();
        } else if ("+".equals(k) || "−".equals(k) || "×".equals(k) || "÷".equals(k)) {
            setOp(k);
        } else if ("=".equals(k)) {
            equals();
        } else if (".".equals(k)) {
            dot();
        } else {
            digit(k);
        }
        refresh();
    }

    private void reset() {
        current = "0";
        exprStr = "";
        acc = 0;
        op = null;
        fresh = true;
        error = false;
        justEvaluated = false;
    }

    private void digit(String d) {
        if (justEvaluated) reset();
        if (error) reset();
        if (fresh) {
            current = d;
            fresh = false;
        } else if (current.equals("0")) {
            current = d;
        } else if (current.length() < 14) {
            current = current + d;
        }
    }

    private void dot() {
        if (justEvaluated) reset();
        if (error) reset();
        if (fresh) {
            current = "0.";
            fresh = false;
        } else if (!current.contains(".")) {
            current = current + ".";
        }
    }

    private void backspace() {
        if (justEvaluated || error) {
            reset();
            return;
        }
        if (fresh) return;
        if (current.length() <= 1) {
            current = "0";
            fresh = true;
        } else {
            current = current.substring(0, current.length() - 1);
        }
    }

    private void percent() {
        if (error) return;
        current = fmt(value(current) / 100.0);
        fresh = true;
        justEvaluated = false;
    }

    private void setOp(String k) {
        if (error) {
            reset();
            return;
        }
        if (justEvaluated) {
            exprStr = current + " " + k + " ";
            acc = value(current);
            op = k;
            fresh = true;
            justEvaluated = false;
            return;
        }
        if (fresh && op != null && exprStr.length() >= 2) {
            // 连续按运算符：替换上一个运算符
            exprStr = exprStr.substring(0, exprStr.length() - 2) + k + " ";
            op = k;
            return;
        }
        double cur = value(current);
        if (op != null) {
            double r = calc(acc, cur, op);
            if (bad(r)) {
                setError();
                return;
            }
            acc = r;
            current = fmt(r);
            exprStr = exprStr + fmt(cur) + " " + k + " ";
        } else {
            acc = cur;
            exprStr = fmt(cur) + " " + k + " ";
        }
        op = k;
        fresh = true;
    }

    private void equals() {
        if (error || op == null) {
            fresh = true;
            return;
        }
        double cur = value(current);
        double r = calc(acc, cur, op);
        exprStr = exprStr + fmt(cur) + " =";
        op = null;
        acc = 0;
        if (bad(r)) {
            setError();
            return;
        }
        current = fmt(r);
        fresh = true;
        justEvaluated = true;
    }

    private double calc(double a, double b, String o) {
        if ("+".equals(o)) return a + b;
        if ("−".equals(o)) return a - b;
        if ("×".equals(o)) return a * b;
        if (b == 0d) return Double.NaN;
        return a / b;
    }

    private boolean bad(double v) {
        return Double.isNaN(v) || Double.isInfinite(v);
    }

    private void setError() {
        current = getString(R.string.calc_error);
        exprStr = getString(R.string.calc_error);
        error = true;
        fresh = true;
        op = null;
        acc = 0;
        justEvaluated = false;
    }

    private double value(String s) {
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0d;
        }
    }

    private String fmt(double v) {
        if (bad(v)) return getString(R.string.calc_error);
        if (Math.abs(v) >= 1e12) return String.format(java.util.Locale.US, "%.6e", v);
        try {
            BigDecimal bd = BigDecimal.valueOf(v).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros();
            String s = bd.toPlainString();
            if (s.length() > 16) s = String.format(java.util.Locale.US, "%.10g", v);
            return s;
        } catch (Exception e) {
            return String.valueOf(v);
        }
    }

    private void refresh() {
        if (display != null) display.setText(current);
        if (exprView != null) exprView.setText(exprStr);
    }
}
