package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import com.xjcheng.musictageditor.glass.Guard;
import com.xjcheng.musictageditor.glass.data.CardStore;
import com.xjcheng.musictageditor.glass.ui.InsetHelper;
import com.xjcheng.musictageditor.glass.ui.Ui;

public abstract class BaseActivity extends Activity {
    private Handler rtHandler;
    private ConnectivityManager.NetworkCallback rtNetCb;
    private Runnable rtTick;
    private boolean appliedDark = false;
    private int appliedLanguage = Loc.MODE_ZH_CN;
    private boolean rtWatchArmed = false;
    private boolean rtRedirecting = false;
    private boolean rtCardChecking = false;
    private boolean rtCardWasActive = false;
    private long rtLastCardAt = 0;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Loc.init(this);
        this.appliedLanguage = Loc.currentMode();
        HotHooks.prepareAndInit(this);
        HotHooks.applyLauncherOverride(this);
        applyThemeWindow();
    }

    protected void applyThemeWindow() {
        boolean isDark = Theme.isDark(this);
        this.appliedDark = isDark;
        Window window = getWindow();
        window.setStatusBarColor(0);
        window.setNavigationBarColor(isDark ? 855638016 : 1728053247);
        window.setBackgroundDrawable(new ColorDrawable(Theme.bg(this)));
        View decorView = window.getDecorView();
        int i = (isDark || Build.VERSION.SDK_INT < 23) ? 1792 : 9984;
        if (!isDark && Build.VERSION.SDK_INT >= 26) {
            i |= 16;
        }
        decorView.setSystemUiVisibility(i);
    }

    @Override
    protected void onResume() {
        super.onResume();
        this.rtRedirecting = false;
        Guard.Result check = Guard.check(this);
        if (!check.ok) {
            redirectRuntimeBlock(check);
            return;
        }
        this.rtCardWasActive = NoticeCenter.isCardGateActive();
        this.rtLastCardAt = this.rtCardWasActive ? 0L : System.currentTimeMillis();
        startRuntimeGuard();
        Ui.attach(this);
        if (this.appliedDark != Theme.isDark(this)) {
            recreate();
            return;
        }
        if (this.appliedLanguage != Loc.currentMode()) {
            recreate();
            return;
        }
        Intent intent = getIntent();
        if (intent != null && intent.getBooleanExtra(TransitionHelper.EXTRA_SOFT_ENTER, false)) {
            intent.removeExtra(TransitionHelper.EXTRA_SOFT_ENTER);
            View findViewById = findViewById(android.R.id.content);
            if (findViewById != null) {
                findViewById.setAlpha(0.0f);
                findViewById.setTranslationY(Ui.dp(this, 10.0f));
                findViewById.animate().alpha(1.0f).translationY(0.0f).setDuration(320L).setInterpolator(new DecelerateInterpolator()).start();
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (z) {
            PageTemplates.capture(this);
        }
    }

    @Override
    protected void onPause() {
        stopRuntimeGuard();
        super.onPause();
        Ui.detach(this);
    }

    @Override
    protected void onDestroy() {
        stopRuntimeGuard();
        super.onDestroy();
    }

    private void startRuntimeGuard() {
        try {
            if (this.rtHandler == null) {
                this.rtHandler = new Handler(Looper.getMainLooper());
            }
            if (this.rtTick == null) {
                this.rtTick = new Runnable() {
                    @Override
                    public void run() {
                        if (BaseActivity.this.isFinishing() || BaseActivity.this.isDestroyed() || BaseActivity.this.rtRedirecting) {
                            return;
                        }
                        Guard.Result check = Guard.check(BaseActivity.this);
                        if (!check.ok) {
                            BaseActivity.this.redirectRuntimeBlock(check);
                        } else {
                            BaseActivity.this.tickCardRecheck();
                            BaseActivity.this.rtHandler.postDelayed(this, 650L);
                        }
                    }
                };
            }
            this.rtHandler.removeCallbacks(this.rtTick);
            this.rtHandler.postDelayed(this.rtTick, 650L);
            if (!this.rtWatchArmed) {
                this.rtWatchArmed = true;
                try {
                    ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService("connectivity");
                    if (connectivityManager != null) {
                        this.rtNetCb = new ConnectivityManager.NetworkCallback() {
                            @Override
                            public void onLost(Network network) {
                                BaseActivity.this.postRuntimeCheck();
                            }

                            @Override
                            public void onUnavailable() {
                                BaseActivity.this.postRuntimeCheck();
                            }

                            @Override
                            public void onAvailable(Network network) {
                                BaseActivity.this.postRuntimeCheck();
                            }

                            @Override
                            public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
                                BaseActivity.this.postRuntimeCheck();
                            }
                        };
                        if (Build.VERSION.SDK_INT >= 24) {
                            connectivityManager.registerDefaultNetworkCallback(this.rtNetCb);
                        } else {
                            connectivityManager.registerNetworkCallback(new NetworkRequest.Builder().build(), this.rtNetCb);
                        }
                    }
                } catch (Throwable th) {
                    this.rtNetCb = null;
                }
            }
        } catch (Throwable th2) {
        }
    }
    public void postRuntimeCheck() {
        try {
            if (this.rtHandler != null) {
                this.rtHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (BaseActivity.this.isFinishing() || BaseActivity.this.isDestroyed() || BaseActivity.this.rtRedirecting) {
                            return;
                        }
                        Guard.Result check = Guard.check(BaseActivity.this);
                        if (!check.ok) {
                            BaseActivity.this.redirectRuntimeBlock(check);
                        }
                    }
                });
            }
        } catch (Throwable th) {
        }
    }

    private void stopRuntimeGuard() {
        try {
            if (this.rtHandler != null && this.rtTick != null) {
                this.rtHandler.removeCallbacks(this.rtTick);
            }
            if (this.rtWatchArmed) {
                if (this.rtNetCb != null) {
                    try {
                        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService("connectivity");
                        if (connectivityManager != null) {
                            connectivityManager.unregisterNetworkCallback(this.rtNetCb);
                        }
                    } catch (Throwable th) {
                    }
                }
            }
        } catch (Throwable th2) {
        }
        this.rtWatchArmed = false;
        this.rtNetCb = null;
        if (NoticeCenter.isCardGateActive()) {
            this.rtLastCardAt = 0L;
        }
    }
    private void tickCardRecheck() {
        try {
            if (!NoticeCenter.isCardGateActive()) {
                rtCardWasActive = false;
                return;
            }
            long now = System.currentTimeMillis();
            if (!rtCardWasActive) {
                rtCardWasActive = true;
                if (rtLastCardAt <= 0L) {
                    rtLastCardAt = now;
                }
            }
            if (rtCardChecking || now - rtLastCardAt < 15000L) {
                return;
            }
            rtLastCardAt = now;
            rtCardChecking = true;
            final Context app = getApplicationContext();
            final String device = CardStore.deviceId(app);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    CardStore.Result r = null;
                    try {
                        r = CardStore.hasSaved(app) ? CardStore.checkSaved(app, device) : null;
                        if (r != null && "disabled".equals(r.code)) {
                            final boolean lifted = true;
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    rtCardChecking = false;
                                    NoticeCenter.clearCardGate();
                                }
                            });
                            return;
                        }
                        if (r == null || (!r.ok && !r.networkError)) {
                            String cached = CardStore.savedCode(app);
                            if (cached != null && cached.length() > 0) {
                                CardStore.Result again = CardStore.verifyAndSave(app, cached, device);
                                if (again != null && (again.ok || "disabled".equals(again.code) || again.networkError)) {
                                    r = again;
                                }
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                    final CardStore.Result res = r;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            rtCardChecking = false;
                            if (!rtWatchArmed || isFinishing() || isDestroyed() || rtRedirecting) {
                                return;
                            }
                            if (res != null && "disabled".equals(res.code)) {
                                NoticeCenter.clearCardGate();
                                return;
                            }
                            if (res != null && res.ok) {
                                return;
                            }
                            if (res == null || res.networkError) {
                                redirectRuntimeBlock(new Guard.Result(false, "无法连接验证服务器",
                                        "当前无法完成卡密授权复核，请检查网络后点击「重试」重新验证。"));
                            } else {
                                redirectRuntimeBlock(new Guard.Result(false, "卡密授权已失效",
                                        "卡密已过期、被停用或验证未通过，请点击「重试」重新验证卡密。"));
                            }
                        }
                    });
                }
            }, "mtg-rt-card").start();
        } catch (Throwable ignored) {
            rtCardChecking = false;
        }
    }
    public void redirectRuntimeBlock(Guard.Result result) {
        if (this.rtRedirecting || isFinishing() || isDestroyed()) {
            return;
        }
        this.rtRedirecting = true;
        try {
            if (this.rtHandler != null && this.rtTick != null) {
                this.rtHandler.removeCallbacks(this.rtTick);
            }
            if (this instanceof MainActivity) {
                ((MainActivity) this).showRuntimeGuard(result);
                return;
            }
            if (result != null && result.reason != null) {
                Ui.toast(getApplicationContext(), result.reason);
            }
            Intent intent = new Intent(this, (Class<?>) MainActivity.class);
            intent.addFlags(268468224);
            startActivity(intent);
            finish();
        } catch (Throwable th) {
            try {
                finishAffinity();
            } catch (Throwable th2) {
            }
        }
    }

    @Override
    public void setContentView(View view) {
        super.setContentView(view);
        InsetHelper.apply(view);
    }

    @Override
    public void setContentView(View view, ViewGroup.LayoutParams layoutParams) {
        super.setContentView(view, layoutParams);
        InsetHelper.apply(view);
    }

    @Override
    public void startActivity(Intent intent) {
        super.startActivity(intent);
        if (TransitionHelper.consumeSuppressAnim()) {
            overridePendingTransition(0, 0);
        } else {
            overridePendingTransition(R.anim.page_enter, R.anim.page_exit);
        }
    }

    @Override
    public void startActivityForResult(Intent intent, int i) {
        super.startActivityForResult(intent, i);
        if (TransitionHelper.consumeSuppressAnim()) {
            overridePendingTransition(0, 0);
        } else {
            overridePendingTransition(R.anim.page_enter, R.anim.page_exit);
        }
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.page_enter_back, R.anim.page_exit_back);
    }
}
