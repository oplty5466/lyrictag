package com.xjcheng.musictageditor.glass;

/** 兼容旧数据层的 Intent 键常量；新版界面由 Compose 实现。 */
public final class EditorActivity {
    public static final String EXTRA_ALBUM = "album";
    public static final String EXTRA_ARTIST = "artist";
    public static final String EXTRA_FORMAT = "format";
    public static final String EXTRA_LOCKED = "locked";
    public static final String EXTRA_LOCK_TYPE = "lock_type";
    public static final String EXTRA_PATH = "path";
    public static final String EXTRA_READONLY = "readonly";
    public static final String EXTRA_TITLE = "title";
    private EditorActivity() {}
}
