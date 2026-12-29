package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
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

/* 启动公告：有网时拉取公告，无网时提示离线模式；不做卡密与环境强校验。 */
public final class NoticeCenter {
    private static final String NOTICE_URL = CardStore.BASE + "/api/notice?app=lyrictag&v=" + AppInfo.VERSION_NAME;
    private static boolean launched = false;

    private NoticeCenter() {
    }

    public static void maybeShow(final Activity activity, final Runnable onContinue) {
        if (activity == null) {
            if (onContinue != null) {
                onContinue.run();
            }
            return;
        }
        if (launched) {
            if (onContinue != null) {
                onContinue.run();
            }
            return;
        }
        launched = true;
        if (!Net.hasNetwork(activity)) {
            showOfflineDialog(activity, onContinue);
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final JSONObject cfg;
                String resp = CardStore.httpGet(NOTICE_URL, 3500, 5000);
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
                    return;
                }
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing()) {
                            return;
                        }
                        NoticeCenter.handle(activity, cfg, onContinue);
                    }
                });
            }
        }, "mtg-notice").start();
    }

    private static void handle(final Activity activity, JSONObject cfg, final Runnable onContinue) {
        if (cfg == null) {
            // 有网络但公告服务暂时不可用时直接放行，不阻断本地功能
            continueFlow(onContinue);
            return;
        }
        if (!cfg.optBoolean("enabled", false)) {
            continueFlow(onContinue);
            return;
        }
        String mode = cfg.optString("mode", "notice");
        if (!"notice".equals(mode)) {
            // 旧配置里的 card 模式不再做强校验
            continueFlow(onContinue);
            return;
        }
        JSONObject notice = cfg.optJSONObject("notice");
        if (notice == null) {
            continueFlow(onContinue);
            return;
        }
        String id = notice.optString("id", "");
        String title = notice.optString("title", "");
        String body = notice.optString("body", "");
        String frequency = notice.optString("frequency", "once");
        boolean allowNoRemind = notice.optBoolean("allowNoRemind", true);
        if (title.length() == 0 && body.length() == 0) {
            continueFlow(onContinue);
            return;
        }
        String noRemindId = Prefs.noticeNoRemindId(activity);
        if (id.length() > 0 && id.equals(noRemindId)) {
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

    private static void showOfflineDialog(final Activity activity, final Runnable onContinue) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        try {
            Dialog d = Ui.dialog(activity, "离线模式",
                    "当前没有网络连接，已进入离线模式。\n\n本地扫描、标签编辑、歌词与封面读取等本地功能可正常使用；在线搜索、音乐下载、登录注册、检查更新与提交反馈等功能暂不可用。",
                    "确定", new Runnable() {
                        @Override
                        public void run() {
                            continueFlow(onContinue);
                        }
                    }, null);
            d.setCancelable(false);
            d.setCanceledOnTouchOutside(false);
            d.show();
        } catch (Throwable ignored) {
            continueFlow(onContinue);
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
        dialog.show();
    }
}
