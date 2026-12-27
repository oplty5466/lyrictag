package com.xjcheng.musictageditor.glass;

import android.content.Context;
import android.content.SharedPreferences;
import dalvik.system.DexClassLoader;
import java.io.File;
import java.lang.reflect.Method;

/* 热更新加载器：启动时加载服务器下发的补丁 dex，通过 HotEntry.hook 提供可热更的文案与配置 */
public final class HotHooks {
    private static final String SP = "hotfix_prefs";
    private static final String HOT_CLASS = "com.xjcheng.musictageditor.glass.hot.HotEntry";
    private static final Object LOCK = new Object();
    private static boolean inited = false;
    private static Method hookMethod;
    private static int loadedVersion = 0;
    private static String loadedName = "";

    private HotHooks() {
    }

    public static void prepareAndInit(Context context) {
        if (context == null) {
            return;
        }
        synchronized (LOCK) {
            if (inited) {
                return;
            }
            inited = true;
            try {
                Context app = context.getApplicationContext();
                SharedPreferences sp = app.getSharedPreferences(SP, 0);
                File dir = new File(app.getFilesDir(), "hotfix");
                File dex = new File(dir, "patch.dex");
                if (!dex.exists() || dex.length() <= 0) {
                    return;
                }
                File opt = new File(dir, "opt");
                if (!opt.exists()) {
                    opt.mkdirs();
                }
                DexClassLoader loader = new DexClassLoader(dex.getAbsolutePath(), opt.getAbsolutePath(), null, app.getClassLoader());
                Class<?> cls = Class.forName(HOT_CLASS, true, loader);
                Method ver = cls.getMethod("version");
                Method hook = cls.getMethod("hook", String.class, String.class);
                Object rv = ver.invoke(null);
                int v = rv instanceof Integer ? ((Integer) rv).intValue() : 0;
                if (v <= 0) {
                    return;
                }
                hookMethod = hook;
                loadedVersion = v;
                loadedName = sp.getString("downloaded_name", "");
                int applied = sp.getInt("applied_version", 0);
                if (applied != v) {
                    sp.edit().putInt("applied_version", v).putString("applied_name", loadedName).remove("restart_attempted_version").apply();
                }
            } catch (Throwable th) {
                hookMethod = null;
                loadedVersion = 0;
                try {
                    new File(new File(context.getApplicationContext().getFilesDir(), "hotfix"), "patch.dex").delete();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static int appliedVersion(Context context) {
        if (loadedVersion > 0) {
            return loadedVersion;
        }
        try {
            return context.getApplicationContext().getSharedPreferences(SP, 0).getInt("applied_version", 0);
        } catch (Throwable th) {
            return 0;
        }
    }

    public static String appliedName(Context context) {
        if (loadedVersion > 0 && loadedName != null && loadedName.length() > 0) {
            return loadedName;
        }
        try {
            return context.getApplicationContext().getSharedPreferences(SP, 0).getString("applied_name", "");
        } catch (Throwable th) {
            return "";
        }
    }

    public static String hook(Context context, String key, String fallback) {
        Method m = hookMethod;
        if (m == null) {
            return fallback;
        }
        try {
            Object rv = m.invoke(null, key, fallback);
            if (rv instanceof String) {
                return (String) rv;
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }
}
