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
        return sp(context).getBoolean("agreement_agreed_v5", false);
    }

    public static void setAgreementAccepted(Context context, boolean z) {
        sp(context).edit().putBoolean("agreement_agreed_v5", z).apply();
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
}
