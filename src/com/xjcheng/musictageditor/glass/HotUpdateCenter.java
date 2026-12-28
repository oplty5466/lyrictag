package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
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

/* 代码更新：启动后后台静默检查，使用系统 DownloadManager 下载补丁（系统通知栏展示下载状态，应用内不弹任何提示）。
   下载完成后校验大小与 MD5，下次启动自动加载；应用退到后台时如已有待生效补丁则静默结束进程。 */
public final class HotUpdateCenter {
    private static final String CHECK_URL = CardStore.BASE + "/api/hotfix?app=lyrictag&ver=";
    private static final String SP = "hotfix_prefs";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Object DL_LOCK = new Object();
    private static boolean autoChecked = false;
    private static boolean busy = false;
    private static boolean receiverRegistered = false;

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

    private static final BroadcastReceiver DOWNLOAD_RECEIVER = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            try {
                if (context == null || intent == null || !DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) {
                    return;
                }
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                final Context app = context.getApplicationContext();
                SharedPreferences sp = app.getSharedPreferences(SP, 0);
                if (id > 0L && id == sp.getLong("dl_id", -1L)) {
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            resumePendingDownload(app);
                        }
                    }, "mtg-hotfix-verify").start();
                }
            } catch (Throwable ignored) {
            }
        }
    };

    public static void checkOnLaunch(final Activity activity) {
        if (autoChecked || activity == null || activity.isFinishing()) {
            return;
        }
        autoChecked = true;
        final Context app = activity.getApplicationContext();
        registerDownloadReceiver(app);
        MAIN.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing() || UpdateCenter.isShowing() || busy) {
                    return;
                }
                if (!Net.hasNetwork(activity)) {
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            resumePendingDownload(app);
                        }
                    }, "mtg-hotfix-resume").start();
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
                resumePendingDownload(app);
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

    private static void registerDownloadReceiver(Context app) {
        if (app == null || receiverRegistered) {
            return;
        }
        try {
            IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(DOWNLOAD_RECEIVER, filter, Context.RECEIVER_EXPORTED);
            } else {
                app.registerReceiver(DOWNLOAD_RECEIVER, filter);
            }
            receiverRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    private static void startDownload(final Context app, final Info info) {
        if (busy) {
            return;
        }
        busy = true;
        boolean fallback = false;
        try {
            SharedPreferences sp = app.getSharedPreferences(SP, 0);
            long oldId = sp.getLong("dl_id", -1L);
            if (oldId > 0L) {
                int st = downloadStatus(app, oldId);
                if (st == DownloadManager.STATUS_RUNNING || st == DownloadManager.STATUS_PENDING || st == DownloadManager.STATUS_PAUSED) {
                    registerDownloadReceiver(app);
                    return;
                }
                if (st == DownloadManager.STATUS_SUCCESSFUL) {
                    resumePendingDownload(app);
                    if (sp.getBoolean("pending_restart", false)) {
                        return;
                    }
                }
                clearDownloadRecord(app, oldId, true);
            }
            DownloadManager dm = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                fallback = true;
                return;
            }
            String md5Part = info.md5.length() >= 8 ? info.md5.substring(0, 8) : "patch";
            String fileName = "lyrictag-hotfix-" + info.version + "-" + md5Part + ".dex";
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(info.url));
            req.setTitle("歌词标签更新");
            req.setDescription("正在下载更新文件" + (info.versionName.length() > 0 ? " " + info.versionName : ""));
            req.setMimeType("application/octet-stream");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, fileName);
            req.setAllowedOverMetered(true);
            req.setAllowedOverRoaming(false);
            long id = dm.enqueue(req);
            sp.edit()
                    .putLong("dl_id", id)
                    .putInt("dl_version", info.version)
                    .putString("dl_name", info.versionName)
                    .putString("dl_note", info.note)
                    .putString("dl_md5", info.md5)
                    .putLong("dl_size", info.size)
                    .putString("dl_app_name", info.appName == null ? "" : info.appName)
                    .putString("dl_icon_variant", info.iconVariant == null ? "" : info.iconVariant)
                    .putString("dl_app_version", info.appVersion == null ? "" : info.appVersion)
                    .putString("dl_file", fileName)
                    .apply();
            registerDownloadReceiver(app);
        } catch (Throwable ignored) {
            fallback = true;
        } finally {
            busy = false;
        }
        if (fallback) {
            startLegacyDownload(app, info);
        }
    }

    private static int downloadStatus(Context app, long id) {
        DownloadManager dm = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null || id <= 0L) {
            return -1;
        }
        Cursor c = null;
        try {
            c = dm.query(new DownloadManager.Query().setFilterById(id));
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(DownloadManager.COLUMN_STATUS);
                if (idx >= 0) {
                    return c.getInt(idx);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return -1;
    }

    private static void resumePendingDownload(Context app) {
        if (app == null) {
            return;
        }
        synchronized (DL_LOCK) {
            try {
                SharedPreferences sp = app.getSharedPreferences(SP, 0);
                long id = sp.getLong("dl_id", -1L);
                if (id <= 0L) {
                    return;
                }
                int st = downloadStatus(app, id);
                if (st == -1 || st == DownloadManager.STATUS_FAILED) {
                    clearDownloadRecord(app, id, true);
                    return;
                }
                if (st != DownloadManager.STATUS_SUCCESSFUL) {
                    return;
                }
                String md5 = sp.getString("dl_md5", "");
                int version = sp.getInt("dl_version", 0);
                long size = sp.getLong("dl_size", 0L);
                String fileName = sp.getString("dl_file", "");
                File src = null;
                try {
                    File dir = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                    if (dir != null && fileName.length() > 0) {
                        src = new File(dir, fileName);
                    }
                } catch (Throwable ignored) {
                }
                if (src == null || !src.isFile() || src.length() <= 0L) {
                    clearDownloadRecord(app, id, true);
                    return;
                }
                if (size > 0L && src.length() != size) {
                    clearDownloadRecord(app, id, true);
                    return;
                }
                if (md5.length() > 0 && !md5.equalsIgnoreCase(md5(src))) {
                    clearDownloadRecord(app, id, true);
                    return;
                }
                File targetDir = new File(app.getFilesDir(), "hotfix");
                if (!targetDir.exists()) {
                    targetDir.mkdirs();
                }
                File tmp = new File(targetDir, "patch.dex.new");
                File dst = new File(targetDir, "patch.dex");
                FileInputStream in = null;
                FileOutputStream out = null;
                try {
                    in = new FileInputStream(src);
                    out = new FileOutputStream(tmp);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                    }
                    out.flush();
                } finally {
                    if (out != null) {
                        try {
                            out.close();
                        } catch (Throwable ignored) {
                        }
                    }
                    if (in != null) {
                        try {
                            in.close();
                        } catch (Throwable ignored) {
                        }
                    }
                }
                if (tmp.length() <= 0L || (md5.length() > 0 && !md5.equalsIgnoreCase(md5(tmp)))) {
                    tmp.delete();
                    clearDownloadRecord(app, id, true);
                    return;
                }
                if (dst.exists()) {
                    dst.delete();
                }
                if (!tmp.renameTo(dst)) {
                    tmp.delete();
                    clearDownloadRecord(app, id, true);
                    return;
                }
                Info info = new Info();
                info.version = version;
                info.versionName = sp.getString("dl_name", "");
                info.note = sp.getString("dl_note", "");
                info.md5 = md5;
                info.size = size;
                info.appName = sp.getString("dl_app_name", "");
                info.iconVariant = sp.getString("dl_icon_variant", "");
                info.appVersion = sp.getString("dl_app_version", "");
                markPending(app, info);
                clearDownloadRecord(app, id, true);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void clearDownloadRecord(Context app, long id, boolean removeDownload) {
        try {
            SharedPreferences.Editor ed = app.getSharedPreferences(SP, 0).edit();
            ed.remove("dl_id")
                    .remove("dl_version")
                    .remove("dl_name")
                    .remove("dl_note")
                    .remove("dl_md5")
                    .remove("dl_size")
                    .remove("dl_app_name")
                    .remove("dl_icon_variant")
                    .remove("dl_app_version")
                    .remove("dl_file");
            ed.apply();
            if (removeDownload && id > 0L) {
                DownloadManager dm = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
                if (dm != null) {
                    try {
                        dm.remove(id);
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /* 兼容兜底：系统下载服务不可用时仍使用后台线程静默下载，不展示应用内提示。 */
    private static void startLegacyDownload(final Context app, final Info info) {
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