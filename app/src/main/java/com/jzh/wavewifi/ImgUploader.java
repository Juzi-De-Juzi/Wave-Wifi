package com.jzh.wavewifi;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 免 token 图床上传（v0.2 Beta）。
 *
 * 不再依赖 GitHub 仓库与个人访问令牌，依次尝试多个公开图床，
 * 第一个拿到图片直链就返回；全部失败时把每个站点的失败原因汇总抛出，
 * 方便在界面上直接看出是网络问题还是某一站点自身不可用。
 *
 * 必须放在子线程调用，内部是阻塞式 HTTP。
 */
public final class ImgUploader {

    private ImgUploader() {}

    /** 上传成功的结果：图片直链 + 命中的图床名（用于在界面上显示来源）。 */
    public static final class Result {
        public final String url;
        public final String host;

        Result(String url, String host) {
            this.url = url;
            this.host = host;
        }
    }

    private static final int CONNECT_TIMEOUT = 15000;
    private static final int READ_TIMEOUT = 30000;

    private static final Pattern URL_PATTERN =
            Pattern.compile("https?://[^\\s\"'<>\\\\]+");
    private static final Pattern TELEGRAPH_FILE =
            Pattern.compile("/file/[A-Za-z0-9_.\\-]+\\.(?:jpg|jpeg|png|gif|webp)",
                    Pattern.CASE_INSENSITIVE);

    /** 上传压缩后的图片字节，返回直链；全部图床失败时抛异常。阻塞调用方线程。 */
    public static Result upload(byte[] data, String ext) throws Exception {
        String mime = mimeOf(ext);
        String name = "wave_" + System.currentTimeMillis() + "." + ext;
        StringBuilder errors = new StringBuilder();

        // 1) BasePic：免密钥 JSON 接口，返回 image_url
        try {
            String resp = post(Config.HOST_BASEPIC,
                    buildMulti("image", name, mime, data, null), "application/json");
            String url = jsonField(resp, "image_url");
            if (url == null || url.isEmpty()) url = firstUrl(resp);
            if (url != null && !url.isEmpty()) return new Result(url, "BasePic");
            throw new Exception("返回内容里没有图片链接");
        } catch (Exception e) {
            appendError(errors, "BasePic", e);
        }

        // 2) Catbox：免密钥，成功时直接返回纯文本直链
        try {
            String resp = post(Config.HOST_CATBOX,
                    buildMulti("fileToUpload", name, mime, data,
                            new String[][]{{"reqtype", "fileupload"}}), "text/plain");
            String url = firstUrl(resp);
            if (url != null && !url.isEmpty()) return new Result(url, "Catbox");
            throw new Exception("返回内容里没有图片链接");
        } catch (Exception e) {
            appendError(errors, "Catbox", e);
        }

        // 3) Telegraph：免密钥，返回 [{"src":"/file/xxx.jpg"}]
        try {
            String resp = post(Config.HOST_TELEGRAPH,
                    buildMulti("file", name, mime, data, null), "application/json");
            String src = jsonField(resp, "src");
            if (src == null) {
                Matcher m = TELEGRAPH_FILE.matcher(resp);
                if (m.find()) src = m.group();
            }
            if (src != null && !src.isEmpty()) {
                if (src.startsWith("http")) return new Result(src, "Telegraph");
                if (!src.startsWith("/")) src = "/" + src;
                return new Result("https://telegra.ph" + src, "Telegraph");
            }
            throw new Exception("返回内容里没有图片链接");
        } catch (Exception e) {
            appendError(errors, "Telegraph", e);
        }

        throw new Exception(errors.toString());
    }

    private static void appendError(StringBuilder sb, String host, Exception e) {
        String msg = e.getMessage();
        if (msg == null || msg.isEmpty()) msg = e.getClass().getSimpleName();
        msg = msg.replace('\n', ' ').replace('\r', ' ').trim();
        if (msg.length() > 60) msg = msg.substring(0, 60);
        if (sb.length() > 0) sb.append("；");
        sb.append(host).append(": ").append(msg);
    }

