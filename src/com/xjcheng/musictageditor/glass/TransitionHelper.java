package com.xjcheng.musictageditor.glass;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import com.xjcheng.musictageditor.glass.ui.Ui;

/* 页面过渡：从点击的按钮/卡片中心向外扩散展开目标页面模板；
   本次运行内访问过的页面使用缓存模板扩散，未访问过的页面使用当前主题的纯色背景扩散并淡入新页面 */
public final class TransitionHelper {
    private static final String OVERLAY_TAG = "mtg_page_transition";
    public static final String EXTRA_SOFT_ENTER = "mtg_soft_enter";
    private static boolean suppressNextAnim = false;

    private TransitionHelper() {
    }

    public static boolean consumeSuppressAnim() {
        boolean b = suppressNextAnim;
        suppressNextAnim = false;
        return b;
    }

    public static void open(Activity activity, View trigger, Intent intent) {
        animate(activity, trigger, intent, -1, 0, false);
    }

    public static void openForResult(Activity activity, View trigger, Intent intent, int requestCode) {
        animate(activity, trigger, intent, requestCode, 0, false);
    }

    public static void openWithColor(Activity activity, View trigger, Intent intent, int color) {
        animate(activity, trigger, intent, -1, color, true);
    }

    private static void animate(final Activity activity, final View trigger, final Intent intent, final int requestCode, final int color, final boolean hasColor) {
        if (activity == null || activity.isFinishing() || intent == null) {
            return;
        }
        if (trigger == null || trigger.getWidth() <= 0 || trigger.getHeight() <= 0) {
            launch(activity, intent, requestCode, false);
            return;
        }
        final ViewGroup content = (ViewGroup) activity.findViewById(android.R.id.content);
        if (content == null || content.getWidth() <= 0 || content.getHeight() <= 0) {
            launch(activity, intent, requestCode, false);
            return;
        }
        View old = content.findViewWithTag(OVERLAY_TAG);
        if (old != null) {
            content.removeView(old);
        }

        final Bitmap template;
        if (hasColor) {
            template = null;
        } else {
            template = PageTemplates.get(activity, intent);
        }
        final int fallbackColor = hasColor ? color : Theme.bg(activity);

        final int w = trigger.getWidth();
        final int h = trigger.getHeight();
        int[] tLoc = new int[2];
        int[] cLoc = new int[2];
        trigger.getLocationOnScreen(tLoc);
        content.getLocationOnScreen(cLoc);
        final float startL = tLoc[0] - cLoc[0];
        final float startT = tLoc[1] - cLoc[1];
        final float startR = startL + w;
        final float startB = startT + h;
        final float startRadius = Math.min(h * 0.5f, Ui.dp(activity, 18.0f));
        final int cw = content.getWidth();
        final int ch = content.getHeight();

        final RevealView reveal = new RevealView(activity);
        reveal.setLayer(template, fallbackColor, new RectF(startL, startT, startR, startB), startRadius);

        final FrameLayout overlay = new FrameLayout(activity);
        overlay.setTag(OVERLAY_TAG);
        overlay.setClickable(true);
        overlay.addView(reveal, new FrameLayout.LayoutParams(-1, -1));
        try {
            content.addView(overlay, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Throwable th) {
            launch(activity, intent, requestCode, false);
            return;
        }

        final boolean noTemplate = template == null;
        ValueAnimator animator = ValueAnimator.ofFloat(0.0f, 1.0f);
        animator.setDuration(680L);
        animator.setInterpolator(new PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f));
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator valueAnimator) {
                float p = ((Float) valueAnimator.getAnimatedValue()).floatValue();
                float e = 1.0f - (float) Math.pow(1.0f - p, 2.3f);
                RectF rect = new RectF(
                        startL * (1.0f - e),
                        startT * (1.0f - e),
                        startR * (1.0f - e) + cw * e,
                        startB * (1.0f - e) + ch * e);
                reveal.setShape(rect, startRadius * (1.0f - e));
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean launched = false;

            private void finishLaunch() {
                if (launched) {
                    return;
                }
                launched = true;
                launch(activity, intent, requestCode, noTemplate);
                overlay.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        ViewParent parent = overlay.getParent();
                        if (parent instanceof ViewGroup) {
                            ((ViewGroup) parent).removeView(overlay);
                        }
                    }
                }, 1200L);
            }

            @Override
            public void onAnimationEnd(Animator animator) {
                finishLaunch();
            }

            @Override
            public void onAnimationCancel(Animator animator) {
                finishLaunch();
            }
        });
        animator.start();
    }

    private static void launch(Activity activity, Intent intent, int requestCode, boolean softEnter) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (softEnter) {
            intent.putExtra(EXTRA_SOFT_ENTER, true);
        } else {
            intent.removeExtra(EXTRA_SOFT_ENTER);
        }
        suppressNextAnim = true;
        if (requestCode >= 0) {
            activity.startActivityForResult(intent, requestCode);
        } else {
            activity.startActivity(intent);
        }
    }

    private static final class RevealView extends View {
        private Bitmap bitmap;
        private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint colorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF shape = new RectF();
        private final RectF dst = new RectF();
        private float radius;

        RevealView(Context context) {
            super(context);
        }

        void setLayer(Bitmap bmp, int color, RectF rect, float r) {
            this.bitmap = bmp;
            this.colorPaint.setColor(color);
            this.shape.set(rect);
            this.radius = r;
            invalidate();
        }

        void setShape(RectF rect, float r) {
            this.shape.set(rect);
            this.radius = Math.max(0.0f, r);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            canvas.save();
            path.reset();
            if (radius <= 0.5f) {
                path.addRect(shape.left, shape.top, shape.right, shape.bottom, Path.Direction.CW);
            } else {
                path.addRoundRect(shape, radius, radius, Path.Direction.CW);
            }
            canvas.clipPath(path);
            if (bitmap != null && !bitmap.isRecycled()) {
                dst.set(0.0f, 0.0f, w, h);
                canvas.drawBitmap(bitmap, null, dst, bitmapPaint);
            } else {
                canvas.drawColor(colorPaint.getColor());
            }
            canvas.restore();
        }
    }
}
