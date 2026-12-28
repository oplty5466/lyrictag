package com.xjcheng.musictageditor.glass;

import android.content.Intent;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.MusicApi;
import com.xjcheng.musictageditor.glass.ui.Thumb;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PickerActivity extends BaseActivity {
    public static final String EXTRA_ARTIST = "artist";
    public static final String EXTRA_FIELD = "field";
    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_QUERY = "query";
    public static final String EXTRA_TITLE = "title";
    private static final int MATCH = -1;
    public static final String MODE_COVER = "cover";
    public static final String MODE_FIELD = "field";
    public static final String MODE_INFO = "info";
    public static final String MODE_LYRICS = "lyrics";
    private static final int PAGE = 10;
    private static final int POOL_SIZE = 30;
    public static final String RES_ALBUM = "r_album";
    public static final String RES_ARTIST = "r_artist";
    public static final String RES_COVER_PATH = "r_cover_path";
    public static final String RES_LYRICS = "r_lyrics";
    public static final String RES_TITLE = "r_title";
    public static final String RES_YEAR = "r_year";
    private static final int WRAP = -2;
    private ResultAdapter adapter;
    private TextView footer;
    private EditText queryBox;
    private TextView statusView;
    private String mode = MODE_INFO;
    private String field = "title";
    private final List<MusicApi.Result> results = new ArrayList();
    private final List<MusicApi.Result> pool = new ArrayList();
    private boolean dragArmed = false;
    private float dragStartY = 0.0f;
    private boolean busy = false;
    private int offset = 0;
    private String lastQuery = "";
    private boolean hasMore = true;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String stringExtra = getIntent().getStringExtra(EXTRA_MODE);
        if (MODE_LYRICS.equals(stringExtra) || MODE_COVER.equals(stringExtra) || MODE_INFO.equals(stringExtra) || "field".equals(stringExtra)) {
            this.mode = stringExtra;
        }
        String stringExtra2 = getIntent().getStringExtra("field");
        if (stringExtra2 != null && stringExtra2.length() > 0) {
            this.field = stringExtra2;
        }
        buildUi();
        String stringExtra3 = getIntent().getStringExtra(EXTRA_QUERY);
        if (stringExtra3 != null) {
            this.queryBox.setText(stringExtra3);
        }
        startSearch(stringExtra3, true);
    }

    private String titleOfMode() {
        if (MODE_LYRICS.equals(this.mode)) {
            return "歌词搜索";
        }
        if (MODE_COVER.equals(this.mode)) {
            return "封面搜索";
        }
        if ("field".equals(this.mode)) {
            if ("artist".equals(this.field) || "albumArtist".equals(this.field)) {
                return "搜索艺术家";
            }
            return EditorActivity.EXTRA_ALBUM.equals(this.field) ? "搜索专辑" : "搜索标题";
        }
        return "歌名搜索";
    }

    private String hintOfMode() {
        if (MODE_LYRICS.equals(this.mode)) {
            return "先按歌名 / 歌手搜索，点一条结果获取歌词";
        }
        if (MODE_COVER.equals(this.mode)) {
            return "先按歌名 / 歌手搜索，点一条结果下载专辑封面（带缩略图与分辨率）";
        }
        if ("field".equals(this.mode)) {
            return "albumArtist".equals(this.field) ? "搜索后点一条结果，只填入「专辑艺术家」" : "artist".equals(this.field) ? "搜索后点一条结果，只填入「艺术家」" : EditorActivity.EXTRA_ALBUM.equals(this.field) ? "搜索后点一条结果，只填入「专辑」" : "搜索后点一条结果，只填入「标题」";
        }
        return "输入歌名 / 歌手，搜索在线歌曲信息（标题 · 艺术家 · 专辑 · 年份 · 封面）";
    }

    private void buildUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(0, Ui.statusBarHeight(this), 0, 0);
        linearLayout.addView(Ui.navBar(this, titleOfMode(), "返回", null, null, null), new LinearLayout.LayoutParams(-1, -2));
        View text = Ui.text(this, hintOfMode(), 13.0f, false, Theme.label2(this));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = Ui.dp(this, 20.0f);
        layoutParams.rightMargin = Ui.dp(this, 20.0f);
        linearLayout.addView(text, layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 10.0f), Ui.dp(this, 16.0f), 0);
        EditText fillEdit = Ui.fillEdit(this, "歌名 或 歌手");
        this.queryBox = fillEdit;
        linearLayout2.addView(fillEdit, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView tintButton = Ui.tintButton(this, "搜索");
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.leftMargin = Ui.dp(this, 8.0f);
        tintButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                PickerActivity pickerActivity = PickerActivity.this;
                pickerActivity.startSearch(pickerActivity.queryBox.getText().toString(), true);
            }
        });
        linearLayout2.addView(tintButton, layoutParams2);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        this.statusView = Ui.text(this, "", 13.0f, false, Theme.label2(this));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams3.leftMargin = Ui.dp(this, 20.0f);
        layoutParams3.topMargin = Ui.dp(this, 10.0f);
        linearLayout.addView(this.statusView, layoutParams3);
        ListView listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(0);
        listView.setClipToPadding(false);
        listView.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 10.0f), Ui.dp(this, 16.0f), Ui.dp(this, 40.0f));
        listView.setVerticalScrollBarEnabled(false);
        listView.setSelector(new ColorDrawable(0));
        this.adapter = new ResultAdapter();
        TextView text2 = Ui.text(this, "加载更多", 15.0f, true, Theme.accent(this));
        this.footer = text2;
        text2.setGravity(17);
        this.footer.setPadding(0, Ui.dp(this, 16.0f), 0, Ui.dp(this, 16.0f));
        this.footer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                PickerActivity.this.loadMore();
            }
        });
        listView.addFooterView(this.footer, null, false);
        listView.setAdapter((ListAdapter) this.adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int i, long j) {
                if (i < 0 || i >= PickerActivity.this.results.size()) {
                    return;
                }
                PickerActivity pickerActivity = PickerActivity.this;
                pickerActivity.onPick((MusicApi.Result) pickerActivity.results.get(i));
            }
        });
        listView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent motionEvent) {
                if (PickerActivity.this.busy || PickerActivity.this.results.isEmpty()) {
                    return false;
                }
                int action = motionEvent.getActionMasked();
                if (action == 0) {
                    PickerActivity.this.dragStartY = motionEvent.getRawY();
                    PickerActivity.this.dragArmed = false;
                    return false;
                }
                boolean atBottom = listView.getLastVisiblePosition() >= PickerActivity.this.adapter.getCount() - 1;
                if (!PickerActivity.this.hasMore) {
                    return false;
                }
                if (action == 2) {
                    float dy = PickerActivity.this.dragStartY - motionEvent.getRawY();
                    if (atBottom && dy > Ui.dp(PickerActivity.this, 46.0f)) {
                        if (!PickerActivity.this.dragArmed) {
                            PickerActivity.this.dragArmed = true;
                            PickerActivity.this.footer.setText("松开刷新更多");
                            PickerActivity.this.footer.setTextColor(Theme.accent(PickerActivity.this));
                        }
                    } else if (dy < Ui.dp(PickerActivity.this, 22.0f) && PickerActivity.this.dragArmed) {
                        PickerActivity.this.dragArmed = false;
                        PickerActivity.this.updateFooter();
                    }
                } else if (action == 1 || action == 3) {
                    boolean fire = PickerActivity.this.dragArmed && atBottom;
                    PickerActivity.this.dragArmed = false;
                    if (fire) {
                        PickerActivity.this.loadMore();
                    } else {
                        PickerActivity.this.updateFooter();
                    }
                }
                return false;
            }
        });
        linearLayout.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
    }

    public void updateFooter() {
        if (this.footer == null) {
            return;
        }
        if (this.results.isEmpty()) {
            this.footer.setVisibility(8);
            return;
        }
        this.footer.setVisibility(0);
        if (this.busy) {
            this.footer.setText("加载中…");
            this.footer.setTextColor(Theme.label3(this));
            return;
        }
        if (this.hasMore) {
            this.footer.setText(this.dragArmed ? "松开刷新更多" : "上滑加载更多");
            this.footer.setTextColor(Theme.accent(this));
        } else {
            this.footer.setText("没有更多了");
            this.footer.setTextColor(Theme.label3(this));
        }
    }

    public void startSearch(String str, boolean z) {
        if (this.busy) {
            return;
        }
        if (!Net.require(this)) {
            return;
        }
        if (str == null || str.trim().isEmpty()) {
            this.statusView.setText("请输入歌名或歌手");
            return;
        }
        this.busy = true;
        this.lastQuery = str.trim();
        this.offset = 0;
        this.hasMore = true;
        this.dragArmed = false;
        this.statusView.setText("正在搜索");
        this.results.clear();
        this.pool.clear();
        this.adapter.notifyDataSetChanged();
        updateFooter();
        final int fetchLimit = POOL_SIZE;
        new Thread(new Runnable() {
            @Override
            public void run() {
                PickerActivity pickerActivity = PickerActivity.this;
                final List<MusicApi.Result> searched = MODE_COVER.equals(pickerActivity.mode) ? MusicApi.searchAllForCover(pickerActivity, pickerActivity.lastQuery, 0, fetchLimit) : MODE_LYRICS.equals(pickerActivity.mode) ? MusicApi.searchAllForLyrics(pickerActivity, pickerActivity.lastQuery, 0, fetchLimit) : MusicApi.searchAll(pickerActivity, pickerActivity.lastQuery, 0, fetchLimit);
                PickerActivity.this.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        PickerActivity.this.busy = false;
                        PickerActivity.this.results.clear();
                        PickerActivity.this.pool.clear();
                        if (searched != null) {
                            PickerActivity.this.pool.addAll(searched);
                        }
                        int show = Math.min(PickerActivity.PAGE, PickerActivity.this.pool.size());
                        for (int k = 0; k < show; k++) {
                            PickerActivity.this.results.add(PickerActivity.this.pool.get(k));
                        }
                        PickerActivity.this.offset = PickerActivity.this.pool.size();
                        PickerActivity.this.hasMore = PickerActivity.this.pool.size() > PickerActivity.this.results.size();
                        PickerActivity.this.adapter.notifyDataSetChanged();
                        PickerActivity.this.updateFooter();
                        if (PickerActivity.this.pool.isEmpty()) {
                            PickerActivity.this.statusView.setText("没有找到结果，换个关键词试试（或检查网络）");
                        } else {
                            PickerActivity.this.statusView.setText("已显示 " + PickerActivity.this.results.size() + " / 共 " + PickerActivity.this.pool.size() + " 条 · 点击一条应用" + (PickerActivity.this.hasMore ? " · 上滑加载更多" : ""));
                        }
                    }
                });
            }
        }).start();
    }

    public int appendDedup(List<MusicApi.Result> list) {
        int i = 0;
        for (MusicApi.Result result : list) {
            Iterator<MusicApi.Result> it = this.results.iterator();
            while (true) {
                if (it.hasNext()) {
                    MusicApi.Result next = it.next();
                    if (!safeEq(next.title, result.title) || !safeEq(next.artist, result.artist) || !safeEq(next.album, result.album) || !safeEq(next.source, result.source)) {
                    }
                } else {
                    this.results.add(result);
                    i++;
                    break;
                }
            }
        }
        if (i > 0) {
            this.offset = this.results.size();
            this.adapter.notifyDataSetChanged();
        }
        return i;
    }

    private static boolean safeEq(String str, String str2) {
        if (str == null) {
            str = "";
        }
        if (str2 == null) {
            str2 = "";
        }
        return str.equals(str2);
    }

    public void loadMore() {
        if (this.busy) {
            return;
        }
        if (!this.hasMore) {
            Ui.toast(this, "已经到底了");
            return;
        }
        if (this.lastQuery.isEmpty()) {
            return;
        }
        if (this.results.size() < this.pool.size()) {
            int from = this.results.size();
            int to = Math.min(this.pool.size(), from + PAGE);
            for (int k = from; k < to; k++) {
                this.results.add(this.pool.get(k));
            }
            this.adapter.notifyDataSetChanged();
            this.hasMore = true;
            this.updateFooter();
            this.statusView.setText("已显示 " + this.results.size() + " / 共 " + Math.max(this.pool.size(), this.results.size()) + " 条 · 点击一条应用 · 上滑刷新更多");
            return;
        }
        if (!Net.require(this)) {
            return;
        }
        this.busy = true;
        this.updateFooter();
        final int pageOffset = this.pool.size();
        new Thread(new Runnable() {
            @Override
            public void run() {
                PickerActivity pickerActivity = PickerActivity.this;
                final List<MusicApi.Result> searched = MODE_COVER.equals(pickerActivity.mode) ? MusicApi.searchAllForCover(pickerActivity, pickerActivity.lastQuery, pageOffset, PickerActivity.PAGE) : MODE_LYRICS.equals(pickerActivity.mode) ? MusicApi.searchAllForLyrics(pickerActivity, pickerActivity.lastQuery, pageOffset, PickerActivity.PAGE) : MusicApi.searchAll(pickerActivity, pickerActivity.lastQuery, pageOffset, PickerActivity.PAGE);
                PickerActivity.this.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        PickerActivity.this.busy = false;
                        int added = searched == null ? 0 : PickerActivity.this.appendDedup(searched);
                        if (added > 0) {
                            for (MusicApi.Result r : searched) {
                                boolean dup = false;
                                for (MusicApi.Result p : PickerActivity.this.pool) {
                                    if (safeEq(p.title, r.title) && safeEq(p.artist, r.artist) && safeEq(p.source, r.source)) {
                                        dup = true;
                                        break;
                                    }
                                }
                                if (!dup) {
                                    PickerActivity.this.pool.add(r);
                                }
                            }
                            PickerActivity.this.hasMore = added >= PickerActivity.PAGE;
                            PickerActivity.this.statusView.setText("共 " + PickerActivity.this.results.size() + " 条结果 · 点击一条应用" + (PickerActivity.this.hasMore ? " · 上滑加载更多" : " · 没有更多了"));
                        } else {
                            PickerActivity.this.hasMore = false;
                            PickerActivity.this.statusView.setText("共 " + PickerActivity.this.results.size() + " 条结果 · 没有更多了");
                        }
                        PickerActivity.this.updateFooter();
                    }
                });
            }
        }).start();
    }

    private static Intent putMeta(Intent intent, MusicApi.Result result) {
        if (intent != null && result != null) {
            if (result.title != null) intent.putExtra(RES_TITLE, result.title);
            if (result.artist != null) intent.putExtra(RES_ARTIST, result.artist);
            if (result.album != null) intent.putExtra(RES_ALBUM, result.album);
            if (result.year != null) intent.putExtra(RES_YEAR, result.year);
        }
        return intent;
    }

    public void onPick(final MusicApi.Result result) {
        if ("field".equals(this.mode)) {
            Intent intent = new Intent();
            if ("artist".equals(this.field) || "albumArtist".equals(this.field)) {
                intent.putExtra(RES_ARTIST, result.artist);
            } else if (EditorActivity.EXTRA_ALBUM.equals(this.field)) {
                intent.putExtra(RES_ALBUM, result.album);
            } else {
                intent.putExtra(RES_TITLE, result.title);
            }
            setResult(-1, intent);
            finish();
            return;
        }
        if (MODE_INFO.equals(this.mode)) {
            this.statusView.setText("正在获取封面");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final String downloadCoverToCache = MusicApi.downloadCoverToCache(PickerActivity.this.getCacheDir(), result);
                    PickerActivity.this.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Intent intent2 = new Intent();
                            intent2.putExtra(PickerActivity.RES_TITLE, result.title);
                            intent2.putExtra(PickerActivity.RES_ARTIST, result.artist);
                            intent2.putExtra(PickerActivity.RES_ALBUM, result.album);
                            intent2.putExtra(PickerActivity.RES_YEAR, result.year);
                            String str = downloadCoverToCache;
                            if (str != null) {
                                intent2.putExtra(PickerActivity.RES_COVER_PATH, str);
                            }
                            PickerActivity.this.setResult(-1, intent2);
                            PickerActivity.this.finish();
                        }
                    });
                }
            }).start();
            return;
        }
        if (MODE_LYRICS.equals(this.mode)) {
            this.statusView.setText("正在获取歌词");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final String fetchLyrics = MusicApi.fetchLyrics(result);
                    PickerActivity.this.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String str = fetchLyrics;
                            if (str == null || str.trim().isEmpty()) {
                                PickerActivity.this.statusView.setText("这条结果没有找到歌词，换一条再试");
                                return;
                            }
                            Intent intent2 = new Intent();
                            intent2.putExtra(PickerActivity.RES_LYRICS, fetchLyrics);
                            putMeta(intent2, result);
                            PickerActivity.this.setResult(-1, intent2);
                            PickerActivity.this.finish();
                        }
                    });
                }
            }).start();
        } else if (MODE_COVER.equals(this.mode)) {
            if (result.coverUrl == null || result.coverUrl.isEmpty()) {
                this.statusView.setText("这条结果没有封面链接，换一条再试");
            } else {
                this.statusView.setText("正在下载封面");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        final String downloadCoverToCache = MusicApi.downloadCoverToCache(PickerActivity.this.getCacheDir(), result);
                        PickerActivity.this.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (downloadCoverToCache == null) {
                                    PickerActivity.this.statusView.setText("封面下载失败，换一条再试");
                                    return;
                                }
                                Intent intent2 = new Intent();
                                intent2.putExtra(PickerActivity.RES_COVER_PATH, downloadCoverToCache);
                                putMeta(intent2, result);
                                PickerActivity.this.setResult(-1, intent2);
                                PickerActivity.this.finish();
                            }
                        });
                    }
                }).start();
            }
        }
    }

    private class ResultAdapter extends BaseAdapter {
        @Override
        public long getItemId(int i) {
            return i;
        }

        private ResultAdapter() {
        }

        class Holder {
            View divider;
            ImageView glyph;
            TextView meta;
            TextView sub;
            ImageView thumb;
            TextView title;

            Holder() {
            }
        }

        @Override
        public int getCount() {
            return PickerActivity.this.results.size();
        }

        @Override
        public Object getItem(int i) {
            return PickerActivity.this.results.get(i);
        }

        @Override

        public View getView(int i, View view, ViewGroup viewGroup) {
            Holder holder;
            View view2;
            String str;
            StringBuilder sb;
            String str2;
            int i2;
            int i3 = PickerActivity.MODE_COVER.equals(PickerActivity.this.mode) ? 84 : 46;
            String str3 = "";
            if (view == null) {
                LinearLayout linearLayout = new LinearLayout(PickerActivity.this);
                linearLayout.setOrientation(1);
                LinearLayout linearLayout2 = new LinearLayout(PickerActivity.this);
                linearLayout2.setOrientation(0);
                linearLayout2.setGravity(16);
                linearLayout2.setPadding(Ui.dp(PickerActivity.this, 10.0f), Ui.dp(PickerActivity.this, 10.0f), Ui.dp(PickerActivity.this, 14.0f), Ui.dp(PickerActivity.this, 10.0f));
                holder = new Holder();
                FrameLayout frameLayout = new FrameLayout(PickerActivity.this);
                float f = i3;
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(PickerActivity.this, f), Ui.dp(PickerActivity.this, f));
                layoutParams.rightMargin = Ui.dp(PickerActivity.this, 12.0f);
                frameLayout.setLayoutParams(layoutParams);
                PickerActivity pickerActivity = PickerActivity.this;
                frameLayout.setBackground(Ui.roundBg(pickerActivity, Theme.fill(pickerActivity), 8.0f));
                PickerActivity pickerActivity2 = PickerActivity.this;
                ImageView icon = Ui.icon(pickerActivity2, R.drawable.ic_music, Theme.label3(pickerActivity2), 20);
                frameLayout.addView(icon, new FrameLayout.LayoutParams(Ui.dp(PickerActivity.this, 20.0f), Ui.dp(PickerActivity.this, 20.0f), 17));
                ImageView imageView = new ImageView(PickerActivity.this);
                imageView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                Ui.roundedImage(imageView, Ui.dp(PickerActivity.this, 8.0f));
                frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
                linearLayout2.addView(frameLayout);
                holder.thumb = imageView;
                holder.glyph = icon;
                LinearLayout linearLayout3 = new LinearLayout(PickerActivity.this);
                linearLayout3.setOrientation(1);
                linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
                PickerActivity pickerActivity3 = PickerActivity.this;
                holder.title = Ui.text(pickerActivity3, "", 15.5f, true, Theme.label(pickerActivity3));
                holder.title.setSingleLine(true);
                holder.title.setEllipsize(TextUtils.TruncateAt.END);
                linearLayout3.addView(holder.title, new LinearLayout.LayoutParams(-1, -2));
                PickerActivity pickerActivity4 = PickerActivity.this;
                holder.sub = Ui.text(pickerActivity4, "", 13.0f, false, Theme.label2(pickerActivity4));
                holder.sub.setSingleLine(true);
                holder.sub.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams2.topMargin = Ui.dp(PickerActivity.this, 2.0f);
                linearLayout3.addView(holder.sub, layoutParams2);
                PickerActivity pickerActivity5 = PickerActivity.this;
                holder.meta = Ui.text(pickerActivity5, "", 12.0f, false, Theme.label3(pickerActivity5));
                holder.meta.setSingleLine(true);
                holder.meta.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams3.topMargin = Ui.dp(PickerActivity.this, 3.0f);
                linearLayout3.addView(holder.meta, layoutParams3);
                linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                holder.divider = new View(PickerActivity.this);
                holder.divider.setBackgroundColor(Theme.sep(PickerActivity.this));
                LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, 1);
                layoutParams4.leftMargin = Ui.dp(PickerActivity.this, i3 + 22);
                linearLayout.addView(holder.divider, layoutParams4);
                linearLayout.setTag(holder);
                view2 = linearLayout;
            } else {
                holder = (Holder) view.getTag();
                view2 = view;
            }
            MusicApi.Result result = (MusicApi.Result) PickerActivity.this.results.get(i);
            int size = PickerActivity.this.results.size();
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setColor(Theme.card(PickerActivity.this));
            float dp = Ui.dp(PickerActivity.this, 14.0f);
            if (size == 1) {
                gradientDrawable.setCornerRadius(dp);
            } else if (i == 0) {
                gradientDrawable.setCornerRadii(new float[]{dp, dp, dp, dp, 0.0f, 0.0f, 0.0f, 0.0f});
            } else if (i == size - 1) {
                gradientDrawable.setCornerRadii(new float[]{0.0f, 0.0f, 0.0f, 0.0f, dp, dp, dp, dp});
            } else {
                gradientDrawable.setCornerRadius(0.0f);
            }
            view2.setBackground(gradientDrawable);
            Ui.touchPress(view2);
            holder.divider.setVisibility(i == size - 1 ? 8 : 0);
            holder.title.setText((result.title == null || result.title.isEmpty()) ? "（无标题）" : result.title);
            String artistText = result.artist != null ? result.artist : "";
            String albumText = result.album != null ? result.album : "";
            TextView textView = holder.sub;
            StringBuilder sb2 = new StringBuilder();
            sb2.append(artistText);
            if (!albumText.isEmpty()) {
                sb2.append(" · ");
                sb2.append(albumText);
            }
            textView.setText(sb2.toString());
            StringBuilder meta = new StringBuilder();
            if (result.year != null && !result.year.isEmpty()) {
                meta.append(result.year);
            }
            if (PickerActivity.MODE_COVER.equals(PickerActivity.this.mode)) {
                String resolutionLabel = MusicApi.resolutionLabel(result.coverUrl);
                if (resolutionLabel.length() > 0) {
                    if (meta.length() > 0) {
                        meta.append(" · ");
                    }
                    meta.append(resolutionLabel);
                }
            }
            if (meta.length() > 0) {
                meta.append(" · ");
            }
            meta.append("来源：");
            if ("netease".equals(result.source)) {
                meta.append("网易云音乐");
            } else if ("qq".equals(result.source)) {
                meta.append("QQ 音乐");
            } else if ("kugou".equals(result.source)) {
                meta.append("酷狗音乐");
            } else {
                meta.append("iTunes");
            }
            holder.meta.setText(meta.toString());
            holder.glyph.setImageResource(PickerActivity.MODE_LYRICS.equals(PickerActivity.this.mode) ? R.drawable.ic_lyrics : R.drawable.ic_music);
            holder.glyph.setColorFilter(Theme.label3(PickerActivity.this), PorterDuff.Mode.SRC_IN);
            String coverUrl = result.coverUrl;
            int px = PickerActivity.MODE_COVER.equals(PickerActivity.this.mode) ? 240 : 160;
            if (coverUrl != null && coverUrl.contains("music.126.net")) {
                coverUrl = coverUrl + (coverUrl.contains("?") ? "&" : "?") + "param=" + px + "y" + px;
            }
            if (coverUrl == null || coverUrl.isEmpty()) {
                holder.thumb.setTag(null);
                holder.thumb.setImageDrawable(null);
            } else {
                Thumb.loadUrl(holder.thumb, coverUrl);
            }
            return view2;
        }
    }
}