    private static String mimeOf(String ext) {
        String e = ext == null ? "" : ext.toLowerCase();
        if (e.equals("png")) return "image/png";
        if (e.equals("gif")) return "image/gif";
        if (e.equals("webp")) return "image/webp";
        return "image/jpeg";
    }

    /** multipart 请求体 + 它的 boundary，两者必须成对使用。 */
    private static final class Body {
        final byte[] bytes;
        final String boundary;

        Body(byte[] bytes, String boundary) {
            this.bytes = bytes;
            this.boundary = boundary;
        }
    }

    private static Body buildMulti(String field, String fileName, String mime,
                                   byte[] data, String[][] extras) throws Exception {
        String boundary = "----WaveBoundary" + Long.toHexString(System.nanoTime());
        ByteArrayOutputStream bos = new ByteArrayOutputStream(data.length + 1024);

        if (extras != null) {
            for (String[] kv : extras) {
                put(bos, "--" + boundary + "\r\n");
                put(bos, "Content-Disposition: form-data; name=\"" + kv[0] + "\"\r\n\r\n");
                put(bos, kv[1] + "\r\n");
            }
        }

        put(bos, "--" + boundary + "\r\n");
        put(bos, "Content-Disposition: form-data; name=\"" + field
                + "\"; filename=\"" + fileName + "\"\r\n");
        put(bos, "Content-Type: " + mime + "\r\n\r\n");
        bos.write(data, 0, data.length);
        put(bos, "\r\n--" + boundary + "--\r\n");

        return new Body(bos.toByteArray(), boundary);
    }

    private static void put(ByteArrayOutputStream bos, String s) throws Exception {
        bos.write(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String post(String endpoint, Body body, String accept) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(endpoint).openConnection();
        try {
            c.setRequestMethod("POST");
            c.setConnectTimeout(CONNECT_TIMEOUT);
            c.setReadTimeout(READ_TIMEOUT);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type",
                    "multipart/form-data; boundary=" + body.boundary);
            c.setRequestProperty("Accept", accept);
            c.setRequestProperty("User-Agent", "Wave-Wifi/0.2 (Android)");
            c.setFixedLengthStreamingMode(body.bytes.length);

            try (OutputStream os = c.getOutputStream()) {
                os.write(body.bytes);
                os.flush();
            }

            int code = c.getResponseCode();
            boolean ok = code >= 200 && code < 300;
            InputStream in = ok ? c.getInputStream() : c.getErrorStream();
            String resp = read(in);

            if (!ok) {
                String tip = resp == null ? "" : resp.replace('\n', ' ').trim();
                if (tip.length() > 40) tip = tip.substring(0, 40);
                throw new Exception("HTTP " + code + (tip.isEmpty() ? "" : " " + tip));
            }
            return resp == null ? "" : resp;
        } finally {
            c.disconnect();
        }
    }

    /** 先按 JSON 取字段（对象或数组首元素），取不到再用正则兜底。 */
    private static String jsonField(String resp, String key) {
        if (resp == null || resp.isEmpty()) return null;
        try {
            Object o = Json.parse(resp);
            if (o instanceof java.util.List) {
                java.util.List<?> list = (java.util.List<?>) o;
                if (!list.isEmpty()) o = list.get(0);
            }
            if (o instanceof Map) {
                Object v = ((Map<?, ?>) o).get(key);
                if (v != null) return v.toString();
            }
        } catch (Exception ignored) {
        }
        Matcher m = Pattern.compile("\"" + Pattern.quote(key)
                + "\"\\s*:\\s*\"([^\"]+)\"").matcher(resp);
        if (m.find()) return m.group(1);
        return null;
    }

    private static String firstUrl(String resp) {
        if (resp == null) return null;
        Matcher m = URL_PATTERN.matcher(resp);
        while (m.find()) {
            String u = m.group();
            if (u.contains(".")) return u;
        }
        return null;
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
