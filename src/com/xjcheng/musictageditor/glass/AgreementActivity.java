package com.xjcheng.musictageditor.glass;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Process;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.ui.GlassDrawable;
import com.xjcheng.musictageditor.glass.ui.Ui;

/* 启动门禁：用户协议与隐私政策 */
public class AgreementActivity extends BaseActivity {
    private boolean checked = false;
    private View checkBox;
    private View checkIcon;
    private TextView agreeBtn;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (Prefs.agreementAccepted(this)) {
            openMain();
            return;
        }
        buildUi();
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Theme.bg(this));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(1);
        int pad = Ui.dp(this, 20.0f);
        content.setPadding(pad, Ui.statusBarHeight(this) + Ui.dp(this, 28.0f), pad, Ui.dp(this, 168.0f));

        TextView title = Ui.text(this, "用户协议与隐私政策", 23.0f, true, Theme.label(this));
        content.addView(title);

        TextView subtitle = Ui.text(this, "歌词标签 · 开源学习项目 · 首次使用前请阅读并同意以下条款", 13.0f, false, Theme.label3(this));
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.topMargin = Ui.dp(this, 8.0f);
        content.addView(subtitle, subLp);

        content.addView(buildCard(Agreement.USER_TITLE, Agreement.USER_BODY, Ui.dp(this, 20.0f)));
        content.addView(buildCard(Agreement.PRIVACY_TITLE, Agreement.PRIVACY_BODY, Ui.dp(this, 14.0f)));

        scroll.addView(content);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(1);
        bottom.setBackgroundColor(Theme.bg(this));
        bottom.setElevation(Ui.dp(this, 8.0f));
        int bpad = Ui.dp(this, 16.0f);
        bottom.setPadding(pad, bpad, pad, Ui.dp(this, 16.0f) + Ui.dp(this, 8.0f));

        View sep = new View(this);
        sep.setBackgroundColor(Theme.sep(this));
        bottom.addView(sep, new LinearLayout.LayoutParams(-1, 1));

        LinearLayout consentRow = new LinearLayout(this);
        consentRow.setOrientation(0);
        consentRow.setGravity(Gravity.CENTER_VERTICAL);
        consentRow.setPadding(0, Ui.dp(this, 14.0f), 0, Ui.dp(this, 14.0f));
        consentRow.setClickable(true);

        FrameLayout boxWrap = new FrameLayout(this);
        checkBox = new View(this);
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setShape(GradientDrawable.OVAL);
        boxBg.setColor(Theme.card(this));
        boxBg.setStroke(Ui.dp(this, 1.6f), Theme.label3(this));
        checkBox.setBackground(boxBg);
        int boxSize = Ui.dp(this, 22.0f);
        boxWrap.addView(checkBox, new FrameLayout.LayoutParams(boxSize, boxSize));
        checkIcon = Ui.icon(this, R.drawable.ic_check, -1, 15);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(Ui.dp(this, 15.0f), Ui.dp(this, 15.0f), Gravity.CENTER);
        checkIcon.setAlpha(0.0f);
        checkIcon.setScaleX(0.4f);
        checkIcon.setScaleY(0.4f);
        boxWrap.addView(checkIcon, iconLp);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(boxSize, boxSize);
        consentRow.addView(boxWrap, boxLp);

        TextView consentText = Ui.text(this, "我已阅读并同意《用户协议》与《隐私政策》", 14.5f, false, Theme.label(this));
        LinearLayout.LayoutParams ctLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        ctLp.leftMargin = Ui.dp(this, 10.0f);
        consentRow.addView(consentText, ctLp);
        Ui.touchPress(consentRow);
        consentRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                setChecked(!AgreementActivity.this.checked);
            }
        });
        bottom.addView(consentRow);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(0);

        TextView reject = Ui.tintButton(this, "拒绝并退出");
        reject.setTextColor(Theme.label2(this));
        LinearLayout.LayoutParams rejLp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46.0f), 1.0f);
        reject.setGravity(Gravity.CENTER);
        btnRow.addView(reject, rejLp);
        reject.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                refuse();
            }
        });

        agreeBtn = Ui.primaryButton(this, "同意并继续");
        agreeBtn.setGravity(Gravity.CENTER);
        agreeBtn.setAlpha(0.45f);
        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46.0f), 1.6f);
        okLp.leftMargin = Ui.dp(this, 10.0f);
        btnRow.addView(agreeBtn, okLp);
        agreeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!AgreementActivity.this.checked) {
                    Ui.toast(AgreementActivity.this, "请先阅读并勾选同意《用户协议》与《隐私政策》");
                    if (AgreementActivity.this.checkBox != null) {
                        AgreementActivity.this.checkBox.animate().cancel();
                        AgreementActivity.this.checkBox.animate().translationX(Ui.dp(AgreementActivity.this, 4.0f)).setDuration(60L).withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                AgreementActivity.this.checkBox.animate().translationX(-Ui.dp(AgreementActivity.this, 4.0f)).setDuration(70L).withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        AgreementActivity.this.checkBox.animate().translationX(0.0f).setDuration(70L).start();
                                    }
                                }).start();
                            }
                        }).start();
                    }
                    return;
                }
                Prefs.setAgreementAccepted(AgreementActivity.this, true);
                AgreementActivity.this.openMain();
            }
        });
        bottom.addView(btnRow);

        FrameLayout.LayoutParams bottomLp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        root.addView(bottom, bottomLp);

        setContentView(root);

        content.setAlpha(0.0f);
        content.setTranslationY(Ui.dp(this, 16.0f));
        content.animate().alpha(1.0f).translationY(0.0f).setDuration(320L).start();
        bottom.setAlpha(0.0f);
        bottom.setTranslationY(Ui.dp(this, 24.0f));
        bottom.animate().alpha(1.0f).translationY(0.0f).setStartDelay(120L).setDuration(300L).start();
    }

    private LinearLayout buildCard(String title, String body, int topMargin) {
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 18.0f), Ui.dp(this, 18.0f), Ui.dp(this, 18.0f), Ui.dp(this, 18.0f));
        TextView t = Ui.text(this, title, 16.5f, true, Theme.accent(this));
        card.addView(t);
        TextView b = Ui.text(this, body, 14.0f, false, Theme.label2(this));
        b.setTypeface(Typeface.DEFAULT);
        b.setLineSpacing(Ui.dp(this, 3.0f), 1.22f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 10.0f);
        card.addView(b, lp);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = topMargin;
        card.setLayoutParams(clp);
        return card;
    }

    private void setChecked(boolean z) {
        this.checked = z;
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setShape(GradientDrawable.OVAL);
        if (z) {
            boxBg.setColor(Theme.accent(this));
            boxBg.setStroke(Ui.dp(this, 1.6f), Theme.accent(this));
            this.checkIcon.animate().cancel();
            this.checkIcon.setAlpha(1.0f);
            this.checkIcon.animate().scaleX(1.0f).scaleY(1.0f).setDuration(240L).setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
            this.agreeBtn.animate().alpha(1.0f).setDuration(180L).start();
        } else {
            boxBg.setColor(Theme.card(this));
            boxBg.setStroke(Ui.dp(this, 1.6f), Theme.label3(this));
            this.checkIcon.animate().cancel();
            this.checkIcon.animate().alpha(0.0f).scaleX(0.4f).scaleY(0.4f).setDuration(120L).start();
            this.agreeBtn.animate().alpha(0.45f).setDuration(180L).start();
        }
        this.checkBox.setBackground(boxBg);
        this.checkBox.animate().cancel();
        this.checkBox.setScaleX(0.9f);
        this.checkBox.setScaleY(0.9f);
        this.checkBox.animate().scaleX(1.0f).scaleY(1.0f).setDuration(240L).setInterpolator(new android.view.animation.OvershootInterpolator(2.0f)).start();
    }

    private void refuse() {
        finishAffinity();
        Process.killProcess(Process.myPid());
        System.exit(0);
    }

    @Override
    public void onBackPressed() {
        refuse();
    }

    /* 供设置 / 关于页面查看协议全文 */
    public static void showReader(final BaseActivity activity) {
        final android.app.Dialog dialog = new android.app.Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            dialog.getWindow().setDimAmount(0.5f);
            dialog.getWindow().setWindowAnimations(R.style.DialogAnim);
        }
        FrameLayout wrap = new FrameLayout(activity);
        wrap.setPadding(Ui.dp(activity, 20.0f), Ui.dp(activity, 56.0f), Ui.dp(activity, 20.0f), Ui.dp(activity, 56.0f));
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(1);
        card.setBackground(new GlassDrawable(activity, Ui.dp(activity, 18.0f)));
        card.setPadding(Ui.dp(activity, 20.0f), Ui.dp(activity, 20.0f), Ui.dp(activity, 20.0f), Ui.dp(activity, 12.0f));
        card.setElevation(Ui.dp(activity, 12.0f));

        TextView title = Ui.text(activity, "用户协议与隐私政策", 18.0f, true, Theme.label(activity));
        title.setGravity(Gravity.CENTER);
        card.addView(title, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout bodyWrap = new LinearLayout(activity);
        bodyWrap.setOrientation(1);
        bodyWrap.setPadding(0, Ui.dp(activity, 12.0f), 0, 0);
        TextView ut = Ui.text(activity, Agreement.USER_TITLE, 15.5f, true, Theme.accent(activity));
        bodyWrap.addView(ut);
        TextView ub = Ui.text(activity, Agreement.USER_BODY, 13.5f, false, Theme.label2(activity));
        ub.setLineSpacing(Ui.dp(activity, 3.0f), 1.22f);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-1, -2);
        ulp.topMargin = Ui.dp(activity, 6.0f);
        bodyWrap.addView(ub, ulp);
        TextView pt = Ui.text(activity, Agreement.PRIVACY_TITLE, 15.5f, true, Theme.accent(activity));
        LinearLayout.LayoutParams ptlp = new LinearLayout.LayoutParams(-1, -2);
        ptlp.topMargin = Ui.dp(activity, 16.0f);
        bodyWrap.addView(pt, ptlp);
        TextView pb = Ui.text(activity, Agreement.PRIVACY_BODY, 13.5f, false, Theme.label2(activity));
        pb.setLineSpacing(Ui.dp(activity, 3.0f), 1.22f);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
        plp.topMargin = Ui.dp(activity, 6.0f);
        bodyWrap.addView(pb, plp);
        scroll.addView(bodyWrap);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        slp.topMargin = Ui.dp(activity, 8.0f);
        card.addView(scroll, slp);

        TextView close = Ui.text(activity, "我知道了", 16.0f, true, Theme.accent(activity));
        close.setGravity(Gravity.CENTER);
        close.setPadding(0, Ui.dp(activity, 14.0f), 0, Ui.dp(activity, 8.0f));
        Ui.touchScale(close);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });
        card.addView(close, new LinearLayout.LayoutParams(-1, -2));

        int screenH = activity.getResources().getDisplayMetrics().heightPixels;
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(-1, screenH - Ui.dp(activity, 130.0f), Gravity.CENTER);
        wrap.addView(card, cardLp);
        dialog.setContentView(wrap);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(-1, -1);
        }
        dialog.show();
    }
}
