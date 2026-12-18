package com.jzh.wavewifi;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

public class TodoActivity extends BaseActivity {

    private SharedPreferences prefs;
    private LinearLayout list;
    private TextView empty;
    private TextView completedBtn;
    private EditText input;
    private Spinner spCategory;
    private JSONArray data;
    private int category = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_todo);
        padSystemBars(R.id.root);

        ((TextView) findViewById(R.id.header_title)).setText(R.string.todo_title);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });

        prefs = getSharedPreferences("gunmu", MODE_PRIVATE);
        list = findViewById(R.id.list_todo);
        empty = findViewById(R.id.tv_todo_empty);
        completedBtn = findViewById(R.id.btn_completed);
        input = findViewById(R.id.input_todo);
        spCategory = findViewById(R.id.sp_category);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories());
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(adapter);
        spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                category = position;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                category = 0;
            }
        });

        Button add = findViewById(R.id.btn_add_todo);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addTodo();
            }
        });
        completedBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPage(v, new Intent(TodoActivity.this, CompletedTodoActivity.class));
            }
        });
    }

    private String[] categories() {
        return new String[]{
                getString(R.string.cat_default),
                getString(R.string.cat_work),
                getString(R.string.cat_life),
                getString(R.string.cat_study),
                getString(R.string.cat_other)
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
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

    private void addTodo() {
        String t = input.getText().toString().trim();
        if (t.length() == 0) {
            Toast.makeText(this, R.string.todo_input_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("t", t);
            o.put("d", false);
            o.put("c", category);
            data.put(o);
            save();
            input.setText("");
            refresh();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        } catch (Exception e) {
            Toast.makeText(this, R.string.todo_add_fail, Toast.LENGTH_SHORT).show();
        }
    }

    private int completedCount() {
        int n = 0;
        for (int i = 0; i < data.length(); i++) {
            JSONObject o = data.optJSONObject(i);
            if (o != null && o.optBoolean("d", false)) n++;
        }
        return n;
    }

    private void refresh() {
        list.removeAllViews();
        int shown = 0;
        for (int i = 0; i < data.length(); i++) {
            final int index = i;
            JSONObject o = data.optJSONObject(i);
            if (o == null || o.optBoolean("d", false)) continue;
            shown++;
            String t = o.optString("t", "");
            int c = o.optInt("c", 0);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(10));
            row.setLayoutParams(lp);
            row.setPadding(dp(10), dp(8), dp(8), dp(8));

            final CheckBox cb = new CheckBox(this);
            row.addView(cb);

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            mlp.setMarginStart(dp(6));
            mid.setLayoutParams(mlp);

            TextView tv = new TextView(this);
            tv.setText(t);
            tv.setTextSize(15);
            tv.setTextColor(getResources().getColor(R.color.text));
            mid.addView(tv);

            TextView chip = new TextView(this);
            chip.setText(categories()[Math.min(c, categories().length - 1)]);
            chip.setTextSize(11);
            chip.setTextColor(getResources().getColor(R.color.primary));
            chip.setBackgroundResource(R.drawable.chip_bg);
            chip.setPadding(dp(8), dp(3), dp(8), dp(3));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = dp(4);
            chip.setLayoutParams(clp);
            mid.addView(chip);

            row.addView(mid);

            cb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    JSONObject o2 = data.optJSONObject(index);
                    if (o2 == null) return;
                    try {
                        o2.put("d", cb.isChecked());
                        save();
                        refresh();
                    } catch (Exception ignored) {
                    }
                }
            });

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

        int done = completedCount();
        if (done > 0) {
            completedBtn.setVisibility(View.VISIBLE);
            completedBtn.setText(getString(R.string.todo_completed, done));
        } else {
            completedBtn.setVisibility(View.GONE);
        }
    }
}
