package com.xjcheng.musictageditor.glass;

import android.content.Context;
import com.xjcheng.musictageditor.glass.data.TsConvert;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONObject;

/**
 * 轻量本地化入口：以简体中文作为源语言，繁體中文由 OpenCC 字表转换，
 * English / 日本語由 assets/i18n_*.json 中的词条映射；未命中词条的文本保持原文。
 */
public final class Loc {
    public static final int MODE_SYSTEM = 0;
    public static final int MODE_ZH_CN = 1;
    public static final int MODE_ZH_TW = 2;
    public static final int MODE_EN = 3;
    public static final int MODE_JA = 4;

    private static final Object LOCK = new Object();
    private static Map<String, String> sEn;
    private static Map<String, String> sJa;
    private static Context sContext;
    private static int sLang = MODE_ZH_CN;

    private Loc() {
    }

    public static void init(Context context) {
        if (context == null) {
            return;
        }
        Context app = context.getApplicationContext();
        sContext = app;
        int mode = Prefs.languageMode(app);
        if (mode < MODE_SYSTEM || mode > MODE_JA) {
            mode = MODE_SYSTEM;
        }
        if (mode == MODE_SYSTEM) {
            mode = resolveSystem(Locale.getDefault());
        }
        sLang = mode;
    }

    public static int resolveSystem(Locale locale) {
        if (locale == null) {
            return MODE_EN;
        }
        String lang = locale.getLanguage() == null ? "" : locale.getLanguage();
        if ("zh".equalsIgnoreCase(lang)) {
            String country = locale.getCountry() == null ? "" : locale.getCountry().toUpperCase(Locale.US);
            String tag = locale.toLanguageTag();
            if ("TW".equals(country) || "HK".equals(country) || "MO".equals(country) || tag.contains("Hant")) {
                return MODE_ZH_TW;
            }
            return MODE_ZH_CN;
        }
        if ("ja".equalsIgnoreCase(lang)) {
            return MODE_JA;
        }
        return MODE_EN;
    }

    public static int currentMode() {
        return sLang;
    }

    public static String labelForMode(int mode) {
        switch (mode) {
            case MODE_ZH_CN:
                return "简体中文";
            case MODE_ZH_TW:
                return "繁體中文";
            case MODE_EN:
                return "English";
            case MODE_JA:
                return "日本語";
            default:
                return t("跟随系统");
        }
    }

    public static String t(CharSequence text) {
        if (text == null) {
            return "";
        }
        return t(text.toString());
    }

    public static String t(String text) {
        if (text == null || text.length() == 0) {
            return text == null ? "" : text;
        }
        String hot = HotHooks.overrideText(text);
        if (hot != null) {
            return hot;
        }
        int lang = sLang;
        if (lang == MODE_ZH_CN) {
            return text;
        }
        if (lang == MODE_ZH_TW) {
            return TsConvert.toTraditional(text);
        }
        Map<String, String> map = getMap(lang);
        if (map != null) {
            String value = map.get(text);
            if (value != null) {
                return value;
            }
        }
        String patternText = translatePattern(text, lang);
        return patternText != null ? patternText : text;
    }

