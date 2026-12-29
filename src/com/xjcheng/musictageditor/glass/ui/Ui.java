package com.xjcheng.musictageditor.glass.ui;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LayoutAnimationController;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.Loc;
import com.xjcheng.musictageditor.glass.R;
import com.xjcheng.musictageditor.glass.Theme;
import java.lang.ref.WeakReference;

public final class Ui {
    public static final int MATCH = -1;
    public static final int WRAP = -2;
    private static WeakReference<Activity> sCurrent = new WeakReference<>(null);

    public interface TextCallback {
        void onText(String str);
    }

    private Ui() {
    }

    /** 统一承载本地化文本，动态 setText 也会经过 Loc 映射。 */
    private static final class LocalTextView extends TextView {
        LocalTextView(Context context) {
            super(context);
        }

        @Override
        public void setText(CharSequence text, BufferType type) {
            super.setText(Loc.t(text), type);
        }
    }

    public static int dp(Context context, float f) {
        return Math.round(f * context.getResources().getDisplayMetrics().density);
    }

    public static int statusBarHeight(Context context) {
        int identifier = context.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return identifier > 0 ? context.getResources().getDimensionPixelSize(identifier) : dp(context, 24.0f);
    }

    public static int navBarHeight(Context context) {
        return dp(context, 44.0f);
    }

    public static void attach(Activity activity) {
        sCurrent = new WeakReference<>(activity);
    }

    public static void detach(Activity activity) {
        WeakReference<Activity> weakReference = sCurrent;
        if (weakReference == null || weakReference.get() != activity) {
            return;
        }
        sCurrent = new WeakReference<>(null);
    }

    public static TextView text(Context context, CharSequence charSequence, float f, boolean z, int i) {
        TextView textView = new LocalTextView(context);
        textView.setText(charSequence);
        textView.setTextSize(2, f);
        textView.setTextColor(i);
        if (z) {
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        }
        textView.setIncludeFontPadding(false);
        return textView;
    }

    public static TextView bigTitle(Context context, String str) {
        TextView text = text(context, str, 28.0f, true, Theme.label(context));
        text.setLetterSpacing(0.0f);
        return text;
    }

    public static TextView section(Context context, String str) {
        TextView text = text(context, str, 13.0f, false, Theme.label2(context));
        text.setPadding(0, dp(context, 24.0f), 0, dp(context, 8.0f));
        return text;
    }

    public static ImageView icon(Context context, int i, int i2, int i3) {
        ImageView imageView = new ImageView(context);
        imageView.setImageResource(i);
        imageView.setColorFilter(i2, PorterDuff.Mode.SRC_IN);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int dp = dp(context, i3);
        imageView.setLayoutParams(new LinearLayout.LayoutParams(dp, dp));
        return imageView;
    }

