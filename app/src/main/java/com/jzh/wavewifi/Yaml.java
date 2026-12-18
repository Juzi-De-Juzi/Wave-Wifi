package com.jzh.wavewifi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 极简 YAML <-> 结构，覆盖常见子集（缩进、键值、- 列表）。 */
public class Yaml {

    public static Object parse(String in) throws Exception {
        List<String> lines = new ArrayList<>();
        for (String l : in.split("\n")) {
            String t = l.replace("\t", "  ");
            if (t.trim().isEmpty() || t.trim().startsWith("#")) continue;
            lines.add(t);
        }
        int[] pos = {0};
        Object o = block(lines, pos, indent(lines.get(0)));
        return o;
    }

    private static int indent(String l) {
        int n = 0;
        while (n < l.length() && l.charAt(n) == ' ') n++;
        return n;
    }

    private static Object block(List<String> lines, int[] pos, int ind) throws Exception {
        Object result = null;
        while (pos[0] < lines.size()) {
            String line = lines.get(pos[0]);
            int cur = indent(line);
            if (cur < ind) break;
            String body = line.trim();
            if (body.startsWith("- ")) {
                if (result == null) result = new ArrayList<Object>();
                List<Object> list = (List<Object>) result;
                pos[0]++;
                String item = body.substring(2).trim();
                if (item.isEmpty()) list.add(block(lines, pos, cur + 2));
                else if (item.contains(": ")) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    String[] kv = item.split(":", 2);
                    m.put(kv[0].trim(), scalar(kv[1].trim()));
                    if (pos[0] < lines.size() && indent(lines.get(pos[0])) > cur) {
                        Object more = block(lines, pos, indent(lines.get(pos[0])));
                        if (more instanceof Map) m.putAll((Map<String, Object>) more);
                    }
                    list.add(m);
                } else list.add(scalar(item));
                continue;
            }
            if (body.contains(":")) {
                if (result == null) result = new LinkedHashMap<String, Object>();
                Map<String, Object> m = (Map<String, Object>) result;
                pos[0]++;
                String[] kv = body.split(":", 2);
                String v = kv[1].trim();
                if (v.isEmpty()) m.put(kv[0].trim(), block(lines, pos, cur + 1));
                else m.put(kv[0].trim(), scalar(v));
                continue;
            }
            if (result == null) result = scalar(body);
            pos[0]++;
        }
        return result;
    }

    private static Object scalar(String v) {
        if (v.startsWith("\"") && v.endsWith("\"") && v.length() > 1) return v.substring(1, v.length() - 1);
        if (v.startsWith("'") && v.endsWith("'") && v.length() > 1) return v.substring(1, v.length() - 1);
        if ("true".equals(v)) return Boolean.TRUE;
        if ("false".equals(v)) return Boolean.FALSE;
        if ("null".equals(v) || "~".equals(v)) return null;
        try { return Long.parseLong(v); } catch (Exception ignored) { }
        try { return Double.parseDouble(v); } catch (Exception ignored) { }
        return v;
    }

    public static void write(StringBuilder sb, Object o, int lv) {
        if (o instanceof Map) {
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                Object v = e.getValue();
                sb.append(pad(lv)).append(e.getKey()).append(':');
                if (v instanceof Map || v instanceof List) sb.append('\n').append("");
                if (v instanceof Map) { sb.append('\n'); write(sb, v, lv + 1); }
                else if (v instanceof List) { sb.append('\n'); write(sb, v, lv); }
                else sb.append(' ').append(fmt(v)).append('\n');
            }
        } else if (o instanceof List) {
            for (Object x : (List<?>) o) {
                sb.append(pad(lv)).append('-');
                if (x instanceof Map) { sb.append('\n'); write(sb, x, lv + 1); }
                else if (x instanceof List) { sb.append('\n'); write(sb, x, lv + 1); }
                else sb.append(' ').append(fmt(x)).append('\n');
            }
        } else {
            sb.append(pad(lv)).append(fmt(o)).append('\n');
        }
    }

    private static String pad(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n * 2; i++) sb.append(' ');
        return sb.toString();
    }

    private static String fmt(Object v) {
        if (v == null) return "null";
        if (v instanceof String) {
            String s = (String) v;
            if (s.matches(".*[:#\\-\\[\\]{}].*") || s.trim().isEmpty()) return "\"" + s.replace("\"", "\\\"") + "\"";
            return s;
        }
        return String.valueOf(v);
    }
}
