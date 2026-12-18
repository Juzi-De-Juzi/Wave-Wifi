package com.jzh.wavewifi;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TimeZone;

/** 2.1 工具算子第一部分：数值 / 文本 / 编码 */
public class Engines {

    public static String run(Context c, Tool2.D d, String[] v, Uri uri) {
        try {
            return exec(c, d, v, uri);
        } catch (Throwable e) {
            return "⚠ " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    private static String g(String[] v, int i, String def) {
        return (v != null && v.length > i && v[i] != null) ? v[i] : def;
    }

    private static String exec(Context c, Tool2.D d, String[] v, Uri uri) throws Exception {
        String op = d.op;

        // ---------------- 数值 ----------------
        if ("sci".equals(op)) {
            return "= " + Calc.eval(g(v, 0, "0"));
        }
        if ("bignum".equals(op)) {
            return Calc.bigEval(g(v, 0, "0"));
        }
        if ("base".equals(op)) {
            int from = (int) num(g(v, 1, "10"), 10), to = (int) num(g(v, 2, "10"), 10);
            String s = g(v, 0, "").trim().replace(" ", "");
            double val = parseRadix(s, from);
            return "10 进制：" + fmt(val) + "\n" + to + " 进制：" + toRadix(val, to);
        }
        if ("fraction".equals(op)) {
            return Calc.fraction(g(v, 0, "1/2"));
        }
        if ("percent".equals(op)) {
            double a = num(g(v, 0, "0"), 0), p = num(g(v, 1, "0"), 0);
            return "占比 " + fmt(p) + "%：" + fmt(a * p / 100)
                    + "\n加 " + fmt(p) + "%：" + fmt(a * (1 + p / 100))
                    + "\n减 " + fmt(p) + "%：" + fmt(a * (1 - p / 100))
                    + "\n是原来的：" + fmt(a == 0 ? 0 : p * 100 / a) + "%";
        }
        if ("unit".equals(op)) {
            return Units.convert(g(v, 0, "长度"), num(g(v, 1, "0"), 0), g(v, 2, "米"));
        }
        if ("currency".equals(op)) {
            double a = num(g(v, 0, "0"), 0), r = num(g(v, 1, "0"), 0);
            return fmt(a) + " × " + fmt(r) + " = " + fmt(a * r) + "\n反向：" + fmt(a) + " ÷ " + fmt(r)
                    + " = " + fmt(r == 0 ? 0 : a / r);
        }
        if ("fuel".equals(op)) {
            double km = num(g(v, 0, "0"), 0), l = num(g(v, 1, "0"), 0);
            double per = l / (km == 0 ? 1 : km) * 100;
            return "百公里油耗 " + String.format(Locale.US, "%.2f", per) + " L\n每公里 " + String.format(Locale.US, "%.3f", l / (km == 0 ? 1 : km)) + " L";
        }
        if ("loan".equals(op)) {
            double p = num(g(v, 0, "0"), 0), y = num(g(v, 1, "0"), 0), rate = num(g(v, 2, "0"), 0) / 100 / 12;
            int n = (int) (y * 12);
            if (n <= 0) return "年限要大于 0";
            double m = rate == 0 ? p / n : p * rate * Math.pow(1 + rate, n) / (Math.pow(1 + rate, n) - 1);
            double first = p / n + p * rate;
            double last = p / n + (p / n) * rate;
            return "等额本息\n月供 " + fmt2(m) + "  总利息 " + fmt2(m * n - p)
                    + "\n\n等额本金\n首月 " + fmt2(first) + "  末月 " + fmt2(last)
                    + "\n总利息 " + fmt2(n * p * rate / 2);
        }
        if ("compound".equals(op)) {
            double p0 = num(g(v, 0, "0"), 0), add = num(g(v, 1, "0"), 0), y = num(g(v, 2, "0"), 0), r = num(g(v, 3, "0"), 0) / 100 / 12;
            double total = p0;
            for (int i = 0; i < (int) (y * 12); i++) total = total * (1 + r) + add;
            return "期满本息 " + fmt2(total) + "\n投入 " + fmt2(p0 + add * y * 12)
                    + "\n收益 " + fmt2(total - p0 - add * y * 12);
        }
        if ("tip".equals(op)) {
            double a = num(g(v, 0, "0"), 0), people = Math.max(1, num(g(v, 1, "1"), 1)), tip = num(g(v, 2, "0"), 0);
            double total = a * (1 + tip / 100);
            return "合计 " + fmt2(total) + "\n每人 " + fmt2(total / people) + "\n小费 " + fmt2(total - a);
        }
        if ("discount".equals(op)) {
            double p = num(g(v, 0, "0"), 0), off = num(g(v, 1, "0"), 0), coupon = num(g(v, 2, "0"), 0);
            double s1 = p * (1 - off / 100);
            double s2 = Math.max(0, s1 - coupon);
            return "原价 " + fmt2(p) + "\n打折后 " + fmt2(s1) + "\n再用券 " + fmt2(s2)
                    + "\n共省 " + fmt2(p - s2) + "（" + fmt2(p == 0 ? 0 : (p - s2) / p * 100) + "%）";
        }
        if ("geometry".equals(op)) {
            double a = num(g(v, 0, "0"), 0), b = num(g(v, 1, "0"), 0), cc = num(g(v, 2, "0"), 0);
            StringBuilder sb = new StringBuilder();
            sb.append("圆 面积 ").append(fmt2(Math.PI * a * a)).append("  周长 ").append(fmt2(2 * Math.PI * a));
            sb.append("\n球 体积 ").append(fmt2(4.0 / 3 * Math.PI * a * a * a)).append("  表面积 ").append(fmt2(4 * Math.PI * a * a));
            if (a > 0 && b > 0 && cc > 0) {
                double s = (a + b + cc) / 2;
                double area = Math.sqrt(Math.max(0, s * (s - a) * (s - b) * (s - cc)));
                sb.append("\n三角形 面积 ").append(fmt2(area));
                sb.append("\n  A 角 ").append(fmt2(Math.toDegrees(Math.acos(clamp((b * b + cc * cc - a * a) / (2 * b * cc)))))).append("°");
                sb.append("\n  B 角 ").append(fmt2(Math.toDegrees(Math.acos(clamp((a * a + cc * cc - b * b) / (2 * a * cc)))))).append("°");
            }
            return sb.toString();
        }
        if ("matrix".equals(op)) {
            double[][] A = mat(g(v, 0, "")), B = mat(g(v, 1, ""));
            StringBuilder sb = new StringBuilder();
            if (A != null) sb.append("A 行列式 ").append(fmt2(det(A))).append("\n");
            if (B != null) sb.append("B 行列式 ").append(fmt2(det(B))).append("\n");
            if (A != null && B != null && A[0].length == B.length) {
                double[][] M = mul(A, B);
                sb.append("A×B =\n").append(matStr(M));
            }
            return sb.toString();
        }
        if ("stats".equals(op)) {
            double[] xs = parseNums(g(v, 0, ""));
            if (xs.length == 0) return "没有有效数字";
            Arrays.sort(xs);
            double sum = 0;
            for (double x : xs) sum += x;
            double mean = sum / xs.length;
            double var = 0;
            for (double x : xs) var += (x - mean) * (x - mean);
            var /= xs.length;
            return "个数 " + xs.length + "\n总和 " + fmt2(sum) + "\n均值 " + fmt2(mean)
                    + "\n中位数 " + fmt2(median(xs)) + "\n最小 " + fmt2(xs[0]) + "  最大 " + fmt2(xs[xs.length - 1])
                    + "\n方差 " + fmt2(var) + "  标准差 " + fmt2(Math.sqrt(var));
        }

        // ---------------- 文本 ----------------
        if ("wc".equals(op)) {
            String s = g(v, 0, "");
            int cn = 0, word = 0, line = s.isEmpty() ? 0 : 1;
            boolean inWord = false;
            for (char ch : s.toCharArray()) {
                if (ch == '\n') line++;
                if (ch >= 0x4E00 && ch <= 0x9FFF) cn++;
                boolean w = Character.isLetterOrDigit(ch);
                if (w && !inWord) word++;
                inWord = w;
            }
            int sec = Math.max(1, (cn + word) / 5);
            return "字符 " + s.length() + "\n汉字 " + cn + "\n英文单词 " + word + "\n行数 " + line
                    + "\n不含空格 " + s.replaceAll("\\s", "").length()
                    + "\n朗读约 " + sec + " 秒";
        }
        if ("case".equals(op)) {
            String s = g(v, 0, ""), how = g(v, 1, "upper").toLowerCase(Locale.US);
            return Text2.caseOf(s, how);
        }
        if ("dedupe".equals(op)) {
            String[] ls = g(v, 0, "").split("\n", -1);
            Set<String> seen = new HashSet<>();
            StringBuilder sb = new StringBuilder();
            int dup = 0;
            for (String l : ls) {
                if (seen.add(l)) sb.append(l).append("\n");
                else dup++;
            }
            return sb.toString().trim() + "\n\n去掉重复 " + dup + " 行";
        }
        if ("lineops".equals(op)) {
            return Text2.lineOps(g(v, 0, ""), g(v, 1, "sort"));
        }
        if ("regex".equals(op)) {
            return Text2.regex(g(v, 0, ""), g(v, 1, ""));
        }
        if ("diff".equals(op)) {
            return Text2.diff(g(v, 0, ""));
        }
        if ("fullwidth".equals(op)) {
            return Text2.fullHalf(g(v, 0, ""));
        }
        if ("zhconv".equals(op)) {
            String s = g(v, 0, "");
            try {
                return android.icu.text.Transliterator.getInstance("Simplified-Traditional").transliterate(s);
            } catch (Throwable e) {
                return "系统未内置繁简转换表";
            }
        }
        if ("pinyin".equals(op)) {
            String s = g(v, 0, "");
            try {
                String py = android.icu.text.Transliterator.getInstance("Han-Latin").transliterate(s);
                return py.replace(" ", "-");
            } catch (Throwable e) {
                return "系统未内置拼音表";
            }
        }
        if ("swear".equals(op)) {
            return Text2.swear(g(v, 0, ""));
        }
        if ("markdown".equals(op)) {
            return Text2.markdown(g(v, 0, ""));
        }
        if ("tabletxt".equals(op)) {
            return Text2.tableText(g(v, 0, ""));
        }
        if ("lorem".equals(op)) {
            return Text2.lorem((int) num(g(v, 0, "1"), 1), g(v, 1, "para"));
        }
        if ("encnote".equals(op)) {
            return Crypt.noteEnc(g(v, 0, ""), g(v, 1, ""));
        }
        if ("typo".equals(op)) {
            return Text2.typo(g(v, 0, ""));
        }

        // ---------------- 编码 ----------------
        if ("basefam".equals(op)) {
            String s = g(v, 0, ""), t = g(v, 1, "64");
            return Codec.base(s, t);
        }
        if ("urlcode".equals(op)) {
            String s = g(v, 0, ""), t = g(v, 1, "enc");
            if ("dec".equalsIgnoreCase(t) || "decode".equalsIgnoreCase(t)) return URLDecoder.decode(s, "UTF-8");
            return URLEncoder.encode(s, "UTF-8");
        }
        if ("htmlent".equals(op)) {
            String s = g(v, 0, ""), t = g(v, 1, "enc");
            if (t.startsWith("dec")) return android.text.Html.fromHtml(s).toString();
            return android.text.TextUtils.htmlEncode(s);
        }
        if ("hexstr".equals(op)) {
            String s = g(v, 0, ""), t = g(v, 1, "dec");
            if (t.startsWith("dec")) return new String(Codec.unhex(s), "UTF-8");
            return Codec.hex(s.getBytes("UTF-8"));
        }
        if ("jwt".equals(op)) {
            return Codec.jwt(g(v, 0, ""));
        }
        if ("timestamp".equals(op)) {
            return Codec.ts(g(v, 0, ""));
        }
        if ("uuid".equals(op)) {
            int n = (int) Math.min(100, Math.max(1, num(g(v, 0, "5"), 5)));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) sb.append(java.util.UUID.randomUUID().toString()).append("\n");
            return sb.toString().trim();
        }
        if ("pwd".equals(op)) {
            return Codec.password((int) num(g(v, 0, "16"), 16), num(g(v, 1, "1"), 1) == 1);
        }
        if ("hash".equals(op)) {
            return Codec.hash(g(v, 1, "md5"), g(v, 0, "").getBytes("UTF-8"));
        }
        if ("filehash".equals(op)) {
            if (uri == null) return "先选择文件";
            byte[] data = U.readAll(c, uri);
            long size = data == null ? 0 : data.length;
            return "大小 " + U.size(size) + "\nMD5 " + Codec.hash("md5", data)
                    + "\nSHA1 " + Codec.hash("sha1", data)
                    + "\nSHA256 " + Codec.hash("sha256", data);
        }
        if ("aes".equals(op)) {
            return Crypt.aes(g(v, 0, ""), g(v, 1, ""), g(v, 2, "enc"));
        }
        if ("morse".equals(op)) {
            return Codec.morse(g(v, 0, ""), g(v, 1, "enc").startsWith("dec"));
        }
        if ("charset".equals(op)) {
            return Codec.charsetFix(g(v, 0, ""));
        }

        // ---------------- 交给第二部分 ----------------
        return Engines2.run(c, d, v, uri);
    }

    // ---------------- 公共数学 ----------------
    public static double num(String s, double def) {
        try {
            return Double.parseDouble(s.trim().replace("%", "").replace(",", ""));
        } catch (Exception e) {
            return def;
        }
    }

    public static String fmt(double d) {
        if (Math.abs(d - Math.rint(d)) < 1e-9) return String.valueOf((long) Math.rint(d));
        return String.format(Locale.US, "%.6f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    public static String fmt2(double d) {
        if (Math.abs(d) >= 1e9) return String.format(Locale.US, "%.3e", d);
        return String.format(Locale.US, "%,.2f", d);
    }

    private static double clamp(double v) {
        return Math.max(-1, Math.min(1, v));
    }

    static double parseRadix(String s, int radix) {
        try {
            return Long.parseLong(s, radix);
        } catch (Exception e) {
            return num(s, 0);
        }
    }

    static String toRadix(double val, int radix) {
        long n = (long) val;
        if (radix == 10) return String.valueOf(n);
        return Long.toString(n, radix).toUpperCase(Locale.US);
    }

    public static double[] parseNums(String s) {
        if (s == null) return new double[0];
        String[] parts = s.trim().split("[,\\s;，、]+");
        List<Double> out = new ArrayList<>();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            try {
                out.add(Double.parseDouble(p));
            } catch (Exception ignored) {
            }
        }
        double[] r = new double[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    static double median(double[] xs) {
        if (xs.length == 0) return 0;
        int m = xs.length / 2;
        return xs.length % 2 == 1 ? xs[m] : (xs[m - 1] + xs[m]) / 2;
    }

    static double[][] mat(String s) {
        try {
            String[] rows = s.trim().split(";");
            double[][] m = new double[rows.length][];
            for (int i = 0; i < rows.length; i++) {
                String[] cells = rows[i].split(",");
                m[i] = new double[cells.length];
                for (int j = 0; j < cells.length; j++) m[i][j] = Double.parseDouble(cells[j].trim());
            }
            return m;
        } catch (Exception e) {
            return null;
        }
    }

    static String matStr(double[][] m) {
        StringBuilder sb = new StringBuilder();
        for (double[] row : m) {
            for (int j = 0; j < row.length; j++) {
                if (j > 0) sb.append("  ");
                sb.append(fmt(row[j]));
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    static double det(double[][] m) {
        int n = m.length;
        if (n != m[0].length) return 0;
        double[][] a = new double[n][n];
        for (int i = 0; i < n; i++) a[i] = m[i].clone();
        double d = 1;
        for (int i = 0; i < n; i++) {
            int p = i;
            for (int r = i; r < n; r++) if (Math.abs(a[r][i]) > Math.abs(a[p][i])) p = r;
            if (Math.abs(a[p][i]) < 1e-12) return 0;
            if (p != i) {
                double[] t = a[p];
                a[p] = a[i];
                a[i] = t;
                d = -d;
            }
            d *= a[i][i];
            for (int r = i + 1; r < n; r++) {
                double f = a[r][i] / a[i][i];
                for (int c = i; c < n; c++) a[r][c] -= f * a[i][c];
            }
        }
        return d;
    }

    static double[][] mul(double[][] a, double[][] b) {
        double[][] r = new double[a.length][b[0].length];
        for (int i = 0; i < a.length; i++)
            for (int j = 0; j < b[0].length; j++)
                for (int k = 0; k < b.length; k++) r[i][j] += a[i][k] * b[k][j];
        return r;
    }
}