package com.jzh.wavewifi;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class LedgerActivity extends BaseActivity {

    private SharedPreferences prefs;
    private JSONArray data;
    private LinearLayout list;
    private TextView empty;
    private TextView balance;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ledger);
        padSystemBars(R.id.root);

        prefs = getSharedPreferences("gunmu", MODE_PRIVATE);
        list = findViewById(R.id.list_ledger);
        empty = findViewById(R.id.tv_ledger_empty);
        balance = findViewById(R.id.tv_balance);

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePage();
            }
        });
        findViewById(R.id.btn_add_record).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddDialog();
            }
        });

        load();
        refresh();
    }

    private void load() {
        try {
            data = new JSONArray(prefs.getString("ledger", "[]"));
        } catch (Exception e) {
            data = new JSONArray();
        }
    }

    private void save() {
        prefs.edit().putString("ledger", data.toString()).apply();
    }

    private String[] cats() {
        return new String[]{
                getString(R.string.cat_food), getString(R.string.cat_shop),
                getString(R.string.cat_traffic), getString(R.string.cat_home),
                getString(R.string.cat_fun), getString(R.string.cat_other),
                getString(R.string.cat_salary)
        };
    }

    private double total() {
        double sum = 0;
        for (int i = 0; i < data.length(); i++) {
            JSONObject o = data.optJSONObject(i);
            if (o == null) continue;
            double a = o.optDouble("a", 0);
            sum += o.optInt("t", 0) == 1 ? a : -a;
        }
        return sum;
    }

    private String money(double v) {
        return String.format(Locale.CHINA, "%.2f", v);
    }

    private void refresh() {
        list.removeAllViews();
        balance.setText(money(total()));
        int n = data.length();
        empty.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
        
        for (int i = 0; i < n; i++) {
            final int index = i;
            JSONObject o = data.optJSONObject(i);
            if (o == null) continue;
            int type = o.optInt("t", 0);
            double amount = o.optDouble("a", 0);
            int c = o.optInt("c", 0);
            String note = o.optString("n", "");
            long ts = o.optLong("ts", 0L);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(10));
            row.setLayoutParams(lp);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            row.setClickable(true);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            left.setLayoutParams(llp);

            TextView cat = new TextView(this);
            cat.setText(cats()[Math.min(c, cats().length - 1)]);
            cat.setTextSize(15);
            cat.setTextColor(getResources().getColor(R.color.text));
            cat.setTypeface(null, Typeface.BOLD);
            left.addView(cat);

            TextView sub = new TextView(this);
            String detail = U.shortDate(this, ts);
            if (!note.isEmpty()) detail = detail + "  " + note;
            sub.setText(detail);
            sub.setTextSize(11);
            sub.setTextColor(getResources().getColor(R.color.text_secondary));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(4);
            sub.setLayoutParams(slp);
            left.addView(sub);
            row.addView(left);

            TextView amt = new TextView(this);
            amt.setText((type == 1 ? "+" : "-") + money(amount));
            amt.setTextSize(16);
            amt.setTypeface(null, Typeface.BOLD);
            amt.setTextColor(type == 1 ? 0xFF2E7D32 : 0xFFC62828);
            row.addView(amt);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    new AlertDialog.Builder(LedgerActivity.this)
                            .setMessage(R.string.ledger_delete_msg)
                            .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    data.remove(index);
                                    save();
                                    refresh();
                                }
                            })
                            .setNegativeButton(R.string.cancel, null)
                            .show();
                }
            });
            list.addView(row);
        }
    }

    private void showAddDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(4));

        final EditText amount = new EditText(this);
        amount.setHint(R.string.ledger_amount);
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setTextSize(16);
        amount.setBackgroundResource(R.drawable.input_bg);
        amount.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.addView(amount);

        final Spinner type = new Spinner(this);
        ArrayAdapter<String> ta = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{getString(R.string.ledger_type_expense), getString(R.string.ledger_type_income)});
        ta.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        type.setAdapter(ta);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        tlp.topMargin = dp(8);
        type.setLayoutParams(tlp);
        type.setBackgroundResource(R.drawable.input_bg);
        box.addView(type);

        final Spinner cat = new Spinner(this);
        ArrayAdapter<String> ca = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, cats());
        ca.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        cat.setAdapter(ca);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        clp.topMargin = dp(8);
        cat.setLayoutParams(clp);
        cat.setBackgroundResource(R.drawable.input_bg);
        box.addView(cat);

        final EditText note = new EditText(this);
        note.setHint(R.string.ledger_note);
        note.setTextSize(15);
        note.setBackgroundResource(R.drawable.input_bg);
        note.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(8);
        note.setLayoutParams(nlp);
        box.addView(note);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.ledger_new)
                .setView(box)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                double a;
                try {
                    a = Double.parseDouble(amount.getText().toString().trim());
                } catch (Exception e) {
                    Toast.makeText(LedgerActivity.this, R.string.ledger_amount_invalid, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (a <= 0) {
                    Toast.makeText(LedgerActivity.this, R.string.ledger_amount_invalid, Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    JSONObject o = new JSONObject();
                    o.put("t", type.getSelectedItemPosition() == 1 ? 1 : 0);
                    o.put("a", a);
                    o.put("c", cat.getSelectedItemPosition());
                    o.put("n", note.getText().toString().trim());
                    o.put("ts", System.currentTimeMillis());
                    data.put(o);
                    save();
                    refresh();
                } catch (Exception ignored) {
                }
                dialog.dismiss();
            }
        });
    }
}
