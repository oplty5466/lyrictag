package com.xjcheng.musictageditor.glass;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.webkit.CookieManager;
import com.xjcheng.musictageditor.glass.data.CardStore;
import com.xjcheng.musictageditor.glass.data.LinkStore;
import com.xjcheng.musictageditor.glass.ui.Spinner;
import com.xjcheng.musictageditor.glass.ui.Thumb;
import com.xjcheng.musictageditor.glass.ui.Ui;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/* 音乐下载：网易云 / QQ 音乐双列搜索、试听、后选音质下载 */
public class DownloadActivity extends BaseActivity {
    public static final int Q_96 = 0;
    public static final int Q_192 = 1;
    public static final int Q_44 = 2;
    private static final String[] QUALITY_LABELS = {"24bit 96kHz", "24bit 192kHz", "16bit 44kHz"};
    private static final String API_PROXY_SEARCH = CardStore.BASE + "/api/music/search";
    private static final String API_PROXY_COVER = CardStore.BASE + "/api/music/cover?url=";

    private EditText input;
    private TextView searchBtn;
    private TextView statusText;
    private LinearLayout columnsWrap;
    private LinearLayout neteaseCol;
    private LinearLayout qqCol;
    private TextView neteaseTitle;
    private TextView qqTitle;
    private Spinner neteaseSpin;
    private Spinner qqSpin;
    private LinearLayout downloadPanel;
    private ProgressBar progressBar;
    private TextView progressText;
    private TextView loginAction;
    private boolean wasLoggedIn = false;

    private int searchSeq = 0;
    private boolean downloading = false;
    private final List<ResultItem> neteaseResults = new ArrayList<>();
    private final List<ResultItem> qqResults = new ArrayList<>();
    private final Map<String, List<ResultItem>> cache = new HashMap<>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String lastKeyword = "";
    private boolean neteaseDone = false;
    private boolean qqDone = false;
    private boolean neteaseFailed = false;
    private boolean qqFailed = false;

    private MediaPlayer player;
    private String playingKey = "";
    private TextView playingBtn;
    private boolean previewLoading = false;

    static class ResultItem {
        String source;
        String id;
        String name;
        String player;
        String album;
        String cover;

        String key() {
            return this.source + ":" + this.id;
        }

        String sourceName() {
            return "qq".equals(this.source) ? "QQ 音乐" : "网易云音乐";
        }

        String pageType(int quality) {
            if ("qq".equals(this.source)) {
                return quality == Q_44 ? "b" : null;
            }
            if (quality == Q_96) {
                return "c";
            }
            if (quality == Q_192) {
                return "a";
            }
            return null;
        }

