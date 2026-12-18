package com.jzh.wavewifi;

/**
 * 工具逻辑补丁的约定接口。
 *
 * 补丁包里带一个 patch.dex，里面实现这个接口的类会被 PatchManager 用 DexClassLoader 加载，
 * 然后按 tools() 声明接到对应工具页上。它不改 dex、不换安装包，就能给某个工具加功能或修 Bug。
 *
 * 三条硬约束（写补丁时务必遵守）：
 *  1. 只允许调用 PatchHost 暴露的方法，不要反射去摸工具页的私有字段——那些字段随时会改名。
 *  2. 任何异常都会被 App 捕获并显示在结果区，但不要让异常逃逸成崩溃。
 *  3. 一旦某个工具被补丁接管，用户卸载补丁后要能完全回到原样，所以不要往 SharedPreferences
 *     里写不可逆的状态。
 */
public interface ToolPatch {

    /** 补丁标识，和清单里的 id 保持一致，用于状态展示和去重 */
    String id();

    /** 要接管/增强的工具 id，例如 new String[]{"19"} */
    String[] tools();

    /** 补丁版本，显示在补丁管理页 */
    String version();

    /** 一句话说明，显示在补丁管理页 */
    String describe();

    /**
     * 往工具页里注入界面。会被调用一次（同一页面）。
     * 用 host.addButton(...) 加按钮，是零侵入的做法：原生界面完全不受影响。
     */
    void attach(PatchHost host);
}
