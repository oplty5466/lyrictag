package com.xjcheng.musictageditor.glass;

import android.os.Bundle;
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
import java.util.ArrayList;
import java.util.List;

public class BatchEditActivity extends BaseActivity {
    private static final String[] LABELS = {"标题", "艺术家", "专辑", "专辑艺术家", "年份", "音轨号", "碟号", "风格", "作词", "作曲", "注释"};
    private static final int MATCH = -1;
    private static final int WRAP = -2;
    private TextView applyBtn;
    private final List<Song> songs = new ArrayList();
    private final EditText[] edits = new EditText[LABELS.length];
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
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, "批量编辑标签", "音乐", new Runnable() {
            @Override
            public void run() {
                BatchEditActivity.this.finish();
            }
        }, null, null), new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        float f = 16.0f;
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 110.0f));
        TextView text = Ui.text(this, "对选中的 " + this.songs.size() + " 首歌统一设置字段。留空表示不修改；输入 - 表示清空该字段。\n支持 MP3 / FLAC / M4A。", 13.0f, false, Theme.label2(this));
        text.setLineSpacing((float) Ui.dp(this, 2.0f), 1.2f);
        linearLayout2.addView(text);
        LinearLayout card = Ui.card(this);
        int i = 0;
        while (true) {
            String[] strArr = LABELS;
            if (i < strArr.length) {
                if (i > 0) {
                    card.addView(Ui.divider(this, 16));
                }
                LinearLayout linearLayout3 = new LinearLayout(this);
                linearLayout3.setOrientation(0);
                linearLayout3.setGravity(16);
                linearLayout3.setPadding(Ui.dp(this, f), Ui.dp(this, 4.0f), Ui.dp(this, f), Ui.dp(this, 4.0f));
                linearLayout3.addView(Ui.text(this, strArr[i], 14.0f, false, Theme.label2(this)), new LinearLayout.LayoutParams(Ui.dp(this, 76.0f), -2));
                EditText plainEdit = Ui.plainEdit(this, "不修改");
                this.edits[i] = plainEdit;
                linearLayout3.addView(plainEdit, new LinearLayout.LayoutParams(0, -2, 1.0f));
                card.addView(linearLayout3);
                i++;
                f = 16.0f;
            } else {
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                layoutParams.topMargin = Ui.dp(this, 12.0f);
                linearLayout2.addView(card, layoutParams);
                scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
                linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
                frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
                TextView primaryButton = Ui.primaryButton(this, "写入 " + this.songs.size() + " 首");
                this.applyBtn = primaryButton;
                primaryButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        BatchEditActivity.this.doApply();
                    }
                });
                FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2, 80);
                layoutParams2.leftMargin = Ui.dp(this, 16.0f);
                layoutParams2.rightMargin = Ui.dp(this, 16.0f);
                layoutParams2.bottomMargin = Ui.dp(this, 28.0f);
                frameLayout.addView(this.applyBtn, layoutParams2);
                setContentView(frameLayout);
                return;
            }
        }
    }

    public void doApply() {
        if (this.running) {
            return;
        }
        String[] strArr = new String[LABELS.length];
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (true) {
            String[] strArr2 = LABELS;
            if (i >= strArr2.length) {
                break;
            }
            String trim = this.edits[i].getText().toString().trim();
            strArr[i] = trim;
            if (!trim.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(strArr2[i]);
            }
            i++;
        }
        if (sb.length() == 0) {
            Ui.toast(this, "至少填写一个字段");
            return;
        }
        long currentTimeMillis = System.currentTimeMillis();
        this.running = true;
        this.applyBtn.setText("正在写入");
        this.applyBtn.setAlpha(0.6f);
        new Thread(new AnonymousClass3(strArr, "批量编辑：" + ((Object) sb), currentTimeMillis)).start();
    }

    class AnonymousClass3 implements Runnable {
        final /* synthetic */ long val$started;
        final /* synthetic */ String val$summary;
        final /* synthetic */ String[] val$vals;

        AnonymousClass3(String[] strArr, String str, long j) {
            this.val$vals = strArr;
            this.val$summary = str;
            this.val$started = j;
        }

        @Override
        public void run() {
            final int[] ok = new int[1];
            final int[] fail = new int[1];
            for (Song song : BatchEditActivity.this.songs) {
                try {
                    Id3.Tag read = TagIO.read(song.path);
                    if (!this.val$vals[0].isEmpty()) {
                        read.title = BatchEditActivity.clearIfDash(this.val$vals[0]);
                    }
                    if (!this.val$vals[1].isEmpty()) {
                        read.artist = BatchEditActivity.clearIfDash(this.val$vals[1]);
                    }
                    if (!this.val$vals[2].isEmpty()) {
                        read.album = BatchEditActivity.clearIfDash(this.val$vals[2]);
                    }
                    if (!this.val$vals[3].isEmpty()) {
                        read.albumArtist = BatchEditActivity.clearIfDash(this.val$vals[3]);
                    }
                    if (!this.val$vals[4].isEmpty()) {
                        read.year = BatchEditActivity.clearIfDash(this.val$vals[4]);
                    }
                    if (!this.val$vals[5].isEmpty()) {
                        read.track = BatchEditActivity.clearIfDash(this.val$vals[5]);
                    }
                    if (!this.val$vals[6].isEmpty()) {
                        read.disc = BatchEditActivity.clearIfDash(this.val$vals[6]);
                    }
                    if (!this.val$vals[7].isEmpty()) {
                        read.genre = BatchEditActivity.clearIfDash(this.val$vals[7]);
                    }
                    if (!this.val$vals[8].isEmpty()) {
                        read.lyricist = BatchEditActivity.clearIfDash(this.val$vals[8]);
                    }
                    if (!this.val$vals[9].isEmpty()) {
                        read.composer = BatchEditActivity.clearIfDash(this.val$vals[9]);
                    }
                    if (!this.val$vals[10].isEmpty()) {
                        read.comment = BatchEditActivity.clearIfDash(this.val$vals[10]);
                    }
                    TagIO.write(song.path, read);
                    TagHistory.add(BatchEditActivity.this, song.path, this.val$summary);
                    ok[0]++;
                } catch (Throwable th) {
                    fail[0]++;
                    ErrorLog.add(BatchEditActivity.this, "批量编辑标签", song.path, th);
                }
            }
            BatchEditActivity.this.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    BatchEditActivity.this.running = false;
                    ErrorDialog.showBatchResult(BatchEditActivity.this, "批量编辑结果", ok[0], fail[0], AnonymousClass3.this.val$started, new Runnable() {
                        @Override
                        public void run() {
                            BatchEditActivity.this.setResult(-1);
                            BatchEditActivity.this.finish();
                        }
                    });
                }
            });
        }
    }

    public static String clearIfDash(String str) {
        return "-".equals(str) ? "" : str;
    }
}
