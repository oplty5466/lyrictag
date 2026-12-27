package com.xjcheng.musictageditor.glass;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.ErrorLog;
import com.xjcheng.musictageditor.glass.data.Id3;
import com.xjcheng.musictageditor.glass.data.Song;
import com.xjcheng.musictageditor.glass.data.TagHistory;
import com.xjcheng.musictageditor.glass.data.TagIO;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FileNameActivity extends BaseActivity {
    private static final int MATCH = -1;
    private static final String[] PRESETS = {"@2 - @1", "@1 - @2", "@5. @1", "@5. @2 - @1", "@4@5. @1", "@4@5. @2 - @1"};
    private static final String[] TOKEN_NAMES = {"", "标题", "艺术家", "专辑", "碟号", "音轨号", "年份", "注释", "专辑艺术家"};
    private static final int WRAP = -2;
    private TextView applyBtn;
    private TextView extraChip;
    private TextView modeRenameChip;
    private TextView modeTagChip;
    private TextView previewView;
    private EditText templateBox;
    private final List<Song> songs = new ArrayList();
    private int mode = 0;
    private boolean renameExtra = true;
    private boolean previewDone = false;
    private boolean running = false;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ArrayList arrayList = (ArrayList) getIntent().getSerializableExtra("songs");
        if (arrayList != null) {
            this.songs.addAll(arrayList);
        }
        buildUi();
    }

    private void buildUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        boolean z = false;
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        int i = -1;
        int i2 = -2;
        linearLayout.addView(Ui.navBar(this, "文件名相关处理", "音乐", new Runnable() {
            @Override
            public void run() {
                FileNameActivity.this.finish();
            }
        }, null, null), new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 110.0f));
        float f = 13.0f;
        TextView text = Ui.text(this, "对选中的 " + this.songs.size() + " 首歌按模板处理。先点「预览」查看结果，再「应用」。", 13.0f, false, Theme.label2(this));
        text.setLineSpacing((float) Ui.dp(this, 2.0f), 1.2f);
        linearLayout2.addView(text);
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f));
        card.addView(Ui.text(this, "文件名 / 匹配模板", 13.0f, false, Theme.label2(this)));
        EditText fillEdit = Ui.fillEdit(this, "例如 @2 - @1");
        this.templateBox = fillEdit;
        fillEdit.setText("@2 - @1");
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        float f2 = 8.0f;
        layoutParams.topMargin = Ui.dp(this, 8.0f);
        card.addView(this.templateBox, layoutParams);
        this.templateBox.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i3, int i4, int i5) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i3, int i4, int i5) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                FileNameActivity.this.resetPreview();
            }
        });
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        int i3 = 0;
        while (true) {
            int i4 = 2;
            if (i3 < 2) {
                LinearLayout linearLayout4 = new LinearLayout(this);
                linearLayout4.setOrientation(z ? 1 : 0);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(i, i2);
                layoutParams2.topMargin = Ui.dp(this, f2);
                int i5 = 0;
                while (i5 < 3) {
                    final String str = PRESETS[(i3 * 3) + i5];
                    TextView chip = Ui.chip(this, str, z);
                    chip.setTextSize(i4, f);
                    FrameLayout frameLayout2 = frameLayout;
                    LinearLayout linearLayout5 = linearLayout;
                    chip.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 8.0f), Ui.dp(this, 6.0f), Ui.dp(this, 8.0f));
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            FileNameActivity.this.templateBox.setText(str);
                            FileNameActivity.this.templateBox.setSelection(FileNameActivity.this.templateBox.length());
                        }
                    });
                    LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    if (i5 > 0) {
                        layoutParams3.leftMargin = Ui.dp(this, 8.0f);
                    }
                    linearLayout4.addView(chip, layoutParams3);
                    i5++;
                    frameLayout = frameLayout2;
                    linearLayout = linearLayout5;
                    i4 = 2;
                    z = false;
                    f = 13.0f;
                }
                linearLayout3.addView(linearLayout4, layoutParams2);
                i3++;
                i = -1;
                i2 = -2;
                z = false;
                f = 13.0f;
                f2 = 8.0f;
            } else {
                FrameLayout frameLayout3 = frameLayout;
                LinearLayout linearLayout6 = linearLayout;
                card.addView(linearLayout3);
                TextView text2 = Ui.text(this, "参数定义：@1 标题\u3000@2 艺术家\u3000@3 专辑\u3000@4 碟号\n@5 音轨号\u3000@6 年份\u3000@7 注释\u3000@8 专辑艺术家\u3000@0 无用途", 12.0f, false, Theme.label3(this));
                text2.setLineSpacing(Ui.dp(this, 2.0f), 1.3f);
                LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-2, -2);
                layoutParams4.topMargin = Ui.dp(this, 12.0f);
                card.addView(text2, layoutParams4);
                LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams5.topMargin = Ui.dp(this, 12.0f);
                linearLayout2.addView(card, layoutParams5);
                LinearLayout card2 = Ui.card(this);
                card2.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f));
                LinearLayout linearLayout7 = new LinearLayout(this);
                linearLayout7.setOrientation(0);
                this.modeRenameChip = Ui.chip(this, "重命名文件", true);
                this.modeTagChip = Ui.chip(this, "从文件名匹配标签", false);
                this.modeRenameChip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        FileNameActivity.this.mode = 0;
                        FileNameActivity.this.styleMode();
                        FileNameActivity.this.resetPreview();
                    }
                });
                this.modeTagChip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        FileNameActivity.this.mode = 1;
                        FileNameActivity.this.styleMode();
                        FileNameActivity.this.resetPreview();
                    }
                });
                linearLayout7.addView(this.modeRenameChip, new LinearLayout.LayoutParams(0, -2, 1.0f));
                LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, -2, 1.2f);
                layoutParams6.leftMargin = Ui.dp(this, 8.0f);
                linearLayout7.addView(this.modeTagChip, layoutParams6);
                card2.addView(linearLayout7);
                TextView chip2 = Ui.chip(this, "重命名时同步改名同名 .lrc / 图片文件", true);
                this.extraChip = chip2;
                chip2.setTextSize(2, 13.0f);
                this.extraChip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        FileNameActivity.this.renameExtra = !FileNameActivity.this.renameExtra;
                        FileNameActivity fileNameActivity = FileNameActivity.this;
                        Ui.styleChip(fileNameActivity, fileNameActivity.extraChip, FileNameActivity.this.renameExtra);
                    }
                });
                LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-2, -2);
                layoutParams7.topMargin = Ui.dp(this, 12.0f);
                card2.addView(this.extraChip, layoutParams7);
                LinearLayout.LayoutParams layoutParams8 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams8.topMargin = Ui.dp(this, 12.0f);
                linearLayout2.addView(card2, layoutParams8);
                LinearLayout card3 = Ui.card(this);
                card3.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 14.0f), Ui.dp(this, 16.0f), Ui.dp(this, 14.0f));
                card3.addView(Ui.text(this, "预览（最多显示 60 条）", 13.0f, false, Theme.label2(this)));
                TextView text3 = Ui.text(this, "点下方「预览」查看处理结果。", 12.5f, false, Theme.label2(this));
                this.previewView = text3;
                text3.setLineSpacing(Ui.dp(this, 2.0f), 1.3f);
                LinearLayout.LayoutParams layoutParams9 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams9.topMargin = Ui.dp(this, 8.0f);
                card3.addView(this.previewView, layoutParams9);
                LinearLayout.LayoutParams layoutParams10 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams10.topMargin = Ui.dp(this, 12.0f);
                linearLayout2.addView(card3, layoutParams10);
                scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
                linearLayout6.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
                frameLayout3.addView(linearLayout6, new FrameLayout.LayoutParams(-1, -1));
                TextView primaryButton = Ui.primaryButton(this, "预览");
                this.applyBtn = primaryButton;
                primaryButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        if (FileNameActivity.this.running) {
                            return;
                        }
                        if (!FileNameActivity.this.previewDone) {
                            FileNameActivity.this.doPreview();
                        } else {
                            FileNameActivity.this.doApply();
                        }
                    }
                });
                FrameLayout.LayoutParams layoutParams11 = new FrameLayout.LayoutParams(-1, -2, 80);
                layoutParams11.leftMargin = Ui.dp(this, 16.0f);
                layoutParams11.rightMargin = Ui.dp(this, 16.0f);
                layoutParams11.bottomMargin = Ui.dp(this, 28.0f);
                frameLayout3.addView(this.applyBtn, layoutParams11);
                setContentView(frameLayout3);
                styleMode();
                return;
            }
        }
    }

    public void styleMode() {
        Ui.styleChip(this, this.modeRenameChip, this.mode == 0);
        Ui.styleChip(this, this.modeTagChip, this.mode == 1);
        this.extraChip.setVisibility(this.mode != 0 ? 8 : 0);
    }

    public void resetPreview() {
        this.previewDone = false;
        TextView textView = this.applyBtn;
        if (textView != null) {
            textView.setText("预览");
            this.applyBtn.setAlpha(1.0f);
        }
        TextView textView2 = this.previewView;
        if (textView2 != null) {
            textView2.setText("点下方「预览」查看处理结果。");
        }
    }

    public static String render(String str, String[] strArr) {
        int i;
        StringBuilder sb = new StringBuilder();
        int i2 = 0;
        while (i2 < str.length()) {
            char charAt = str.charAt(i2);
            if (charAt == '@' && (i = i2 + 1) < str.length() && Character.isDigit(str.charAt(i))) {
                int charAt2 = str.charAt(i) - '0';
                if (charAt2 >= 1 && charAt2 <= 8) {
                    String str2 = strArr[charAt2];
                    if (str2 == null) {
                        str2 = "";
                    }
                    sb.append(str2);
                }
                i2 = i;
            } else {
                sb.append(charAt);
            }
            i2++;
        }
        return sb.toString();
    }

    public static String[] parseName(String str, String str2) {
        int i;
        StringBuilder sb = new StringBuilder("^");
        ArrayList arrayList = new ArrayList();
        StringBuilder sb2 = new StringBuilder();
        int i2 = 0;
        while (i2 < str.length()) {
            char charAt = str.charAt(i2);
            if (charAt == '@' && (i = i2 + 1) < str.length() && Character.isDigit(str.charAt(i))) {
                if (sb2.length() > 0) {
                    sb.append(Pattern.quote(sb2.toString()));
                    sb2.setLength(0);
                }
                int charAt2 = str.charAt(i) - '0';
                int i3 = i2 + 3;
                sb.append((i3 < str.length() && str.charAt(i2 + 2) == '@' && Character.isDigit(str.charAt(i3))) ? "(.)" : "(.*?)");
                arrayList.add(Integer.valueOf(charAt2));
                i2 = i;
            } else {
                sb2.append(charAt);
            }
            i2++;
        }
        if (sb2.length() > 0) {
            sb.append(Pattern.quote(sb2.toString()));
        }
        sb.append("$");
        try {
            Matcher matcher = Pattern.compile(sb.toString()).matcher(str2.trim());
            if (!matcher.matches()) {
                return null;
            }
            String[] emptyVals = emptyVals();
            for (int i4 = 0; i4 < arrayList.size(); i4++) {
                int intValue = ((Integer) arrayList.get(i4)).intValue();
                if (intValue >= 1 && intValue <= 8) {
                    emptyVals[intValue] = matcher.group(i4 + 1).trim();
                }
            }
            return emptyVals;
        } catch (Throwable unused) {
            return null;
        }
    }

    private static String[] emptyVals() {
        return new String[]{"", "", "", "", "", "", "", "", ""};
    }

    public static String baseNameOf(File file) {
        String name = file.getName();
        int lastIndexOf = name.lastIndexOf(46);
        return lastIndexOf > 0 ? name.substring(0, lastIndexOf) : name;
    }

    public static String extOf(File file) {
        String name = file.getName();
        int lastIndexOf = name.lastIndexOf(46);
        return lastIndexOf > 0 ? name.substring(lastIndexOf) : "";
    }

    public static String sanitize(String str) {
        if (str == null) {
            str = "";
        }
        String trim = str.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1F]", "_").replaceAll("\\s+", " ").trim();
        while (trim.endsWith(".")) {
            trim = trim.substring(0, trim.length() - 1).trim();
        }
        if (trim.isEmpty()) {
            trim = "未命名";
        }
        return trim.length() > 120 ? trim.substring(0, 120).trim() : trim;
    }

    public String[] valuesOf(Song song) {
        String[] emptyVals = emptyVals();
        try {
            Id3.Tag read = TagIO.read(song.path);
            emptyVals[1] = read.title;
            emptyVals[2] = read.artist;
            emptyVals[3] = read.album;
            emptyVals[4] = read.disc;
            emptyVals[5] = read.track;
            emptyVals[6] = read.year;
            emptyVals[7] = read.comment;
            emptyVals[8] = read.albumArtist;
        } catch (Throwable unused) {
        }
        if (emptyVals[1].isEmpty()) {
            emptyVals[1] = song.title == null ? "" : song.title;
        }
        if (emptyVals[2].isEmpty()) {
            emptyVals[2] = song.artist == null ? "" : song.artist;
        }
        if (emptyVals[3].isEmpty()) {
            emptyVals[3] = song.album != null ? song.album : "";
        }
        return emptyVals;
    }

    public void doPreview() {
        final String obj = this.templateBox.getText().toString();
        if (obj.trim().isEmpty()) {
            Ui.toast(this, "请先填写模板");
            return;
        }
        this.running = true;
        this.applyBtn.setText("正在生成预览");
        this.applyBtn.setAlpha(0.6f);
        new Thread(new Runnable() {
            @Override
            public void run() {
                StringBuilder sb = new StringBuilder();
                int[] iArr = new int[2];
                int i = 0;
                for (Song song : FileNameActivity.this.songs) {
                    File file = new File(song.path);
                    String baseNameOf = FileNameActivity.baseNameOf(file);
                    if (FileNameActivity.this.mode == 0) {
                        String sanitize = FileNameActivity.sanitize(FileNameActivity.render(obj, FileNameActivity.this.valuesOf(song)));
                        boolean equals = sanitize.equals(baseNameOf);
                        if (equals) {
                            iArr[1] = iArr[1] + 1;
                        } else {
                            iArr[0] = iArr[0] + 1;
                        }
                        if (i < 60) {
                            if (i > 0) {
                                sb.append('\n');
                            }
                            sb.append(baseNameOf);
                            sb.append("  →  ");
                            sb.append(sanitize);
                            sb.append(FileNameActivity.extOf(file));
                            if (equals) {
                                sb.append("（不变）");
                            }
                            i++;
                        }
                    } else {
                        String[] parseName = FileNameActivity.parseName(obj, baseNameOf);
                        if (parseName != null) {
                            StringBuilder sb2 = new StringBuilder();
                            for (int i2 = 1; i2 <= 8; i2++) {
                                String str = parseName[i2];
                                if (str != null && !str.isEmpty()) {
                                    if (sb2.length() > 0) {
                                        sb2.append("；");
                                    }
                                    sb2.append(FileNameActivity.TOKEN_NAMES[i2]);
                                    sb2.append("=");
                                    sb2.append(parseName[i2]);
                                }
                            }
                            if (sb2.length() != 0) {
                                iArr[0] = iArr[0] + 1;
                                if (i < 60) {
                                    if (i > 0) {
                                        sb.append('\n');
                                    }
                                    sb.append(baseNameOf);
                                    sb.append("  →  ");
                                    sb.append(sb2.toString());
                                    i++;
                                }
                            } else if (i < 60) {
                                if (i > 0) {
                                    sb.append('\n');
                                }
                                sb.append(baseNameOf);
                                sb.append("  →  模板里没有可用的 @ 字段");
                                i++;
                            }
                        } else if (i < 60) {
                            if (i > 0) {
                                sb.append('\n');
                            }
                            sb.append(baseNameOf);
                            sb.append("  →  无法匹配模板");
                            i++;
                        }
                    }
                }
                if (FileNameActivity.this.songs.size() > i) {
                    sb.append("\n还有 ");
                    sb.append(FileNameActivity.this.songs.size() - i);
                    sb.append(" 首未显示");
                }
                if (FileNameActivity.this.songs.isEmpty()) {
                    sb.append("没有选中的歌曲");
                }
                final int i3 = iArr[0];
                final int i4 = iArr[1];
                final String sb3 = sb.toString();
                FileNameActivity.this.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        String str2;
                        FileNameActivity.this.running = false;
                        FileNameActivity.this.previewView.setText(sb3);
                        FileNameActivity.this.previewDone = true;
                        if (FileNameActivity.this.mode == 0) {
                            TextView textView = FileNameActivity.this.applyBtn;
                            StringBuilder sb4 = new StringBuilder("应用重命名（");
                            sb4.append(i3);
                            sb4.append(" 首");
                            if (i4 > 0) {
                                str2 = "，不变 " + i4 + " 首";
                            } else {
                                str2 = "";
                            }
                            sb4.append(str2);
                            sb4.append("）");
                            textView.setText(sb4.toString());
                        } else {
                            FileNameActivity.this.applyBtn.setText("应用写入标签（" + i3 + " 首）");
                        }
                        FileNameActivity.this.applyBtn.setAlpha(1.0f);
                    }
                });
            }
        }).start();
    }

    public void doApply() {
        String obj = this.templateBox.getText().toString();
        long currentTimeMillis = System.currentTimeMillis();
        this.running = true;
        this.applyBtn.setAlpha(0.6f);
        this.applyBtn.setText("正在处理");
        new Thread(new AnonymousClass9(obj, currentTimeMillis)).start();
    }

    class AnonymousClass9 implements Runnable {
        final /* synthetic */ long val$started;
        final /* synthetic */ String val$tmpl;

        AnonymousClass9(String str, long j) {
            this.val$tmpl = str;
            this.val$started = j;
        }

        @Override
        public void run() {
            boolean z;
            final int[] c = new int[3];
            for (Song song : FileNameActivity.this.songs) {
                File file = new File(song.path);
                String baseNameOf = FileNameActivity.baseNameOf(file);
                if (FileNameActivity.this.mode == 0) {
                    try {
                        String sanitize = FileNameActivity.sanitize(FileNameActivity.render(this.val$tmpl, FileNameActivity.this.valuesOf(song)));
                        if (sanitize.equals(baseNameOf)) {
                            c[1]++;
                        } else {
                            String extOf = FileNameActivity.extOf(file);
                            File file2 = new File(file.getParentFile(), sanitize + extOf);
                            if (file2.exists()) {
                                c[2]++;
                                ErrorLog.addRaw(FileNameActivity.this, "文件名相关 · 重命名", song.path, "目标文件名已存在", "new name: " + file2.getAbsolutePath());
                            } else if (file.renameTo(file2)) {
                                c[0]++;
                                if (FileNameActivity.this.renameExtra) {
                                    FileNameActivity.renameCompanion(file.getParentFile(), baseNameOf, sanitize);
                                }
                                TagHistory.add(FileNameActivity.this, file2.getAbsolutePath(), "重命名文件：" + baseNameOf + extOf + " → " + sanitize + extOf);
                            } else {
                                c[2]++;
                                ErrorLog.add(FileNameActivity.this, "文件名相关 · 重命名", song.path, new IOException("rename failed: EACCES (Permission denied)"));
                            }
                        }
                    } catch (Throwable th) {
                        c[2]++;
                        ErrorLog.add(FileNameActivity.this, "文件名相关 · 重命名", song.path, th);
                    }
                } else {
                    try {
                        String[] parseName = FileNameActivity.parseName(this.val$tmpl, baseNameOf);
                        if (parseName == null) {
                            c[2]++;
                            ErrorLog.addRaw(FileNameActivity.this, "文件名相关 · 从文件名匹配标签", song.path, "文件名与模板不匹配", "template: " + this.val$tmpl);
                        } else {
                            Id3.Tag read = TagIO.read(song.path);
                            if (parseName[1].isEmpty()) {
                                z = false;
                            } else {
                                read.title = parseName[1];
                                z = true;
                            }
                            if (!parseName[2].isEmpty()) {
                                read.artist = parseName[2];
                                z = true;
                            }
                            if (!parseName[3].isEmpty()) {
                                read.album = parseName[3];
                                z = true;
                            }
                            if (!parseName[4].isEmpty()) {
                                read.disc = parseName[4];
                                z = true;
                            }
                            if (!parseName[5].isEmpty()) {
                                read.track = parseName[5];
                                z = true;
                            }
                            if (!parseName[6].isEmpty()) {
                                read.year = parseName[6];
                                z = true;
                            }
                            if (!parseName[7].isEmpty()) {
                                read.comment = parseName[7];
                                z = true;
                            }
                            if (!parseName[8].isEmpty()) {
                                read.albumArtist = parseName[8];
                                z = true;
                            }
                            if (!z) {
                                c[2]++;
                                ErrorLog.addRaw(FileNameActivity.this, "文件名相关 · 从文件名匹配标签", song.path, "模板里没有可用的 @ 字段", "template: " + this.val$tmpl);
                            } else {
                                TagIO.write(song.path, read);
                                TagHistory.add(FileNameActivity.this, file.getAbsolutePath(), "从文件名匹配信息更改标签");
                                c[0]++;
                            }
                        }
                    } catch (Throwable th2) {
                        c[2]++;
                        ErrorLog.add(FileNameActivity.this, "文件名相关 · 写入标签", song.path, th2);
                    }
                }
            }
            FileNameActivity.this.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    FileNameActivity.this.running = false;
                    int i4 = c[2];
                    String str = FileNameActivity.this.mode == 0 ? "文件名重命名结果" : "从文件名写入标签结果";
                    if (FileNameActivity.this.mode == 0 && c[1] > 0) {
                        str = str + "（不变 " + c[1] + " 首）";
                    }
                    String str2 = str;
                    if (i4 == 0) {
                        Ui.toast(FileNameActivity.this, "完成：成功 " + c[0] + " 首");
                        FileNameActivity.this.setResult(-1);
                        FileNameActivity.this.finish();
                        return;
                    }
                    ErrorDialog.showBatchResult(FileNameActivity.this, str2, c[0], i4, AnonymousClass9.this.val$started, new Runnable() {
                        @Override
                        public void run() {
                            FileNameActivity.this.setResult(-1);
                            FileNameActivity.this.finish();
                        }
                    });
                }
            });
        }
    }

    public static void renameCompanion(File file, String str, String str2) {
        String name;
        int lastIndexOf;
        if (file == null) {
            return;
        }
        try {
            File file2 = new File(file, str + ".lrc");
            if (file2.isFile()) {
                File file3 = new File(file, str2 + ".lrc");
                if (!file3.exists()) {
                    file2.renameTo(file3);
                }
            }
            String[] strArr = {".jpg", ".jpeg", ".png", ".webp"};
            File[] listFiles = file.listFiles();
            if (listFiles == null) {
                return;
            }
            for (File file4 : listFiles) {
                if (file4.isFile() && (lastIndexOf = (name = file4.getName()).lastIndexOf(46)) > 0) {
                    String substring = name.substring(0, lastIndexOf);
                    String lowerCase = name.substring(lastIndexOf).toLowerCase(Locale.ROOT);
                    if (substring.equals(str)) {
                        int i = 0;
                        while (true) {
                            if (i >= 4) {
                                break;
                            }
                            if (strArr[i].equals(lowerCase)) {
                                File file5 = new File(file, str2 + name.substring(lastIndexOf));
                                if (!file5.exists()) {
                                    file4.renameTo(file5);
                                }
                            } else {
                                i++;
                            }
                        }
                    }
                }
            }
        } catch (Throwable unused) {
        }
    }
}
