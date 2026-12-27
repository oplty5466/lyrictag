package com.xjcheng.musictageditor.glass.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import com.xjcheng.musictageditor.glass.Theme;

/** 输入框聚焦背景：聚焦时底色轻微染色、描边渐显；下划线模式从左向右展开强调线。 */
public class FocusDrawable extends Drawable {
    private final int accent;
    private final float density;
    private final int normalFill;
    private final int focusFill;
    private final boolean lineOnly;
    private final Paint fillPaint = new Paint(1);
    private final Paint linePaint = new Paint(1);
    private final Paint strokePaint = new Paint(1);
    private final float radius;
    private final RectF rect = new RectF();
    private float progress;

    public FocusDrawable(Context context, float radiusDp, boolean lineOnly) {
        this.radius = Ui.dp(context, radiusDp);
        this.density = context.getResources().getDisplayMetrics().density;
        this.lineOnly = lineOnly;
        this.accent = Theme.accent(context);
        this.normalFill = Theme.fill(context);
        this.focusFill = blend(this.normalFill, this.accent, 0.12f);
        this.fillPaint.setStyle(Paint.Style.FILL);
        this.strokePaint.setStyle(Paint.Style.STROKE);
        this.linePaint.setStyle(Paint.Style.STROKE);
        this.linePaint.setStrokeCap(Paint.Cap.ROUND);
        this.linePaint.setStrokeWidth(Math.max(1.0f, this.density * 1.6f));
    }

    public void setProgress(float p) {
        this.progress = Math.max(0.0f, Math.min(1.0f, p));
        invalidateSelf();
    }

    private static int blend(int from, int to, float t) {
        float inv = 1.0f - t;
        int a = Math.round(((from >>> 24) & 0xFF) * inv + ((to >>> 24) & 0xFF) * t);
        int r = Math.round(((from >>> 16) & 0xFF) * inv + ((to >>> 16) & 0xFF) * t);
        int g = Math.round(((from >>> 8) & 0xFF) * inv + ((to >>> 8) & 0xFF) * t);
        int b = Math.round((from & 0xFF) * inv + (to & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    public void draw(Canvas canvas) {
        this.rect.set(getBounds());
        if (this.rect.width() <= 0.0f || this.rect.height() <= 0.0f) {
            return;
        }
        if (this.lineOnly) {
            float y = this.rect.bottom - Math.max(1.0f, this.density * 0.8f);
            float startX = this.rect.left;
            float endX = startX + this.rect.width() * this.progress;
            if (this.progress > 0.001f) {
                canvas.drawLine(startX, y, endX, y, this.linePaint);
            }
            return;
        }
        this.fillPaint.setColor(blend(this.normalFill, this.focusFill, this.progress));
        canvas.drawRoundRect(this.rect, this.radius, this.radius, this.fillPaint);
        if (this.progress > 0.001f) {
            int strokeColor = (Math.round(255.0f * this.progress) << 24) | (this.accent & 0x00FFFFFF);
            this.strokePaint.setColor(strokeColor);
            this.strokePaint.setStrokeWidth(Math.max(1.0f, this.density * 1.4f));
            float inset = this.strokePaint.getStrokeWidth() / 2.0f;
            RectF border = new RectF(this.rect);
            border.inset(inset, inset);
            canvas.drawRoundRect(border, Math.max(0.0f, this.radius - inset), Math.max(0.0f, this.radius - inset), this.strokePaint);
        }
    }

    @Override
    public int getOpacity() {
        return -3;
    }

    @Override
    public void setAlpha(int alpha) {
        this.fillPaint.setAlpha(alpha);
        this.linePaint.setAlpha(alpha);
        this.strokePaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }
}
