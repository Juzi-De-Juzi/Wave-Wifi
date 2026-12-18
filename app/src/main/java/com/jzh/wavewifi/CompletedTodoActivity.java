package com.jzh.wavewifi;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class CompletedTodoActivity extends BaseActivity {

    private SharedPreferences prefs;
    private LinearLayout list;
    private TextView empty;
    private JSONArray data;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_todo_completed);
        padSystemBars(R.id.root);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.todo_completed_title);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        prefs = getSharedPreferences("gunmu", MODE_PRIVATE);
        list = findViewById(R.id.list_completed);
        empty = findViewById(R.id.tv_completed_empty);
        load();
        refresh();
    }

    private void load() {
        try {
            data = new JSONArray(prefs.getString("todos", "[]"));
        } catch (Exception e) {
            data = new JSONArray();
        }
    }

    private void save() {
        prefs.edit().putString("todos", data.toString()).apply();
    }

    private void refresh() {
        list.removeAllViews();
        int shown = 0;
        for (int i = 0; i < data.length(); i++) {
            final int index = i;
            JSONObject o = data.optJSONObject(i);
            if (o == null || !o.optBoolean("d", false)) continue;
            shown++;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(10));
            row.setLayoutParams(lp);
            row.setPadding(dp(16), dp(14), dp(10), dp(14));

            TextView tv = new TextView(this);
            tv.setText(o.optString("t", ""));
            tv.setTextSize(15);
            tv.setTextColor(getResources().getColor(R.color.text_secondary));
            tv.setPaintFlags(tv.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tv.setLayoutParams(tlp);
            row.addView(tv);

            View del = new View(this);
            del.setBackgroundResource(R.drawable.ic_delete);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(22), dp(22));
            dlp.setMarginStart(dp(8));
            del.setLayoutParams(dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    data.remove(index);
                    save();
                    refresh();
                }
            });
            row.addView(del);

            list.addView(row);
        }
        empty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
    }
}
