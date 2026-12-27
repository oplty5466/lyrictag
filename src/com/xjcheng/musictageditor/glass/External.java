package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import com.xjcheng.musictageditor.glass.ui.Ui;

/* 统一的外部应用跳转：先检测可用性，再弹出离开确认 */
public final class External {
    public static final String WECHAT_PKG = "com.tencent.mm";

    private External() {
    }

    public static boolean canHandle(Context context, Intent intent) {
        try {
            PackageManager pm = context.getPackageManager();
            return intent.resolveActivity(pm) != null;
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean hasPackage(Context context, String pkg) {
        try {
            context.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    public static void confirmLeave(final Activity activity, final String target, final String message, final Runnable onConfirm, final Runnable onCancel) {
        String msg = message;
        if (msg == null || msg.length() == 0) {
            msg = "您即将离开「歌词标签」，前往「" + target + "」。是否继续？";
        }
        Ui.dialog(activity, "即将离开「歌词标签」", msg, "确定", new Runnable() {
            @Override
            public void run() {
                if (onConfirm != null) {
                    try {
                        onConfirm.run();
                    } catch (Throwable th) {
                        Ui.toast(activity, "跳转失败，请确认已安装「" + target + "」");
                    }
                }
            }
        }, "取消").show();
    }

    public static boolean launchPackage(Activity activity, String pkg) {
        try {
            Intent launch = activity.getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch == null) {
                return false;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(launch);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    public static void openWeChat(final Activity activity, final Runnable onMissing) {
        if (!hasPackage(activity, WECHAT_PKG)) {
            if (onMissing != null) {
                onMissing.run();
            }
            Ui.toast(activity, "未检测到微信客户端，请先安装微信");
            return;
        }
        confirmLeave(activity, "微信", "您即将离开「歌词标签」，前往「微信」。是否继续？", new Runnable() {
            @Override
            public void run() {
                if (!launchPackage(activity, WECHAT_PKG)) {
                    Ui.toast(activity, "暂时无法打开微信，请手动打开");
                }
            }
        }, null);
    }

    public static void openUrl(final Activity activity, final String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        if (!canHandle(activity, intent)) {
            Ui.toast(activity, "未检测到可打开网页的浏览器");
            return;
        }
        confirmLeave(activity, "浏览器", "您即将离开「歌词标签」，前往浏览器打开外部网页。是否继续？", new Runnable() {
            @Override
            public void run() {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            }
        }, null);
    }

    public static void openUrlDirect(final Activity activity, final String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Throwable th) {
            Ui.toast(activity, "未检测到可打开网页的浏览器");
        }
    }

    public static Intent buildMailIntent(String address, String subject, String body) {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:" + address));
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_TEXT, body);
        return intent;
    }

    public static void openMail(final Activity activity, final Intent mailIntent, final String fallbackCopyText) {
        if (!canHandle(activity, mailIntent)) {
            Ui.toast(activity, "未检测到邮箱客户端，请安装邮箱应用或直接复制内容发送至 3193995466@qq.com");
            return;
        }
        confirmLeave(activity, "邮箱应用", "您即将离开「歌词标签」，前往邮箱应用发送邮件。是否继续？", new Runnable() {
            @Override
            public void run() {
                activity.startActivity(mailIntent);
            }
        }, null);
    }

    public static void openSystemSettings(final Activity activity, final Intent settingIntent) {
        confirmLeave(activity, "系统设置", "您即将离开「歌词标签」，前往系统设置页面。是否继续？", new Runnable() {
            @Override
            public void run() {
                try {
                    activity.startActivity(settingIntent);
                } catch (Throwable th) {
                    Ui.toast(activity, "无法打开系统设置页面");
                }
            }
        }, null);
    }
}
