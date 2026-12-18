package com.jzh.wavewifi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** 1.8.0 新增工具的纯计算引擎：输入 -> 文本结果，不碰文件与网络。 */
public class Extra {

    public static String run(String id, int act, ToolActivity a) throws Exception {
        if ("51".equals(id)) return fullHalf(a.in(0), act == 1);
        if ("52".equals(id)) return md2html(a.in(0));
        if ("53".equals(id)) return html2text(a.in(0));
        if ("54".equals(id)) return act == 0 ? csv2json(a.in(0), a.ci(0) == 0) : json2csv(a.in(0));
        if ("55".equals(id)) return act == 0 ? xml2json(a.in(0)) : json2xml(a.in(0));
        if ("56".equals(id)) return act == 0 ? srt2vtt(a.in(0)) : vtt2srt(a.in(0));
        if ("57".equals(id)) return cleanup(a.in(0));
        if ("58".equals(id)) return stats(a.in(0));
        if ("59".equals(id)) return rename(a.in(0), a.ci(0));
        if ("60".equals(id)) return lines(a.in(0), act);
        if ("61".equals(id)) return diff(a.in(0), a.in(1));
        if ("62".equals(id)) return align(a.in(0));
        if ("63".equals(id)) return workday(a.in(0), (int) Math.round(num(a.in(1))));
        if ("64".equals(id)) return mortgage(num(a.in(0)), num(a.in(1)), num(a.in(2)), a.ci(0));
        if ("65".equals(id)) return discount(num(a.in(0)), num(a.in(1)), num(a.in(2)));
        if ("66".equals(id)) return fuel(num(a.in(0)), num(a.in(1)), num(a.in(2)));
        if ("67".equals(id)) return tz(a.in(0), a.ci(0), a.ci(1));
        if ("68".equals(id)) return act == 0 ? toRoman((int) num(a.in(0))) : fromRoman(a.in(0));
        if ("69".equals(id)) return printSize(num(a.in(0)), num(a.in(1)), num(a.in(2)));
        if ("70".equals(id)) return recipe(num(a.in(0)), a.ci(0));
        if ("75".equals(id)) return act == 0 ? yaml2json(a.in(0)) : json2yaml(a.in(0));
        if ("78".equals(id)) return declination(num(a.in(0)), num(a.in(1)));
        if ("81".equals(id)) return baseConv(a.in(0), a.ci(0), a.ci(1));
        if ("82".equals(id)) return bitOp(a.in(0), a.in(1), a.ci(0));
        if ("83".equals(id)) return subnet(a.in(0));
        if ("84".equals(id)) return cnNum(a.in(0));
        if ("85".equals(id)) return rmb(a.in(0));
        if ("86".equals(id)) return maskText(a.in(0), a.ci(0));
        if ("87".equals(id)) return highlight(a.in(0), a.in(1));
        if ("88".equals(id)) return encConv(a.in(0), a.ci(0), a.ci(1));
        if ("89".equals(id)) return s2t(a.in(0), act == 1);
        if ("90".equals(id)) return pwd(a.in(0));
        if ("91".equals(id)) return idCard(a.in(0));
        if ("92".equals(id)) return luhn(a.in(0));
        if ("93".equals(id)) return tax(num(a.in(0)), num(a.in(1)));
        if ("94".equals(id)) return invest(num(a.in(0)), num(a.in(1)), num(a.in(2)), num(a.in(3)));
        if ("95".equals(id)) return splitBill(num(a.in(0)), num(a.in(1)), num(a.in(2)));
        if ("96".equals(id)) return countdown(a.in(0));
        if ("97".equals(id)) return ganzhi(a.in(0));
        if ("98".equals(id)) return blood(a.ci(0), a.ci(1));
        if ("99".equals(id)) return ppi(num(a.in(0)), num(a.in(1)), num(a.in(2)));
        if ("79".equals(id)) return truncate(a.in(0), (int) num(a.in(1)), a.ci(0) == 1);
        throw new Exception(T.of(T.of(T.of("该工具尚未接入"))));
    }

