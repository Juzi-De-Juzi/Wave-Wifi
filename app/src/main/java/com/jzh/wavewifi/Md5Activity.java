package com.jzh.wavewifi;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;

public class Md5Activity extends BaseActivity {

    private static final int REQ_PICK = 2001;

    private TextView tvName;
    private TextView tvSize;
    private TextView tvMd5;
    private TextView tvCompare;
    private EditText etExpect;
    private Button btnCopy;

    private String md5 = "";
    private String fileName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_md5);
        padSystemBars(R.id.root);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.md5_title);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        tvName = findViewById(R.id.tv_file_name);
        tvSize = findViewById(R.id.tv_file_size);
        tvMd5 = findViewById(R.id.tv_md5);
        tvCompare = findViewById(R.id.tv_compare);
        etExpect = findViewById(R.id.et_expect);
        btnCopy = findViewById(R.id.btn_copy);

        tvName.setText("-");
        tvSize.setText("-");
        tvMd5.setText("-");
        btnCopy.setEnabled(false);

        findViewById(R.id.btn_pick_file).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    startActivityForResult(i, REQ_PICK);
                } catch (Exception e) {
                    Toast.makeText(Md5Activity.this, R.string.md5_fail, Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnCopy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (md5.isEmpty()) return;
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("MD5", md5));
                    Toast.makeText(Md5Activity.this, R.string.md5_copied, Toast.LENGTH_SHORT).show();
                }
            }
        });

        etExpect.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                compare();
            }
        });
    }

    private String fmt(long bytes) {
        double v = bytes;
        String[] u = {"B", "KB", "MB", "GB"};
        int i = 0;
        while (v >= 1024 && i < u.length - 1) {
            v /= 1024;
            i++;
        }
        return String.format(Locale.US, "%.2f %s", v, u[i]);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        fileName = queryName(uri);
        long size = querySize(uri);
        tvName.setText(fileName);
        tvSize.setText(size > 0 ? fmt(size) : "-");
        md5 = "";
        tvMd5.setText(R.string.md5_computing);
        btnCopy.setEnabled(false);
        compare();

        new Thread(new Runnable() {
            @Override
            public void run() {
                final String h = compute(uri);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (h == null) {
                            tvMd5.setText(R.string.md5_fail);
                            return;
                        }
                        md5 = h;
                        tvMd5.setText(h);
                        btnCopy.setEnabled(true);
                        compare();
                    }
                });
            }
        }).start();
    }

    private String queryName(Uri uri) {
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return uri.getLastPathSegment() == null ? "-" : uri.getLastPathSegment();
    }

    private long querySize(Uri uri) {
        try {
            android.os.ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "r");
            if (pfd != null) {
                long s = pfd.getStatSize();
                pfd.close();
                return s;
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private String compute(Uri uri) {
        InputStream is = null;
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            is = getContentResolver().openInputStream(uri);
            if (is == null) return null;
            byte[] buf = new byte[16384];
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

    private void compare() {
        String expect = etExpect.getText().toString().trim().toLowerCase(Locale.US);
        if (md5.isEmpty() || expect.isEmpty()) {
            tvCompare.setText("");
            return;
        }
        if (expect.equals(md5.toLowerCase(Locale.US))) {
            tvCompare.setText(R.string.md5_match);
            tvCompare.setTextColor(0xFF2E7D32);
        } else {
            tvCompare.setText(R.string.md5_mismatch);
            tvCompare.setTextColor(0xFFC62828);
        }
    }
}
