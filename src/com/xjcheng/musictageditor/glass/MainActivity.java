package com.xjcheng.musictageditor.glass;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.DailyQuote;
import com.xjcheng.musictageditor.glass.Guard;
import com.xjcheng.musictageditor.glass.data.CoverReader;
import com.xjcheng.musictageditor.glass.data.MusicScanner;
import com.xjcheng.musictageditor.glass.data.Song;
import com.xjcheng.musictageditor.glass.ui.BlurUtil;
import com.xjcheng.musictageditor.glass.ui.FocusDrawable;
import com.xjcheng.musictageditor.glass.ui.GlassDrawable;
import com.xjcheng.musictageditor.glass.ui.Spinner;
import com.xjcheng.musictageditor.glass.ui.Thumb;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends BaseActivity {
    private static final int MATCH = -1;
    private static final String NONE_KEY = "\u0000";
    private static final int REQ_BATCH_EDIT = 2004;
    private static final int REQ_BATCH_FIX = 2005;
    private static final int REQ_BATCH_MATCH = 2002;
    private static final int REQ_BATCH_REPLACE = 2003;
    private static final int REQ_EDITOR = 2001;
    private static final int REQ_FILE_NAME = 2006;
    private static final int REQ_SETTINGS = 2010;
    private static final int REQ_STORAGE = 1001;
    private static final int TAB_ALBUMS = 1;
    private static final int TAB_ARTISTS = 2;
    private static final int TAB_FOLDERS = 3;
    private static final String[] TAB_NAMES = {"歌曲", "专辑", "艺术家", "文件夹"};
    private static final int TAB_SONGS = 0;
    private static final int WRAP = -2;
    private MainAdapter adapter;
    private LinearLayout bottomBar;
    private TextView deleteBtn;
    private FrameLayout emptyWrap;
    private LinearLayout fab;
    private TextView filterChip;
    private LinearLayout filterRow;
    private View lastHeaderButton;
    private ListView list;
    private TextView nextBtn;
    private LinearLayout pageRoot;
    private View pressedRow;
    private TextView quoteFromView;
    private TextView quoteView;
    private ValueAnimator refreshAnim;
    private LinearLayout refreshBox;
    private Spinner refreshSpinner;
    private TextView refreshText;
    private EditText searchBox;
    private LinearLayout segBar;
    private TextView selCount;
    private TextView selectAllBtn;
    private final List<Song> all = new ArrayList();
    private final List<Song> shown = new ArrayList();
    private final List<Group> groups = new ArrayList();
    private final LinkedHashSet<String> selected = new LinkedHashSet<>();
    private boolean selecting = false;
    private boolean loading = false;
    private boolean initialScanNeeded = false;
    private boolean rowLaunching = false;
    private boolean permissionDialogShowing = false;
    private boolean permissionRequestInFlight = false;
    private boolean pendingReload = false;
    private int filteredCount = TAB_SONGS;
    private int tab = TAB_SONGS;
    private String albumFilter = "";
    private String artistFilter = "";
    private String folderFilter = "";
    private final TextView[] tabViews = new TextView[4];
    private int refreshHeight = TAB_SONGS;
    private int refreshThreshold = 56;
    private int refreshMax = 76;
    private boolean pulling = false;
    private boolean canPull = false;
    private float pullStartY = 0.0f;
    private boolean refreshActive = false;
    private boolean refreshNeedsDiff = false;
    private float pullRaw = 0.0f;
    private boolean guardBlocked = false;
    private boolean noticeChecked = false;
    private final Set<String> editedPaths = new HashSet();

    private static class Group {
        String coverPath;
        String key;
        String sub;
        String title;

        private Group() {
            this.key = "";
            this.title = "";
            this.sub = "";
            this.coverPath = "";
        }
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.refreshThreshold = Ui.dp(this, 62.0f);
        this.refreshMax = Ui.dp(this, 108.0f);
        Guard.Result check = Guard.check(this);
        if (!check.ok) {
            this.guardBlocked = true;
            buildUi();
            this.pageRoot.setAlpha(1.0f);
            showRuntimeGuard(check);
            return;
        }
        buildUi();
        this.initialScanNeeded = loadCachedSongs();
        applyFilter(false);
        this.pageRoot.setAlpha(0.0f);
        this.pageRoot.setTranslationY(Ui.dp(this, 14.0f));
        this.pageRoot.animate().alpha(1.0f).translationY(0.0f).setDuration(300L).setInterpolator(new DecelerateInterpolator()).start();
        this.fab.setScaleX(0.6f);
        this.fab.setScaleY(0.6f);
        this.fab.setAlpha(0.0f);
        this.fab.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setStartDelay(200L).setDuration(320L).setInterpolator(new OvershootInterpolator(1.4f)).start();
    }

    private LinearLayout.LayoutParams headerBtnLp() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 42.0f), Ui.dp(this, 42.0f));
        layoutParams.leftMargin = Ui.dp(this, 8.0f);
        return layoutParams;
    }

    private ImageView circleIcon(int i, final Runnable runnable) {
        ImageView icon = Ui.icon(this, i, Theme.accent(this), 22);
        icon.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f));
        icon.setBackground(Ui.roundBg(this, Theme.fill(this), 21.0f));
        icon.setClickable(true);
        Ui.touchScale(icon);
        icon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                view.animate().cancel();
                view.animate().translationY(Ui.dp(MainActivity.this, 2.4f)).scaleX(0.9f).scaleY(0.9f).alpha(0.86f).setDuration(55L).setInterpolator(new DecelerateInterpolator()).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        view.animate().translationY(0.0f).scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setDuration(180L).setInterpolator(new OvershootInterpolator(2.8f)).start();
                        MainActivity.this.lastHeaderButton = view;
                        runnable.run();
                    }
                }).start();
            }
        });
        return icon;
    }

    private void buildUi() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Theme.bg(this));
        LinearLayout linearLayout = new LinearLayout(this);
        this.pageRoot = linearLayout;
        linearLayout.setOrientation(1);
        linearLayout.setPadding(TAB_SONGS, Ui.statusBarHeight(this), TAB_SONGS, TAB_SONGS);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(TAB_SONGS);
        linearLayout2.setGravity(16);
        linearLayout2.setPadding(Ui.dp(this, 18.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 4.0f));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(TAB_SONGS, Ui.dp(this, 2.0f), Ui.dp(this, 8.0f), TAB_SONGS);
        linearLayout3.addView(Ui.text(this, "每日一言", 12.5f, true, Theme.accent(this)));
        this.quoteView = Ui.text(this, "正在获取今日一言…", 15.0f, true, Theme.label(this));
        this.quoteView.setMaxLines(2);
        this.quoteView.setEllipsize(TextUtils.TruncateAt.END);
        this.quoteView.setLineSpacing(Ui.dp(this, 2.0f), 1.15f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 4.0f);
        linearLayout3.addView(this.quoteView, layoutParams);
        this.quoteFromView = Ui.text(this, "", 12.0f, false, Theme.label2(this));
        this.quoteFromView.setMaxLines(1);
        this.quoteFromView.setEllipsize(TextUtils.TruncateAt.END);
        this.quoteFromView.setVisibility(8);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 3.0f);
        linearLayout3.addView(this.quoteFromView, layoutParams2);
        linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(TAB_SONGS, -2, 1.0f));
        View circleIcon = circleIcon(R.drawable.ic_download, new Runnable() {
            @Override
            public void run() {
                TransitionHelper.open(MainActivity.this, MainActivity.this.lastHeaderButton, new Intent(MainActivity.this, (Class<?>) DownloadActivity.class));
            }
        });
        linearLayout2.addView(circleIcon, headerBtnLp());
        this.lastHeaderButton = circleIcon;
        linearLayout2.addView(circleIcon(R.drawable.ic_refresh, new Runnable() {
            @Override
            public void run() {
                MainActivity.this.startRefreshIndicator();
            }
        }), headerBtnLp());
        linearLayout2.addView(circleIcon(R.drawable.ic_settings, new Runnable() {
            @Override
            public void run() {
                TransitionHelper.openForResult(MainActivity.this, MainActivity.this.lastHeaderButton, new Intent(MainActivity.this, (Class<?>) SettingsActivity.class), MainActivity.REQ_SETTINGS);
            }
        }), headerBtnLp());
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(TAB_SONGS);
        linearLayout4.setGravity(16);
        FocusDrawable searchFocus = new FocusDrawable(this, 25.0f, false);
        linearLayout4.setBackground(searchFocus);
        linearLayout4.setPadding(Ui.dp(this, 16.0f), TAB_SONGS, Ui.dp(this, 12.0f), TAB_SONGS);
        linearLayout4.addView(Ui.icon(this, R.drawable.ic_search, Theme.label2(this), 20));
        EditText editText = new EditText(this);
        this.searchBox = editText;
        Ui.bindFocusEffect(editText, searchFocus);
        editText.setHint(Loc.t("搜索歌曲、艺术家、专辑或路径"));
        this.searchBox.setHintTextColor(Theme.label3(this));
        this.searchBox.setTextColor(Theme.label(this));
        this.searchBox.setTextSize(2, 15.0f);
        this.searchBox.setBackground(null);
        this.searchBox.setSingleLine(true);
        this.searchBox.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), TAB_SONGS, Ui.dp(this, 12.0f));
        this.searchBox.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                MainActivity.this.applyFilter(false);
            }
        });
        linearLayout4.addView(this.searchBox, new LinearLayout.LayoutParams(TAB_SONGS, -2, 1.0f));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, Ui.dp(this, 50.0f));
        layoutParams3.leftMargin = Ui.dp(this, 18.0f);
        layoutParams3.rightMargin = Ui.dp(this, 18.0f);
        layoutParams3.topMargin = Ui.dp(this, 14.0f);
        linearLayout.addView(linearLayout4, layoutParams3);
        LinearLayout linearLayout5 = new LinearLayout(this);
        this.segBar = linearLayout5;
        linearLayout5.setOrientation(TAB_SONGS);
        this.segBar.setBackground(null);
        this.segBar.setPadding(TAB_SONGS, TAB_SONGS, TAB_SONGS, TAB_SONGS);
        for (int i = TAB_SONGS; i < 4; i++) {
            final int tabIndex = i;
            TextView text = Ui.text(this, TAB_NAMES[i], 14.5f, false, Theme.label2(this));
            text.setGravity(17);
            text.setPadding(TAB_SONGS, Ui.dp(this, 10.0f), TAB_SONGS, Ui.dp(this, 10.0f));
            text.setSingleLine(true);
            Ui.touchPress(text);
            text.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (MainActivity.this.tab != tabIndex) {
                        if (MainActivity.this.selecting) {
                            MainActivity.this.exitSelection();
                        }
                        MainActivity.this.clearGroupFilters();
                        MainActivity.this.tab = tabIndex;
                        MainActivity.this.updateTabStyles();
                        view.animate().cancel();
                        view.setScaleX(0.9f);
                        view.setScaleY(0.9f);
                        view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(240L).setInterpolator(new OvershootInterpolator(1.8f)).start();
                        MainActivity.this.applyFilter(true);
                        if (tabIndex == 0) {
                            MainActivity.this.list.setSelection(MainActivity.TAB_SONGS);
                        }
                    }
                }
            });
            this.tabViews[i] = text;
            this.segBar.addView(text, new LinearLayout.LayoutParams(TAB_SONGS, -2, 1.0f));
        }
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.leftMargin = Ui.dp(this, 14.0f);
        layoutParams4.rightMargin = Ui.dp(this, 14.0f);
        layoutParams4.topMargin = Ui.dp(this, 10.0f);
        linearLayout.addView(this.segBar, layoutParams4);
        updateTabStyles();
        LinearLayout linearLayout6 = new LinearLayout(this);
        this.filterRow = linearLayout6;
        linearLayout6.setOrientation(TAB_SONGS);
        TextView chip = Ui.chip(this, "", true);
        this.filterChip = chip;
        chip.setEllipsize(TextUtils.TruncateAt.END);
        this.filterChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.clearGroupFilters();
                MainActivity.this.applyFilter(true);
            }
        });
        this.filterRow.addView(this.filterChip);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams5.leftMargin = Ui.dp(this, 18.0f);
        layoutParams5.rightMargin = Ui.dp(this, 18.0f);
        layoutParams5.topMargin = Ui.dp(this, 8.0f);
        this.filterRow.setVisibility(8);
        linearLayout.addView(this.filterRow, layoutParams5);
        LinearLayout linearLayout7 = new LinearLayout(this);
        this.refreshBox = linearLayout7;
        linearLayout7.setOrientation(1);
        this.refreshBox.setGravity(81);
        this.refreshBox.setClipChildren(false);
        this.refreshBox.setAlpha(0.0f);
        Spinner spinner = new Spinner(this);
        this.refreshSpinner = spinner;
        this.refreshBox.addView(spinner, new LinearLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f)));
        this.refreshText = Ui.text(this, "下拉刷新", 13.5f, false, Theme.label2(this));
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams6.topMargin = Ui.dp(this, 4.0f);
        this.refreshBox.addView(this.refreshText, layoutParams6);
        linearLayout.addView(this.refreshBox, new LinearLayout.LayoutParams(-1, TAB_SONGS));
        ListView listView = new ListView(this);
        this.list = listView;
        listView.setDivider(null);
        this.list.setDividerHeight(Ui.dp(this, 6.0f));
        this.list.setClipToPadding(false);
        this.list.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 120.0f));
        this.list.setVerticalScrollBarEnabled(false);
        this.list.setOverScrollMode(2);
        this.list.setSelector(new ColorDrawable(TAB_SONGS));
        MainAdapter mainAdapter = new MainAdapter();
        this.adapter = mainAdapter;
        this.list.setAdapter((ListAdapter) mainAdapter);
        this.list.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent motionEvent) {
                return MainActivity.this.onListTouch(motionEvent);
            }
        });
        this.list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, final View view, int i2, long j) {
                if (MainActivity.this.tab == 0) {
                    if (i2 >= 0 && i2 < MainActivity.this.shown.size()) {
                        final Song song = (Song) MainActivity.this.shown.get(i2);
                        if (MainActivity.this.selecting) {
                            if (MainActivity.this.selected.contains(song.path)) {
                                MainActivity.this.selected.remove(song.path);
                            } else {
                                MainActivity.this.selected.add(song.path);
                            }
                            MainActivity.this.adapter.notifyDataSetChanged();
                            MainActivity.this.updateSelBar();
                            if (MainActivity.this.selected.isEmpty()) {
                                MainActivity.this.updateSelBar();
                                return;
                            }
                            return;
                        }
                        if (!MainActivity.this.rowLaunching) {
                            if (MainActivity.this.pressedRow != view) {
                                MainActivity.this.sinkRow(view);
                            }
                            MainActivity.this.pressedRow = null;
                            MainActivity.this.rowLaunching = true;
                            view.animate().cancel();
                            view.animate().scaleX(1.025f).scaleY(1.025f).translationY(0.0f).alpha(1.0f).setDuration(110L).setInterpolator(new OvershootInterpolator(2.6f)).withEndAction(new Runnable() {
                                @Override
                                public void run() {
                                    view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(80L).start();
                                }
                            }).start();
                            MainActivity.this.list.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    MainActivity.this.rowLaunching = false;
                                    if (!MainActivity.this.isFinishing()) {
                                        MainActivity.this.openSong(song, view);
                                    }
                                }
                            }, 105L);
                            return;
                        }
                        return;
                    }
                    return;
                }
                if (i2 >= 0 && i2 < MainActivity.this.groups.size()) {
                    Group group = (Group) MainActivity.this.groups.get(i2);
                    if (MainActivity.this.tab != 1) {
                        if (MainActivity.this.tab == 2) {
                            MainActivity.this.artistFilter = group.key;
                        } else {
                            MainActivity.this.folderFilter = group.key;
                        }
                    } else {
                        MainActivity.this.albumFilter = group.key;
                    }
                    MainActivity.this.tab = MainActivity.TAB_SONGS;
                    if (MainActivity.this.searchBox != null && MainActivity.this.searchBox.length() > 0) {
                        MainActivity.this.searchBox.setText("");
                    }
                    MainActivity.this.updateTabStyles();
                    MainActivity.this.applyFilter(true);
                    MainActivity.this.list.setSelection(MainActivity.TAB_SONGS);
                }
            }
        });
        this.list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> adapterView, View view, int i2, long j) {
                if (MainActivity.this.tab != 0 || i2 < 0 || i2 >= MainActivity.this.shown.size()) {
                    return true;
                }
                if (MainActivity.this.selecting) {
                    MainActivity.this.selected.add(((Song) MainActivity.this.shown.get(i2)).path);
                    MainActivity.this.adapter.notifyDataSetChanged();
                    MainActivity.this.updateSelBar();
                    return true;
                }
                MainActivity mainActivity = MainActivity.this;
                mainActivity.enterSelection((Song) mainActivity.shown.get(i2));
                return true;
            }
        });
        linearLayout.addView(this.list, new LinearLayout.LayoutParams(-1, TAB_SONGS, 1.0f));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
        this.emptyWrap = new FrameLayout(this);
        LinearLayout linearLayout8 = new LinearLayout(this);
        linearLayout8.setOrientation(1);
        linearLayout8.setGravity(1);
        linearLayout8.addView(Ui.icon(this, R.drawable.ic_music, Theme.label3(this), 56));
        TextView text2 = Ui.text(this, "尚未扫描到本地音乐", 18.0f, true, Theme.label(this));
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams7.topMargin = Ui.dp(this, 12.0f);
        linearLayout8.addView(text2, layoutParams7);
        TextView text3 = Ui.text(this, "将读取本机音频文件，并自动过滤铃声、提示音等疑似非音乐的音频", 13.5f, false, Theme.label2(this));
        text3.setGravity(17);
        text3.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams layoutParams8 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams8.topMargin = Ui.dp(this, 8.0f);
        linearLayout8.addView(text3, layoutParams8);
        TextView primaryButton = Ui.primaryButton(this, "扫描本机音乐");
        LinearLayout.LayoutParams layoutParams9 = new LinearLayout.LayoutParams(Ui.dp(this, 200.0f), -2);
        layoutParams9.topMargin = Ui.dp(this, 24.0f);
        primaryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (MainActivity.this.hasAccess()) {
                    MainActivity.this.startRefreshIndicator();
                } else {
                    MainActivity.this.askForAccess();
                }
            }
        });
        linearLayout8.addView(primaryButton, layoutParams9);
        this.emptyWrap.addView(linearLayout8, new FrameLayout.LayoutParams(-2, -2, 17));
        this.emptyWrap.setVisibility(8);
        frameLayout.addView(this.emptyWrap, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout linearLayout9 = new LinearLayout(this);
        this.fab = linearLayout9;
        linearLayout9.setOrientation(TAB_SONGS);
        this.fab.setGravity(16);
        this.fab.setBackground(Ui.roundBg(this, Theme.accent(this), 18.0f));
        this.fab.setElevation(Ui.dp(this, 6.0f));
        this.fab.setPadding(Ui.dp(this, 18.0f), Ui.dp(this, 13.0f), Ui.dp(this, 18.0f), Ui.dp(this, 13.0f));
        this.fab.addView(Ui.icon(this, R.drawable.ic_edit, -1, 18));
        TextView text4 = Ui.text(this, "批量修改", 14.5f, true, -1);
        LinearLayout.LayoutParams layoutParams10 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams10.leftMargin = Ui.dp(this, 8.0f);
        this.fab.addView(text4, layoutParams10);
        this.fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (MainActivity.this.selecting) {
                    return;
                }
                MainActivity.this.enterSelection(null);
            }
        });
        Ui.touchScale(this.fab);
        FrameLayout.LayoutParams layoutParams11 = new FrameLayout.LayoutParams(-2, -2, 8388693);
        layoutParams11.rightMargin = Ui.dp(this, 16.0f);
        layoutParams11.bottomMargin = Ui.dp(this, 24.0f);
        frameLayout.addView(this.fab, layoutParams11);
        LinearLayout linearLayout10 = new LinearLayout(this);
        this.bottomBar = linearLayout10;
        linearLayout10.setOrientation(TAB_SONGS);
        this.bottomBar.setGravity(16);
        this.bottomBar.setBackground(new GlassDrawable(this, Ui.dp(this, 16.0f)));
        this.bottomBar.setElevation(Ui.dp(this, 8.0f));
        this.bottomBar.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f));
        FrameLayout.LayoutParams layoutParams12 = new FrameLayout.LayoutParams(-1, -2, 80);
        layoutParams12.leftMargin = Ui.dp(this, 16.0f);
        layoutParams12.rightMargin = Ui.dp(this, 16.0f);
        layoutParams12.bottomMargin = Ui.dp(this, 24.0f);
        frameLayout.addView(this.bottomBar, layoutParams12);
        TextView text5 = Ui.text(this, "已选 0 首", 14.0f, true, Theme.label(this));
        this.selCount = text5;
        this.bottomBar.addView(text5, new LinearLayout.LayoutParams(TAB_SONGS, -2, 1.0f));
        TextView text6 = Ui.text(this, "全选", 14.0f, false, Theme.accent(this));
        this.selectAllBtn = text6;
        text6.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 8.0f), Ui.dp(this, 8.0f), Ui.dp(this, 8.0f));
        Ui.touchAlpha(this.selectAllBtn);
        this.selectAllBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.toggleSelectAll();
            }
        });
        this.bottomBar.addView(this.selectAllBtn);
        TextView text7 = Ui.text(this, "删除", 14.0f, true, Theme.destructive(this));
        this.deleteBtn = text7;
        text7.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 8.0f), Ui.dp(this, 8.0f), Ui.dp(this, 8.0f));
        Ui.touchAlpha(this.deleteBtn);
        this.deleteBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!MainActivity.this.selected.isEmpty()) {
                    MainActivity.this.confirmDeleteSelected();
                } else {
                    Ui.toast(MainActivity.this, "请先选择需要删除的歌曲");
                }
            }
        });
        this.bottomBar.addView(this.deleteBtn);
        TextView text8 = Ui.text(this, "下一步", 14.0f, true, -1);
        this.nextBtn = text8;
        text8.setGravity(17);
        this.nextBtn.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 9.0f), Ui.dp(this, 16.0f), Ui.dp(this, 9.0f));
        this.nextBtn.setBackground(Ui.roundBg(this, Theme.accent(this), 10.0f));
        this.nextBtn.setClickable(true);
        Ui.touchScale(this.nextBtn);
        this.nextBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!MainActivity.this.selected.isEmpty()) {
                    MainActivity.this.openBatchSheet();
                } else {
                    Ui.toast(MainActivity.this, "请先选择需要处理的歌曲");
                }
            }
        });
        LinearLayout.LayoutParams layoutParams13 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams13.leftMargin = Ui.dp(this, 8.0f);
        this.bottomBar.addView(this.nextBtn, layoutParams13);
        ImageView icon = Ui.icon(this, R.drawable.ic_close, Theme.label2(this), 18);
        icon.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f));
        icon.setClickable(true);
        Ui.touchAlpha(icon);
        icon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.exitSelection();
            }
        });
        LinearLayout.LayoutParams layoutParams14 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams14.leftMargin = Ui.dp(this, 4.0f);
        this.bottomBar.addView(icon, layoutParams14);
        this.bottomBar.setVisibility(8);
        setContentView(frameLayout);
    }

    public boolean onListTouch(MotionEvent motionEvent) {
        int action = motionEvent.getActionMasked();
        if (action == 0) {
            boolean can = !this.refreshActive && !this.loading && !this.selecting && this.list.getFirstVisiblePosition() == 0
                    && (this.list.getChildCount() == 0 || this.list.getChildAt(0).getTop() >= this.list.getPaddingTop() - Ui.dp(this, 2.0f));
            this.canPull = can;
            this.pullStartY = motionEvent.getRawY();
            this.pulling = false;
            if (!this.selecting && !this.refreshActive && this.tab == 0 && !this.rowLaunching) {
                int pos = this.list.pointToPosition((int) motionEvent.getX(), (int) motionEvent.getY());
                View child = pos >= 0 ? this.list.getChildAt(pos - this.list.getFirstVisiblePosition()) : null;
                if (child != null) {
                    sinkRow(child);
                }
            }
        } else if (action == 2) {
            if (this.pressedRow != null && !this.rowLaunching) {
                float moved = Math.abs(motionEvent.getRawY() - this.pullStartY);
                if (moved > Ui.dp(this, 10.0f)) {
                    restoreRow();
                }
            }
            if (this.canPull && !this.refreshActive) {
                float dy = motionEvent.getRawY() - this.pullStartY;
                if (dy > Ui.dp(this, 4.0f)) {
                    if (!this.pulling) {
                        cancelRefreshAnim();
                        this.pulling = true;
                    }
                    this.pullRaw = dy;
                    float factor = this.refreshMax * 0.82f;
                    float elastic = factor * (1.0f - (float) Math.exp(-dy / factor));
                    int h = (int) Math.max(0.0f, Math.min(this.refreshMax, elastic));
                    applyPull(h, 0);
                }
            }
        } else if (action == 1 || action == 3) {
            if (this.pulling) {
                boolean trigger = this.refreshHeight >= this.refreshThreshold && action == 1;
                this.pulling = false;
                if (trigger) {
                    startRefreshIndicator();
                } else {
                    collapseRefresh();
                }
            }
            this.canPull = false;
            if (action == 3) {
                restoreRow();
            }
        }
        return false;
    }
    public void sinkRow(View view) {
        if (view == null) {
            return;
        }
        try {
            restoreRow();
            this.pressedRow = view;
            view.animate().cancel();
            view.animate().scaleX(0.965f).scaleY(0.95f).translationY(Ui.dp(this, 3.0f)).alpha(0.9f).setDuration(55L).setInterpolator(new DecelerateInterpolator()).start();
        } catch (Throwable th) {
        }
    }

    private void restoreRow() {
        View view = this.pressedRow;
        this.pressedRow = null;
        if (view == null) {
            return;
        }
        try {
            view.animate().cancel();
            view.animate().scaleX(1.0f).scaleY(1.0f).translationY(0.0f).alpha(1.0f).setDuration(130L).setInterpolator(new OvershootInterpolator(1.8f)).start();
        } catch (Throwable th) {
        }
    }

    private void cancelRefreshAnim() {
        if (this.refreshAnim != null) {
            this.refreshAnim.cancel();
            this.refreshAnim = null;
        }
    }

    private void applyPull(int i, int i2) {
        setRefreshHeight(i);
        float min = this.refreshThreshold <= 0 ? 0.0f : Math.min(1.0f, i / this.refreshThreshold);
        this.refreshBox.setAlpha(Math.min(1.0f, (1.15f * min) + 0.08f));
        if (i2 == 0) {
            this.refreshSpinner.setPull(min);
            String str = min >= 1.0f ? "松开立即刷新" : min < 0.18f ? "下拉刷新" : "继续下拉，松开刷新";
            if (!str.equals(this.refreshText.getText().toString())) {
                this.refreshText.setText(str);
            }
        }
    }

    public void setRefreshHeight(int i) {
        if (this.refreshHeight == i) {
            return;
        }
        this.refreshHeight = i;
        ViewGroup.LayoutParams layoutParams = this.refreshBox.getLayoutParams();
        layoutParams.height = i;
        this.refreshBox.setLayoutParams(layoutParams);
    }

    private void animateRefreshTo(int i, long j, Interpolator interpolator, final Runnable runnable) {
        cancelRefreshAnim();
        int i2 = this.refreshHeight;
        if (i2 == i) {
            if (runnable != null) {
                runnable.run();
                return;
            }
            return;
        }
        final ValueAnimator ofInt = ValueAnimator.ofInt(i2, i);
        ofInt.setDuration(j);
        if (interpolator != null) {
            ofInt.setInterpolator(interpolator);
        }
        ofInt.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator valueAnimator) {
                MainActivity.this.setRefreshHeight(Math.max(MainActivity.TAB_SONGS, ((Integer) valueAnimator.getAnimatedValue()).intValue()));
                if (MainActivity.this.refreshActive) {
                    MainActivity.this.refreshBox.setAlpha(Math.min(1.0f, (Math.min(1.0f, MainActivity.this.refreshHeight / MainActivity.this.refreshThreshold) * 0.6f) + 0.4f));
                }
            }
        });
        ofInt.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled = false;

            @Override
            public void onAnimationCancel(Animator animator) {
                this.cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animator) {
                if (MainActivity.this.refreshAnim == ofInt) {
                    MainActivity.this.refreshAnim = null;
                }
                if (!this.cancelled && runnable != null) {
                    runnable.run();
                }
            }
        });
        this.refreshAnim = ofInt;
        ofInt.start();
    }

    public void startRefreshIndicator() {
        if (this.refreshActive) {
            return;
        }
        if (this.loading && this.all.isEmpty()) {
            return;
        }
        this.refreshActive = true;
        this.refreshNeedsDiff = !this.all.isEmpty();
        this.refreshBox.setAlpha(1.0f);
        this.refreshSpinner.start();
        this.refreshText.setText("正在刷新…");
        animateRefreshTo(this.refreshThreshold, 260L, new OvershootInterpolator(1.15f), null);
        if (!this.loading) {
            loadSongs(true);
        }
        if (!this.all.isEmpty()) {
            this.refreshBox.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (MainActivity.this.refreshActive) {
                        MainActivity.this.finishRefresh();
                    }
                }
            }, 420L);
        }
    }

    public void collapseRefresh() {
        this.refreshActive = false;
        this.refreshSpinner.stop();
        this.refreshSpinner.setPull(0.0f);
        this.refreshText.setText("下拉刷新");
        animateRefreshTo(TAB_SONGS, 340L, new OvershootInterpolator(1.25f), new Runnable() {
            @Override
            public void run() {
                MainActivity.this.setRefreshHeight(MainActivity.TAB_SONGS);
                MainActivity.this.refreshBox.setAlpha(0.0f);
            }
        });
    }

    public void finishRefresh() {
        if (!this.refreshActive) {
            collapseRefresh();
            return;
        }
        this.refreshSpinner.stop();
        this.refreshSpinner.setPull(0.0f);
        this.refreshText.setText("刷新完成");
        this.refreshBox.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (MainActivity.this.refreshActive) {
                    MainActivity.this.collapseRefresh();
                }
            }
        }, 520L);
    }

    public void showRuntimeGuard(Guard.Result result) {
        this.guardBlocked = true;
        try {
            buildGuardBlock(result);
        } catch (Throwable th) {
        }
    }

    public void buildGuardBlock(final Guard.Result result) {
        final android.view.ViewGroup content = (android.view.ViewGroup) findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        View old = content.findViewWithTag("guard_overlay");
        if (old != null) {
            content.removeView(old);
        }
        final FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setTag("guard_overlay");
        frameLayout.setClickable(true);
        frameLayout.setBackgroundColor(Theme.bg(this));

        final ImageView blurView = new ImageView(this);
        blurView.setScaleType(ImageView.ScaleType.FIT_XY);
        frameLayout.addView(blurView, new FrameLayout.LayoutParams(-1, -1));

        final View scrim = new View(this);
        scrim.setBackgroundColor(Theme.isDark(this) ? 0x3D0B0B0D : 0x33FFFFFF);
        frameLayout.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        linearLayout.setPadding(Ui.dp(this, 22.0f), Ui.statusBarHeight(this) + Ui.dp(this, 24.0f), Ui.dp(this, 22.0f), Ui.dp(this, 24.0f));
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 24.0f), Ui.dp(this, 30.0f), Ui.dp(this, 24.0f), Ui.dp(this, 26.0f));
        ImageView icon = Ui.icon(this, R.drawable.ic_info, Theme.accent(this), 46);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 46.0f), Ui.dp(this, 46.0f));
        layoutParams.bottomMargin = Ui.dp(this, 16.0f);
        card.addView(icon, layoutParams);
        card.addView(Ui.text(this, result.title, 20.0f, true, Theme.label(this)));
        TextView text = Ui.text(this, result.reason, 14.5f, false, Theme.label2(this));
        text.setLineSpacing(Ui.dp(this, 3.0f), 1.35f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 12.0f);
        card.addView(text, layoutParams2);
        TextView primaryButton = Ui.primaryButton(this, "重试");
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, Ui.dp(this, 46.0f));
        layoutParams3.topMargin = Ui.dp(this, 22.0f);
        primaryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Guard.Result check = Guard.check(MainActivity.this);
                if (check.ok) {
                    MainActivity.this.guardBlocked = false;
                    MainActivity.this.recreate();
                } else {
                    MainActivity.this.buildGuardBlock(check);
                }
            }
        });
        card.addView(primaryButton, layoutParams3);
        TextView tintButton = Ui.tintButton(this, "退出应用");
        tintButton.setGravity(17);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, Ui.dp(this, 44.0f));
        layoutParams4.topMargin = Ui.dp(this, 10.0f);
        tintButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.finishAffinity();
            }
        });
        card.addView(tintButton, layoutParams4);
        linearLayout.addView(card, new LinearLayout.LayoutParams(-1, -2));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));

        content.addView(frameLayout, new FrameLayout.LayoutParams(-1, -1));
        frameLayout.post(new Runnable() {
            @Override
            public void run() {
                try {
                    frameLayout.setVisibility(View.INVISIBLE);
                    android.graphics.Bitmap bmp = BlurUtil.captureBlurred(content, 26.0f);
                    frameLayout.setVisibility(View.VISIBLE);
                    if (bmp != null) {
                        blurView.setImageBitmap(bmp);
                    }
                } catch (Throwable ignored) {
                    frameLayout.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    public void updateTabStyles() {
        int accent = (Theme.accent(this) & 16777215) | 520093696;
        int i = TAB_SONGS;
        while (i < 4) {
            TextView textView = this.tabViews[i];
            if (textView != null) {
                boolean z = i == this.tab;
                textView.setTextColor(z ? Theme.accent(this) : Theme.label2(this));
                textView.setTypeface(z ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                textView.setBackground(z ? Ui.roundBg(this, accent, 14.0f) : null);
            }
            i++;
        }
    }

    public void clearGroupFilters() {
        this.albumFilter = "";
        this.artistFilter = "";
        this.folderFilter = "";
    }

    private void updateFabVisibility() {
        LinearLayout linearLayout = this.fab;
        if (linearLayout == null) {
            return;
        }
        linearLayout.setVisibility((this.selecting || this.tab != 0 || this.all.isEmpty()) ? 8 : TAB_SONGS);
    }

    @Override
    protected void onStop() {
        super.onStop();
        saveSongCache();
    }

    private boolean loadCachedSongs() {
        try {
            File file = new File(getFilesDir(), "song_cache.json");
            if (file.isFile() && file.length() > 2) {
                int length = (int) file.length();
                byte[] bArr = new byte[length];
                FileInputStream fileInputStream = new FileInputStream(file);
                int i = TAB_SONGS;
                while (i < length) {
                    int read = fileInputStream.read(bArr, i, length - i);
                    if (read < 0) {
                        break;
                    }
                    i += read;
                }
                fileInputStream.close();
                JSONArray jSONArray = new JSONArray(new String(bArr, "UTF-8"));
                Set<String> hiddenSongs = Prefs.hiddenSongs(this);
                ArrayList arrayList = new ArrayList();
                for (int i2 = TAB_SONGS; i2 < jSONArray.length(); i2++) {
                    JSONObject optJSONObject = jSONArray.optJSONObject(i2);
                    if (optJSONObject != null) {
                        String optString = optJSONObject.optString(EditorActivity.EXTRA_PATH, "");
                        if (optString.length() != 0 && !hiddenSongs.contains(optString)) {
                            Song song = new Song();
                            song.id = optJSONObject.optLong("id", 0L);
                            song.title = optJSONObject.optString("title", "");
                            song.artist = optJSONObject.optString("artist", "");
                            song.album = optJSONObject.optString(EditorActivity.EXTRA_ALBUM, "");
                            song.path = optString;
                            song.duration = optJSONObject.optLong("duration", 0L);
                            song.size = optJSONObject.optLong("size", 0L);
                            song.locked = optJSONObject.optBoolean(EditorActivity.EXTRA_LOCKED, false);
                            song.lockType = optJSONObject.optString("lockType", "");
                            song.readonly = optJSONObject.optBoolean(EditorActivity.EXTRA_READONLY, false);
                            song.format = optJSONObject.optString(EditorActivity.EXTRA_FORMAT, "");
                            song.writable = optJSONObject.optBoolean("writable", false);
                            arrayList.add(song);
                        }
                    }
                }
                if (arrayList.isEmpty()) {
                    return false;
                }
                this.all.clear();
                this.all.addAll(arrayList);
                this.filteredCount = jSONArray.length() - arrayList.size();
                return true;
            }
            return false;
        } catch (Throwable th) {
            return false;
        }
    }
    public void saveSongCache() {
        try {
            synchronized (this.all) {
                if (this.all.isEmpty()) {
                    return;
                }
                ArrayList<Song> arrayList = new ArrayList(this.all);
                JSONArray jSONArray = new JSONArray();
                for (Song song : arrayList) {
                    if (song != null && song.path != null && song.path.length() != 0) {
                        JSONObject jSONObject = new JSONObject();
                        jSONObject.put("id", song.id);
                        jSONObject.put("title", song.title == null ? "" : song.title);
                        jSONObject.put("artist", song.artist == null ? "" : song.artist);
                        jSONObject.put(EditorActivity.EXTRA_ALBUM, song.album == null ? "" : song.album);
                        jSONObject.put(EditorActivity.EXTRA_PATH, song.path);
                        jSONObject.put("duration", song.duration);
                        jSONObject.put("size", song.size);
                        jSONObject.put(EditorActivity.EXTRA_LOCKED, song.locked);
                        jSONObject.put("lockType", song.lockType == null ? "" : song.lockType);
                        jSONObject.put(EditorActivity.EXTRA_READONLY, song.readonly);
                        jSONObject.put(EditorActivity.EXTRA_FORMAT, song.format == null ? "" : song.format);
                        jSONObject.put("writable", song.writable);
                        jSONArray.put(jSONObject);
                    }
                }
                File file = new File(getFilesDir(), "song_cache.json");
                File file2 = new File(getFilesDir(), "song_cache.json.tmp");
                FileOutputStream fileOutputStream = new FileOutputStream(file2);
                fileOutputStream.write(jSONArray.toString().getBytes("UTF-8"));
                fileOutputStream.flush();
                fileOutputStream.close();
                if (file.exists()) {
                    file.delete();
                }
                file2.renameTo(file);
            }
        } catch (Throwable th) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (this.guardBlocked) {
            if (Guard.check(this).ok) {
                this.guardBlocked = false;
                recreate();
                return;
            }
            return;
        }
        if (!hasAccess()) {
            askForAccess();
            return;
        }
        loadDailyQuote();
        UpdateCenter.retryPendingInstall(this);
        if (!this.noticeChecked) {
            this.noticeChecked = true;
            NoticeCenter.maybeShow(this, new Runnable() {
                @Override
                public void run() {
                    UpdateCenter.checkOnLaunch(MainActivity.this);
                    HotUpdateCenter.checkOnLaunch(MainActivity.this);
                }
            });
        }
        if (this.loading) {
            return;
        }
        if (this.all.isEmpty() || this.pendingReload || this.initialScanNeeded) {
            this.pendingReload = false;
            this.initialScanNeeded = false;
            loadSongs(false);
        }
    }

    @Override
    protected void onActivityResult(int i, int i2, Intent intent) {
        String stringExtra;
        super.onActivityResult(i, i2, intent);
        if (i == REQ_EDITOR || i == REQ_BATCH_MATCH || i == REQ_BATCH_REPLACE || i == REQ_BATCH_EDIT || i == REQ_BATCH_FIX || i == REQ_FILE_NAME || i == REQ_SETTINGS) {
            this.pendingReload = true;
            if (i == REQ_EDITOR && intent != null && (stringExtra = intent.getStringExtra(EditorActivity.EXTRA_PATH)) != null && stringExtra.length() > 0) {
                this.editedPaths.add(stringExtra);
            }
        }
    }

    public boolean hasAccess() {
        return KeyPermissions.hasAll(this);
    }

    /** 每次回到首页被动复查关键权限；缺失时重新申请或引导到系统设置。 */
    public void askForAccess() {
        if (isFinishing() || isDestroyed() || this.permissionDialogShowing) {
            return;
        }
        String[] missing = KeyPermissions.missingRuntime(this);
        if (missing.length > 0) {
            boolean settingsOnly = false;
            for (String permission : missing) {
                if (Build.VERSION.SDK_INT >= 23
                        && KeyPermissions.wasRequested(this, permission)
                        && !shouldShowRequestPermissionRationale(permission)) {
                    settingsOnly = true;
                    break;
                }
            }
            if (settingsOnly) {
                showPermissionSettingsDialog();
                return;
            }
            if (this.permissionRequestInFlight) {
                return;
            }
            for (String permission : missing) {
                KeyPermissions.markRequested(this, permission);
            }
            this.permissionRequestInFlight = true;
            try {
                requestPermissions(missing, REQ_STORAGE);
            } catch (Throwable th) {
                this.permissionRequestInFlight = false;
                showPermissionSettingsDialog();
            }
            return;
        }
        if (KeyPermissions.needsAllFiles(this)) {
            showManageAccessDialog();
            return;
        }
        if (!this.loading && (this.all.isEmpty() || this.pendingReload || this.initialScanNeeded)) {
            this.pendingReload = false;
            this.initialScanNeeded = false;
            loadSongs(false);
        }
    }

    private void showManageAccessDialog() {
        if (this.permissionDialogShowing || isFinishing() || isDestroyed()) {
            return;
        }
        this.permissionDialogShowing = true;
        Dialog dialog = Ui.dialog(this, "需要文件访问权限", "用于读取本地音乐文件，并在保存时写回标签（仅在本机处理，不会上传）。请在接下来的页面中为「歌词标签」开启「所有文件访问」权限。", "去授权", new Runnable() {
            @Override
            public void run() {
                MainActivity.this.openManageSettings();
            }
        }, "稍后");
        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialogInterface) {
                MainActivity.this.permissionDialogShowing = false;
            }
        });
        dialog.show();
    }

    private void showRuntimeRationaleDialog() {
        if (this.permissionDialogShowing || isFinishing() || isDestroyed()) {
            return;
        }
        this.permissionDialogShowing = true;
        Dialog dialog = Ui.dialog(this, "需要读取音乐权限", "需要读取本地音频文件才能扫描和编辑音乐标签，请允许访问音频文件。", "重新申请", new Runnable() {
            @Override
            public void run() {
                MainActivity.this.permissionDialogShowing = false;
                MainActivity.this.permissionRequestInFlight = false;
                MainActivity.this.askForAccess();
            }
        }, "稍后");
        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialogInterface) {
                MainActivity.this.permissionDialogShowing = false;
            }
        });
        dialog.show();
    }

    private void showPermissionSettingsDialog() {
        if (this.permissionDialogShowing || isFinishing() || isDestroyed()) {
            return;
        }
        this.permissionDialogShowing = true;
        Dialog dialog = Ui.dialog(this, "缺少必要权限", "未授予读取本地音乐所需权限，无法扫描与管理歌曲。请前往系统设置，在应用权限中开启。", "去设置", new Runnable() {
            @Override
            public void run() {
                MainActivity.this.openAppSettings();
            }
        }, "稍后");
        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialogInterface) {
                MainActivity.this.permissionDialogShowing = false;
            }
        });
        dialog.show();
    }

    public void openAppSettings() {
        try {
            Intent intent = new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable th) {
            Ui.toast(this, "无法打开系统设置页面");
        }
    }

    public void openManageSettings() {
        try {
            startActivity(new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", Uri.parse("package:" + getPackageName())));
        } catch (Throwable th) {
            try {
                startActivity(new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION"));
            } catch (Throwable th2) {
                Ui.toast(this, "无法打开系统设置页面");
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i != REQ_STORAGE) {
            return;
        }
        this.permissionRequestInFlight = false;
        String[] missing = KeyPermissions.missingRuntime(this);
        if (missing.length > 0) {
            boolean settingsOnly = false;
            for (String permission : missing) {
                if (Build.VERSION.SDK_INT >= 23 && !shouldShowRequestPermissionRationale(permission)) {
                    settingsOnly = true;
                    break;
                }
            }
            if (settingsOnly) {
                showPermissionSettingsDialog();
            } else {
                showRuntimeRationaleDialog();
            }
            return;
        }
        if (KeyPermissions.needsAllFiles(this)) {
            showManageAccessDialog();
            return;
        }
        if (hasAccess() && !this.loading) {
            loadSongs(false);
        }
    }

    public void loadSongs(boolean z) {
        if (this.loading) {
            return;
        }
        boolean z2 = !this.all.isEmpty();
        this.loading = true;
        new Thread(new AnonymousClass26(z2, z)).start();
    }

    /* renamed from: com.xjcheng.musictageditor.glass.MainActivity$26, reason: invalid class name */
    class AnonymousClass26 implements Runnable {
        final /* synthetic */ boolean val$hadCache;
        final /* synthetic */ boolean val$z;

        AnonymousClass26(boolean z, boolean z2) {
            this.val$hadCache = z;
            this.val$z = z2;
        }

        @Override
        public void run() {
            final MusicScanner.Result scan;
            MainActivity mainActivity = MainActivity.this;
            MusicScanner.Progress progress = new MusicScanner.Progress() {
                private long lastPost = 0;

                @Override
                public void onProgress(final int i, final String str) {
                    if (!MainActivity.this.refreshActive) {
                        return;
                    }
                    long currentTimeMillis = System.currentTimeMillis();
                    if (currentTimeMillis - this.lastPost < 160) {
                        return;
                    }
                    this.lastPost = currentTimeMillis;
                    MainActivity.this.refreshBox.post(new Runnable() {
                        @Override
                        public void run() {
                            if ((!MainActivity.this.refreshActive || MainActivity.this.loading) && MainActivity.this.refreshActive) {
                                MainActivity.this.refreshText.setText(str + " · 已发现 " + i + " 首");
                            }
                        }
                    });
                }
            };
            if (this.val$hadCache) {
                scan = MusicScanner.scanQuick(mainActivity, Prefs.minDurationSec(mainActivity), progress);
            } else {
                scan = MusicScanner.scan(mainActivity, Prefs.minDurationSec(mainActivity), progress);
            }
            MainActivity.this.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Song buildSongFromFile;
                    MainActivity.this.loading = false;
                    ArrayList arrayList = new ArrayList(MainActivity.this.all);
                    MainActivity.this.all.clear();
                    Set<String> hiddenSongs = Prefs.hiddenSongs(MainActivity.this);
                    for (Song song : scan.songs) {
                        if (song == null || song.path == null || !hiddenSongs.contains(song.path)) {
                            MainActivity.this.all.add(song);
                        }
                    }
                    if (!MainActivity.this.editedPaths.isEmpty()) {
                        HashSet hashSet = new HashSet();
                        Iterator it = MainActivity.this.all.iterator();
                        while (it.hasNext()) {
                            hashSet.add(((Song) it.next()).path);
                        }
                        for (String str : MainActivity.this.editedPaths) {
                            if (!hashSet.contains(str) && !hiddenSongs.contains(str) && (buildSongFromFile = MusicScanner.buildSongFromFile(MainActivity.this, str)) != null) {
                                MainActivity.this.all.add(buildSongFromFile);
                                hashSet.add(str);
                            }
                        }
                        MainActivity.this.editedPaths.clear();
                    }
                    MainActivity.this.filteredCount = scan.filtered;
                    MainActivity.this.saveSongCache();
                    boolean z = true;
                    MainActivity.this.applyFilter(!AnonymousClass26.this.val$hadCache);
                    if (!MainActivity.this.refreshNeedsDiff && (!AnonymousClass26.this.val$z || !AnonymousClass26.this.val$hadCache)) {
                        z = false;
                    }
                    MainActivity.this.refreshNeedsDiff = false;
                    if (z && AnonymousClass26.this.val$hadCache) {
                        MainActivity.this.showRefreshDiff(arrayList, new ArrayList(MainActivity.this.all));
                    }
                    if (MainActivity.this.refreshActive) {
                        MainActivity.this.finishRefresh();
                    }
                }
            });
        }
    }
    private void showRefreshDiff(List<Song> before, List<Song> after) {
        try {
            HashMap<String, Song> oldMap = new HashMap<>();
            HashMap<String, Song> newMap = new HashMap<>();
            for (Song s : before) {
                if (s != null && s.path != null) oldMap.put(s.path, s);
            }
            for (Song s : after) {
                if (s != null && s.path != null) newMap.put(s.path, s);
            }
            int added = 0;
            int removed = 0;
            int changed = 0;
            for (String path : newMap.keySet()) {
                if (!oldMap.containsKey(path)) {
                    added++;
                } else {
                    Song a = oldMap.get(path);
                    Song b = newMap.get(path);
                    String at = a.title == null ? "" : a.title;
                    String bt = b.title == null ? "" : b.title;
                    String aa = a.artist == null ? "" : a.artist;
                    String ba = b.artist == null ? "" : b.artist;
                    String al = a.album == null ? "" : a.album;
                    String bl = b.album == null ? "" : b.album;
                    if (!at.equals(bt) || !aa.equals(ba) || !al.equals(bl)) {
                        changed++;
                    }
                }
            }
            for (String path : oldMap.keySet()) {
                if (!newMap.containsKey(path)) {
                    removed++;
                }
            }
            StringBuilder sb = new StringBuilder();
            if (added > 0) sb.append("新增 ").append(added).append(" 首");
            if (removed > 0) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append("减少 ").append(removed).append(" 首");
            }
            if (changed > 0) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append("更新 ").append(changed).append(" 首");
            }
            if (sb.length() == 0) {
                Ui.toast(this, "刷新完成，已是最新，共 " + after.size() + " 首");
            } else {
                Ui.toast(this, "刷新完成：" + sb.toString() + "，共 " + after.size() + " 首");
            }
        } catch (Throwable ignored) {
        }
    }

    private boolean matchesQuery(Song song, String str) {
        if (str.isEmpty() || (song.title + " " + song.artist + " " + song.album + " " + song.path).toLowerCase(Locale.ROOT).contains(str)) {
            return true;
        }
        return new File(song.path).getName().toLowerCase(Locale.ROOT).contains(str);
    }

    private static String parentOf(Song song) {
        File parentFile = new File(song.path).getParentFile();
        return parentFile == null ? "" : parentFile.getAbsolutePath();
    }

    public void applyFilter(boolean z) {
        EditText editText = this.searchBox;
        String lowerCase = editText == null ? "" : editText.getText().toString().trim().toLowerCase(Locale.ROOT);
        this.shown.clear();
        this.groups.clear();
        if (this.tab == 0) {
            for (Song song : this.all) {
                if (!matchesQuery(song, lowerCase)) {
                    continue;
                }
                if (!this.albumFilter.isEmpty()) {
                    String album = song.album == null ? "" : song.album;
                    if (NONE_KEY.equals(this.albumFilter)) {
                        if (!album.isEmpty()) {
                            continue;
                        }
                    } else if (!this.albumFilter.equals(album)) {
                        continue;
                    }
                }
                if (!this.artistFilter.isEmpty()) {
                    String artist = song.artist == null ? "" : song.artist;
                    if (NONE_KEY.equals(this.artistFilter)) {
                        if (!artist.isEmpty()) {
                            continue;
                        }
                    } else if (!this.artistFilter.equals(artist)) {
                        continue;
                    }
                }
                if (!this.folderFilter.isEmpty()) {
                    String parent = parentOf(song);
                    if (NONE_KEY.equals(this.folderFilter)) {
                        if (!parent.isEmpty()) {
                            continue;
                        }
                    } else if (!this.folderFilter.equals(parent)) {
                        continue;
                    }
                }
                this.shown.add(song);
            }
        } else {
            buildGroups(lowerCase);
        }
        this.adapter.notifyDataSetChanged();
        if (z && this.list != null) {
            Ui.staggerList(this.list);
        }
        boolean isEmpty = this.all.isEmpty();
        int i = TAB_SONGS;
        if (isEmpty && !this.loading) {
            if (this.emptyWrap.getVisibility() != 0) {
                this.emptyWrap.setVisibility(TAB_SONGS);
                this.emptyWrap.setAlpha(0.0f);
                this.emptyWrap.setScaleX(0.96f);
                this.emptyWrap.setScaleY(0.96f);
                this.emptyWrap.animate().alpha(1.0f).scaleX(1.0f).scaleY(1.0f).setDuration(260L).start();
            }
        } else if (this.emptyWrap.getVisibility() == 0) {
            this.emptyWrap.animate().alpha(0.0f).setDuration(160L).withEndAction(new Runnable() {
                @Override
                public void run() {
                    if (!MainActivity.this.all.isEmpty() || MainActivity.this.loading) {
                        MainActivity.this.emptyWrap.setVisibility(8);
                    }
                }
            }).start();
        }
        FrameLayout frameLayout = this.emptyWrap;
        if (!this.all.isEmpty() || this.loading) {
            i = 8;
        }
        frameLayout.setVisibility(i);
        updateFilterRow();
        updateFabVisibility();
        if (this.selecting) {
            updateSelBar();
        }
    }

    private void updateFilterRow() {
        String str;
        str = "";
        if (this.tab == 0) {
            if (!this.albumFilter.isEmpty()) {
                StringBuilder sb = new StringBuilder("专辑：");
                sb.append(NONE_KEY.equals(this.albumFilter) ? "未知专辑" : this.albumFilter);
                str = sb.toString();
            } else if (!this.artistFilter.isEmpty()) {
                StringBuilder sb2 = new StringBuilder("艺术家：");
                sb2.append(NONE_KEY.equals(this.artistFilter) ? "未知艺术家" : this.artistFilter);
                str = sb2.toString();
            } else if (!this.folderFilter.isEmpty()) {
                File file = new File(NONE_KEY.equals(this.folderFilter) ? "" : this.folderFilter);
                StringBuilder sb3 = new StringBuilder("文件夹：");
                sb3.append(file.getName().isEmpty() ? this.folderFilter : file.getName());
                str = sb3.toString();
            }
        }
        if (str.isEmpty()) {
            Ui.animateVisibility(this.filterRow, false);
        } else if (this.filterRow.getVisibility() != 0) {
            this.filterChip.setText(str + " · 点击清除");
            Ui.animateVisibility(this.filterRow, true);
        } else {
            Ui.setTextAnimated(this.filterChip, str + " · 点击清除");
        }
    }

    private void buildGroups(String str) {
        final Collator collator = Collator.getInstance(Locale.CHINA);
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        Iterator<Song> it = this.all.iterator();
        while (true) {
            boolean hasNext = it.hasNext();
            String str2 = NONE_KEY;
            if (!hasNext) {
                break;
            }
            Song next = it.next();
            if (matchesQuery(next, str)) {
                int i = this.tab;
                if (i == TAB_ALBUMS) {
                    if (next.album != null && !next.album.isEmpty()) {
                        str2 = next.album;
                    }
                } else if (i == TAB_ARTISTS) {
                    if (next.artist != null && !next.artist.isEmpty()) {
                        str2 = next.artist;
                    }
                } else {
                    String parentOf = parentOf(next);
                    if (!parentOf.isEmpty()) {
                        str2 = parentOf;
                    }
                }
                List list = (List) linkedHashMap.get(str2);
                if (list == null) {
                    list = new ArrayList();
                    linkedHashMap.put(str2, list);
                }
                list.add(next);
            }
        }
        for (Object o : linkedHashMap.entrySet()) {
            Map.Entry entry = (Map.Entry) o;
            String str3 = (String) entry.getKey();
            List<Song> list2 = (List) entry.getValue();
            Group group = new Group();
            group.key = str3;
            boolean equals = NONE_KEY.equals(str3);
            int i2 = this.tab;
            String str4 = "";
            if (i2 == TAB_ALBUMS) {
                if (equals) {
                    str3 = "未知专辑";
                }
                group.title = str3;
                Iterator it2 = list2.iterator();
                while (true) {
                    if (!it2.hasNext()) {
                        break;
                    }
                    Song song = (Song) it2.next();
                    if (song.artist != null && !song.artist.isEmpty()) {
                        str4 = song.artist;
                        break;
                    }
                }
                StringBuilder sb = new StringBuilder();
                sb.append(str4.isEmpty() ? "未知艺术家" : str4);
                sb.append(" · ");
                sb.append(list2.size());
                sb.append(" 首");
                group.sub = sb.toString();
                group.coverPath = ((Song) list2.get(TAB_SONGS)).path;
            } else if (i2 == TAB_ARTISTS) {
                if (equals) {
                    str3 = "未知艺术家";
                }
                group.title = str3;
                LinkedHashSet linkedHashSet = new LinkedHashSet();
                for (Song song2 : list2) {
                    linkedHashSet.add(song2.album == null ? "" : song2.album);
                }
                group.sub = linkedHashSet.size() + " 张专辑 · " + list2.size() + " 首";
            } else if (equals) {
                group.title = "未知位置";
                group.sub = list2.size() + " 首";
            } else {
                File file = new File(str3);
                group.title = file.getName().isEmpty() ? str3 : file.getName();
                group.sub = list2.size() + " 首 · " + str3;
            }
            this.groups.add(group);
        }
        Collections.sort(this.groups, new Comparator<Group>() {
            @Override
            public int compare(Group group2, Group group3) {
                return collator.compare(group2.title, group3.title);
            }
        });
    }

    public void enterSelection(Song song) {
        this.selecting = true;
        this.selected.clear();
        if (song != null) {
            this.selected.add(song.path);
        }
        this.adapter.notifyDataSetChanged();
        updateFabVisibility();
        this.bottomBar.setVisibility(TAB_SONGS);
        this.bottomBar.setAlpha(0.0f);
        this.bottomBar.setTranslationY(Ui.dp(this, 32.0f));
        this.bottomBar.animate().alpha(1.0f).translationY(0.0f).setDuration(220L).start();
        updateSelBar();
    }

    public void exitSelection() {
        this.selecting = false;
        this.selected.clear();
        this.adapter.notifyDataSetChanged();
        updateFabVisibility();
        this.bottomBar.animate().alpha(0.0f).translationY(Ui.dp(this, 32.0f)).setDuration(180L).withEndAction(new Runnable() {
            @Override
            public void run() {
                MainActivity.this.bottomBar.setVisibility(8);
            }
        }).start();
    }

    public void updateSelBar() {
        Ui.setTextAnimated(this.selCount, "已选 " + this.selected.size() + " 首");
        this.selectAllBtn.setText((this.shown.isEmpty() || this.selected.size() < this.shown.size()) ? "全选" : "取消全选");
        this.nextBtn.setAlpha(this.selected.isEmpty() ? 0.5f : 1.0f);
        if (this.deleteBtn != null) {
            this.deleteBtn.setAlpha(this.selected.isEmpty() ? 0.4f : 1.0f);
        }
    }

    private void loadDailyQuote() {
        DailyQuote.load(this, new DailyQuote.Callback() {
            @Override
            public void onQuote(String str, String str2) {
                if (!MainActivity.this.isFinishing() && MainActivity.this.quoteView != null) {
                    Ui.setTextAnimated(MainActivity.this.quoteView, "“" + str + "”");
                    if (str2 == null || str2.length() == 0) {
                        MainActivity.this.quoteFromView.setVisibility(8);
                    } else {
                        MainActivity.this.quoteFromView.setText("—— " + str2);
                        MainActivity.this.quoteFromView.setVisibility(MainActivity.TAB_SONGS);
                    }
                }
            }
        });
    }
    public void confirmDeleteSelected() {
        final ArrayList<Song> selectedSongs = selectedSongs();
        if (selectedSongs.isEmpty()) {
            Ui.toast(this, "请先选择需要删除的歌曲");
            return;
        }
        final Dialog dialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(TAB_SONGS));
            window.setWindowAnimations(R.style.DialogAnim);
        }
        Ui.applyGlassDialog(dialog, 0.24f);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setPadding(Ui.dp(this, 24.0f), TAB_SONGS, Ui.dp(this, 24.0f), TAB_SONGS);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f), Ui.dp(this, 22.0f), Ui.dp(this, 14.0f));
        linearLayout.setBackground(new GlassDrawable(this, Ui.dp(this, 16.0f)));
        linearLayout.setElevation(Ui.dp(this, 12.0f));
        TextView text = Ui.text(this, "删除已选 " + selectedSongs.size() + " 首歌曲", 18.0f, true, Theme.label(this));
        text.setGravity(17);
        linearLayout.addView(text, new LinearLayout.LayoutParams(-1, -2));
        TextView text2 = Ui.text(this, "请选择处理方式：\n彻底删除会直接移除手机中的音乐文件，无法恢复；\n仅隐藏只是从列表移除，文件仍保留在本机，可在「设置 → 已隐藏的歌曲」中恢复显示。", 13.5f, false, Theme.label2(this));
        text2.setGravity(17);
        text2.setLineSpacing(Ui.dp(this, 2.0f), 1.22f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = Ui.dp(this, 12.0f);
        linearLayout.addView(text2, layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(TAB_SONGS);
        linearLayout2.setGravity(17);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 18.0f);
        TextView text3 = Ui.text(this, "取消", 14.5f, false, Theme.label2(this));
        text3.setGravity(17);
        text3.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 11.0f), Ui.dp(this, 6.0f), Ui.dp(this, 11.0f));
        Ui.touchAlpha(text3);
        text3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });
        linearLayout2.addView(text3, new LinearLayout.LayoutParams(TAB_SONGS, -2, 1.0f));
        TextView text4 = Ui.text(this, "仅隐藏", 14.5f, true, Theme.accent(this));
        text4.setGravity(17);
        text4.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 11.0f), Ui.dp(this, 6.0f), Ui.dp(this, 11.0f));
        text4.setBackground(Ui.roundBg(this, (Theme.accent(this) & 16777215) | 637534208, 10.0f));
        Ui.touchScale(text4);
        text4.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
                MainActivity.this.hideSelectedSongs(selectedSongs);
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(TAB_SONGS, -2, 1.0f);
        layoutParams3.leftMargin = Ui.dp(this, 8.0f);
        linearLayout2.addView(text4, layoutParams3);
        TextView text5 = Ui.text(this, "彻底删除", 14.5f, true, -1);
        text5.setGravity(17);
        text5.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 11.0f), Ui.dp(this, 6.0f), Ui.dp(this, 11.0f));
        text5.setBackground(Ui.roundBg(this, Theme.destructive(this), 10.0f));
        Ui.touchScale(text5);
        text5.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
                MainActivity.this.deleteSelectedSongs(selectedSongs);
            }
        });
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(TAB_SONGS, -2, 1.0f);
        layoutParams4.leftMargin = Ui.dp(this, 8.0f);
        linearLayout2.addView(text5, layoutParams4);
        linearLayout.addView(linearLayout2, layoutParams2);
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2, 17));
        dialog.setContentView(frameLayout);
        Window window2 = dialog.getWindow();
        if (window2 != null) {
            window2.setLayout(-1, -2);
        }
        dialog.show();
    }
    public void hideSelectedSongs(ArrayList<Song> arrayList) {
        ArrayList arrayList2 = new ArrayList();
        Iterator<Song> it = arrayList.iterator();
        while (it.hasNext()) {
            arrayList2.add(it.next().path);
        }
        Prefs.addHiddenSongs(this, arrayList2);
        Iterator<Song> it2 = arrayList.iterator();
        while (it2.hasNext()) {
            this.all.remove(it2.next());
        }
        exitSelection();
        applyFilter(true);
        Ui.toast(this, "已隐藏 " + arrayList2.size() + " 首歌曲，文件仍保留在本机");
    }
    public void deleteSelectedSongs(ArrayList<Song> arrayList) {
        ArrayList arrayList2 = new ArrayList();
        Iterator<Song> it = arrayList.iterator();
        int i = TAB_SONGS;
        int i2 = TAB_SONGS;
        while (true) {
            boolean z = true;
            if (!it.hasNext()) {
                break;
            }
            Song next = it.next();
            File file = new File(next.path);
            try {
                if (!file.exists() || !file.delete()) {
                    z = false;
                }
            } catch (Throwable th) {
                z = false;
            }
            if (z) {
                i++;
                this.all.remove(next);
                arrayList2.add(next.path);
            } else {
                i2++;
            }
        }
        if (!arrayList2.isEmpty()) {
            try {
                MediaScannerConnection.scanFile(this, (String[]) arrayList2.toArray(new String[TAB_SONGS]), null, null);
            } catch (Throwable th2) {
            }
        }
        exitSelection();
        applyFilter(true);
        if (i2 == 0) {
            Ui.toast(this, "已彻底删除 " + i + " 首歌曲");
        } else if (i != 0) {
            Ui.toast(this, "已彻底删除 " + i + " 首，" + i2 + " 首删除失败");
        } else {
            Ui.toast(this, "删除失败，共 " + i2 + " 首文件无法删除");
        }
    }

    public void toggleSelectAll() {
        if (!this.shown.isEmpty() && this.selected.size() >= this.shown.size()) {
            this.selected.clear();
        } else {
            Iterator<Song> it = this.shown.iterator();
            while (it.hasNext()) {
                this.selected.add(it.next().path);
            }
        }
        this.adapter.notifyDataSetChanged();
        updateSelBar();
    }

    private ArrayList<Song> selectedSongs() {
        ArrayList<Song> arrayList = new ArrayList<>();
        for (Song song : this.all) {
            if (this.selected.contains(song.path)) {
                arrayList.add(song);
            }
        }
        return arrayList;
    }

    public void openBatchSheet() {
        if (selectedSongs().isEmpty()) {
            Ui.toast(this, "请先选择需要处理的歌曲");
        } else {
            Ui.actionSheet(this, "对已选 " + this.selected.size() + " 首歌曲批量处理", new String[]{"批量编辑标签", "批量自动匹配（在线检索）", "批量查找替换", "文件名相关处理", "批量修正"}, new Runnable[]{new Runnable() {
                @Override
                public void run() {
                    MainActivity.this.startBatch(BatchEditActivity.class, MainActivity.REQ_BATCH_EDIT);
                }
            }, new Runnable() {
                @Override
                public void run() {
                    MainActivity.this.startBatch(BatchMatchActivity.class, MainActivity.REQ_BATCH_MATCH);
                }
            }, new Runnable() {
                @Override
                public void run() {
                    MainActivity.this.startBatch(BatchReplaceActivity.class, MainActivity.REQ_BATCH_REPLACE);
                }
            }, new Runnable() {
                @Override
                public void run() {
                    MainActivity.this.startBatch(FileNameActivity.class, MainActivity.REQ_FILE_NAME);
                }
            }, new Runnable() {
                @Override
                public void run() {
                    MainActivity.this.startBatch(BatchFixActivity.class, MainActivity.REQ_BATCH_FIX);
                }
            }}).show();
        }
    }

    public void startBatch(Class<?> cls, int i) {
        ArrayList<Song> selectedSongs = selectedSongs();
        if (selectedSongs.isEmpty()) {
            Ui.toast(this, "请先选择需要处理的歌曲");
            return;
        }
        Intent intent = new Intent(this, cls);
        intent.putExtra("songs", selectedSongs);
        startActivityForResult(intent, i);
    }

    public static String fmtDuration(long j) {
        if (j <= 0) {
            return "";
        }
        long j2 = j / 1000;
        return String.format(Locale.ROOT, "%d:%02d", Long.valueOf(j2 / 60), Long.valueOf(j2 % 60));
    }

    public void openSong(Song song) {
        openSong(song, null);
    }

    public void openSong(final Song song, View view) {
        File file = new File(song.path);
        boolean z = file.exists() && file.isFile();
        if (!song.locked) {
            if (!z) {
                Ui.dialog(this, "文件不存在", "该文件可能已被移动或删除，请刷新列表后重试。", "知道了", null, null).show();
                return;
            } else if (!file.canRead()) {
                Ui.dialog(this, "无法读取该文件", "应用当前没有读取该文件的权限，或文件已损坏。请确认文件可正常访问，并授予文件访问权限后重试。", "知道了", null, null).show();
                return;
            } else if (song.readonly) {
                Ui.dialog(this, "该文件为只读", "该文件或其所在目录没有写入权限，无法修改标签。您可以将文件复制到可写目录后再进行编辑。", "复制到可写目录", new Runnable() {
                    @Override
                    public void run() {
                        MainActivity.this.copyToWritable(song.path);
                    }
                }, "取消").show();
                return;
            } else if (!song.writable) {
                String str = "该文件格式（" + ((song.format == null || song.format.isEmpty()) ? "该" : song.format) + "）暂不支持读取或修改标签。当前仅支持 MP3、FLAC、M4A 格式。";
                Ui.dialog(this, "暂不支持该格式", str, "知道了", null, null).show();
                return;
            }
        }
        Intent intent = new Intent(this, (Class<?>) EditorActivity.class);
        intent.putExtra(EditorActivity.EXTRA_PATH, song.path);
        intent.putExtra("title", song.title);
        intent.putExtra("artist", song.artist);
        intent.putExtra(EditorActivity.EXTRA_ALBUM, song.album);
        intent.putExtra(EditorActivity.EXTRA_FORMAT, song.format);
        intent.putExtra(EditorActivity.EXTRA_LOCKED, song.locked);
        intent.putExtra(EditorActivity.EXTRA_LOCK_TYPE, song.lockType);
        intent.putExtra(EditorActivity.EXTRA_READONLY, song.readonly);
        if (view != null) {
            TransitionHelper.openForResult(this, view, intent, REQ_EDITOR);
        } else {
            startActivityForResult(intent, REQ_EDITOR);
        }
    }
    public void copyToWritable(String str) {
        final File file = new File(str);
        if (!file.isFile()) {
            Ui.toast(this, "源文件不存在");
        } else {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        File file2 = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "MusicTagGlass");
                        if (!file2.exists() && !file2.mkdirs()) {
                            throw new IOException("无法创建目标目录");
                        }
                        String name = file.getName();
                        int lastIndexOf = name.lastIndexOf(46);
                        String substring = lastIndexOf > 0 ? name.substring(MainActivity.TAB_SONGS, lastIndexOf) : name;
                        String substring2 = lastIndexOf > 0 ? name.substring(lastIndexOf) : "";
                        File file3 = new File(file2, name);
                        int i = 1;
                        while (file3.exists()) {
                            file3 = new File(file2, substring + "_" + i + substring2);
                            i++;
                        }
                        FileInputStream fileInputStream = new FileInputStream(file);
                        try {
                            FileOutputStream fileOutputStream = new FileOutputStream(file3);
                            try {
                                byte[] bArr = new byte[65536];
                                while (true) {
                                    int read = fileInputStream.read(bArr);
                                    if (read <= 0) {
                                        break;
                                    } else {
                                        fileOutputStream.write(bArr, MainActivity.TAB_SONGS, read);
                                    }
                                }
                                fileInputStream.close();
                                final String absolutePath = file3.getAbsolutePath();
                                try {
                                    MediaScannerConnection.scanFile(MainActivity.this, new String[]{absolutePath}, null, null);
                                } catch (Throwable th) {
                                }
                                MainActivity.this.runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        Ui.toast(MainActivity.this, "已复制到：" + absolutePath);
                                        MainActivity.this.editedPaths.add(absolutePath);
                                        MainActivity.this.loading = false;
                                        MainActivity.this.loadSongs(false);
                                    }
                                });
                            } finally {
                                fileOutputStream.close();
                            }
                        } catch (Throwable th2) {
                            fileInputStream.close();
                            throw th2;
                        }
                    } catch (Throwable th3) {
                        MainActivity.this.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Ui.toast(MainActivity.this, "复制失败，请检查存储权限后重试");
                            }
                        });
                    }
                }
            }, "mtg-copy").start();
        }
    }

    private class MainAdapter extends BaseAdapter {
        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        private MainAdapter() {
        }

        class SongHolder {
            FrameLayout check;
            ImageView checkIcon;
            ImageView cover;
            View divider;
            TextView dur;
            TextView fname;
            ImageView lock;
            TextView path;
            TextView sub;
            TextView title;

            SongHolder() {
            }
        }

        class GroupHolder {
            ImageView cover;
            View divider;
            ImageView glyph;
            TextView sub;
            TextView title;

            GroupHolder() {
            }
        }

        @Override
        public int getCount() {
            return (MainActivity.this.tab == 0 ? MainActivity.this.shown : MainActivity.this.groups).size();
        }

        @Override
        public int getItemViewType(int i) {
            if (MainActivity.this.tab == 0) {
                return MainActivity.TAB_SONGS;
            }
            return 1;
        }

        @Override
        public Object getItem(int i) {
            return (MainActivity.this.tab == 0 ? MainActivity.this.shown : MainActivity.this.groups).get(i);
        }

        @Override
        public View getView(int i, View view, ViewGroup viewGroup) {
            SongHolder songHolder;
            View view2;
            String str;
            String str2;
            if (MainActivity.this.tab != 0) {
                return getGroupView(i, view);
            }
            MainActivity mainActivity = MainActivity.this;
            int i2 = MainActivity.TAB_SONGS;
            if (view == null) {
                LinearLayout linearLayout = new LinearLayout(mainActivity);
                linearLayout.setOrientation(1);
                LinearLayout linearLayout2 = new LinearLayout(mainActivity);
                linearLayout2.setOrientation(MainActivity.TAB_SONGS);
                linearLayout2.setGravity(16);
                linearLayout2.setPadding(Ui.dp(mainActivity, 10.0f), Ui.dp(mainActivity, 10.0f), Ui.dp(mainActivity, 10.0f), Ui.dp(mainActivity, 10.0f));
                songHolder = new SongHolder();
                songHolder.check = new FrameLayout(mainActivity);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(mainActivity, 24.0f), Ui.dp(mainActivity, 24.0f));
                layoutParams.rightMargin = Ui.dp(mainActivity, 10.0f);
                linearLayout2.addView(songHolder.check, layoutParams);
                songHolder.checkIcon = Ui.icon(mainActivity, R.drawable.ic_check, -1, 15);
                songHolder.check.addView(songHolder.checkIcon, new FrameLayout.LayoutParams(Ui.dp(mainActivity, 15.0f), Ui.dp(mainActivity, 15.0f), 17));
                FrameLayout frameLayout = new FrameLayout(mainActivity);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(Ui.dp(mainActivity, 50.0f), Ui.dp(mainActivity, 50.0f));
                layoutParams2.rightMargin = Ui.dp(mainActivity, 12.0f);
                frameLayout.setLayoutParams(layoutParams2);
                frameLayout.setBackground(Ui.roundBg(mainActivity, Theme.fill(mainActivity), 12.0f));
                frameLayout.addView(Ui.icon(mainActivity, R.drawable.ic_music, Theme.label3(mainActivity), 22), new FrameLayout.LayoutParams(Ui.dp(mainActivity, 22.0f), Ui.dp(mainActivity, 22.0f), 17));
                ImageView imageView = new ImageView(mainActivity);
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                Ui.roundedImage(imageView, Ui.dp(mainActivity, 12.0f));
                frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
                linearLayout2.addView(frameLayout);
                songHolder.cover = imageView;
                LinearLayout linearLayout3 = new LinearLayout(mainActivity);
                linearLayout3.setOrientation(1);
                linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(MainActivity.TAB_SONGS, -2, 1.0f));
                LinearLayout linearLayout4 = new LinearLayout(mainActivity);
                linearLayout4.setOrientation(MainActivity.TAB_SONGS);
                linearLayout4.setGravity(16);
                songHolder.title = Ui.text(mainActivity, "", 15.5f, true, Theme.label(mainActivity));
                songHolder.title.setSingleLine(true);
                songHolder.title.setEllipsize(TextUtils.TruncateAt.END);
                linearLayout4.addView(songHolder.title, new LinearLayout.LayoutParams(MainActivity.TAB_SONGS, -2, 1.0f));
                songHolder.lock = Ui.icon(mainActivity, R.drawable.ic_lock, Theme.label2(mainActivity), 14);
                linearLayout4.addView(songHolder.lock);
                songHolder.dur = Ui.text(mainActivity, "", 13.0f, false, Theme.label3(mainActivity));
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, -2);
                layoutParams3.leftMargin = Ui.dp(mainActivity, 6.0f);
                linearLayout4.addView(songHolder.dur, layoutParams3);
                linearLayout3.addView(linearLayout4, new LinearLayout.LayoutParams(-1, -2));
                songHolder.sub = Ui.text(mainActivity, "", 13.0f, false, Theme.label2(mainActivity));
                songHolder.sub.setSingleLine(true);
                songHolder.sub.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams4.topMargin = Ui.dp(mainActivity, 3.0f);
                linearLayout3.addView(songHolder.sub, layoutParams4);
                songHolder.fname = Ui.text(mainActivity, "", 12.5f, false, Theme.label3(mainActivity));
                songHolder.fname.setSingleLine(true);
                songHolder.fname.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams5.topMargin = Ui.dp(mainActivity, 3.0f);
                linearLayout3.addView(songHolder.fname, layoutParams5);
                songHolder.path = Ui.text(mainActivity, "", 12.5f, false, Theme.label3(mainActivity));
                songHolder.path.setVisibility(8);
                linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                songHolder.divider = new View(mainActivity);
                songHolder.divider.setBackgroundColor(Theme.sep(mainActivity));
                LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-1, 1);
                layoutParams6.leftMargin = Ui.dp(mainActivity, 104.0f);
                linearLayout.addView(songHolder.divider, layoutParams6);
                linearLayout.setTag(songHolder);
                view2 = linearLayout;
            } else {
                songHolder = (SongHolder) view.getTag();
                view2 = view;
            }
            final Song song = (Song) MainActivity.this.shown.get(i);
            MainActivity.this.shown.size();
            view2.setBackground(new GlassDrawable(mainActivity, Ui.dp(mainActivity, 16.0f)));
            songHolder.divider.setVisibility(8);
            boolean contains = MainActivity.this.selected.contains(song.path);
            if (MainActivity.this.selecting) {
                songHolder.check.setVisibility(MainActivity.TAB_SONGS);
                if (contains) {
                    songHolder.check.setBackground(Ui.roundBg(mainActivity, Theme.accent(mainActivity), 12.0f));
                    songHolder.checkIcon.setVisibility(MainActivity.TAB_SONGS);
                } else {
                    songHolder.check.setBackground(Ui.roundBg(mainActivity, Theme.fill(mainActivity), 12.0f));
                    songHolder.checkIcon.setVisibility(8);
                }
            } else {
                songHolder.check.setVisibility(8);
            }
            String name = new File(song.path).getName();
            songHolder.title.setText(song.title.isEmpty() ? name : song.title);
            songHolder.lock.setVisibility(song.locked ? MainActivity.TAB_SONGS : 8);
            TextView textView = songHolder.dur;
            if (song.locked) {
                i2 = 8;
            }
            textView.setVisibility(i2);
            songHolder.dur.setText(MainActivity.fmtDuration(song.duration));
            String str3 = song.artist.isEmpty() ? "未知艺术家" : song.artist;
            String str4 = song.album.isEmpty() ? "未知专辑" : song.album;
            if (song.locked) {
                TextView textView2 = songHolder.sub;
                StringBuilder sb = new StringBuilder("加密文件 · ");
                sb.append(song.lockType.isEmpty() ? "不可修改" : song.lockType);
                textView2.setText(sb.toString());
            } else {
                if (song.format == null || song.format.isEmpty()) {
                    str = "";
                } else {
                    str = " · " + song.format;
                }
                if (song.readonly) {
                    str2 = " · 只读";
                } else if (song.writable) {
                    str2 = "";
                } else {
                    str2 = " · 暂不支持写回";
                }
                songHolder.sub.setText(str3 + " · " + str4 + str + str2);
            }
            File parentFile = new File(song.path).getParentFile();
            songHolder.fname.setText(name + " · " + (parentFile != null ? parentFile.getName() : ""));
            if (!song.locked) {
                Thumb.load("file:" + song.path + ":" + new File(song.path).lastModified(), songHolder.cover, new Thumb.Loader() {
                    @Override
                    public Bitmap load() {
                        return Thumb.decode(CoverReader.findCoverBytes(song.path), 128);
                    }
                });
            } else {
                songHolder.cover.setTag(EditorActivity.EXTRA_LOCKED);
                songHolder.cover.setImageDrawable(null);
            }
            return view2;
        }

        private View getGroupView(int i, View view) {
            GroupHolder groupHolder;
            View view2;
            MainActivity mainActivity = MainActivity.this;
            if (view == null) {
                LinearLayout linearLayout = new LinearLayout(mainActivity);
                linearLayout.setOrientation(1);
                LinearLayout linearLayout2 = new LinearLayout(mainActivity);
                linearLayout2.setOrientation(MainActivity.TAB_SONGS);
                linearLayout2.setGravity(16);
                linearLayout2.setPadding(Ui.dp(mainActivity, 10.0f), Ui.dp(mainActivity, 10.0f), Ui.dp(mainActivity, 10.0f), Ui.dp(mainActivity, 10.0f));
                groupHolder = new GroupHolder();
                FrameLayout frameLayout = new FrameLayout(mainActivity);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(mainActivity, 50.0f), Ui.dp(mainActivity, 50.0f));
                layoutParams.rightMargin = Ui.dp(mainActivity, 12.0f);
                frameLayout.setLayoutParams(layoutParams);
                frameLayout.setBackground(Ui.roundBg(mainActivity, Theme.fill(mainActivity), 12.0f));
                groupHolder.glyph = Ui.icon(mainActivity, R.drawable.ic_album, Theme.label2(mainActivity), 22);
                frameLayout.addView(groupHolder.glyph, new FrameLayout.LayoutParams(Ui.dp(mainActivity, 22.0f), Ui.dp(mainActivity, 22.0f), 17));
                groupHolder.cover = new ImageView(mainActivity);
                groupHolder.cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
                Ui.roundedImage(groupHolder.cover, Ui.dp(mainActivity, 12.0f));
                frameLayout.addView(groupHolder.cover, new FrameLayout.LayoutParams(-1, -1));
                linearLayout2.addView(frameLayout);
                LinearLayout linearLayout3 = new LinearLayout(mainActivity);
                linearLayout3.setOrientation(1);
                linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(MainActivity.TAB_SONGS, -2, 1.0f));
                groupHolder.title = Ui.text(mainActivity, "", 15.5f, true, Theme.label(mainActivity));
                groupHolder.title.setSingleLine(true);
                groupHolder.title.setEllipsize(TextUtils.TruncateAt.END);
                linearLayout3.addView(groupHolder.title, new LinearLayout.LayoutParams(-1, -2));
                groupHolder.sub = Ui.text(mainActivity, "", 13.0f, false, Theme.label2(mainActivity));
                groupHolder.sub.setSingleLine(true);
                groupHolder.sub.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
                layoutParams2.topMargin = Ui.dp(mainActivity, 3.0f);
                linearLayout3.addView(groupHolder.sub, layoutParams2);
                linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                groupHolder.divider = new View(mainActivity);
                groupHolder.divider.setBackgroundColor(Theme.sep(mainActivity));
                LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, 1);
                layoutParams3.leftMargin = Ui.dp(mainActivity, 72.0f);
                linearLayout.addView(groupHolder.divider, layoutParams3);
                linearLayout.setTag(groupHolder);
                view2 = linearLayout;
            } else {
                groupHolder = (GroupHolder) view.getTag();
                view2 = view;
            }
            final Group group = (Group) MainActivity.this.groups.get(i);
            view2.setBackground(new GlassDrawable(mainActivity, Ui.dp(mainActivity, 16.0f)));
            groupHolder.divider.setVisibility(8);
            groupHolder.title.setText(group.title);
            groupHolder.sub.setText(group.sub);
            if (MainActivity.this.tab == 1) {
                groupHolder.glyph.setVisibility(MainActivity.TAB_SONGS);
                groupHolder.glyph.setImageResource(R.drawable.ic_album);
                groupHolder.glyph.setColorFilter(Theme.label3(mainActivity), PorterDuff.Mode.SRC_IN);
                Thumb.load("file:" + group.coverPath + ":" + new File(group.coverPath).lastModified(), groupHolder.cover, new Thumb.Loader() {
                    @Override
                    public Bitmap load() {
                        return Thumb.decode(CoverReader.findCoverBytes(group.coverPath), 128);
                    }
                });
            } else {
                groupHolder.cover.setTag(null);
                groupHolder.cover.setImageDrawable(null);
                groupHolder.glyph.setVisibility(MainActivity.TAB_SONGS);
                groupHolder.glyph.setImageResource(MainActivity.this.tab == 2 ? R.drawable.ic_artist : R.drawable.ic_folder);
                groupHolder.glyph.setColorFilter(Theme.label2(mainActivity), PorterDuff.Mode.SRC_IN);
            }
            return view2;
        }
    }
}
