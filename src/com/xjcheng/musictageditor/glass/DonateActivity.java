package com.xjcheng.musictageditor.glass;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.ui.GlassDrawable;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.File;
import java.io.FileOutputStream;

/* 捐献二创作者 */
public class DonateActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Theme.bg(this));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        page.addView(Ui.navBar(this, "捐献二创作者", "返回", null, null, null), new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(1);
        content.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 8.0f), Ui.dp(this, 16.0f), Ui.dp(this, 36.0f));

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(1);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(this, 18.0f), Ui.dp(this, 22.0f), Ui.dp(this, 18.0f), Ui.dp(this, 20.0f));
        hero.setBackground(new GlassDrawable(this, Ui.dp(this, 16.0f)));
        hero.setElevation(Ui.dp(this, 8.0f));
        hero.addView(Ui.text(this, "感谢您的支持", 18.0f, true, Theme.label(this)));
        TextView heroSub = Ui.text(this, "本软件为开源学习项目，完全免费、无广告、无内购", 13.0f, false, Theme.label2(this));
        LinearLayout.LayoutParams heroSubLp = new LinearLayout.LayoutParams(-2, -2);
        heroSubLp.topMargin = Ui.dp(this, 8.0f);
        hero.addView(heroSub, heroSubLp);

        ImageView codeImg = new ImageView(this);
        codeImg.setImageResource(R.drawable.donate_new);
        codeImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        codeImg.setBackground(Ui.roundBg(this, -1, 14.0f));
        codeImg.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 6.0f));
        Ui.roundedImage(codeImg, Ui.dp(this, 14.0f));
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(Ui.dp(this, 196.0f), Ui.dp(this, 196.0f));
        imgLp.topMargin = Ui.dp(this, 18.0f);
        codeImg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showZanCodeDialog();
            }
        });
        hero.addView(codeImg, imgLp);

        TextView codeCaption = Ui.text(this, "梓 的赞赏码 · 所获赞赏用于支持二创作者", 13.0f, false, Theme.label2(this));
        LinearLayout.LayoutParams capLp = new LinearLayout.LayoutParams(-2, -2);
        capLp.topMargin = Ui.dp(this, 12.0f);
        hero.addView(codeCaption, capLp);

        TextView zanBtn = Ui.primaryButton(this, "微信赞赏 · 二创作者");
        zanBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams zanLp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 46.0f));
        zanLp.topMargin = Ui.dp(this, 18.0f);
        zanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showZanCodeDialog();
            }
        });
        hero.addView(zanBtn, zanLp);

        LinearLayout zanRow = new LinearLayout(this);
        zanRow.setOrientation(0);
        TextView saveBtn = Ui.tintButton(this, "保存赞赏码");
        TextView wxBtn = Ui.tintButton(this, "打开微信");
        LinearLayout.LayoutParams halfLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        halfLp.topMargin = Ui.dp(this, 10.0f);
        zanRow.addView(saveBtn, halfLp);
        LinearLayout.LayoutParams halfLp2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        halfLp2.topMargin = Ui.dp(this, 10.0f);
        halfLp2.leftMargin = Ui.dp(this, 10.0f);
        zanRow.addView(wxBtn, halfLp2);
        hero.addView(zanRow);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveZanCode();
            }
        });
        wxBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openWeChat();
            }
        });

        content.addView(hero, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout creators = Ui.card(this);
        creators.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 8.0f), Ui.dp(this, 16.0f), Ui.dp(this, 8.0f));
        creators.addView(creatorRow(R.drawable.avatar_luo, "洛", "UI 与前端页面优化", "QQ：3193995466", true));
        creators.addView(Ui.divider(this, 0));
        creators.addView(creatorRow(R.drawable.avatar_xiaolin, "小林", "后端与测试工作", "QQ：3396234717", false));
        LinearLayout.LayoutParams creatorsLp = new LinearLayout.LayoutParams(-1, -2);
        creatorsLp.topMargin = Ui.dp(this, 14.0f);
        content.addView(creators, creatorsLp);

        LinearLayout author = Ui.card(this);
        author.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f));
        author.addView(Ui.text(this, "支持原作者 vincentlwc", 15.5f, true, Theme.label(this)));
        TextView authorSub = Ui.text(this, "「歌词标签」基于原作者 vincentlwc 的「音乐标签」重构而来，您也可以直接赞赏原作者。", 13.0f, false, Theme.label2(this));
        authorSub.setLineSpacing(Ui.dp(this, 3.0f), 1.2f);
        LinearLayout.LayoutParams asLp = new LinearLayout.LayoutParams(-1, -2);
        asLp.topMargin = Ui.dp(this, 8.0f);
        author.addView(authorSub, asLp);
        ImageView authorCode = new ImageView(this);
        authorCode.setImageResource(R.drawable.wechat_donate);
        authorCode.setScaleType(ImageView.ScaleType.CENTER_CROP);
        authorCode.setBackground(Ui.roundBg(this, -1, 14.0f));
        authorCode.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 6.0f));
        Ui.roundedImage(authorCode, Ui.dp(this, 14.0f));
        LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(Ui.dp(this, 188.0f), Ui.dp(this, 188.0f));
        acLp.topMargin = Ui.dp(this, 14.0f);
        acLp.gravity = Gravity.CENTER_HORIZONTAL;
        authorCode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showAuthorZanDialog();
            }
        });
        author.addView(authorCode, acLp);
        TextView authorCodeCaption = Ui.text(this, "vincentlwc 的微信赞赏码", 13.0f, false, Theme.label2(this));
        authorCodeCaption.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams accLp = new LinearLayout.LayoutParams(-1, -2);
        accLp.topMargin = Ui.dp(this, 10.0f);
        author.addView(authorCodeCaption, accLp);
        LinearLayout authorRow = new LinearLayout(this);
        authorRow.setOrientation(0);
        TextView authorSaveBtn = Ui.tintButton(this, "保存赞赏码");
        TextView authorWxBtn = Ui.tintButton(this, "打开微信");
        LinearLayout.LayoutParams ah1 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        ah1.topMargin = Ui.dp(this, 10.0f);
        authorRow.addView(authorSaveBtn, ah1);
        LinearLayout.LayoutParams ah2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        ah2.topMargin = Ui.dp(this, 10.0f);
        ah2.leftMargin = Ui.dp(this, 10.0f);
        authorRow.addView(authorWxBtn, ah2);
        author.addView(authorRow);
        authorSaveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showAuthorZanDialog();
            }
        });
        authorWxBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openWeChat();
            }
        });
        LinearLayout.LayoutParams authorLp = new LinearLayout.LayoutParams(-1, -2);
        authorLp.topMargin = Ui.dp(this, 14.0f);
        content.addView(author, authorLp);

        scroll.addView(content);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        content.setAlpha(0.0f);
        content.setTranslationY(Ui.dp(this, 14.0f));
        content.animate().alpha(1.0f).translationY(0.0f).setDuration(280L).start();
    }

    private LinearLayout creatorRow(int avatarRes, String name, String role, String qq, boolean top) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 12.0f), 0, Ui.dp(this, 12.0f));
        ImageView avatar = new ImageView(this);
        avatar.setImageResource(avatarRes);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Ui.roundedImage(avatar, Ui.dp(this, 22.0f));
        row.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(this, 44.0f), Ui.dp(this, 44.0f)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(1);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        ilp.leftMargin = Ui.dp(this, 12.0f);
        info.addView(Ui.text(this, name, 15.5f, true, Theme.label(this)));
        TextView sub = Ui.text(this, role + " · " + qq, 13.0f, false, Theme.label2(this));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 3.0f);
        info.addView(sub, slp);
        row.addView(info, ilp);
        return row;
    }

    private void showZanCodeDialog() {
        Ui.dialog(this, "微信赞赏 · 二创作者", "请保存赞赏码，随后在微信「扫一扫」中从相册选择该图片完成赞赏。", "保存赞赏码", new Runnable() {
            @Override
            public void run() {
                DonateActivity.this.saveZanCode();
            }
        }, "取消").show();
    }

    private void showAuthorZanDialog() {
        Ui.dialog(this, "微信赞赏 · 原作者", "请保存赞赏码，随后在微信「扫一扫」中从相册选择该图片完成赞赏。", "保存赞赏码", new Runnable() {
            @Override
            public void run() {
                DonateActivity.this.saveZanCodeResource(R.drawable.wechat_donate, "原作者赞赏码.png");
            }
        }, "取消").show();
    }

    private void saveZanCode() {
        saveZanCodeResource(R.drawable.donate_new, "二创作者赞赏码.png");
    }

    private void saveZanCodeResource(int resId, String fileName) {
        try {
            Bitmap bitmap = BitmapFactory.decodeResource(getResources(), resId);
            if (bitmap == null) {
                Ui.toast(this, "保存失败：图片资源异常");
                return;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "歌词标签");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File out = new File(dir, fileName);
            FileOutputStream fos = new FileOutputStream(out);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            try {
                MediaScannerConnection.scanFile(getApplicationContext(), new String[]{out.getAbsolutePath()}, null, null);
            } catch (Throwable ignored) {
            }
            Ui.toast(this, "已保存至相册：" + out.getAbsolutePath());
        } catch (Throwable th) {
            Ui.toast(this, "保存失败，请检查存储权限后重试");
        }
    }

    private void openWeChat() {
        External.openWeChat(this, null);
    }
}
