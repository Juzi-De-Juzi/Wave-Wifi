package com.jzh.wavewifi;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class DiaryEditActivity extends BaseActivity {

    private static final int REQ_IMAGE = 101;
    private static final int REQ_DRAW = 102;

    private SharedPreferences prefs;
    private JSONArray data;
    private int index = -1;

    private EditText etTitle;
    private EditText etContent;
    private EditText etPin;
    private EditText etAnswer;
    private CheckBox cbPin;
    private LinearLayout pinFields;
    private Spinner spQuestion;
    private String[] questions;
    private String selectedQuestion;

    private String startTitle = "";
    private String startContent = "";
    private String startPin = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_diary_edit);
        padSystemBars(R.id.root);

        prefs = getSharedPreferences("gunmu", MODE_PRIVATE);
        index = getIntent().getIntExtra("index", -1);

        etTitle = findViewById(R.id.et_title);
        etContent = findViewById(R.id.et_content);
        etPin = findViewById(R.id.et_pin);
        etAnswer = findViewById(R.id.et_answer);
        cbPin = findViewById(R.id.cb_pin);
        pinFields = findViewById(R.id.pin_fields);
        spQuestion = findViewById(R.id.sp_question);

        questions = new String[]{
                getString(R.string.q1), getString(R.string.q2),
                getString(R.string.q3), getString(R.string.q4)
        };
        selectedQuestion = questions[0];
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, questions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spQuestion.setAdapter(adapter);
        spQuestion.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedQuestion = questions[position];
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedQuestion = questions[0];
            }
        });

        cbPin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pinFields.setVisibility(cbPin.isChecked() ? View.VISIBLE : View.GONE);
            }
        });

        ((TextView) findViewById(R.id.tv_edit_title)).setText(R.string.edit_title);
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmExit();
            }
        });
        findViewById(R.id.btn_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        findViewById(R.id.btn_bold).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleBold();
            }
        });
        findViewById(R.id.btn_font).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showFontDialog();
            }
        });
        findViewById(R.id.btn_image).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        });
        findViewById(R.id.btn_draw).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPageForResult(v, new Intent(DiaryEditActivity.this, DiaryDrawActivity.class), REQ_DRAW);
            }
        });

        if (index >= 0) {
            loadEntry();
        } else {
            cbPin.setChecked(true);
            pinFields.setVisibility(View.VISIBLE);
            etTitle.requestFocus();
        }
    }

    private void loadEntry() {
        try {
            data = new JSONArray(prefs.getString("diary", "[]"));
            JSONObject o = data.optJSONObject(index);
            if (o == null) return;
            etTitle.setText(o.optString("title", ""));
            String content = o.optString("content", "");
            JSONObject rich = o.optJSONObject("rich");
            applyRich(content, rich);
            String pin = o.optString("pin", "");
            if (pin.isEmpty()) {
                cbPin.setChecked(false);
                pinFields.setVisibility(View.GONE);
            } else {
                cbPin.setChecked(true);
                pinFields.setVisibility(View.VISIBLE);
                etPin.setText(pin);
                String q = o.optString("q", "");
                for (int i = 0; i < questions.length; i++) {
                    if (questions[i].equals(q)) {
                        spQuestion.setSelection(i);
                        break;
                    }
                }
                etAnswer.setText(o.optString("a", ""));
            }
            startTitle = etTitle.getText().toString();
            startContent = etContent.getText().toString();
            startPin = etPin.getText().toString();
        } catch (Exception ignored) {
        }
    }

    private void applyRich(String content, JSONObject rich) {
        SpannableStringBuilder sb = new SpannableStringBuilder(content);
        JSONArray spans = rich == null ? null : rich.optJSONArray("spans");
        if (spans == null) {
            etContent.setText(sb);
            return;
        }
        int len = sb.length();
        for (int i = 0; i < spans.length(); i++) {
            JSONObject j = spans.optJSONObject(i);
            if (j == null) continue;
            int s = j.optInt("s", -1);
            int e = j.optInt("e", -1);
            if (s < 0 || e > len || e <= s) continue;
            String t = j.optString("t", "");
            if ("b".equals(t)) {
                sb.setSpan(new StyleSpan(Typeface.BOLD), s, e, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if ("f".equals(t)) {
                String family = j.optString("v", "");
                if (!family.isEmpty()) {
                    sb.setSpan(new TypefaceSpan(family), s, e, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            } else if ("i".equals(t)) {
                String path = j.optString("p", "");
                Bitmap bmp = loadBitmap(path, 1000);
                if (bmp != null) {
                    sb.setSpan(new RichImageSpan(bmp, path), s, e, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
        }
        etContent.setText(sb);
    }

    private Bitmap loadBitmap(String path, int maxWidth) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0) return null;
            int sample = 1;
            while (bounds.outWidth / sample > maxWidth * 2) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeFile(path, opts);
            if (bmp == null) return null;
            if (bmp.getWidth() > maxWidth) {
                int h = (int) (bmp.getHeight() * (maxWidth / (float) bmp.getWidth()));
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, maxWidth, Math.max(h, 1), true);
                if (scaled != bmp) bmp.recycle();
                return scaled;
            }
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    private void toggleBold() {
        Spannable sp = etContent.getText();
        int s = etContent.getSelectionStart();
        int e = etContent.getSelectionEnd();
        if (s > e) {
            int tmp = s;
            s = e;
            e = tmp;
        }
        if (s == e) {
            s = 0;
            e = sp.length();
        }
        if (e <= s) return;
        StyleSpan[] bold = sp.getSpans(s, e, StyleSpan.class);
        boolean has = false;
        for (StyleSpan st : bold) {
            if ((st.getStyle() & Typeface.BOLD) != 0) has = true;
        }
        if (has) {
            for (StyleSpan st : bold) {
                if ((st.getStyle() & Typeface.BOLD) != 0) sp.removeSpan(st);
            }
        } else {
            sp.setSpan(new StyleSpan(Typeface.BOLD), s, e, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        etContent.setText(sp);
    }

    private void showFontDialog() {
        final String[] families = {"sans-serif", "serif", "monospace"};
        final String[] labels = {
                getString(R.string.font_default),
                getString(R.string.font_serif),
                getString(R.string.font_mono)
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.font)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        applyFont(families[which]);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void applyFont(String family) {
        Spannable sp = etContent.getText();
        int s = etContent.getSelectionStart();
        int e = etContent.getSelectionEnd();
        if (s > e) {
            int tmp = s;
            s = e;
            e = tmp;
        }
        if (s == e) {
            s = 0;
            e = sp.length();
        }
        if (e <= s) return;
        for (TypefaceSpan old : sp.getSpans(s, e, TypefaceSpan.class)) {
            sp.removeSpan(old);
        }
        sp.setSpan(new TypefaceSpan(family), s, e, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        etContent.setText(sp);
    }

    private void pickImage() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(i, getString(R.string.image)), REQ_IMAGE);
        } catch (Exception e) {
            Toast.makeText(this, R.string.no_image_app, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;
        if (requestCode == REQ_IMAGE && data != null && data.getData() != null) {
            String path = copyImage(data.getData());
            if (path == null) {
                Toast.makeText(this, R.string.image_fail, Toast.LENGTH_SHORT).show();
                return;
            }
            insertImage(path);
        } else if (requestCode == REQ_DRAW && data != null) {
            String path = data.getStringExtra("path");
            if (path != null) insertImage(path);
        }
    }

    private String copyImage(Uri uri) {
        InputStream is = null;
        try {
            is = getContentResolver().openInputStream(uri);
            if (is == null) return null;
            Bitmap bmp = BitmapFactory.decodeStream(is);
            if (bmp == null) return null;
            int max = 1000;
            if (bmp.getWidth() > max) {
                int h = (int) (bmp.getHeight() * (max / (float) bmp.getWidth()));
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, max, Math.max(h, 1), true);
                if (scaled != bmp) bmp.recycle();
                bmp = scaled;
            }
            File f = new File(getFilesDir(), "diary_img_" + System.currentTimeMillis() + ".png");
            FileOutputStream fos = new FileOutputStream(f);
            bmp.compress(Bitmap.CompressFormat.PNG, 90, fos);
            fos.close();
            return f.getAbsolutePath();
        } catch (Exception e) {
            return null;
        } finally {
            try {
                if (is != null) is.close();
            } catch (Exception ignored) {
            }
        }
    }

    private void insertImage(String path) {
        Bitmap bmp = loadBitmap(path, 1000);
        if (bmp == null) {
            Toast.makeText(this, R.string.image_fail, Toast.LENGTH_SHORT).show();
            return;
        }
        int maxW = etContent.getWidth() - dp(40);
        if (maxW > 0 && bmp.getWidth() > maxW) {
            int h = (int) (bmp.getHeight() * (maxW / (float) bmp.getWidth()));
            Bitmap scaled = Bitmap.createScaledBitmap(bmp, maxW, Math.max(h, 1), true);
            if (scaled != bmp) bmp.recycle();
            bmp = scaled;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(etContent.getText());
        int at = Math.max(etContent.getSelectionStart(), 0);
        if (at > sb.length()) at = sb.length();
        sb.insert(at, "\uFFFC");
        sb.setSpan(new RichImageSpan(bmp, path), at, at + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        etContent.setText(sb);
        etContent.setSelection(at + 1);
    }

    private JSONObject buildRich() {
        try {
            CharSequence cs = etContent.getText();
            if (!(cs instanceof Spannable)) return null;
            Spannable sp = (Spannable) cs;
            JSONArray arr = new JSONArray();
            Object[] all = sp.getSpans(0, cs.length(), Object.class);
            for (Object o : all) {
                int s = sp.getSpanStart(o);
                int e = sp.getSpanEnd(o);
                if (s < 0 || e <= s) continue;
                JSONObject j = new JSONObject();
                if (o instanceof StyleSpan) {
                    int style = ((StyleSpan) o).getStyle();
                    if ((style & Typeface.BOLD) == 0) continue;
                    j.put("t", "b");
                } else if (o instanceof TypefaceSpan) {
                    String family = ((TypefaceSpan) o).getFamily();
                    if (family == null || family.isEmpty()) continue;
                    j.put("t", "f");
                    j.put("v", family);
                } else if (o instanceof RichImageSpan) {
                    String p = ((RichImageSpan) o).path;
                    if (p == null) continue;
                    j.put("t", "i");
                    j.put("p", p);
                } else {
                    continue;
                }
                j.put("s", s);
                j.put("e", e);
                arr.put(j);
            }
            JSONObject rich = new JSONObject();
            rich.put("spans", arr);
            return rich;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean changed() {
        if (!etTitle.getText().toString().equals(startTitle)) return true;
        if (!etContent.getText().toString().equals(startContent)) return true;
        return !etPin.getText().toString().equals(startPin);
    }

    private void confirmExit() {
        if (!changed()) {
            closePage();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.discard_msg)
                .setPositiveButton(R.string.discard, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        closePage();
                    }
                })
                .setNegativeButton(R.string.keep_writing, null)
                .show();
    }

    @Override
    public void onBackPressed() {
        confirmExit();
    }

    private void save() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString();
        if (title.isEmpty() && content.trim().isEmpty()) {
            Toast.makeText(this, R.string.save_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        String pin = "";
        String question = "";
        String answer = "";
        if (cbPin.isChecked()) {
            pin = etPin.getText().toString().trim();
            answer = etAnswer.getText().toString().trim();
            if (pin.length() != 4 || !TextUtils.isDigitsOnly(pin)) {
                Toast.makeText(this, R.string.save_pin_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            if (answer.isEmpty()) {
                Toast.makeText(this, R.string.save_answer_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            question = selectedQuestion;
        }
        if (title.isEmpty()) title = "无标题";

        try {
            data = new JSONArray(prefs.getString("diary", "[]"));
            JSONObject o;
            if (index >= 0) {
                o = data.optJSONObject(index);
                if (o == null) o = new JSONObject();
            } else {
                o = new JSONObject();
                o.put("time", System.currentTimeMillis());
            }
            o.put("title", title);
            o.put("content", content);
            o.put("pin", pin);
            o.put("q", question);
            o.put("a", answer);
            JSONObject rich = buildRich();
            if (rich != null) {
                o.put("rich", rich);
            } else {
                o.remove("rich");
            }
            if (index < 0) data.put(o);
            prefs.edit().putString("diary", data.toString()).apply();
            Toast.makeText(this, pin.isEmpty() ? R.string.save_ok : R.string.save_ok_pin, Toast.LENGTH_SHORT).show();
            closePage();
        } catch (Exception e) {
            Toast.makeText(this, R.string.save_fail, Toast.LENGTH_SHORT).show();
        }
    }
}
