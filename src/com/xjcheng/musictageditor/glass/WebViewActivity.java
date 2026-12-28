package com.xjcheng.musictageditor.glass;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.xjcheng.musictageditor.glass.data.LinkStore;
import com.xjcheng.musictageditor.glass.ui.Ui;

/* 应用内网页：用于 24bit 音乐库页面与人工验证 */
public class WebViewActivity extends BaseActivity {
    public static final String EXTRA_URL = "url";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_AUTH_TOGGLE = "auth_toggle";

    private WebView webView;
    private ProgressBar progressBar;
    private static final String HIDE_HOME_JS = "(function(){try{var o=location.origin;var as=document.querySelectorAll('a');for(var i=0;i<as.length;i++){var a=as[i];var t=(a.textContent||'').replace(/\\s+/g,'');var h=a.getAttribute('href')||'';if(t.indexOf('回首页')>=0||t.indexOf('返回首页')>=0){a.style.display='none';}if(h==='/'||h==='/index'||h===o+'/'||h.indexOf(o+'/?')===0){a.addEventListener('click',function(e){e.preventDefault();e.stopPropagation();},true);}}}catch(e){}})();";
    private TextView authAction;
    private boolean authToggle;
    private boolean sawAuthPage;
    private boolean loginFinished;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String url = getIntent() != null ? getIntent().getStringExtra(EXTRA_URL) : null;
        String title = getIntent() != null ? getIntent().getStringExtra(EXTRA_TITLE) : null;
        this.authToggle = getIntent() != null && getIntent().getBooleanExtra(EXTRA_AUTH_TOGGLE, false);
        if (LinkStore.webOrigin().length() == 0) {
            LinkStore.prefetchAsync(null);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Theme.bg(this));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(0, Ui.statusBarHeight(this), 0, 0);

        LinearLayout nav = Ui.navBar(this, title == null || title.length() == 0 ? "网页" : title, "", null, this.authToggle ? "注册" : null, new Runnable() {
            @Override
            public void run() {
                if (WebViewActivity.this.webView == null) {
                    return;
                }
                if (!Net.require(WebViewActivity.this)) {
                    return;
                }
                String cur = WebViewActivity.this.webView.getUrl();
                String next = (cur != null && cur.contains("/register")) ? LinkStore.go("login_page", null) : LinkStore.go("register_page", null);
                if (next == null || next.length() == 0) {
                    Ui.toast(WebViewActivity.this, "无法获取页面地址，请检查网络后重试");
                    return;
                }
                WebViewActivity.this.webView.loadUrl(next);
            }
        });
        if (this.authToggle) {
            try {
                View right = nav.getChildAt(2);
                if (right instanceof android.view.ViewGroup && ((android.view.ViewGroup) right).getChildCount() > 0 && ((android.view.ViewGroup) right).getChildAt(0) instanceof TextView) {
                    this.authAction = (TextView) ((android.view.ViewGroup) right).getChildAt(0);
                }
            } catch (Throwable ignored) {
            }
        }
        page.addView(nav, new LinearLayout.LayoutParams(-1, -2));

        this.progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        this.progressBar.setMax(100);
        this.progressBar.setProgress(0);
        page.addView(this.progressBar, new LinearLayout.LayoutParams(-1, Ui.dp(this, 3.0f)));

        this.webView = new WebView(this);
        this.webView.setBackgroundColor(Theme.bg(this));
        WebSettings settings = this.webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setUserAgentString(settings.getUserAgentString() + " LyricTag/6.2.15Beta");

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(this.webView, true);

        this.webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                WebViewActivity.this.progressBar.setProgress(newProgress);
                WebViewActivity.this.progressBar.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            }
        });
        this.webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                WebViewActivity.this.progressBar.setVisibility(View.GONE);
                if (WebViewActivity.this.authToggle) {
                    boolean isRegister = url != null && url.contains("/register");
                    boolean isLogin = url != null && url.contains("/login");
                    if (isLogin || isRegister) {
                        WebViewActivity.this.sawAuthPage = true;
                        try {
                            view.evaluateJavascript(HIDE_HOME_JS, null);
                        } catch (Throwable ignored) {
                        }
                    }
                    if (WebViewActivity.this.authAction != null) {
                        if (isRegister) {
                            WebViewActivity.this.authAction.setVisibility(View.VISIBLE);
                            WebViewActivity.this.authAction.setText("登录");
                        } else if (isLogin) {
                            WebViewActivity.this.authAction.setVisibility(View.VISIBLE);
                            WebViewActivity.this.authAction.setText("注册");
                        } else {
                            WebViewActivity.this.authAction.setVisibility(View.GONE);
                        }
                    }
                    if (!WebViewActivity.this.loginFinished && WebViewActivity.this.sawAuthPage && isLoggedIn24()) {
                        WebViewActivity.this.loginFinished = true;
                        try {
                            CookieManager.getInstance().flush();
                        } catch (Throwable ignored) {
                        }
                        WebViewActivity.this.setResult(RESULT_OK);
                        WebViewActivity.this.finish();
                    }
                }
            }
        });
        this.webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimetype, long contentLength) {
                try {
                    if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) {
                        Ui.toast(WebViewActivity.this, "暂不支持该下载链接");
                        return;
                    }
                    DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                    String cookies = CookieManager.getInstance().getCookie(url);
                    if (cookies != null) {
                        request.addRequestHeader("Cookie", cookies);
                    }
                    request.addRequestHeader("User-Agent", userAgent);
                    String fileName = android.webkit.URLUtil.guessFileName(url, contentDisposition, mimetype);
                    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_MUSIC, "歌词标签下载/" + fileName);
                    DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                    if (dm != null) {
                        dm.enqueue(request);
                        Ui.toast(WebViewActivity.this, "已开始下载：" + fileName);
                    }
                } catch (Throwable th) {
                    Ui.toast(WebViewActivity.this, "下载失败，请返回重试");
                }
            }
        });

        page.addView(this.webView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        if (url != null && url.length() > 0) {
            this.webView.loadUrl(url);
        }
    }

    private static boolean isLoggedIn24() {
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

    private boolean handleUrl(String url) {
        if (url == null) {
            return false;
        }
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return false;
        }
        External.openUrl(this, url);
        return true;
    }

    @Override
    protected void onPause() {
        try {
            CookieManager.getInstance().flush();
        } catch (Throwable ignored) {
        }
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (this.webView != null && this.webView.canGoBack()) {
            this.webView.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        try {
            if (this.webView != null) {
                this.webView.stopLoading();
                this.webView.setWebChromeClient(null);
                this.webView.setWebViewClient(null);
                this.webView.destroy();
            }
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }
}
