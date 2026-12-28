package com.xjcheng.musictageditor.glass;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.ErrorLog;
import com.xjcheng.musictageditor.glass.data.FeedbackApi;
import com.xjcheng.musictageditor.glass.ui.Thumb;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/* 用户反馈页：想说的话 + 联系方式 + 可选错误日志 + 最多 5 张图片（每张不超过 3MB）。 */
public class FeedbackActivity extends BaseActivity {
    private static final int REQ_PICK_IMAGES = 4101;
    private static final int MAX_IMAGES = 5;

    private EditText messageInput;
    private EditText contactInput;
    private CheckBox logCheck;
    private LinearLayout imageRow;
    private TextView imageCountView;
    private TextView submitBtn;
    private boolean submitting = false;
    private final List<Uri> images = new ArrayList<>();

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        buildUi();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Theme.bg(this));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        page.addView(Ui.navBar(this, "用户反馈", "返回", null, "错误日志", new Runnable() {
            @Override
            public void run() {
                startActivity(new Intent(FeedbackActivity.this, ErrorLogActivity.class));
            }
        }), new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(1);
        body.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 6.0f), Ui.dp(this, 16.0f), Ui.dp(this, 28.0f));

        TextView tip = Ui.text(this, "写下你想说的话、遇到的问题或建议；可以附带最近错误日志与截图，帮助我们更快定位和改进。", 13.5f, false, Theme.label2(this));
        tip.setLineSpacing(Ui.dp(this, 2.0f), 1.25f);
        LinearLayout.LayoutParams tipLp = new LinearLayout.LayoutParams(-1, -2);
        tipLp.leftMargin = Ui.dp(this, 4.0f);
        tipLp.bottomMargin = Ui.dp(this, 10.0f);
        body.addView(tip, tipLp);

        // 反馈内容
        LinearLayout msgCard = Ui.card(this);
        msgCard.setOrientation(1);
        msgCard.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 12.0f), Ui.dp(this, 14.0f), Ui.dp(this, 12.0f));
        msgCard.addView(Ui.text(this, "反馈内容", 13.0f, true, Theme.accent(this)));
        this.messageInput = Ui.fillEdit(this, "写下你想反馈的内容…");
        this.messageInput.setSingleLine(false);
        this.messageInput.setGravity(Gravity.TOP | Gravity.START);
        this.messageInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        this.messageInput.setMinLines(5);
        this.messageInput.setHorizontallyScrolling(false);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
        mlp.topMargin = Ui.dp(this, 8.0f);
        msgCard.addView(this.messageInput, mlp);
        body.addView(msgCard, new LinearLayout.LayoutParams(-1, -2));

        // 联系方式
        LinearLayout contactCard = Ui.card(this);
        contactCard.setOrientation(1);
        contactCard.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 12.0f), Ui.dp(this, 14.0f), Ui.dp(this, 12.0f));
        LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(-1, -2);
        cclp.topMargin = Ui.dp(this, 12.0f);
        contactCard.addView(Ui.text(this, "联系方式（选填）", 13.0f, true, Theme.accent(this)));
        this.contactInput = Ui.fillEdit(this, "QQ / 邮箱，方便我们回复你");
        LinearLayout.LayoutParams cilp = new LinearLayout.LayoutParams(-1, -2);
        cilp.topMargin = Ui.dp(this, 8.0f);
        contactCard.addView(this.contactInput, cilp);
        body.addView(contactCard, cclp);

        // 错误日志
        LinearLayout logCard = Ui.card(this);
        logCard.setOrientation(1);
        logCard.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 12.0f), Ui.dp(this, 14.0f), Ui.dp(this, 12.0f));
        LinearLayout.LayoutParams lclp = new LinearLayout.LayoutParams(-1, -2);
        lclp.topMargin = Ui.dp(this, 12.0f);
        logCard.addView(Ui.text(this, "错误日志", 13.0f, true, Theme.accent(this)));
        this.logCheck = new CheckBox(this);
        this.logCheck.setText("附带最近错误日志（仅在提交时上传）");
        this.logCheck.setTextSize(14.5f);
        this.logCheck.setTextColor(Theme.label(this));
        this.logCheck.setChecked(true);
        this.logCheck.setButtonTintList(android.content.res.ColorStateList.valueOf(Theme.accent(this)));
        LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(-1, -2);
        chlp.topMargin = Ui.dp(this, 4.0f);
        logCard.addView(this.logCheck, chlp);
        TextView logLink = Ui.text(this, "查看或清空本机错误日志", 13.0f, false, Theme.accent(this));
        logLink.setPadding(0, Ui.dp(this, 6.0f), 0, Ui.dp(this, 2.0f));
        logLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startActivity(new Intent(FeedbackActivity.this, ErrorLogActivity.class));
            }
        });
        logCard.addView(logLink);
        body.addView(logCard, lclp);

        // 图片
        LinearLayout imgCard = Ui.card(this);
        imgCard.setOrientation(1);
        imgCard.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 12.0f), Ui.dp(this, 14.0f), Ui.dp(this, 12.0f));
        LinearLayout.LayoutParams iclp = new LinearLayout.LayoutParams(-1, -2);
        iclp.topMargin = Ui.dp(this, 12.0f);
        LinearLayout imgHead = new LinearLayout(this);
        imgHead.setOrientation(0);
        imgHead.setGravity(Gravity.CENTER_VERTICAL);
        imgHead.addView(Ui.text(this, "图片（选填）", 13.0f, true, Theme.accent(this)), new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.imageCountView = Ui.text(this, "0 / " + MAX_IMAGES, 12.5f, false, Theme.label3(this));
        imgHead.addView(this.imageCountView);
        imgCard.addView(imgHead);
        TextView imgTip = Ui.text(this, "最多 5 张，每张不超过 3MB；过大的图片会自动压缩。", 12.5f, false, Theme.label3(this));
        LinearLayout.LayoutParams itlp = new LinearLayout.LayoutParams(-1, -2);
        itlp.topMargin = Ui.dp(this, 5.0f);
        imgCard.addView(imgTip, itlp);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        this.imageRow = new LinearLayout(this);
        this.imageRow.setOrientation(0);
        this.imageRow.setGravity(Gravity.CENTER_VERTICAL);
        this.imageRow.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
        hs.addView(this.imageRow, new FrameLayout.LayoutParams(-2, -2));
        imgCard.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        body.addView(imgCard, iclp);

        this.submitBtn = Ui.primaryButton(this, "提交反馈");
        this.submitBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 48.0f));
        slp.topMargin = Ui.dp(this, 18.0f);
        this.submitBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                submit();
            }
        });
        body.addView(this.submitBtn, slp);

        TextView mail = Ui.text(this, "也可以发送邮件至 3193995466@qq.com", 12.5f, false, Theme.label3(this));
        mail.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mlp2 = new LinearLayout.LayoutParams(-1, -2);
        mlp2.topMargin = Ui.dp(this, 12.0f);
        body.addView(mail, mlp2);

        scroll.addView(body, new FrameLayout.LayoutParams(-1, -2));
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        refreshImages();
    }

    private void refreshImages() {
        this.imageRow.removeAllViews();
        for (int i = 0; i < this.images.size(); i++) {
            final int index = i;
            final Uri uri = this.images.get(i);
            FrameLayout box = new FrameLayout(this);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(this, 78.0f), Ui.dp(this, 78.0f));
            blp.rightMargin = Ui.dp(this, 10.0f);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(Ui.roundBg(this, Theme.fill(this), 10.0f));
            iv.setClipToOutline(true);
            Thumb.load("fb:" + uri.toString(), iv, new Thumb.Loader() {
                @Override
                public Bitmap load() {
                    return decodeThumb(FeedbackActivity.this.getApplicationContext(), uri, 240);
                }
            });
            box.addView(iv, new FrameLayout.LayoutParams(-1, -1));

            TextView del = Ui.text(this, "×", 14.0f, true, Color.WHITE);
            del.setGravity(Gravity.CENTER);
            del.setBackground(Ui.roundBg(this, 0xcc000000, 11.0f));
            del.setClickable(true);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (index >= 0 && index < FeedbackActivity.this.images.size()) {
                        FeedbackActivity.this.images.remove(index);
                        FeedbackActivity.this.refreshImages();
                    }
                }
            });
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f), Gravity.TOP | Gravity.END);
            dlp.topMargin = Ui.dp(this, 3.0f);
            dlp.rightMargin = Ui.dp(this, 3.0f);
            box.addView(del, dlp);
            this.imageRow.addView(box, blp);
        }
        if (this.images.size() < MAX_IMAGES) {
            LinearLayout add = new LinearLayout(this);
            add.setOrientation(1);
            add.setGravity(Gravity.CENTER);
            add.setBackground(Ui.roundBg(this, Theme.fill(this), 10.0f));
            add.setClickable(true);
            Ui.touchScale(add);
            TextView plus = Ui.text(this, "+", 24.0f, false, Theme.accent(this));
            plus.setGravity(Gravity.CENTER);
            add.addView(plus);
            TextView label = Ui.text(this, "添加图片", 11.5f, false, Theme.label2(this));
            label.setGravity(Gravity.CENTER);
            add.addView(label);
            add.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    pickImages();
                }
            });
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 78.0f), Ui.dp(this, 78.0f));
            this.imageRow.addView(add, alp);
        }
        this.imageCountView.setText(this.images.size() + " / " + MAX_IMAGES);
    }

    private static Bitmap decodeThumb(android.content.Context context, Uri uri, int maxSide) {
        InputStream in = null;
        try {
            in = context.getContentResolver().openInputStream(uri);
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            int total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 40 * 1024 * 1024) {
                    return null;
                }
                baos.write(buf, 0, n);
            }
            return Thumb.decode(baos.toByteArray(), maxSide);
        } catch (Throwable th) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private void pickImages() {
        int remain = MAX_IMAGES - this.images.size();
        if (remain <= 0) {
            Ui.toast(this, "最多只能添加 5 张图片");
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(Intent.createChooser(intent, "选择图片"), REQ_PICK_IMAGES);
        } catch (Throwable th) {
            Ui.toast(this, "无法打开图片选择器");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_IMAGES || resultCode != RESULT_OK || data == null) {
            return;
        }
        List<Uri> picked = new ArrayList<>();
        try {
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    Uri u = data.getClipData().getItemAt(i).getUri();
                    if (u != null) {
                        picked.add(u);
                    }
                }
            } else if (data.getData() != null) {
                picked.add(data.getData());
            }
        } catch (Throwable ignored) {
        }
        int added = 0;
        for (int i = 0; i < picked.size(); i++) {
            if (this.images.size() >= MAX_IMAGES) {
                Ui.toast(this, "最多只能添加 5 张图片，超出的已忽略");
                break;
            }
            this.images.add(picked.get(i));
            added++;
        }
        if (added > 0) {
            refreshImages();
        }
    }

    private void submit() {
        if (this.submitting) {
            return;
        }
        if (!Net.require(this)) {
            return;
        }
        final String content = this.messageInput.getText().toString().trim();
        final String contact = this.contactInput.getText().toString().trim();
        final String logs = this.logCheck.isChecked() ? ErrorLog.buildReport(this) : "";
        if (content.length() == 0 && logs.length() == 0 && this.images.isEmpty()) {
            Ui.toast(this, "请写下反馈内容，或添加图片后再提交");
            return;
        }
        this.submitting = true;
        this.submitBtn.setEnabled(false);
        this.submitBtn.setAlpha(0.65f);
        this.submitBtn.setText("正在提交…");
        final List<Uri> sendImages = new ArrayList<>(this.images);
        FeedbackApi.submit(this, content, logs, contact, sendImages, new FeedbackApi.Callback() {
            @Override
            public void onResult(boolean ok, String message) {
                if (FeedbackActivity.this.isFinishing()) {
                    return;
                }
                FeedbackActivity.this.submitting = false;
                FeedbackActivity.this.submitBtn.setEnabled(true);
                FeedbackActivity.this.submitBtn.setAlpha(1.0f);
                FeedbackActivity.this.submitBtn.setText("提交反馈");
                Ui.dialog(FeedbackActivity.this, ok ? "提交成功" : "提交失败", message, "好的", new Runnable() {
                    @Override
                    public void run() {
                        if (!FeedbackActivity.this.isFinishing()) {
                            FeedbackActivity.this.messageInput.setText("");
                            FeedbackActivity.this.contactInput.setText("");
                            FeedbackActivity.this.images.clear();
                            FeedbackActivity.this.refreshImages();
                        }
                    }
                }, null).show();
            }
        });
    }
}