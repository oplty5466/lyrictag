package com.xjcheng.musictageditor.glass;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.widget.Toast;

/* 轻量网络状态判断：只检查是否存在可用网络，不做代理、VPN、抓包或服务器强校验。 */
public final class Net {
    private Net() {
    }

    public static boolean hasNetwork(Context context) {
        if (context == null) {
            return false;
        }
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                return false;
            }
            if (Build.VERSION.SDK_INT >= 23) {
                Network network = cm.getActiveNetwork();
                if (network == null) {
                    return false;
                }
                NetworkCapabilities caps = cm.getNetworkCapabilities(network);
                return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            }
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean require(Context context) {
        if (hasNetwork(context)) {
            return true;
        }
        try {
            Toast.makeText(context.getApplicationContext(), "当前无网络，请联网后再试", Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
        return false;
    }
}