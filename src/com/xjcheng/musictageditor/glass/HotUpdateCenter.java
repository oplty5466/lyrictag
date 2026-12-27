package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.CardStore;
import com.xjcheng.musictageditor.glass.ui.GlassDrawable;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.FileInputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import org.json.JSONObject;

/* 代码热更新：启动自动检查、下载条、完整性校验，下载完成后提示重启应用生效 */
public final class HotUpdateCenter {
    private static final String CHECK_URL = CardStore.BASE + "/api/hotfix?app=lyrictag&ver=";
    private static final String SP = "hotfix_prefs";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean autoChecked = false;
    private static boolean busy = false;
    private static View barView;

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
        autoChecked = true;
        MAIN.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing() || UpdateCenter.isShowing() || busy) {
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
                boolean attempted = false;
                if (info != null && info.version > 0 && info.md5.length() > 0) {
                    try {
                        File dex = new File(new File(app.getFilesDir(), "hotfix"), "patch.dex");
                        if (dex.isFile() && dex.length() > 0) {
                            localOk = info.md5.equalsIgnoreCase(md5(dex));
                        }
                    } catch (Throwable ignored) {
                        localOk = false;
                    }
                    if (info.version == applied && !localOk) {
                        // 同一补丁版本下服务端替换了补丁文件时也重新下载
                        info.hasUpdate = true;
                    }
                    attempted = app.getSharedPreferences(SP, 0).getInt("restart_attempted_version", 0) >= info.version;
                }
                final boolean hasLocal = localOk;
                final boolean alreadyTried = attempted;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) {
                            return;
                        }
                        if (info != null && info.hasUpdate && info.url.length() > 0) {
                            if (hasLocal) {
                                if (!alreadyTried) {
                                    showRestartDialog(activity, info);
                                }
                                return;
                            }
                            startDownload(activity, info);
                        }
                    }
                });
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

    private static void startDownload(final Activity activity, final Info info) {
        if (busy) {
            return;
        }
        busy = true;
        final FrameLayout content = (FrameLayout) activity.findViewById(android.R.id.content);
        if (content == null) {
            busy = false;
            return;
        }
        removeBar();

        final LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackground(new GlassDrawable(activity, Ui.dp(activity, 16.0f)));
        bar.setElevation(Ui.dp(activity, 9.0f));
        int padH = Ui.dp(activity, 14.0f);
        bar.setPadding(padH, Ui.dp(activity, 10.0f), padH, Ui.dp(activity, 10.0f));

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final TextView label = Ui.text(activity, "正在下载热更新", 13.5f, true, Theme.label(activity));
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1.0f));
        final TextView percent = Ui.text(activity, "0%", 13.5f, true, Theme.accent(activity));
        row.addView(percent);
        bar.addView(row, new LinearLayout.LayoutParams(-1, -2));

        final ProgressBar progressBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        try {
            progressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Theme.accent(activity)));
            progressBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Theme.fill(activity)));
        } catch (Throwable ignored) {
        }
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 4.0f));
        pbLp.topMargin = Ui.dp(activity, 8.0f);
        bar.addView(progressBar, pbLp);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        lp.leftMargin = Ui.dp(activity, 14.0f);
        lp.rightMargin = Ui.dp(activity, 14.0f);
        lp.topMargin = Ui.statusBarHeight(activity) + Ui.dp(activity, 8.0f);
        bar.setAlpha(0.0f);
        bar.setTranslationY(-Ui.dp(activity, 16.0f));
        content.addView(bar, lp);
        bar.animate().alpha(1.0f).translationY(0.0f).setDuration(200L).start();
        barView = bar;

        final String displayName = hotfixTag(info.versionName, info.version);
        label.setText("正在下载热更新 " + displayName);
        final Context app = activity.getApplicationContext();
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
                    conn.setRequestProperty("User-Agent", "LyricTag/" + UpdateCenter.currentVersionName(activity));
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
                    long lastPost = 0L;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        long now = System.currentTimeMillis();
                        if (now - lastPost > 90L) {
                            lastPost = now;
                            postProgress(activity, bar, progressBar, percent, done, total);
                        }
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
                    SharedPreferences sp = app.getSharedPreferences(SP, 0);
                    SharedPreferences.Editor ed = sp.edit()
                            .putInt("downloaded_version", info.version)
                            .putString("downloaded_name", info.versionName)
                            .putString("downloaded_note", info.note)
                            .putString("downloaded_md5", info.md5)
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
                }
                final boolean success = ok;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        postProgress(activity, bar, progressBar, percent, 100L, 100L);
                        dismissBar(activity);
                        busy = false;
                        if (activity.isFinishing()) {
                            return;
                        }
                        if (success) {
                            showRestartDialog(activity, info);
                        } else {
                            Ui.toast(activity, "热更新下载失败，下次启动时会自动重试");
                        }
                    }
                });
            }
        }, "mtg-hotfix-download").start();
    }

    private static void postProgress(final Activity activity, final View bar, final ProgressBar progressBar, final TextView percent, final long done, final long total) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                int p = 0;
                if (total > 0) {
                    p = (int) Math.max(0, Math.min(100, done * 100L / total));
                } else if (done >= 4096) {
                    p = 50;
                }
                progressBar.setProgress(p);
                percent.setText(p + "%");
            }
        });
    }

    private static void removeBar() {
        if (barView != null) {
            View parent = (View) barView.getParent();
            if (parent instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) parent).removeView(barView);
            }
            barView = null;
        }
    }

    private static void dismissBar(final Activity activity) {
        final View bar = barView;
        barView = null;
        if (bar == null) {
            return;
        }
        bar.animate().alpha(0.0f).translationY(-Ui.dp(activity, 14.0f)).setDuration(180L).withEndAction(new Runnable() {
            @Override
            public void run() {
                removeBar(bar);
            }
        }).start();
    }

    private static void removeBar(View bar) {
        try {
            if (bar != null && bar.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) bar.getParent()).removeView(bar);
            }
        } catch (Throwable ignored) {
        }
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

    private static void showRestartDialog(final Activity activity, final Info info) {
        final Dialog dialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setWindowAnimations(R.style.DialogAnim);
        }
        Ui.applyGlassDialog(dialog, 0.24f);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        FrameLayout outer = new FrameLayout(activity);
        outer.setPadding(Ui.dp(activity, 22.0f), 0, Ui.dp(activity, 22.0f), 0);

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(new GlassDrawable(activity, Ui.dp(activity, 20.0f)));
        card.setElevation(Ui.dp(activity, 12.0f));
        int pad = Ui.dp(activity, 20.0f);
        card.setPadding(pad, Ui.dp(activity, 20.0f), pad, Ui.dp(activity, 16.0f));

        String name = hotfixTag(info.versionName, info.version);
        card.addView(Ui.text(activity, "热更新", 12.5f, true, Theme.accent(activity)));

        TextView title = Ui.text(activity, "热更新已下载完成", 19.5f, true, Theme.label(activity));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(activity, 6.0f);
        card.addView(title, tlp);

        String body = "热更新 " + name + " 已下载并通过校验，需要重启应用后生效。";
        if (info.note != null && info.note.trim().length() > 0) {
            body = body + "\n\n" + info.note.trim();
        }
        TextView desc = Ui.text(activity, body, 14.5f, false, Theme.label2(activity));
        desc.setLineSpacing(Ui.dp(activity, 3.0f), 1.35f);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = Ui.dp(activity, 10.0f);
        card.addView(desc, dlp);

        TextView restart = Ui.primaryButton(activity, "立即重启");
        restart.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 46.0f));
        rlp.topMargin = Ui.dp(activity, 16.0f);
        restart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
                try {
                    activity.getSharedPreferences(SP, 0).edit().putInt("restart_attempted_version", info.version).apply();
                } catch (Throwable ignored) {
                }
                restartApp(activity);
            }
        });
        card.addView(restart, rlp);

        TextView later = Ui.tintButton(activity, "稍后重启");
        later.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 44.0f));
        llp.topMargin = Ui.dp(activity, 10.0f);
        later.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });
        card.addView(later, llp);

        outer.addView(card, new FrameLayout.LayoutParams(-1, -2, 17));
        dialog.setContentView(outer);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(-1, -2);
        }
        dialog.show();
    }

    private static void restartApp(final Activity activity) {
        try {
            Class<?> target = Prefs.agreementAccepted(activity) ? MainActivity.class : AgreementActivity.class;
            Intent intent = new Intent(activity, target);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            activity.finishAffinity();
            android.os.Process.killProcess(android.os.Process.myPid());
        } catch (Throwable th) {
            Ui.toast(activity, "请手动关闭并重新打开应用");
        }
    }

    private static String hotfixTag(String versionName, int version) {
        String tag = versionName == null ? "" : versionName.trim();
        if (tag.length() == 0) {
            return "R" + version;
        }
        if (tag.startsWith("r") || tag.startsWith("R")) {
            return "R" + tag.substring(1);
        }
        return tag;
    }
}