    public static GradientDrawable roundBg(Context context, int i, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(context, f));
        return gradientDrawable;
    }

    public static GradientDrawable accentPill(Context context, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Theme.accent(context), Theme.accent2(context)});
        gradientDrawable.setCornerRadius(dp(context, f));
        return gradientDrawable;
    }

    public static GradientDrawable heroBackground(Context context) {
        GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Theme.heroStart(context), Theme.heroEnd(context)});
        gradientDrawable.setCornerRadius(dp(context, 24.0f));
        gradientDrawable.setStroke(Math.max(1, dp(context, 1.0f)), Theme.glassBorder(context));
        return gradientDrawable;
    }

    public static LinearLayout card(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(new GlassDrawable(context, dp(context, 20.0f)));
        return linearLayout;
    }

    /** 为弹窗开启系统级背景模糊（Android 12+），低版本降级为半透明遮罩。 */
    public static void applyGlassDialog(Dialog dialog, float dimAmount) {
        if (dialog == null) {
            return;
        }
        Window window = dialog.getWindow();
        if (window == null) {
            return;
        }
        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
            if (Build.VERSION.SDK_INT >= 31) {
                window.setBackgroundBlurRadius(dp(dialog.getContext(), 24.0f));
            }
        } catch (Throwable ignored) {
        }
        window.setDimAmount(dimAmount);
    }

    public static GradientDrawable rowBg(Context context, int i, int i2) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(Theme.card(context));
        float dp = dp(context, 16.0f);
        if (i2 <= 1) {
            gradientDrawable.setCornerRadius(dp);
        } else if (i == 0) {
            gradientDrawable.setCornerRadii(new float[]{dp, dp, dp, dp, 0.0f, 0.0f, 0.0f, 0.0f});
        } else if (i == i2 - 1) {
            gradientDrawable.setCornerRadii(new float[]{0.0f, 0.0f, 0.0f, 0.0f, dp, dp, dp, dp});
        } else {
            gradientDrawable.setCornerRadius(0.0f);
        }
        return gradientDrawable;
    }

    public static View divider(Context context, int i) {
        View view = new View(context);
        view.setBackgroundColor(Theme.sep(context));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, 1);
        layoutParams.leftMargin = dp(context, i);
        view.setLayoutParams(layoutParams);
        return view;
    }

    public static LinearLayout navBar(final Activity activity, String str, String str2, final Runnable runnable, String str3, final Runnable runnable2) {
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setMinimumHeight(navBarHeight(activity));
        linearLayout.setPadding(dp(activity, 4.0f), 0, dp(activity, 4.0f), 0);
        LinearLayout linearLayout2 = new LinearLayout(activity);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        if (str2 != null) {
            LinearLayout linearLayout3 = new LinearLayout(activity);
            linearLayout3.setOrientation(0);
            linearLayout3.setGravity(16);
            linearLayout3.setPadding(dp(activity, 8.0f), dp(activity, 8.0f), dp(activity, 8.0f), dp(activity, 8.0f));
            linearLayout3.setClickable(true);
            linearLayout3.addView(icon(activity, R.drawable.ic_back, Theme.accent(activity), 20));
            if (str2.length() > 0) {
                TextView text = text(activity, str2, 16.0f, false, Theme.accent(activity));
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
                layoutParams.leftMargin = dp(activity, 2.0f);
                linearLayout3.addView(text, layoutParams);
            }
            touchAlpha(linearLayout3);
            linearLayout3.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    Runnable runnable3 = runnable;
                    if (runnable3 != null) {
                        runnable3.run();
                    } else {
                        activity.finish();
                    }
                }
            });
            linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(-2, -2));
        }
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -1, 1.0f));
        TextView text2 = text(activity, str, 17.0f, true, Theme.label(activity));
        text2.setGravity(17);
        text2.setSingleLine(true);
        text2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(text2, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout linearLayout4 = new LinearLayout(activity);
        linearLayout4.setOrientation(0);
        linearLayout4.setGravity(21);
        if (str3 != null) {
            TextView text3 = text(activity, str3, 16.0f, true, Theme.accent(activity));
            text3.setPadding(dp(activity, 10.0f), dp(activity, 8.0f), dp(activity, 10.0f), dp(activity, 8.0f));
            text3.setSingleLine(true);
            touchAlpha(text3);
            text3.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    Runnable runnable3 = runnable2;
                    if (runnable3 != null) {
                        runnable3.run();
                    }
                }
            });
            linearLayout4.addView(text3, new LinearLayout.LayoutParams(-2, -2));
        }
        linearLayout.addView(linearLayout4, new LinearLayout.LayoutParams(0, -1, 1.0f));
        return linearLayout;
    }

    public static LinearLayout navBarMore(Activity activity, String str, String str2, Runnable runnable, String str3, Runnable runnable2, final Runnable runnable3) {
        LinearLayout navBar = navBar(activity, str, str2, runnable, str3, runnable2);
        TextView text = text(activity, "更多", 16.0f, true, Theme.accent(activity));
        text.setPadding(dp(activity, 8.0f), dp(activity, 8.0f), dp(activity, 12.0f), dp(activity, 8.0f));
        text.setSingleLine(true);
        touchAlpha(text);
        text.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Runnable runnable4 = runnable3;
                if (runnable4 != null) {
                    runnable4.run();
                }
            }
        });
        if (navBar.getChildCount() > 0 && (navBar.getChildAt(navBar.getChildCount() - 1) instanceof LinearLayout)) {
            ((LinearLayout) navBar.getChildAt(navBar.getChildCount() - 1)).addView(text, 0);
        } else {
            navBar.addView(text);
        }
        return navBar;
    }

    public static TextView primaryButton(Context context, String str) {
        TextView text = text(context, str, 16.0f, true, -1);
        text.setGravity(17);
        text.setPadding(dp(context, 18.0f), dp(context, 14.0f), dp(context, 18.0f), dp(context, 14.0f));
        text.setBackground(accentPill(context, 24.0f));
        text.setElevation(dp(context, 2.0f));
        text.setClickable(true);
        touchScale(text);
        return text;
    }

    public static TextView tintButton(Context context, String str) {
        TextView text = text(context, str, 15.0f, true, Theme.accent(context));
        text.setGravity(17);
        text.setPadding(dp(context, 16.0f), dp(context, 11.0f), dp(context, 16.0f), dp(context, 11.0f));
        text.setSingleLine(true);
        text.setBackground(roundBg(context, Theme.fill(context), 22.0f));
        text.setClickable(true);
        touchScale(text);
        return text;
    }

    /** 输入框聚焦时底色轻微染色并渐显强调描边（下划线模式从左向右展开）。 */
    public static void bindFocusEffect(final EditText editText, final FocusDrawable drawable) {
        editText.setBackground(drawable);
        editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            private ValueAnimator animator;
            private float current = 0.0f;

            @Override
            public void onFocusChange(View view, boolean hasFocus) {
                if (this.animator != null) {
                    this.animator.cancel();
                }
                this.animator = ValueAnimator.ofFloat(this.current, hasFocus ? 1.0f : 0.0f);
                this.animator.setDuration(hasFocus ? 220L : 160L);
                this.animator.setInterpolator(new DecelerateInterpolator());
                this.animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        current = ((Float) animation.getAnimatedValue()).floatValue();
                        drawable.setProgress(current);
                    }
                });
                this.animator.start();
            }
        });
    }

    public static EditText fillEdit(Context context, String str) {
        EditText editText = new EditText(context);
        editText.setHint(Loc.t(str));
        editText.setHintTextColor(Theme.label3(context));
        editText.setTextColor(Theme.label(context));
        editText.setTextSize(2, 16.0f);
        bindFocusEffect(editText, new FocusDrawable(context, 16.0f, false));
        editText.setPadding(dp(context, 14.0f), dp(context, 12.0f), dp(context, 14.0f), dp(context, 12.0f));
        editText.setSingleLine(true);
        return editText;
    }

    public static EditText plainEdit(Context context, String str) {
        EditText editText = new EditText(context);
        bindFocusEffect(editText, new FocusDrawable(context, 0.0f, true));
        editText.setHint(Loc.t(str));
        editText.setHintTextColor(Theme.label3(context));
        editText.setTextColor(Theme.label(context));
        editText.setTextSize(2, 16.0f);
        editText.setPadding(0, dp(context, 6.0f), 0, dp(context, 6.0f));
        return editText;
    }

    public static TextView chip(Context context, String str, boolean z) {
        TextView text = text(context, str, 14.5f, z, z ? -1 : Theme.label(context));
        text.setGravity(17);
        text.setPadding(dp(context, 14.0f), dp(context, 9.0f), dp(context, 14.0f), dp(context, 9.0f));
        text.setSingleLine(true);
        text.setClickable(true);
        styleChip(context, text, z);
        touchAlpha(text);
        return text;
    }

    public static void styleChip(Context context, TextView textView, boolean z) {
        if (z) {
            textView.setBackground(accentPill(context, 18.0f));
            textView.setTextColor(-1);
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        } else {
            textView.setBackground(roundBg(context, Theme.fill(context), 18.0f));
            textView.setTextColor(Theme.label(context));
            textView.setTypeface(Typeface.DEFAULT);
        }
    }

    public static void touchAlpha(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view2, MotionEvent motionEvent) {
                int actionMasked = motionEvent.getActionMasked();
                if (actionMasked == 0) {
                    view2.animate().cancel();
                    view2.setAlpha(0.55f);
                    view2.setScaleX(0.95f);
                    view2.setScaleY(0.95f);
                    return false;
                }
                if (actionMasked != 1 && actionMasked != 3) {
                    return false;
                }
                view2.animate().cancel();
                view2.setAlpha(1.0f);
                view2.animate().scaleX(1.0f).scaleY(1.0f).setDuration(240L).setInterpolator(new OvershootInterpolator(2.0f)).start();
                return false;
            }
        });
    }

    public static void touchScale(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(final View view2, MotionEvent motionEvent) {
                int actionMasked = motionEvent.getActionMasked();
                if (actionMasked == 0) {
                    try { view2.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) { }
                    view2.animate().cancel();
                    view2.animate().scaleX(0.97f).scaleY(0.88f).alpha(0.88f).setDuration(48L).setInterpolator(new DecelerateInterpolator()).withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            view2.animate().scaleX(0.92f).scaleY(0.92f).setDuration(82L).setInterpolator(new DecelerateInterpolator()).start();
                        }
                    }).start();
                    return false;
                }
                if (actionMasked != 1 && actionMasked != 3) {
                    return false;
                }
                view2.animate().cancel();
                view2.animate().scaleX(1.055f).scaleY(1.055f).alpha(1.0f).setDuration(120L).setInterpolator(new DecelerateInterpolator()).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        view2.animate().scaleX(1.0f).scaleY(1.0f).setDuration(170L).setInterpolator(new DecelerateInterpolator()).start();
                    }
                }).start();
                return false;
            }
        });
    }

    public static void touchPress(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(final View view2, MotionEvent motionEvent) {
                int actionMasked = motionEvent.getActionMasked();
                if (actionMasked == 0) {
                    try { view2.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) { }
                    view2.animate().cancel();
                    view2.animate().scaleX(0.985f).scaleY(0.935f).alpha(0.84f).setDuration(50L).setInterpolator(new DecelerateInterpolator()).withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            view2.animate().scaleX(0.968f).scaleY(0.968f).setDuration(80L).setInterpolator(new DecelerateInterpolator()).start();
                        }
                    }).start();
                    return false;
                }
                if (actionMasked != 1 && actionMasked != 3) {
                    return false;
                }
                view2.animate().cancel();
                view2.animate().scaleX(1.028f).scaleY(1.028f).alpha(1.0f).setDuration(115L).setInterpolator(new DecelerateInterpolator()).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        view2.animate().scaleX(1.0f).scaleY(1.0f).setDuration(165L).setInterpolator(new DecelerateInterpolator()).start();
                    }
                }).start();
                return false;
            }
        });
    }

    public static void animateVisibility(final View view, final boolean z) {
        if (view == null) {
            return;
        }
        if (z == (view.getVisibility() == 0)) {
            return;
        }
        final ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
        if (layoutParams == null || view.getWidth() == 0) {
            view.setVisibility(z ? 0 : 8);
            if (layoutParams != null) {
                layoutParams.height = -2;
            }
            view.setAlpha(1.0f);
            return;
        }
        view.measure(View.MeasureSpec.makeMeasureSpec(view.getWidth(), 1073741824), View.MeasureSpec.makeMeasureSpec(0, 0));
        int measuredHeight = view.getMeasuredHeight();
        int height = z ? 0 : view.getHeight();
        if (!z) {
            measuredHeight = 0;
        }
        if (z) {
            layoutParams.height = 0;
            view.setVisibility(0);
            view.setAlpha(0.35f);
        }
        view.requestLayout();
        ValueAnimator ofInt = ValueAnimator.ofInt(height, measuredHeight);
        ofInt.setDuration(230L);
        ofInt.setInterpolator(new AccelerateDecelerateInterpolator());
        ofInt.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator valueAnimator) {
                layoutParams.height = ((Integer) valueAnimator.getAnimatedValue()).intValue();
                view.requestLayout();
                float animatedFraction = valueAnimator.getAnimatedFraction();
                view.setAlpha(z ? (animatedFraction * 0.65f) + 0.35f : ((1.0f - animatedFraction) * 0.65f) + 0.35f);
            }
        });
        if (!z) {
            view.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (view.getVisibility() == 0 && layoutParams.height == 0) {
                        layoutParams.height = -2;
                        view.setVisibility(8);
                        view.setAlpha(1.0f);
                        view.requestLayout();
                    }
                }
            }, 260L);
        } else {
            view.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (view.getVisibility() == 0) {
                        layoutParams.height = -2;
                        view.setAlpha(1.0f);
                        view.requestLayout();
                    }
                }
            }, 260L);
        }
        ofInt.start();
    }

    public static void setTextAnimated(final TextView textView, final CharSequence charSequence) {
        if (textView == null) {
            return;
        }
        CharSequence text = textView.getText();
        String localized = Loc.t(charSequence);
        if (text != null && localized != null && text.toString().contentEquals(localized)) {
            return;
        }
        textView.animate().cancel();
        textView.animate().alpha(0.0f).translationY(dp(textView.getContext(), -3.0f)).setDuration(90L).withEndAction(new Runnable() {
            @Override
            public void run() {
                textView.setText(localized);
                textView.setTranslationY(Ui.dp(textView.getContext(), 4.0f));
                textView.animate().alpha(1.0f).translationY(0.0f).setDuration(160L).start();
            }
        }).start();
    }

    public static void staggerList(ListView listView) {
        if (listView == null) {
            return;
        }
        LayoutAnimationController layoutAnimationController = new LayoutAnimationController(AnimationUtils.loadAnimation(listView.getContext(), R.anim.item_in), 0.045f);
        layoutAnimationController.setOrder(0);
        listView.setLayoutAnimation(layoutAnimationController);
        listView.startLayoutAnimation();
    }

    public static void roundedImage(ImageView imageView, final float f) {
        imageView.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), f);
            }
        });
        imageView.setClipToOutline(true);
    }

    public static void toast(final Context context, final String str) {
        if (str == null || str.length() == 0) {
            return;
        }
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                Activity activity;
                Context context2 = context;
                if (!(context2 instanceof Activity)) {
                    activity = Ui.sCurrent != null ? (Activity) Ui.sCurrent.get() : null;
                } else {
                    activity = (Activity) context2;
                }
                if (activity == null || activity.isFinishing()) {
                    return;
                }
                Ui.showToast(activity, str);
            }
        });
    }

    public static void showToast(Activity activity, String str) {
        ViewGroup viewGroup = (ViewGroup) activity.findViewById(android.R.id.content);
        if (viewGroup == null) {
            return;
        }
        View findViewWithTag = viewGroup.findViewWithTag("mtg_toast");
        if (findViewWithTag != null) {
            viewGroup.removeView(findViewWithTag);
        }
        final TextView textView = new TextView(activity);
        textView.setTag("mtg_toast");
        textView.setText(Loc.t(str));
        textView.setTextSize(2, 14.0f);
        textView.setTextColor(-1);
        textView.setGravity(17);
        textView.setMaxWidth((int) (activity.getResources().getDisplayMetrics().widthPixels * 0.84f));
        textView.setPadding(dp(activity, 16.0f), dp(activity, 10.0f), dp(activity, 16.0f), dp(activity, 10.0f));
        textView.setBackground(roundBg(activity, Theme.isDark(activity) ? -266066904 : -266856421, 10.0f));
        textView.setElevation(dp(activity, 6.0f));
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 81);
        layoutParams.bottomMargin = dp(activity, 96.0f);
        viewGroup.addView(textView, layoutParams);
        textView.setAlpha(0.0f);
        textView.setTranslationY(dp(activity, 12.0f));
        textView.animate().alpha(1.0f).translationY(0.0f).setDuration(160L).start();
        textView.postDelayed(new Runnable() {
            @Override
            public void run() {
                textView.animate().alpha(0.0f).translationY(Ui.dp(textView.getContext(), 8.0f)).setDuration(180L).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        ViewGroup viewGroup2 = (ViewGroup) textView.getParent();
                        if (viewGroup2 != null) {
                            viewGroup2.removeView(textView);
                        }
                    }
                }).start();
            }
        }, 1900L);
    }

    public static Dialog dialog(Activity activity, String str, String str2, String str3, Runnable runnable, String str4) {
        return dialogStyled(activity, str, str2, str3, runnable, str4, Theme.accent(activity));
    }

    public static Dialog dangerDialog(Activity activity, String str, String str2, String str3, Runnable runnable, String str4) {
        return dialogStyled(activity, str, str2, str3, runnable, str4, Theme.destructive(activity));
    }

    private static Dialog dialogStyled(Activity activity, String str, String str2, String str3, final Runnable runnable, String str4, int i) {
        boolean z;
        int i2;
        final Dialog dialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setWindowAnimations(R.style.DialogAnim);
        }
        applyGlassDialog(dialog, 0.24f);
        FrameLayout frameLayout = new FrameLayout(activity);
        frameLayout.setPadding(dp(activity, 24.0f), 0, dp(activity, 24.0f), 0);
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(activity, 24.0f), dp(activity, 24.0f), dp(activity, 24.0f), dp(activity, 16.0f));
        linearLayout.setBackground(new GlassDrawable(activity, dp(activity, 16.0f)));
        linearLayout.setElevation(dp(activity, 12.0f));
        TextView text = text(activity, str, 18.0f, true, Theme.label(activity));
        text.setGravity(17);
        linearLayout.addView(text, new LinearLayout.LayoutParams(-1, -2));
        if (str2 != null && str2.length() > 0) {
            TextView text2 = text(activity, str2, 14.0f, false, Theme.label2(activity));
            text2.setLineSpacing(dp(activity, 2.0f), 1.2f);
            text2.setGravity(17);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
            layoutParams.topMargin = dp(activity, 12.0f);
            linearLayout.addView(text2, layoutParams);
        }
        if (str3 != null || str4 != null) {
            View view = new View(activity);
            view.setBackgroundColor(Theme.sep(activity));
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, 1);
            layoutParams2.topMargin = dp(activity, 16.0f);
            linearLayout.addView(view, layoutParams2);
            LinearLayout linearLayout2 = new LinearLayout(activity);
            linearLayout2.setOrientation(0);
            if (str4 != null) {
                TextView text3 = text(activity, str4, 16.0f, false, Theme.accent(activity));
                text3.setGravity(17);
                text3.setPadding(0, dp(activity, 12.0f), 0, dp(activity, 4.0f));
                touchAlpha(text3);
                text3.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view2) {
                        dialog.dismiss();
                    }
                });
                linearLayout2.addView(text3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            }
            if (str4 == null) {
                z = true;
            } else if (str3 == null) {
                z = true;
            } else {
                View view2 = new View(activity);
                view2.setBackgroundColor(Theme.sep(activity));
                z = true;
                linearLayout2.addView(view2, new LinearLayout.LayoutParams(1, dp(activity, 20.0f)));
            }
            if (str3 != null) {
                TextView text4 = text(activity, str3, 16.0f, z, i);
                text4.setGravity(17);
                text4.setPadding(0, dp(activity, 12.0f), 0, dp(activity, 4.0f));
                touchAlpha(text4);
                text4.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view3) {
                        dialog.dismiss();
                        Runnable runnable2 = runnable;
                        if (runnable2 != null) {
                            runnable2.run();
                        }
                    }
                });
                linearLayout2.addView(text4, new LinearLayout.LayoutParams(0, -2, 1.0f));
            }
            i2 = -1;
            linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        } else {
            i2 = -1;
        }
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(i2, -2, 17));
        dialog.setContentView(frameLayout);
        if (window != null) {
            window.setLayout(i2, -2);
        }
        return dialog;
    }

    public static Dialog actionSheet(Activity activity, String str, String[] strArr, final Runnable[] runnableArr) {
        final Dialog dialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
        }
        applyGlassDialog(dialog, 0.22f);

        final FrameLayout root = new FrameLayout(activity);
        root.setClickable(true);
        root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });

        final LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(1);
        linearLayout.setClickable(true);
        linearLayout.setPadding(dp(activity, 8.0f), dp(activity, 8.0f), dp(activity, 8.0f), dp(activity, 12.0f));
        LinearLayout linearLayout2 = new LinearLayout(activity);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackground(new GlassDrawable(activity, dp(activity, 16.0f)));
        if (str != null && str.length() > 0) {
            TextView text = text(activity, str, 12.5f, false, Theme.label2(activity));
            text.setGravity(17);
            text.setPadding(dp(activity, 16.0f), dp(activity, 12.0f), dp(activity, 16.0f), dp(activity, 8.0f));
            linearLayout2.addView(text, new LinearLayout.LayoutParams(-1, -2));
            linearLayout2.addView(divider(activity, 0));
        }
        for (int i = 0; i < strArr.length; i++) {
            final int index = i;
            TextView text2 = text(activity, strArr[i], 16.0f, false, Theme.accent(activity));
            text2.setGravity(17);
            text2.setPadding(dp(activity, 16.0f), dp(activity, 16.0f), dp(activity, 16.0f), dp(activity, 16.0f));
            text2.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    int i2;
                    Runnable runnable;
                    dialog.dismiss();
                    Runnable[] runnableArr2 = runnableArr;
                    if (runnableArr2 == null || (i2 = index) >= runnableArr2.length || (runnable = runnableArr2[i2]) == null) {
                        return;
                    }
                    runnable.run();
                }
            });
            text2.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View view, MotionEvent motionEvent) {
                    if (motionEvent.getActionMasked() == 0) {
                        view.setAlpha(0.5f);
                        return false;
                    }
                    if (motionEvent.getActionMasked() != 1 && motionEvent.getActionMasked() != 3) {
                        return false;
                    }
                    view.setAlpha(1.0f);
                    return false;
                }
            });
            linearLayout2.addView(text2, new LinearLayout.LayoutParams(-1, -2));
            if (i < strArr.length - 1) {
                linearLayout2.addView(divider(activity, 0));
            }
        }
        if (strArr.length > 6) {
            ScrollView scrollView = new ScrollView(activity);
            scrollView.setVerticalScrollBarEnabled(false);
            scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
            linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.56f)));
        } else {
            linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        }
        LinearLayout linearLayout3 = new LinearLayout(activity);
        linearLayout3.setBackground(new GlassDrawable(activity, dp(activity, 16.0f)));
        TextView text3 = text(activity, "取消", 16.0f, true, Theme.accent(activity));
        text3.setGravity(17);
        text3.setPadding(dp(activity, 16.0f), dp(activity, 16.0f), dp(activity, 16.0f), dp(activity, 16.0f));
        text3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });
        linearLayout3.addView(text3, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(activity, 8.0f);
        linearLayout.addView(linearLayout3, layoutParams);

        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(-1, -2, android.view.Gravity.BOTTOM);
        root.addView(linearLayout, sheetLp);
        dialog.setContentView(root);
        if (window != null) {
            window.setLayout(-1, -1);
        }
        // 从最终位置下方滑入，避免窗口先居中再跳到底部
        linearLayout.setTranslationY(dp(activity, 72.0f));
        linearLayout.setAlpha(0.0f);
        dialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface dialogInterface) {
                linearLayout.animate()
                        .translationY(0.0f)
                        .alpha(1.0f)
                        .setDuration(240L)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }
        });
        return dialog;
    }

    public static Dialog inputDialog(Activity activity, String str, String str2, String str3, String str4, final TextCallback textCallback) {
        final Dialog dialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setWindowAnimations(R.style.DialogAnim);
        }
        applyGlassDialog(dialog, 0.24f);
        FrameLayout frameLayout = new FrameLayout(activity);
        frameLayout.setPadding(dp(activity, 24.0f), 0, dp(activity, 24.0f), 0);
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(activity, 24.0f), dp(activity, 24.0f), dp(activity, 24.0f), dp(activity, 12.0f));
        linearLayout.setBackground(new GlassDrawable(activity, dp(activity, 16.0f)));
        linearLayout.setElevation(dp(activity, 12.0f));
        TextView text = text(activity, str, 18.0f, true, Theme.label(activity));
        text.setGravity(17);
        linearLayout.addView(text, new LinearLayout.LayoutParams(-1, -2));
        final EditText fillEdit = fillEdit(activity, str2 == null ? "" : str2);
        fillEdit.setHint(Loc.t(str2 != null ? str2 : ""));
        if (str3 != null) {
            fillEdit.setText(str3);
            fillEdit.setSelection(fillEdit.getText().length());
        }
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(activity, 16.0f);
        linearLayout.addView(fillEdit, layoutParams);
        View view = new View(activity);
        view.setBackgroundColor(Theme.sep(activity));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, 1);
        layoutParams2.topMargin = dp(activity, 16.0f);
        linearLayout.addView(view, layoutParams2);
        LinearLayout linearLayout2 = new LinearLayout(activity);
        linearLayout2.setOrientation(0);
        TextView text2 = text(activity, "取消", 16.0f, false, Theme.accent(activity));
        text2.setGravity(17);
        text2.setPadding(0, dp(activity, 12.0f), 0, dp(activity, 4.0f));
        touchAlpha(text2);
        text2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view2) {
                dialog.dismiss();
            }
        });
        linearLayout2.addView(text2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        View view2 = new View(activity);
        view2.setBackgroundColor(Theme.sep(activity));
        linearLayout2.addView(view2, new LinearLayout.LayoutParams(1, dp(activity, 20.0f)));
        TextView text3 = text(activity, str4, 16.0f, true, Theme.accent(activity));
        text3.setGravity(17);
        text3.setPadding(0, dp(activity, 12.0f), 0, dp(activity, 4.0f));
        touchAlpha(text3);
        text3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view3) {
                String obj = fillEdit.getText().toString();
                dialog.dismiss();
                TextCallback textCallback2 = textCallback;
                if (textCallback2 != null) {
                    textCallback2.onText(obj);
                }
            }
        });
        linearLayout2.addView(text3, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2, 17));
        dialog.setContentView(frameLayout);
        if (window != null) {
            window.setLayout(-1, -2);
        }
        return dialog;
    }
}
