package com.jzh.wavewifi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 极简 XML -> 结构（忽略属性，重复标签自动变数组）。 */
public class Xml {

    public static Object parse(String s) throws Exception {
        List<String> stack = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        Map<String, Object> root = new LinkedHashMap<>();
        List<Object> containers = new ArrayList<>();
        containers.add(root);
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '<') {
                flush(containers, text);
                int end = s.indexOf('>', i);
                if (end < 0) break;
                String tag = s.substring(i + 1, end).trim();
                i = end + 1;
                if (tag.startsWith("?") || tag.startsWith("!")) continue;
                if (tag.startsWith("/")) {
                    if (!stack.isEmpty()) stack.remove(stack.size() - 1);
                    if (containers.size() > 1) containers.remove(containers.size() - 1);
                    continue;
                }
                boolean selfClose = tag.endsWith("/");
                if (selfClose) tag = tag.substring(0, tag.length() - 1).trim();
                int sp = tag.indexOf(' ');
                String name = sp > 0 ? tag.substring(0, sp) : tag;
                Map<String, Object> node = new LinkedHashMap<>();
                put(containers.get(containers.size() - 1), name, node);
                if (!selfClose) {
                    stack.add(name);
                    containers.add(node);
                }
                continue;
            }
            text.append(c);
            i++;
        }
        flush(containers, text);
        if (root.size() == 1) return root.values().iterator().next();
        if (root.isEmpty()) return text.toString().trim();
        return root;
    }

    @SuppressWarnings("unchecked")
    private static void put(Object container, String name, Object node) {
        Map<String, Object> m = (Map<String, Object>) container;
        if (!m.containsKey(name)) {
            m.put(name, node);
            return;
        }
        Object old = m.get(name);
        if (old instanceof List) ((List<Object>) old).add(node);
        else {
            List<Object> l = new ArrayList<>();
            l.add(old);
            l.add(node);
            m.put(name, l);
        }
    }

    @SuppressWarnings("unchecked")
    private static void flush(List<Object> containers, StringBuilder text) {
        String t = text.toString().trim();
        text.setLength(0);
        if (t.isEmpty()) return;
        Map<String, Object> cur = (Map<String, Object>) containers.get(containers.size() - 1);
        if (cur.isEmpty()) cur.put("text", t);
    }
}
