package com.xjcheng.musictageditor.glass;

import android.content.Context;

public final class Theme {
    public static final int R_LARGE = 16;
    public static final int R_MEDIUM = 10;
    public static final int R_SMALL = 6;

    private Theme() {
    }

    public static int destructive(Context context) {
        return 0xFFE5484D;
    }

    public static boolean isDark(Context context) {
        int themeMode = Prefs.themeMode(context);
        if (themeMode == 1) {
            return false;
        }
        return themeMode == 2 || (context.getResources().getConfiguration().uiMode & 48) == 32;
    }

    public static int bg(Context context) {
        return isDark(context) ? 0xFF0B0B0D : 0xFFF4F4F6;
    }

    public static int card(Context context) {
        return isDark(context) ? 0xFF17171A : 0xFFFFFFFF;
    }

    public static int card2(Context context) {
        return isDark(context) ? 0xFF1F1F23 : 0xFFFAFAFC;
    }

    public static int label(Context context) {
        return isDark(context) ? 0xFFF5F5F7 : 0xFF111114;
    }

    public static int label2(Context context) {
        return isDark(context) ? 0xFF9A9AA3 : 0xFF6B6B73;
    }

    public static int label3(Context context) {
        return isDark(context) ? 0xFF63636B : 0xFFA4A4AC;
    }

    public static int sep(Context context) {
        return isDark(context) ? 0xFF2A2A2F : 0xFFE7E7EC;
    }

    public static int fill(Context context) {
        return isDark(context) ? 0xFF242429 : 0xFFECECEF;
    }

    public static int accent(Context context) {
        return isDark(context) ? 0xFF5B8CFF : 0xFF2E6BFF;
    }

    public static int green(Context context) {
        return accent(context);
    }

    public static int glassFill(Context context) {
        return isDark(context) ? 0xE61B1B1F : 0xE6FFFFFF;
    }

    public static int glassBorder(Context context) {
        return isDark(context) ? 0x26FFFFFF : 0x14000000;
    }
}
