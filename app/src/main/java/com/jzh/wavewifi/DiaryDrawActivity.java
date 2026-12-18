package com.jzh.wavewifi;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;

public class DiaryDrawActivity extends BaseActivity {

    private DrawingView canvas;
    private LinearLayout palette;
    private int selected = 0;
    private final int[] colors = {
            0xFF14367C, 0xFF212121, 0xFFE53935, 0xFF2E7D32, 0xFF8E24AA, 0xFFFFFFFF
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_diary_draw);
        padSystemBars(R.id.root);

        canvas = findViewById(R.id.canvas);
        palette = findViewById(R.id.palette);

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        findViewById(R.id.btn_undo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                canvas.undo();
            }
        });
        findViewById(R.id.btn_clear).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                canvas.clear();
            }
        });
        findViewById(R.id.btn_done).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });

        buildPalette();
    }

    private void buildPalette() {
        palette.removeAllViews();
        for (int i = 0; i < colors.length; i++) {
            final int idx = i;
            View dot = new View(this);
            int size = dp(32);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginEnd(dp(12));
            dot.setLayoutParams(lp);
            dot.setBackground(dotDrawable(colors[i], idx == selected));
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selected = idx;
                    canvas.setColor(colors[idx]);
                    buildPalette();
                }
            });
            palette.addView(dot);
        }
    }

    private GradientDrawable dotDrawable(int color, boolean isSelected) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        if (isSelected) {
            d.setStroke(dp(3), 0xFF14367C);
        } else {
            d.setStroke(dp(1), 0xFFDCE5F7);
        }
        return d;
    }

    private void save() {
        if (canvas.isEmpty()) {
            Toast.makeText(this, R.string.draw_hint, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Bitmap bmp = canvas.toBitmap();
            File f = new File(getFilesDir(), "diary_draw_" + System.currentTimeMillis() + ".png");
            FileOutputStream fos = new FileOutputStream(f);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            Intent i = new Intent();
            i.putExtra("path", f.getAbsolutePath());
            setResult(RESULT_OK, i);
            closePage();
        } catch (Exception e) {
            Toast.makeText(this, R.string.image_fail, Toast.LENGTH_SHORT).show();
        }
    }
}
