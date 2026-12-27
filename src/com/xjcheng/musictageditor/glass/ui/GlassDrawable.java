package com.xjcheng.musictageditor.glass.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import com.xjcheng.musictageditor.glass.Theme;
public class GlassDrawable extends Drawable {
    private final int borderColor;
    private final boolean dark;
    private final float density;
    private final int fillColor;
    private final float radius;
    private final Paint fill = new Paint(1);
    private final Paint stroke = new Paint(1);
    private final RectF rect = new RectF();

    @Override
    public int getOpacity() {
        return -3;
    }

    @Override
    public void setAlpha(int i) {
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
        this.stroke.setStyle(Paint.Style.STROKE);
        this.stroke.setStrokeWidth(Math.max(1.0f, this.density));
        this.stroke.setColor(this.borderColor);
        RectF rectF = this.rect;
        float f = this.density * 0.5f;
        rectF.inset(f, f);
        canvas.drawRoundRect(this.rect, min, min, this.stroke);
    }

    @Override
    public void getOutline(Outline outline) {
        RectF rectF = new RectF(getBounds());
        outline.setRoundRect(getBounds(), Math.max(0.0f, Math.min(this.radius, Math.min(rectF.width(), rectF.height()) / 2.0f)));
    }
}
