package com.jzh.wavewifi;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** 简易手绘板：单指涂画、撤销、清空、导出位图 */
public class DrawingView extends View {

    private static class Stroke {
        Path path;
        int color;
        float width;
    }

    private final List<Stroke> strokes = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path current;
    private int color;
    private float strokeWidth;

    public DrawingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        color = context.getResources().getColor(R.color.primary);
        init();
    }

    public DrawingView(Context context) {
        super(context);
        color = context.getResources().getColor(R.color.primary);
        init();
    }

    private void init() {
        strokeWidth = 3.5f * getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setColor(int c) {
        color = c;
    }

    public void undo() {
        if (!strokes.isEmpty()) {
            strokes.remove(strokes.size() - 1);
            invalidate();
        }
    }

    public void clear() {
        strokes.clear();
        invalidate();
    }

    public boolean isEmpty() {
        return strokes.isEmpty();
    }

    public Bitmap toBitmap() {
        int w = getWidth() > 0 ? getWidth() : 1080;
        int h = getHeight() > 0 ? getHeight() : 1200;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Color.WHITE);
        drawStrokes(canvas);
        return bmp;
    }

    private void drawStrokes(Canvas canvas) {
        for (Stroke s : strokes) {
            paint.setColor(s.color);
            paint.setStrokeWidth(s.width);
            canvas.drawPath(s.path, paint);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawStrokes(canvas);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX();
        float y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                current = new Path();
                current.moveTo(x, y);
                Stroke s = new Stroke();
                s.path = current;
                s.color = color;
                s.width = strokeWidth;
                strokes.add(s);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (current != null) {
                    current.lineTo(x, y);
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                current = null;
                return true;
            default:
                return true;
        }
    }
}
