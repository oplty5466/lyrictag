package com.xjcheng.musictageditor.glass;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.ErrorLog;
import com.xjcheng.musictageditor.glass.data.TagHistory;
import com.xjcheng.musictageditor.glass.ui.Toggle;
import com.xjcheng.musictageditor.glass.ui.Ui;

public class SettingsActivity extends BaseActivity {
    private static final int MATCH = -1;
    private static final int WRAP = -2;
    private TextView durValue;
    private TextView encValue;
    private TextView errorValue;
    private TextView hiddenValue;
    private TextView languageValue;
    private Toggle itToggle;
    private Toggle kgToggle;
    private View lastRowView;
    private Toggle neToggle;
    private Toggle qqToggle;
    private TextView themeValue;
    private TextView updateValue;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        buildUi();
        refresh();
    }

    private void buildUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, "设置", "返回", null, null, null), new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 24.0f));
        linearLayout2.addView(Ui.section(this, "外观"));
        LinearLayout card = Ui.card(this);
        TextView text = Ui.text(this, "", 15.0f, false, Theme.label2(this));
        this.themeValue = text;
        card.addView(navRow("主题", text, new Runnable() {
            @Override
            public void run() {
                SettingsActivity.this.chooseTheme();
            }
        }));
        card.addView(Ui.divider(this, 16));
        TextView language = Ui.text(this, "", 15.0f, false, Theme.label2(this));
        this.languageValue = language;
        card.addView(navRow("语言", language, new Runnable() {
            @Override
            public void run() {
                SettingsActivity.this.chooseLanguage();
            }
        }));
        linearLayout2.addView(card, new LinearLayout.LayoutParams(-1, -2));
        linearLayout2.addView(Ui.section(this, "在线搜索源（歌词 / 专辑封面 / 歌名信息）"));
        LinearLayout card2 = Ui.card(this);
        Toggle toggle = new Toggle(this);
        this.neToggle = toggle;
        card2.addView(toggleRow("网易云音乐", toggle, new Toggle.Listener() {
            @Override
            public void onChanged(boolean z) {
                if (!z && !SettingsActivity.otherEnabled(SettingsActivity.this, 0)) {
                    SettingsActivity.this.neToggle.setChecked(true);
                    Ui.toast(SettingsActivity.this, "至少保留一个搜索源");
                } else {
                    Prefs.setNeteaseEnabled(SettingsActivity.this, z);
                }
            }
        }));
        card2.addView(Ui.divider(this, 16));
        Toggle toggle2 = new Toggle(this);
        this.itToggle = toggle2;
        card2.addView(toggleRow("iTunes", toggle2, new Toggle.Listener() {
            @Override
            public void onChanged(boolean z) {
                if (!z && !SettingsActivity.otherEnabled(SettingsActivity.this, 1)) {
                    SettingsActivity.this.itToggle.setChecked(true);
                    Ui.toast(SettingsActivity.this, "至少保留一个搜索源");
                } else {
                    Prefs.setItunesEnabled(SettingsActivity.this, z);
                }
            }
        }));
        card2.addView(Ui.divider(this, 16));
        Toggle toggle3 = new Toggle(this);
        this.qqToggle = toggle3;
        card2.addView(toggleRow("QQ 音乐", toggle3, new Toggle.Listener() {
            @Override
            public void onChanged(boolean z) {
                if (!z && !SettingsActivity.otherEnabled(SettingsActivity.this, 2)) {
                    SettingsActivity.this.qqToggle.setChecked(true);
                    Ui.toast(SettingsActivity.this, "至少保留一个搜索源");
                } else {
                    Prefs.setQqEnabled(SettingsActivity.this, z);
                }
            }
        }));
        card2.addView(Ui.divider(this, 16));
        Toggle toggle4 = new Toggle(this);
        this.kgToggle = toggle4;
        card2.addView(toggleRow("酷狗音乐", toggle4, new Toggle.Listener() {
            @Override
            public void onChanged(boolean z) {
                if (!z && !SettingsActivity.otherEnabled(SettingsActivity.this, 3)) {
                    SettingsActivity.this.kgToggle.setChecked(true);
                    Ui.toast(SettingsActivity.this, "至少保留一个搜索源");
                } else {
                    Prefs.setKugouEnabled(SettingsActivity.this, z);
                }
            }
        }));
        linearLayout2.addView(card2, new LinearLayout.LayoutParams(-1, -2));
        TextView text2 = Ui.text(this, "标签检索 / 封面搜索：网易云音乐、QQ 音乐、酷狗音乐、iTunes\n歌词搜索：网易云音乐、QQ 音乐、酷狗音乐", 12.5f, false, Theme.label3(this));
        text2.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.leftMargin = Ui.dp(this, 4.0f);
        layoutParams.rightMargin = Ui.dp(this, 4.0f);
        layoutParams.topMargin = Ui.dp(this, 8.0f);
        linearLayout2.addView(text2, layoutParams);
        linearLayout2.addView(Ui.section(this, "扫描"));
        LinearLayout card3 = Ui.card(this);
        TextView text3 = Ui.text(this, "", 15.0f, false, Theme.label2(this));
        this.durValue = text3;
        card3.addView(navRow("最短时长过滤", text3, new Runnable() {
            @Override
            public void run() {
                SettingsActivity.this.chooseDuration();
            }
        }));
        card3.addView(Ui.divider(this, 16));
        TextView text4 = Ui.text(this, "", 15.0f, false, Theme.label2(this));
        this.hiddenValue = text4;
        card3.addView(navRow("已隐藏的歌曲", text4, new Runnable() {
            @Override
            public void run() {
                SettingsActivity.this.restoreHiddenSongs();
            }
        }));
        linearLayout2.addView(card3, new LinearLayout.LayoutParams(-1, -2));
        TextView text5 = Ui.text(this, "短于该时长、或位于铃声 / 提示音 / 录音等目录的音频，会被当作非音乐音频过滤掉。", 12.5f, false, Theme.label3(this));
        text5.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.leftMargin = Ui.dp(this, 4.0f);
        layoutParams2.rightMargin = Ui.dp(this, 4.0f);
        layoutParams2.topMargin = Ui.dp(this, 8.0f);
        linearLayout2.addView(text5, layoutParams2);
        linearLayout2.addView(Ui.section(this, "Lrc 文件"));
        LinearLayout card4 = Ui.card(this);
        TextView text6 = Ui.text(this, "", 15.0f, false, Theme.label2(this));
        this.encValue = text6;
        card4.addView(navRow("另存 .lrc 时的编码", text6, new Runnable() {
            @Override
            public void run() {
                SettingsActivity.this.chooseEncoding();
            }
        }));
        linearLayout2.addView(card4, new LinearLayout.LayoutParams(-1, -2));
        linearLayout2.addView(Ui.section(this, "其他"));
        LinearLayout card5 = Ui.card(this);
        card5.addView(linkRow("音乐下载", null, new Runnable() {
            @Override
            public void run() {
                TransitionHelper.open(SettingsActivity.this, SettingsActivity.this.lastRowView, new Intent(SettingsActivity.this, (Class<?>) DownloadActivity.class));
            }
        }));
        card5.addView(Ui.divider(this, 16));
        TextView text7 = Ui.text(this, "v" + UpdateCenter.currentVersionName(this), 14.5f, false, Theme.label2(this));
        this.updateValue = text7;
        card5.addView(linkRow("检查更新", text7, new Runnable() {
            @Override
            public void run() {
                UpdateCenter.check(SettingsActivity.this, true);
            }
        }));
        card5.addView(Ui.divider(this, 16));
        card5.addView(linkRow("关于软件", null, new Runnable() {
            @Override
            public void run() {
                TransitionHelper.open(SettingsActivity.this, SettingsActivity.this.lastRowView, new Intent(SettingsActivity.this, (Class<?>) AboutActivity.class));
            }
        }));
        card5.addView(Ui.divider(this, 16));
        card5.addView(linkRow("用户协议与隐私政策", null, new Runnable() {
            @Override
            public void run() {
                AgreementActivity.showReader(SettingsActivity.this);
            }
        }));
        card5.addView(Ui.divider(this, 16));
        card5.addView(linkRow("捐献二创作者", null, new Runnable() {
            @Override
            public void run() {
                TransitionHelper.open(SettingsActivity.this, SettingsActivity.this.lastRowView, new Intent(SettingsActivity.this, (Class<?>) DonateActivity.class));
            }
        }));
        card5.addView(Ui.divider(this, 16));
        TextView text8 = Ui.text(this, "", 15.0f, false, Theme.label2(this));
        this.errorValue = text8;
        card5.addView(linkRow("错误日志与反馈", text8, new Runnable() {
            @Override
            public void run() {
                TransitionHelper.open(SettingsActivity.this, SettingsActivity.this.lastRowView, new Intent(SettingsActivity.this, (Class<?>) ErrorLogActivity.class));
            }
        }));
        card5.addView(Ui.divider(this, 16));
        card5.addView(linkRow("清除标签历史", null, new Runnable() {
            @Override
            public void run() {
                Ui.dangerDialog(SettingsActivity.this, "清除标签历史", "会清空本机记录的所有标签修改历史（只影响历史记录，不影响歌曲文件）。", "清除", new Runnable() {
                    @Override
                    public void run() {
                        TagHistory.clear(SettingsActivity.this);
                        Ui.toast(SettingsActivity.this, "已清除标签历史");
                    }
                }, "取消").show();
            }
        }));
        linearLayout2.addView(card5, new LinearLayout.LayoutParams(-1, -2));
        TextView text9 = Ui.text(this, HotHooks.appName(this, "歌词标签") + "  v" + UpdateCenter.currentVersionName(this), 12.5f, false, Theme.label3(this));
        text9.setGravity(17);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = Ui.dp(this, 24.0f);
        linearLayout2.addView(text9, layoutParams3);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
    }

    private View navRow(String str, TextView textView, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 14.0f), Ui.dp(this, 12.0f), Ui.dp(this, 14.0f));
        linearLayout.addView(Ui.text(this, str, 15.5f, false, Theme.label(this)), new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (textView != null) {
            linearLayout.addView(textView);
            ImageViewChevron(linearLayout);
        }
        linearLayout.setClickable(true);
        Ui.touchPress(linearLayout);
        linearLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                SettingsActivity.this.lastRowView = view;
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
            }
        });
        return linearLayout;
    }

    private void ImageViewChevron(LinearLayout linearLayout) {
        View icon = Ui.icon(this, R.drawable.ic_chevron_right, Theme.label3(this), 16);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 16.0f), Ui.dp(this, 16.0f));
        layoutParams.leftMargin = Ui.dp(this, 4.0f);
        linearLayout.addView(icon, layoutParams);
    }

    private View linkRow(String str, TextView textView, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 14.0f), Ui.dp(this, 12.0f), Ui.dp(this, 14.0f));
        linearLayout.addView(Ui.text(this, str, 15.5f, false, Theme.label(this)), new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (textView != null) {
            linearLayout.addView(textView);
        }
        ImageViewChevron(linearLayout);
        linearLayout.setClickable(true);
        Ui.touchPress(linearLayout);
        linearLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                SettingsActivity.this.lastRowView = view;
                Runnable runnable2 = runnable;
                if (runnable2 != null) {
                    runnable2.run();
                }
            }
        });
        return linearLayout;
    }
    public static boolean otherEnabled(SettingsActivity settingsActivity, int i) {
        if (i != 0 && Prefs.neteaseEnabled(settingsActivity)) {
            return true;
        }
        if (i != 1 && Prefs.itunesEnabled(settingsActivity)) {
            return true;
        }
        if (i == 2 || !Prefs.qqEnabled(settingsActivity)) {
            return i != 3 && Prefs.kugouEnabled(settingsActivity);
        }
        return true;
    }

    private View toggleRow(String str, Toggle toggle, Toggle.Listener listener) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f), Ui.dp(this, 12.0f));
        linearLayout.addView(Ui.text(this, str, 15.5f, false, Theme.label(this)), new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(toggle);
        toggle.setListener(listener);
        return linearLayout;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    public void refresh() {
        String str;
        String str2;
        int themeMode = Prefs.themeMode(this);
        this.themeValue.setText(themeMode == 1 ? "浅色" : themeMode == 2 ? "深色" : "跟随系统");
        if (this.languageValue != null) {
            int languageMode = Prefs.languageMode(this);
            this.languageValue.setText(languageMode == 0 ? "跟随系统" : Loc.labelForMode(languageMode));
        }
        int minDurationSec = Prefs.minDurationSec(this);
        TextView textView = this.durValue;
        if (minDurationSec <= 0) {
            str = "不过滤";
        } else {
            str = minDurationSec + " 秒";
        }
        textView.setText(str);
        this.encValue.setText(Prefs.lrcEncoding(this));
        Toggle toggle = this.neToggle;
        if (toggle != null) {
            toggle.setChecked(Prefs.neteaseEnabled(this));
        }
        Toggle toggle2 = this.itToggle;
        if (toggle2 != null) {
            toggle2.setChecked(Prefs.itunesEnabled(this));
        }
        if (this.qqToggle != null) {
            this.qqToggle.setChecked(Prefs.qqEnabled(this));
        }
        if (this.kgToggle != null) {
            this.kgToggle.setChecked(Prefs.kugouEnabled(this));
        }
        int count = ErrorLog.count(this);
        TextView textView2 = this.errorValue;
        if (count == 0) {
            str2 = "暂无";
        } else {
            str2 = count + " 条";
        }
        textView2.setText(str2);
        if (this.hiddenValue != null) {
            int size = Prefs.hiddenSongs(this).size();
            this.hiddenValue.setText(size != 0 ? size + " 首" : "暂无");
        }
        if (this.updateValue != null) {
            int appliedVersion = HotHooks.appliedVersion(this);
            String appliedName = HotHooks.appliedName(this);
            String str3 = "v" + UpdateCenter.currentVersionName(this);
            if (appliedVersion > 0) {
                str3 = str3 + " · " + normalizeHotfixTag(appliedName, appliedVersion);
            }
            this.updateValue.setText(str3);
        }
    }
    public void restoreHiddenSongs() {
        final int size = Prefs.hiddenSongs(this).size();
        if (size == 0) {
            Ui.toast(this, "暂无已隐藏的歌曲");
        } else {
            Ui.dialog(this, "恢复已隐藏的歌曲", "将恢复显示之前隐藏的 " + size + " 首歌曲，文件本身一直保留在本机。", "恢复显示", new Runnable() {
                @Override
                public void run() {
                    Prefs.clearHiddenSongs(SettingsActivity.this);
                    SettingsActivity.this.refresh();
                    Ui.toast(SettingsActivity.this, "已恢复 " + size + " 首歌曲，返回首页后自动刷新");
                }
            }, "取消").show();
        }
    }

    private static String normalizeHotfixTag(String name, int version) {
        String tag = name == null ? "" : name.trim();
        if (tag.length() == 0) {
            return "R" + version;
        }
        if (tag.startsWith("r") || tag.startsWith("R")) {
            tag = tag.substring(1);
        } else {
            int index = tag.toUpperCase(java.util.Locale.ROOT).lastIndexOf('R');
            if (index >= 0 && index == tag.length() - 2 && Character.isDigit(tag.charAt(index + 1))) {
                tag = tag.substring(index + 1);
            } else {
                return tag;
            }
        }
        return "R" + tag;
    }

    public void chooseLanguage() {
        final int[] iArr = {0, 1, 2, 3, 4};
        String[] strArr = {"跟随系统", "简体中文", "繁體中文", "English", "日本語"};
        Runnable[] runnableArr = new Runnable[5];
        for (int i = 0; i < 5; i++) {
            final int i2 = iArr[i];
            runnableArr[i] = new Runnable() {
                @Override
                public void run() {
                    Prefs.setLanguageMode(SettingsActivity.this, i2);
                    Loc.init(SettingsActivity.this);
                    SettingsActivity.this.recreate();
                }
            };
        }
        Ui.actionSheet(this, "语言", strArr, runnableArr).show();
    }

    public void chooseTheme() {
        int[] iArr = {0, 1, 2};
        String[] strArr = {"跟随系统", "浅色", "深色"};
        Runnable[] runnableArr = new Runnable[3];
        for (int i = 0; i < 3; i++) {
            final int i2 = iArr[i];
            runnableArr[i] = new Runnable() {
                @Override
                public void run() {
                    Prefs.setThemeMode(SettingsActivity.this, i2);
                    SettingsActivity.this.recreate();
                }
            };
        }
        Ui.actionSheet(this, "主题", strArr, runnableArr).show();
    }

    public void chooseDuration() {
        int[] iArr = {0, 15, 30, 60};
        String[] strArr = {"不过滤", "15 秒", "30 秒", "60 秒"};
        Runnable[] runnableArr = new Runnable[4];
        for (int i = 0; i < 4; i++) {
            final int i2 = iArr[i];
            runnableArr[i] = new Runnable() {
                @Override
                public void run() {
                    Prefs.setMinDurationSec(SettingsActivity.this, i2);
                    SettingsActivity.this.refresh();
                }
            };
        }
        Ui.actionSheet(this, "短于多少秒的音频不算音乐", strArr, runnableArr).show();
    }

    public void chooseEncoding() {
        String[] strArr = {"UTF-8", "UTF-16", "GBK"};
        Runnable[] runnableArr = new Runnable[3];
        for (int i = 0; i < 3; i++) {
            final String str = strArr[i];
            runnableArr[i] = new Runnable() {
                @Override
                public void run() {
                    Prefs.setLrcEncoding(SettingsActivity.this, str);
                    SettingsActivity.this.refresh();
                }
            };
        }
        Ui.actionSheet(this, "另存 .lrc 时的文本编码", strArr, runnableArr).show();
    }
}
