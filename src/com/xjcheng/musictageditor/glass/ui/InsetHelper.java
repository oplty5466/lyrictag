package com.xjcheng.musictageditor.glass.ui;

import android.os.Build;
import android.view.DisplayCutout;
import android.view.View;
import android.view.WindowInsets;

/* 统一处理刘海屏、水滴屏、灵动岛等异形屏的安全区域 */
public final class InsetHelper {
    private InsetHelper() {
    }

    public static void apply(final View root) {
        if (root == null || Build.VERSION.SDK_INT < 23) {
            return;
        }
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                int extraTop = 0;
                int extraLeft = 0;
                int extraRight = 0;
                try {
                    int base = Ui.statusBarHeight(view.getContext());
                    int sysTop = insets.getSystemWindowInsetTop();
                    int cutTop = 0;
                    int cutLeft = 0;
                    int cutRight = 0;
                    if (Build.VERSION.SDK_INT >= 28) {
                        DisplayCutout dc = insets.getDisplayCutout();
                        if (dc != null) {
                            cutTop = dc.getSafeInsetTop();
                            cutLeft = dc.getSafeInsetLeft();
                            cutRight = dc.getSafeInsetRight();
                        }
                    }
                    extraTop = Math.max(0, Math.max(sysTop, cutTop) - base);
                    extraLeft = Math.max(0, cutLeft);
                    extraRight = Math.max(0, cutRight);
                } catch (Throwable ignored) {
                }
                if (view.getPaddingTop() != extraTop || view.getPaddingLeft() != extraLeft || view.getPaddingRight() != extraRight) {
                    view.setPadding(extraLeft, extraTop, extraRight, 0);
                }
                return insets;
            }
        });
        root.requestApplyInsets();
    }
}
