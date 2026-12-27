package com.xjcheng.musictageditor.glass.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

/** 将当前界面截取为低分辨率位图并做轻量模糊，作为磨砂玻璃弹窗后的静态背景。 */
public final class BlurUtil {
    private BlurUtil() {
    }

    public static Bitmap captureBlurred(View view, float blurRadius) {
        if (view == null) {
            return null;
        }
        int w = view.getWidth();
        int h = view.getHeight();
        if (w <= 0 || h <= 0) {
            return null;
        }
        try {
            int scale = 10;
            int sw = Math.max(1, w / scale);
            int sh = Math.max(1, h / scale);
            Bitmap small = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(small);
            float sx = sw / (float) w;
            float sy = sh / (float) h;
            canvas.scale(sx, sy);
            view.draw(canvas);
            int radius = Math.max(1, Math.round(blurRadius * sx));
            boxBlur(small, Math.max(1, radius));
            return small;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void boxBlur(Bitmap bitmap, int radius) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int[] src = new int[w * h];
        bitmap.getPixels(src, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        int[] dst = new int[w * h];
        for (int pass = 0; pass < 2; pass++) {
            blurHorizontal(src, tmp, w, h, radius);
            blurVertical(tmp, dst, w, h, radius);
            System.arraycopy(dst, 0, src, 0, src.length);
        }
        bitmap.setPixels(src, 0, w, 0, 0, w, h);
    }

    private static void blurHorizontal(int[] src, int[] dst, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int a = 0, rr = 0, gg = 0, bb = 0;
            for (int x = -r; x <= r; x++) {
                int p = src[row + clamp(x, 0, w - 1)];
                a += (p >>> 24) & 0xFF;
                rr += (p >>> 16) & 0xFF;
                gg += (p >>> 8) & 0xFF;
                bb += p & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                dst[row + x] = ((a / div) << 24) | ((rr / div) << 16) | ((gg / div) << 8) | (bb / div);
                int out = src[row + clamp(x - r, 0, w - 1)];
                int in = src[row + clamp(x + r + 1, 0, w - 1)];
                a += ((in >>> 24) & 0xFF) - ((out >>> 24) & 0xFF);
                rr += ((in >>> 16) & 0xFF) - ((out >>> 16) & 0xFF);
                gg += ((in >>> 8) & 0xFF) - ((out >>> 8) & 0xFF);
                bb += (in & 0xFF) - (out & 0xFF);
            }
        }
    }

    private static void blurVertical(int[] src, int[] dst, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int x = 0; x < w; x++) {
            int a = 0, rr = 0, gg = 0, bb = 0;
            for (int y = -r; y <= r; y++) {
                int p = src[clamp(y, 0, h - 1) * w + x];
                a += (p >>> 24) & 0xFF;
                rr += (p >>> 16) & 0xFF;
                gg += (p >>> 8) & 0xFF;
                bb += p & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                dst[y * w + x] = ((a / div) << 24) | ((rr / div) << 16) | ((gg / div) << 8) | (bb / div);
                int out = src[clamp(y - r, 0, h - 1) * w + x];
                int in = src[clamp(y + r + 1, 0, h - 1) * w + x];
                a += ((in >>> 24) & 0xFF) - ((out >>> 24) & 0xFF);
                rr += ((in >>> 16) & 0xFF) - ((out >>> 16) & 0xFF);
                gg += ((in >>> 8) & 0xFF) - ((out >>> 8) & 0xFF);
                bb += (in & 0xFF) - (out & 0xFF);
            }
        }
    }

    private static int clamp(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }
}
