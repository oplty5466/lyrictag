package com.xjcheng.musictageditor.glass;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String SP = "glass_prefs";

    private Prefs() {
    }

    private static SharedPreferences sp(Context context) {
        return context.getApplicationContext().getSharedPreferences(SP, 0);
    }

    public static int themeMode(Context context) {
        return sp(context).getInt("theme_mode", 0);
    }

    public static void setThemeMode(Context context, int i) {
        sp(context).edit().putInt("theme_mode", i).apply();
    }

    public static int languageMode(Context context) {
        return sp(context).getInt("language_mode", 0);
    }

    public static void setLanguageMode(Context context, int i) {
        sp(context).edit().putInt("language_mode", i).apply();
    }

    public static int minDurationSec(Context context) {
        return sp(context).getInt("min_dur", 30);
    }

    public static void setMinDurationSec(Context context, int i) {
        sp(context).edit().putInt("min_dur", i).apply();
    }

    public static boolean neteaseEnabled(Context context) {
        return sp(context).getBoolean("src_netease", true);
    }

    public static void setNeteaseEnabled(Context context, boolean z) {
        sp(context).edit().putBoolean("src_netease", z).apply();
    }

    public static boolean itunesEnabled(Context context) {
        return sp(context).getBoolean("src_itunes", true);
    }

    public static void setItunesEnabled(Context context, boolean z) {
        sp(context).edit().putBoolean("src_itunes", z).apply();
    }

    public static boolean qqEnabled(Context context) {
        return sp(context).getBoolean("src_qq", true);
    }

    public static void setQqEnabled(Context context, boolean z) {
        sp(context).edit().putBoolean("src_qq", z).apply();
    }

    public static boolean kugouEnabled(Context context) {
        return sp(context).getBoolean("src_kugou", true);
    }

    public static void setKugouEnabled(Context context, boolean z) {
        sp(context).edit().putBoolean("src_kugou", z).apply();
    }

    public static String lrcEncoding(Context context) {
        return sp(context).getString("lrc_enc", "UTF-8");
    }

    public static void setLrcEncoding(Context context, String str) {
        sp(context).edit().putString("lrc_enc", str).apply();
    }

    public static boolean matchOverwrite(Context context) {
        return sp(context).getBoolean("match_overwrite", true);
    }

    public static void setMatchOverwrite(Context context, boolean z) {
        sp(context).edit().putBoolean("match_overwrite", z).apply();
    }

    public static boolean matchCover(Context context) {
        return sp(context).getBoolean("match_cover", true);
    }

    public static void setMatchCover(Context context, boolean z) {
        sp(context).edit().putBoolean("match_cover", z).apply();
    }

    public static boolean matchLyrics(Context context) {
        return sp(context).getBoolean("match_lyrics", false);
    }

    public static void setMatchLyrics(Context context, boolean z) {
        sp(context).edit().putBoolean("match_lyrics", z).apply();
    }

    public static boolean agreementAccepted(Context context) {
        return sp(context).getBoolean("agreement_agreed_v6", false);
    }

    public static void setAgreementAccepted(Context context, boolean z) {
        sp(context).edit().putBoolean("agreement_agreed_v6", z).apply();
    }

    public static int downloadQuality(Context context) {
        return sp(context).getInt("dl_quality", 0);
    }

    public static void setDownloadQuality(Context context, int i) {
        sp(context).edit().putInt("dl_quality", i).apply();
    }

    public static boolean downloadNetease(Context context) {
        return sp(context).getBoolean("dl_src_netease", true);
    }

    public static void setDownloadNetease(Context context, boolean z) {
        sp(context).edit().putBoolean("dl_src_netease", z).apply();
    }

    public static boolean downloadQq(Context context) {
        return sp(context).getBoolean("dl_src_qq", true);
    }

    public static void setDownloadQq(Context context, boolean z) {
        sp(context).edit().putBoolean("dl_src_qq", z).apply();
    }

    public static String noticeShownId(Context context) {
        return sp(context).getString("notice_shown_id", "");
    }

    public static String noticeShownDate(Context context) {
        return sp(context).getString("notice_shown_date", "");
    }

    public static String noticeNoRemindId(Context context) {
        return sp(context).getString("notice_no_remind_id", "");
    }

    public static void setNoticeShown(Context context, String id, String date) {
        sp(context).edit().putString("notice_shown_id", id == null ? "" : id).putString("notice_shown_date", date == null ? "" : date).apply();
    }

    public static void setNoticeNoRemindId(Context context, String id) {
        sp(context).edit().putString("notice_no_remind_id", id == null ? "" : id).apply();
    }

    public static java.util.Set<String> hiddenSongs(Context context) {
        java.util.Set<String> set = new java.util.HashSet<>();
        try {
            java.util.Set<String> saved = sp(context).getStringSet("hidden_songs", null);
            if (saved != null) {
                set.addAll(saved);
            }
        } catch (Throwable ignored) {
        }
        return set;
    }

    public static void addHiddenSongs(Context context, java.util.Collection<String> paths) {
        java.util.Set<String> set = hiddenSongs(context);
        if (paths != null) {
            set.addAll(paths);
        }
        java.util.HashSet<String> copy = new java.util.HashSet<>(set);
        sp(context).edit().putStringSet("hidden_songs", copy).apply();
    }

    public static void clearHiddenSongs(Context context) {
        sp(context).edit().remove("hidden_songs").apply();
    }

    /* ===================== 外观与颜色 ===================== */

    public static int primaryColor(Context context) {
        return sp(context).getInt("theme_primary", 0);
    }

    public static void setPrimaryColor(Context context, int i) {
        sp(context).edit().putInt("theme_primary", i).apply();
    }

    public static int accentColor(Context context) {
        return sp(context).getInt("theme_accent", 0);
    }

    public static void setAccentColor(Context context, int i) {
        sp(context).edit().putInt("theme_accent", i).apply();
    }

    /* ===================== 歌曲列表图片 ===================== */

    public static boolean coverTag(Context context) {
        return sp(context).getBoolean("cover_tag", true);
    }

    public static void setCoverTag(Context context, boolean z) {
        sp(context).edit().putBoolean("cover_tag", z).apply();
    }

    public static boolean coverAlbum(Context context) {
        return sp(context).getBoolean("cover_album", true);
    }

    public static void setCoverAlbum(Context context, boolean z) {
        sp(context).edit().putBoolean("cover_album", z).apply();
    }

    public static boolean coverFolder(Context context) {
        return sp(context).getBoolean("cover_folder", true);
    }

    public static void setCoverFolder(Context context, boolean z) {
        sp(context).edit().putBoolean("cover_folder", z).apply();
    }

    /* ===================== 标签源 ===================== */

    public static boolean tagSourceCombo(Context context) {
        return sp(context).getBoolean("tag_src_combo", true);
    }

    public static void setTagSourceCombo(Context context, boolean z) {
        sp(context).edit().putBoolean("tag_src_combo", z).apply();
    }

    public static boolean tagSourceCover(Context context) {
        return sp(context).getBoolean("tag_src_cover", true);
    }

    public static void setTagSourceCover(Context context, boolean z) {
        sp(context).edit().putBoolean("tag_src_cover", z).apply();
    }

    public static boolean tagSourceLyrics(Context context) {
        return sp(context).getBoolean("tag_src_lyrics", true);
    }

    public static void setTagSourceLyrics(Context context, boolean z) {
        sp(context).edit().putBoolean("tag_src_lyrics", z).apply();
    }

    /* ===================== 歌词下载处理 ===================== */

    public static boolean lyricsTranslation(Context context) {
        return sp(context).getBoolean("lyrics_translation", false);
    }

    public static void setLyricsTranslation(Context context, boolean z) {
        sp(context).edit().putBoolean("lyrics_translation", z).apply();
    }

    public static boolean lyricsFormatTimestamp(Context context) {
        return sp(context).getBoolean("lyrics_format_ts", false);
    }

    public static void setLyricsFormatTimestamp(Context context, boolean z) {
        sp(context).edit().putBoolean("lyrics_format_ts", z).apply();
    }

    public static boolean lyricsRemoveTimestamp(Context context) {
        return sp(context).getBoolean("lyrics_remove_ts", false);
    }

    public static void setLyricsRemoveTimestamp(Context context, boolean z) {
        sp(context).edit().putBoolean("lyrics_remove_ts", z).apply();
    }

    public static boolean lyricsRemoveEmpty(Context context) {
        return sp(context).getBoolean("lyrics_remove_empty", false);
    }

    public static void setLyricsRemoveEmpty(Context context, boolean z) {
        sp(context).edit().putBoolean("lyrics_remove_empty", z).apply();
    }

    public static boolean lyricsRemoveHeader(Context context) {
        return sp(context).getBoolean("lyrics_remove_header", false);
    }

    public static void setLyricsRemoveHeader(Context context, boolean z) {
        sp(context).edit().putBoolean("lyrics_remove_header", z).apply();
    }

    /* ===================== LRC 文件 ===================== */

    public static String lrcSaveDir(Context context) {
        return sp(context).getString("lrc_save_dir", "same");
    }

    public static void setLrcSaveDir(Context context, String z) {
        sp(context).edit().putString("lrc_save_dir", z == null ? "same" : z).apply();
    }

    public static int lrcNameFormat(Context context) {
        return sp(context).getInt("lrc_name_fmt", 0);
    }

    public static void setLrcNameFormat(Context context, int i) {
        sp(context).edit().putInt("lrc_name_fmt", i).apply();
    }

    public static boolean lrcSaveWithTags(Context context) {
        return sp(context).getBoolean("lrc_with_tags", false);
    }

    public static void setLrcSaveWithTags(Context context, boolean z) {
        sp(context).edit().putBoolean("lrc_with_tags", z).apply();
    }

    /* ===================== 音频过滤 ===================== */

    public static String filterPaths(Context context) {
        return sp(context).getString("filter_paths", "");
    }

    public static void setFilterPaths(Context context, String z) {
        sp(context).edit().putString("filter_paths", z == null ? "" : z).apply();
    }

    public static boolean ignoreMp4(Context context) {
        return sp(context).getBoolean("ignore_mp4", false);
    }

    public static void setIgnoreMp4(Context context, boolean z) {
        sp(context).edit().putBoolean("ignore_mp4", z).apply();
    }

    /* ===================== 杂项 ===================== */

    public static int searchCondition(Context context) {
        return sp(context).getInt("search_cond", 0);
    }

    public static void setSearchCondition(Context context, int i) {
        sp(context).edit().putInt("search_cond", i).apply();
    }

    public static int searchLimit(Context context) {
        return sp(context).getInt("search_limit", 20);
    }

    public static void setSearchLimit(Context context, int i) {
        sp(context).edit().putInt("search_limit", i).apply();
    }

    public static int coverMaxKb(Context context) {
        return sp(context).getInt("cover_max_kb", 0);
    }

    public static void setCoverMaxKb(Context context, int i) {
        sp(context).edit().putInt("cover_max_kb", i).apply();
    }

    public static int coverFormatLimit(Context context) {
        return sp(context).getInt("cover_format_limit", 0);
    }

    public static void setCoverFormatLimit(Context context, int i) {
        sp(context).edit().putInt("cover_format_limit", i).apply();
    }

    public static String artistSeparator(Context context) {
        return sp(context).getString("artist_sep", " / ");
    }

    public static void setArtistSeparator(Context context, String z) {
        sp(context).edit().putString("artist_sep", z == null ? " / " : z).apply();
    }

    public static int id3Version(Context context) {
        return sp(context).getInt("id3_version", 3);
    }

    public static void setId3Version(Context context, int i) {
        sp(context).edit().putInt("id3_version", i == 4 ? 4 : 3).apply();
    }

    public static boolean write163Key(Context context) {
        return sp(context).getBoolean("write_163_key", false);
    }

    public static void setWrite163Key(Context context, boolean z) {
        sp(context).edit().putBoolean("write_163_key", z).apply();
    }

    public static boolean allowDff(Context context) {
        return sp(context).getBoolean("allow_dff", false);
    }

    public static void setAllowDff(Context context, boolean z) {
        sp(context).edit().putBoolean("allow_dff", z).apply();
    }

    public static boolean alwaysShowBatch(Context context) {
        return sp(context).getBoolean("always_batch", false);
    }

    public static void setAlwaysShowBatch(Context context, boolean z) {
        sp(context).edit().putBoolean("always_batch", z).apply();
    }

    public static boolean forceReplaceCover(Context context) {
        return sp(context).getBoolean("force_replace_cover", false);
    }

    public static void setForceReplaceCover(Context context, boolean z) {
        sp(context).edit().putBoolean("force_replace_cover", z).apply();
    }

    public static String tabOrder(Context context) {
        return sp(context).getString("tab_order", "0,1,2");
    }

    public static void setTabOrder(Context context, String z) {
        sp(context).edit().putString("tab_order", z == null ? "0,1,2" : z).apply();
    }

    /* ===================== 搜索历史（最多 8 条） ===================== */

    public static java.util.List<String> searchHistory(Context context) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        try {
            org.json.JSONArray arr = new org.json.JSONArray(sp(context).getString("music_search_history", "[]"));
            for (int i = 0; i < arr.length() && out.size() < 8; i++) {
                String v = arr.optString(i, "").trim();
                if (v.length() > 0 && !out.contains(v)) out.add(v);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static void addSearchHistory(Context context, String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        if (kw.length() == 0) return;
        java.util.ArrayList<String> list = new java.util.ArrayList<>(searchHistory(context));
        list.remove(kw);
        list.add(0, kw);
        while (list.size() > 8) list.remove(list.size() - 1);
        org.json.JSONArray arr = new org.json.JSONArray();
        for (String s : list) arr.put(s);
        sp(context).edit().putString("music_search_history", arr.toString()).apply();
    }

    public static void clearSearchHistory(Context context) {
        sp(context).edit().remove("music_search_history").apply();
    }

    public static java.util.List<String> localSearchHistory(Context context) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        try {
            org.json.JSONArray arr = new org.json.JSONArray(sp(context).getString("local_search_history", "[]"));
            for (int i = 0; i < arr.length() && out.size() < 8; i++) {
                String v = arr.optString(i, "").trim();
                if (v.length() > 0 && !out.contains(v)) out.add(v);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static void addLocalSearchHistory(Context context, String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        if (kw.length() == 0) return;
        java.util.ArrayList<String> list = new java.util.ArrayList<>(localSearchHistory(context));
        list.remove(kw);
        list.add(0, kw);
        while (list.size() > 8) list.remove(list.size() - 1);
        org.json.JSONArray arr = new org.json.JSONArray();
        for (String s : list) arr.put(s);
        sp(context).edit().putString("local_search_history", arr.toString()).apply();
    }

    public static String language(Context context) {
        return sp(context).getString("app_language", "");
    }

    public static void setLanguage(Context context, String code) {
        sp(context).edit().putString("app_language", code == null ? "" : code).apply();
    }
}
