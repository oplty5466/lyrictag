package com.xjcheng.musictageditor.glass.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import com.xjcheng.musictageditor.glass.Theme;

public class Toggle extends View {
    private boolean checked;
    private final float density;
    private Listener listener;
    private float pos;
    private final RectF rect;
    private final Paint thumb;
    private final Paint track;

    public interface Listener {
        void onChanged(boolean z);
    }

    private static int blend(int i, int i2, float f) {
        int i3 = (i >> 16) & 255;
        int i4 = (i >> 8) & 255;
        int i5 = i & 255;
        return ((int) (i5 + (((i2 & 255) - i5) * f))) | (-16777216) | (((int) (i3 + ((((i2 >> 16) & 255) - i3) * f))) << 16) | (((int) (i4 + ((((i2 >> 8) & 255) - i4) * f))) << 8);
    }

    public Toggle(Context context) {
        super(context);
        this.checked = false;
        this.pos = 0.0f;
        this.track = new Paint(1);
        Paint paint = new Paint(1);
        this.thumb = paint;
        this.rect = new RectF();
        this.density = context.getResources().getDisplayMetrics().density;
        paint.setColor(-1);
        setClickable(true);
    }

    public void setChecked(boolean z) {
        setChecked(z, false);
    }

    public void setChecked(boolean z, boolean z2) {
        this.checked = z;
        float f = z ? 1.0f : 0.0f;
        if (!z2) {
            this.pos = f;
            invalidate();
        } else {
            ValueAnimator ofFloat = ValueAnimator.ofFloat(this.pos, f);
            ofFloat.setDuration(160L);
            ofFloat.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator valueAnimator) {
                    Toggle.this.pos = ((Float) valueAnimator.getAnimatedValue()).floatValue();
                    Toggle.this.invalidate();
                }
            });
            ofFloat.start();
        }
    }

    public boolean isChecked() {
        return this.checked;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    protected void onMeasure(int i, int i2) {
        float f = this.density;
        setMeasuredDimension(resolveSize((int) (44.0f * f), i), resolveSize((int) (f * 26.0f), i2));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getWidth();
        float height = getHeight();
        float f = this.density;
        float f2 = f * 2.0f;
        float f3 = f * 10.0f;
        this.rect.set(f2, f2, width - f2, height - f2);
        this.track.setColor(blend(Theme.isDark(getContext()) ? -13750732 : -2500130, Theme.accent(getContext()), this.pos));
        canvas.drawRoundRect(this.rect, f3, f3, this.track);
        float f4 = height / 2.0f;
        float f5 = this.density;
        float f6 = (f4 - f2) - (f5 * 2.0f);
        canvas.drawCircle((f5 * 2.0f) + f2 + f6 + (this.pos * (((width - (f2 * 2.0f)) - (f5 * 4.0f)) - (2.0f * f6))), f4, f6, this.thumb);
    }

    @Override
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() == 1) {
            boolean z = !this.checked;
            this.checked = z;
            setChecked(z, true);
            Listener listener = this.listener;
            if (listener != null) {
                listener.onChanged(this.checked);
            }
        }
        return true;
    }
}
