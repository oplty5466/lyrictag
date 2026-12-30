package com.xjcheng.musictageditor.glass.data;

import com.xjcheng.musictageditor.glass.AppInfo;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import com.xjcheng.musictageditor.glass.Net;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.json.JSONObject;

/* 服务端链接缓存：从 /api/links 拉取 15 分钟有效的临时链接，过期自动重新拉取。 */
public final class LinkStore {
    private static final String SP = "link_store_prefs";
    private static Context app;
    private static SharedPreferences sp;
    private static final Map<String, String> links = new HashMap<>();
    private static final Map<String, String> raw = new HashMap<>();
    private static String webOrigin = "";
    private static long expiresAt = 0L;

    private LinkStore() {
    }

    public static synchronized void init(Context context) {
        if (context == null) {
            return;
        }
        if (app == null) {
            app = context.getApplicationContext();
            sp = app.getSharedPreferences(SP, 0);
            loadCached();
        }
    }

    private static void loadCached() {
        try {
            long exp = sp.getLong("expires_at", 0L);
            if (exp <= System.currentTimeMillis()) {
                return;
            }
            JSONObject l = new JSONObject(sp.getString("links_json", "{}"));
            JSONObject r = new JSONObject(sp.getString("raw_json", "{}"));
            links.clear();
            raw.clear();
            Iterator<String> it = l.keys();
            while (it.hasNext()) {
                String k = it.next();
                String v = l.optString(k, "");
                if (k.length() > 0 && v.length() > 0) {
                    links.put(k, v);
                }
            }
            Iterator<String> it2 = r.keys();
            while (it2.hasNext()) {
                String k = it2.next();
                raw.put(k, r.optString(k, ""));
            }
            webOrigin = sp.getString("web_origin", "");
            expiresAt = exp;
        } catch (Throwable ignored) {
        }
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            baos.write(buf, 0, n);
        }
        in.close();
        return new String(baos.toByteArray(), "UTF-8");
    }

    private static synchronized boolean refresh() {
        if (app == null) {
            return false;
        }
        if (!Net.hasNetwork(app)) {
            return isValid();
        }
        HttpURLConnection conn = null;
        try {
            String url = CardStore.BASE + "/api/links?app=lyrictag&v=" + AppInfo.VERSION_NAME;
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", AppInfo.USER_AGENT);
            if (conn.getResponseCode() != 200) {
                return isValid();
            }
            String resp = readAll(conn.getInputStream());
            JSONObject j = new JSONObject(resp);
            if (!j.optBoolean("ok", false)) {
                return isValid();
            }
            JSONObject l = j.optJSONObject("links");
            JSONObject r = j.optJSONObject("raw");
            if (l == null) {
                return isValid();
            }
            Map<String, String> newLinks = new HashMap<>();
            Iterator<String> it = l.keys();
            while (it.hasNext()) {
                String k = it.next();
                String v = l.optString(k, "");
                if (k.length() > 0 && v.length() > 0) {
                    newLinks.put(k, v);
                }
            }
            if (newLinks.isEmpty()) {
                return isValid();
            }
            Map<String, String> newRaw = new HashMap<>();
            if (r != null) {
                Iterator<String> it2 = r.keys();
                while (it2.hasNext()) {
                    String k = it2.next();
                    newRaw.put(k, r.optString(k, ""));
                }
            }
            long ttl = j.optLong("ttl", 900L);
            if (ttl <= 0) {
                ttl = 900L;
            }
            long safeTtl = Math.max(60L, ttl - 30L);
            long exp = System.currentTimeMillis() + safeTtl * 1000L;
            links.clear();
            links.putAll(newLinks);
            raw.clear();
            raw.putAll(newRaw);
            webOrigin = j.optString("webOrigin", "");
            expiresAt = exp;
            if (sp != null) {
                sp.edit()
                        .putString("links_json", l.toString())
                        .putString("raw_json", r == null ? "{}" : r.toString())
                        .putString("web_origin", webOrigin)
                        .putLong("expires_at", exp)
                        .apply();
            }
            return true;
        } catch (Throwable ignored) {
            return isValid();
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static boolean isValid() {
        return !links.isEmpty() && System.currentTimeMillis() < expiresAt;
    }

    public static synchronized boolean ensure() {
        if (app == null) {
            return false;
        }
        if (isValid()) {
            return true;
        }
        return refresh();
    }

    public static synchronized void invalidate() {
        expiresAt = 0L;
    }

    public static String t(String key) {
        return t(key, "");
    }

    public static String t(String key, String suffix) {
        if (key == null || key.length() == 0) {
            return "";
        }
        if (!ensure()) {
            return "";
        }
        String base;
        synchronized (LinkStore.class) {
            base = links.get(key);
        }
        if (base == null || base.length() == 0) {
            return "";
        }
        if (suffix == null || suffix.length() == 0) {
            return base;
        }
        try {
            return base + (base.indexOf('?') >= 0 ? "&" : "?") + "p=" + URLEncoder.encode(suffix, "UTF-8");
        } catch (Throwable th) {
            return "";
        }
    }

    public static String go(String key, String suffix) {
        String temp = t(key, suffix);
        if (temp.length() == 0) {
            return "";
        }
        return temp.replace("/t/", "/go/");
    }

    /** 仅读取已缓存的原始配置，不触发网络刷新（用于本地兜底优先的场景）。 */
    public static synchronized String cachedRaw(String key) {
        if (key == null || app == null) {
            return "";
        }
        String v = raw.get(key);
        return v == null ? "" : v;
    }

    public static String raw(String key) {
        if (key == null || !ensure()) {
            return "";
        }
        synchronized (LinkStore.class) {
            String v = raw.get(key);
            return v == null ? "" : v;
        }
    }

    public static String webOrigin() {
        synchronized (LinkStore.class) {
            return webOrigin == null ? "" : webOrigin;
        }
    }

    public static boolean isWebHost(String url) {
        if (url == null || url.length() == 0) {
            return false;
        }
        String origin = webOrigin();
        if (origin.length() == 0) {
            return false;
        }
        try {
            URI a = new URI(url);
            URI b = new URI(origin);
            String ha = a.getHost();
            String hb = b.getHost();
            return ha != null && hb != null && ha.equalsIgnoreCase(hb);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void prefetchAsync(final Runnable onDone) {
        if (app == null && onDone != null) {
            onDone.run();
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                ensure();
                if (onDone != null) {
                    new Handler(Looper.getMainLooper()).post(onDone);
                }
            }
        }, "mtg-link-prefetch").start();
    }
}