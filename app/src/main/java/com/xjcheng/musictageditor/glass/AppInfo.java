package com.xjcheng.musictageditor.glass;

/** 应用版本信息的唯一来源，避免各模块硬编码版本号导致不一致。 */
public final class AppInfo {
    public static final int VERSION_CODE = 46;
    public static final String VERSION_NAME = "6.2.18-Internal8";
    public static final String USER_AGENT = "LyricTag/" + VERSION_NAME;

    private AppInfo() {
    }
}
