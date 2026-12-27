package com.xjcheng.musictageditor.glass;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.provider.Settings;
import java.io.File;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/* 运行环境校验：无网络、Root、抓包/代理环境均不允许运行 */
public final class Guard {
    public static class Result {
        public boolean ok;
        public String title;
        public String reason;

        Result(boolean ok, String title, String reason) {
            this.ok = ok;
            this.title = title;
            this.reason = reason;
        }
    }

    private static final String[] ROOT_PATHS = {
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/su/xbin/su",
            "/data/local/bin/su", "/data/local/xbin/su", "/data/local/su",
            "/system/app/Superuser.apk", "/system/app/SuperSU.apk", "/system/app/Kinguser.apk",
            "/data/adb/magisk", "/data/adb/magisk.img", "/data/adb/modules", "/sbin/.magisk",
            "/system/bin/failsafe/su", "/system/xbin/daemonsu", "/system/etc/init.d/99SuperSUDaemon"
    };

    private Guard() {
    }

    public static Result check(Context context) {
        String root = detectRoot();
        if (root != null) {
            return new Result(false, "设备环境异常", "当前设备环境不受支持，请恢复系统环境后重试。");
        }
        String proxy = detectProxy(context);
        if (proxy != null) {
            return new Result(false, "网络环境异常", "请关闭代理、VPN 或抓包工具后重试。");
        }
        if (!hasNetwork(context)) {
            return new Result(false, "当前无网络", "本应用需要在联网环境下运行，请连接网络后点击「重试」。");
        }
        return new Result(true, null, null);
    }

    private static String detectRoot() {
        try {
            String tags = Build.TAGS;
            if (tags != null && tags.contains("test-keys")) {
                return "系统版本为测试签名（test-keys）";
            }
            for (String path : ROOT_PATHS) {
                try {
                    if (new File(path).exists()) {
                        return "存在 " + path;
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String detectProxy(Context context) {
        try {
            String host = System.getProperty("http.proxyHost");
            String port = System.getProperty("http.proxyPort");
            if (host != null && host.length() > 0 && !"0".equals(port)) {
                return "系统属性代理 " + host + ":" + port;
            }
            String httpsHost = System.getProperty("https.proxyHost");
            if (httpsHost != null && httpsHost.length() > 0) {
                return "HTTPS 代理 " + httpsHost;
            }
        } catch (Throwable ignored) {
        }
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm != null) {
                    Network network = cm.getActiveNetwork();
                    if (network != null) {
                        LinkProperties lp = cm.getLinkProperties(network);
                        if (lp != null && lp.getHttpProxy() != null) {
                            return "系统代理 " + lp.getHttpProxy().toString();
                        }
                        NetworkCapabilities nc = cm.getNetworkCapabilities(network);
                        if (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                            return "当前网络为 VPN 网络";
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            String globalProxy = Settings.Global.getString(context.getContentResolver(), "http_proxy");
            if (globalProxy != null && globalProxy.length() > 0 && !"null".equals(globalProxy) && !":0".equals(globalProxy)) {
                return "全局代理设置 " + globalProxy;
            }
        } catch (Throwable ignored) {
        }
        try {
            List<NetworkInterface> list = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface nif : list) {
                try {
                    if (!nif.isUp()) {
                        continue;
                    }
                    String name = nif.getName() == null ? "" : nif.getName().toLowerCase(Locale.ROOT);
                    if (name.startsWith("tun") || name.startsWith("ppp") || name.startsWith("pptp") || name.startsWith("wg") || name.startsWith("ipsec")) {
                        return "检测到虚拟网卡 " + name;
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean hasNetwork(Context context) {
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                return false;
            }
            if (Build.VERSION.SDK_INT >= 23) {
                Network network = cm.getActiveNetwork();
                if (network == null) {
                    return false;
                }
                NetworkCapabilities nc = cm.getNetworkCapabilities(network);
                if (nc == null) {
                    return false;
                }
                boolean internet = nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
                boolean validated = nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                return internet && validated;
            }
            android.net.NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Throwable ignored) {
            return true;
        }
    }
}
