package com.jzh.wavewifi;

import android.text.TextUtils;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TimeZone;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** 单位换算 */
class Units {

    static final Map<String, String[]> CATS = new LinkedHashMap<>();

    static {
        CATS.put("长度", new String[]{"米,1", "千米,1000", "厘米,0.01", "毫米,0.001", "英里,1609.344", "英尺,0.3048", "英寸,0.0254", "海里,1852", "市里,500", "丈,3.3333"});
        CATS.put("面积", new String[]{"平方米,1", "平方千米,1000000", "公顷,10000", "亩,666.667", "平方英尺,0.092903", "平方英寸,0.00064516", "英亩,4046.86"});
        CATS.put("体积", new String[]{"升,1", "毫升,0.001", "立方米,1000", "加仑(US),3.78541", "品脱,0.473176", "立方英尺,28.3168", "杯,0.24"});
        CATS.put("重量", new String[]{"千克,1", "克,0.001", "吨,1000", "斤,0.5", "两,0.05", "磅,0.453592", "盎司,0.0283495", "克拉,0.0002"});
        CATS.put("温度", new String[]{"摄氏度,0", "华氏度,0", "开尔文,0"});
        CATS.put("数据", new String[]{"MB,1", "KB,0.000976563", "GB,1024", "TB,1048576", "B,0.000000953674", "Mb,0.125", "Gb,128"});
        CATS.put("速度", new String[]{"米/秒,1", "千米/时,0.277778", "英里/时,0.44704", "节,0.514444", "马赫,340.3"});
        CATS.put("时间", new String[]{"秒,1", "分钟,60", "小时,3600", "天,86400", "周,604800", "毫秒,0.001"});
    }

    static String convert(String cat, double v, String unit) {
        String[] units = CATS.get(cat);
        if (units == null) {
            for (Map.Entry<String, String[]> e : CATS.entrySet()) {
                if (cat.contains(e.getKey()) || e.getKey().contains(cat)) {
                    units = e.getValue();
                    cat = e.getKey();
                    break;
                }
            }
        }
        if (units == null) return "类别：" + TextUtils.join(" / ", CATS.keySet());
        StringBuilder sb = new StringBuilder();
        if ("温度".equals(cat)) {
            double c;
            if (unit.contains("华") || unit.toUpperCase(Locale.US).contains("F")) c = (v - 32) * 5 / 9;
            else if (unit.contains("开") || unit.toUpperCase(Locale.US).contains("K")) c = v - 273.15;
            else c = v;
            sb.append("摄氏度 ").append(Engines.fmt2(c)).append("\n");
            sb.append("华氏度 ").append(Engines.fmt2(c * 9 / 5 + 32)).append("\n");
            sb.append("开尔文 ").append(Engines.fmt2(c + 273.15));
            return sb.toString();
        }
        double factor = Double.NaN;
        for (String u : units) {
            String[] p = u.split(",");
            if (unit.equals(p[0]) || unit.isEmpty() || p[0].contains(unit)) {
                factor = Double.parseDouble(p[1]);
                break;
            }
        }
        if (Double.isNaN(factor)) factor = Double.parseDouble(units[0].split(",")[1]);
        double base = v * factor;
        for (String u : units) {
            String[] p = u.split(",");
            sb.append(p[0]).append("  ").append(Engines.fmt(base / Double.parseDouble(p[1]))).append("\n");
        }
        return sb.toString().trim();
    }
}

/** 文本处理 */
class Text2 {

