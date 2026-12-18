package com.jzh.wavewifi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Random;

/**
 * GitHub Contents API 图床上传。
 * 在子线程调用 {@link #upload}，返回图片的 raw 链接。
 */
public final class ImgUploader {

    private ImgUploader() {}

    /** 上传压缩后的图片字节，返回 raw 链接；失败抛异常。阻塞调用方线程。 */
    public static String upload(byte[] data, String ext) throws Exception {
        if (Config.IMG_TOKEN.isEmpty()) throw new Exception("图床 token 未配置");

        String path = Config.IMG_DIR + "/" + fileName(ext);
        String api = "https://api.github.com/repos/" + Config.OWNER + "/"
                + Config.IMG_REPO + "/contents/" + path;
        String b64 = android.util.Base64.encodeToString(data, android.util.Base64.NO_WRAP);
        String body = "{\"message\":\"add image\",\"branch\":\"" + Config.IMG_BRANCH
                + "\",\"content\":\"" + b64 + "\"}";

        HttpURLConnection c = (HttpURLConnection) new URL(api).openConnection();
        c.setRequestMethod("PUT");
        c.setRequestProperty("Authorization", "token " + Config.IMG_TOKEN);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("Content-Type", "application/json");
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setDoOutput(true);
        try (OutputStream os = c.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }

        int code = c.getResponseCode();
        InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        String resp = read(in);
        c.disconnect();

        if (code == 401 || code == 403) throw new Exception("token 无效或无写权限（HTTP " + code + "）");
        if (code == 404) throw new Exception("图床仓库不存在：" + Config.IMG_REPO);
        if (code == 422) throw new Exception("文件已存在或格式不支持（HTTP 422）");
        if (code < 200 || code >= 300) throw new Exception("上传失败 HTTP " + code);

        String download = null;
        try {
            Object o = Json.parse(resp);
            if (o instanceof Map) {
                Object content = ((Map<?, ?>) o).get("content");
                if (content instanceof Map) {
                    Object du = ((Map<?, ?>) content).get("download_url");
                    if (du != null) download = du.toString();
                }
            }
        } catch (Exception ignored) {
        }
        if (download == null || download.isEmpty()) {
            download = "https://raw.githubusercontent.com/" + Config.OWNER + "/"
                    + Config.IMG_REPO + "/" + Config.IMG_BRANCH + "/" + path;
        }
        return download;
    }

    private static String fileName(String ext) {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        Random r = new Random();
        for (int i = 0; i < 6; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return System.currentTimeMillis() + "-" + sb + "." + ext;
    }

    private static String read(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
}
