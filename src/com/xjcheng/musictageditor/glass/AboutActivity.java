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
    private static final String TXT_CHANGES = "v6.2.15Beta · 30：\n• 新增离线模式：启动只检查网络，有网拉取公告，无网提示离线模式，本地标签编辑继续可用；在线功能点击提示无网络；\n• 取消卡密与环境强校验，不再限制 VPN、代理或抓包环境；\n• 音乐下载、第三方登录注册与音源 API 改为服务端下发的 15 分钟临时链接，安装包内不明文保存服务端域名；\n• 用户反馈重写：支持自由填写内容、选填联系方式、附带错误日志与最多 5 张图片（每张不超过 3MB）；\n• 热更新改为后台静默下载，下次启动或退到后台时自动生效；\n• 项目构建与发布改为从源码执行，并由 AI 辅助构建完成。\n\nv6.2.15Beta · 29：\n• 整理源代码结构，清理反编译生成的冗余注释与未使用导入；\n• 还原简洁经典界面，移除磨砂玻璃、玻璃材质与椒盐音乐风格布局；\n• 保留音乐下载、24bit 登录、更新推送、歌曲删除与卡密校验等功能。\n\nv1.0：实现本地音乐扫描、MP3 标签编辑、歌曲 / 歌词 / 封面在线检索等基础功能。\n\nv2.0：按现代简洁风格重做整套界面，支持浅色 / 深色双主题、分组卡片与局部磨砂玻璃；优化扫描过滤规则。\n\nv3.0：补齐歌曲、专辑、艺术家、文件夹四类视图；新增多字段编辑、歌词工具、简繁转换、标签历史与批量处理功能。\n\nv4.0：支持 MP3（ID3v2.2 / 2.3 / 2.4）、FLAC、M4A / MP4 三种主流格式的读写；支持识别加密音频文件；优化写入性能与只读文件处理；新增错误日志与邮件反馈。\n\nv5.0：\n• 应用更名为「歌词标签」；\n• 新增首次启动用户协议与隐私政策确认；\n• 新增「音乐下载」：支持网易云音乐与 QQ 音乐双音源搜索、无损音质选择与下载；\n• 优化文件打开校验：不可读取、只读或暂不支持格式的文件将给出明确提示，不再进入编辑页面；\n• 优化媒体库扫描：增加文件系统兜底扫描，修复编辑标签后歌曲短暂无法显示的问题；\n• 全面优化界面动效：新增列表增删过渡、统计信息与筛选栏高度过渡、按钮按压反馈，放大过小字号；\n• 新增「捐献二创作者」页面；\n• 错误日志支持一键提交至反馈服务，便于问题排查与版本迭代。\n\nv6.0：\n• 恢复原始签名，全新底部导航与页面过渡：点击按钮放大铺满并渐隐切换至下一页；\n• 首页重新排版：大标题与状态副标题、圆形快捷按钮、胶囊搜索框与分段标签，歌曲列表卡片化；\n• 适配刘海屏 / 灵动岛安全区，下拉刷新弹性跟手；\n• 扫描引擎重构，扫描速度大幅提升；\n• 音乐下载页重做：网易云 / QQ 双列结果、试听、先选歌后选音质；\n• 修复微信 / 邮箱客户端检测失败问题，跳转第三方应用前增加确认提示；\n• 新增公告 / 卡密多功能弹窗与运行环境安全检测（无网络、root、抓包环境不可运行）。\n\nv6.1：\n• 新增更新推送：启动自动检查新版本，支持应用内下载、校验并覆盖安装；\n• 设置页新增「检查更新」，可随时手动检查最新版本；\n• 支持重要更新强制提醒与安装权限引导。\n\nv6.2.10：\n• 登录与注册页面仅保留账号操作，移除回首页入口；登录成功后自动关闭页面并返回应用，提示登录成功，右上角显示当前用户名。\n\nv6.2.9：\n• 修复登录页面顶部状态栏遮挡问题。\n\nv6.2.8：\n• 音乐下载页右上角改为「登录」入口，支持在 24bit 登录与注册；登录后自动隐藏登录入口，并同步登录状态以获取更多下载额度。\n\nv6.2.7：\n• 优化原作者赞赏体验，支持保存原作者微信赞赏码后在微信扫一扫中扫码赞赏。\n• 本软件基于原作者 vincentlwc 的「音乐标签」重构。\n\nv6.2.6：\n• 确认歌词后自动匹配改为优先用标题搜索；标题为空时再按文件名搜索，匹配成功后自动更新封面和基础信息。\n\nv6.2.5：\n• 修复热更新 r3 重复下载、反复提示重启的循环问题，补丁版本号已修正为 3；\n• 已下载并通过校验的热更新不再重复下载；重启后仍无法生效时会自动停止循环提示；\n• 优化热更新重启校验，升级生效后清除重启重试标记。\n\nv6.2.4：\n• 新增运行中实时安全防护：应用使用期间持续检测网络、root、代理 / VPN / 抓包环境，一旦断网或开启抓包立即停止使用并拦截页面，恢复后需重新通过校验；\n• 卡密授权在应用运行期间定时向服务器复核，授权失效或无法连接验证服务器时自动拦截并重新验证；\n• 无法连接验证服务器时改为拦截重试，避免跳过公告与卡密校验；\n• 首页刷新改为缓存秒显 + 后台快速扫描，约 1 秒内完成刷新，完成后提示新增、减少、更新了多少首；\n• 下载页新增 24bit 网站每日下载额度提示，额度由网站限制，注册登录可获取更多下载次数；\n• 修复连续点击不同歌曲进入编辑页时，短暂闪现上一首歌曲封面与信息的问题；\n• 调慢页面蒙版扩散过渡与进出场动画，过渡更明显自然。\n\nv6.2.3：\n• 首页每日一言改为每次进入应用都自动刷新，先显示上次缓存避免空白；\n• 歌词 / 封面搜索每次先显示 10 条，列表滑到底继续上滑出现「松开刷新更多」，松手加载下一批；\n• 歌词 / 封面搜索结果按歌名、歌手匹配度从高到低排序，准确率越高越靠前；\n• 确认歌词后按歌名与歌手在线匹配封面与歌曲信息，匹配成功自动换上封面并更新名称，匹配不到则保留原信息和封面；\n• 首页新增歌曲列表本地缓存：再次打开应用先秒显上次列表，再在后台自动扫描更新；\n• 首页歌曲卡片与顶部圆形按钮新增按下下沉缩小、松手回弹的按压反馈；\n• 修复每日一言出处偶尔显示 null 的问题。\n\nv6.2.0：\n• 新增代码热更新：启动自动检查并下载补丁，校验完成后提示重启生效，无需重装即可修复与调整文案配置；\n• 全新页面过渡：从点击按钮中心向外扩散展开目标页面模板，再次进入时直接复用缓存模板，未访问过的页面使用当前主题纯色底平滑过渡，支持浅色 / 深色模式；\n• 首页顶部改为「每日一言」：每日自动拉取公益接口内容并本地缓存，支持热更新覆盖文案与接口地址；\n• 修复下载页与网页版页面顶部文字、按钮被系统状态栏遮挡的问题；\n• 新增歌曲删除：长按歌曲或点击「批量修改」进入选择模式，底部新增红色「删除」按钮，可选择彻底删除文件或仅隐藏（可在设置中恢复显示）；\n• 音乐下载搜索改为云端代理并缓存，增加模糊词兜底与封面代理，恢复歌曲封面显示，修复误报人机验证的问题；\n• 试听优先使用网易云音乐公开音源，获取失败自动回退网站音源；\n• 全站按钮按压加入先压扁再缩小、松手放大回弹的弹性反馈；\n• 导航栏标题严格居中。\n\nv6.1.1：\n• 公告与卡密弹窗默认关闭，需在服务端后台开启并配置后才会下发；\n• 购买卡密按钮默认隐藏，后台填写购买链接后显示，点击直接跳转默认浏览器打开。";
    private static final String TXT_DECL = "1. 本软件为开源学习项目，仅用于学习、研究与技术交流，不提供任何形式的商业服务或保证。\n2. 用户应自行承担使用本软件的全部风险与责任；因使用本软件产生的任何直接或间接损失，开发者不承担责任。\n3. 「音乐标签」的名称与相关权利归原作者 vincentlwc 所有；本软件与原作者无任何官方关联。\n4. 本软件不会收集用户的个人隐私信息；反馈内容、主动附带的错误日志与图片仅用于排查问题与支撑软件更新迭代。\n5. 本软件支持离线模式：无网络时本地标签编辑仍可使用，在线功能需联网；不限制 VPN、代理或抓包环境，也不强制验证卡密。";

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
        TextView text = Ui.text(this, "版本 v6.2.15Beta · 开源学习项目", 13.5f, false, Theme.accent(this));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 4.0f);
        card.addView(text, layoutParams);
        TextView text2 = Ui.text(this, "应用包名：com.xjcheng.musictageditor.glass\n更新日期：2026-12-28", 13.0f, false, Theme.label2(this));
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
        TextView text3 = Ui.text(this, "如在使用过程中遇到问题或有改进建议，可通过以下方式反馈：\n• 应用内：「设置 → 用户反馈」可填写反馈、附带错误日志与图片\n• 反馈邮箱：3193995466@qq.com", 13.5f, false, Theme.label2(this));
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
