package com.xjcheng.musictageditor.glass.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import com.xjcheng.musictageditor.glass.Theme;

/**
 * 磨砂玻璃面板：高不透明度半透明底、细噪点磨砂纹理与克制的边缘描边。
 * 不使用白色高光或斜向反光，避免塑料感与白色闪光。
 */
public class GlassDrawable extends Drawable {
    private static Bitmap sNoise;

    private final int borderColor;
    private final boolean dark;
    private final float density;
    private final int fillColor;
    private final float radius;
    private final Paint fill = new Paint(1);
    private final Paint noisePaint = new Paint(1);
    private final Paint stroke = new Paint(1);
    private final RectF rect = new RectF();

    @Override
    public int getOpacity() {
        return -3;
    }

    @Override
    public void setAlpha(int i) {
        this.fill.setAlpha(i);
        this.noisePaint.setAlpha(i);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    public GlassDrawable(Context context, float f) {
        this.radius = f;
        this.density = context.getResources().getDisplayMetrics().density;
        this.dark = Theme.isDark(context);
        this.fillColor = Theme.glassFill(context);
        this.borderColor = Theme.glassBorder(context);
        this.fill.setStyle(Paint.Style.FILL);
        this.stroke.setStyle(Paint.Style.STROKE);
        this.stroke.setStrokeWidth(Math.max(1.0f, this.density));
        this.noisePaint.setStyle(Paint.Style.FILL);
    }

    private static Bitmap noise() {
        if (sNoise == null) {
            int size = 48;
            int[] pixels = new int[size * size];
            long seed = 0x9E3779B97F4A7C15L;
            for (int i = 0; i < pixels.length; i++) {
                seed ^= seed << 13;
                seed ^= seed >>> 7;
                seed ^= seed << 17;
                int v = (int) ((seed >>> 24) & 0xFF);
                int a = v > 128 ? 20 : 8;
                pixels[i] = (a << 24) | (v << 16) | (v << 8) | v;
            }
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            bitmap.setPixels(pixels, 0, size, 0, 0, size, size);
            sNoise = bitmap;
        }
        return sNoise;
    }

    @Override
    public void draw(Canvas canvas) {
        this.rect.set(getBounds());
        if (this.rect.width() <= 0.0f || this.rect.height() <= 0.0f) {
            return;
        }
        float min = Math.min(this.radius, Math.min(this.rect.width(), this.rect.height()) / 2.0f);
        this.fill.setColor(this.fillColor);
        canvas.drawRoundRect(this.rect, min, min, this.fill);

        int save = canvas.save();
        android.graphics.Path clipPath = new android.graphics.Path();
        clipPath.addRoundRect(this.rect, min, min, android.graphics.Path.Direction.CW);
        canvas.clipPath(clipPath);
        this.noisePaint.setShader(new BitmapShader(noise(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        this.noisePaint.setAlpha(this.dark ? 12 : 8);
        canvas.drawRect(this.rect, this.noisePaint);
        canvas.restoreToCount(save);

        this.stroke.setColor(this.borderColor);
        RectF border = new RectF(this.rect);
        float half = this.density * 0.5f;
        border.inset(half, half);
        canvas.drawRoundRect(border, Math.max(0.0f, min - half), Math.max(0.0f, min - half), this.stroke);
    }

    @Override
    public void getOutline(Outline outline) {
        RectF rectF = new RectF(getBounds());
        outline.setRoundRect(getBounds(), Math.max(0.0f, Math.min(this.radius, Math.min(rectF.width(), rectF.height()) / 2.0f)));
    }
}
