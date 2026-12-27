package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.view.View;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;

/* 页面模板缓存：本次运行期间已显示过的页面会缓存其画面，作为切换过渡的展开模板；
   缓存保存在静态内存中，仅当进程退出（用户整体退出应用）时释放。 */
public final class PageTemplates {
    private static final HashMap<String, byte[]> IMAGES = new HashMap<>();
    private static final HashMap<String, Boolean> DARK = new HashMap<>();

    private PageTemplates() {
    }

    public static void capture(final Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (activity instanceof EditorActivity) {
            return;
        }
        final String key = activity.getClass().getName();
        final boolean dark = Theme.isDark(activity);
        final View content = activity.findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        content.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    if (activity.isFinishing()) {
                        return;
                    }
                    int w = content.getWidth();
                    int h = content.getHeight();
                    if (w <= 0 || h <= 0) {
                        return;
                    }
                    Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
                    Canvas canvas = new Canvas(bmp);
                    content.draw(canvas);
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    bmp.compress(Bitmap.CompressFormat.JPEG, 86, out);
                    bmp.recycle();
                    byte[] data = out.toByteArray();
                    if (data != null && data.length > 0) {
                        synchronized (IMAGES) {
                            IMAGES.put(key, data);
                            DARK.put(key, Boolean.valueOf(dark));
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }, 420L);
    }

    public static Bitmap get(Activity source, Intent intent) {
        try {
            if (source == null || intent == null || intent.getComponent() == null) {
                return null;
            }
            String key = intent.getComponent().getClassName();
            if (EditorActivity.class.getName().equals(key)) {
                return null;
            }
            byte[] data;
            synchronized (IMAGES) {
                if (!DARK.containsKey(key)) {
                    return null;
                }
                if (DARK.get(key).booleanValue() != Theme.isDark(source)) {
                    return null;
                }
                data = IMAGES.get(key);
            }
            if (data == null || data.length == 0) {
                return null;
            }
            return BitmapFactory.decodeByteArray(data, 0, data.length);
        } catch (Throwable th) {
            return null;
        }
    }

    public static void clear() {
        synchronized (IMAGES) {
            IMAGES.clear();
            DARK.clear();
        }
    }
}
