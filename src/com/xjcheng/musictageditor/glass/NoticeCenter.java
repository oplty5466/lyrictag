package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.CardStore;
import com.xjcheng.musictageditor.glass.ui.GlassDrawable;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONObject;

/* 多功能弹窗：公告 / 卡密验证（由服务端 /api/notice 下发配置） */
public final class NoticeCenter {
    private static final String NOTICE_URL = CardStore.BASE + "/api/notice?app=lyrictag&v=6.2.15Beta";
    private static boolean busy = false;
    private static volatile boolean cardGateActive = false;

    private NoticeCenter() {
    }

    public static void maybeShow(final Activity activity, final Runnable onContinue) {
        if (busy) {
            if (onContinue != null) {
                onContinue.run();
            }
            return;
        }
        busy = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final JSONObject cfg;
                String resp = CardStore.httpGet(NOTICE_URL, 3000, 4000);
                JSONObject parsed = null;
                try {
                    if (resp != null) {
                        JSONObject j = new JSONObject(resp);
                        if (j.optBoolean("ok", false)) {
                            parsed = j;
                        }
                    }
                } catch (Throwable ignored) {
                }
                cfg = parsed;
                if (activity.isFinishing()) {
                    busy = false;
                    return;
                }
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        NoticeCenter.handle(activity, cfg, onContinue);
                    }
                });
            }
        }, "mtg-notice").start();
    }

    public static boolean isCardGateActive() {
        return cardGateActive;
    }

    public static void clearCardGate() {
        cardGateActive = false;
    }

    private static void handle(final Activity activity, JSONObject cfg, final Runnable onContinue) {
        if (cfg == null) {
            busy = false;
            showServerBlock(activity, onContinue);
            return;
        }
        if (!cfg.optBoolean("enabled", true)) {
            busy = false;
            cardGateActive = false;
            continueFlow(onContinue);
            return;
        }
        String mode = cfg.optString("mode", "notice");
        if ("off".equals(mode)) {
            busy = false;
            cardGateActive = false;
            continueFlow(onContinue);
            return;
        }
        if ("card".equals(mode)) {
            cardGateActive = true;
            final JSONObject cardCfg = cfg.optJSONObject("card");
            final String device = CardStore.deviceId(activity);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    CardStore.Result check = CardStore.hasSaved(activity) ? CardStore.checkSaved(activity, device) : null;
                    if (check != null && "disabled".equals(check.code)) {
                        final boolean lifted = true;
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                cardGateActive = false;
                                busy = false;
                                continueFlow(onContinue);
                            }
                        });
                        return;
                    }
                    if (check == null || !check.ok) {
                        String cached = CardStore.savedCode(activity);
                        if (cached != null && cached.length() > 0) {
                            CardStore.Result again = CardStore.verifyAndSave(activity, cached, device);
                            if (again != null && (again.ok || "disabled".equals(again.code))) {
                                check = again;
                            }
                        }
                    }
                    final CardStore.Result saved = check;
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (saved != null && "disabled".equals(saved.code)) {
                                cardGateActive = false;
                                busy = false;
                                continueFlow(onContinue);
                            } else if (saved != null && saved.ok) {
                                cardGateActive = true;
                                busy = false;
                                continueFlow(onContinue);
                            } else if (saved != null && saved.networkError) {
                                cardGateActive = true;
                                busy = false;
                                showServerBlock(activity, onContinue);
                            } else {
                                showCardDialog(activity, cardCfg, device, onContinue);
                            }
                        }
                    });
                }
            }, "mtg-card-check").start();
            return;
        }
        JSONObject notice = cfg.optJSONObject("notice");
        if (notice == null) {
            busy = false;
            continueFlow(onContinue);
            return;
        }
        String id = notice.optString("id", "");
        String title = notice.optString("title", "");
        String body = notice.optString("body", "");
        String frequency = notice.optString("frequency", "once");
        boolean allowNoRemind = notice.optBoolean("allowNoRemind", true);
        if (title.length() == 0 && body.length() == 0) {
            busy = false;
            continueFlow(onContinue);
            return;
        }
        String noRemindId = Prefs.noticeNoRemindId(activity);
        if (id.length() > 0 && id.equals(noRemindId)) {
            busy = false;
            continueFlow(onContinue);
            return;
        }
        String shownId = Prefs.noticeShownId(activity);
        String shownDate = Prefs.noticeShownDate(activity);
        String today = new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
        boolean show;
        if (id.length() > 0 && !id.equals(shownId)) {
            show = true;
        } else if ("always".equals(frequency)) {
            show = true;
        } else if ("daily".equals(frequency)) {
            show = !today.equals(shownDate);
        } else {
            show = shownId.length() == 0;
        }
        if (!show) {
            busy = false;
            continueFlow(onContinue);
            return;
        }
        showNoticeDialog(activity, id, title, body, today, allowNoRemind, onContinue);
    }

    private static void continueFlow(Runnable onContinue) {
        if (onContinue != null) {
            onContinue.run();
        }
    }

    private static Dialog baseDialog(Activity activity, float dim) {
        Dialog dialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setWindowAnimations(R.style.DialogAnim);
        }
        Ui.applyGlassDialog(dialog, dim > 0.3f ? 0.24f : dim);
        return dialog;
    }

    private static void showNoticeDialog(final Activity activity, final String id, String title, String body, final String today, final boolean allowNoRemind, final Runnable onContinue) {
        final Dialog dialog = baseDialog(activity, 0.55f);
        final boolean[] noRemind = {false};

        FrameLayout outer = new FrameLayout(activity);
        outer.setPadding(Ui.dp(activity, 22.0f), 0, Ui.dp(activity, 22.0f), 0);

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(1);
        card.setBackground(new GlassDrawable(activity, Ui.dp(activity, 20.0f)));
        card.setElevation(Ui.dp(activity, 12.0f));
        int pad = Ui.dp(activity, 20.0f);
        card.setPadding(pad, Ui.dp(activity, 20.0f), pad, Ui.dp(activity, 16.0f));

        TextView tag = Ui.text(activity, "公 告", 12.5f, true, Theme.accent(activity));
        card.addView(tag);

        TextView titleView = Ui.text(activity, title.length() > 0 ? title : "公告", 19.5f, true, Theme.label(activity));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(activity, 6.0f);
        card.addView(titleView, tlp);

        final TextView bodyView = Ui.text(activity, body, 14.5f, false, Theme.label2(activity));
        bodyView.setLineSpacing(Ui.dp(activity, 3.0f), 1.35f);
        final ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(bodyView, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(activity, 12.0f);
        card.addView(scroll, slp);

        final int maxBodyHeight = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.42f);
        bodyView.post(new Runnable() {
            @Override
            public void run() {
                if (bodyView.getHeight() > maxBodyHeight) {
                    ViewGroup.LayoutParams lp = scroll.getLayoutParams();
                    lp.height = maxBodyHeight;
                    scroll.setLayoutParams(lp);
                }
            }
        });

        if (allowNoRemind) {
            final LinearLayout row = new LinearLayout(activity);
            row.setOrientation(0);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(activity, 14.0f), 0, Ui.dp(activity, 2.0f));
            Ui.touchPress(row);

            final ImageView box = new ImageView(activity);
            box.setImageResource(R.drawable.ic_check);
            box.setColorFilter(-1);
            box.setScaleType(ImageView.ScaleType.FIT_CENTER);
            box.setPadding(Ui.dp(activity, 3.0f), Ui.dp(activity, 3.0f), Ui.dp(activity, 3.0f), Ui.dp(activity, 3.0f));
            box.setBackground(Ui.roundBg(activity, Theme.fill(activity), 6.0f));
            box.setAlpha(0.0f);
            row.addView(box, new LinearLayout.LayoutParams(Ui.dp(activity, 22.0f), Ui.dp(activity, 22.0f)));

            TextView label = Ui.text(activity, "不再提示", 14.5f, false, Theme.label(activity));
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-2, -2);
            llp.leftMargin = Ui.dp(activity, 10.0f);
            row.addView(label, llp);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    noRemind[0] = !noRemind[0];
                    box.animate().cancel();
                    if (noRemind[0]) {
                        box.setBackground(Ui.roundBg(activity, Theme.accent(activity), 6.0f));
                        box.setScaleX(0.7f);
                        box.setScaleY(0.7f);
                        box.animate().alpha(1.0f).scaleX(1.0f).scaleY(1.0f).setDuration(200L).setInterpolator(new android.view.animation.OvershootInterpolator(1.8f)).start();
                    } else {
                        box.setBackground(Ui.roundBg(activity, Theme.fill(activity), 6.0f));
                        box.animate().alpha(0.0f).setDuration(140L).start();
                    }
                }
            });
            card.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }

        TextView confirm = Ui.primaryButton(activity, "确认");
        confirm.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 46.0f));
        clp.topMargin = Ui.dp(activity, 16.0f);
        confirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Prefs.setNoticeShown(activity, id, today);
                if (noRemind[0] && id.length() > 0) {
                    Prefs.setNoticeNoRemindId(activity, id);
                }
                dialog.dismiss();
                busy = false;
                continueFlow(onContinue);
            }
        });
        card.addView(confirm, clp);

        outer.addView(card, new FrameLayout.LayoutParams(-1, -2, 17));
        dialog.setContentView(outer);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(-1, -2);
        }
        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialogInterface) {
                busy = false;
            }
        });
        dialog.show();
    }

    private static void showServerBlock(final Activity activity, final Runnable onContinue) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        try {
            android.app.Dialog d = Ui.dialog(activity, "无法连接验证服务器",
                    "请检查网络后重试。",
                    "重试", new Runnable() {
                        @Override
                        public void run() {
                            maybeShow(activity, onContinue);
                        }
                    }, null);
            d.setCancelable(false);
            d.setCanceledOnTouchOutside(false);
            android.view.Window w = d.getWindow();
            if (w != null) {
                w.setDimAmount(0.85f);
            }
            d.show();
        } catch (Throwable ignored) {
            activity.finishAffinity();
        }
    }

    private static void showCardDialog(final Activity activity, JSONObject cardCfg, final String device, final Runnable onContinue) {
        JSONObject cfg = cardCfg == null ? new JSONObject() : cardCfg;
        String title = cfg.optString("title", "卡密验证");
        if (title.length() == 0) {
            title = "卡密验证";
        }
        String desc = cfg.optString("desc", "本软件当前为卡密验证模式，请输入有效卡密后继续使用。");
        final String buyUrl = cfg.optString("buyUrl", "");
        String buyLabel = cfg.optString("buyLabel", "购买卡密");
        String buyTip = cfg.optString("buyTip", "");

        final Dialog dialog = baseDialog(activity, 0.6f);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        FrameLayout outer = new FrameLayout(activity);
        outer.setPadding(Ui.dp(activity, 22.0f), 0, Ui.dp(activity, 22.0f), 0);

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(1);
        card.setBackground(new GlassDrawable(activity, Ui.dp(activity, 20.0f)));
        card.setElevation(Ui.dp(activity, 12.0f));
        int pad = Ui.dp(activity, 20.0f);
        card.setPadding(pad, Ui.dp(activity, 22.0f), pad, Ui.dp(activity, 18.0f));

        TextView tag = Ui.text(activity, "卡密验证", 12.5f, true, Theme.accent(activity));
        card.addView(tag);

        TextView titleView = Ui.text(activity, title, 19.5f, true, Theme.label(activity));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(activity, 6.0f);
        card.addView(titleView, tlp);

        TextView descView = Ui.text(activity, desc, 14.5f, false, Theme.label2(activity));
        descView.setLineSpacing(Ui.dp(activity, 3.0f), 1.35f);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = Ui.dp(activity, 10.0f);
        card.addView(descView, dlp);

        final EditText input = Ui.fillEdit(activity, "请输入卡密（例如 LT-XXXX-XXXX-XXXX）");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setTextSize(2, 16.0f);
        String prefill = CardStore.savedCode(activity);
        if (prefill != null && prefill.length() > 0) {
            input.setText(prefill);
            input.setSelection(input.getText().length());
        }
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 48.0f));
        ilp.topMargin = Ui.dp(activity, 16.0f);
        card.addView(input, ilp);

        final TextView errorView = Ui.text(activity, "", 13.5f, false, Theme.destructive(activity));
        errorView.setVisibility(8);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.topMargin = Ui.dp(activity, 8.0f);
        card.addView(errorView, elp);

        final TextView submit = Ui.primaryButton(activity, "提交验证");
        submit.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 46.0f));
        slp.topMargin = Ui.dp(activity, 16.0f);
        card.addView(submit, slp);

        if (buyUrl != null && (buyUrl.startsWith("http://") || buyUrl.startsWith("https://"))) {
            final TextView buy = Ui.tintButton(activity, buyLabel);
            buy.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(activity, 44.0f));
            blp.topMargin = Ui.dp(activity, 10.0f);
            buy.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    External.openUrlDirect(activity, buyUrl);
                }
            });
            card.addView(buy, blp);
        }
        if (buyTip.length() > 0) {
            TextView tip = Ui.text(activity, buyTip, 13.0f, false, Theme.label3(activity));
            tip.setLineSpacing(Ui.dp(activity, 2.0f), 1.25f);
            LinearLayout.LayoutParams tlp2 = new LinearLayout.LayoutParams(-1, -2);
            tlp2.topMargin = Ui.dp(activity, 10.0f);
            card.addView(tip, tlp2);
        }

        submit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String code = input.getText().toString().trim().toUpperCase(Locale.ROOT);
                if (code.length() < 4) {
                    errorView.setText("请输入完整的卡密");
                    errorView.setVisibility(0);
                    return;
                }
                InputMethodManager imm = (InputMethodManager) activity.getSystemService(Activity.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
                }
                errorView.setVisibility(8);
                submit.setEnabled(false);
                submit.setText("正在验证…");
                submit.animate().alpha(0.7f).setDuration(120L).start();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        final CardStore.Result r = CardStore.verifyAndSave(activity, code, device);
                        activity.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (activity.isFinishing()) {
                                    return;
                                }
                                submit.setEnabled(true);
                                submit.setText("提交验证");
                                submit.animate().alpha(1.0f).setDuration(120L).start();
                                if ("disabled".equals(r.code)) {
                                    dialog.dismiss();
                                    cardGateActive = false;
                                    busy = false;
                                    continueFlow(onContinue);
                                } else if (r.ok) {
                                    cardGateActive = true;
                                    String msg = "验证成功";
                                    if (r.expireText.length() > 0) {
                                        msg = "验证成功，有效期至 " + r.expireText;
                                    }
                                    Ui.toast(activity, msg);
                                    dialog.dismiss();
                                    busy = false;
                                    continueFlow(onContinue);
                                } else {
                                    errorView.setText(r.message);
                                    errorView.setVisibility(0);
                                }
                            }
                        });
                    }
                }, "mtg-card-verify").start();
            }
        });

        outer.addView(card, new FrameLayout.LayoutParams(-1, -2, 17));
        dialog.setContentView(outer);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(-1, -2);
        }
        dialog.show();
    }
}
