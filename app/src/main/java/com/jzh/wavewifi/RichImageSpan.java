package com.jzh.wavewifi;

import android.graphics.Bitmap;
import android.text.style.ImageSpan;

/** 带文件路径的图片 span，便于保存与恢复 */
public class RichImageSpan extends ImageSpan {

    public final String path;

    public RichImageSpan(Bitmap bitmap, String path) {
        super(bitmap);
        this.path = path;
    }
}
