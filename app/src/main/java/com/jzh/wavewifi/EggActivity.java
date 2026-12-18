package com.jzh.wavewifi;

import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** 彩蛋页：放大的Wave 照片 + 保存图片 */
public class EggActivity extends BaseActivity {

    private static final int REQ_WRITE = 61;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_egg);
        padSystemBars(R.id.root);
        ((TextView) findViewById(R.id.header_title)).setText("🪵");

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        findViewById(R.id.btn_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pressFeedback(v);
                trySave();
            }
        });
    }

    private void trySave() {
        if (Build.VERSION.SDK_INT < 29
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE);
            return;
        }
        save();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_WRITE) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                save();
            } else {
                Toast.makeText(this, R.string.egg_no_permission, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void save() {
        Bitmap bmp = BitmapFactory.decodeResource(getResources(), R.drawable.wood);
        if (bmp == null) {
            Toast.makeText(this, R.string.egg_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        String name = "wave-wood-" + System.currentTimeMillis() + ".jpg";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wave");
                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (uri == null) throw new Exception("insert failed");
                OutputStream os = getContentResolver().openOutputStream(uri);
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, os);
                if (os != null) os.close();
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_PICTURES), "Wave");
                if (!dir.exists() && !dir.mkdirs()) throw new Exception("mkdir failed");
                FileOutputStream fos = new FileOutputStream(new File(dir, name));
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos);
                fos.close();
            }
            Toast.makeText(this, R.string.egg_saved, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.egg_save_failed, Toast.LENGTH_LONG).show();
        }
    }
}
