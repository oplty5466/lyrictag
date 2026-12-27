package com.xjcheng.musictageditor.glass;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.ErrorLog;
import com.xjcheng.musictageditor.glass.data.FeedbackApi;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ErrorLogActivity extends BaseActivity {
    private static final int MATCH = -1;
    private static final int WRAP = -2;
    private Adapter adapter;
    private TextView countView;
    private TextView emptyView;
    private final List<ErrorLog.Entry> items = new ArrayList();
    private ListView list;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        buildUi();
        reload();
    }

    private void buildUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, "错误日志与反馈", "返回", null, null, null), new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 12.0f));
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f));
        TextView text = Ui.text(this, "记录本机最近 200 条失败操作，仅保存在本机；仅在您主动提交反馈时上传。", 13.5f, false, Theme.label2(this));
        text.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        card.addView(text, new LinearLayout.LayoutParams(-1, -2));
        this.countView = Ui.text(this, "", 13.5f, true, Theme.label(this));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.topMargin = Ui.dp(this, 8.0f);
        card.addView(this.countView, layoutParams);
        TextView text2 = Ui.text(this, "反馈邮箱：3193995466@qq.com", 13.5f, false, Theme.accent(this));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.topMargin = Ui.dp(this, 8.0f);
        card.addView(text2, layoutParams2);
        linearLayout2.addView(card, new LinearLayout.LayoutParams(-1, -2));

        TextView submitBtn = Ui.primaryButton(this, "提交反馈至服务器");
        submitBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ErrorLogActivity.this.submitFeedback();
            }
        });
        LinearLayout.LayoutParams submitLp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 46.0f));
        submitLp.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(submitBtn, submitLp);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = Ui.dp(this, 12.0f);
        TextView tintButton = Ui.tintButton(this, "复制日志");
        tintButton.setGravity(17);
        tintButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ErrorLogActivity.this.copyReport();
            }
        });
        TextView tintButton2 = Ui.tintButton(this, "邮件反馈");
        tintButton2.setGravity(17);
        tintButton2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ErrorLogActivity.this.sendMail();
            }
        });
        TextView tintButton3 = Ui.tintButton(this, "清空");
        tintButton3.setGravity(17);
        tintButton3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Ui.dangerDialog(ErrorLogActivity.this, "清空错误日志", "清空后无法恢复，仅影响本机日志记录。", "清空", new Runnable() {
                    @Override
                    public void run() {
                        ErrorLog.clear(ErrorLogActivity.this);
                        ErrorLogActivity.this.reload();
                        Ui.toast(ErrorLogActivity.this, "已清空错误日志");
                    }
                }, "取消").show();
            }
        });
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams5.leftMargin = Ui.dp(this, 8.0f);
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams6.leftMargin = Ui.dp(this, 8.0f);
        linearLayout3.addView(tintButton, layoutParams4);
        linearLayout3.addView(tintButton2, layoutParams5);
        linearLayout3.addView(tintButton3, layoutParams6);
        linearLayout2.addView(linearLayout3, layoutParams3);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, -2));
        ListView listView = new ListView(this);
        this.list = listView;
        listView.setDivider(null);
        this.list.setDividerHeight(Ui.dp(this, 12.0f));
        this.list.setClipToPadding(false);
        this.list.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 32.0f));
        this.list.setVerticalScrollBarEnabled(false);
        this.list.setSelector(new ColorDrawable(0));
        Adapter adapter = new Adapter();
        this.adapter = adapter;
        this.list.setAdapter((ListAdapter) adapter);
        linearLayout.addView(this.list, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        TextView text3 = Ui.text(this, "暂无错误记录与反馈", 15.0f, false, Theme.label3(this));
        this.emptyView = text3;
        text3.setGravity(17);
        this.emptyView.setVisibility(8);
        linearLayout.addView(this.emptyView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
    }

    public void reload() {
        this.items.clear();
        this.items.addAll(ErrorLog.list(this));
        Ui.setTextAnimated(this.countView, "共 " + this.items.size() + " 条记录");
        Adapter adapter = this.adapter;
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        this.emptyView.setVisibility(this.items.isEmpty() ? 0 : 8);
        this.list.setVisibility(this.items.isEmpty() ? 8 : 0);
    }

    public void copyReport() {
        try {
            ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("歌词标签错误日志", ErrorLog.buildReport(this)));
            Ui.toast(this, "日志已复制，可粘贴发送至 3193995466@qq.com");
        } catch (Throwable unused) {
            Ui.toast(this, "复制失败");
        }
    }

    public void sendMail() {
        Intent intent = External.buildMailIntent("3193995466@qq.com", "歌词标签 错误日志反馈", ErrorLog.buildReport(this));
        if (!External.canHandle(this, intent)) {
            copyReport();
            Ui.toast(this, "未找到邮件应用，已复制日志，请手动发送至 3193995466@qq.com");
            return;
        }
        External.openMail(this, intent, null);
    }

    private void submitFeedback() {
        final String report = ErrorLog.buildReport(this);
        Ui.toast(this, "正在提交反馈…");
        FeedbackApi.submit(this, "error", report, "", new FeedbackApi.Callback() {
            @Override
            public void onResult(boolean ok, String message) {
                if (ErrorLogActivity.this.isFinishing()) {
                    return;
                }
                Ui.dialog(ErrorLogActivity.this, ok ? "提交成功" : "提交失败", message, "知道了", (Runnable) null, (String) null).show();
            }
        });
    }

    private class Adapter extends BaseAdapter {
        private final SimpleDateFormat fmt;

        @Override
        public long getItemId(int i) {
            return i;
        }

        private Adapter() {
            this.fmt = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT);
        }

        class Holder {
            TextView detail;
            TextView op;
            TextView path;
            TextView reason;
            TextView time;

            Holder() {
            }
        }

        @Override
        public int getCount() {
            return ErrorLogActivity.this.items.size();
        }

        @Override
        public Object getItem(int i) {
            return ErrorLogActivity.this.items.get(i);
        }

        @Override
        public View getView(int i, View view, ViewGroup viewGroup) {
            Holder holder;
            View view2;
            if (view == null) {
                LinearLayout linearLayout = new LinearLayout(ErrorLogActivity.this);
                linearLayout.setOrientation(1);
                ErrorLogActivity errorLogActivity = ErrorLogActivity.this;
                linearLayout.setBackground(Ui.roundBg(errorLogActivity, Theme.card(errorLogActivity), 16.0f));
                linearLayout.setPadding(Ui.dp(ErrorLogActivity.this, 16.0f), Ui.dp(ErrorLogActivity.this, 14.0f), Ui.dp(ErrorLogActivity.this, 16.0f), Ui.dp(ErrorLogActivity.this, 14.0f));
                holder = new Holder();
                LinearLayout linearLayout2 = new LinearLayout(ErrorLogActivity.this);
                linearLayout2.setOrientation(0);
                linearLayout2.setGravity(16);
                ErrorLogActivity errorLogActivity2 = ErrorLogActivity.this;
                holder.op = Ui.text(errorLogActivity2, "", 15.0f, true, Theme.label(errorLogActivity2));
                linearLayout2.addView(holder.op, new LinearLayout.LayoutParams(0, -2, 1.0f));
                ErrorLogActivity errorLogActivity3 = ErrorLogActivity.this;
                holder.time = Ui.text(errorLogActivity3, "", 12.5f, false, Theme.label3(errorLogActivity3));
                linearLayout2.addView(holder.time);
                linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                ErrorLogActivity errorLogActivity4 = ErrorLogActivity.this;
                holder.reason = Ui.text(errorLogActivity4, "", 14.0f, false, Theme.accent(errorLogActivity4));
                holder.reason.setLineSpacing(Ui.dp(ErrorLogActivity.this, 2.0f), 1.2f);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                layoutParams.topMargin = Ui.dp(ErrorLogActivity.this, 8.0f);
                linearLayout.addView(holder.reason, layoutParams);
                ErrorLogActivity errorLogActivity5 = ErrorLogActivity.this;
                holder.path = Ui.text(errorLogActivity5, "", 12.5f, false, Theme.label2(errorLogActivity5));
                holder.path.setSingleLine(true);
                holder.path.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams2.topMargin = Ui.dp(ErrorLogActivity.this, 6.0f);
                linearLayout.addView(holder.path, layoutParams2);
                ErrorLogActivity errorLogActivity6 = ErrorLogActivity.this;
                holder.detail = Ui.text(errorLogActivity6, "", 12.5f, false, Theme.label3(errorLogActivity6));
                holder.detail.setLineSpacing(Ui.dp(ErrorLogActivity.this, 2.0f), 1.2f);
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams3.topMargin = Ui.dp(ErrorLogActivity.this, 4.0f);
                linearLayout.addView(holder.detail, layoutParams3);
                linearLayout.setTag(holder);
                view2 = linearLayout;
            } else {
                holder = (Holder) view.getTag();
                view2 = view;
            }
            ErrorLog.Entry entry = (ErrorLog.Entry) ErrorLogActivity.this.items.get(i);
            holder.op.setText(entry.op);
            holder.time.setText(this.fmt.format(new Date(entry.time)));
            holder.reason.setText("失败原因：" + entry.reason);
            holder.path.setText("文件：" + entry.path);
            holder.detail.setText(entry.detail);
            holder.detail.setVisibility((entry.detail == null || entry.detail.isEmpty()) ? 8 : 0);
            return view2;
        }
    }
}