    static String caseOf(String s, String how) {
        switch (how) {
            case "lower":
                return s.toLowerCase(Locale.ROOT);
            case "upper":
                return s.toUpperCase(Locale.ROOT);
            case "title":
            case "capital": {
                StringBuilder sb = new StringBuilder();
                boolean up = true;
                for (char c : s.toCharArray()) {
                    sb.append(up ? Character.toUpperCase(c) : Character.toLowerCase(c));
                    up = c == ' ' || c == '\n' || c == '\t';
                }
                return sb.toString();
            }
            case "camel":
            case "pascal":
            case "snake":
            case "kebab": {
                String[] parts = s.replaceAll("[_\\-]+", " ").replaceAll("([a-z])([A-Z])", "$1 $2").trim().split("\\s+");
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < parts.length; i++) {
                    String w = parts[i].toLowerCase(Locale.ROOT);
                    if (w.isEmpty()) continue;
                    if ("camel".equals(how) || "pascal".equals(how)) {
                        boolean cap = !"camel".equals(how) || i > 0;
                        sb.append(cap ? Character.toUpperCase(w.charAt(0)) + w.substring(1) : w);
                    } else if ("snake".equals(how)) {
                        if (sb.length() > 0) sb.append("_");
                        sb.append(w);
                    } else {
                        if (sb.length() > 0) sb.append("-");
                        sb.append(w);
                    }
                }
                return sb.toString();
            }
            default:
                return s;
        }
    }

    static String lineOps(String s, String how) {
        List<String> ls = new ArrayList<>(Arrays.asList(s.split("\n", -1)));
        switch (how) {
            case "sort":
                java.util.Collections.sort(ls);
                break;
            case "sortdesc":
                ls.sort(java.util.Collections.reverseOrder());
                break;
            case "reverse":
                java.util.Collections.reverse(ls);
                break;
            case "trim":
                ls.removeIf(l -> l.trim().isEmpty());
                break;
            case "number":
                for (int i = 0; i < ls.size(); i++) ls.set(i, (i + 1) + ". " + ls.get(i));
                break;
            case "shuffle":
                java.util.Collections.shuffle(ls, new Random());
                break;
            case "uniq":
                List<String> u = new ArrayList<>();
                for (String l : ls) if (!u.contains(l)) u.add(l);
                ls = u;
                break;
            default:
                break;
        }
        StringBuilder sb = new StringBuilder();
        for (String l : ls) sb.append(l).append("\n");
        return sb.toString().trim();
    }

    static String regex(String pattern, String text) {
        try {
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = p.matcher(text);
            StringBuilder sb = new StringBuilder();
            int n = 0;
            while (m.find() && n < 200) {
                n++;
                sb.append(n).append(". ").append(m.group()).append("\n");
            }
            if (n == 0) return "没有匹配";
            java.util.regex.Matcher m2 = p.matcher(text);
            String rep = m2.replaceAll("[$0]");
            sb.append("\n共 ").append(n).append(" 处\n替换预览：").append(rep.length() > 400 ? rep.substring(0, 400) + "…" : rep);
            return sb.toString();
        } catch (Exception e) {
            return "正则有问题：" + e.getMessage();
        }
    }

    static String diff(String text) {
        String[] parts = text.split("\n---\n", 2);
        if (parts.length < 2) return "用一行 --- 分隔两段文本";
        String[] a = parts[0].split("\n", -1), b = parts[1].split("\n", -1);
        StringBuilder sb = new StringBuilder();
        int max = Math.max(a.length, b.length), same = 0;
        for (int i = 0; i < max; i++) {
            String x = i < a.length ? a[i] : null, y = i < b.length ? b[i] : null;
            if (x != null && x.equals(y)) {
                same++;
                continue;
            }
            if (x != null) sb.append("- ").append(x).append("\n");
            if (y != null) sb.append("+ ").append(y).append("\n");
        }
        if (sb.length() == 0) return "两段完全一致";
        return sb.append("\n共 ").append(max).append(" 行，相同 ").append(same).append(" 行").toString();
    }

    static String fullHalf(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == 12288) sb.append(' ');
            else if (c > 65280 && c < 65375) sb.append((char) (c - 65248));
            else if (c == ',' || c == '.' || c == '!' || c == '?' || c == ':' || c == ';')
                sb.append((char) (c + 65248));
            else sb.append(c);
        }
        return sb.toString();
    }

    static final String[] BAD = {"傻", "蠢", "滚", "废物", "垃圾", "去死", "妈的", "fuck", "shit", "damn"};

    static String swear(String s) {
        List<String> hits = new ArrayList<>();
        String low = s.toLowerCase(Locale.ROOT);
        for (int i = 0; i < BAD.length; i++) {
            int p = low.indexOf(BAD[i]);
            if (p >= 0) hits.add(BAD[i] + " @" + p);
        }
        if (hits.isEmpty()) return "没扫到内置词库里的词\n（词库很小，只做自查参考）";
        return "发现 " + hits.size() + " 处：\n" + TextUtils.join("\n", hits);
    }

    static String markdown(String s) {
        StringBuilder sb = new StringBuilder();
        for (String line : s.split("\n", -1)) {
            String t = line.trim();
            if (t.startsWith("### ")) sb.append("◆ ").append(t.substring(4)).append("\n");
            else if (t.startsWith("## ")) sb.append("■ ").append(t.substring(3)).append("\n");
            else if (t.startsWith("# ")) sb.append("▍").append(t.substring(2)).append("\n");
            else if (t.startsWith("- ") || t.startsWith("* ")) sb.append("  • ").append(t.substring(2)).append("\n");
            else if (t.matches("^\\d+\\.\\s.*")) sb.append("  ").append(t).append("\n");
            else if (t.startsWith("> ")) sb.append("  ｜ ").append(t.substring(2)).append("\n");
            else sb.append(line.replace("**", "").replace("`", "")).append("\n");
        }
        return sb.toString().trim();
    }

    static String tableText(String s) {
        String[] rows = s.trim().split("\n");
        List<String[]> cells = new ArrayList<>();
        int cols = 0;
        for (String r : rows) {
            String[] c = r.split("[,\\t]");
            cells.add(c);
            cols = Math.max(cols, c.length);
        }
        int[] w = new int[cols];
        for (String[] c : cells)
            for (int i = 0; i < c.length; i++) w[i] = Math.max(w[i], displayWidth(c[i]));
        StringBuilder sb = new StringBuilder();
        for (String[] c : cells) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < cols; i++) {
                String v = i < c.length ? c[i].trim() : "";
                line.append(v);
                for (int k = displayWidth(v); k < w[i] + 2; k++) line.append(' ');
            }
            sb.append(line.toString().trim()).append("\n");
        }
        return sb.toString();
    }

    static int displayWidth(String s) {
        int w = 0;
        for (char c : s.toCharArray()) w += c > 0x2E80 ? 2 : 1;
        return w;
    }

    static final String[] ZH_WORDS = {"工具", "离线", "一切", "数据", "手机", "自己", "简单", "干净", "打开", "记录"};

    static String lorem(int n, String kind) {
        StringBuilder sb = new StringBuilder();
        String[] en = {"lorem", "ipsum", "dolor", "sit", "amet", "consectetur", "tempor", "labore", "magna", "aliqua"};
        Random r = new Random();
        for (int i = 0; i < n; i++) {
            if ("word".equals(kind)) {
                for (int k = 0; k < 6; k++) sb.append(en[r.nextInt(en.length)]).append(' ');
            } else {
                for (int k = 0; k < 8; k++) sb.append(ZH_WORDS[r.nextInt(ZH_WORDS.length)]);
                sb.append("。");
            }
            sb.append("\n");
        }
        return sb.toString().trim();
    }

    static String typo(String s) {
        String t = s.replaceAll("[ \\t]+", " ")
                .replaceAll(" *\n *", "\n")
                .replaceAll("\n{3,}", "\n\n")
                .replace('"', '“');
        t = t.replace("“", "“").replaceAll(",+", "，").replaceAll("\\.{3,}", "…");
        return t.trim();
    }
}

