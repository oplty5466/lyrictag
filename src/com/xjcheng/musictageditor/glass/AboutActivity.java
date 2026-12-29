package com.xjcheng.musictageditor.glass;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.ui.Ui;

public class AboutActivity extends BaseActivity {
    private static final String TXT_BASE = "本软件「歌词标签」基于以下软件进行二次重构：\n\n• 原软件：音乐标签（MusicTag）Android 版 v1.2.7.2\n• 原包名：com.xjcheng.musictageditor\n• 原作者：vincentlwc（网名 vinlxc）\n• 原作者博客：https://www.cnblogs.com/vinlxc/\n• 原作者邮箱：vincentleilwc@126.com\n• 原版状态：官方渠道已停止更新";
    private static final String TXT_CHANGES = "v6.2.17Beta · 32：\n• 调整音乐详情页面，移除多余标题、搜索栏、音质标识与下载提示，使页面更简洁；\n• 新增音乐搜索结果的专辑封面展示，封面加载失败时自动回退显示原专辑图片；\n• 全新界面配色与视觉层次，新增顶部渐变主视觉区、胶囊分段与渐变按钮；\n• 优化按钮圆角、卡片间距与输入框聚焦效果，提升整体观感与一致性；\n• 新增轻触按键的细腻触感反馈，优化按压与回弹动效；\n• 修复多处版本信息显示不一致的问题。\n\nv6.2.16Beta · 31：\n• 新增用户反馈功能支持填写文字、联系方式、附带最近错误日志及最多 5 张图片；\n• 新增对 JPG、PNG、GIF、WebP、BMP、HEIC、AVIF、TIFF 等常见图片格式的支持，超出大小限制的图片将自动压缩；\n• 修复提交反馈时偶发提示“图片数据格式不正确”的问题；\n• 修复打开“用户反馈”时意外退出的问题；\n• 优化更新下载体验：下载状态由系统通知栏展示，应用内不再弹出提示，下次启动或切至后台后自动完成更新；\n• 优化离线使用体验：无网络时仍可正常使用本地标签编辑功能，在线功能将提示网络不可用；\n• 精简多余校验流程，提升启动与使用流畅度。\n\nv6.2.15Beta · 30：\n• 新增离线模式：无网络时仍可使用本地标签编辑功能，在线功能将提示网络不可用；\n• 精简启动校验流程，提升启动与使用流畅度；\n• 优化音乐下载、第三方账号登录与注册体验，访问地址定时更新；\n• 重做用户反馈页面：支持文字、联系方式、错误日志与最多 5 张图片；\n• 优化应用更新体验：支持静默下载，下次启动或切至后台后自动生效。\n\nv6.2.15Beta · 29：\n• 整理项目结构，清理冗余注释与未使用代码；\n• 恢复简洁经典界面，移除实验性视觉风格；\n• 保留音乐下载、账号登录、应用更新与歌曲删除等功能。\n\nv1.0 — v5.0：\n• 实现本地音乐扫描、MP3 标签编辑、歌词与封面检索；\n• 完善歌曲、专辑、艺术家、文件夹四类视图；\n• 新增多字段编辑、歌词工具、简繁转换、标签历史与批量处理；\n• 支持 MP3、FLAC、M4A / MP4 标签读写；\n• 应用更名为「歌词标签」，新增用户协议与隐私政策确认；\n• 新增音乐下载、捐献二创作者页面与错误日志反馈。\n\nv6.0 — v6.2.14：\n• 重构底部导航与页面过渡，优化界面布局与安全区适配；\n• 新增公告弹窗、版本更新推送与应用内下载覆盖安装；\n• 新增歌曲删除、每日一言与音乐下载双列结果页；\n• 完善登录注册、歌词与封面搜索、批量修改与标签历史；\n• 新增多语言界面，优化扫描速度、弹窗与输入框交互体验；\n• 修复歌曲封面闪现、状态栏遮挡等问题。";
    private static final String TXT_DECL = "1. 本软件为开源学习项目，仅用于学习、研究与技术交流，不提供任何形式的商业服务或保证。\n2. 用户应自行承担使用本软件的全部风险与责任；因使用本软件产生的任何直接或间接损失，开发者不承担责任。\n3. 「音乐标签」的名称与相关权利归原作者 vincentlwc 所有；本软件与原作者无任何官方关联。\n4. 本软件不会收集用户的个人隐私信息；反馈内容、主动附带的错误日志与图片仅用于排查问题与支撑软件更新迭代。\n5. 本软件支持离线使用：无网络时本地标签编辑功能仍可正常使用，在线功能需在联网环境下使用。";

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, "关于软件", "返回", null, null, null), new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 36.0f));
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 14.0f));
        card.addView(Ui.text(this, HotHooks.appName(this, "歌词标签"), 18.0f, true, Theme.label(this)));
        TextView text = Ui.text(this, "版本 v" + AppInfo.VERSION_NAME + " · 开源学习项目", 13.5f, false, Theme.accent(this));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 4.0f);
        card.addView(text, layoutParams);
        TextView text2 = Ui.text(this, "应用包名：com.xjcheng.musictageditor.glass\n更新日期：2026-12-30", 13.0f, false, Theme.label2(this));
        text2.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 8.0f);
        card.addView(text2, layoutParams2);
        linearLayout2.addView(card, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout card2 = Ui.card(this);
        card2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 12.0f));
        card2.addView(Ui.text(this, "二创作者", 16.5f, true, Theme.label(this)));
        card2.addView(authorRow(R.drawable.avatar_luo, "洛", "UI 与前端页面优化", "QQ：3193995466"));
        card2.addView(Ui.divider(this, 72));
        card2.addView(authorRow(R.drawable.avatar_xiaolin, "小林", "后端与测试工作", "QQ：3396234717"));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = Ui.dp(this, 14.0f);
        linearLayout2.addView(card2, layoutParams3);
        linearLayout2.addView(card("基于什么软件重构", TXT_BASE));
        linearLayout2.addView(card("版本更新说明", TXT_CHANGES));
        linearLayout2.addView(card("使用声明", TXT_DECL));
        LinearLayout card3 = Ui.card(this);
        card3.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 14.0f), Ui.dp(this, 16.0f), Ui.dp(this, 14.0f));
        card3.addView(Ui.text(this, "问题反馈", 16.5f, true, Theme.label(this)));
        TextView text3 = Ui.text(this, "如在使用过程中遇到问题或有改进建议，可通过以下方式反馈：\n• 应用内：「设置 → 用户反馈」可填写反馈内容，并附带错误日志与图片\n• 反馈邮箱：3193995466@qq.com", 13.5f, false, Theme.label2(this));
        text3.setLineSpacing(Ui.dp(this, 2.0f), 1.25f);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.topMargin = Ui.dp(this, 10.0f);
        card3.addView(text3, layoutParams4);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams5.topMargin = Ui.dp(this, 14.0f);
        linearLayout2.addView(card3, layoutParams5);
        TextView tintButton = Ui.tintButton(this, "查看用户协议与隐私政策");
        tintButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AgreementActivity.showReader(AboutActivity.this);
            }
        });
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams6.topMargin = Ui.dp(this, 6.0f);
        linearLayout2.addView(tintButton, layoutParams6);
        TextView primaryButton = Ui.primaryButton(this, "捐献二创作者");
        primaryButton.setGravity(17);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, Ui.dp(this, 46.0f));
        layoutParams7.topMargin = Ui.dp(this, 12.0f);
        primaryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                TransitionHelper.open(AboutActivity.this, view, new Intent(AboutActivity.this, (Class<?>) DonateActivity.class));
            }
        });
        linearLayout2.addView(primaryButton, layoutParams7);
        scrollView.addView(linearLayout2);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
        linearLayout2.setAlpha(0.0f);
        linearLayout2.setTranslationY(Ui.dp(this, 14.0f));
        linearLayout2.animate().alpha(1.0f).translationY(0.0f).setDuration(280L).start();
    }

    private View authorRow(int i, String str, String str2, String str3) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(0, Ui.dp(this, 12.0f), 0, Ui.dp(this, 4.0f));
        ImageView imageView = new ImageView(this);
        imageView.setImageResource(i);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Ui.roundedImage(imageView, Ui.dp(this, 28.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 56.0f), Ui.dp(this, 56.0f));
        layoutParams.rightMargin = Ui.dp(this, 16.0f);
        linearLayout.addView(imageView, layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.addView(Ui.text(this, str, 16.0f, true, Theme.label(this)));
        TextView text = Ui.text(this, str2, 13.5f, false, Theme.label2(this));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.topMargin = Ui.dp(this, 2.0f);
        linearLayout2.addView(text, layoutParams2);
        TextView text2 = Ui.text(this, str3, 13.0f, false, Theme.label3(this));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams3.topMargin = Ui.dp(this, 2.0f);
        linearLayout2.addView(text2, layoutParams3);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return linearLayout;
    }

    private View card(String str, String str2) {
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 14.0f), Ui.dp(this, 16.0f), Ui.dp(this, 14.0f));
        card.addView(Ui.text(this, str, 16.5f, true, Theme.label(this)));
        TextView text = Ui.text(this, str2, 13.5f, false, Theme.label2(this));
        text.setLineSpacing(Ui.dp(this, 2.0f), 1.3f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 10.0f);
        card.addView(text, layoutParams);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 12.0f);
        card.setLayoutParams(layoutParams2);
        return card;
    }
}
