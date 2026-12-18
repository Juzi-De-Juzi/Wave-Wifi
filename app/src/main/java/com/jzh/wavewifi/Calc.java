package com.jzh.wavewifi;

import java.math.BigInteger;
import java.util.Locale;

/** 表达式求值：普通四则、函数、阶乘；另含大整数与分数 */
public class Calc {

    private final String s;
    private int i = 0;

    private Calc(String s) {
        this.s = s.replace("×", "*").replace("÷", "/").replace("−", "-").replace(" ", "");
    }

    public static double eval(String exp) {
        return new Calc(exp).expr();
    }

    private double expr() {
        double v = term();
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '+') {
                i++;
                v += term();
            } else if (c == '-') {
                i++;
                v -= term();
            } else break;
        }
        return v;
    }

    private double term() {
        double v = factor();
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '*') {
                i++;
                v *= factor();
            } else if (c == '/') {
                i++;
                v /= factor();
            } else if (c == '%') {
                i++;
                v %= factor();
            } else break;
        }
        return v;
    }

    private double factor() {
        double v = unary();
        if (i < s.length() && s.charAt(i) == '^') {
            i++;
            v = Math.pow(v, factor());
        }
        return v;
    }

    private double unary() {
        if (i < s.length() && s.charAt(i) == '-') {
            i++;
            return -unary();
        }
        if (i < s.length() && s.charAt(i) == '+') {
            i++;
            return unary();
        }
        return atom();
    }

    private double atom() {
        if (i >= s.length()) return 0;
        char c = s.charAt(i);
        if (c == '(') {
            i++;
            double v = expr();
            if (i < s.length() && s.charAt(i) == ')') i++;
            return v;
        }
        if (Character.isDigit(c) || c == '.') {
            int st = i;
            while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
            double v = Double.parseDouble(s.substring(st, i));
            if (i < s.length() && s.charAt(i) == '!') {
                i++;
                return fact((int) v);
            }
            return v;
        }
        int st = i;
        while (i < s.length() && Character.isLetter(s.charAt(i))) i++;
        String name = s.substring(st, i).toLowerCase(Locale.US);
        if (name.isEmpty()) {
            i++;
            return 0;
        }
        if (name.equals("pi")) return Math.PI;
        if (name.equals("e")) return Math.E;
        double arg = atom();
        switch (name) {
            case "sin": return Math.sin(arg);
            case "cos": return Math.cos(arg);
            case "tan": return Math.tan(arg);
            case "asin": return Math.asin(arg);
            case "acos": return Math.acos(arg);
            case "atan": return Math.atan(arg);
            case "sqrt": return Math.sqrt(arg);
            case "cbrt": return Math.cbrt(arg);
            case "abs": return Math.abs(arg);
            case "ln": return Math.log(arg);
            case "log": return Math.log10(arg);
            case "exp": return Math.exp(arg);
            case "round": return Math.round(arg);
            case "floor": return Math.floor(arg);
            case "ceil": return Math.ceil(arg);
            default: return arg;
        }
    }

    private static double fact(int n) {
        if (n < 0 || n > 170) return Double.NaN;
        double r = 1;
        for (int k = 2; k <= n; k++) r *= k;
        return r;
    }

    /** 大整数：支持 + - * ^ 与括号 */
    public static String bigEval(String exp) {
        try {
            BigExpr b = new BigExpr(exp.replace(" ", ""));
            BigInteger r = b.expr();
            return "= " + r.toString();
        } catch (Throwable e) {
            return "只支持大整数 + - * ^ 与括号";
        }
    }

    private static class BigExpr {
        String s;
        int i = 0;

        BigExpr(String s) {
            this.s = s;
        }

        BigInteger expr() {
            BigInteger v = term();
            while (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
                char c = s.charAt(i++);
                BigInteger r = term();
                v = c == '+' ? v.add(r) : v.subtract(r);
            }
            return v;
        }

        BigInteger term() {
            BigInteger v = pow();
            while (i < s.length() && s.charAt(i) == '*') {
                i++;
                v = v.multiply(pow());
            }
            return v;
        }

        BigInteger pow() {
            BigInteger base = atom();
            if (i < s.length() && s.charAt(i) == '^') {
                i++;
                int e = atom().intValue();
                return base.pow(Math.max(0, Math.min(9999, e)));
            }
            return base;
        }

        BigInteger atom() {
            if (i < s.length() && s.charAt(i) == '(') {
                i++;
                BigInteger v = expr();
                if (i < s.length() && s.charAt(i) == ')') i++;
                return v;
            }
            int st = i;
            while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
            return new BigInteger(s.substring(st, i));
        }
    }

    /** 分数运算，如 1/3+1/6、2/5*3/7、1/2-1/3 */
    public static String fraction(String exp) {
        String e = exp.replace(" ", "").replace("＋", "+").replace("－", "-").replace("×", "*").replace("÷", "/");
        char op = 0;
        int k = -1;
        for (int j = 1; j < e.length(); j++) {
            char c = e.charAt(j);
            if (c == '+' || c == '-') {
                op = c;
                k = j;
                break;
            }
        }
        if (k < 0) {
            for (int j = 3; j < e.length(); j++) {
                if (e.charAt(j) == '*') {
                    op = '*';
                    k = j;
                    break;
                }
            }
        }
        if (k < 0) {
            int cnt = 0;
            for (int j = 0; j < e.length(); j++) {
                if (e.charAt(j) == '/' && ++cnt == 3) {
                    op = '/';
                    k = j;
                    break;
                }
            }
        }
        try {
            if (k < 0) {
                int[] f = frac(e);
                String one = f[1] == 1 ? String.valueOf(f[0]) : f[0] + "/" + f[1];
                return one + " = " + Engines.fmt((double) f[0] / f[1]);
            }
            int[] a = frac(e.substring(0, k));
            int[] b = frac(e.substring(k + 1));
            int num, den;
            switch (op) {
                case '+':
                    num = a[0] * b[1] + b[0] * a[1];
                    den = a[1] * b[1];
                    break;
                case '-':
                    num = a[0] * b[1] - b[0] * a[1];
                    den = a[1] * b[1];
                    break;
                case '*':
                    num = a[0] * b[0];
                    den = a[1] * b[1];
                    break;
                default:
                    num = a[0] * b[1];
                    den = a[1] * b[0];
                    break;
            }
            int g = gcd(Math.abs(num), Math.abs(den));
            if (g == 0) g = 1;
            num /= g;
            den /= g;
            String out = den == 1 ? String.valueOf(num) : num + "/" + den;
            return out + " = " + Engines.fmt((double) num / den);
        } catch (Throwable t) {
            return "格式：1/3+1/6";
        }
    }

    private static int[] frac(String s) {
        int p = s.indexOf('/');
        if (p < 0) return new int[]{Integer.parseInt(s), 1};
        return new int[]{Integer.parseInt(s.substring(0, p)), Integer.parseInt(s.substring(p + 1))};
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        return a;
    }
}