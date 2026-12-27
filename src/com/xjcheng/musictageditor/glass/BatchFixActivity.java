package com.xjcheng.musictageditor.glass;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.ErrorLog;
import com.xjcheng.musictageditor.glass.data.Id3;
import com.xjcheng.musictageditor.glass.data.LyricTools;
import com.xjcheng.musictageditor.glass.data.Song;
import com.xjcheng.musictageditor.glass.data.TagHistory;
import com.xjcheng.musictageditor.glass.data.TagIO;
import com.xjcheng.musictageditor.glass.data.TsConvert;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class BatchFixActivity extends BaseActivity {
    private static final String[] ITEMS = {"格式化歌词时间轴（三位转两位毫秒）", "歌词另存为 .lrc 文件", "封面另存为 cover.jpg", "标签繁体转简体", "标签简体转繁体", "清除注释标签", "清除所有标签", "文件名繁体转简体", "文件名简体转繁体"};
    private static final int MATCH = -1;
    private static final int WRAP = -2;
    private TextView applyBtn;
    private final TextView[] checks;
    private TextView lrcChip;
    private boolean overwriteLrc;
    private boolean running;
    private final boolean[] sel;
    private final List<Song> songs = new ArrayList();

    public BatchFixActivity() {
        String[] strArr = ITEMS;
        this.sel = new boolean[strArr.length];
        this.checks = new TextView[strArr.length];
        this.overwriteLrc = true;
        this.running = false;
    }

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
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, "批量修正", "音乐", new Runnable() {
            @Override
            public void run() {
                BatchFixActivity.this.finish();
            }
        }, null, null), new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 110.0f));
        TextView text = Ui.text(this, "对选中的 " + this.songs.size() + " 首歌做批量修正（可多选）。标签写回支持 MP3 / FLAC / M4A；文件名转换对全部所选歌曲生效。", 13.0f, false, Theme.label2(this));
        text.setLineSpacing((float) Ui.dp(this, 2.0f), 1.2f);
        linearLayout2.addView(text);
        LinearLayout card = Ui.card(this);
        for (int i = 0; i < ITEMS.length; i++) {
            if (i > 0) {
                card.addView(Ui.divider(this, 16));
            }
            card.addView(buildRow(i));
        }
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(card, layoutParams);
        TextView chip = Ui.chip(this, "覆盖已存在的 .lrc 文件", true);
        this.lrcChip = chip;
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                BatchFixActivity.this.overwriteLrc = !BatchFixActivity.this.overwriteLrc;
                BatchFixActivity batchFixActivity = BatchFixActivity.this;
                Ui.styleChip(batchFixActivity, batchFixActivity.lrcChip, BatchFixActivity.this.overwriteLrc);
                BatchFixActivity.this.lrcChip.setText((BatchFixActivity.this.overwriteLrc ? "已开启：" : "已关闭：").concat("覆盖已存在的 .lrc 文件"));
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(this.lrcChip, layoutParams2);
        TextView text2 = Ui.text(this, "操作前请确认所选文件可写；「清除所有标签」会连封面、歌词一起清空，且无法恢复。", 12.0f, false, Theme.label3(this));
        text2.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(text2, layoutParams3);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        TextView primaryButton = Ui.primaryButton(this, "开始修正（" + this.songs.size() + " 首）");
        this.applyBtn = primaryButton;
        primaryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                BatchFixActivity.this.doApply();
            }
        });
        FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(-1, -2, 80);
        layoutParams4.leftMargin = Ui.dp(this, 16.0f);
        layoutParams4.rightMargin = Ui.dp(this, 16.0f);
        layoutParams4.bottomMargin = Ui.dp(this, 28.0f);
        frameLayout.addView(this.applyBtn, layoutParams4);
        setContentView(frameLayout);
    }

    private View buildRow(final int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f), Ui.dp(this, 12.0f));
        TextView textView = new TextView(this);
        textView.setGravity(17);
        textView.setTextSize(2, 12.0f);
        this.checks[i] = textView;
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f));
        layoutParams.rightMargin = Ui.dp(this, 12.0f);
        linearLayout.addView(textView, layoutParams);
        linearLayout.addView(Ui.text(this, ITEMS[i], 15.0f, false, Theme.label(this)), new LinearLayout.LayoutParams(0, -2, 1.0f));
        styleCheck(i);
        linearLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                BatchFixActivity.this.sel[i] = !BatchFixActivity.this.sel[i];
                boolean[] zArr = BatchFixActivity.this.sel;
                int i2 = i;
                if (zArr[i2] && i2 == 3) {
                    BatchFixActivity.this.sel[4] = false;
                }
                boolean[] zArr2 = BatchFixActivity.this.sel;
                int i3 = i;
                if (zArr2[i3] && i3 == 4) {
                    BatchFixActivity.this.sel[3] = false;
                }
                boolean[] zArr3 = BatchFixActivity.this.sel;
                int i4 = i;
                if (zArr3[i4] && i4 == 7) {
                    BatchFixActivity.this.sel[8] = false;
                }
                boolean[] zArr4 = BatchFixActivity.this.sel;
                int i5 = i;
                if (zArr4[i5] && i5 == 8) {
                    BatchFixActivity.this.sel[7] = false;
                }
                BatchFixActivity.this.styleAllChecks();
            }
        });
        return linearLayout;
    }

    public void styleAllChecks() {
        for (int i = 0; i < ITEMS.length; i++) {
            styleCheck(i);
        }
    }

    private void styleCheck(int i) {
        TextView textView = this.checks[i];
        if (textView == null) {
            return;
        }
        if (this.sel[i]) {
            textView.setText("✓");
            textView.setBackground(Ui.roundBg(this, Theme.accent(this), 11.0f));
            textView.setTextColor(-1);
            textView.setTypeface(Typeface.DEFAULT_BOLD);
            return;
        }
        textView.setText("");
        textView.setBackground(Ui.roundBg(this, Theme.fill(this), 11.0f));
        textView.setTextColor(Theme.label2(this));
    }

    public void doApply() {
        if (this.running) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        boolean z = false;
        while (true) {
            String[] strArr = ITEMS;
            if (i >= strArr.length) {
                break;
            }
            if (this.sel[i]) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(strArr[i].replaceAll("（.*）", ""));
                z = true;
            }
            i++;
        }
        if (!z) {
            Ui.toast(this, "至少选择一项修正");
            return;
        }
        long currentTimeMillis = System.currentTimeMillis();
        this.running = true;
        this.applyBtn.setText("正在处理");
        this.applyBtn.setAlpha(0.6f);
        new Thread(new AnonymousClass5((boolean[]) this.sel.clone(), "批量修正：" + ((Object) sb), currentTimeMillis)).start();
    }

    class AnonymousClass5 implements Runnable {
        final boolean[] val$s;
        final long val$started;
        final String val$summary;

        AnonymousClass5(boolean[] zArr, String str, long j) {
            this.val$s = zArr;
            this.val$summary = str;
            this.val$started = j;
        }

        @Override
        public void run() {
            boolean[] s = this.val$s;
            boolean anyTag = s[0] || s[3] || s[4] || s[5] || s[6];
            boolean anyFile = anyTag || s[1] || s[2];
            int lrcCount = 0;
            int coverCount = 0;
            int renameCount = 0;
            int failCount = 0;
            int total = 0;
            for (Song song : BatchFixActivity.this.songs) {
                File file = new File(song.path);
                total++;
                try {
                    String lyricsOut = "";
                    byte[] coverOut = null;
                    if (anyFile) {
                        Id3.Tag read = TagIO.read(song.path);
                        byte[] origCover = read.cover;
                        String origLyrics = read.lyrics;
                        if (s[6]) {
                            read = new Id3.Tag();
                        } else {
                            if (s[3]) {
                                BatchFixActivity.convertTag(read, true);
                            }
                            if (s[4]) {
                                BatchFixActivity.convertTag(read, false);
                            }
                            if (s[5]) {
                                read.comment = "";
                            }
                            if (s[0]) {
                                read.lyrics = LyricTools.formatTimestamps(read.lyrics);
                            }
                        }
                        if (anyTag) {
                            TagIO.write(song.path, read);
                            TagHistory.add(BatchFixActivity.this, file.getAbsolutePath(), this.val$summary);
                        }
                        lyricsOut = s[6] ? origLyrics : read.lyrics;
                        coverOut = s[6] ? origCover : read.cover;
                        if (s[1] && lyricsOut != null && lyricsOut.trim().length() > 0) {
                            File lrcFile = new File(file.getParentFile(), BatchFixActivity.baseName(file) + ".lrc");
                            if (!lrcFile.exists() || BatchFixActivity.this.overwriteLrc) {
                                LyricTools.writeText(lrcFile, lyricsOut, Prefs.lrcEncoding(BatchFixActivity.this));
                                lrcCount++;
                            }
                        }
                        if (s[2] && coverOut != null && coverOut.length > 0) {
                            FileOutputStream fos = new FileOutputStream(new File(file.getParentFile(), "cover.jpg"));
                            try {
                                fos.write(coverOut);
                            } finally {
                                fos.close();
                            }
                            coverCount++;
                        }
                    }
                    if (s[7] || s[8]) {
                        String base = BatchFixActivity.baseName(file);
                        String converted = s[7] ? TsConvert.toSimplified(base) : TsConvert.toTraditional(base);
                        if (!converted.equals(base) && converted.trim().length() > 0) {
                            String name = file.getName();
                            int dot = name.lastIndexOf(46);
                            String ext = dot > 0 ? name.substring(dot) : "";
                            File target = new File(file.getParentFile(), converted + ext);
                            if (!target.exists() && file.renameTo(target)) {
                                renameCount++;
                            }
                        }
                    }
                } catch (Throwable th) {
                    failCount++;
                    ErrorLog.add(BatchFixActivity.this, "批量修正", song.path, th);
                }
            }
            final int fLrc = lrcCount;
            final int fCover = coverCount;
            final int fRename = renameCount;
            final int fFail = failCount;
            final int fTotal = total;
            BatchFixActivity.this.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    String extra;
                    BatchFixActivity.this.running = false;
                    BatchFixActivity.this.applyBtn.setText("开始修正（" + fTotal + " 首）");
                    BatchFixActivity.this.applyBtn.setAlpha(1.0f);
                    if (fLrc > 0) {
                        extra = "，另存 Lrc " + fLrc;
                    } else {
                        extra = "";
                    }
                    if (fCover > 0) {
                        extra = extra + "，另存封面 " + fCover;
                    }
                    if (fRename > 0) {
                        extra = extra + "，重命名 " + fRename;
                    }
                    if (fFail == 0) {
                        Ui.toast(BatchFixActivity.this, "修正完成：处理 " + fTotal + " 首" + extra);
                        BatchFixActivity.this.setResult(-1);
                        BatchFixActivity.this.finish();
                        return;
                    }
                    ErrorDialog.showBatchResult(BatchFixActivity.this, "批量修正结果：处理 " + fTotal + " 首" + extra, fTotal, fFail, AnonymousClass5.this.val$started, new Runnable() {
                        @Override
                        public void run() {
                            BatchFixActivity.this.setResult(-1);
                            BatchFixActivity.this.finish();
                        }
                    });
                }
            });
        }
    }

    public static String baseName(File file) {
        String name = file.getName();
        int lastIndexOf = name.lastIndexOf(46);
        return lastIndexOf > 0 ? name.substring(0, lastIndexOf) : name;
    }

    public static void convertTag(Id3.Tag tag, boolean z) {
        tag.title = cv(tag.title, z);
        tag.artist = cv(tag.artist, z);
        tag.album = cv(tag.album, z);
        tag.albumArtist = cv(tag.albumArtist, z);
        tag.genre = cv(tag.genre, z);
        tag.lyricist = cv(tag.lyricist, z);
        tag.composer = cv(tag.composer, z);
        tag.comment = cv(tag.comment, z);
        tag.lyrics = cv(tag.lyrics, z);
    }

    private static String cv(String str, boolean z) {
        return (str == null || str.isEmpty()) ? str == null ? "" : str : z ? TsConvert.toSimplified(str) : TsConvert.toTraditional(str);
    }
}