/** 编解码 */
class Codec {

    static String base(String s, String type) {
        try {
            byte[] d = s.getBytes("UTF-8");
            switch (type) {
                case "dec":
                case "decode":
                    return new String(android.util.Base64.decode(s.trim(), android.util.Base64.DEFAULT), "UTF-8");
                case "32":
                    return base32(d);
                case "58":
                    return base58(d);
                case "16":
                    return hex(d);
                default:
                    return android.util.Base64.encodeToString(d, android.util.Base64.NO_WRAP);
            }
        } catch (Throwable e) {
            return "解码失败：" + e.getMessage();
        }
    }

    static final String B32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    static final String B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";

    static String base32(byte[] in) {
        StringBuilder sb = new StringBuilder();
        int buf = 0, bits = 0;
        for (byte b : in) {
            buf = (buf << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 5) {
                sb.append(B32.charAt((buf >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) sb.append(B32.charAt((buf << (5 - bits)) & 31));
        while (sb.length() % 8 != 0) sb.append('=');
        return sb.toString();
    }

    static String base58(byte[] in) {
        java.math.BigInteger n = new java.math.BigInteger(1, in);
        StringBuilder sb = new StringBuilder();
        java.math.BigInteger b = java.math.BigInteger.valueOf(58);
        while (n.compareTo(java.math.BigInteger.ZERO) > 0) {
            java.math.BigInteger[] qr = n.divideAndRemainder(b);
            sb.append(B58.charAt(qr[1].intValue()));
            n = qr[0];
        }
        for (byte v : in) {
            if (v == 0) sb.append('1');
            else break;
        }
        return sb.reverse().toString();
    }

    static String hex(byte[] d) {
        StringBuilder sb = new StringBuilder();
        for (byte b : d) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    static byte[] unhex(String s) {
        String t = s.replaceAll("[^0-9a-fA-F]", "");
        byte[] out = new byte[t.length() / 2];
        for (int i = 0; i < out.length; i++)
            out[i] = (byte) Integer.parseInt(t.substring(i * 2, i * 2 + 2), 16);
        return out;
    }

    static String jwt(String token) {
        String t = token.trim();
        String[] parts = t.split("\\.");
        if (parts.length < 2) return "不是有效的 JWT";
        StringBuilder sb = new StringBuilder();
        sb.append("Header\n").append(prettyB64(parts[0])).append("\n\nPayload\n").append(prettyB64(parts[1]));
        sb.append("\n\n签名段 ").append(parts.length > 2 ? parts[2].length() + " 字符" : "缺失");
        return sb.toString();
    }

    static String prettyB64(String s) {
        try {
            String pad = s.replace('-', '+').replace('_', '/');
            while (pad.length() % 4 != 0) pad += "=";
            String json = new String(android.util.Base64.decode(pad, android.util.Base64.DEFAULT), "UTF-8");
            if (json.trim().startsWith("{")) return new org.json.JSONObject(json).toString(2);
            return json;
        } catch (Throwable e) {
            return s;
        }
    }

    static String ts(String s) {
        String t = s.trim();
        if (t.isEmpty()) return "填时间戳或 2026-12-13 20:00:00";
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        f.setTimeZone(TimeZone.getDefault());
        try {
            long ms;
            if (t.matches("\\d{13}")) ms = Long.parseLong(t);
            else if (t.matches("\\d+")) ms = Long.parseLong(t) * 1000;
            else {
                Date d = f.parse(t);
                ms = d.getTime();
            }
            return "秒 " + (ms / 1000) + "\n毫秒 " + ms + "\n本地 " + f.format(new Date(ms))
                    + "\nUTC " + utc(ms);
        } catch (Exception e) {
            return "看不懂这个时间";
        }
    }

    static String utc(long ms) {
        SimpleDateFormat u = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        u.setTimeZone(TimeZone.getTimeZone("UTC"));
        return u.format(new Date(ms)) + " UTC";
    }

    static String password(int len, boolean symbols) {
        String pool = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        if (symbols) pool += "!@#$%^&*-_=+";
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.max(4, Math.min(64, len)); i++) sb.append(pool.charAt(r.nextInt(pool.length())));
        return sb.toString();
    }

    static String hash(String type, byte[] data) {
        try {
            String alg = type.equalsIgnoreCase("md5") ? "MD5" : type.equalsIgnoreCase("sha1") ? "SHA-1"
                    : type.equalsIgnoreCase("sha512") ? "SHA-512" : "SHA-256";
            MessageDigest md = MessageDigest.getInstance(alg);
            md.update(data);
            return hex(md.digest());
        } catch (Exception e) {
            return "失败：" + e.getMessage();
        }
    }

    static final String[] MORSE_LETTER = {
            ".-", "-...", "-.-.", "-..", ".", "..-.", "--.", "....", "..", ".---", "-.-", ".-..", "--",
            "-.", "---", ".--.", "--.-", ".-.", "...", "-", "..-", "...-", ".--", "-..-", "-.--", "--..",
            "-----", ".----", "..---", "...--", "....-", ".....", "-....", "--...", "---..", "----."};
    static final String MORSE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    static String morse(String s, boolean decode) {
        if (!decode) {
            StringBuilder sb = new StringBuilder();
            for (char c : s.toUpperCase(Locale.ROOT).toCharArray()) {
                if (c == ' ') {
                    sb.append("/ ");
                    continue;
                }
                int i = MORSE_CHARS.indexOf(c);
                if (i >= 0) sb.append(MORSE_LETTER[i]).append(' ');
            }
            return sb.toString().trim();
        }
        StringBuilder sb = new StringBuilder();
        for (String w : s.trim().split("\\s*/\\s*|\\s{2,}")) {
            for (String code : w.trim().split("\\s+")) {
                int i = Arrays.asList(MORSE_LETTER).indexOf(code);
                sb.append(i >= 0 ? MORSE_CHARS.charAt(i) : '?');
            }
            sb.append(' ');
        }
        return sb.toString().trim();
    }

    static String charsetFix(String s) {
        try {
            byte[] raw = s.getBytes("ISO-8859-1");
            String[] cs = {"UTF-8", "GBK", "Big5", "GB18030"};
            StringBuilder sb = new StringBuilder();
            for (String c : cs) {
                try {
                    sb.append(c).append("  ").append(new String(raw, c)).append("\n");
                } catch (Throwable ignored) {
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return "先粘贴乱码文本";
        }
    }
}

/** 口令加密 */
class Crypt {

    static String aes(String text, String pass, String mode) {
        try {
            boolean enc = !(mode != null && mode.startsWith("dec"));
            if (pass.isEmpty()) return "口令不能为空";
            byte[] salt = "gunmu21salt".getBytes("UTF-8");
            SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
            byte[] key = f.generateSecret(new PBEKeySpec(pass.toCharArray(), salt, 1200, 256)).getEncoded();
            SecretKeySpec sk = new SecretKeySpec(key, "AES");
            Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
            if (enc) {
                byte[] iv = new byte[16];
                new SecureRandom().nextBytes(iv);
                c.init(Cipher.ENCRYPT_MODE, sk, new IvParameterSpec(iv));
                byte[] out = c.doFinal(text.getBytes("UTF-8"));
                byte[] all = new byte[iv.length + out.length];
                System.arraycopy(iv, 0, all, 0, iv.length);
                System.arraycopy(out, 0, all, iv.length, out.length);
                return "GUNMU1:" + android.util.Base64.encodeToString(all, android.util.Base64.NO_WRAP);
            } else {
                String t = text.trim();
                if (t.startsWith("GUNMU1:")) t = t.substring(7);
                byte[] all = android.util.Base64.decode(t, android.util.Base64.DEFAULT);
                byte[] iv = Arrays.copyOfRange(all, 0, 16);
                byte[] body = Arrays.copyOfRange(all, 16, all.length);
                c.init(Cipher.DECRYPT_MODE, sk, new IvParameterSpec(iv));
                return new String(c.doFinal(body), "UTF-8");
            }
        } catch (Throwable e) {
            return "处理失败，检查口令与内容";
        }
    }

    static String noteEnc(String pass, String text) {
        if (text.isEmpty()) return "写点内容再加密";
        return aes(text, pass, "enc");
    }
}