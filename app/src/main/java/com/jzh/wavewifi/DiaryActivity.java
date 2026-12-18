package com.jzh.wavewifi;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DiaryActivity extends BaseActivity {

    private SharedPreferences prefs;
    private LinearLayout list;
    private ScrollView scroll;
    private TextView count;
    private JSONArray data;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_diary);
        padSystemBars(R.id.root);

        prefs = getSharedPreferences("gunmu", MODE_PRIVATE);
        list = findViewById(R.id.list_diary);
        scroll = findViewById(R.id.scroll_diary);
        count = findViewById(R.id.tv_diary_count);

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        findViewById(R.id.btn_add_diary).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPage(v, new Intent(DiaryActivity.this, DiaryEditActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
        refresh();
    }

    private void load() {
        try {
            data = new JSONArray(prefs.getString("diary", "[]"));
        } catch (Exception e) {
            data = new JSONArray();
        }
    }

    private void save() {
        prefs.edit().putString("diary", data.toString()).apply();
    }

    private String timeText(long t) {
        return U.dateTime(this, t);
    }

    private void refresh() {
        list.removeAllViews();
        count.setText(data.length() == 0 ? "" : getString(R.string.diary_count, data.length()));
        if (data.length() == 0) {
            TextView tv = new TextView(this);
            tv.setText(R.string.diary_empty);
            tv.setTextColor(getResources().getColor(R.color.text_secondary));
            tv.setTextSize(13);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, dp(40), 0, 0);
            list.addView(tv);
            return;
        }
        for (int i = 0; i < data.length(); i++) {
            final int index = i;
            JSONObject o = data.optJSONObject(i);
            if (o == null) continue;
            final String title = o.optString("title", "无标题");
            final String content = o.optString("content", "").replace("\uFFFC", " ");
            final long time = o.optLong("time", 0L);
            final String pin = o.optString("pin", "");

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(10));
            card.setLayoutParams(lp);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setClickable(true);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openEntry(index);
                }
            });

            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView t = new TextView(this);
            t.setText(title);
            t.setTextSize(16);
            t.setTextColor(getResources().getColor(R.color.text));
            t.setTypeface(null, android.graphics.Typeface.BOLD);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            t.setLayoutParams(tlp);
            titleRow.addView(t);

            if (!pin.isEmpty()) {
                ImageView lock = new ImageView(this);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(14), dp(14));
                ilp.setMarginStart(dp(8));
                lock.setLayoutParams(ilp);
                lock.setImageResource(R.drawable.ic_lock);
                titleRow.addView(lock);
            }
            card.addView(titleRow);

            TextView d = new TextView(this);
            d.setText(timeText(time));
            d.setTextSize(11);
            d.setTextColor(getResources().getColor(R.color.text_secondary));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = dp(4);
            d.setLayoutParams(dlp);
            card.addView(d);

            if (!content.trim().isEmpty()) {
                TextView c = new TextView(this);
                c.setText(content);
                c.setTextSize(14);
                c.setTextColor(getResources().getColor(R.color.text_secondary));
                c.setMaxLines(pin.isEmpty() ? 3 : 1);
                c.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                clp.topMargin = dp(8);
                c.setLayoutParams(clp);
                card.addView(c);
            }

            list.addView(card);
        }
    }

    private void openEntry(int index) {
        JSONObject o = data.optJSONObject(index);
        if (o == null) return;
        String pin = o.optString("pin", "");
        if (pin.isEmpty()) {
            openEditor(index);
        } else {
            askPassword(index);
        }
    }

    private void openEditor(int index) {
        Intent i = new Intent(this, DiaryEditActivity.class);
        i.putExtra("index", index);
        openPage(null, i);
    }

    private EditText makeInput(String hint, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setInputType(inputType);
        et.setTextSize(16);
        et.setBackgroundResource(R.drawable.input_bg);
        et.setPadding(dp(14), dp(12), dp(14), dp(12));
        et.setTextColor(getResources().getColor(R.color.text));
        et.setHintTextColor(getResources().getColor(R.color.text_secondary));
        return et;
    }

    private LinearLayout inputBox(EditText et) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(14), dp(20), dp(4));
        box.addView(et, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return box;
    }

    private void askPassword(final int index) {
        final EditText et = makeInput(getString(R.string.pin_hint),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.diary_locked)
                .setView(inputBox(et))
                .setPositiveButton(R.string.unlock, null)
                .setNeutralButton(R.string.forgot, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String code = et.getText().toString().trim();
                JSONObject o = data.optJSONObject(index);
                if (o == null) {
                    dialog.dismiss();
                    return;
                }
                if (code.length() == 4 && code.equals(o.optString("pin", ""))) {
                    dialog.dismiss();
                    openEditor(index);
                } else {
                    et.setText("");
                    Toast.makeText(DiaryActivity.this, R.string.pin_wrong, Toast.LENGTH_SHORT).show();
                }
            }
        });
        dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                showForgot(index);
            }
        });
    }

    private void showForgot(final int index) {
        JSONObject o = data.optJSONObject(index);
        if (o == null) return;
        String q = o.optString("q", "");
        String a = o.optString("a", "");
        if (q.isEmpty() || a.isEmpty()) {
            Toast.makeText(this, R.string.forgot_none, Toast.LENGTH_LONG).show();
            return;
        }
        final EditText et = makeInput(getString(R.string.answer_hint), InputType.TYPE_CLASS_TEXT);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.forgot_title)
                .setMessage(q)
                .setView(inputBox(et))
                .setPositiveButton(R.string.verify, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String ans = et.getText().toString().trim();
                if (ans.isEmpty()) {
                    Toast.makeText(DiaryActivity.this, R.string.answer_empty, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (ans.equalsIgnoreCase(a.trim())) {
                    dialog.dismiss();
                    resetPassword(index);
                } else {
                    Toast.makeText(DiaryActivity.this, R.string.answer_wrong, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void resetPassword(final int index) {
        final EditText et = makeInput(getString(R.string.new_pin_hint),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.reset_title)
                .setMessage(R.string.reset_msg)
                .setView(inputBox(et))
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String code = et.getText().toString().trim();
                if (code.length() != 4 || !TextUtils.isDigitsOnly(code)) {
                    Toast.makeText(DiaryActivity.this, R.string.pin_need_four, Toast.LENGTH_SHORT).show();
                    return;
                }
                JSONObject o = data.optJSONObject(index);
                if (o != null) {
                    try {
                        o.put("pin", code);
                        save();
                    } catch (Exception ignored) {
                    }
                }
                dialog.dismiss();
                Toast.makeText(DiaryActivity.this, R.string.pin_reset, Toast.LENGTH_SHORT).show();
                refresh();
                openEditor(index);
            }
        });
    }
}
