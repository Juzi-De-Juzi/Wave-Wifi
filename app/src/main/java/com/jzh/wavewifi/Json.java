package com.jzh.wavewifi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 极简 JSON 解析与输出（无第三方依赖）。 */
public class Json {

    private final String s;
    private int i;

    private Json(String s) { this.s = s; }

    public static Object parse(String s) throws Exception {
        Json p = new Json(s);
        p.ws();
        Object v = p.value();
        return v;
    }

    private void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

    private Object value() throws Exception {
        ws();
        if (i >= s.length()) throw new Exception(T.of("JSON 为空"));
        char c = s.charAt(i);
        if (c == '{') return obj();
        if (c == '[') return arr();
        if (c == '"') return str();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
        if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
        if (s.startsWith("null", i)) { i += 4; return null; }
        return num();
    }

    private Map<String, Object> obj() throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        i++;
        ws();
        if (i < s.length() && s.charAt(i) == '}') { i++; return m; }
        while (true) {
            ws();
            String k = str();
            ws();
            if (s.charAt(i) != ':') throw new Exception(T.of("缺少冒号"));
            i++;
            m.put(k, value());
            ws();
            char c = s.charAt(i);
            if (c == ',') { i++; continue; }
            if (c == '}') { i++; break; }
            throw new Exception(T.of("对象格式错误"));
        }
        return m;
    }

    private List<Object> arr() throws Exception {
        List<Object> l = new ArrayList<>();
        i++;
        ws();
        if (i < s.length() && s.charAt(i) == ']') { i++; return l; }
        while (true) {
            l.add(value());
            ws();
            char c = s.charAt(i);
            if (c == ',') { i++; continue; }
            if (c == ']') { i++; break; }
            throw new Exception(T.of("数组格式错误"));
        }
        return l;
    }

    private String str() throws Exception {
        if (s.charAt(i) != '"') throw new Exception(T.of("缺少引号"));
        i++;
        StringBuilder sb = new StringBuilder();
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') return sb.toString();
            if (c == '\\') {
                char n = s.charAt(i++);
                if (n == 'n') sb.append('\n');
                else if (n == 't') sb.append('\t');
                else if (n == 'r') sb.append('\r');
                else if (n == 'u') { sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                else sb.append(n);
            } else sb.append(c);
        }
        throw new Exception(T.of("字符串未闭合"));
    }

    private Object num() throws Exception {
        int st = i;
        while (i < s.length() && "-+.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
        String t = s.substring(st, i);
        if (t.isEmpty()) throw new Exception(T.of("数值格式错误"));
        double d = Double.parseDouble(t);
        if (d == Math.rint(d) && !t.contains(".") && !t.contains("e") && !t.contains("E"))
            return (long) d;
        return d;
    }

    public static String dump(Object o, String ind) {
        StringBuilder sb = new StringBuilder();
        write(sb, o, ind, 0);
        return sb.toString();
    }

    private static void write(StringBuilder sb, Object o, String ind, int lv) {
        String nl = ind.isEmpty() ? "" : "\n";
        String pad = ind.isEmpty() ? "" : repeat(ind, lv);
        if (o instanceof Map) {
            Map<?, ?> m = (Map<?, ?>) o;
            if (m.isEmpty()) { sb.append("{}"); return; }
            sb.append("{").append(nl);
            int k = 0;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                sb.append(pad).append(ind).append('"').append(esc(String.valueOf(e.getKey()))).append("\": ");
                write(sb, e.getValue(), ind, lv + 1);
                if (++k < m.size()) sb.append(",");
                sb.append(nl);
            }
            sb.append(pad).append("}");
        } else if (o instanceof List) {
            List<?> l = (List<?>) o;
            if (l.isEmpty()) { sb.append("[]"); return; }
            sb.append("[").append(nl);
            for (int j = 0; j < l.size(); j++) {
                sb.append(pad).append(ind);
                write(sb, l.get(j), ind, lv + 1);
                if (j < l.size() - 1) sb.append(",");
                sb.append(nl);
            }
            sb.append(pad).append("]");
        } else if (o instanceof String) {
            sb.append('"').append(esc((String) o)).append('"');
        } else if (o == null) {
            sb.append("null");
        } else {
            sb.append(o);
        }
    }

    private static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
