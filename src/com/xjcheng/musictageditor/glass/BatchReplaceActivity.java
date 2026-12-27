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
import com.xjcheng.musictageditor.glass.data.TagIO;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.util.ArrayList;
import java.util.Iterator;

public class BatchReplaceActivity extends BaseActivity {
    private static final String[] FIELD_NAMES = {"标题", "艺术家", "专辑", "歌词"};
    private static final int MATCH = -1;
    private static final int WRAP = -2;
    private TextView applyBtn;
    private EditText findBox;
    private EditText replBox;
    private final boolean[] fields = {true, true, false, false};
    private final TextView[] chips = new TextView[4];
    private ArrayList<Song> songs = new ArrayList<>();
    private boolean running = false;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ArrayList<Song> arrayList = (ArrayList) getIntent().getSerializableExtra("songs");
        if (arrayList != null) {
            this.songs = arrayList;
        }
        buildUi();
    }

    private void buildUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, "批量查找替换", "音乐", new Runnable() {
            @Override
            public void run() {
                BatchReplaceActivity.this.finish();
            }
        }, null, null), new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 110.0f));
        TextView text = Ui.text(this, "对选中的 " + this.songs.size() + " 首歌做「查找并替换」，支持 MP3 / FLAC / M4A。", 13.0f, false, Theme.label2(this));
        text.setLineSpacing((float) Ui.dp(this, 2.0f), 1.2f);
        linearLayout2.addView(text);
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f));
        card.addView(Ui.text(this, "查找", 13.0f, false, Theme.label2(this)));
        this.findBox = Ui.fillEdit(this, "要查找的文字");
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 8.0f);
        card.addView(this.findBox, layoutParams);
        TextView text2 = Ui.text(this, "替换为", 13.0f, false, Theme.label2(this));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.topMargin = Ui.dp(this, 16.0f);
        card.addView(text2, layoutParams2);
        this.replBox = Ui.fillEdit(this, "替换后的文字（留空表示删除）");
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = Ui.dp(this, 8.0f);
        card.addView(this.replBox, layoutParams3);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(card, layoutParams4);
        View text3 = Ui.text(this, "作用字段", 13.0f, false, Theme.label2(this));
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams5.topMargin = Ui.dp(this, 16.0f);
        layoutParams5.bottomMargin = Ui.dp(this, 8.0f);
        linearLayout2.addView(text3, layoutParams5);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        for (int i = 0; i < 4; i++) {
            final int fi = i;
            this.chips[i] = Ui.chip(this, FIELD_NAMES[i], this.fields[i]);
            this.chips[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    BatchReplaceActivity.this.fields[fi] = !BatchReplaceActivity.this.fields[fi];
                    BatchReplaceActivity batchReplaceActivity = BatchReplaceActivity.this;
                    Ui.styleChip(batchReplaceActivity, batchReplaceActivity.chips[fi], BatchReplaceActivity.this.fields[fi]);
                }
            });
            LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, -2, 1.0f);
            if (i > 0) {
                layoutParams6.leftMargin = Ui.dp(this, 8.0f);
            }
            linearLayout3.addView(this.chips[i], layoutParams6);
        }
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
        View text4 = Ui.text(this, "示例：把「/」替换成「、」并只勾选「艺术家」。", 12.5f, false, Theme.label3(this));
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams7.topMargin = Ui.dp(this, 12.0f);
        linearLayout2.addView(text4, layoutParams7);
        scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        TextView primaryButton = Ui.primaryButton(this, "开始替换");
        this.applyBtn = primaryButton;
        primaryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                BatchReplaceActivity.this.doApply();
            }
        });
        FrameLayout.LayoutParams layoutParams8 = new FrameLayout.LayoutParams(-1, -2, 80);
        layoutParams8.leftMargin = Ui.dp(this, 16.0f);
        layoutParams8.rightMargin = Ui.dp(this, 16.0f);
        layoutParams8.bottomMargin = Ui.dp(this, 28.0f);
        frameLayout.addView(this.applyBtn, layoutParams8);
        setContentView(frameLayout);
    }

    public void doApply() {
        if (this.running) {
            return;
        }
        String obj = this.findBox.getText().toString();
        if (obj.isEmpty()) {
            Ui.toast(this, "请先填写要查找的文字");
            return;
        }
        boolean z = false;
        for (boolean z2 : this.fields) {
            z |= z2;
        }
        if (!z) {
            Ui.toast(this, "至少勾选一个字段");
            return;
        }
        String obj2 = this.replBox.getText().toString();
        boolean[] zArr = (boolean[]) this.fields.clone();
        long currentTimeMillis = System.currentTimeMillis();
        this.running = true;
        this.applyBtn.setText("正在替换");
        this.applyBtn.setAlpha(0.6f);
        new Thread(new AnonymousClass4(zArr, obj, obj2, currentTimeMillis)).start();
    }

    class AnonymousClass4 implements Runnable {
        final /* synthetic */ boolean[] val$f;
        final /* synthetic */ String val$find;
        final /* synthetic */ String val$repl;
        final /* synthetic */ long val$started;

        AnonymousClass4(boolean[] zArr, String str, String str2, long j) {
            this.val$f = zArr;
            this.val$find = str;
            this.val$repl = str2;
            this.val$started = j;
        }

        @Override
        public void run() {
            boolean z;
            Iterator it = BatchReplaceActivity.this.songs.iterator();
            final int[] cnt = new int[2];
            while (it.hasNext()) {
                Song song = (Song) it.next();
                try {
                    Id3.Tag read = TagIO.read(song.path);
                    boolean z2 = true;
                    if (this.val$f[0] && read.title != null && read.title.contains(this.val$find)) {
                        read.title = read.title.replace(this.val$find, this.val$repl);
                        z = true;
                    } else {
                        z = false;
                    }
                    if (this.val$f[1] && read.artist != null && read.artist.contains(this.val$find)) {
                        read.artist = read.artist.replace(this.val$find, this.val$repl);
                        z = true;
                    }
                    if (this.val$f[2] && read.album != null && read.album.contains(this.val$find)) {
                        read.album = read.album.replace(this.val$find, this.val$repl);
                        z = true;
                    }
                    if (this.val$f[3] && read.lyrics != null && read.lyrics.contains(this.val$find)) {
                        read.lyrics = read.lyrics.replace(this.val$find, this.val$repl);
                    } else {
                        z2 = z;
                    }
                    if (z2) {
                        TagIO.write(song.path, read);
                        cnt[0]++;
                    }
                } catch (Throwable th) {
                    cnt[1]++;
                    ErrorLog.add(BatchReplaceActivity.this, "批量查找替换", song.path, th);
                }
            }
            BatchReplaceActivity.this.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    BatchReplaceActivity.this.running = false;
                    if (cnt[1] == 0) {
                        Ui.toast(BatchReplaceActivity.this, "完成：修改 " + cnt[0] + " 首");
                        BatchReplaceActivity.this.setResult(-1);
                        BatchReplaceActivity.this.finish();
                        return;
                    }
                    ErrorDialog.showBatchResult(BatchReplaceActivity.this, "批量查找替换结果", cnt[0], cnt[1], AnonymousClass4.this.val$started, new Runnable() {
                        @Override
                        public void run() {
                            BatchReplaceActivity.this.setResult(-1);
                            BatchReplaceActivity.this.finish();
                        }
                    });
                }
            });
        }
    }
}
