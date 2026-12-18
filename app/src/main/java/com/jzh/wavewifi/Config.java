package com.jzh.wavewifi;

/**
 * 图床配置。
 * 图片二维码：选图 → 上传到独立公开仓库 Wave-Wifi-img → 二维码编码 raw 链接，微信扫码直接打开图片。
 * 凭据内置在本类（按需求不做用户自填）。
 */
public final class Config {

    private Config() {}

    /** GitHub 账号 */
    public static final String OWNER = "Juzi-De-Juzi";

    /** 独立图床公开仓库 */
    public static final String IMG_REPO = "Wave-Wifi-img";

    /** 图床分支 */
    public static final String IMG_BRANCH = "main";

    /** 图床内图片目录 */
    public static final String IMG_DIR = "img";

    /**
     * 上传用 token（细粒度，仅勾选该图床仓库的 Contents 读写）。
     * 发布前在此填入；留空时上传会直接提示未配置。
     * 注意：公开 APK 反编译可见此凭据，建议图床仓库与主账号隔离、只给最小权限。
     */
    public static final String IMG_TOKEN = "";
}
