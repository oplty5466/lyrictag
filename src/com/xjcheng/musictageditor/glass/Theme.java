package com.xjcheng.musictageditor.glass;

import android.content.Context;

public final class Theme {
    public static final int R_LARGE = 22;
    public static final int R_MEDIUM = 14;
    public static final int R_SMALL = 8;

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
        return isDark(context) ? 0xFF080D17 : 0xFFF3F6FC;
    }

    public static int card(Context context) {
        return isDark(context) ? 0xFF141C2B : 0xFFFFFFFF;
    }

    public static int card2(Context context) {
        return isDark(context) ? 0xFF1B2436 : 0xFFF7FAFF;
    }

    public static int label(Context context) {
        return isDark(context) ? 0xFFF4F7FD : 0xFF101828;
    }

    public static int label2(Context context) {
        return isDark(context) ? 0xFF9AA8C2 : 0xFF667085;
    }

    public static int label3(Context context) {
        return isDark(context) ? 0xFF6B7A96 : 0xFF98A2B3;
    }

    public static int sep(Context context) {
        return isDark(context) ? 0xFF232E44 : 0xFFE6ECF5;
    }

    public static int fill(Context context) {
        return isDark(context) ? 0xFF1E2A40 : 0xFFEAF1FB;
    }

    public static int accent(Context context) {
        return isDark(context) ? 0xFF6AA6FF : 0xFF2F7BFF;
    }

    public static int accent2(Context context) {
        return isDark(context) ? 0xFF45C4E8 : 0xFF24B8E6;
    }

    public static int heroStart(Context context) {
        return isDark(context) ? 0xFF1B3A7A : 0xFF3A7CFF;
    }

    public static int heroEnd(Context context) {
        return isDark(context) ? 0xFF16305F : 0xFF5BB0FF;
    }

    public static int green(Context context) {
        return accent(context);
    }

    public static int glassFill(Context context) {
        return isDark(context) ? 0xE8151F30 : 0xF2FFFFFF;
    }

    public static int glassBorder(Context context) {
        return isDark(context) ? 0x30FFFFFF : 0x1A2F5EA8;
    }
}
