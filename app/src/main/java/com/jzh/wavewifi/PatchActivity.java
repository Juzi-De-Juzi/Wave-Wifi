package com.jzh.wavewifi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 补丁包更新页：选择本地 .wpt 补丁包 → 展示校验结果 → 应用 / 移除。
 * 全程离线，不申请网络权限，也不下载任何文件。
 */
public class PatchActivity extends BaseActivity {

    private static final int REQ_PICK = 0x5711;

    private TextView tvState;
    private TextView tvDetail;
    private View itemRemove;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patch);
        padSystemBars(R.id.root);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.patch_title);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        tvState = findViewById(R.id.tv_patch_state);
        tvDetail = findViewById(R.id.tv_patch_detail);
        itemRemove = findViewById(R.id.item_remove);

        ((TextView) findViewById(R.id.tv_patch_intro)).setText(R.string.patch_intro);
        ((TextView) findViewById(R.id.tv_patch_tip)).setText(R.string.patch_tip);

        findViewById(R.id.item_apply).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickPatch();
            }
        });
        itemRemove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmRemove();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        PatchManager.Info i = PatchManager.current();
        if (i == null) {
            tvState.setText(R.string.patch_none);
            tvDetail.setText(R.string.patch_none_detail);
            itemRemove.setVisibility(View.GONE);
            return;
        }
        tvState.setText(getString(R.string.patch_active, i.version));
        StringBuilder sb = new StringBuilder();
        if (!i.name.isEmpty()) sb.append(i.name).append('\n');
        sb.append(getString(R.string.patch_id)).append(i.id).append('\n');
        sb.append(getString(R.string.patch_files)).append(i.fileCount);
        if (i.stringCount > 0) sb.append(getString(R.string.patch_strings, i.stringCount));
        // 逻辑补丁（dex）状态：装了什么、加载失败原因
        String ds = PatchManager.dexStatus();
        if (ds.isEmpty()) {
            sb.append('\n').append(getString(R.string.patch_dex)).append(getString(R.string.patch_dex_none));
        } else if (ds.contains("失败") || ds.contains("缺少") || ds.contains("没有声明") || ds.contains("没有实现")) {
            sb.append('\n').append(getString(R.string.patch_dex)).append(getString(R.string.patch_dex_fail)).append(ds);
        } else {
            sb.append('\n').append(getString(R.string.patch_dex)).append(ds);
            for (ToolPatch p : PatchManager.patches()) {
                try {
                    sb.append("\n\u00b7 ").append(p.id()).append(" v").append(p.version())
                      .append(" ").append(p.describe());
                } catch (Throwable ignored) {
                }
            }
        }
        String when = PatchManager.installedAtText(i);
        if (!when.isEmpty()) sb.append('\n').append(getString(R.string.patch_time)).append(when);
        if (!i.notes.isEmpty()) sb.append('\n').append(i.notes);
        tvDetail.setText(sb.toString());
        itemRemove.setVisibility(View.VISIBLE);
    }

    private void pickPatch() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("*/*");
        try {
            startActivityForResult(it, REQ_PICK);
        } catch (Exception e) {
            Toast.makeText(this, R.string.patch_no_picker, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK || resultCode != Activity.RESULT_OK || data == null) return;
        final Uri uri = data.getData();
        if (uri == null) return;

        final PatchManager.Report rep = PatchManager.inspect(this, uri);
        if (!rep.ok) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.patch_invalid)
                    .setMessage(rep.msg)
                    .setPositiveButton(R.string.ok, null)
                    .show();
            return;
        }

        final PatchManager.Info i = rep.info;
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.patch_file)).append(fileName(uri)).append('\n');
        sb.append(getString(R.string.patch_name)).append(i.name.isEmpty() ? i.id : i.name).append('\n');
        sb.append(getString(R.string.patch_ver)).append(i.version).append('\n');
        sb.append(getString(R.string.patch_files)).append(i.fileCount);
        if (i.stringCount > 0) sb.append(getString(R.string.patch_strings, i.stringCount));
        sb.append('\n').append(getString(R.string.patch_sign)).append(i.signatureBy);
        if (!i.notes.isEmpty()) sb.append('\n').append(i.notes);
        if (!rep.warn.isEmpty()) sb.append("\n\n").append(rep.warn);
        if (PatchManager.hasPatch()) {
            sb.append("\n\n").append(getString(R.string.patch_replace_warn));
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.patch_confirm_title)
                .setMessage(sb.toString())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.patch_apply, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        doApply(uri);
                    }
                })
                .show();
    }

    private void doApply(final Uri uri) {
        final PatchManager.Report rep = PatchManager.apply(this, uri);
        if (!rep.ok) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.patch_failed)
                    .setMessage(rep.msg)
                    .setPositiveButton(R.string.ok, null)
                    .show();
            return;
        }
        refresh();
        new AlertDialog.Builder(this)
                .setTitle(R.string.patch_done)
                .setMessage(R.string.patch_done_msg)
                .setNegativeButton(R.string.close, null)
                .setPositiveButton(R.string.patch_restart, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        restartApp();
                    }
                })
                .show();
    }

    private void confirmRemove() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.patch_remove)
                .setMessage(R.string.patch_remove_msg)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String err = PatchManager.remove(PatchActivity.this);
                        if (err != null) {
                            Toast.makeText(PatchActivity.this, err, Toast.LENGTH_LONG).show();
                            return;
                        }
                        refresh();
                        Toast.makeText(PatchActivity.this, R.string.patch_removed, Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private String fileName(Uri uri) {
        String name = null;
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = c.getString(idx);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        if (name == null) name = uri.getLastPathSegment();
        return name == null ? "patch" + PatchManager.EXT : name;
    }

    private void restartApp() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finishAffinity();
    }
}