        int[] qualities() {
            if ("qq".equals(this.source)) {
                return new int[]{Q_44};
            }
            return new int[]{Q_192, Q_96};
        }
    }

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        buildUi();
        LinkStore.prefetchAsync(new Runnable() {
            @Override
            public void run() {
                if (!DownloadActivity.this.isFinishing()) {
                    DownloadActivity.this.updateLoginAction();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean loggedNow = is24LoggedIn();
        updateLoginAction();
        if (loggedNow && !this.wasLoggedIn) {
            Ui.toast(this, "登录成功");
        }
        this.wasLoggedIn = loggedNow;
    }

    @Override
    protected void onDestroy() {
        stopPreviewInternal();
        super.onDestroy();
    }

    private static boolean is24LoggedIn() {
        try {
            String origin = LinkStore.webOrigin();
            if (origin == null || origin.length() == 0) {
                return false;
            }
            String cookie = CookieManager.getInstance().getCookie(origin);
            if (cookie == null) {
                return false;
            }
            boolean hasToken = false;
            boolean hasAccount = false;
            String[] parts = cookie.split(";");
            for (String part : parts) {
                String item = part.trim();
                if (item.startsWith("token=") && item.length() > 6) {
                    hasToken = true;
                } else if (item.startsWith("account=") && item.length() > 8) {
                    hasAccount = true;
                }
            }
            return hasToken && hasAccount;
        } catch (Throwable th) {
            return false;
        }
    }

    private static String cookie24() {
        try {
            String origin = LinkStore.webOrigin();
            if (origin == null || origin.length() == 0) {
                return null;
            }
            String cookie = CookieManager.getInstance().getCookie(origin);
            if (cookie != null && cookie.length() > 0 && cookie.contains("token=")) {
                return cookie;
            }
        } catch (Throwable th) {
        }
        return null;
    }

    private static String get24Account() {
        try {
            String origin = LinkStore.webOrigin();
            if (origin == null || origin.length() == 0) {
                return "";
            }
            String cookie = CookieManager.getInstance().getCookie(origin);
            if (cookie == null) {
                return "";
            }
            String[] parts = cookie.split(";");
            for (String part : parts) {
                String item = part.trim();
                if (item.startsWith("account=")) {
                    String value = item.substring(8);
                    try {
                        return java.net.URLDecoder.decode(value, "UTF-8");
                    } catch (Throwable th) {
                        return value;
                    }
                }
            }
        } catch (Throwable th) {
        }
        return "";
    }

    private void updateLoginAction() {
        if (this.loginAction == null) {
            return;
        }
        boolean logged = is24LoggedIn();
        if (logged) {
            String account = get24Account();
            this.loginAction.setText(account != null && account.length() > 0 ? account : "已登录");
        } else {
            this.loginAction.setText("登录");
        }
        this.loginAction.setVisibility(View.VISIBLE);
    }

    private void openLogin() {
        if (!Net.require(this)) {
            return;
        }
        String url = LinkStore.go("login_page", null);
        if (url == null || url.length() == 0) {
            Ui.toast(this, "无法获取登录地址，请检查网络后重试");
            return;
        }
        Intent intent = new Intent(this, WebViewActivity.class);
        intent.putExtra(WebViewActivity.EXTRA_URL, url);
        intent.putExtra(WebViewActivity.EXTRA_TITLE, "登录");
        intent.putExtra(WebViewActivity.EXTRA_AUTH_TOGGLE, true);
        startActivity(intent);
    }

    private void buildUi() {
        final FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Theme.bg(this));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(0, Ui.statusBarHeight(this), 0, 0);

        LinearLayout nav = Ui.navBar(this, "音乐下载", "", null, "登录", new Runnable() {
            @Override
            public void run() {
                openLogin();
            }
        });
        ViewGroup navRight = (ViewGroup) nav.getChildAt(2);
        if (navRight != null && navRight.getChildCount() > 0 && navRight.getChildAt(0) instanceof TextView) {
            this.loginAction = (TextView) navRight.getChildAt(0);
            this.loginAction.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (!is24LoggedIn()) {
                        openLogin();
                    }
                }
            });
        }
        this.wasLoggedIn = is24LoggedIn();
        updateLoginAction();
        page.addView(nav, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(1);
        int pad = Ui.dp(this, 14.0f);
        content.setPadding(pad, Ui.dp(this, 4.0f), pad, Ui.dp(this, 120.0f));

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(0);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        this.input = Ui.fillEdit(this, "搜索歌曲名 / 歌手");
        this.input.setTextSize(2, 15.5f);
        this.input.setSingleLine(true);
        this.input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        this.input.setImeActionLabel("搜索", EditorInfo.IME_ACTION_SEARCH);
        this.input.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 11.0f), Ui.dp(this, 14.0f), Ui.dp(this, 11.0f));
        searchRow.addView(this.input, new LinearLayout.LayoutParams(0, Ui.dp(this, 46.0f), 1.0f));
        this.input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView textView, int actionId, KeyEvent keyEvent) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    hideKeyboard();
                    doSearch();
                    return true;
                }
                return false;
            }
        });
        this.input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (editable.length() == 0) {
                    DownloadActivity.this.searchBtn.setAlpha(0.9f);
                }
            }
        });

        this.searchBtn = Ui.text(this, "搜索", 15.5f, true, -1);
        this.searchBtn.setGravity(Gravity.CENTER);
        this.searchBtn.setBackground(Ui.roundBg(this, Theme.accent(this), 12.0f));
        Ui.touchScale(this.searchBtn);
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(Ui.dp(this, 70.0f), Ui.dp(this, 46.0f));
        sbLp.leftMargin = Ui.dp(this, 8.0f);
        searchRow.addView(this.searchBtn, sbLp);
        this.searchBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                hideKeyboard();
                doSearch();
            }
        });
        content.addView(searchRow);

        this.statusText = Ui.text(this, "输入歌曲名或歌手名，同时在网易云音乐与 QQ 音乐中搜索", 13.5f, false, Theme.label2(this));
        this.statusText.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(-1, -2);
        stLp.topMargin = Ui.dp(this, 12.0f);
        stLp.bottomMargin = Ui.dp(this, 4.0f);
        content.addView(this.statusText, stLp);
        TextView limitTip = Ui.text(this, "24bit 每日下载次数有限，登录后可获取更多额度。", 12.0f, false, Theme.label3(this));
        limitTip.setLineSpacing(Ui.dp(this, 2.0f), 1.2f);
        LinearLayout.LayoutParams ltLp = new LinearLayout.LayoutParams(-1, -2);
        ltLp.bottomMargin = Ui.dp(this, 10.0f);
        content.addView(limitTip, ltLp);

        this.columnsWrap = new LinearLayout(this);
        this.columnsWrap.setOrientation(0);
        this.columnsWrap.setBaselineAligned(false);

        // 左列：网易云音乐
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(1);
        LinearLayout leftHead = buildColumnHead("网易云音乐", true);
        this.neteaseCol = new LinearLayout(this);
        this.neteaseCol.setOrientation(1);
        left.addView(leftHead, new LinearLayout.LayoutParams(-1, -2));
        left.addView(this.neteaseCol, new LinearLayout.LayoutParams(-1, -2));

        // 右列：QQ 音乐
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(1);
        LinearLayout rightHead = buildColumnHead("QQ 音乐", false);
        this.qqCol = new LinearLayout(this);
        this.qqCol.setOrientation(1);
        right.addView(rightHead, new LinearLayout.LayoutParams(-1, -2));
        right.addView(this.qqCol, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams colLp1 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        colLp1.rightMargin = Ui.dp(this, 4.0f);
        this.columnsWrap.addView(left, colLp1);
        LinearLayout.LayoutParams colLp2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        colLp2.leftMargin = Ui.dp(this, 4.0f);
        this.columnsWrap.addView(right, colLp2);
        content.addView(this.columnsWrap);

        scroll.addView(content);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));

        this.downloadPanel = new LinearLayout(this);
        this.downloadPanel.setOrientation(1);
        this.downloadPanel.setBackground(new com.xjcheng.musictageditor.glass.ui.GlassDrawable(this, Ui.dp(this, 16.0f)));
        this.downloadPanel.setElevation(Ui.dp(this, 10.0f));
        int dpad = Ui.dp(this, 14.0f);
        this.downloadPanel.setPadding(dpad, Ui.dp(this, 12.0f), dpad, Ui.dp(this, 12.0f));
        this.progressText = Ui.text(this, "准备下载…", 13.5f, false, Theme.label(this));
        this.downloadPanel.addView(this.progressText);
        this.progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        this.progressBar.setMax(100);
        this.progressBar.setProgress(0);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 6.0f));
        pbLp.topMargin = Ui.dp(this, 8.0f);
        this.downloadPanel.addView(this.progressBar, pbLp);
        this.downloadPanel.setVisibility(8);
        this.downloadPanel.setAlpha(0.0f);
        FrameLayout.LayoutParams dpLp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        dpLp.leftMargin = Ui.dp(this, 16.0f);
        dpLp.rightMargin = Ui.dp(this, 16.0f);
        dpLp.bottomMargin = Ui.dp(this, 18.0f);
        root.addView(this.downloadPanel, dpLp);

        setContentView(root);
    }

    private LinearLayout buildColumnHead(String name, boolean left) {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(0);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 4.0f), Ui.dp(this, 4.0f), Ui.dp(this, 8.0f));
        View dot = new View(this);
        dot.setBackground(Ui.roundBg(this, left ? 0xffe60026 : 0xff12b7f5, 4.0f));
        head.addView(dot, new LinearLayout.LayoutParams(Ui.dp(this, 8.0f), Ui.dp(this, 8.0f)));
        TextView title = Ui.text(this, name, 14.5f, true, Theme.label(this));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        tlp.leftMargin = Ui.dp(this, 6.0f);
        head.addView(title, tlp);
        Spinner spinner = new Spinner(this);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(Ui.dp(this, 14.0f), Ui.dp(this, 14.0f));
        head.addView(spinner, slp);
        spinner.setVisibility(8);
        if (left) {
            this.neteaseTitle = title;
            this.neteaseSpin = spinner;
            title.setText("网易云音乐");
        } else {
            this.qqTitle = title;
            this.qqSpin = spinner;
            title.setText("QQ 音乐");
        }
        return head;
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && this.input != null) {
            imm.hideSoftInputFromWindow(this.input.getWindowToken(), 0);
        }
    }

    private void doSearch() {
        final String keyword = this.input.getText().toString().trim();
        if (keyword.length() == 0) {
            Ui.toast(this, "请输入歌曲名或歌手名");
            return;
        }
        if (!Net.require(this)) {
            return;
        }
        stopPreviewInternal();
        final int seq = ++this.searchSeq;
        this.lastKeyword = keyword;
        this.neteaseDone = false;
        this.qqDone = false;
        this.neteaseFailed = false;
        this.qqFailed = false;
        this.neteaseResults.clear();
        this.qqResults.clear();
        this.neteaseCol.removeAllViews();
        this.qqCol.removeAllViews();
        this.neteaseTitle.setText("网易云音乐 · 搜索中");
        this.qqTitle.setText("QQ 音乐 · 搜索中");
        this.neteaseSpin.setVisibility(0);
        this.qqSpin.setVisibility(0);
        this.neteaseSpin.start();
        this.qqSpin.start();
        Ui.setTextAnimated(this.statusText, "正在同时搜索网易云音乐与 QQ 音乐…");
        this.searchBtn.setEnabled(false);
        this.searchBtn.animate().alpha(0.6f).setDuration(120L).start();

        final long startTime = System.currentTimeMillis();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<ResultItem> netease = searchSource("netease", keyword);
                if (seq != DownloadActivity.this.searchSeq) {
                    return;
                }
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (seq != DownloadActivity.this.searchSeq || DownloadActivity.this.isFinishing()) {
                            return;
                        }
                        DownloadActivity.this.neteaseDone = true;
                        DownloadActivity.this.applySourceResult("netease", netease, startTime);
                    }
                });
            }
        }, "mtg-dl-netease").start();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<ResultItem> qq = searchSource("qq", keyword);
                if (seq != DownloadActivity.this.searchSeq) {
                    return;
                }
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (seq != DownloadActivity.this.searchSeq || DownloadActivity.this.isFinishing()) {
                            return;
                        }
                        DownloadActivity.this.qqDone = true;
                        DownloadActivity.this.applySourceResult("qq", qq, startTime);
                    }
                });
            }
        }, "mtg-dl-qq").start();
    }

    private void applySourceResult(String source, List<ResultItem> list, long startTime) {
        boolean isQq = "qq".equals(source);
        Spinner spin = isQq ? this.qqSpin : this.neteaseSpin;
        TextView title = isQq ? this.qqTitle : this.neteaseTitle;
        LinearLayout col = isQq ? this.qqCol : this.neteaseCol;
        List<ResultItem> target = isQq ? this.qqResults : this.neteaseResults;
        spin.stop();
        spin.setVisibility(8);
        target.clear();
        col.removeAllViews();
        if (list == null) {
            if (isQq) {
                this.qqFailed = true;
            } else {
                this.neteaseFailed = true;
            }
            title.setText((isQq ? "QQ 音乐" : "网易云音乐") + " · 失败");
            TextView err = Ui.text(this, "获取失败，请检查网络", 13.0f, false, Theme.label3(this));
            err.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f));
            col.addView(err);
        } else {
            target.addAll(list);
            title.setText((isQq ? "QQ 音乐" : "网易云音乐") + " · " + list.size() + " 首");
            if (list.isEmpty()) {
                TextView empty = Ui.text(this, "未找到相关歌曲", 13.0f, false, Theme.label3(this));
                empty.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 16.0f), Ui.dp(this, 4.0f), Ui.dp(this, 16.0f));
                col.addView(empty);
            } else {
                for (int i = 0; i < list.size(); i++) {
                    View row = buildCard(list.get(i));
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                    rlp.bottomMargin = Ui.dp(this, 8.0f);
                    col.addView(row, rlp);
                    row.setAlpha(0.0f);
                    row.setTranslationY(Ui.dp(this, 10.0f));
                    row.animate().alpha(1.0f).translationY(0.0f).setStartDelay(Math.min(i, 8) * 22L).setDuration(240L).start();
                }
            }
        }
        if (this.neteaseDone && this.qqDone) {
            this.searchBtn.setEnabled(true);
            this.searchBtn.animate().alpha(1.0f).setDuration(120L).start();
            if (this.neteaseResults.isEmpty() && this.qqResults.isEmpty()) {
                if (this.neteaseFailed && this.qqFailed) {
                    Ui.setTextAnimated(this.statusText, "搜索服务暂时不可用，请检查网络后重试");
                } else {
                    Ui.setTextAnimated(this.statusText, "未找到「" + this.lastKeyword + "」相关歌曲，可减少关键词或只搜歌名重试");
                }
            } else {
                Ui.setTextAnimated(this.statusText, "网易云 " + this.neteaseResults.size() + " 首 · QQ 音乐 " + this.qqResults.size() + " 首，点击「下载」后再选音质");
            }
        } else {
            Ui.setTextAnimated(this.statusText, "已返回部分结果，另一音源搜索中…");
        }
    }

    private List<ResultItem> searchSource(String source, String keyword) {
        String cacheKey = source + "|" + keyword;
        List<ResultItem> cached = this.cache.get(cacheKey);
        if (cached != null) {
            return new ArrayList<>(cached);
        }
        List<ResultItem> list = fetchFromProxy(source, keyword);
        if (list == null) {
            list = fetchDirect(source, keyword);
        }
        if (list != null) {
            this.cache.put(cacheKey, list);
        }
        return list;
    }

    private List<ResultItem> fetchFromProxy(String source, String keyword) {
        try {
            String url = API_PROXY_SEARCH + "?q=" + Uri.encode(keyword) + "&src=" + source;
            String resp = httpGet(url, 4000, 8000, null);
            if (resp == null || resp.length() == 0) {
                return null;
            }
            JSONObject json = new JSONObject(resp);
            if (!json.optBoolean("status")) {
                return null;
            }
            return parseItems(json.optJSONArray("result"), source);
        } catch (Throwable unused) {
            return null;
        }
    }

    private List<ResultItem> fetchDirect(String source, String keyword) {
        try {
            String api = LinkStore.t("qq".equals(source) ? "music_search_qq" : "music_search_netease");
            if (api == null || api.length() == 0) {
                return null;
            }
            JSONObject body = new JSONObject();
            body.put("keyword", keyword);
            body.put("page", 1);
            String resp = httpPost(api, body.toString());
            if (resp == null) {
                return null;
            }
            JSONObject json = new JSONObject(resp);
            if (!json.optBoolean("status")) {
                return null;
            }
            return parseItems(json.optJSONArray("result"), source);
        } catch (Throwable unused) {
            return null;
        }
    }

    private List<ResultItem> parseItems(JSONArray arr, String source) {
        if (arr == null) {
            return null;
        }
        List<ResultItem> list = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) {
                continue;
            }
            ResultItem item = new ResultItem();
            item.source = source;
            item.id = o.optString("id", "");
            item.name = o.optString("name", "");
            item.player = o.optString("player", "");
            item.album = o.optString("album", "");
            item.cover = o.optString("cover", "");
            if (item.id.length() > 0 && item.name.length() > 0) {
                list.add(item);
            }
        }
        return list;
    }

    private View buildCard(final ResultItem item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(1);
        card.setBackground(new com.xjcheng.musictageditor.glass.ui.GlassDrawable(this, Ui.dp(this, 13.0f)));
        int cp = Ui.dp(this, 9.0f);
        card.setPadding(cp, cp, cp, cp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(0);
        top.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout coverBox = new FrameLayout(this);
        coverBox.setBackground(Ui.roundBg(this, Theme.fill(this), 9.0f));
        ImageView placeholder = Ui.icon(this, R.drawable.ic_music, Theme.label3(this), 22);
        coverBox.addView(placeholder, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Ui.roundedImage(cover, Ui.dp(this, 9.0f));
        coverBox.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        top.addView(coverBox, new LinearLayout.LayoutParams(Ui.dp(this, 44.0f), Ui.dp(this, 44.0f)));
        if (item.cover != null && item.cover.length() > 0) {
            String coverUrl = item.cover;
            if (coverUrl.contains("music.126.net")) {
                coverUrl = coverUrl + (coverUrl.contains("?") ? "&" : "?") + "param=120y120";
            }
            Thumb.loadUrl(cover, API_PROXY_COVER + Uri.encode(coverUrl));
        }
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(1);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        ilp.leftMargin = Ui.dp(this, 8.0f);
        TextView title = Ui.text(this, item.name, 14.0f, true, Theme.label(this));
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        highlight(title, item.name, this.lastKeyword);
        info.addView(title);
        String sub = item.player == null ? "" : item.player;
        if (sub.length() == 0 && item.album != null) {
            sub = item.album;
        }
        TextView subTv = Ui.text(this, sub, 12.5f, false, Theme.label2(this));
        subTv.setMaxLines(1);
        subTv.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 3.0f);
        info.addView(subTv, slp);
        top.addView(info, ilp);
        card.addView(top, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(0);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams alps = new LinearLayout.LayoutParams(-1, -2);
        alps.topMargin = Ui.dp(this, 8.0f);
        card.addView(actions, alps);

        final TextView previewBtn = Ui.text(this, "试听", 13.5f, true, Theme.accent(this));
        previewBtn.setGravity(Gravity.CENTER);
        previewBtn.setSingleLine(true);
        previewBtn.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 7.0f), Ui.dp(this, 4.0f), Ui.dp(this, 7.0f));
        previewBtn.setBackground(Ui.roundBg(this, Theme.fill(this), 9.0f));
        previewBtn.setClickable(true);
        Ui.touchScale(previewBtn);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        actions.addView(previewBtn, plp);
        if (PlayingHolder.isPlaying(item.key())) {
            previewBtn.setText("停止");
            this.playingBtn = previewBtn;
        } else if (PlayingHolder.isLoading(item.key())) {
            previewBtn.setText("加载中…");
            this.playingBtn = previewBtn;
        }
        previewBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                togglePreview(item, previewBtn);
            }
        });

        final TextView downloadBtn = Ui.text(this, "下载", 13.5f, true, -1);
        downloadBtn.setGravity(Gravity.CENTER);
        downloadBtn.setSingleLine(true);
        downloadBtn.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 7.0f), Ui.dp(this, 4.0f), Ui.dp(this, 7.0f));
        GradientDrawable dbg = new GradientDrawable();
        dbg.setCornerRadius(Ui.dp(this, 9.0f));
        dbg.setColor(Theme.accent(this));
        downloadBtn.setBackground(dbg);
        downloadBtn.setClickable(true);
        Ui.touchScale(downloadBtn);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        dlp.leftMargin = Ui.dp(this, 6.0f);
        actions.addView(downloadBtn, dlp);
        downloadBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                chooseQualityAndDownload(item);
            }
        });
        Ui.touchPress(card);
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View view) {
                if (!Net.require(DownloadActivity.this)) {
                    return true;
                }
                int q = item.qualities()[0];
                String qtype = item.pageType(q);
                String go = LinkStore.go("music_page", qtype + "/" + item.id);
                if (go.length() == 0) {
                    Ui.toast(DownloadActivity.this, "无法获取页面地址，请检查网络后重试");
                    return true;
                }
                openWeb(go, item.name);
                return true;
            }
        });
        return card;
    }

    /* 试听状态共享：列表重新渲染时仍能恢复按钮文字 */
    private static class PlayingHolder {
        static String key = "";
        static String loadingKey = "";

        static boolean isPlaying(String k) {
            return key.equals(k) && key.length() > 0;
        }

        static boolean isLoading(String k) {
            return loadingKey.equals(k) && loadingKey.length() > 0;
        }
    }

    private void chooseQualityAndDownload(final ResultItem item) {
        final int[] qs = item.qualities();
        if (qs.length == 1) {
            startDownload(item, qs[0]);
            return;
        }
        String[] labels = new String[qs.length];
        for (int i = 0; i < qs.length; i++) {
            labels[i] = QUALITY_LABELS[qs[i]] + "（" + item.sourceName() + "）";
        }
        final Runnable[] runs = new Runnable[qs.length];
        for (int i = 0; i < qs.length; i++) {
            final int q = qs[i];
            runs[i] = new Runnable() {
                @Override
                public void run() {
                    startDownload(item, q);
                }
            };
        }
        Ui.actionSheet(this, "选择下载音质 · " + item.name, labels, runs).show();
    }

    private void highlight(TextView tv, String text, String keyword) {
        if (keyword == null || keyword.length() == 0) {
            tv.setText(text);
            return;
        }
        try {
            SpannableString ss = new SpannableString(text);
            String lowerText = text.toLowerCase(Locale.ROOT);
            String lowerKw = keyword.toLowerCase(Locale.ROOT);
            int from = 0;
            boolean any = false;
            while (true) {
                int idx = lowerText.indexOf(lowerKw, from);
                if (idx < 0) {
                    break;
                }
                ss.setSpan(new ForegroundColorSpan(Theme.accent(this)), idx, idx + lowerKw.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                any = true;
                from = idx + lowerKw.length();
            }
            tv.setText(any ? ss : text);
        } catch (Throwable unused) {
            tv.setText(text);
        }
    }

    private void openWeb(String url, String title) {
        Intent intent = new Intent(this, WebViewActivity.class);
        intent.putExtra(WebViewActivity.EXTRA_URL, url);
        intent.putExtra(WebViewActivity.EXTRA_TITLE, title);
        startActivity(intent);
    }

    private void showVerifyDialog(final String pageUrl, String message) {
        Dialog dialog = Ui.dialog(this, "需要完成人机验证", message, "前往验证", new Runnable() {
            @Override
            public void run() {
                openWeb(pageUrl, "人机验证");
            }
        }, "取消");
        dialog.show();
    }

    /* ===================== 试听 ===================== */

    private void togglePreview(final ResultItem item, final TextView btn) {
        String key = item.key();
        if (PlayingHolder.isPlaying(key)) {
            stopPreviewInternal();
            return;
        }
        if (previewLoading && PlayingHolder.isLoading(key)) {
            return;
        }
        if (!Net.require(this)) {
            return;
        }
        stopPreviewInternal();
        final int seq = this.searchSeq;
        previewLoading = true;
        PlayingHolder.loadingKey = key;
        this.playingBtn = btn;
        btn.setText("加载中…");
        final int q = item.qualities()[0];
        final String type = item.pageType(q);
        final String pageKey = type + "/" + item.id;
        final String goPage = LinkStore.go("music_page", pageKey);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String pageUrl = LinkStore.t("music_page", pageKey);
                String url = resolveOfficialPreview(item);
                if (url.length() == 0) {
                    String html = pageUrl.length() == 0 ? null : httpGet(pageUrl);
                    if (html == null || (!isVerifyPage(html) && extractItemMusic(html) == null)) {
                        String retry = httpGet(pageUrl);
                        if (retry != null && (html == null || isVerifyPage(retry) || extractItemMusic(retry) != null)) {
                            html = retry;
                        }
                    }
                    JSONObject music = html == null ? null : extractItemMusic(html);
                    url = music == null ? "" : music.optString("url", "");
                    final boolean verify = html != null && music == null && isVerifyPage(html);
                    final boolean networkFail = html == null;
                    final String finalUrl0 = url;
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            finishPreviewLoad(key, seq, btn, finalUrl0, verify, networkFail, goPage.length() > 0 ? goPage : pageUrl);
                        }
                    });
                    return;
                }
                final String finalUrl = url;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        finishPreviewLoad(key, seq, btn, finalUrl, false, false, goPage.length() > 0 ? goPage : pageUrl);
                    }
                });
            }
        }, "mtg-dl-preview").start();
    }

    private void finishPreviewLoad(String key, int seq, TextView btn, String url, boolean verify, boolean networkFail, String pageUrl) {
        previewLoading = false;
        if (isFinishing()) {
            return;
        }
        if (PlayingHolder.loadingKey.equals(key)) {
            PlayingHolder.loadingKey = "";
        }
        if (seq != DownloadActivity.this.searchSeq) {
            if (btn != null) {
                btn.setText("试听");
            }
            return;
        }
        if (url.length() == 0) {
            if (btn != null) {
                btn.setText("试听");
            }
            if (DownloadActivity.this.playingBtn == btn) {
                DownloadActivity.this.playingBtn = null;
            }
            if (verify) {
                showVerifyDialog(pageUrl, "音乐服务要求完成人机验证，可前往网页完成验证后返回重试，或直接下载该歌曲。");
            } else if (networkFail) {
                Ui.toast(this, "网络异常，暂时无法加载试听，请稍后重试");
            } else {
                Ui.toast(this, "暂时无法获取试听链接，可能该音质暂无音源，请稍后重试或换个版本");
            }
            return;
        }
        startStreaming(key, url, btn, pageUrl);
    }

    private String resolveOfficialPreview(ResultItem item) {
        try {
            String kw = (item.name + " " + (item.player == null ? "" : item.player)).trim();
            String searchUrl = LinkStore.t("netease_search", "?s=" + Uri.encode(kw) + "&type=1&limit=8&offset=0");
            if (searchUrl.length() == 0) {
                return "";
            }
            String resp = httpGet(searchUrl, 3500, 5000, null);
            if (resp == null || resp.length() == 0) {
                return "";
            }
            JSONObject result = new JSONObject(resp).optJSONObject("result");
            JSONArray songs = result == null ? null : result.optJSONArray("songs");
            if (songs == null || songs.length() == 0) {
                return "";
            }
            String targetName = normalizeName(item.name);
            String targetArtist = normalizeName(item.player);
            long bestId = 0;
            int bestScore = Integer.MIN_VALUE;
            for (int i = 0; i < songs.length(); i++) {
                JSONObject s = songs.optJSONObject(i);
                if (s == null) {
                    continue;
                }
                long id = s.optLong("id", 0);
                if (id <= 0) {
                    continue;
                }
                String name = normalizeName(s.optString("name", ""));
                int score = 0;
                if (targetName.length() > 0 && name.equals(targetName)) {
                    score += 4;
                } else if (targetName.length() > 0 && (name.contains(targetName) || targetName.contains(name))) {
                    score += 2;
                } else {
                    score -= 2;
                }
                StringBuilder artists = new StringBuilder();
                JSONArray ar = s.optJSONArray("artists");
                if (ar != null) {
                    for (int j = 0; j < ar.length(); j++) {
                        JSONObject a = ar.optJSONObject(j);
                        if (a != null) {
                            artists.append(normalizeName(a.optString("name", "")));
                        }
                    }
                }
                String aNorm = artists.toString();
                if (targetArtist.length() > 0 && aNorm.length() > 0 && (aNorm.contains(targetArtist) || targetArtist.contains(aNorm))) {
                    score += 3;
                }
                if (s.optInt("fee", 0) == 0) {
                    score += 1;
                }
                if (score > bestScore) {
                    bestScore = score;
                    bestId = id;
                }
            }
            if (bestId <= 0) {
                return "";
            }
            String streamUrl = LinkStore.go("netease_stream", bestId + ".mp3");
            if (streamUrl.length() == 0) {
                return "";
            }
            return resolveAudioUrl(streamUrl);
        } catch (Throwable unused) {
            return "";
        }
    }

    private static String normalizeName(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(Locale.ROOT).replaceAll("[\\s()（）\\[\\]【】·'\"\\-]", "");
    }

    private static String resolveAudioUrl(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(3500);
            conn.setReadTimeout(5000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Range", "bytes=0-1");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Chrome/120 Mobile Safari/537.36");
            int code = conn.getResponseCode();
            String ct = conn.getContentType();
            String finalUrl = conn.getURL().toString();
            if ((code == 200 || code == 206) && ct != null && ct.toLowerCase(Locale.ROOT).startsWith("audio")) {
                return finalUrl;
            }
            return "";
        } catch (Throwable unused) {
            return "";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static boolean isVerifyPage(String html) {
        if (html == null) {
            return false;
        }
        String lower = html.toLowerCase(Locale.ROOT);
        return html.contains("人机验证") || html.contains("安全验证") || lower.contains("captcha") || lower.contains("geetest") || lower.contains("challenge-platform") || lower.contains("cf-challenge");
    }

    private void startStreaming(final String key, final String url, final TextView btn, final String pageUrl) {
        stopPreviewInternal();
        try {
            final MediaPlayer mp = new MediaPlayer();
            this.player = mp;
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            PlayingHolder.key = key;
            this.playingKey = key;
            this.playingBtn = btn;
            btn.setText("停止");
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer mediaPlayer) {
                    try {
                        mediaPlayer.start();
                    } catch (Throwable ignored) {
                    }
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mediaPlayer) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            stopPreviewInternal();
                        }
                    });
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mediaPlayer, int what, int extra) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            DownloadActivity.this.stopPreviewInternal();
                            Ui.toast(DownloadActivity.this, "试听失败，请检查网络或稍后重试");
                        }
                    });
                    return true;
                }
            });
            mp.setDataSource(url);
            mp.prepareAsync();
        } catch (Throwable th) {
            stopPreviewInternal();
            Ui.toast(this, "试听失败，请检查网络或稍后重试");
        }
    }

    private void stopPreviewInternal() {
        previewLoading = false;
        PlayingHolder.loadingKey = "";
        PlayingHolder.key = "";
        this.playingKey = "";
        if (this.player != null) {
            try {
                this.player.stop();
            } catch (Throwable ignored) {
            }
            try {
                this.player.release();
            } catch (Throwable ignored2) {
            }
            this.player = null;
        }
        if (this.playingBtn != null) {
            try {
                this.playingBtn.setText("试听");
            } catch (Throwable ignored3) {
            }
            this.playingBtn = null;
        }
    }

    /* ===================== 下载 ===================== */

    private void startDownload(final ResultItem item, final int quality) {
        if (!Net.require(this)) {
            return;
        }
        if (this.downloading) {
            Ui.toast(this, "当前有下载任务正在进行，请稍候");
            return;
        }
        stopPreviewInternal();
        final String type = item.pageType(quality);
        if (type == null) {
            Ui.toast(this, "该音源不支持所选音质");
            return;
        }
        final String pageKey = type + "/" + item.id;
        final String pageGo = LinkStore.go("music_page", pageKey);
        this.downloading = true;
        showPanel("正在获取：" + item.name + " · " + QUALITY_LABELS[quality], 0);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String failMsg = null;
                String needVerify = null;
                String pageUrl = LinkStore.t("music_page", pageKey);
                try {
                    String html = pageUrl.length() == 0 ? null : httpGet(pageUrl);
                    if (html != null && !isVerifyPage(html) && extractItemMusic(html) == null) {
                        String retry = httpGet(pageUrl);
                        if (retry != null && (isVerifyPage(retry) || extractItemMusic(retry) != null)) {
                            html = retry;
                        }
                    }
                    if (html == null) {
                        failMsg = "无法访问音乐服务，请检查网络后重试";
                    } else {
                        JSONObject music = extractItemMusic(html);
                        if (music == null) {
                            if (isVerifyPage(html)) {
                                needVerify = "音乐服务要求完成人机验证，可点击「前往验证」在页面中完成验证，或返回改选其他音质。";
                            } else {
                                failMsg = "暂时无法获取下载链接，请稍后重试或改选其他音质";
                            }
                        } else {
                            String name = music.optString("name", item.name);
                            String player = music.optString("player", item.player);
                            String album = music.optString("album", item.album);
                            String url = music.optString("url", "");
                            String format = music.optString("format", "flac");
                            if (url.length() == 0) {
                                failMsg = "该音质暂无下载链接，请稍后重试或改选其他音质";
                            } else {
                                JSONObject body = new JSONObject();
                                body.put("type", type);
                                body.put("name", name);
                                body.put("player", player);
                                body.put("album", album);
                                String downloadApi = LinkStore.t("music_download_api");
                                String resp = downloadApi.length() == 0 ? null : httpPost(downloadApi, body.toString());
                                String checkMsg = null;
                                if (resp != null) {
                                    try {
                                        JSONObject rj = new JSONObject(resp);
                                        String result = rj.optString("result", "");
                                        if (!rj.optBoolean("status", false) || "limit".equals(result)) {
                                            checkMsg = "limit".equals(result) ? "今日下载额度已用完，请明天再试；登录后可获取更多额度。" : "音乐服务暂时限制了本次下载，请稍后重试或前往网页完成验证。";
                                        }
                                    } catch (Throwable unused) {
                                        checkMsg = "音乐服务返回异常，请稍后重试";
                                    }
                                } else {
                                    checkMsg = "无法提交下载请求，请检查网络后重试";
                                }
                                if (checkMsg != null) {
                                    failMsg = checkMsg;
                                } else {
                                    failMsg = downloadFile(url, name, player, format);
                                }
                            }
                        }
                    }
                } catch (Throwable th) {
                    failMsg = "下载失败：网络异常，请稍后重试";
                }
                final String finalFail = failMsg;
                final String finalVerify = needVerify;
                final String finalPage = pageGo.length() > 0 ? pageGo : pageUrl;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        DownloadActivity.this.downloading = false;
                        if (DownloadActivity.this.isFinishing()) {
                            return;
                        }
                        if (finalVerify != null) {
                            hidePanel();
                            DownloadActivity.this.showVerifyDialog(finalPage, finalVerify);
                        } else if (finalFail != null) {
                            DownloadActivity.this.showPanel(finalFail, -1);
                            Ui.toast(DownloadActivity.this, finalFail);
                            DownloadActivity.this.autoHidePanel(2600L);
                        }
                    }
                });
            }
        }, "mtg-dl-task").start();
    }

    /* 返回 null 表示成功，否则返回失败提示 */
    private String downloadFile(String url, String name, String player, String format) {
        HttpURLConnection conn = null;
        InputStream in = null;
        OutputStream out = null;
        File tmp = null;
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "歌词标签下载");
            if (!dir.exists() && !dir.mkdirs()) {
                dir = new File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "歌词标签下载");
                if (!dir.exists()) {
                    dir.mkdirs();
                }
            }
            if (!dir.canWrite()) {
                return "存储空间不可写，无法保存文件";
            }
            String safeName = sanitize(name + (player.length() > 0 ? " - " + player : "")) + "." + sanitizeExt(format);
            File target = new File(dir, safeName);
            int n = 1;
            while (target.exists()) {
                target = new File(dir, stripExt(safeName) + " (" + n + ")." + sanitizeExt(format));
                n++;
            }
            tmp = new File(dir, ".dl_" + System.nanoTime() + ".tmp");
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(25000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Chrome/120 Mobile Safari/537.36");
            String origin = LinkStore.webOrigin();
            if (origin.length() > 0) {
                conn.setRequestProperty("Referer", origin);
            }
            String fileCookie = cookieFor(url);
            if (fileCookie != null) {
                if (url.startsWith(CardStore.BASE)) {
                    conn.setRequestProperty("X-LT-Cookie", fileCookie);
                } else {
                    conn.setRequestProperty("Cookie", fileCookie);
                }
            }
            int code = conn.getResponseCode();
            if (code != 200) {
                return "下载失败（HTTP " + code + "）";
            }
            long total = conn.getContentLengthLong();
            in = conn.getInputStream();
            out = new java.io.BufferedOutputStream(new FileOutputStream(tmp), 131072);
            byte[] buf = new byte[131072];
            long done = 0;
            int lastPercent = -1;
            int read;
            while ((read = in.read(buf)) > 0) {
                out.write(buf, 0, read);
                done += read;
                int percent = total > 0 ? (int) (done * 100 / total) : 0;
                if (percent != lastPercent) {
                    lastPercent = percent;
                    final int p = percent;
                    final String text = total > 0 ? ("正在下载 " + percent + "% · " + name) : ("正在下载 · 已获取 " + (done / 1024) + " KB");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            DownloadActivity.this.updatePanel(text, p);
                        }
                    });
                }
            }
            out.flush();
            out.close();
            out = null;
            in.close();
            in = null;
            if (!tmp.renameTo(target)) {
                FileOutputStream fos = new FileOutputStream(target);
                FileInputStream fis = new FileInputStream(tmp);
                byte[] b = new byte[131072];
                int r;
                while ((r = fis.read(b)) > 0) {
                    fos.write(b, 0, r);
                }
                fis.close();
                fos.close();
                tmp.delete();
            }
            tmp = null;
            try {
                MediaScannerConnection.scanFile(getApplicationContext(), new String[]{target.getAbsolutePath()}, null, null);
            } catch (Throwable unused) {
            }
            final String path = target.getAbsolutePath();
            final long sizeKb = target.length() / 1024;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    DownloadActivity.this.showPanel("下载完成：" + path + "（" + sizeKb + " KB）", 100);
                    Ui.toast(DownloadActivity.this, "下载完成，已保存至「歌词标签下载」");
                    DownloadActivity.this.autoHidePanel(4200L);
                }
            });
            return null;
        } catch (Throwable th) {
            return "下载失败：" + (th.getMessage() == null ? "网络异常" : th.getMessage());
        } finally {
            try {
                if (out != null) {
                    out.close();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable ignored2) {
            }
            if (conn != null) {
                conn.disconnect();
            }
            if (tmp != null) {
                tmp.delete();
            }
        }
    }

    private String stripExt(String name) {
        int i = name.lastIndexOf(46);
        return i > 0 ? name.substring(0, i) : name;
    }

    private String sanitize(String s) {
        if (s == null) {
            return "未知歌曲";
        }
        String r = s.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        if (r.length() == 0) {
            r = "未知歌曲";
        }
        if (r.length() > 70) {
            r = r.substring(0, 70);
        }
        return r;
    }

    private String sanitizeExt(String s) {
        if (s == null) {
            return "flac";
        }
        String r = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return r.length() == 0 ? "flac" : r;
    }

    private void showPanel(String text, int progress) {
        this.downloadPanel.animate().cancel();
        if (this.downloadPanel.getVisibility() != 0) {
            this.downloadPanel.setVisibility(0);
            this.downloadPanel.setAlpha(0.0f);
            this.downloadPanel.setTranslationY(Ui.dp(this, 20.0f));
            this.downloadPanel.animate().alpha(1.0f).translationY(0.0f).setDuration(220L).start();
        }
        this.progressText.setText(text);
        if (progress >= 0) {
            this.progressBar.setVisibility(0);
            this.progressBar.setProgress(progress);
        } else {
            this.progressBar.setVisibility(8);
        }
    }

    private void updatePanel(String text, int progress) {
        this.progressText.setText(text);
        if (progress > 0) {
            this.progressBar.setVisibility(0);
            this.progressBar.setProgress(progress);
        }
    }

    private void hidePanel() {
        if (this.downloadPanel.getVisibility() != 0) {
            return;
        }
        this.downloadPanel.animate().cancel();
        this.downloadPanel.animate().alpha(0.0f).translationY(Ui.dp(this, 16.0f)).setDuration(200L).withEndAction(new Runnable() {
            @Override
            public void run() {
                DownloadActivity.this.downloadPanel.setVisibility(8);
            }
        }).start();
    }

    private void autoHidePanel(long delay) {
        this.ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!DownloadActivity.this.downloading) {
                    DownloadActivity.this.hidePanel();
                }
            }
        }, delay);
    }

    private static String cookieFor(String url) {
        if (url == null) {
            return null;
        }
        if (url.startsWith(CardStore.BASE) || LinkStore.isWebHost(url)) {
            return cookie24();
        }
        return null;
    }

    private static String httpGet(String url) {
        return httpGet(url, 8000, 12000, null);
    }

    private static String httpGet(String url, int connectMs, int readMs, String referer) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Chrome/120 Mobile Safari/537.36");
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
            String getCookie = cookieFor(url);
            if (getCookie != null) {
                if (url.startsWith(CardStore.BASE)) {
                    conn.setRequestProperty("X-LT-Cookie", getCookie);
                } else {
                    conn.setRequestProperty("Cookie", getCookie);
                }
            }
            if (referer != null) {
                conn.setRequestProperty("Referer", referer);
            }
            int httpCode = conn.getResponseCode();
            if (httpCode == 410) {
                LinkStore.invalidate();
            }
            if (httpCode != 200) {
                return null;
            }
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            in.close();
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable unused) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String httpPost(String url, String json) {
        HttpURLConnection conn = null;
        try {
            byte[] payload = json.getBytes(StandardCharsets.UTF_8);
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Chrome/120 Mobile Safari/537.36");
            String postCookie = cookieFor(url);
            if (postCookie != null) {
                if (url.startsWith(CardStore.BASE)) {
                    conn.setRequestProperty("X-LT-Cookie", postCookie);
                } else {
                    conn.setRequestProperty("Cookie", postCookie);
                }
            }
            OutputStream out = conn.getOutputStream();
            out.write(payload);
            out.flush();
            out.close();
            int postCode = conn.getResponseCode();
            if (postCode == 410) {
                LinkStore.invalidate();
            }
            if (postCode != 200) {
                return null;
            }
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            in.close();
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable unused) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /* 从详情页的 Next.js 飞行数据中解析 itemMusic 对象 */
    static JSONObject extractItemMusic(String html) {
        try {
            int idx = html.indexOf("itemMusic");
            if (idx < 0) {
                return null;
            }
            int start = html.indexOf('{', idx);
            if (start < 0) {
                return null;
            }
            int depth = 0;
            int k = start;
            int len = html.length();
            while (k < len) {
                char c = html.charAt(k);
                if (c == '\\') {
                    k += 2;
                    continue;
                }
                if (c == '{') {
                    depth++;
                } else if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        break;
                    }
                }
                k++;
            }
            if (k >= len) {
                return null;
            }
            String seg = html.substring(start, k + 1);
            return new JSONObject(unescapeJson(seg));
        } catch (Throwable unused) {
            return null;
        }
    }

    private static String unescapeJson(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        int i = 0;
        int len = s.length();
        while (i < len) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < len) {
                char n = s.charAt(i + 1);
                if (n == '"') {
                    sb.append('"');
                    i += 2;
                    continue;
                }
                if (n == '\\') {
                    sb.append('\\');
                    i += 2;
                    continue;
                }
                if (n == '/') {
                    sb.append('/');
                    i += 2;
                    continue;
                }
                if (n == 'u' && i + 5 < len) {
                    try {
                        sb.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
                        i += 6;
                        continue;
                    } catch (Throwable ignored) {
                    }
                }
                if (n == 'n') {
                    sb.append('\n');
                    i += 2;
                    continue;
                }
                if (n == 't') {
                    sb.append('\t');
                    i += 2;
                    continue;
                }
                if (n == 'r') {
                    sb.append('\r');
                    i += 2;
                    continue;
                }
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }
}
