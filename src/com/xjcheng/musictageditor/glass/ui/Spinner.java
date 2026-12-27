package com.xjcheng.musictageditor.glass.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import com.xjcheng.musictageditor.glass.Theme;

public class Spinner extends View {
    private float angle;
    private final Paint arc;
    private final RectF rect;
    private boolean spinning;
    private final Paint track;

    public Spinner(Context context) {
        super(context);
        Paint paint = new Paint(1);
        this.track = paint;
        Paint paint2 = new Paint(1);
        this.arc = paint2;
        this.rect = new RectF();
        this.angle = 0.0f;
        this.spinning = false;
        float f = context.getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        float f2 = f * 2.2f;
        paint.setStrokeWidth(f2);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Theme.isDark(context) ? -13750732 : -2302751);
        paint2.setStyle(Paint.Style.STROKE);
        paint2.setStrokeWidth(f2);
        paint2.setStrokeCap(Paint.Cap.ROUND);
        paint2.setColor(Theme.accent(context));
    }

    public void start() {
        if (this.spinning) {
            return;
        }
        this.spinning = true;
        postInvalidateOnAnimation();
    }

    public void stop() {
        this.spinning = false;
        invalidate();
    }

    public void setPull(float progress) {
        if (this.spinning) {
            return;
        }
        float p = Math.max(0.0f, Math.min(1.0f, progress));
        this.angle = p * 300.0f;
        invalidate();
    }

    public boolean isSpinning() {
        return this.spinning;
    }

    @Override
    protected void onMeasure(int i, int i2) {
        int i3 = (int) (getResources().getDisplayMetrics().density * 24.0f);
        int min = Math.min(resolveSize(i3, i), resolveSize(i3, i2));
        setMeasuredDimension(min, min);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getWidth();
        float height = getHeight();
        float min = (Math.min(width, height) / 2.0f) - this.arc.getStrokeWidth();
        float f = width / 2.0f;
        float f2 = height / 2.0f;
        this.rect.set(f - min, f2 - min, f + min, f2 + min);
        canvas.drawCircle(f, f2, min, this.track);
        canvas.drawArc(this.rect, this.angle, 90.0f, false, this.arc);
        if (this.spinning) {
            float f3 = this.angle + 9.0f;
            this.angle = f3;
            if (f3 >= 360.0f) {
                this.angle = f3 - 360.0f;
            }
            postInvalidateOnAnimation();
        }
    }
}
