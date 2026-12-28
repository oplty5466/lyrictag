package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.CardStore;
import com.xjcheng.musictageditor.glass.ui.GlassDrawable;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import org.json.JSONObject;

/* 版本更新：启动自动检查、手动检查、下载 APK 并覆盖安装 */
public final class UpdateCenter {
    private static final String UPDATE_URL = CardStore.BASE + "/api/update?app=lyrictag&vc=";
    private static boolean autoChecked = false;
    private static String pendingApkName = "";
    private static boolean downloading = false;
    private static boolean dialogShowing = false;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static boolean isShowing() {
        return dialogShowing;
    }

    public static class Info {
        public boolean hasUpdate;
        public int versionCode;
        public String versionName = "";
        public String apkUrl = "";
        public long size = 0L;
        public String md5 = "";
        public boolean force = false;
        public String changelog = "";
        public String title = "发现新版本";
    }

    private UpdateCenter() {
    }

    public static int currentVersionCode(Activity activity) {
        try {
            return activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionCode;
        } catch (Throwable th) {
            return 6;
        }
    }

    public static String currentVersionName(Context activity) {
        String raw;
        try {
            raw = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
        } catch (Throwable th) {
            raw = "6.0.0";
        }
        if (raw == null || raw.length() == 0) {
            raw = "6.0.0";
        }
        return HotHooks.versionName(activity, raw);
    }

    public static void checkOnLaunch(final Activity activity) {
        if (autoChecked) {
            return;
        }
        if (activity == null || !Net.hasNetwork(activity)) {
            return;
        }
        autoChecked = true;
        check(activity, false);
    }

