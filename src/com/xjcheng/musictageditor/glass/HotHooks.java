package com.xjcheng.musictageditor.glass;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import dalvik.system.DexClassLoader;
import java.io.File;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 热更新加载器：启动时加载 hotfix/patch.dex，通过约定的入口与宿主交互。
 * 补丁入口：
 *   public static int version()
 *   public static String hook(String key, String fallback)
 * 宿主支持的常用配置键（可由补丁 hook 或服务端下发字段提供）：
 *   app_name / version_name / icon_variant(默认 default / lyrictag / beta)
 * 其余任意字符串可经 Loc.t -> HotHooks.overrideText 被补丁覆盖，补丁也可注册生命周期回调扩展功能。
 */
public final class HotHooks {
    private static final String SP = "hotfix_prefs";
    private static final String HOT_CLASS = "com.xjcheng.musictageditor.glass.hot.HotEntry";
    private static final Object LOCK = new Object();
    private static final Object CACHE_LOCK = new Object();
    private static final Map<String, String> TEXT_OVERRIDES = new HashMap<>();
    private static final Set<String> TEXT_MISSES = new HashSet<>();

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
                applyLauncherOverride(app);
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

    /** 读取热更配置：优先补丁 hook，其次服务端可选的 cfg_* 字段，最后返回 fallback。 */
    public static String string(Context context, String key, String fallback) {
        String hooked = hook(context, key, null);
        if (hooked != null && hooked.length() > 0) {
            return hooked;
        }
        if (context != null) {
            try {
                SharedPreferences sp = context.getApplicationContext().getSharedPreferences(SP, 0);
                String cfg = sp.getString("cfg_" + key, "");
                if (cfg != null && cfg.length() > 0) {
                    return cfg;
                }
            } catch (Throwable ignored) {
            }
        }
        return fallback;
    }

    public static String appName(Context context, String fallback) {
        return string(context, "app_name", fallback);
    }

    public static String versionName(Context context, String fallback) {
        return string(context, "version_name", fallback);
    }

    public static String displayVersion(Context context, String fallback) {
        return string(context, "version_name", fallback);
    }

    /** 供 Loc.t 调用的文本覆盖：补丁 hook 可改写任意界面文案，命中结果会按原文缓存。 */
    public static String overrideText(String key) {
        if (hookMethod == null || key == null || key.length() == 0) {
            return null;
        }
        synchronized (CACHE_LOCK) {
            String cached = TEXT_OVERRIDES.get(key);
            if (cached != null) {
                return cached;
            }
            if (TEXT_MISSES.contains(key)) {
                return null;
            }
        }
        String rv = hook(null, key, null);
        synchronized (CACHE_LOCK) {
            if (rv != null && rv.length() > 0) {
                if (TEXT_OVERRIDES.size() < 4096) {
                    TEXT_OVERRIDES.put(key, rv);
                }
                return rv;
            }
            if (TEXT_MISSES.size() < 8192) {
                TEXT_MISSES.add(key);
            }
        }
        return null;
    }

    /** 切换桌面图标与名称：通过预置 activity-alias 实现，无需重装即可在 default / lyrictag / beta 之间切换。 */
    public static void applyLauncherOverride(Context context) {
        if (context == null) {
            return;
        }
        try {
            Context app = context.getApplicationContext();
            String variant = string(app, "icon_variant", "default");
            if (variant == null) {
                variant = "default";
            }
            variant = variant.trim().toLowerCase(java.util.Locale.US);
            String target;
            if ("lyrictag".equals(variant) || "blue".equals(variant) || "alt".equals(variant)) {
                target = "LauncherLyricTag";
            } else if ("beta".equals(variant) || "orange".equals(variant) || "second".equals(variant)) {
                target = "LauncherBeta";
            } else {
                target = "LauncherDefault";
            }
            SharedPreferences sp = app.getSharedPreferences(SP, 0);
            String applied = sp.getString("applied_icon_variant", "");
            if (target.equals(applied)) {
                return;
            }
            if ("LauncherDefault".equals(target) && applied.length() == 0) {
                sp.edit().putString("applied_icon_variant", target).apply();
                return;
            }
            PackageManager pm = app.getPackageManager();
            String pkg = app.getPackageName();
            String[] aliases = new String[]{"LauncherDefault", "LauncherLyricTag", "LauncherBeta"};
            for (int i = 0; i < aliases.length; i++) {
                ComponentName cn = new ComponentName(pkg, pkg + "." + aliases[i]);
                int want = aliases[i].equals(target)
                        ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
                int now = pm.getComponentEnabledSetting(cn);
                if (now != want) {
                    pm.setComponentEnabledSetting(cn, want, PackageManager.DONT_KILL_APP);
                }
            }
            sp.edit().putString("applied_icon_variant", target).apply();
        } catch (Throwable ignored) {
        }
    }
}
