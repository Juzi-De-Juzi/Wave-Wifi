package com.jzh.wavewifi;

/**
 * 图床配置（v0.2 Beta 起，不再需要任何 token / 账号）。
 *
 * 图片二维码走“免密钥公共图床链”：选图 → 压缩 → 依次尝试下列站点上传 →
 * 取到图片直链 → 二维码编码该直链 → 微信扫码由微信内置浏览器直接打开图片。
 *
 * 说明：这些是第三方公开服务，不需要注册也不需要填密钥，但图片会公开在公网，
 * 任何拿到链接的人都能访问；留存时间与单张大小限制由各站点自身决定。
 */
public final class Config {

    private Config() {}

    /** 1) BasePic：免密钥 REST，返回 JSON（image_url），单张最大 50MB */
    public static final String HOST_BASEPIC = "https://basepic.com/api/v1/images";

    /** 2) Catbox：免密钥，返回纯文本直链，长期保存 */
    public static final String HOST_CATBOX = "https://catbox.moe/user/api.php";

    /** 3) Telegraph：免密钥，返回 /file/xxx 相对路径 */
    public static final String HOST_TELEGRAPH = "https://telegra.ph/upload";

    /** 上传前把图片长边压到这个像素，兼顾清晰度与上传体积 */
    public static final int MAX_SIDE = 1000;

    /** JPEG 压缩质量 */
    public static final int JPEG_QUALITY = 82;
}
