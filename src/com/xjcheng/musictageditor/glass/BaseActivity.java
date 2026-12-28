package com.xjcheng.musictageditor.glass;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import com.xjcheng.musictageditor.glass.data.LinkStore;
import com.xjcheng.musictageditor.glass.ui.InsetHelper;
import com.xjcheng.musictageditor.glass.ui.Ui;

public abstract class BaseActivity extends Activity {
    private static int startedActivities = 0;
    private boolean appliedDark = false;
    private int appliedLanguage = Loc.MODE_ZH_CN;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Loc.init(this);
        this.appliedLanguage = Loc.currentMode();
        HotHooks.prepareAndInit(this);
        HotHooks.applyLauncherOverride(this);
        LinkStore.init(this);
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
    protected void onStart() {
        super.onStart();
        synchronized (BaseActivity.class) {
            startedActivities++;
        }
    }

    @Override
    protected void onStop() {
        boolean background;
        synchronized (BaseActivity.class) {
            if (startedActivities > 0) {
                startedActivities--;
            }
            background = startedActivities == 0;
        }
        if (background) {
            HotUpdateCenter.onAppBackgrounded(this);
        }
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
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
            View content = findViewById(android.R.id.content);
            if (content != null) {
                content.setAlpha(0.0f);
                content.setTranslationY(Ui.dp(this, 10.0f));
                content.animate().alpha(1.0f).translationY(0.0f).setDuration(320L).setInterpolator(new DecelerateInterpolator()).start();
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
        super.onPause();
        Ui.detach(this);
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
