package com.jzh.wavewifi;

import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** 简易口令加密：PBKDF2-HMAC-SHA256 + AES/CBC/PKCS5，密文格式 GMU1:base64(salt+iv+data) */
public class Vault {

    public static final String PREFIX = "GMU1:";
    private static final int ITER = 10000;

    private static SecretKey key(String pass, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pass.toCharArray(), salt, ITER, 256);
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] k = f.generateSecret(spec).getEncoded();
        return new SecretKeySpec(k, "AES");
    }

    public static String encryptText(String text, String pass) {
        try {
            SecureRandom r = new SecureRandom();
            byte[] salt = new byte[16];
            byte[] iv = new byte[16];
            r.nextBytes(salt);
            r.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
            c.init(Cipher.ENCRYPT_MODE, key(pass, salt), new IvParameterSpec(iv));
            byte[] ct = c.doFinal(text.getBytes("UTF-8"));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(salt);
            out.write(iv);
            out.write(ct);
            return PREFIX + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    public static String decryptText(String data, String pass) {
        try {
            if (data == null) return null;
            data = data.trim();
            if (!data.startsWith(PREFIX)) return null;
            byte[] all = Base64.decode(data.substring(PREFIX.length()), Base64.NO_WRAP);
            if (all.length < 33) return null;
            byte[] salt = new byte[16];
            byte[] iv = new byte[16];
            System.arraycopy(all, 0, salt, 0, 16);
            System.arraycopy(all, 16, iv, 0, 16);
            byte[] ct = new byte[all.length - 32];
            System.arraycopy(all, 32, ct, 0, ct.length);
            Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
            c.init(Cipher.DECRYPT_MODE, key(pass, salt), new IvParameterSpec(iv));
            return new String(c.doFinal(ct), "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    /** 用同一口令走流式加密，输出 GMU1 前缀的二进制（salt+iv+密文） */
    public static void encryptStream(InputStream in, OutputStream out, String pass) throws Exception {
        SecureRandom r = new SecureRandom();
        byte[] salt = new byte[16];
        byte[] iv = new byte[16];
        r.nextBytes(salt);
        r.nextBytes(iv);
        out.write(salt);
        out.write(iv);
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.ENCRYPT_MODE, key(pass, salt), new IvParameterSpec(iv));
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            byte[] o = c.update(buf, 0, n);
            if (o != null) out.write(o);
        }
        byte[] tail = c.doFinal();
        if (tail != null) out.write(tail);
    }

    public static void decryptStream(InputStream in, OutputStream out, String pass) throws Exception {
        byte[] head = new byte[32];
        int got = 0;
        while (got < 32) {
            int n = in.read(head, got, 32 - got);
            if (n <= 0) throw new Exception("文件损坏");
            got += n;
        }
        byte[] salt = new byte[16];
        byte[] iv = new byte[16];
        System.arraycopy(head, 0, salt, 0, 16);
        System.arraycopy(head, 16, iv, 0, 16);
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.DECRYPT_MODE, key(pass, salt), new IvParameterSpec(iv));
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            byte[] o = c.update(buf, 0, n);
            if (o != null) out.write(o);
        }
        byte[] tail = c.doFinal();
        if (tail != null) out.write(tail);
    }

    public static String sha256(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
