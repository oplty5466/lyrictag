package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import com.xjcheng.musictageditor.glass.data.CardStore;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import org.json.JSONObject;

/* 代码热更新：启动后后台静默检查与下载，不展示进度条和重启弹窗；
   补丁在下次启动自动加载，应用退到后台时如果已有待生效补丁则静默结束进程。 */
public final class HotUpdateCenter {
    private static final String CHECK_URL = CardStore.BASE + "/api/hotfix?app=lyrictag&ver=";
    private static final String SP = "hotfix_prefs";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean autoChecked = false;
    private static boolean busy = false;

    public static class Info {
        public boolean hasUpdate;
        public int version;
        public String versionName = "";
        public String note = "";
        public String url = "";
        public long size = 0L;
        public String md5 = "";
        public String appName = "";
        public String iconVariant = "";
        public String appVersion = "";
    }

    private HotUpdateCenter() {
    }

    public static void checkOnLaunch(final Activity activity) {
        if (autoChecked || activity == null || activity.isFinishing()) {
            return;
        }
        if (!Net.hasNetwork(activity)) {
            return;
        }
        autoChecked = true;
        MAIN.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing() || UpdateCenter.isShowing() || busy) {
                    return;
                }
                if (!Net.hasNetwork(activity)) {
                    return;
                }
                check(activity);
            }
        }, 1500L);
    }

    private static void check(final Activity activity) {
        final int applied = HotHooks.appliedVersion(activity);
        final Context app = activity.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String resp = CardStore.httpGet(CHECK_URL + applied, 4000, 5000);
                final Info info = parse(resp, applied);
                boolean localOk = false;
                if (info != null && info.version > 0 && info.md5.length() > 0) {
                    try {
                        File dex = new File(new File(app.getFilesDir(), "hotfix"), "patch.dex");
                        if (dex.isFile() && dex.length() > 0) {
                            localOk = info.md5.equalsIgnoreCase(md5(dex));
                        }
                    } catch (Throwable ignored) {
                        localOk = false;
                    }
                }
                if (info == null || info.url.length() == 0 || info.version <= 0) {
                    return;
                }
                final boolean hasLocal = localOk;
                final boolean needDownload = info.hasUpdate && !hasLocal;
                final boolean needApply = info.version > applied && (info.hasUpdate || hasLocal);
                if (needApply && hasLocal) {
                    markPending(app, info);
                    return;
                }
                if (!needDownload) {
                    return;
                }
                startDownload(app, info);
            }
        }, "mtg-hotfix-check").start();
    }

    private static Info parse(String resp, int applied) {
        if (resp == null) {
            return null;
        }
        try {
            JSONObject j = new JSONObject(resp);
            if (!j.optBoolean("ok", false)) {
                return null;
            }
            Info info = new Info();
            info.version = j.optInt("version", 0);
            info.versionName = j.optString("versionName", "");
            info.note = j.optString("note", "");
            info.url = j.optString("url", "");
            info.size = j.optLong("size", 0L);
            info.md5 = j.optString("md5", "");
            info.appName = j.optString("app_name", "");
            info.iconVariant = j.optString("icon_variant", j.optString("launcher_variant", ""));
            info.appVersion = j.optString("app_version", "");
            info.hasUpdate = j.optBoolean("hasUpdate", false) && info.version >= applied;
            return info;
        } catch (Throwable th) {
            return null;
        }
    }

    private static void startDownload(final Context app, final Info info) {
        if (busy) {
            return;
        }
        busy = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                File dir = new File(app.getFilesDir(), "hotfix");
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                File tmp = new File(dir, "patch.dex.new");
                File dst = new File(dir, "patch.dex");
                HttpURLConnection conn = null;
                boolean ok = false;
                try {
                    URL u = new URL(info.url);
                    conn = (HttpURLConnection) u.openConnection();
                    conn.setConnectTimeout(6000);
                    conn.setReadTimeout(12000);
                    conn.setRequestProperty("User-Agent", "LyricTag/" + UpdateCenter.currentVersionName(app));
                    int code = conn.getResponseCode();
                    if (code != 200) {
                        throw new java.io.IOException("HTTP " + code);
                    }
                    long total = conn.getContentLength();
                    if (total <= 0) {
                        total = info.size;
                    }
                    InputStream in = conn.getInputStream();
                    FileOutputStream out = new FileOutputStream(tmp);
                    byte[] buf = new byte[8192];
                    int n;
                    long done = 0;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                    }
                    out.flush();
                    out.close();
                    in.close();
                    if (tmp.length() <= 0 || (total > 0 && tmp.length() != total)) {
                        throw new java.io.IOException("size mismatch");
                    }
                    if (info.md5.length() > 0 && !info.md5.equalsIgnoreCase(md5(tmp))) {
                        throw new java.io.IOException("md5 mismatch");
                    }
                    if (dst.exists()) {
                        dst.delete();
                    }
                    if (!tmp.renameTo(dst)) {
                        throw new java.io.IOException("rename failed");
                    }
                    markPending(app, info);
                    ok = true;
                } catch (Throwable ignored) {
                    ok = false;
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                    if (!ok && tmp.exists()) {
                        tmp.delete();
                    }
                    busy = false;
                }
            }
        }, "mtg-hotfix-download").start();
    }

    private static void markPending(Context app, Info info) {
        SharedPreferences.Editor ed = app.getSharedPreferences(SP, 0).edit()
                .putInt("downloaded_version", info.version)
                .putString("downloaded_name", info.versionName)
                .putString("downloaded_note", info.note)
                .putString("downloaded_md5", info.md5)
                .putBoolean("pending_restart", true)
                .remove("cfg_app_name")
                .remove("cfg_icon_variant")
                .remove("cfg_version_name");
        if (info.appName != null && info.appName.length() > 0) {
            ed.putString("cfg_app_name", info.appName);
        }
        if (info.iconVariant != null && info.iconVariant.length() > 0) {
            ed.putString("cfg_icon_variant", info.iconVariant);
        }
        if (info.appVersion != null && info.appVersion.length() > 0) {
            ed.putString("cfg_version_name", info.appVersion);
        }
        ed.apply();
    }

    public static boolean hasPendingRestart(Context context) {
        if (context == null) {
            return false;
        }
        try {
            SharedPreferences sp = context.getApplicationContext().getSharedPreferences(SP, 0);
            if (!sp.getBoolean("pending_restart", false)) {
                return false;
            }
            int downloaded = sp.getInt("downloaded_version", 0);
            int applied = HotHooks.appliedVersion(context);
            if (downloaded <= 0 || downloaded <= applied) {
                sp.edit().putBoolean("pending_restart", false).apply();
                return false;
            }
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    /* 应用所有 Activity 都进入后台后调用：若存在已下载待生效补丁，静默结束进程，让下次进入自动加载新补丁。 */
    public static void onAppBackgrounded(final Context context) {
        if (context == null || !hasPendingRestart(context)) {
            return;
        }
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(800L);
                } catch (Throwable ignored) {
                }
                if (!hasPendingRestart(app)) {
                    return;
                }
                try {
                    android.os.Process.killProcess(android.os.Process.myPid());
                } catch (Throwable ignored) {
                }
            }
        }, "mtg-hotfix-bg-restart").start();
    }

    private static String md5(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        FileInputStream in = new FileInputStream(file);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            md.update(buf, 0, n);
        }
        in.close();
        byte[] hash = md.digest();
        StringBuilder sb = new StringBuilder(hash.length * 2);
        for (int i = 0; i < hash.length; i++) {
            sb.append(String.format(java.util.Locale.ROOT, "%02x", Integer.valueOf(hash[i] & 255)));
        }
        return sb.toString();
    }
}
