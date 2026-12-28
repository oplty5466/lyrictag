package com.xjcheng.musictageditor.glass;

import android.graphics.Bitmap;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.CoverReader;
import com.xjcheng.musictageditor.glass.data.ErrorLog;
import com.xjcheng.musictageditor.glass.data.Id3;
import com.xjcheng.musictageditor.glass.data.MusicApi;
import com.xjcheng.musictageditor.glass.data.Song;
import com.xjcheng.musictageditor.glass.data.TagHistory;
import com.xjcheng.musictageditor.glass.data.TagIO;
import com.xjcheng.musictageditor.glass.ui.Thumb;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class BatchMatchActivity extends BaseActivity {
    private static final int MATCH = -1;
    private static final int MATCHED = 2;
    private static final int MATCHING = 1;
    private static final int NOT_FOUND = 3;
    private static final int PENDING = 0;
    private static final int WRAP = -2;
    private TextView actionBtn;
    private ItemAdapter adapter;
    private TextView hintView;
    private final List<Item> items = new ArrayList();
    private boolean running = false;
    private boolean done = false;
    private int matched = PENDING;

    static /* synthetic */ int access$508(BatchMatchActivity batchMatchActivity) {
        int i = batchMatchActivity.matched;
        batchMatchActivity.matched = i + MATCHING;
        return i;
    }

    private static class Item {
        MusicApi.Result result;
        Song song;
        int state;

        private Item() {
            this.state = BatchMatchActivity.PENDING;
        }
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ArrayList arrayList = (ArrayList) getIntent().getSerializableExtra("songs");
        if (arrayList != null) {
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                Song song = (Song) it.next();
                Item item = new Item();
                item.song = song;
                this.items.add(item);
            }
        }
        buildUi();
    }

    private void buildUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(MATCHING);
        linearLayout.setPadding(PENDING, Ui.statusBarHeight(this), PENDING, PENDING);
        linearLayout.addView(Ui.navBar(this, "批量自动匹配", "音乐", new Runnable() {
            @Override
            public void run() {
                BatchMatchActivity.this.finish();
            }
        }, "选项", new Runnable() {
            @Override
            public void run() {
                BatchMatchActivity.this.openOptions();
            }
        }), new LinearLayout.LayoutParams(-1, -2));
        TextView text = Ui.text(this, "共 " + this.items.size() + " 首 · 按「歌名 + 歌手」在线检索，采用第一条结果 · 支持 MP3 / FLAC / M4A", 13.0f, false, Theme.label2(this));
        this.hintView = text;
        text.setLineSpacing((float) Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.leftMargin = Ui.dp(this, 16.0f);
        layoutParams.rightMargin = Ui.dp(this, 16.0f);
        linearLayout.addView(this.hintView, layoutParams);
        ListView listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(PENDING);
        listView.setClipToPadding(false);
        listView.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 8.0f), Ui.dp(this, 16.0f), Ui.dp(this, 120.0f));
        listView.setVerticalScrollBarEnabled(false);
        listView.setSelector(new ColorDrawable(PENDING));
        ItemAdapter itemAdapter = new ItemAdapter();
        this.adapter = itemAdapter;
        listView.setAdapter((ListAdapter) itemAdapter);
        linearLayout.addView(listView, new LinearLayout.LayoutParams(-1, PENDING, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        this.actionBtn = Ui.primaryButton(this, "开始匹配");
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2, 80);
        layoutParams2.leftMargin = Ui.dp(this, 16.0f);
        layoutParams2.rightMargin = Ui.dp(this, 16.0f);
        layoutParams2.bottomMargin = Ui.dp(this, 28.0f);
        this.actionBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (BatchMatchActivity.this.running) {
                    return;
                }
                if (!BatchMatchActivity.this.done || BatchMatchActivity.this.matched == 0) {
                    BatchMatchActivity.this.startMatch();
                } else {
                    BatchMatchActivity.this.applyResults();
                }
            }
        });
        frameLayout.addView(this.actionBtn, layoutParams2);
        setContentView(frameLayout);
    }

    public void openOptions() {
        final boolean matchOverwrite = Prefs.matchOverwrite(this);
        final boolean matchCover = Prefs.matchCover(this);
        final boolean matchLyrics = Prefs.matchLyrics(this);
        Ui.actionSheet(this, "自动匹配选项（点一下切换）", new String[]{"覆盖已有字段（标题 / 艺术家 / 专辑 / 年份）：".concat(matchOverwrite ? "已开启" : "已关闭"), "下载并写入专辑封面：".concat(matchCover ? "已开启" : "已关闭"), "下载并写入歌词：".concat(matchLyrics ? "已开启" : "已关闭")}, new Runnable[]{new Runnable() {
            @Override
            public void run() {
                Prefs.setMatchOverwrite(BatchMatchActivity.this, !matchOverwrite);
                BatchMatchActivity.this.openOptions();
            }
        }, new Runnable() {
            @Override
            public void run() {
                Prefs.setMatchCover(BatchMatchActivity.this, !matchCover);
                BatchMatchActivity.this.openOptions();
            }
        }, new Runnable() {
            @Override
            public void run() {
                Prefs.setMatchLyrics(BatchMatchActivity.this, !matchLyrics);
                BatchMatchActivity.this.openOptions();
            }
        }}).show();
    }

    public void startMatch() {
        if (!Net.require(this)) {
            return;
        }
        this.running = true;
        this.done = false;
        this.matched = PENDING;
        this.actionBtn.setText("匹配中");
        this.actionBtn.setAlpha(0.6f);
        for (Item item : this.items) {
            item.state = PENDING;
            item.result = null;
        }
        this.adapter.notifyDataSetChanged();
        new Thread(new Runnable() {
            @Override
            public void run() {
                int lastIndexOf;
                for (int i = BatchMatchActivity.PENDING; i < BatchMatchActivity.this.items.size(); i += BatchMatchActivity.MATCHING) {
                    final int idx = i;
                    Item item2 = (Item) BatchMatchActivity.this.items.get(i);
                    item2.state = BatchMatchActivity.MATCHING;
                    BatchMatchActivity.this.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            BatchMatchActivity.this.hintView.setText("正在匹配 " + (idx + BatchMatchActivity.MATCHING) + " / " + BatchMatchActivity.this.items.size());
                            BatchMatchActivity.this.adapter.notifyDataSetChanged();
                        }
                    });
                    String safe = BatchMatchActivity.safe(item2.song.title);
                    if (safe.isEmpty() && (lastIndexOf = (safe = new File(item2.song.path).getName()).lastIndexOf(46)) > 0) {
                        safe = safe.substring(BatchMatchActivity.PENDING, lastIndexOf);
                    }
                    List<MusicApi.Result> searchAll = MusicApi.searchAll(BatchMatchActivity.this, BatchMatchActivity.safe(safe + " " + item2.song.artist), BatchMatchActivity.PENDING, 12);
                    if (searchAll.isEmpty() && !BatchMatchActivity.safe(item2.song.artist).isEmpty()) {
                        searchAll = MusicApi.searchAll(BatchMatchActivity.this, safe, BatchMatchActivity.PENDING, 12);
                    }
                    if (!searchAll.isEmpty()) {
                        item2.result = searchAll.get(BatchMatchActivity.PENDING);
                        item2.state = BatchMatchActivity.MATCHED;
                        BatchMatchActivity.access$508(BatchMatchActivity.this);
                    } else {
                        item2.state = BatchMatchActivity.NOT_FOUND;
                    }
                    BatchMatchActivity.this.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            BatchMatchActivity.this.adapter.notifyDataSetChanged();
                        }
                    });
                }
                BatchMatchActivity.this.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        BatchMatchActivity.this.running = false;
                        BatchMatchActivity.this.done = true;
                        BatchMatchActivity.this.actionBtn.setAlpha(1.0f);
                        if (BatchMatchActivity.this.matched > 0) {
                            BatchMatchActivity.this.actionBtn.setText("应用 " + BatchMatchActivity.this.matched + " 首结果");
                            BatchMatchActivity.this.hintView.setText("匹配完成：命中 " + BatchMatchActivity.this.matched + " 首 / 共 " + BatchMatchActivity.this.items.size() + " 首，点下方按钮写入标签");
                            return;
                        }
                        BatchMatchActivity.this.actionBtn.setText("重新匹配");
                        BatchMatchActivity.this.hintView.setText("没有找到可用结果，可以先修改歌名再试");
                    }
                });
            }
        }).start();
    }

    public static String safe(String str) {
        return str == null ? "" : str.trim();
    }

    public void applyResults() {
        this.running = true;
        this.actionBtn.setText("正在写入");
        this.actionBtn.setAlpha(0.6f);
        new Thread(new AnonymousClass8(Prefs.matchOverwrite(this), Prefs.matchCover(this), Prefs.matchLyrics(this), System.currentTimeMillis())).start();
    }

    class AnonymousClass8 implements Runnable {
        final /* synthetic */ boolean val$overwrite;
        final /* synthetic */ long val$started;
        final /* synthetic */ boolean val$wantCover;
        final /* synthetic */ boolean val$wantLyrics;

        AnonymousClass8(boolean z, boolean z2, boolean z3, long j) {
            this.val$overwrite = z;
            this.val$wantCover = z2;
            this.val$wantLyrics = z3;
            this.val$started = j;
        }

        @Override
        public void run() {
            Id3.Tag tag;
            String downloadCoverToCache;
            byte[] readFile;
            final int[] cnt = new int[2];
            for (Item item : BatchMatchActivity.this.items) {
                if (item.state == BatchMatchActivity.MATCHED && item.result != null) {
                    try {
                        File file = new File(item.song.path);
                        try {
                            tag = TagIO.read(item.song.path);
                        } catch (Throwable unused) {
                            tag = new Id3.Tag();
                        }
                        MusicApi.Result result = item.result;
                        if ((this.val$overwrite || BatchMatchActivity.safe(tag.title).isEmpty()) && result.title != null && !result.title.isEmpty()) {
                            tag.title = result.title;
                        }
                        if ((this.val$overwrite || BatchMatchActivity.safe(tag.artist).isEmpty()) && result.artist != null && !result.artist.isEmpty()) {
                            tag.artist = result.artist;
                        }
                        if ((this.val$overwrite || BatchMatchActivity.safe(tag.album).isEmpty()) && result.album != null && !result.album.isEmpty()) {
                            tag.album = result.album;
                        }
                        if ((this.val$overwrite || BatchMatchActivity.safe(tag.year).isEmpty()) && result.year != null && !result.year.isEmpty()) {
                            tag.year = result.year;
                        }
                        if (this.val$wantCover && result.coverUrl != null && !result.coverUrl.isEmpty() && (downloadCoverToCache = MusicApi.downloadCoverToCache(BatchMatchActivity.this.getCacheDir(), result)) != null && (readFile = BatchMatchActivity.readFile(downloadCoverToCache)) != null) {
                            tag.cover = readFile;
                        }
                        if (this.val$wantLyrics) {
                            try {
                                String fetchLyrics = MusicApi.fetchLyrics(result);
                                if (fetchLyrics != null && fetchLyrics.trim().length() > 0) {
                                    tag.lyrics = fetchLyrics;
                                }
                            } catch (Throwable unused2) {
                            }
                        }
                        TagIO.write(item.song.path, tag);
                        TagHistory.add(BatchMatchActivity.this, file.getAbsolutePath(), "批量自动匹配标签");
                        cnt[0] += BatchMatchActivity.MATCHING;
                    } catch (Throwable th) {
                        cnt[1] += BatchMatchActivity.MATCHING;
                        ErrorLog.add(BatchMatchActivity.this, "批量自动匹配 · 写入标签", item.song.path, th);
                    }
                }
            }
            BatchMatchActivity.this.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    BatchMatchActivity.this.running = false;
                    ErrorDialog.showBatchResult(BatchMatchActivity.this, "批量自动匹配结果", cnt[0], cnt[1], AnonymousClass8.this.val$started, new Runnable() {
                        @Override
                        public void run() {
                            BatchMatchActivity.this.setResult(-1);
                            BatchMatchActivity.this.finish();
                        }
                    });
                }
            });
        }
    }

    public static byte[] readFile(String str) {
        try {
            FileInputStream fileInputStream = new FileInputStream(str);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[8192];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read <= 0) {
                    fileInputStream.close();
                    return byteArrayOutputStream.toByteArray();
                }
                byteArrayOutputStream.write(bArr, PENDING, read);
            }
        } catch (Throwable unused) {
            return null;
        }
    }

    private class ItemAdapter extends BaseAdapter {
        @Override
        public long getItemId(int i) {
            return i;
        }

        private ItemAdapter() {
        }

        class Holder {
            ImageView cover;
            View divider;
            TextView status;
            TextView title;

            Holder() {
            }
        }

        @Override
        public int getCount() {
            return BatchMatchActivity.this.items.size();
        }

        @Override
        public Object getItem(int i) {
            return BatchMatchActivity.this.items.get(i);
        }

        @Override
        public View getView(int i, View view, ViewGroup viewGroup) {
            Holder holder;
            View view2;
            String str = "";
            int i2 = BatchMatchActivity.PENDING;
            if (view == null) {
                LinearLayout linearLayout = new LinearLayout(BatchMatchActivity.this);
                linearLayout.setOrientation(BatchMatchActivity.MATCHING);
                LinearLayout linearLayout2 = new LinearLayout(BatchMatchActivity.this);
                linearLayout2.setOrientation(BatchMatchActivity.PENDING);
                linearLayout2.setGravity(16);
                linearLayout2.setPadding(Ui.dp(BatchMatchActivity.this, 12.0f), Ui.dp(BatchMatchActivity.this, 12.0f), Ui.dp(BatchMatchActivity.this, 12.0f), Ui.dp(BatchMatchActivity.this, 12.0f));
                holder = new Holder();
                FrameLayout frameLayout = new FrameLayout(BatchMatchActivity.this);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(BatchMatchActivity.this, 42.0f), Ui.dp(BatchMatchActivity.this, 42.0f));
                layoutParams.rightMargin = Ui.dp(BatchMatchActivity.this, 12.0f);
                frameLayout.setLayoutParams(layoutParams);
                BatchMatchActivity batchMatchActivity = BatchMatchActivity.this;
                frameLayout.setBackground(Ui.roundBg(batchMatchActivity, Theme.fill(batchMatchActivity), 10.0f));
                BatchMatchActivity batchMatchActivity2 = BatchMatchActivity.this;
                frameLayout.addView(Ui.icon(batchMatchActivity2, R.drawable.ic_music, Theme.label3(batchMatchActivity2), 18), new FrameLayout.LayoutParams(Ui.dp(BatchMatchActivity.this, 18.0f), Ui.dp(BatchMatchActivity.this, 18.0f), 17));
                ImageView imageView = new ImageView(BatchMatchActivity.this);
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                Ui.roundedImage(imageView, Ui.dp(BatchMatchActivity.this, 10.0f));
                frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
                linearLayout2.addView(frameLayout);
                holder.cover = imageView;
                LinearLayout linearLayout3 = new LinearLayout(BatchMatchActivity.this);
                linearLayout3.setOrientation(BatchMatchActivity.MATCHING);
                linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(BatchMatchActivity.PENDING, -2, 1.0f));
                BatchMatchActivity batchMatchActivity3 = BatchMatchActivity.this;
                holder.title = Ui.text(batchMatchActivity3, "", 15.0f, true, Theme.label(batchMatchActivity3));
                holder.title.setSingleLine(true);
                holder.title.setEllipsize(TextUtils.TruncateAt.END);
                linearLayout3.addView(holder.title, new LinearLayout.LayoutParams(-1, -2));
                BatchMatchActivity batchMatchActivity4 = BatchMatchActivity.this;
                holder.status = Ui.text(batchMatchActivity4, "", 13.0f, false, Theme.label2(batchMatchActivity4));
                holder.status.setSingleLine(true);
                holder.status.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams2.topMargin = Ui.dp(BatchMatchActivity.this, 4.0f);
                linearLayout3.addView(holder.status, layoutParams2);
                linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                holder.divider = new View(BatchMatchActivity.this);
                holder.divider.setBackgroundColor(Theme.sep(BatchMatchActivity.this));
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, BatchMatchActivity.MATCHING);
                layoutParams3.leftMargin = Ui.dp(BatchMatchActivity.this, 66.0f);
                linearLayout.addView(holder.divider, layoutParams3);
                linearLayout.setTag(holder);
                view2 = linearLayout;
            } else {
                holder = (Holder) view.getTag();
                view2 = view;
            }
            final Item item = (Item) BatchMatchActivity.this.items.get(i);
            BatchMatchActivity batchMatchActivity5 = BatchMatchActivity.this;
            view2.setBackground(Ui.rowBg(batchMatchActivity5, i, batchMatchActivity5.items.size()));
            holder.title.setText(item.song.title.isEmpty() ? new File(item.song.path).getName() : item.song.title);
            int i3 = item.state;
            if (i3 == BatchMatchActivity.MATCHING) {
                holder.status.setText("正在匹配");
                holder.status.setTextColor(Theme.accent(BatchMatchActivity.this));
            } else if (i3 == BatchMatchActivity.MATCHED) {
                TextView textView = holder.status;
                StringBuilder sb = new StringBuilder("已匹配：");
                sb.append(item.result.title);
                sb.append(" — ");
                sb.append(item.result.artist);
                if (item.result.year != null && !item.result.year.isEmpty()) {
                    str = " · " + item.result.year;
                }
                sb.append(str);
                textView.setText(sb.toString());
                holder.status.setTextColor(Theme.accent(BatchMatchActivity.this));
            } else if (i3 == BatchMatchActivity.NOT_FOUND) {
                holder.status.setText("未找到匹配");
                holder.status.setTextColor(Theme.label3(BatchMatchActivity.this));
            } else {
                holder.status.setText("待匹配");
                holder.status.setTextColor(Theme.label2(BatchMatchActivity.this));
            }
            Thumb.load("file:" + item.song.path + ":" + new File(item.song.path).lastModified(), holder.cover, new Thumb.Loader() {
                @Override
                public Bitmap load() {
                    return Thumb.decode(CoverReader.findCoverBytes(item.song.path), 96);
                }
            });
            View view3 = holder.divider;
            if (i == BatchMatchActivity.this.items.size() - BatchMatchActivity.MATCHING) {
                i2 = 8;
            }
            view3.setVisibility(i2);
            return view2;
        }
    }
}
