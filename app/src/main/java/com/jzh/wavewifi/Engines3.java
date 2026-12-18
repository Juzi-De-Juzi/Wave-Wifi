package com.jzh.wavewifi;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;

import java.io.ByteArrayOutputStream;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;

/** 算子第三部分：时间、生活、开发、数据、趣味 */
public class Engines3 {

    static final String[] STEM = {"甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸"};
    static final String[] BRANCH = {"子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥"};
    static final String[] ZODIAC = {"鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪"};
    static final String[] TERMS = {"小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨", "立夏", "小满",
            "芒种", "夏至", "小暑", "大暑", "立秋", "处暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至"};
    static final int[] TERM_DAY = {5, 20, 4, 19, 5, 20, 4, 20, 5, 21, 5, 21, 7, 22, 7, 23, 7, 23, 8, 23, 7, 22, 7, 21};

    static String run(Context c, Tool2.D d, String[] v, Uri uri) throws Exception {
        String op = d.op;
        switch (op) {
            // ---------- 时间 ----------
            case "datecalc": {
                long a = parseDay(v.length > 0 ? v[0] : "");
                long b = parseDay(v.length > 1 ? v[1] : "");
                if (a == 0 || b == 0) return "格式：2026-12-13";
                long days = Math.abs(b - a) / 86400000L;
                Calendar ca = Calendar.getInstance();
                ca.setTimeInMillis(Math.min(a, b));
                String w1 = "日一二三四五六".charAt(ca.get(Calendar.DAY_OF_WEEK) - 1) + "";
                ca.setTimeInMillis(Math.max(a, b));
                String w2 = "日一二三四五六".charAt(ca.get(Calendar.DAY_OF_WEEK) - 1) + "";
                return "相差 " + days + " 天\n约 " + (days / 7) + " 周 " + (days % 7) + " 天\n"
                        + "前一个日期是周" + w1 + "，后一个是周" + w2;
            }
            case "countdown": {
                long t = parseDay(v.length > 0 ? v[0] : "");
                if (t == 0) return "格式：2027-01-01";
                long diff = (t - todayMs()) / 86400000L;
                return diff > 0 ? "还有 " + diff + " 天" : diff == 0 ? "就是今天" : "已经过去 " + (-diff) + " 天";
            }
            case "tzconv": {
                String t = v.length > 0 ? v[0] : "2026-12-13 20:00";
                String zone = v.length > 1 ? v[1] : "Tokyo";
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
                Date date;
                try {
                    date = f.parse(t);
                } catch (Exception e) {
                    return "时间格式：2026-12-13 20:00";
                }
                StringBuilder sb = new StringBuilder();
                sb.append("本地 ").append(f.format(date)).append("  ").append(zoneName(TimeZone.getDefault().getID())).append("\n");
                String[] ids = {"Asia/Shanghai", "Asia/Tokyo", "Asia/Seoul", "Asia/Singapore", "Europe/London", "Europe/Paris", "America/New_York", "America/Los_Angeles", "UTC"};
                for (String id : ids) {
                    SimpleDateFormat g = new SimpleDateFormat("MM-dd HH:mm", Locale.US);
                    g.setTimeZone(TimeZone.getTimeZone(id));
                    sb.append(zoneName(id)).append("  ").append(g.format(date)).append("\n");
                }
                if (zone.length() > 2) {
                    for (String id : TimeZone.getAvailableIDs()) {
                        if (id.toLowerCase(Locale.US).contains(zone.toLowerCase(Locale.US))) {
                            SimpleDateFormat g = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
                            g.setTimeZone(TimeZone.getTimeZone(id));
                            sb.append("\n指定 ").append(id).append("  ").append(g.format(date));
                            break;
                        }
                    }
                }
                return sb.toString();
            }
            case "lunar": {
                Calendar cal = Calendar.getInstance();
                long t = parseDay(v.length > 0 ? v[0] : "");
                if (t > 0) cal.setTimeInMillis(t);
                int y = cal.get(Calendar.YEAR);
                int idx = Math.floorMod(y - 1984, 60);
                StringBuilder sb = new StringBuilder();
                sb.append(y).append(" 年  ").append(STEM[idx % 10]).append(BRANCH[idx % 12]).append("年  属").append(ZODIAC[idx % 12]).append("\n");
                sb.append("星座 ").append(xingzuo(cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))).append("\n");
                sb.append("当年第 ").append(cal.get(Calendar.DAY_OF_YEAR)).append(" 天\n\n近期节气（近似）：\n");
                int m = cal.get(Calendar.MONTH) + 1;
                for (int k = 0; k < 3; k++) {
                    int mm = ((m - 1 + k) % 12) * 2;
                    sb.append(String.format(Locale.US, "%02d-%02d  %s\n", mm / 2 + 1, TERM_DAY[mm], TERMS[mm]));
                    sb.append(String.format(Locale.US, "%02d-%02d  %s\n", mm / 2 + 1, TERM_DAY[mm + 1], TERMS[mm + 1]));
                }
                sb.append("\n农历日期需要完整历表，本机只给干支与节气");
                return sb.toString();
            }
            case "birthday": {
                long t = parseDay(v.length > 0 ? v[0] : "");
                if (t == 0) return "格式：2008-03-14";
                Calendar b = Calendar.getInstance();
                b.setTimeInMillis(t);
                Calendar now = Calendar.getInstance();
                int age = now.get(Calendar.YEAR) - b.get(Calendar.YEAR);
                Calendar next = (Calendar) b.clone();
                next.set(Calendar.YEAR, now.get(Calendar.YEAR));
                if (next.getTimeInMillis() < todayMs()) next.add(Calendar.YEAR, 1);
                long days = (next.getTimeInMillis() - todayMs()) / 86400000L;
                return "年龄 " + age + " 岁\n下次生日 " + new SimpleDateFormat("M月d日", Locale.CHINA).format(next.getTime())
                        + "，还有 " + days + " 天\n那年将 " + (age + 1) + " 岁";
            }
            case "workhours": {
                double in = clock(v.length > 0 ? v[0] : "09:00");
                double out = clock(v.length > 1 ? v[1] : "18:00");
                double br = Engines.num(v.length > 2 ? v[2] : "1", 1);
                double h = out - in - br;
                if (h < 0) h += 24;
                return "在岗 " + Engines.fmt2(h) + " 小时\n扣休息后 " + Engines.fmt2(h)
                        + "\n按 8 小时制 " + Engines.fmt2(h / 8 * 100) + "% 出勤";
            }
            case "shift": {
                int n = (int) Math.max(1, Math.min(60, Engines.num(v.length > 0 ? v[0] : "14", 14)));
                String pattern = v.length > 1 ? v[1] : "白白夜夜休";
                StringBuilder sb = new StringBuilder("排班（").append(pattern).append("，共 ").append(n).append(" 天）\n\n");
                for (int i = 0; i < n; i++) {
                    sb.append(i + 1).append(" 日  ").append(pattern.charAt(i % pattern.length()));
                    if ((i + 1) % 5 == 0) sb.append("\n");
                    else sb.append("    ");
                }
                return sb.toString();
            }
            case "age": {
                long t = parseDay(v.length > 0 ? v[0] : "");
                if (t == 0) return "格式：2008-03-14";
                long days = (todayMs() - t) / 86400000L;
                return "已活 " + days + " 天\n约 " + (days / 365) + " 年 " + (days % 365) + " 天\n约 "
                        + Engines.fmt2(days * 24) + " 小时";
            }
            case "weeknum": {
                Calendar cal = Calendar.getInstance();
                long t = parseDay(v.length > 0 ? v[0] : "");
                if (t > 0) cal.setTimeInMillis(t);
                int week = cal.get(Calendar.WEEK_OF_YEAR);
                int dow = cal.get(Calendar.DAY_OF_WEEK);
                return "第 " + week + " 周（ISO 近似）\n今天是周" + "日一二三四五六".charAt(dow - 1)
                        + "\n本周进度 " + Engines.fmt2((dow - 1) / 7.0 * 100) + "%\n今年还剩 "
                        + (365 - cal.get(Calendar.DAY_OF_YEAR)) + " 天";
            }
            case "alarms": {
                return "闹钟组（计划表）\n\n07:00  起床\n07:40  出门\n12:30  午休\n18:30  收尾\n23:00  睡觉\n\n"
                        + "本机不直接改系统闹钟，复制时间到系统时钟即可";
            }

            // ---------- 生活 ----------
            case "calorie": {
                String food = v.length > 0 ? v[0] : "米饭";
                double g = Engines.num(v.length > 1 ? v[1] : "100", 100);
                double per = kcal(food);
                return food + " " + Engines.fmt2(g) + "g\n约 " + Engines.fmt2(per * g / 100) + " kcal"
                        + "\n（每 100g 约 " + Engines.fmt2(per) + " kcal，常用食物估算）";
            }
            case "macros": {
                double kcal = Engines.num(v.length > 0 ? v[0] : "2000", 2000);
                String type = v.length > 1 ? v[1] : "均衡";
                double p = type.contains("增") ? 0.3 : type.contains("减") ? 0.35 : 0.25;
                double f = type.contains("增") ? 0.25 : type.contains("减") ? 0.25 : 0.3;
                double ca = 1 - p - f;
                return "总热量 " + Engines.fmt2(kcal) + " kcal\n蛋白质 " + Engines.fmt2(kcal * p / 4)
                        + " g\n脂肪 " + Engines.fmt2(kcal * f / 9) + " g\n碳水 " + Engines.fmt2(kcal * ca / 4) + " g";
            }
            case "water": {
                double w = Engines.num(v.length > 0 ? v[0] : "60", 60);
                double ex = Engines.num(v.length > 1 ? v[1] : "0", 0);
                double ml = w * 33 + ex * 350;
                return "建议每天 " + Engines.fmt2(ml) + " ml\n约 " + Math.round(ml / 250) + " 杯（250ml）\n"
                        + "每小时约 " + Engines.fmt2(ml / 12) + " ml";
            }
            case "pace": {
                double km = Engines.num(v.length > 0 ? v[0] : "5", 5);
                double min = Engines.num(v.length > 1 ? v[1] : "30", 30);
                if (km <= 0) return "距离要大于 0";
                double pace = min / km;
                return "配速 " + (int) pace + "'" + String.format(Locale.US, "%02d", Math.round((pace - (int) pace) * 60))
                        + "\"/km\n速度 " + Engines.fmt2(km / min * 60) + " km/h\n"
                        + "跑 10km 预计 " + Engines.fmt2(pace * 10) + " 分钟";
            }
            case "hrzones": {
                int age = (int) Engines.num(v.length > 0 ? v[0] : "18", 18);
                int max = 220 - age;
                StringBuilder sb = new StringBuilder("最大心率约 " + max + "\n\n");
                sb.append("热身 50-60%  ").append((int) (max * .5)).append("-").append((int) (max * .6)).append("\n");
                sb.append("燃脂 60-70%  ").append((int) (max * .6)).append("-").append((int) (max * .7)).append("\n");
                sb.append("有氧 70-80%  ").append((int) (max * .7)).append("-").append((int) (max * .8)).append("\n");
                sb.append("无氧 80-90%  ").append((int) (max * .8)).append("-").append((int) (max * .9)).append("\n");
                sb.append("极限 90%+   ").append((int) (max * .9)).append("+");
                return sb.toString();
            }
            case "bmi": {
                double h = Engines.num(v.length > 0 ? v[0] : "170", 170) / 100;
                double w = Engines.num(v.length > 1 ? v[1] : "60", 60);
                if (h <= 0) return "身高要大于 0";
                double bmi = w / (h * h);
                String lv = bmi < 18.5 ? "偏瘦" : bmi < 24 ? "正常" : bmi < 28 ? "偏重" : "肥胖";
                double std = 22 * h * h;
                return String.format(Locale.US, "BMI %.1f  %s\n", bmi, lv)
                        + "标准体重约 " + Engines.fmt2(std) + " kg\n差值 " + Engines.fmt2(w - std) + " kg";
            }
            case "recipe": {
                String name = v.length > 0 ? v[0] : "红烧肉";
                double base = Engines.num(v.length > 1 ? v[1] : "2", 2);
                double want = Engines.num(v.length > 2 ? v[2] : "4", 4);
                double k = base <= 0 ? 1 : want / base;
                return name + " 从 " + Engines.fmt2(base) + " 人份 → " + Engines.fmt2(want) + " 人份\n\n"
                        + "所有用量 × " + Engines.fmt2(k) + "\n例：盐 3g → " + Engines.fmt2(3 * k)
                        + "g，油 15ml → " + Engines.fmt2(15 * k) + "ml\n火候与时间不用等比例放大";
            }
            case "caffeine": {
                String type = v.length > 0 ? v[0] : "美式";
                double ml = Engines.num(v.length > 1 ? v[1] : "300", 300);
                double mg = mg(type) * ml / 100;
                double half = type.contains("茶") ? 5 : 5.5;
                return type + " " + Engines.fmt2(ml) + "ml\n约 " + Engines.fmt2(mg) + " mg 咖啡因\n"
                        + "半衰期约 " + half + " 小时，代谢一半约 " + Engines.fmt2(mg / 2) + " mg\n"
                        + "建议睡前 8 小时就别喝了";
            }
            case "alcohol": {
                double ml = Engines.num(v.length > 0 ? v[0] : "500", 500);
                double abv = Engines.num(v.length > 1 ? v[1] : "5", 5) / 100;
                double w = Engines.num(v.length > 2 ? v[2] : "60", 60);
                double pure = ml * abv * 0.789;
                double bac = pure * 100 / (w * 0.68);
                return "纯酒精 " + Engines.fmt2(pure) + " g\n估算血液酒精 " + Engines.fmt2(bac / 10) + " ‰\n"
                        + "（粗略估算，不用于判断能否开车；喝酒不开车）";
            }

            // ---------- 开发 ----------
            case "json": {
                String s = v.length > 0 ? v[0] : "";
                if (s.trim().isEmpty()) return "粘贴 JSON";
                try {
                    Object o = new org.json.JSONTokener(s).nextValue();
                    String pretty = o instanceof org.json.JSONObject ? ((org.json.JSONObject) o).toString(2)
                            : o instanceof org.json.JSONArray ? ((org.json.JSONArray) o).toString(2) : String.valueOf(o);
                    return "格式正确\n\n" + pretty;
                } catch (Throwable e) {
                    return "解析失败：" + e.getMessage();
                }
            }
            case "yaml": {
                String s = v.length > 0 ? v[0] : "";
                if (s.trim().startsWith("{")) {
                    try {
                        return toYaml(new org.json.JSONObject(s), 0);
                    } catch (Throwable e) {
                        return "JSON 有误：" + e.getMessage();
                    }
                }
                return yamlCheck(s);
            }
            case "xml": {
                String s = v.length > 0 ? v[0] : "";
                if (s.trim().isEmpty()) return "粘贴 XML";
                StringBuilder sb = new StringBuilder();
                int depth = 0;
                for (String part : s.replace("><", ">\n<").split("\n")) {
                    String t = part.trim();
                    if (t.startsWith("</")) depth = Math.max(0, depth - 1);
                    for (int i = 0; i < depth; i++) sb.append("  ");
                    sb.append(t).append("\n");
                    if (t.startsWith("<") && !t.startsWith("</") && !t.startsWith("<?") && !t.endsWith("/>")
                            && !t.contains("</")) depth++;
                }
                return sb.toString().trim();
            }
            case "sql": {
                String s = v.length > 0 ? v[0] : "";
                String[] kw = {"select", "from", "where", "group by", "order by", "having", "limit", "join", "left join", "inner join", "on", "and", "or", "insert into", "values", "update", "set", "delete from"};
                String out = s;
                for (String k : kw) out = out.replaceAll("(?i)\\b" + k + "\\b", k.toUpperCase(Locale.ROOT));
                out = out.replaceAll("(?i)\\s+(FROM|WHERE|GROUP BY|ORDER BY|HAVING|LIMIT|JOIN|LEFT JOIN|INNER JOIN|VALUES|SET)\\s+", "\n$1 ");
                return out.trim();
            }
            case "cron": {
                String s = (v.length > 0 ? v[0] : "*/5 * * * *").trim().replaceAll("\\s+", " ");
                String[] p = s.split(" ");
                if (p.length < 5) return "5 段格式：分 时 日 月 周";
                return "分钟 " + field(p[0], 0, 59) + "\n小时 " + field(p[1], 0, 23)
                        + "\n日 " + field(p[2], 1, 31) + "\n月 " + field(p[3], 1, 12) + "\n星期 " + field(p[4], 0, 6)
                        + "\n\n" + cronSay(p);
            }
            case "http": {
                String s = v.length > 0 ? v[0] : "";
                String[] ls = s.split("\n");
                StringBuilder sb = new StringBuilder();
                sb.append("起始行 ").append(ls.length > 0 ? ls[0] : "").append("\n\n请求/响应头：\n");
                for (int i = 1; i < ls.length && i < 40; i++) {
                    String l = ls[i].trim();
                    if (l.isEmpty()) continue;
                    int k = l.indexOf(':');
                    if (k > 0) sb.append("· ").append(l.substring(0, k)).append(" → ").append(l.substring(k + 1).trim()).append("\n");
                }
                return sb.toString();
            }
            case "ua": {
                String s = v.length > 0 ? v[0] : "";
                String low = s.toLowerCase(Locale.US);
                String os = low.contains("iphone") ? "iPhone" : low.contains("ipad") ? "iPad"
                        : low.contains("android") ? "Android" : low.contains("windows") ? "Windows"
                        : low.contains("mac os") ? "macOS" : low.contains("linux") ? "Linux" : "未知";
                String br = low.contains("edg") ? "Edge" : low.contains("chrome") ? "Chrome"
                        : low.contains("safari") ? "Safari" : low.contains("firefox") ? "Firefox"
                        : low.contains("micromessenger") ? "微信内置" : "未知";
                String dev = low.contains("mobile") || low.contains("iphone") ? "手机" : "桌面";
                return "系统 " + os + "\n浏览器 " + br + "\n设备 " + dev;
            }
            case "naming": {
                String s = v.length > 0 ? v[0] : "my tool name";
                String how = v.length > 1 ? v[1] : "snake";
                return Text2.caseOf(s, how);
            }
            case "colorcode": {
                String s = (v.length > 0 ? v[0] : "#14367C").trim();
                int col;
                try {
                    col = s.startsWith("#") ? android.graphics.Color.parseColor(Engines2.normHex(s)) : android.graphics.Color.parseColor(s);
                } catch (Throwable e) {
                    return "格式 #14367C 或 rgb(20,54,124)";
                }
                float[] hsv = new float[3];
                android.graphics.Color.colorToHSV(col, hsv);
                return Engines2.hex(col) + "\nHEX " + Engines2.hex(col).substring(1).toUpperCase(Locale.US)
                        + "\nRGB " + android.graphics.Color.red(col) + ", " + android.graphics.Color.green(col) + ", " + android.graphics.Color.blue(col)
                        + "\nHSL " + Math.round(hsv[0]) + "°, " + Math.round(hsv[1] * 100) + "%, " + Math.round(hsv[2] * 100) + "%"
                        + "\nARGB " + String.format(Locale.US, "#%08X", col);
            }
            case "diff2":
                return Text2.diff(v.length > 0 ? v[0] : "");
            case "fake": {
                int n = (int) Math.max(1, Math.min(50, Engines.num(v.length > 0 ? v[0] : "5", 5)));
                StringBuilder sb = new StringBuilder();
                Random r = new Random();
                String[] xing = {"张", "李", "王", "赵", "陈", "刘", "杨", "黄"};
                String[] ming = {"子涵", "雨桐", "浩然", "思远", "若溪", "一鸣"};
                String[] city = {"杭州", "大连", "成都", "青岛", "西安", "厦门"};
                for (int i = 0; i < n; i++) {
                    sb.append(xing[r.nextInt(xing.length)]).append(ming[r.nextInt(ming.length)]).append("  ")
                            .append("138").append(10000000 + r.nextInt(89999999)).append("  ")
                            .append(city[r.nextInt(city.length)]).append("  ")
                            .append("user").append(100 + r.nextInt(900)).append("@example.com\n");
                }
                return sb.toString();
            }

            // ---------- 数据 ----------
            case "tablecalc": {
                double[] nums = numbers(v.length > 0 ? v[0] : "");
                if (nums.length == 0) return "输入一串数字，逗号或空格分隔";
                return String.format(Locale.US, "个数 %d\n最小 %s\n最大 %s\n平均 %s\n中位 %s\n标准差 %s",
                        nums.length, Engines.fmt2(minOf(nums)), Engines.fmt2(maxOf(nums)),
                        Engines.fmt2(avg(nums)), Engines.fmt2(median(nums)), Engines.fmt2(Math.sqrt(var(nums))));
            }
            case "crosstab": {
                double[] a = numbers(v.length > 0 ? v[0] : "");
                double[] b = numbers(v.length > 1 ? v[1] : "");
                if (a.length == 0 || b.length == 0) return "两行数字，分别逗号分隔";
                double sa = sum(a), sbv = sum(b);
                StringBuilder sb = new StringBuilder();
                sb.append(String.format(Locale.US, "合计 A %.2f  B %.2f  总 %.2f\n", sa, sbv, sa + sbv));
                int n = Math.min(a.length, b.length);
                sb.append("逐项对比：\n");
                for (int i = 0; i < n; i++) sb.append(i + 1).append("  ").append(Engines.fmt2(a[i])).append(" / ").append(Engines.fmt2(b[i])).append("\n");
                return sb.toString();
            }
            case "sampling": {
                double[] a = numbers(v.length > 0 ? v[0] : "");
                int k = (int) Engines.num(v.length > 1 ? v[1] : "3", 3);
                if (a.length == 0) return "输入候选数字";
                List<Double> l = new ArrayList<>();
                for (double x : a) l.add(x);
                java.util.Collections.shuffle(l, new Random());
                StringBuilder sb = new StringBuilder("随机抽 " + Math.min(k, l.size()) + " 个：\n");
                for (int i = 0; i < Math.min(k, l.size()); i++) sb.append(l.get(i)).append("\n");
                return sb.toString();
            }
            case "normal": {
                double x = Engines.num(v.length > 0 ? v[0] : "0", 0);
                double mu = Engines.num(v.length > 1 ? v[1] : "0", 0);
                double sd = Engines.num(v.length > 2 ? v[2] : "1", 1);
                if (sd <= 0) return "标准差要大于 0";
                double z = (x - mu) / sd;
                double p = 0.5 * (1 + erf(z / Math.sqrt(2)));
                return String.format(Locale.US, "Z = %.3f\n小于该值的概率 %.4f\n大于该值的概率 %.4f", z, p, 1 - p);
            }
            case "ttest": {
                double[] a = numbers(v.length > 0 ? v[0] : "");
                double[] b = numbers(v.length > 1 ? v[1] : "");
                if (a.length < 2 || b.length < 2) return "两组各至少 2 个数";
                double ma = avg(a), mb = avg(b), va = var(a), vb = var(b);
                double t = (ma - mb) / Math.sqrt(va / a.length + vb / b.length);
                return String.format(Locale.US, "均值 %.3f / %.3f\nt = %.3f\n自由度约 %d\n|t|>2 时可以认为两组差异明显（粗略判断）",
                        ma, mb, t, a.length + b.length - 2);
            }
            case "corr": {
                double[] a = numbers(v.length > 0 ? v[0] : ""), b = numbers(v.length > 1 ? v[1] : "");
                int n = Math.min(a.length, b.length);
                if (n < 2) return "两组等长数字";
                double ma = 0, mb = 0;
                for (int i = 0; i < n; i++) {
                    ma += a[i];
                    mb += b[i];
                }
                ma /= n;
                mb /= n;
                double sxy = 0, sxx = 0, syy = 0;
                for (int i = 0; i < n; i++) {
                    sxy += (a[i] - ma) * (b[i] - mb);
                    sxx += (a[i] - ma) * (a[i] - ma);
                    syy += (b[i] - mb) * (b[i] - mb);
                }
                double r = sxy / Math.sqrt(sxx * syy);
                return String.format(Locale.US, "r = %.4f\nR² = %.4f\n%s", r, r * r,
                        Math.abs(r) > .8 ? "强相关" : Math.abs(r) > .5 ? "中等相关" : Math.abs(r) > .3 ? "弱相关" : "几乎无关");
            }
            case "regress": {
                double[] y = numbers(v.length > 0 ? v[0] : ""), x = numbers(v.length > 1 ? v[1] : "");
                int n = Math.min(x.length, y.length);
                if (n < 2) return "先 Y 后 X，各一行数字";
                double sx = 0, sy = 0, sxx = 0, sxy = 0;
                for (int i = 0; i < n; i++) {
                    sx += x[i];
                    sy += y[i];
                    sxx += x[i] * x[i];
                    sxy += x[i] * y[i];
                }
                double k = (n * sxy - sx * sy) / (n * sxx - sx * sx);
                double b0 = (sy - k * sx) / n;
                return String.format(Locale.US, "y = %.4f x + %.4f\nx=10 时 y≈%.2f", k, b0, k * 10 + b0);
            }
            case "growth": {
                double p0 = Engines.num(v.length > 0 ? v[0] : "1000", 1000);
                double rate = Engines.num(v.length > 1 ? v[1] : "10", 10) / 100;
                int n = (int) Engines.num(v.length > 2 ? v[2] : "12", 12);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i <= n; i++) {
                    sb.append(i).append(" 期  ").append(Engines.fmt2(p0 * Math.pow(1 + rate, i))).append("\n");
                }
                return sb.toString();
            }
            case "clean": {
                String s = v.length > 0 ? v[0] : "";
                String out = s.replaceAll("[ \\t]+$", "").replaceAll("(?m)^[ \\t]+", "")
                        .replaceAll("[\\x{200B}-\\x{200D}\\x{FEFF}]", "")
                        .replaceAll("\\n{3,}", "\n\n").trim();
                return "去掉了行首尾空白、零宽字符、多余空行\n\n" + out;
            }
            case "dummy": {
                int cols = (int) Engines.num(v.length > 0 ? v[0] : "3", 3);
                int rows = (int) Engines.num(v.length > 1 ? v[1] : "5", 5);
                Random r = new Random();
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < rows; i++) {
                    for (int j = 0; j < cols; j++) sb.append(10 + r.nextInt(90));
                    sb.append("\n");
                }
                return sb.toString();
            }
            case "hist": {
                double[] a = numbers(v.length > 0 ? v[0] : "");
                if (a.length == 0) return "输入数字做直方图";
                double min = a[0], max = a[0];
                for (double x : a) {
                    min = Math.min(min, x);
                    max = Math.max(max, x);
                }
                if (max == min) return "所有值一样";
                int bins = 8;
                int[] cnt = new int[bins];
                for (double x : a) cnt[Math.min(bins - 1, (int) ((x - min) / (max - min) * bins))]++;
                int top = 0;
                for (int k : cnt) top = Math.max(top, k);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < bins; i++) {
                    double lo = min + (max - min) * i / bins;
                    sb.append(String.format(Locale.US, "%7.1f ", lo));
                    for (int k = 0; k < cnt[i] * 20 / Math.max(1, top); k++) sb.append("█");
                    sb.append(" ").append(cnt[i]).append("\n");
                }
                return sb.toString();
            }
            case "lottery": {
                String names = v.length > 0 ? v[0] : "";
                String[] ns = names.split("[,，\\s]+");
                int k = (int) Engines.num(v.length > 1 ? v[1] : "1", 1);
                List<String> l = new ArrayList<>(Arrays.asList(ns));
                l.removeIf(String::isEmpty);
                if (l.isEmpty()) return "输入候选名单";
                java.util.Collections.shuffle(l, new Random());
                StringBuilder sb = new StringBuilder("中奖：\n");
                for (int i = 0; i < Math.min(k, l.size()); i++) sb.append("🏆 ").append(l.get(i)).append("\n");
                return sb.toString();
            }
            case "groupshuffle": {
                String names = v.length > 0 ? v[0] : "";
                int g = (int) Math.max(1, Engines.num(v.length > 1 ? v[1] : "2", 2));
                String[] ns = names.split("[,，\\s]+");
                List<String> l = new ArrayList<>();
                for (String n : ns) if (!n.isEmpty()) l.add(n);
                if (l.isEmpty()) return "输入名单";
                java.util.Collections.shuffle(l, new Random());
                List<List<String>> gs = new ArrayList<>();
                for (int i = 0; i < g; i++) gs.add(new ArrayList<>());
                for (int i = 0; i < l.size(); i++) gs.get(i % g).add(l.get(i));
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < g; i++)
                    sb.append("第 ").append(i + 1).append(" 组：").append(android.text.TextUtils.join("、", gs.get(i))).append("\n");
                return sb.toString();
            }
            case "roster": {
                String names = v.length > 0 ? v[0] : "";
                String[] ns = names.split("[,，\\s]+");
                int days = (int) Math.max(1, Math.min(31, Engines.num(v.length > 1 ? v[1] : "7", 7)));
                List<String> l = new ArrayList<>();
                for (String n : ns) if (!n.isEmpty()) l.add(n);
                if (l.isEmpty()) return "输入名单";
                StringBuilder sb = new StringBuilder("轮值表：\n");
                for (int i = 0; i < days; i++) sb.append("第 ").append(i + 1).append(" 天  ").append(l.get(i % l.size())).append("\n");
                return sb.toString();
            }
            case "mask": {
                String s = v.length > 0 ? v[0] : "";
                String out = s.replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2")
                        .replaceAll("([A-Za-z0-9]{2})[A-Za-z0-9]{4,}(@[A-Za-z0-9.]+)", "$1****$2")
                        .replaceAll("([\\u4e00-\\u9fa5])[\\u4e00-\\u9fa5]{1,2}", "$1**");
                return out;
            }

            // ---------- 趣味 ----------
            case "holiday": {
                long t = todayMs();
                Calendar now = Calendar.getInstance();
                int y = now.get(Calendar.YEAR);
                int[][] days = {{1, 1}, {5, 1}, {10, 1}};
                String[] nm = {"元旦", "劳动节", "国庆"};
                StringBuilder sb = new StringBuilder("固定假期倒计时：\n\n");
                for (int i = 0; i < days.length; i++) {
                    Calendar h = Calendar.getInstance();
                    h.set(y, days[i][0] - 1, days[i][1], 0, 0, 0);
                    if (h.getTimeInMillis() < t) h.add(Calendar.YEAR, 1);
                    sb.append(nm[i]).append("  还有 ").append((h.getTimeInMillis() - t) / 86400000L).append(" 天\n");
                }
                int dow = now.get(Calendar.DAY_OF_WEEK);
                int toWeekend = (6 - dow + 7) % 7;
                sb.append("\n距离周末 ").append(toWeekend == 0 ? "就是明天" : toWeekend + " 天");
                return sb.toString();
            }
            case "eat": {
                String[] foods = {"麻辣烫", "螺蛳粉", "黄焖鸡", "兰州拉面", "饺子", "寿司", "汉堡", "炒饭", "火锅", "烤肉", "酸菜鱼", "煲仔饭", "米线", "沙拉"};
                Random r = new Random();
                return "今天就吃：\n\n🍜 " + foods[r.nextInt(foods.length)]
                        + "\n\n备选：" + foods[r.nextInt(foods.length)] + "、" + foods[r.nextInt(foods.length)];
            }
            case "namegen": {
                Random r = new Random();
                String[] a = {"星", "云", "木", "青", "远", "清", "南", "白", "初", "拾"};
                String[] b = {"屿", "禾", "野", "川", "舟", "年", "光", "知", "言", "迟"};
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 8; i++) sb.append(a[r.nextInt(a.length)]).append(b[r.nextInt(b.length)]).append("\n");
                return sb.toString();
            }
            case "namescore": {
                String n = v.length > 0 ? v[0] : "Wave";
                int score = 60;
                for (char ch : n.toCharArray()) score += (ch % 7);
                score = Math.min(99, score);
                return n + "\n\n评分 " + score + " / 100\n笔画感 " + (n.length() * 7 % 20 + 60)
                        + "\n读音顺口度 " + (n.length() == 2 ? "好" : "一般") + "\n（娱乐向打分）";
            }
            case "dailycard": {
                String[] cards = {"今天适合把一件小事做完", "慢一点也算在前进", "先做五分钟，剩下的会自己接上", "别用别人的速度量自己的路", "今天的好运在细节里", "把手机放下十分钟，脑子会谢谢你"};
                Random r = new Random();
                Calendar cal = Calendar.getInstance();
                int idx = (cal.get(Calendar.DAY_OF_YEAR) + r.nextInt(3)) % cards.length;
                return "今日一签\n\n「" + cards[idx] + "」\n\n" + new SimpleDateFormat("M月d日", Locale.CHINA).format(new Date());
            }
            case "jokes": {
                String[] j = {"为什么程序员分不清万圣节和圣诞节？因为 Oct 31 == Dec 25",
                        "我跟朋友说我减肥了，他说看不出，我说我减的是内存",
                        "手机说它冷，我说那你关机啊，它说那我就不冷了，也没电了",
                        "为什么Wave 工具箱不用联网？因为它社恐",
                        "闹钟是我一天里唯一听话的东西"};
                return j[new Random().nextInt(j.length)];
            }
            case "danmaku": {
                String txt = v.length > 0 ? v[0] : "Wave 2.1";
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 6; i++) {
                    StringBuilder line = new StringBuilder();
                    for (int k = 0; k < i * 4; k++) line.append("　");
                    sb.append(line).append(txt).append("\n\n");
                }
                return sb.toString();
            }
            case "transcript": {
                String s = v.length > 0 ? v[0] : "";
                if (s.trim().isEmpty()) return "本机不内置语音识别，先把录音里的内容打成文字粘进来，这里给你排成时间轴稿";
                String[] ls = s.split("\n");
                StringBuilder sb = new StringBuilder();
                int t = 0;
                for (String line : ls) {
                    if (line.trim().isEmpty()) continue;
                    int words = Math.max(6, line.replaceAll("\\s", "").length() / 3);
                    sb.append(String.format(Locale.US, "[%02d:%02d] ", t / 60, t % 60)).append(line.trim()).append("\n");
                    t += Math.max(2, words / 3);
                }
                return sb.toString();
            }
            case "pixelavatar": {
                int n = 10;
                int[] pal = {0xFF14367C, 0xFF5C86DC, 0xFFB23A3A, 0xFF2E7D32, 0xFFED8B00, 0xFF8E5BD9, 0xFF1B1B1F};
                int fg = pal[new Random().nextInt(pal.length)];
                int bg = 0xFFF3F6FD;
                Bitmap bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
                Random r = new Random();
                for (int x = 0; x < n / 2; x++)
                    for (int y = 0; y < n; y++) {
                        boolean on = r.nextBoolean();
                        bmp.setPixel(x, y, on ? fg : bg);
                        bmp.setPixel(n - 1 - x, y, on ? fg : bg);
                    }
                Bitmap big = Bitmap.createScaledBitmap(bmp, n * 24, n * 24, false);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                big.compress(Bitmap.CompressFormat.PNG, 100, bo);
                return "像素头像已生成\n" + U.saveBytes(c, bo.toByteArray(), U.name("wave_avatar", ".png"), "image/png");
            }
            case "noise": {
                return "白噪音（30 秒 WAV，已生成到下载目录）\n\n" + Noise.make(c, v.length > 0 ? v[0] : "rain");
            }
            default:
                return null;
        }
    }

    // ---------------- 静态资料表 ----------------
    static String table(String op) {
        switch (op) {
            case "worldclock": {
                StringBuilder sb = new StringBuilder();
                String[] ids = {"Asia/Shanghai", "Asia/Tokyo", "Asia/Seoul", "Asia/Singapore", "Europe/London", "Europe/Paris", "America/New_York", "America/Los_Angeles", "Australia/Sydney", "UTC"};
                for (String id : ids) {
                    SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.US);
                    f.setTimeZone(TimeZone.getTimeZone(id));
                    sb.append(zoneName(id)).append("|").append(f.format(new Date())).append("|").append(id).append("\n");
                }
                return sb.toString();
            }
            case "regexcheat":
                return "数字|\\d+|匹配整数\n小数|\\d+\\.\\d+|小数\n中文|[\\u4e00-\\u9fa5]+|中文串\n邮箱|[\\w.+-]+@[\\w-]+\\.[\\w.]+|邮箱\n网址|https?://[^\\s]+|链接\n手机号|1[3-9]\\d{9}|国内手机\n身份证|\\d{17}[\\dXx]|18 位\n空白|\\s+|空格换行\n行首|^|行开始\n行尾|$|行结束\n非贪婪|.*?|最短匹配\n分组|(abc)+|重复组";
            case "mime":
                return "json|application/json|数据\ntxt|text/plain|文本\nhtml|text/html|网页\ncss|text/css|样式\njs|text/javascript|脚本\npng|image/png|图片\njpg|image/jpeg|图片\nwebp|image/webp|图片\ngif|image/gif|动图\nsvg|image/svg+xml|矢量\nmp3|audio/mpeg|音频\nm4a|audio/mp4|音频\nmp4|video/mp4|视频\npdf|application/pdf|文档\nzip|application/zip|压缩\napk|application/vnd.android.package-archive|安装包\nwoff2|font/woff2|字体\nttf|font/ttf|字体";
            case "ports":
                return "20/21|FTP|文件传输\n22|SSH|远程登录\n23|Telnet|明文远程\n25|SMTP|发信\n53|DNS|域名解析\n80|HTTP|网页\n110|POP3|收信\n143|IMAP|收信\n443|HTTPS|加密网页\n445|SMB|共享\n1433|SQL Server|数据库\n1521|Oracle|数据库\n3306|MySQL|数据库\n3389|RDP|远程桌面\n5432|PostgreSQL|数据库\n6379|Redis|缓存\n8080|HTTP 备用|代理/服务\n8443|HTTPS 备用|管理台\n27017|MongoDB|数据库";
            case "git":
                return "git status|看当前改动\ngit add -A|全部加入暂存\ngit commit -m \"msg\"|提交\ngit log --oneline|简洁历史\ngit diff|看差异\ngit checkout -b feat|新建分支\ngit switch main|切分支\ngit merge feat|合并\ngit rebase main|变基\ngit remote -v|看远端\ngit push -u origin main|首次推送\ngit pull --rebase|拉取并变基\ngit stash|暂存改动\ngit tag v2.1|打标签\ngit reset --soft HEAD~1|撤销提交保留改动";
            case "sizes":
                return "A4|210×297 mm|打印/文档\nA3|297×420 mm|海报\nA5|148×210 mm|小册子\n名片|90×54 mm|国内常用\n1寸照|25×35 mm|证件照\n2寸照|35×49 mm|证件照\n小2寸|33×48 mm|护照\n3:4|1080×1440 px|手机竖图\n9:16|1080×1920 px|短视频\n1:1|1080×1080 px|方图\n16:9|1920×1080 px|横屏\n公众号头图|900×383 px|封面";
            case "idphoto":
                return "一寸|25×35mm|295×413px|常用证件\n二寸|35×49mm|413×579px|常用证件\n小一寸|22×32mm|260×378px|学生证\n小二寸|33×48mm|390×567px|护照\n大一寸|33×48mm|390×567px|签证\n港澳通行证|33×48mm|390×567px|通行证\n赴美签证|51×51mm|600×600px|美国\n日本签证|45×45mm|531×531px|日本\n驾照|22×32mm|260×378px|驾照";
            default:
                return "";
        }
    }

    static String zoneName(String id) {
        String s = id.substring(id.lastIndexOf('/') + 1).replace('_', ' ');
        switch (id) {
            case "Asia/Shanghai":
                return "北京";
            case "Asia/Tokyo":
                return "东京";
            case "Asia/Seoul":
                return "首尔";
            case "Asia/Singapore":
                return "新加坡";
            case "Europe/London":
                return "伦敦";
            case "Europe/Paris":
                return "巴黎";
            case "America/New_York":
                return "纽约";
            case "America/Los_Angeles":
                return "洛杉矶";
            case "Australia/Sydney":
                return "悉尼";
            case "UTC":
                return "UTC";
            default:
                return s;
        }
    }

    static long todayMs() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static long parseDay(String s) {
        String t = s.trim().replace("/", "-").replace("年", "-").replace("月", "-").replace("日", "");
        String[] p = t.split("-");
        try {
            if (p.length < 3) return 0;
            Calendar c = Calendar.getInstance();
            c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 0, 0, 0);
            c.set(Calendar.MILLISECOND, 0);
            return c.getTimeInMillis();
        } catch (Throwable e) {
            return 0;
        }
    }

    static double clock(String s) {
        try {
            String[] p = s.trim().split(":");
            return Integer.parseInt(p[0]) + (p.length > 1 ? Integer.parseInt(p[1]) / 60.0 : 0);
        } catch (Throwable e) {
            return 0;
        }
    }

    static String xingzuo(int m, int d) {
        int[] edge = {20, 19, 21, 20, 21, 22, 23, 23, 23, 24, 23, 22};
        String[] name = {"摩羯", "水瓶", "双鱼", "白羊", "金牛", "双子", "巨蟹", "狮子", "处女", "天秤", "天蝎", "射手", "摩羯"};
        return name[d < edge[m - 1] ? m - 1 : m] + "座";
    }

    static double kcal(String f) {
        String[][] t = {{"米饭", "116"}, {"面条", "110"}, {"馒头", "223"}, {"鸡蛋", "144"}, {"鸡胸", "133"}, {"牛肉", "125"},
                {"猪肉", "395"}, {"鱼", "100"}, {"牛奶", "54"}, {"豆浆", "31"}, {"苹果", "53"}, {"香蕉", "93"},
                {"可乐", "43"}, {"薯条", "312"}, {"汉堡", "295"}, {"面包", "312"}, {"酸奶", "72"}, {"坚果", "600"},
                {"油条", "388"}, {"粥", "46"}, {"包子", "227"}, {"饺子", "240"}, {"沙拉", "80"}, {"巧克力", "546"}};
        for (String[] p : t) if (f.contains(p[0])) return Double.parseDouble(p[1]);
        return 150;
    }

    static double mg(String t) {
        if (t.contains("美式") || t.contains("americano")) return 60;
        if (t.contains("拿铁") || t.contains("latte")) return 40;
        if (t.contains("速溶")) return 50;
        if (t.contains("茶")) return 25;
        if (t.contains("可乐")) return 10;
        return 40;
    }

    static String field(String s, int min, int max) {
        if (s.equals("*")) return "每" + (max == 59 ? "分钟" : max == 23 ? "小时" : "个");
        if (s.startsWith("*/")) return "每 " + s.substring(2) + " ";
        if (s.contains(",")) return s.replace(",", " / ");
        if (s.contains("-")) return s.replace("-", " 到 ");
        return s;
    }

    static String cronSay(String[] p) {
        StringBuilder sb = new StringBuilder("意思：");
        sb.append("分钟 ").append(p[0].equals("*") ? "每分钟" : p[0]);
        sb.append("，小时 ").append(p[1].equals("*") ? "每小时" : p[1]);
        sb.append("，日 ").append(p[2].equals("*") ? "每天" : p[2]);
        sb.append("，月 ").append(p[3].equals("*") ? "每月" : p[3]);
        sb.append("，周 ").append(p[4].equals("*") ? "不限" : p[4]);
        return sb.toString();
    }

    static String toYaml(org.json.JSONObject o, int ind) {
        StringBuilder sb = new StringBuilder();
        String pad = "  ".repeat(ind);
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            String k = it.next();
            Object v = o.opt(k);
            if (v instanceof org.json.JSONObject) {
                sb.append(pad).append(k).append(":\n").append(toYaml((org.json.JSONObject) v, ind + 1));
            } else if (v instanceof org.json.JSONArray) {
                sb.append(pad).append(k).append(":\n");
                org.json.JSONArray a = (org.json.JSONArray) v;
                for (int i = 0; i < a.length(); i++) sb.append(pad).append("  - ").append(a.opt(i)).append("\n");
            } else {
                sb.append(pad).append(k).append(": ").append(v).append("\n");
            }
        }
        return sb.toString();
    }

    static String yamlCheck(String s) {
        int n = 0;
        StringBuilder sb = new StringBuilder("YAML 缩进检查：\n");
        for (String line : s.split("\n")) {
            if (line.trim().isEmpty() || line.trim().startsWith("#")) continue;
            int sp = line.length() - line.replaceAll("^ +", "").length();
            if (sp % 2 != 0) sb.append("第 ").append(n + 1).append(" 行缩进不是偶数：").append(line.trim()).append("\n");
            if (line.contains(":") && !line.trim().startsWith("-")) {
                sb.append("键 ").append(line.trim().split(":")[0]);
                sb.append(line.trim().endsWith(":") ? " （块）\n" : " = " + line.substring(line.indexOf(':') + 1).trim() + "\n");
            } else if (line.trim().startsWith("-")) {
                sb.append("列表项 ").append(line.trim().substring(1).trim()).append("\n");
            }
            n++;
        }
        sb.append("\n共 ").append(n).append(" 行有效内容");
        return sb.toString();
    }

    static double[] numbers(String s) {
        String[] p = s.split("[,\\s;，、]+");
        List<Double> l = new ArrayList<>();
        for (String x : p) {
            try {
                l.add(Double.parseDouble(x));
            } catch (Throwable ignored) {
            }
        }
        double[] out = new double[l.size()];
        for (int i = 0; i < out.length; i++) out[i] = l.get(i);
        return out;
    }

    static double minOf(double[] a) {
        double m = a[0];
        for (double x : a) m = Math.min(m, x);
        return m;
    }

    static double maxOf(double[] a) {
        double m = a[0];
        for (double x : a) m = Math.max(m, x);
        return m;
    }

    static double median(double[] a) {
        double[] c = a.clone();
        java.util.Arrays.sort(c);
        int n = c.length;
        return n % 2 == 1 ? c[n / 2] : (c[n / 2 - 1] + c[n / 2]) / 2;
    }

    static double sum(double[] a) {
        double s = 0;
        for (double x : a) s += x;
        return s;
    }

    static double avg(double[] a) {
        return a.length == 0 ? 0 : sum(a) / a.length;
    }

    static double var(double[] a) {
        double m = avg(a), s = 0;
        for (double x : a) s += (x - m) * (x - m);
        return a.length < 2 ? 0 : s / (a.length - 1);
    }

    static double erf(double x) {
        double t = 1 / (1 + 0.3275911 * Math.abs(x));
        double y = 1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * Math.exp(-x * x);
        return x >= 0 ? y : -y;
    }

    static class Noise {
        static String make(Context c, String kind) {
            int rate = 22050, sec = 30;
            int n = rate * sec;
            byte[] pcm = new byte[n * 2];
            Random r = new Random();
            double last = 0;
            for (int i = 0; i < n; i++) {
                double white = r.nextDouble() * 2 - 1;
                double v;
                if (kind.contains("brown") || kind.contains("棕")) {
                    last = (last + 0.02 * white) / 1.02;
                    v = last * 3.5;
                } else if (kind.contains("rain") || kind.contains("雨")) {
                    last = 0.96 * last + 0.04 * white;
                    v = last * 2.2 + white * 0.05;
                } else {
                    v = white * 0.35;
                }
                short s = (short) (Math.max(-1, Math.min(1, v)) * 12000);
                pcm[i * 2] = (byte) (s & 0xFF);
                pcm[i * 2 + 1] = (byte) ((s >> 8) & 0xFF);
            }
            byte[] wav = Wav.wrap(pcm, rate);
            return U.saveBytes(c, wav, U.name("wave_noise", ".wav"), "audio/wav");
        }
    }

    static class Wav {
        static byte[] wrap(byte[] pcm, int rate) {
            byte[] h = new byte[44];
            int len = pcm.length;
            write(h, 0, "RIFF");
            writeInt(h, 4, 36 + len);
            write(h, 8, "WAVE");
            write(h, 12, "fmt ");
            writeInt(h, 16, 16);
            h[20] = 1;
            h[22] = 1;
            writeInt(h, 24, rate);
            writeInt(h, 28, rate * 2);
            h[32] = 2;
            h[34] = 16;
            write(h, 36, "data");
            writeInt(h, 40, len);
            byte[] out = new byte[44 + len];
            System.arraycopy(h, 0, out, 0, 44);
            System.arraycopy(pcm, 0, out, 44, len);
            return out;
        }

        static void write(byte[] b, int off, String s) {
            for (int i = 0; i < s.length(); i++) b[off + i] = (byte) s.charAt(i);
        }

        static void writeInt(byte[] b, int off, int v) {
            b[off] = (byte) (v & 0xFF);
            b[off + 1] = (byte) ((v >> 8) & 0xFF);
            b[off + 2] = (byte) ((v >> 16) & 0xFF);
            b[off + 3] = (byte) ((v >> 24) & 0xFF);
        }
    }
}