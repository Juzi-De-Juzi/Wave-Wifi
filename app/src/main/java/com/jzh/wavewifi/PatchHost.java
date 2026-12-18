package com.jzh.wavewifi;

import android.app.Activity;
import android.graphics.Bitmap;
import android.net.Uri;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 给补丁用的宿主接口：补丁只认这些方法，不直接碰工具页内部。
 * App 改内部实现时只要保持这里的签名，老补丁就不会失效。
 */
public interface PatchHost {

    /** 当前工具页 Activity，需要弹对话框之类才用得上 */
    Activity activity();

    /** 当前工具 id，如 "19" */
    String toolId();

    /** 工具页的内容容器（垂直 LinearLayout），需要自己造复杂界面时可以直接 addView */
    LinearLayout container();

    /** dp 转 px，保持和原生控件一致的间距 */
    int dp(int v);

    /** 追加一个和原生一致的按钮（原生风格卡片按钮），返回这个按钮 */
    TextView addButton(String text, android.view.View.OnClickListener l);

    /** 读取工具页第一个输入框的内容；没有输入框时返回空串 */
    String inputText();

    /** 显示一张预览图（复用原生的大图预览区） */
    void showPreview(Bitmap bmp);

    /** 把文字写进原生结果区 */
    void setResult(String text);

    /** 轻提示 */
    void toast(String msg);

    /** 保存图片到相册，返回保存后的描述（失败返回 null） */
    String saveImage(Bitmap bmp, String prefix);

    /**
     * 打开相册选一张图。选完后回调 onPicked；用户取消则不回调。
     * 补丁不需要关心 requestCode，App 会转发。
     */
    void pickImage(PickCallback cb);

    /** 选图回调 */
    interface PickCallback {
        /** uri 是用户选中的图片；bitmap 可能为 null（超大图或解码失败），此时请提示用户 */
        void onPicked(Uri uri, Bitmap bitmap);
    }
}
