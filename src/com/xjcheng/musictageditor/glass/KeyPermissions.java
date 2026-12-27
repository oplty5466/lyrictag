package com.xjcheng.musictageditor.glass;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import java.util.ArrayList;
import java.util.List;

/** 关键权限检测：读取音频 / 存储权限与 Android 11+ 所有文件访问权限。 */
public final class KeyPermissions {
    private static final String SP = "key_permissions_prefs";

    private KeyPermissions() {
    }

    private static boolean granted(Context context, String permission) {
        if (Build.VERSION.SDK_INT < 23) {
            return true;
        }
        try {
            return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable th) {
            return false;
        }
    }

    public static String[] missingRuntime(Context context) {
        List<String> list = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33) {
            if (!granted(context, "android.permission.READ_MEDIA_AUDIO")) {
                list.add("android.permission.READ_MEDIA_AUDIO");
            }
        } else if (Build.VERSION.SDK_INT >= 23) {
            if (!granted(context, "android.permission.READ_EXTERNAL_STORAGE")) {
                list.add("android.permission.READ_EXTERNAL_STORAGE");
            }
        }
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT <= 28) {
            if (!granted(context, "android.permission.WRITE_EXTERNAL_STORAGE")) {
                list.add("android.permission.WRITE_EXTERNAL_STORAGE");
            }
        }
        return list.toArray(new String[0]);
    }

    public static boolean needsAllFiles(Context context) {
        if (Build.VERSION.SDK_INT < 30) {
            return false;
        }
        try {
            return !Environment.isExternalStorageManager();
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean hasAll(Context context) {
        return missingRuntime(context).length == 0 && !needsAllFiles(context);
    }

    public static boolean wasRequested(Context context, String permission) {
        try {
            return context.getApplicationContext().getSharedPreferences(SP, 0)
                    .getBoolean("asked_" + permission, false);
        } catch (Throwable th) {
            return false;
        }
    }

    public static void markRequested(Context context, String permission) {
        try {
            SharedPreferences sp = context.getApplicationContext().getSharedPreferences(SP, 0);
            sp.edit().putBoolean("asked_" + permission, true).apply();
        } catch (Throwable ignored) {
        }
    }
}
