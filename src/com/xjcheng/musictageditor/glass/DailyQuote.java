package com.xjcheng.musictageditor.glass;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import com.xjcheng.musictageditor.glass.data.CardStore;
import com.xjcheng.musictageditor.glass.data.LinkStore;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONObject;

/* 首页每日一言：从免费公益接口（一言 Hitokoto）拉取，每次进入应用刷新，先展示上次缓存；
   支持通过热更新覆盖接口地址、固定文案与出处，防止接口异常导致无法显示 */
public final class DailyQuote {
    private static final String SP = "daily_quote_prefs";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final String[] FALLBACK_TEXTS = {
            "路漫漫其修远兮，吾将上下而求索。",
            "长风破浪会有时，直挂云帆济沧海。",
            "山重水复疑无路，柳暗花明又一村。",
            "千里之行，始于足下。",
            "博观而约取，厚积而薄发。",
            "纸上得来终觉浅，绝知此事要躬行。",
            "不积跬步，无以至千里；不积小流，无以成江海。",
            "星光不问赶路人，时光不负有心人。"
    };
    private static final String[] FALLBACK_FROMS = {
            "屈原《离骚》",
            "李白《行路难》",
            "陆游《游山西村》",
            "老子《道德经》",
            "苏轼《稼说送张琥》",
            "陆游《冬夜读书示子聿》",
            "荀子《劝学》",
            "佚名"
    };

    public interface Callback {
        void onQuote(String text, String from);
    }

    private DailyQuote() {
    }

    private static void post(final Callback callback, final String text, final String from) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                if (callback != null) {
                    callback.onQuote(text, from == null ? "" : from);
                }
            }
        });
    }

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
    }

    public static void load(final Context context, final Callback callback) {
        if (context == null) {
            return;
        }
        final Context app = context.getApplicationContext();
        // 1. 热更新兜底：固定文案，接口异常时可直接下发
        String fixed = HotHooks.hook(app, "daily_quote_text", "");
        if (fixed != null && fixed.trim().length() > 0) {
            String fixedFrom = HotHooks.hook(app, "daily_quote_from", "");
            post(callback, fixed.trim(), fixedFrom);
            return;
        }
        final SharedPreferences sp = app.getSharedPreferences(SP, 0);
        final String day = today();
        final String cachedText = sp.getString("text", "");
        final String cachedFrom = sp.getString("from", "");
        // 先展示上一次缓存（如有），避免空白，网络返回后立即刷新
        if (cachedText.length() > 0) {
            post(callback, cachedText, cachedFrom);
        }
        // 每次进入应用都异步拉取最新一言（接口地址可由热更新覆盖）
        new Thread(new Runnable() {
            @Override
            public void run() {
                String text = "";
                String from = "";
                String api = HotHooks.hook(app, "daily_quote_url", "");
                if ((api == null || api.trim().length() == 0) && Net.hasNetwork(app)) {
                    api = LinkStore.t("quote_source");
                }
                try {
                    if (api == null || api.trim().length() == 0) {
                        throw new IllegalStateException("offline");
                    }
                    String resp = CardStore.httpGet(api.trim(), 3500, 5000);
                    if (resp != null) {
                        JSONObject j = new JSONObject(resp);
                        text = j.optString("hitokoto", "").trim();
                        from = j.optString("from", "").trim();
                        String who = j.optString("from_who", "").trim();
                        if ("null".equalsIgnoreCase(who) || "undefined".equalsIgnoreCase(who)) who = "";
                        if ("null".equalsIgnoreCase(from) || "undefined".equalsIgnoreCase(from)) from = "";
                        if ("null".equalsIgnoreCase(text) || "undefined".equalsIgnoreCase(text)) text = "";
                        if (from.length() > 0 && who.length() > 0) {
                            from = who + " · " + from;
                        } else if (who.length() > 0) {
                            from = who;
                        }
                    }
                } catch (Throwable ignored) {
                }
                if (text.length() == 0) {
                    int idx = Math.abs(day.hashCode()) % FALLBACK_TEXTS.length;
                    text = FALLBACK_TEXTS[idx];
                    from = FALLBACK_FROMS[idx];
                } else {
                    sp.edit().putString("date", day).putString("text", text).putString("from", from).apply();
                }
                post(callback, text, from);
            }
        }, "mtg-daily-quote").start();
    }
}