    public static void check(final Activity activity, final boolean manual) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (!Net.hasNetwork(activity)) {
            if (manual) {
                Ui.toast(activity, "当前无网络，请联网后再试");
            }
            return;
        }
        final int vc = currentVersionCode(activity);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String resp = CardStore.httpGet(UPDATE_URL + vc, 4000, 6000);
                final Info info = parse(resp);
                final boolean netErr = resp == null;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) {
                            return;
                        }
                        if (info != null && info.hasUpdate) {
                            showUpdateDialog(activity, info);
                        } else if (manual) {
                            if (netErr || info == null) {
                                Ui.toast(activity, "检查更新失败，请检查网络后重试");
                            } else {
                                Ui.toast(activity, "当前已是最新版本 v" + currentVersionName(activity));
                            }
                        }
                    }
                });
            }
        }, "mtg-update-check").start();
    }

    private static Info parse(String resp) {
        if (resp == null) {
            return null;
        }
        try {
            JSONObject j = new JSONObject(resp);
            if (!j.optBoolean("ok", false)) {
                return null;
            }
            Info info = new Info();
            info.hasUpdate = j.optBoolean("hasUpdate", false);
            info.versionCode = j.optInt("versionCode", 0);
            info.versionName = j.optString("versionName", "");
            info.apkUrl = j.optString("apkUrl", "");
            info.size = j.optLong("size", 0L);
            info.md5 = j.optString("md5", "");
            info.force = j.optBoolean("force", false);
            info.changelog = j.optString("changelog", "");
            info.title = j.optString("title", "发现新版本");
            if (info.title.length() == 0) {
                info.title = "发现新版本";
            }
            return info;
        } catch (Throwable th) {
            return null;
        }
    }

    private static Dialog baseDialog(Activity activity, float dim) {
        Dialog dialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setWindowAnimations(R.style.DialogAnim);
        }
        Ui.applyGlassDialog(dialog, dim > 0.3f ? 0.24f : dim);
        return dialog;
    }

    private static void showUpdateDialog(final Activity activity, final Info info) {
        final Dialog dialog = baseDialog(activity, 0.58f);
        dialog.setCancelable(!info.force);
        dialog.setCanceledOnTouchOutside(!info.force);

        FrameLayout outer = new FrameLayout(activity);
        outer.setPadding(Ui.dp(activity, 22.0f), 0, Ui.dp(activity, 22.0f), 0);

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(1);
        card.setBackground(new GlassDrawable(activity, Ui.dp(activity, 20.0f)));
        card.setElevation(Ui.dp(activity, 12.0f));
        int pad = Ui.dp(activity, 20.0f);
        card.setPadding(pad, Ui.dp(activity, 20.0f), pad, Ui.dp(activity, 16.0f));

        TextView tag = Ui.text(activity, info.force ? "重要更新" : "版本更新", 12.5f, true, Theme.accent(activity));
        card.addView(tag);

        TextView title = Ui.text(activity, info.title, 19.5f, true, Theme.label(activity));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(activity, 6.0f);
        card.addView(title, tlp);

        String verLine = "v" + info.versionName;
        if (info.size > 0) {
            verLine = verLine + " · " + formatSize(info.size);
        }
        TextView ver = Ui.text(activity, verLine, 13.5f, false, Theme.label2(activity));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-1, -2);
        vlp.topMargin = Ui.dp(activity, 4.0f);
        card.addView(ver, vlp);

        final TextView bodyView = Ui.text(activity, info.changelog.length() > 0 ? info.changelog : "修复已知问题，优化使用体验。", 14.5f, false, Theme.label2(activity));
        bodyView.setLineSpacing(Ui.dp(activity, 3.0f), 1.35f);
        final ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(bodyView, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(activity, 12.0f);
        card.addView(scroll, slp);
        final int maxBodyHeight = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.38f);
        bodyView.post(new Runnable() {
            @Override
            public void run() {
                if (bodyView.getHeight() > maxBodyHeight) {
                    android.view.ViewGroup.LayoutParams lp = scroll.getLayoutParams();
                    lp.height = maxBodyHeight;
                    scroll.setLayoutParams(lp);
                }
            }
        });

        TextView updateBtn = Ui.primaryButton(activity, "立即更新");
        updateBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 46.0f));
        ulp.topMargin = Ui.dp(activity, 16.0f);
        updateBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
                downloadAndInstall(activity, info);
            }
        });
        card.addView(updateBtn, ulp);

        if (!info.force) {
            TextView later = Ui.tintButton(activity, "稍后更新");
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 44.0f));
            llp.topMargin = Ui.dp(activity, 10.0f);
            later.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    dialog.dismiss();
                }
            });
            card.addView(later, llp);
        }

        outer.addView(card, new FrameLayout.LayoutParams(-1, -2, 17));
        dialog.setContentView(outer);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(-1, -2);
        }
        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialogInterface) {
                dialogShowing = false;
            }
        });
        dialog.show();
        dialogShowing = true;
    }

    private static String formatSize(long bytes) {
        if (bytes <= 0) {
            return "";
        }
        if (bytes >= 1048576L) {
            return String.format(java.util.Locale.ROOT, "%.2f MB", bytes / 1048576.0);
        }
        return (bytes / 1024L) + " KB";
    }

    private static String sanitizeVersion(String v) {
        if (v == null) {
            return "new";
        }
        String r = v.replaceAll("[^0-9A-Za-z._-]", "");
        return r.length() == 0 ? "new" : r;
    }

    /* ===================== 下载并安装 ===================== */

    private static void downloadAndInstall(final Activity activity, final Info info) {
        if (downloading) {
            Ui.toast(activity, "更新包正在下载中，请稍候");
            return;
        }
        String url = info.apkUrl;
        if (url == null || url.length() == 0) {
            Ui.toast(activity, "更新地址无效，请稍后重试");
            return;
        }
        final String name = "lyrictag_" + sanitizeVersion(info.versionName) + ".apk";
        final File dir = ApkProvider.updateDir(activity);
        final File target = new File(dir, name);
        if (target.isFile() && target.length() > 100000L) {
            boolean sizeOk = info.size <= 0 || target.length() == info.size;
            String existMd5 = fileMd5(target);
            boolean md5Ok = info.md5.length() == 0 || existMd5.equalsIgnoreCase(info.md5);
            if (sizeOk && md5Ok) {
                installApk(activity, target);
                return;
            }
            target.delete();
        }
        final File tmp = new File(dir, name + ".part");
        if (tmp.exists()) {
            tmp.delete();
        }
        downloading = true;

        final Dialog dialog = baseDialog(activity, 0.55f);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        FrameLayout outer = new FrameLayout(activity);
        outer.setPadding(Ui.dp(activity, 22.0f), 0, Ui.dp(activity, 22.0f), 0);
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(1);
        card.setBackground(new GlassDrawable(activity, Ui.dp(activity, 20.0f)));
        card.setElevation(Ui.dp(activity, 12.0f));
        int pad = Ui.dp(activity, 20.0f);
        card.setPadding(pad, Ui.dp(activity, 20.0f), pad, Ui.dp(activity, 16.0f));
        card.addView(Ui.text(activity, "正在下载更新", 12.5f, true, Theme.accent(activity)));
        TextView title = Ui.text(activity, HotHooks.appName(activity, "歌词标签") + " v" + info.versionName, 19.0f, true, Theme.label(activity));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(activity, 6.0f);
        card.addView(title, tlp);
        final TextView progressText = Ui.text(activity, "正在连接服务器…", 14.0f, false, Theme.label2(activity));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
        plp.topMargin = Ui.dp(activity, 12.0f);
        card.addView(progressText, plp);
        final ProgressBar bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 8.0f));
        blp.topMargin = Ui.dp(activity, 10.0f);
        card.addView(bar, blp);
        final boolean[] cancelled = {false};
        TextView cancelBtn = Ui.tintButton(activity, "取消下载");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 44.0f));
        clp.topMargin = Ui.dp(activity, 16.0f);
        cancelBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                cancelled[0] = true;
                dialog.dismiss();
            }
        });
        card.addView(cancelBtn, clp);
        outer.addView(card, new FrameLayout.LayoutParams(-1, -2, 17));
        dialog.setContentView(outer);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(-1, -2);
        }
        if (!activity.isFinishing()) {
            dialog.show();
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                InputStream in = null;
                FileOutputStream fos = null;
                String error = null;
                long lastUi = 0L;
                try {
                    conn = (HttpURLConnection) new URL(url).openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(20000);
                    conn.setInstanceFollowRedirects(true);
                    conn.setRequestProperty("User-Agent", "LyricTag/" + currentVersionName(activity));
                    int code = conn.getResponseCode();
                    if (code != 200) {
                        error = "下载失败（HTTP " + code + "）";
                    } else {
                        long total = conn.getContentLengthLong();
                        if (total <= 0) {
                            total = info.size;
                        }
                        in = conn.getInputStream();
                        fos = new FileOutputStream(tmp);
                        byte[] buf = new byte[65536];
                        MessageDigest md = MessageDigest.getInstance("MD5");
                        long done = 0L;
                        int read;
                        while ((read = in.read(buf)) > 0) {
                            if (cancelled[0]) {
                                error = "__cancelled__";
                                break;
                            }
                            fos.write(buf, 0, read);
                            md.update(buf, 0, read);
                            done += read;
                            long now = System.currentTimeMillis();
                            if (now - lastUi > 90L) {
                                lastUi = now;
                                final int percent = total > 0 ? (int) Math.min(100L, done * 100L / total) : -1;
                                final long doneF = done;
                                final long totalF = total;
                                MAIN.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (percent >= 0) {
                                            bar.setProgress(percent);
                                            progressText.setText("已下载 " + percent + "%（" + formatSize(doneF) + " / " + formatSize(totalF) + "）");
                                        } else {
                                            progressText.setText("已下载 " + formatSize(doneF));
                                        }
                                    }
                                });
                            }
                        }
                        fos.flush();
                        fos.close();
                        fos = null;
                        in.close();
                        in = null;
                        if (error == null) {
                            String downloadedMd5 = toHex(md.digest());
                            if (info.md5.length() > 0 && !info.md5.equalsIgnoreCase(downloadedMd5)) {
                                error = "安装包校验失败，请重试";
                            } else if (done < 50000L) {
                                error = "安装包内容异常，请重试";
                            } else {
                                if (target.exists()) {
                                    target.delete();
                                }
                                if (!tmp.renameTo(target)) {
                                    error = "安装包写入失败，请重试";
                                }
                            }
                        }
                    }
                } catch (Throwable th) {
                    if (cancelled[0]) {
                        error = "__cancelled__";
                    } else {
                        error = "下载失败，请检查网络后重试";
                    }
                } finally {
                    try { if (fos != null) fos.close(); } catch (Throwable ignored) {
                    }
                    try { if (in != null) in.close(); } catch (Throwable ignored2) {
                    }
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
                if (error != null && tmp.exists()) {
                    tmp.delete();
                }
                downloading = false;
                final String finalError = error;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            dialog.dismiss();
                        } catch (Throwable ignored) {
                        }
                        if ("__cancelled__".equals(finalError)) {
                            Ui.toast(activity, "已取消下载");
                            return;
                        }
                        if (activity.isFinishing()) {
                            return;
                        }
                        if (finalError != null) {
                            Ui.dialog(activity, "更新失败", finalError, "重试", new Runnable() {
                                @Override
                                public void run() {
                                    downloadAndInstall(activity, info);
                                }
                            }, "取消").show();
                            return;
                        }
                        installApk(activity, target);
                    }
                });
            }
        }, "mtg-update-download").start();
    }

    /* ===================== 安装 ===================== */

    public static void installApk(final Activity activity, final File apk) {
        if (activity == null || apk == null || !apk.isFile()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            boolean canInstall;
            try {
                canInstall = activity.getPackageManager().canRequestPackageInstalls();
            } catch (Throwable th) {
                canInstall = true;
            }
            if (!canInstall) {
                pendingApkName = apk.getName();
                Ui.dialog(activity, "需要允许安装应用", "系统要求允许「歌词标签」安装未知来源应用，才能完成覆盖更新。请在接下来的页面中打开该开关，返回后会自动继续安装。", "前往开启", new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + activity.getPackageName()));
                            activity.startActivity(intent);
                        } catch (Throwable th) {
                            Ui.toast(activity, "无法打开系统设置，请手动在设置中允许安装未知应用");
                        }
                    }
                }, "取消").show();
                return;
            }
        }
        pendingApkName = "";
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.parse("content://" + ApkProvider.AUTHORITY + "/" + apk.getName()), ApkProvider.MIME_APK);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Throwable th) {
            Ui.toast(activity, "无法启动系统安装程序，请检查系统设置");
        }
    }

    /* 从“允许安装未知应用”设置页返回时自动继续安装 */
    public static void retryPendingInstall(Activity activity) {
        if (activity == null || pendingApkName.length() == 0) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            boolean canInstall;
            try {
                canInstall = activity.getPackageManager().canRequestPackageInstalls();
            } catch (Throwable th) {
                canInstall = true;
            }
            if (!canInstall) {
                return;
            }
        }
        File file = new File(ApkProvider.updateDir(activity), pendingApkName);
        if (file.isFile()) {
            installApk(activity, file);
        } else {
            pendingApkName = "";
        }
    }

    private static String fileMd5(File file) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            java.io.FileInputStream fis = new java.io.FileInputStream(file);
            byte[] buf = new byte[65536];
            int n;
            while ((n = fis.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            fis.close();
            return toHex(md.digest());
        } catch (Throwable th) {
            return "";
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (int i = 0; i < bytes.length; i++) {
            sb.append(String.format("%02x", bytes[i] & 0xff));
        }
        return sb.toString();
    }
}