    private static String translatePattern(String text, int lang) {
        boolean en = lang == MODE_EN;
        Matcher m = Pattern.compile("^已选 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " songs selected" : m.group(1) + " 曲選択中";
        }
        m = Pattern.compile("^已选 (\\d+) 首 · 点击取消$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " songs selected · tap to clear" : m.group(1) + " 曲選択中 · タップで解除";
        }
        m = Pattern.compile("^共 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " songs" : "全 " + m.group(1) + " 曲";
        }
        m = Pattern.compile("^已显示 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? "Showing " + m.group(1) + " songs" : m.group(1) + " 曲を表示";
        }
        m = Pattern.compile("^已隐藏 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " hidden songs" : "非表示 " + m.group(1) + " 曲";
        }
        m = Pattern.compile("^已选 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " songs selected" : m.group(1) + " 曲選択中";
        }
        m = Pattern.compile("^共 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " songs" : m.group(1) + " 曲";
        }
        m = Pattern.compile("^已选择 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " songs selected" : m.group(1) + " 曲選択済み";
        }
        m = Pattern.compile("^已选 (\\d+) 首，共 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " of " + m.group(2) + " songs selected" : m.group(2) + " 曲中 " + m.group(1) + " 曲選択";
        }
        m = Pattern.compile("^(\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " songs" : m.group(1) + " 曲";
        }
        m = Pattern.compile("^(\\d+) 秒$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " s" : m.group(1) + " 秒";
        }
        m = Pattern.compile("^(\\d+) 条$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " entries" : m.group(1) + " 件";
        }
        m = Pattern.compile("^(\\d+) 张专辑 · (\\d+) 首$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " albums · " + m.group(2) + " songs" : m.group(1) + " アルバム · " + m.group(2) + " 曲";
        }
        m = Pattern.compile("^(\\d+) 首 · (.+)$").matcher(text);
        if (m.matches()) {
            return en ? m.group(1) + " songs · " + m.group(2) : m.group(1) + " 曲 · " + m.group(2);
        }
        m = Pattern.compile("^(专辑|艺术家|文件夹)：(.+) · 点击清除$").matcher(text);
        if (m.matches()) {
            String label = m.group(1);
            if (en) {
                label = "专辑".equals(label) ? "Album" : "艺术家".equals(label) ? "Artist" : "Folder";
            } else {
                label = "专辑".equals(label) ? "アルバム" : "艺术家".equals(label) ? "アーティスト" : "フォルダー";
            }
            return label + "：" .replace("：", en ? ": " : "：") + m.group(2) + (en ? " · Tap to clear" : " · タップでクリア");
        }
        if (text.startsWith("当前已是最新版本 v")) {
            return (en ? "Already on the latest version v" : "最新バージョン v") + text.substring("当前已是最新版本 v".length());
        }
        if (text.startsWith("歌词标签 v")) {
            return (en ? "LyricTag v" : "歌詞タグ v") + text.substring("歌词标签 v".length());
        }
        if (text.startsWith("正在下载热更新 ")) {
            return (en ? "Downloading hot update " : "ホットアップデートをダウンロード中 ") + text.substring("正在下载热更新 ".length());
        }
        m = Pattern.compile("^已下载 (\\d+)%（(.+)）$").matcher(text);
        if (m.matches()) {
            return en ? "Downloaded " + m.group(1) + "% (" + m.group(2) + ")" : "ダウンロード済み " + m.group(1) + "%（" + m.group(2) + "）";
        }
        m = Pattern.compile("^已下载 (\\d+)%$").matcher(text);
        if (m.matches()) {
            return en ? "Downloaded " + m.group(1) + "%" : "ダウンロード済み " + m.group(1) + "%";
        }
        m = Pattern.compile("^(.+) · 已发现 (\\d+) 首$").matcher(text);
        if (m.matches()) {
            String prefix = m.group(1);
            if (en) {
                return prefix + " · Found " + m.group(2) + " songs";
            }
            return prefix + " · " + m.group(2) + " 曲検出";
        }
        return null;
    }

    private static Map<String, String> getMap(int lang) {
        synchronized (LOCK) {
            if (lang == MODE_EN) {
                if (sEn == null) {
                    sEn = load("i18n_en.json");
                }
                return sEn;
            }
            if (lang == MODE_JA) {
                if (sJa == null) {
                    sJa = load("i18n_ja.json");
                }
                return sJa;
            }
            return null;
        }
    }

    private static Map<String, String> load(String name) {
        Map<String, String> map = new HashMap<>();
        try {
            InputStream in = null;
            try {
                if (sContext != null) {
                    in = sContext.getAssets().open(name);
                }
                if (in == null) {
                    return map;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    out.write(buffer, 0, n);
                }
                JSONObject json = new JSONObject(out.toString("UTF-8"));
                Iterator<String> keys = json.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    String value = json.optString(key, null);
                    if (key != null && value != null && value.length() > 0) {
                        map.put(key, value);
                    }
                }
            } finally {
                if (in != null) {
                    in.close();
                }
            }
        } catch (Exception ignored) {
            // 词条文件缺失或格式异常时回退为原文显示
        }
        return map;
    }

}