    private static double num(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    // ---------- 51 全角半角 ----------
    private static String fullHalf(String in, boolean toFull) {
        StringBuilder sb = new StringBuilder();
        for (char c : in.toCharArray()) {
            if (toFull) {
                if (c == ' ') sb.append('\u3000');
                else if (c > 0x20 && c < 0x7f) sb.append((char) (c + 0xFEE0));
                else sb.append(c);
            } else {
                if (c == '\u3000') sb.append(' ');
                else if (c >= 0xFF01 && c <= 0xFF5E) sb.append((char) (c - 0xFEE0));
                else sb.append(c);
            }
        }
        return sb.toString();
    }

    // ---------- 52 Markdown -> HTML ----------
    private static String md2html(String in) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"font-family:system-ui;-webkit-text-size-adjust:100%;line-height:1.7;padding:12px\">\n");
        boolean inCode = false, inList = false;
        for (String raw : in.split("\n", -1)) {
            String line = raw.trim();
            if (line.startsWith("```")) {
                if (inList) { sb.append("</ul>\n"); inList = false; }
                sb.append(inCode ? "</pre>\n" : "<pre style=\"background:#f3f4f8;padding:9px;border-radius:8px;overflow:auto\">\n");
                inCode = !inCode;
                continue;
            }
            if (inCode) { sb.append(esc(line)).append("\n"); continue; }
            if (line.isEmpty()) {
                if (inList) { sb.append("</ul>\n"); inList = false; }
                continue;
            }
            int h = 0;
            while (h < 6 && h < line.length() && line.charAt(h) == '#') h++;
            if (h > 0 && h < line.length() && line.charAt(h) == ' ') {
                if (inList) { sb.append("</ul>\n"); inList = false; }
                sb.append("<h").append(h).append(">").append(inline(line.substring(h + 1))).append("</h").append(h).append(">\n");
                continue;
            }
            if (line.startsWith("- ") || line.startsWith("* ")) {
                if (!inList) { sb.append("<ul>\n"); inList = true; }
                sb.append("<li>").append(inline(line.substring(2))).append("</li>\n");
                continue;
            }
            if (inList) { sb.append("</ul>\n"); inList = false; }
            sb.append("<p>").append(inline(line)).append("</p>\n");
        }
        if (inList) sb.append("</ul>\n");
        sb.insert(sb.length() - 6, "");
        sb.append("</div>");
        return sb.toString();
    }

    private static String inline(String s) {
        s = esc(s);
        s = s.replaceAll("\\*\\*([^\\*]+)\\*\\*", "<strong>$1</strong>");
        s = s.replaceAll("`([^`]+)`", "<code style=\"background:#f3f4f8;padding:1px 4px;border-radius:4px\">$1</code>");
        s = s.replaceAll("\\[([^\\]]+)\\]\\(([^\\)]+)\\)", "<a href=\"$2\">$1</a>");
        s = s.replaceAll("(?<!\\*)\\*([^\\*]+)\\*", "<em>$1</em>");
        return s;
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ---------- 53 HTML -> 文本 ----------
    private static String html2text(String in) {
        String s = in.replaceAll("(?is)<script.*?</script>", "")
                .replaceAll("(?is)<style.*?</style>", "")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p>", "\n\n")
                .replaceAll("(?i)</div>", "\n")
                .replaceAll("(?i)</li>", "\n")
                .replaceAll("(?i)<(h1|h2|h3|h4|h5|h6)>", "\n\n");
        s = s.replaceAll("<[^>]+>", "");
        s = s.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&");
        s = s.replaceAll("[\\t ]+\\n", "\n").replaceAll("\\n{3,}", "\n\n");
        return s.trim();
    }

    // ---------- 54 CSV <-> JSON ----------
    private static List<List<String>> parseCsv(String in) {
        List<List<String>> rows = new ArrayList<>();
        List<String> cur = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean q = false;
        char[] cs = in.toCharArray();
        for (int i = 0; i < cs.length; i++) {
            char c = cs[i];
            if (q) {
                if (c == '"') {
                    if (i + 1 < cs.length && cs[i + 1] == '"') { cell.append('"'); i++; }
                    else q = false;
                } else cell.append(c);
                continue;
            }
            if (c == '"') { q = true; continue; }
            if (c == ',' || c == '\t') { cur.add(cell.toString()); cell.setLength(0); continue; }
            if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < cs.length && cs[i + 1] == '\n') i++;
                cur.add(cell.toString());
                cell.setLength(0);
                if (!(cur.size() == 1 && cur.get(0).isEmpty())) rows.add(cur);
                cur = new ArrayList<>();
                continue;
            }
            cell.append(c);
        }
        if (cell.length() > 0 || !cur.isEmpty()) { cur.add(cell.toString()); rows.add(cur); }
        return rows;
    }

    private static String csv2json(String in, boolean header) {
        List<List<String>> rows = parseCsv(in.trim());
        if (rows.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        if (header && rows.size() >= 2) {
            List<String> keys = rows.get(0);
            for (int r = 1; r < rows.size(); r++) {
                if (r > 1) sb.append(",");
                sb.append("\n  {");
                for (int c = 0; c < keys.size(); c++) {
                    if (c > 0) sb.append(", ");
                    String v = c < rows.get(r).size() ? rows.get(r).get(c) : "";
                    sb.append('"').append(jesc(keys.get(c))).append("\": ").append(numOrStr(v));
                }
                sb.append("}");
            }
        } else {
            for (int r = 0; r < rows.size(); r++) {
                if (r > 0) sb.append(",");
                sb.append("\n  [");
                List<String> row = rows.get(r);
                for (int c = 0; c < row.size(); c++) {
                    if (c > 0) sb.append(", ");
                    sb.append(numOrStr(row.get(c)));
                }
                sb.append("]");
            }
        }
        return sb.append("\n]").toString();
    }

    private static String numOrStr(String v) {
        String t = v.trim();
        if (t.isEmpty()) return "\"\"";
        if (t.matches("-?\\d+(.\\d+)?") ) return t;
        if ("true".equals(t) || "false".equals(t) || "null".equals(t)) return t;
        return "\"" + jesc(t) + "\"";
    }

    private static String json2csv(String in) throws Exception {
        Object o = Json.parse(in.trim());
        List<List<String>> rows = new ArrayList<>();
        if (o instanceof List) {
            List<?> arr = (List<?>) o;
            if (!arr.isEmpty() && arr.get(0) instanceof Map) {
                List<String> keys = new ArrayList<>();
                for (Object x : arr) if (x instanceof Map) for (Object k : ((Map<?, ?>) x).keySet()) if (!keys.contains(String.valueOf(k))) keys.add(String.valueOf(k));
                rows.add(keys);
                for (Object x : arr) {
                    List<String> row = new ArrayList<>();
                    for (String k : keys) row.add(csvCell(x instanceof Map ? ((Map<?, ?>) x).get(k) : null));
                    rows.add(row);
                }
            } else {
                for (Object x : arr) {
                    List<String> row = new ArrayList<>();
                    if (x instanceof List) for (Object v : (List<?>) x) row.add(csvCell(v));
                    else row.add(csvCell(x));
                    rows.add(row);
                }
            }
        } else if (o instanceof Map) {
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                List<String> row = new ArrayList<>();
                row.add(String.valueOf(e.getKey()));
                row.add(csvCell(e.getValue()));
                rows.add(row);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(quoteCell(row.get(i)));
            }
            sb.append('\n');
        }
        return sb.toString().trim();
    }

    private static String csvCell(Object v) {
        if (v == null) return "";
        if (v instanceof Map || v instanceof List) return Json.dump(v, "");
        return String.valueOf(v);
    }

    private static String quoteCell(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    private static String jesc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    // ---------- 55 XML <-> JSON ----------
    private static String xml2json(String in) throws Exception {
        String s = in.replaceAll("(?s)<!DOCTYPE[^>]*>", "").replaceAll("(?s)<!--.*?-->", "").replaceAll("(?s)<?xml[^>]*>", "").trim();
        Object root = Xml.parse(s);
        Map<String, Object> wrap = new LinkedHashMap<>();
        wrap.put("root", root);
        return Json.dump(wrap, "  ");
    }

    private static String json2xml(String in) throws Exception {
        Object o = Json.parse(in.trim());
        StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        if (o instanceof Map && ((Map<?, ?>) o).size() == 1 && ((Map<?, ?>) o).containsKey("root")) {
            xmlWrite(sb, "root", ((Map<?, ?>) o).get("root"), "");
        } else {
            xmlWrite(sb, "root", o, "");
        }
        return sb.toString().trim();
    }

    @SuppressWarnings("unchecked")
    private static void xmlWrite(StringBuilder sb, String tag, Object v, String ind) {
        if (v instanceof Map) {
            sb.append(ind).append('<').append(tag).append(">\n");
            for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
                xmlWrite(sb, String.valueOf(e.getKey()), e.getValue(), ind + "  ");
            }
            sb.append(ind).append("</").append(tag).append(">\n");
        } else if (v instanceof List) {
            for (Object x : (List<?>) v) xmlWrite(sb, tag, x, ind);
        } else {
            sb.append(ind).append('<').append(tag).append('>')
                    .append(v == null ? "" : esc(String.valueOf(v)))
                    .append("</").append(tag).append(">\n");
        }
    }

    // ---------- 56 字幕 ----------
    private static String srt2vtt(String in) {
        StringBuilder sb = new StringBuilder("WEBVTT\n\n");
        for (String line : in.split("\n")) {
            String t = line.trim();
            if (t.matches("\\d+")) continue;
            if (t.matches("\\d{2}:\\d{2}:\\d{2},\\d{3} --> \\d{2}:\\d{2}:\\d{2},\\d{3}"))
                t = t.replace(',', '.');
            sb.append(t).append('\n');
        }
        return sb.toString().replaceAll("\n{3,}", "\n\n").trim() + "\n";
    }

    private static String vtt2srt(String in) {
        String[] parts = in.replaceAll("(?m)^WEBVTT.*$", "").trim().split("\n\\s*\n");
        StringBuilder sb = new StringBuilder();
        int n = 1;
        for (String p : parts) {
            String block = p.trim();
            if (block.isEmpty()) continue;
            block = block.replaceAll("\\.", ",");
            sb.append(n++).append("\n").append(block).append("\n\n");
        }
        return sb.toString().trim();
    }

    // ---------- 57 清理 / 58 统计 ----------
    private static String cleanup(String in) {
        String s = in.replace("\r\n", "\n").replace("\r", "\n");
        s = s.replaceAll("[\\t ]+\\n", "\n");
        s = s.replaceAll("\\n{3,}", "\n\n");
        return s.trim();
    }

    private static String stats(String in) {
        int chars = in.length();
        int noSpace = in.replaceAll("\\s", "").length();
        int lines = in.isEmpty() ? 0 : in.split("\n", -1).length;
        int cjk = 0, words = 0;
        boolean inWord = false;
        for (char c : in.toCharArray()) {
            if (Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN) { cjk++; inWord = false; }
            else if (Character.isLetterOrDigit(c)) { if (!inWord) words++; inWord = true; }
            else inWord = false;
        }
        int total = cjk + words;
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of(T.of("字符数"))) + "：").append(chars).append("\n");
        sb.append(T.of(T.of(T.of("不含空格"))) + "：").append(noSpace).append("\n");
        sb.append(T.of(T.of(T.of("行数"))) + "：").append(lines).append("\n");
        sb.append(T.of(T.of(T.of("汉字"))) + "：").append(cjk).append("\n");
        sb.append(T.of(T.of(T.of("英文词"))) + "：").append(words).append("\n");
        sb.append(T.of(T.of(T.of("字数合计"))) + "：").append(total).append("\n");
        sb.append(T.of(T.of(T.of("预计阅读"))) + "：").append(Math.max(1, total / 300)).append(" " + T.of(T.of(T.of("分钟"))));
        return sb.toString();
    }

    // ---------- 59 命名风格 ----------
    private static String rename(String in, int style) {
        String[] parts = in.trim().split("[^A-Za-z0-9]+|(?<=[a-z0-9])(?=[A-Z])");
        List<String> w = new ArrayList<>();
        for (String p : parts) if (!p.isEmpty()) w.add(p.toLowerCase());
        if (w.isEmpty()) return in;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.size(); i++) {
            String x = w.get(i);
            if (style == 0) sb.append(i == 0 ? x : cap(x));
            else if (style == 2) sb.append(i == 0 ? x : "-" + x);
            else if (style == 3) sb.append((i == 0 ? "" : " ") + cap(x));
            else sb.append((i == 0 ? "" : "_") + x);
        }
        return sb.toString();
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---------- 60 去重排序 ----------
    private static String lines(String in, int act) {
        List<String> list = new ArrayList<>(Arrays.asList(in.split("\n")));
        if (act == 0) {
            List<String> out = new ArrayList<>();
            for (String s : list) if (!out.contains(s)) out.add(s);
            list = out;
        } else if (act == 1) {
            Collections.sort(list);
        } else {
            Collections.shuffle(list, new Random());
        }
        StringBuilder sb = new StringBuilder();
        for (String s : list) sb.append(s).append('\n');
        return sb.toString().trim();
    }

    // ---------- 61 文本对比 ----------
    private static String diff(String a, String b) {
        String[] x = a.split("\n", -1), y = b.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        int same = 0, chg = 0;
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            String l = i < x.length ? x[i] : null;
            String r = i < y.length ? y[i] : null;
            if (l != null && r != null && l.equals(r)) { same++; continue; }
            chg++;
            if (l != null) sb.append("- ").append(l).append('\n');
            if (r != null) sb.append("+ ").append(r).append('\n');
        }
        return sb.append('\n').append(T.of(T.of(T.of("相同行"))) + "：").append(same)
                .append("  ").append(T.of(T.of(T.of("差异行"))) + "：").append(chg).toString();
    }

    // ---------- 62 表格对齐 ----------
    private static String align(String in) {
        String sep = in.contains("\t") ? "\t" : ",";
        List<String[]> rows = new ArrayList<>();
        int cols = 0;
        for (String line : in.split("\n")) {
            if (line.trim().isEmpty()) continue;
            String[] c = line.split(sep.equals("\t") ? "\t" : ",", -1);
            if (sep.equals(",")) {
                List<List<String>> parsed = parseCsv(line);
                List<String> tmp = parsed.isEmpty() ? new ArrayList<String>() : parsed.get(0);
                c = tmp.toArray(new String[0]);
            }
            cols = Math.max(cols, c.length);
            rows.add(c);
        }
        int[] w = new int[cols];
        for (String[] r : rows) for (int i = 0; i < r.length; i++) w[i] = Math.max(w[i], width(r[i].trim()));
        StringBuilder sb = new StringBuilder();
        for (String[] r : rows) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < cols; i++) {
                String cell = i < r.length ? r[i].trim() : "";
                line.append(cell);
                int pad = w[i] - width(cell);
                if (i < cols - 1) { for (int k = 0; k < pad + 1; k++) line.append(' '); }
            }
            sb.append(line.toString().replaceAll(" +$", "")).append('\n');
        }
        return sb.toString().trim();
    }

    private static int width(String s) {
        int w = 0;
        for (char c : s.toCharArray()) w += (c > 0x2E80) ? 2 : 1;
        return w;
    }

    // ---------- 63 工作日 ----------
    private static String workday(String date, int n) throws Exception {
        String[] p = date.trim().split("-");
        Calendar c = Calendar.getInstance();
        c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        int step = n >= 0 ? 1 : -1;
        int left = Math.abs(n);
        while (left > 0) {
            c.add(Calendar.DAY_OF_MONTH, step);
            int dow = c.get(Calendar.DAY_OF_WEEK);
            if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) left--;
        }
        return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)) + "\n"
                + T.of(T.of(T.of("跳过周末，未考虑法定节假日")));
    }

    // ---------- 64 房贷 ----------
    private static String mortgage(double wan, double rate, double years, int mode) {
        double p = wan * 10000;
        int months = (int) Math.round(years * 12);
        double r = rate / 100 / 12;
        StringBuilder sb = new StringBuilder();
        if (mode == 0) {
            double pay = r == 0 ? p / months : p * r * Math.pow(1 + r, months) / (Math.pow(1 + r, months) - 1);
            sb.append(T.of(T.of(T.of("月供"))) + "：").append(money(pay)).append('\n');
            sb.append(T.of(T.of(T.of("总还款"))) + "：").append(money(pay * months)).append('\n');
            sb.append(T.of(T.of(T.of("总利息"))) + "：").append(money(pay * months - p));
        } else {
            double first = p / months + p * r;
            double last = p / months + p / months * r;
            double total = p + r * p * (months + 1) / 2.0;
            sb.append(T.of(T.of(T.of("首月月供"))) + "：").append(money(first)).append('\n');
            sb.append(T.of(T.of(T.of("末月月供"))) + "：").append(money(last)).append('\n');
            sb.append(T.of(T.of(T.of("总还款"))) + "：").append(money(total)).append('\n');
            sb.append(T.of(T.of(T.of("总利息"))) + "：").append(money(total - p));
        }
        return sb.toString();
    }

    private static String money(double v) {
        return String.format(Locale.US, "%,.2f", v);
    }

    // ---------- 65 折扣 ----------
    private static String discount(double price, double zhe, double off) {
        double pay = price * zhe / 10.0 - off;
        if (pay < 0) pay = 0;
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of(T.of("到手价"))) + "：").append(money(pay)).append('\n');
        sb.append(T.of(T.of(T.of("优惠"))) + "：").append(money(price - pay));
        if (price > 0) sb.append("（").append(String.format(Locale.US, "%.1f", (1 - pay / price) * 100)).append("%）");
        sb.append('\n').append(T.of(T.of(T.of("每 100 元实际付"))) + "：").append(money(price > 0 ? pay / price * 100 : 0));
        return sb.toString();
    }

    // ---------- 66 油耗 ----------
    private static String fuel(double km, double l, double price) {
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of(T.of("百公里油耗"))) + "：").append(String.format(Locale.US, "%.2f", l / km * 100)).append(" L\n");
        sb.append(T.of(T.of(T.of("每公里油费"))) + "：").append(money(l * price / km)).append('\n');
        sb.append(T.of(T.of(T.of("本次油费"))) + "：").append(money(l * price));
        return sb.toString();
    }

    // ---------- 67 时区 ----------
    private static String tz(String time, int from, int to) throws Exception {
        int[] offs = {8, 9, 0, 1, 4, -5, -8, 10};
        String t = time.trim().replace('T', ' ');
        String[] d = t.split(" ");
        String[] ymd = d[0].split("-");
        String[] hm = (d.length > 1 ? d[1] : "00:00").split(":");
        Calendar c = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(Integer.parseInt(ymd[0]), Integer.parseInt(ymd[1]) - 1, Integer.parseInt(ymd[2]),
                Integer.parseInt(hm[0]), Integer.parseInt(hm[1]));
        c.add(Calendar.HOUR_OF_DAY, -offs[from] + offs[to]);
        String out = String.format(Locale.US, "%04d-%02d-%02d %02d:%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
        return T.of(T.of(T.of("换算结果"))) + "：" + out + "\n" + T.of(T.of(T.of("时差"))) + "：" + (offs[to] - offs[from]) + " h";
    }

    // ---------- 68 罗马数字 ----------
    private static String toRoman(int n) {
        if (n <= 0 || n > 3999) return T.of(T.of(T.of("仅支持 1-3999")));
        String[] sym = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        int[] val = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < val.length; i++) while (n >= val[i]) { sb.append(sym[i]); n -= val[i]; }
        return sb.toString();
    }

    private static String fromRoman(String s) {
        String u = s.trim().toUpperCase(Locale.US);
        int[] v = new int[256];
        v['I'] = 1; v['V'] = 5; v['X'] = 10; v['L'] = 50; v['C'] = 100; v['D'] = 500; v['M'] = 1000;
        int sum = 0;
        for (int i = 0; i < u.length(); i++) {
            int a = v[u.charAt(i)];
            if (a == 0) return T.of(T.of(T.of("含非法字符："))) + u.charAt(i);
            if (i + 1 < u.length() && v[u.charAt(i + 1)] > a) sum -= a;
            else sum += a;
        }
        return String.valueOf(sum);
    }

    // ---------- 69 打印尺寸 ----------
    private static String printSize(double px, double py, double dpi) {
        double wcm = px / dpi * 2.54, hcm = py / dpi * 2.54;
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of(T.of("厘米"))) + "：").append(String.format(Locale.US, "%.2f × %.2f", wcm, hcm)).append(" cm\n");
        sb.append(T.of(T.of(T.of("英寸"))) + "：").append(String.format(Locale.US, "%.2f × %.2f", wcm / 2.54, hcm / 2.54)).append(" in\n");
        sb.append(T.of(T.of(T.of("毫米"))) + "：").append(String.format(Locale.US, "%.1f × %.1f", wcm * 10, hcm * 10)).append(" mm");
        return sb.toString();
    }

    // ---------- 70 食谱单位 ----------
    private static String recipe(double n, int unit) {
        double ml = n * (unit == 0 ? 240 : unit == 1 ? 15 : unit == 2 ? 5 : 29.57);
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of(T.of("毫升"))) + "：").append(String.format(Locale.US, "%.0f", ml)).append(" ml\n");
        sb.append(T.of(T.of(T.of("换算为杯"))) + "：").append(String.format(Locale.US, "%.2f", ml / 240)).append('\n');
        sb.append(T.of(T.of(T.of("换算为汤匙"))) + "：").append(String.format(Locale.US, "%.1f", ml / 15));
        return sb.toString();
    }

    // ---------- 75 YAML <-> JSON ----------
    private static String yaml2json(String in) throws Exception {
        Object o = Yaml.parse(in);
        return Json.dump(o, "  ");
    }

    private static String json2yaml(String in) throws Exception {
        Object o = Json.parse(in.trim());
        StringBuilder sb = new StringBuilder();
        Yaml.write(sb, o, 0);
        return sb.toString().trim();
    }

    // ---------- 78 磁偏角（偶极子粗估） ----------
    private static String declination(double lat, double lon) {
        double th = Math.toRadians(90 - lat), ph = Math.toRadians(lon);
        double g10 = -29404.8, g11 = -1450.9, h11 = 4652.5;
        double br = -2 * (g10 * Math.cos(th) + g11 * Math.sin(th) * Math.cos(ph) + h11 * Math.sin(th) * Math.sin(ph));
        double bt = -(g10 * Math.sin(th) - g11 * Math.cos(th) * Math.cos(ph) - h11 * Math.cos(th) * Math.sin(ph));
        double bp = (g11 * Math.sin(ph) - h11 * Math.cos(ph));
        double d = Math.toDegrees(Math.atan2(bp, -bt));
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of(T.of("磁偏角约"))) + "：").append(String.format(Locale.US, "%+.1f", d)).append("°\n");
        sb.append(T.of(T.of(T.of("真北方位 = 磁针读数"))) + " ").append(d >= 0 ? "+" : "-")
                .append(String.format(Locale.US, "%.1f", Math.abs(d))).append("°\n");
        sb.append(T.of(T.of(T.of("偶极子粗估，误差可达数度，勿用于专业导航"))));
        return sb.toString();
    }

    // ---------- 79 截断 ----------
    private static String truncate(String in, int len, boolean bytes) {
        if (len <= 0) return "";
        if (bytes) {
            int total = 0, i = 0;
            while (i < in.length()) {
                int cp = in.codePointAt(i);
                int add = new String(Character.toChars(cp)).getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
                if (total + add > len) break;
                total += add;
                i += Character.charCount(cp);
            }
            return in.substring(0, i);
        }
        return in.length() <= len ? in : in.substring(0, len);
    }

    // ---------- 81 进制转换 ----------
    private static String baseConv(String txt, int fromIdx, int toIdx) throws Exception {
        int[] radix = {2, 8, 10, 16, 36};
        String v = txt.trim().toLowerCase();
        if (v.isEmpty()) throw new Exception(T.of(T.of("请输入数字")));
        java.math.BigInteger n;
        try {
            n = new java.math.BigInteger(v, radix[fromIdx]);
        } catch (Exception e) {
            throw new Exception(T.of(T.of("该进制下非法字符：")) + v);
        }
        String out = n.toString(radix[toIdx]).toUpperCase();
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of("结果")) + "：").append(out).append("\n");
        sb.append(T.of(T.of("十进制")) + "：").append(n.toString()).append("\n");
        sb.append(T.of(T.of("二进制")) + "：").append(n.toString(2)).append("\n");
        sb.append(T.of(T.of("十六进制")) + "：").append(n.toString(16).toUpperCase());
        return sb.toString();
    }

    // ---------- 82 位运算 ----------
    private static String bitOp(String sa, String sb, int op) throws Exception {
        long x = parseLong(sa), y = parseLong(sb);
        long r;
        String name;
        if (op == 0) { r = x & y; name = "AND"; }
        else if (op == 1) { r = x | y; name = "OR"; }
        else if (op == 2) { r = x ^ y; name = "XOR"; }
        else if (op == 3) { r = x << y; name = "SHL"; }
        else { r = x >> y; name = "SHR"; }
        return T.of(T.of("结果")) + "：" + r + "\n" + T.of(T.of("二进制")) + "：" + Long.toBinaryString(r)
                + "\n" + T.of(T.of("十六进制")) + "：0x" + Long.toHexString(r).toUpperCase() + "（" + name + "）";
    }

    private static long parseLong(String s) throws Exception {
        String v = s.trim();
        try {
            if (v.startsWith("0x") || v.startsWith("0X")) return Long.parseLong(v.substring(2), 16);
            if (v.startsWith("0b") || v.startsWith("0B")) return Long.parseLong(v.substring(2), 2);
            return Long.parseLong(v);
        } catch (Exception e) {
            throw new Exception(T.of(T.of("不是整数：")) + v);
        }
    }

    // ---------- 83 子网 ----------
    private static String subnet(String in) throws Exception {
        String v = in.trim();
        int slash = v.indexOf('/');
        if (slash < 0) throw new Exception(T.of(T.of("格式如 192.168.1.0/24")));
        String ip = v.substring(0, slash);
        int prefix = Integer.parseInt(v.substring(slash + 1).trim());
        if (prefix < 0 || prefix > 32) throw new Exception(T.of(T.of("掩码需在 0-32")));
        String[] p = ip.split("\\.");
        if (p.length != 4) throw new Exception(T.of(T.of("IP 格式不对")));
        long addr = 0;
        for (String s : p) {
            int b = Integer.parseInt(s.trim());
            if (b < 0 || b > 255) throw new Exception(T.of(T.of("IP 段需在 0-255")));
            addr = (addr << 8) | b;
        }
        long mask = prefix == 0 ? 0 : (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL;
        long net = addr & mask;
        long bcast = net | (~mask & 0xFFFFFFFFL);
        long hosts = prefix >= 31 ? (prefix == 32 ? 1 : 2) : (bcast - net - 1);
        StringBuilder sb = new StringBuilder();
        sb.append(T.of(T.of("网络")) + "：").append(ipOf(net)).append("\n");
        sb.append(T.of(T.of("掩码")) + "：").append(ipOf(mask)).append("  /" + prefix + "\n");
        sb.append(T.of(T.of("广播")) + "：").append(ipOf(bcast)).append("\n");
        sb.append(T.of(T.of("可用主机")) + "：").append(hosts);
        return sb.toString();
    }

    private static String ipOf(long v) {
        return ((v >> 24) & 0xFF) + "." + ((v >> 16) & 0xFF) + "." + ((v >> 8) & 0xFF) + "." + (v & 0xFF);
    }

    // ---------- 84 中文数字 ----------
    private static String cnNum(String in) throws Exception {
        String s = in.trim();
        if (s.isEmpty()) throw new Exception(T.of(T.of("请输入中文数字")));
        long total = 0, section = 0, cur = 0;
        boolean neg = s.startsWith(T.of("负"));
        if (neg) s = s.substring(1);
        for (char c : s.toCharArray()) {
            if (T.of("零一二三四五六七八九").indexOf(c) >= 0) {
                cur = T.of("零一二三四五六七八九").indexOf(c);
            } else if (c == '十') {
                section += (cur == 0 ? 1 : cur) * 10; cur = 0;
            } else if (c == '百') { section += cur * 100; cur = 0; }
            else if (c == '千') { section += cur * 1000; cur = 0; }
            else if (c == '万') { total += (section + cur) * 10000L; section = 0; cur = 0; }
            else if (c == '亿') { total = (total + section + cur) * 100000000L; section = 0; cur = 0; }
            else if (c == '两') { cur = 2; }
            else if (c == ' ' || c == ',') { continue; }
            else throw new Exception(T.of(T.of("含非法字符：")) + c);
        }
        long v = total + section + cur;
        if (neg) v = -v;
        return T.of(T.of("结果")) + "：" + v;
    }

    // ---------- 85 人民币大写 ----------
    private static String rmb(String in) throws Exception {
        double d = num(in);
        if (d < 0) throw new Exception(T.of(T.of("金额不能为负")));
        long fen = Math.round(d * 100);
        long yuan = fen / 100, jiao = (fen / 10) % 10, f = fen % 10;
        if (yuan > 999999999999L) throw new Exception(T.of(T.of("金额过大")));
        String[] digits = {T.of("零"), T.of("壹"), T.of("贰"), T.of("叁"), T.of("肆"), T.of("伍"), T.of("陆"), T.of("柒"), T.of("捌"), T.of("玖")};
        String[] unit = {"", T.of("拾"), T.of("佰"), T.of("仟")};
        String[] big = {"", T.of("万"), T.of("亿")};
        StringBuilder sb = new StringBuilder();
        String ys = String.valueOf(yuan);
        int len = ys.length();
        boolean zero = false;
        for (int i = 0; i < len; i++) {
            int d0 = ys.charAt(i) - '0';
            int pos = len - 1 - i;
            int u = pos % 4, b = pos / 4;
            if (d0 == 0) {
                zero = true;
            } else {
                if (zero && sb.length() > 0) sb.append(T.of("零"));
                zero = false;
                sb.append(digits[d0]).append(unit[u]);
            }
            if (u == 0 && b > 0) sb.append(big[b]);
        }
        String out = sb.length() == 0 ? T.of("零") : sb.toString();
        StringBuilder r = new StringBuilder(out).append(T.of("元"));
        if (jiao == 0 && f == 0) r.append(T.of("整"));
        else {
            if (jiao > 0) r.append(digits[(int) jiao]).append(T.of("角"));
            if (f > 0) {
                if (jiao == 0) r.append(T.of("零"));
                r.append(digits[(int) f]).append(T.of("分"));
            }
        }
        return r.toString();
    }

    // ---------- 86 文本脱敏 ----------
    private static String maskText(String text, int mode) throws Exception {
        if (text.trim().isEmpty()) throw new Exception(T.of(T.of("请输入文本")));
        String out;
        if (mode == 0) {
            out = text.replaceAll("(1[3-9]\\d)(\\d{4})(\\d{4})", "$1****$3");
        } else if (mode == 1) {
            out = text.replaceAll("([A-Za-z0-9._%+-])([A-Za-z0-9._%+-]*)(@[A-Za-z0-9.-]+)", "$1***$3");
        } else if (mode == 2) {
            out = text.replaceAll("(\\d{6})(\\d{8})(\\d{3}[0-9Xx])", "$1********$3");
        } else {
            out = text.replaceAll("(\\d{4})\\d{8,12}(\\d{4})", "$1 **** **** $2");
        }
        int hits = 0;
        for (int i = 0; i < text.length(); i++) if (out.charAt(i) == '*') hits++;
        return out + "\n\n" + T.of(T.of("已打码")) + "：" + hits + " " + T.of(T.of("处"));
    }

    // ---------- 87 关键词高亮 ----------
    private static String highlight(String text, String kw) throws Exception {
        if (text.trim().isEmpty()) throw new Exception(T.of(T.of("请输入文本")));
        if (kw.trim().isEmpty()) throw new Exception(T.of(T.of("请输入关键词")));
        String esc = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        String k = kw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        int before = esc.length();
        String out = esc.replace(k, "<mark>" + k + "</mark>");
        int n = (esc.length() - out.length() + k.length() * 2) / (k.length() + 13);
        return T.of(T.of("匹配")) + "：" + n + " " + T.of(T.of("处")) + "\n\n" + out;
    }

    // ---------- 88 编码转换 ----------
    private static String encConv(String text, int from, int to) throws Exception {
        String[] cs = {"UTF-8", "GBK", "GB18030", "Big5", "ISO-8859-1"};
        try {
            byte[] b = text.getBytes(java.nio.charset.Charset.forName(cs[from]));
            String out = new String(b, java.nio.charset.Charset.forName(cs[to]));
            return T.of(T.of("结果")) + "：\n" + out + "\n\n" + T.of(T.of("字节数")) + "：" + b.length;
        } catch (Exception e) {
            throw new Exception(T.of(T.of("转换失败：")) + e.getMessage());
        }
    }

    // ---------- 89 简繁 ----------
    private static final String S = T.of("国门东车马长见说还岁飞为与专业业务丛丝两个丰临举义乐乔习乡书买乱争亏亚产亩亲亿仅从仑仓仪们价众优会伤伟传休伞伟舰爷");
    private static final String TRAD = T.of("國門東車馬長見說還歲飛為與專業業務叢絲兩個豐臨舉義樂喬習鄉書買亂爭虧亞產畝親億僅從崙倉儀們價眾優會傷偉傳休傘偉艦爺");
    private static String s2t(String text, boolean toTrad) throws Exception {
        if (text.trim().isEmpty()) throw new Exception(T.of(T.of("请输入文本")));
        String from = toTrad ? S : TRAD;
        String t = toTrad ? TRAD : S;
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            int i = from.indexOf(c);
            sb.append(i >= 0 && i < t.length() ? t.charAt(i) : c);
        }
        return sb.toString();
    }

    // ---------- 90 密码强度 ----------
    private static String pwd(String p) throws Exception {
        if (p.isEmpty()) throw new Exception(T.of(T.of("请输入密码")));
        int len = p.length(), cls = 0;
        if (p.matches(".*[a-z].*")) cls++;
        if (p.matches(".*[A-Z].*")) cls++;
        if (p.matches(".*[0-9].*")) cls++;
        if (p.matches(".*[^a-zA-Z0-9].*")) cls++;
        double space = 0;
        if (p.matches(".*[a-z].*")) space += 26;
        if (p.matches(".*[A-Z].*")) space += 26;
        if (p.matches(".*[0-9].*")) space += 10;
        if (p.matches(".*[^a-zA-Z0-9].*")) space += 33;
        double bits = len * (Math.log(space == 0 ? 1 : space) / Math.log(2));
        String level = bits < 28 ? T.of(T.of("很弱")) : bits < 36 ? T.of(T.of("弱")) : bits < 60 ? T.of(T.of("中等")) : bits < 80 ? T.of(T.of("强")) : T.of(T.of("很强"));
        long crack = (long) Math.pow(2, Math.min(bits, 62)) / 1000000000L;
        return T.of(T.of("长度")) + "：" + len + "\n" + T.of(T.of("字符种类")) + "：" + cls + "\n"
                + T.of(T.of("信息熵")) + "：" + String.format(java.util.Locale.US, "%.1f", bits) + " bits\n"
                + T.of(T.of("强度")) + "：" + level + "\n" + T.of(T.of("离线爆破约")) + "：" + crack + " " + T.of(T.of("秒"));
    }

    // ---------- 91 身份证 ----------
    private static String idCard(String in) throws Exception {
        String id = in.trim().toUpperCase();
        if (!id.matches("\\d{17}[0-9X]")) throw new Exception(T.of(T.of("需 18 位身份证号")));
        int[] w = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
        char[] chk = {'1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2'};
        int sum = 0;
        for (int i = 0; i < 17; i++) sum += (id.charAt(i) - '0') * w[i];
        boolean ok = chk[sum % 11] == id.charAt(17);
        String birth = id.substring(6, 10) + "-" + id.substring(10, 12) + "-" + id.substring(12, 14);
        boolean gender = (id.charAt(16) - '0') % 2 == 1;
        String region = province(id.substring(0, 2));
        return T.of(T.of("校验位")) + "：" + (ok ? T.of(T.of("正确")) : T.of(T.of("错误"))) + "\n"
                + T.of(T.of("出生日期")) + "：" + birth + "\n"
                + T.of(T.of("性别")) + "：" + (gender ? T.of(T.of("男")) : T.of(T.of("女"))) + "\n"
                + T.of(T.of("地区")) + "：" + region;
    }

    private static String province(String code) {
        String[][] m = {{"11", T.of("北京")}, {"12", T.of("天津")}, {"13", T.of("河北")}, {"14", T.of("山西")}, {"15", T.of("内蒙古")},
                {"21", T.of("辽宁")}, {"22", T.of("吉林")}, {"23", T.of("黑龙江")}, {"31", T.of("上海")}, {"32", T.of("江苏")},
                {"33", T.of("浙江")}, {"34", T.of("安徽")}, {"35", T.of("福建")}, {"36", T.of("江西")}, {"37", T.of("山东")},
                {"41", T.of("河南")}, {"42", T.of("湖北")}, {"43", T.of("湖南")}, {"44", T.of("广东")}, {"45", T.of("广西")},
                {"46", T.of("海南")}, {"50", T.of("重庆")}, {"51", T.of("四川")}, {"52", T.of("贵州")}, {"53", T.of("云南")},
                {"54", T.of("西藏")}, {"61", T.of("陕西")}, {"62", T.of("甘肃")}, {"63", T.of("青海")}, {"64", T.of("宁夏")},
                {"65", T.of("新疆")}, {"71", T.of("台湾")}, {"81", T.of("香港")}, {"82", T.of("澳门")}};
        for (String[] p : m) if (p[0].equals(code)) return T.of(p[1]);
        return T.of(T.of("未知"));
    }

    // ---------- 92 Luhn ----------
    private static String luhn(String in) throws Exception {
        String card = in.replaceAll("[^0-9]", "");
        if (card.length() < 12) throw new Exception(T.of(T.of("卡号至少 12 位")));
        int sum = 0;
        boolean dbl = false;
        for (int i = card.length() - 1; i >= 0; i--) {
            int d = card.charAt(i) - '0';
            if (dbl) { d *= 2; if (d > 9) d -= 9; }
            sum += d;
            dbl = !dbl;
        }
        boolean ok = sum % 10 == 0;
        String brand = card.startsWith("4") ? "Visa" : card.startsWith("5") ? "MasterCard"
                : card.matches("^62.*") ? "UnionPay" : card.startsWith("34") || card.startsWith("37") ? "Amex" : T.of(T.of("未知"));
        return T.of(T.of("校验")) + "：" + (ok ? T.of(T.of("通过")) : T.of(T.of("不通过"))) + "\n"
                + T.of(T.of("卡组织")) + "：" + brand + "\n" + T.of(T.of("位数")) + "：" + card.length();
    }

    // ---------- 93 个税 ----------
    private static String tax(double income, double deduct) throws Exception {
        if (income <= 0) throw new Exception(T.of(T.of("收入需大于 0")));
        double taxable = income - 5000 - deduct;
        double rate, quick;
        if (taxable <= 0) { rate = 0; quick = 0; }
        else if (taxable <= 3000) { rate = 0.03; quick = 0; }
        else if (taxable <= 12000) { rate = 0.1; quick = 210; }
        else if (taxable <= 25000) { rate = 0.2; quick = 1410; }
        else if (taxable <= 35000) { rate = 0.25; quick = 2660; }
        else if (taxable <= 55000) { rate = 0.3; quick = 4410; }
        else if (taxable <= 80000) { rate = 0.35; quick = 7160; }
        else { rate = 0.45; quick = 15160; }
        double t = Math.max(0, taxable * rate - quick);
        return T.of(T.of("应纳税所得额")) + "：" + money(Math.max(0, taxable)) + "\n"
                + T.of(T.of("税率")) + "：" + String.format(java.util.Locale.US, "%.0f%%", rate * 100) + "\n"
                + T.of(T.of("个税")) + "：" + money(t) + "\n"
                + T.of(T.of("税后")) + "：" + money(income - t - deduct) + "\n" + T.of(T.of("速算扣除")) + "：" + money(quick);
    }

    // ---------- 94 复利定投 ----------
    private static String invest(double p0, double monthly, double rate, double years) throws Exception {
        if (years <= 0) throw new Exception(T.of(T.of("年限需大于 0")));
        double r = rate / 100 / 12;
        int n = (int) Math.round(years * 12);
        double fv = p0;
        for (int i = 0; i < n; i++) fv = fv * (1 + r) + monthly;
        double in = p0 + monthly * n;
        return T.of(T.of("最终金额")) + "：" + money(fv) + "\n"
                + T.of(T.of("总投入")) + "：" + money(in) + "\n"
                + T.of(T.of("收益")) + "：" + money(fv - in) + "\n" + T.of(T.of("期数")) + "：" + n + " " + T.of(T.of("个月"));
    }

    // ---------- 95 AA 分账 ----------
    private static String splitBill(double total, double people, double tip) throws Exception {
        if (people < 1) throw new Exception(T.of(T.of("人数至少 1")));
        double t = total * (1 + tip / 100);
        double per = t / people;
        return T.of(T.of("含小费总额")) + "：" + money(t) + "\n" + T.of(T.of("人均")) + "：" + money(per)
                + "\n" + T.of(T.of("小费")) + "：" + money(total * tip / 100);
    }

    // ---------- 96 倒数日 ----------
    private static String countdown(String date) throws Exception {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        f.setLenient(false);
        java.util.Date d;
        try { d = f.parse(date.trim()); } catch (Exception e) { throw new Exception(T.of(T.of("日期格式如 2027-01-01"))); }
        java.util.Calendar today = java.util.Calendar.getInstance();
        today.set(java.util.Calendar.HOUR_OF_DAY, 0);
        today.set(java.util.Calendar.MINUTE, 0);
        today.set(java.util.Calendar.SECOND, 0);
        long diff = d.getTime() - today.getTimeInMillis();
        long days = Math.round(diff / 86400000.0);
        String[] wk = {T.of("日"), T.of("一"), T.of("二"), T.of("三"), T.of("四"), T.of("五"), T.of("六")};
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTime(d);
        return (days > 0 ? T.of(T.of("还有")) + " " + days : days == 0 ? T.of(T.of("就是今天")) : T.of(T.of("已过去")) + " " + (-days)) + " " + T.of(T.of("天"))
                + "\n" + T.of(T.of("星期")) + "：" + T.of(wk[c.get(java.util.Calendar.DAY_OF_WEEK) - 1]);
    }

    // ---------- 97 干支 ----------
    private static String ganzhi(String y) throws Exception {
        int year = (int) num(y);
        if (year < 1 || year > 9999) throw new Exception(T.of(T.of("年份需在 1-9999")));
        String[] g = {T.of("甲"), T.of("乙"), T.of("丙"), T.of("丁"), T.of("戊"), T.of("己"), T.of("庚"), T.of("辛"), T.of("壬"), T.of("癸")};
        String[] z = {T.of("子"), T.of("丑"), T.of("寅"), T.of("卯"), T.of("辰"), T.of("巳"), T.of("午"), T.of("未"), T.of("申"), T.of("酉"), T.of("戌"), T.of("亥")};
        String[] sheng = {T.of("鼠"), T.of("牛"), T.of("虎"), T.of("兔"), T.of("龙"), T.of("蛇"), T.of("马"), T.of("羊"), T.of("猴"), T.of("鸡"), T.of("狗"), T.of("猪")};
        int idx = (year - 4) % 60;
        if (idx < 0) idx += 60;
        int zi = ((year - 4) % 12 + 12) % 12;
        return T.of(T.of("干支")) + "：" + g[idx % 10] + z[idx % 12] + "\n" + T.of(T.of("生肖")) + "：" + T.of(sheng[zi]);
    }

    // ---------- 98 血型 ----------
    private static String blood(int f, int m) throws Exception {
        String[] t = {"A", "B", "AB", "O"};
        String a = t[f], b = t[m];
        java.util.LinkedHashSet<String> r = new java.util.LinkedHashSet<>();
        boolean aA = a.equals("A") || a.equals("AB");
        boolean aB = a.equals("B") || a.equals("AB");
        boolean bA = b.equals("A") || b.equals("AB");
        boolean bB = b.equals("B") || b.equals("AB");
        boolean aHb = a.equals("AB"), bHb = b.equals("AB");
        if (aA && bA) r.add("A");
        if (aA && bB) r.add("AB");
        if (aB && bA) r.add("AB");
        if (aB && bB) r.add("B");
        if (a.equals("O") && b.equals("O")) r.add("O");
        if (a.equals("O") && bA) r.add("A");
        if (a.equals("O") && bB) r.add("B");
        if (aA && b.equals("O")) r.add("A");
        if (aB && b.equals("O")) r.add("B");
        boolean aHasO = a.equals("A") || a.equals("B") || a.equals("O");
        boolean bHasO = b.equals("A") || b.equals("B") || b.equals("O");
        if (aHasO && bHasO) r.add("O");
        StringBuilder sb = new StringBuilder();
        for (String x : r) { if (sb.length() > 0) sb.append(" / "); sb.append(x); }
        if (sb.length() == 0) sb.append(T.of("未知"));
        return T.of("父母") + "：" + a + " × " + b + "\n" + T.of("子女可能") + "：" + sb;
    }

    // ---------- 99 PPI ----------
    private static String ppi(double w, double h, double inch) throws Exception {
        if (w <= 0 || h <= 0 || inch <= 0) throw new Exception(T.of(T.of("参数需大于 0")));
        double diagPx = Math.sqrt(w * w + h * h);
        double p = diagPx / inch;
        return T.of(T.of("对角线")) + "：" + String.format(java.util.Locale.US, "%.0f", diagPx) + " px\n"
                + T.of("PPI") + "：" + String.format(java.util.Locale.US, "%.2f", p) + "\n"
                + T.of(T.of("物理尺寸")) + "：" + String.format(java.util.Locale.US, "%.2f × %.2f", w / p, h / p) + " " + T.of(T.of("英寸"));
    }

}
