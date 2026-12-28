package com.xjcheng.musictageditor.glass.hot;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.DataSetObserver;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import com.xjcheng.musictageditor.glass.Prefs;
import com.xjcheng.musictageditor.glass.data.MusicApi;
import com.xjcheng.musictageditor.glass.data.Song;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;
import org.json.JSONArray;
import org.json.JSONObject;

/* 热补丁 r2（适配 6.2.2）：每次进入刷新一言、首页歌曲缓存、搜索每页 10 条与上滑松开加载、结果准确率排序、确认歌词后匹配封面与名称 */
public final class HotEntry {
    private static final String MAIN = "com.xjcheng.musictageditor.glass.MainActivity";
    private static final String PICKER = "com.xjcheng.musictageditor.glass.PickerActivity";
    private static final String EDITOR = "com.xjcheng.musictageditor.glass.EditorActivity";
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static boolean active = false;
    private static boolean registered = false;
    private static Application appRef;
    private static final WeakHashMap<Activity, PickerState> PICKER_STATES = new WeakHashMap<>();
    private static final WeakHashMap<Activity, Boolean> MAIN_NEED_SCAN = new WeakHashMap<>();
    private static volatile boolean pendingLyricsPick = false;
    private static volatile long pendingLyricsAt = 0L;
    private static Activity resumedAct;
    private static Runnable guardTick;
    private static Object netCallback;
    private static boolean guardWatching = false;
    private static boolean guardRedirecting = false;

    private HotEntry() {
    }

    public static int version() {
        try {
            if (appRef == null) {
                appRef = findApplication();
            }
            if (appRef != null && !registered) {
                registered = true;
                String vn = "";
                try {
                    vn = appRef.getPackageManager().getPackageInfo(appRef.getPackageName(), 0).versionName;
                } catch (Throwable ignored) {
                }
                active = vn != null && vn.startsWith("6.2.2");
                if (active) {
                    appRef.registerActivityLifecycleCallbacks(new Life());
                }
            }
        } catch (Throwable ignored) {
        }
        return 4;
    }

    public static String hook(String key, String fallback) {
        try {
            if (active && "daily_quote_url".equals(key)) {
                return "http://hu.wwszxc.tax:42378/api/quote";
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    private static Application findApplication() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            try {
                Object cur = at.getMethod("currentApplication").invoke(null);
                if (cur instanceof Application) {
                    return (Application) cur;
                }
            } catch (Throwable ignored) {
            }
            try {
                Object thread = at.getMethod("currentActivityThread").invoke(null);
                if (thread != null) {
                    Object app = at.getMethod("getApplication").invoke(thread);
                    if (app instanceof Application) {
                        return (Application) app;
                    }
                }
            } catch (Throwable ignored2) {
            }
        } catch (Throwable ignored3) {
        }
        try {
            Class<?> ag = Class.forName("android.app.AppGlobals");
            Object app = ag.getMethod("getInitialApplication").invoke(null);
            if (app instanceof Application) {
                return (Application) app;
            }
        } catch (Throwable ignored4) {
        }
        return null;
    }

    private static final class Life implements Application.ActivityLifecycleCallbacks {
        @Override
        public void onActivityCreated(Activity activity, Bundle bundle) {
        }

        @Override
        public void onActivityStarted(Activity activity) {
            try {
                if (!active || activity == null) return;
                String name = activity.getClass().getName();
                if (MAIN.equals(name)) {
                    onMainStarted(activity);
                } else if (PICKER.equals(name)) {
                    onPickerStarted(activity);
                }
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onActivityResumed(Activity activity) {
            try {
                if (!active || activity == null) return;
                startGuardWatch(activity);
                String name = activity.getClass().getName();
                if (MAIN.equals(name)) {
                    onMainResumed(activity);
                } else if (EDITOR.equals(name)) {
                    if (pendingLyricsPick && System.currentTimeMillis() - pendingLyricsAt < 10000L) {
                        pendingLyricsPick = false;
                        runEditorMatch(activity);
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onActivityPaused(Activity activity) {
            try {
                if (active && activity == resumedAct) {
                    stopGuardWatch();
                }
                if (!active || activity == null) return;
                if (PICKER.equals(activity.getClass().getName()) && activity.isFinishing()) {
                    String mode = str(get(activity, "mode"));
                    if ("lyrics".equals(mode)) {
                        int code = -2;
                        try {
                            Object c = getFieldVal(activity, "mResultCode");
                            if (c instanceof Integer) code = ((Integer) c).intValue();
                        } catch (Throwable ignored) {
                        }
                        if (code == -1) {
                            pendingLyricsPick = true;
                            pendingLyricsAt = System.currentTimeMillis();
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onActivityStopped(Activity activity) {
            try {
                if (!active || activity == null) return;
                String name = activity.getClass().getName();
                if (MAIN.equals(name)) {
                    if (!bool(activity, "guardBlocked")) {
                        saveCache(activity);
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        @Override
        public void onActivitySaveInstanceState(Activity activity, Bundle bundle) {
        }

        @Override
        public void onActivityDestroyed(Activity activity) {
            try {
                if (activity == resumedAct) {
                    stopGuardWatch();
                }
                PICKER_STATES.remove(activity);
                MAIN_NEED_SCAN.remove(activity);
            } catch (Throwable ignored) {
            }
        }
    }

    /* ==================== 运行中实时安全守卫（6.2.2 热补丁） ==================== */

    private static void startGuardWatch(final Activity act) {
        try {
            if (act == null) return;
            resumedAct = act;
            guardRedirecting = false;
            if (guardTick == null) {
                guardTick = new Runnable() {
                    @Override
                    public void run() {
                        Activity cur = resumedAct;
                        if (cur == null || cur.isFinishing()) return;
                        if (!checkGuardNow(cur)) return;
                        UI.postDelayed(this, 550L);
                    }
                };
            }
            UI.removeCallbacks(guardTick);
            UI.postDelayed(guardTick, 250L);
            if (!guardWatching) {
                guardWatching = true;
                try {
                    final ConnectivityManager cm = (ConnectivityManager) act.getSystemService(Context.CONNECTIVITY_SERVICE);
                    if (cm != null && Build.VERSION.SDK_INT >= 21) {
                        ConnectivityManager.NetworkCallback cb = new ConnectivityManager.NetworkCallback() {
                            @Override
                            public void onLost(Network network) {
                                postGuardCheck(act);
                            }

                            @Override
                            public void onUnavailable() {
                                postGuardCheck(act);
                            }

                            @Override
                            public void onAvailable(Network network) {
                                postGuardCheck(act);
                            }

                            @Override
                            public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
                                postGuardCheck(act);
                            }
                        };
                        netCallback = cb;
                        if (Build.VERSION.SDK_INT >= 24) {
                            cm.registerDefaultNetworkCallback(cb);
                        } else {
                            cm.registerNetworkCallback(new NetworkRequest.Builder().build(), cb);
                        }
                    }
                } catch (Throwable ignored) {
                    netCallback = null;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void postGuardCheck(final Activity act) {
        try {
            UI.post(new Runnable() {
                @Override
                public void run() {
                    if (resumedAct == act && act != null && !act.isFinishing()) {
                        checkGuardNow(act);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void stopGuardWatch() {
        try {
            if (guardTick != null) {
                UI.removeCallbacks(guardTick);
            }
            if (guardWatching && netCallback != null) {
                try {
                    Activity act = resumedAct;
                    if (act != null) {
                        ConnectivityManager cm = (ConnectivityManager) act.getSystemService(Context.CONNECTIVITY_SERVICE);
                        if (cm != null && netCallback instanceof ConnectivityManager.NetworkCallback) {
                            cm.unregisterNetworkCallback((ConnectivityManager.NetworkCallback) netCallback);
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        guardWatching = false;
        netCallback = null;
        resumedAct = null;
    }

    /* 返回 true 表示环境正常，可继续轮询 */
    private static boolean checkGuardNow(final Activity act) {
        if (guardRedirecting) return false;
        try {
            if (MAIN.equals(act.getClass().getName()) && bool(act, "guardBlocked")) {
                return false;
            }
            Class<?> gc = Class.forName("com.xjcheng.musictageditor.glass.Guard");
            Object res = gc.getMethod("check", Context.class).invoke(null, act);
            boolean ok = res.getClass().getField("ok").getBoolean(res);
            if (ok) return true;
            guardRedirecting = true;
            if (guardTick != null) UI.removeCallbacks(guardTick);
            if (MAIN.equals(act.getClass().getName())) {
                set(act, "guardBlocked", Boolean.TRUE);
                try {
                    act.getClass().getMethod("buildGuardBlock", res.getClass()).invoke(act, res);
                } catch (Throwable ignored) {
                }
            } else {
                try {
                    String reason = (String) res.getClass().getField("reason").get(res);
                    if (reason != null && reason.length() > 0) {
                        Toast.makeText(act.getApplicationContext(), reason, Toast.LENGTH_SHORT).show();
                    }
                } catch (Throwable ignored) {
                }
                try {
                    Intent i = new Intent();
                    i.setClassName(act, MAIN);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    act.startActivity(i);
                } catch (Throwable ignored) {
                    try {
                        act.finishAffinity();
                    } catch (Throwable ignored2) {
                    }
                }
            }
            return false;
        } catch (Throwable ignored) {
            return true;
        }
    }

    /* ==================== 每日一言 & 首页缓存 ==================== */

    private static void onMainStarted(Activity act) {
        try {
            if (bool(act, "guardBlocked")) return;
            Object allObj = get(act, "all");
            if (!(allObj instanceof List)) return;
            List all = (List) allObj;
            if (!all.isEmpty()) return;
            List<Song> cached = loadCache(act);
            if (cached == null || cached.isEmpty()) return;
            all.addAll(cached);
            invoke(act, "applyFilter", new Class[]{boolean.class}, new Object[]{Boolean.FALSE});
            MAIN_NEED_SCAN.put(act, Boolean.TRUE);
        } catch (Throwable ignored) {
        }
    }

    private static void onMainResumed(final Activity act) {
        try {
            SharedPreferences sp = act.getSharedPreferences("daily_quote_prefs", 0);
            sp.edit().putString("date", "").apply();
            invokeNoArg(act, "loadDailyQuote");
        } catch (Throwable ignored) {
        }
        try {
            if (Boolean.TRUE.equals(MAIN_NEED_SCAN.remove(act))) {
                if (hasAccess(act) && !bool(act, "loading")) {
                    invoke(act, "loadSongs", new Class[]{boolean.class}, new Object[]{Boolean.FALSE});
                    pollScanDone(act, 0);
                } else {
                    MAIN_NEED_SCAN.put(act, Boolean.TRUE);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean hasAccess(Activity act) {
        try {
            Object rv = invokeNoArg(act, "hasAccess");
            return rv instanceof Boolean && ((Boolean) rv).booleanValue();
        } catch (Throwable th) {
            return false;
        }
    }

    private static void pollScanDone(final Activity act, final int attempt) {
        if (act == null || act.isFinishing() || attempt > 120) return;
        try {
            if (bool(act, "loading")) {
                UI.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        pollScanDone(act, attempt + 1);
                    }
                }, 300L);
            } else {
                saveCache(act);
            }
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Song> loadCache(Activity act) {
        List<Song> out = new ArrayList<>();
        try {
            File f = new File(act.getFilesDir(), "song_cache.json");
            if (!f.isFile() || f.length() <= 2) return out;
            byte[] data = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            int off = 0;
            while (off < data.length) {
                int n = in.read(data, off, data.length - off);
                if (n < 0) break;
                off += n;
            }
            in.close();
            JSONArray arr = new JSONArray(new String(data, "UTF-8"));
            Set<String> hidden = new HashSet<>();
            try {
                hidden = Prefs.hiddenSongs(act);
            } catch (Throwable ignored) {
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String path = o.optString("path", "");
                if (path.length() == 0 || hidden.contains(path)) continue;
                Song s = new Song();
                s.id = o.optLong("id", 0L);
                s.title = o.optString("title", "");
                s.artist = o.optString("artist", "");
                s.album = o.optString("album", "");
                s.path = path;
                s.duration = o.optLong("duration", 0L);
                s.size = o.optLong("size", 0L);
                s.locked = o.optBoolean("locked", false);
                s.lockType = o.optString("lockType", "");
                s.readonly = o.optBoolean("readonly", false);
                s.format = o.optString("format", "");
                s.writable = o.optBoolean("writable", false);
                out.add(s);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static void saveCache(Activity act) {
        try {
            Object allObj = get(act, "all");
            if (!(allObj instanceof List)) return;
            List<Song> snapshot = new ArrayList<>((List<Song>) allObj);
            if (snapshot.isEmpty()) return;
            JSONArray arr = new JSONArray();
            for (Song s : snapshot) {
                if (s == null || s.path == null || s.path.length() == 0) continue;
                JSONObject o = new JSONObject();
                o.put("id", s.id);
                o.put("title", s.title == null ? "" : s.title);
                o.put("artist", s.artist == null ? "" : s.artist);
                o.put("album", s.album == null ? "" : s.album);
                o.put("path", s.path);
                o.put("duration", s.duration);
                o.put("size", s.size);
                o.put("locked", s.locked);
                o.put("lockType", s.lockType == null ? "" : s.lockType);
                o.put("readonly", s.readonly);
                o.put("format", s.format == null ? "" : s.format);
                o.put("writable", s.writable);
                arr.put(o);
            }
            File dst = new File(act.getFilesDir(), "song_cache.json");
            File tmp = new File(act.getFilesDir(), "song_cache.json.tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            fos.write(arr.toString().getBytes("UTF-8"));
            fos.flush();
            fos.close();
            if (dst.exists()) dst.delete();
            tmp.renameTo(dst);
        } catch (Throwable ignored) {
        }
    }

    /* ==================== 搜索页：10 条分页、上滑松开加载、准确率排序 ==================== */

    private static final class PickerState {
        boolean inited = false;
        boolean internal = false;
        boolean forceNew = false;
        boolean hasMore = true;
        boolean armed = false;
        float downY = 0f;
        ListView listView;
        final List<MusicApi.Result> pool = new ArrayList<>();
        List<MusicApi.Result> displayed = new ArrayList<>();
    }

    private static void onPickerStarted(final Activity act) {
        PickerState st = PICKER_STATES.get(act);
        if (st == null) {
            st = new PickerState();
            PICKER_STATES.put(act, st);
            final PickerState fst = st;
            try {
                Object ad = get(act, "adapter");
                if (ad instanceof BaseAdapter) {
                    ((BaseAdapter) ad).registerDataSetObserver(new DataSetObserver() {
                        @Override
                        public void onChanged() {
                            try {
                                handlePickerChanged(act, fst);
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                }
            } catch (Throwable ignored) {
            }
            try {
                ListView lv = findListView(act.getWindow().getDecorView());
                st.listView = lv;
                if (lv != null) {
                    lv.setOnTouchListener(new View.OnTouchListener() {
                        @Override
                        public boolean onTouch(View v, MotionEvent ev) {
                            try {
                                return pickerTouch(act, fst, ev);
                            } catch (Throwable th) {
                                return false;
                            }
                        }
                    });
                }
            } catch (Throwable ignored2) {
            }
            try {
                View searchBtn = findTextButton(act.getWindow().getDecorView(), "搜索");
                if (searchBtn != null) {
                    searchBtn.setOnTouchListener(new View.OnTouchListener() {
                        @Override
                        public boolean onTouch(View v, MotionEvent event) {
                            if (event.getActionMasked() == 0) {
                                fst.forceNew = true;
                            }
                            return false;
                        }
                    });
                }
            } catch (Throwable ignored3) {
            }
        }
    }

    private static boolean pickerTouch(Activity act, PickerState st, MotionEvent ev) {
        if (st.listView == null) return false;
        int action = ev.getActionMasked();
        if (action == 0) {
            st.downY = ev.getRawY();
            st.armed = false;
            return false;
        }
        boolean busy = bool(act, "busy");
        int count = st.listView.getAdapter() == null ? 0 : st.listView.getAdapter().getCount();
        boolean atBottom = count > 0 && st.listView.getLastVisiblePosition() >= count - 1;
        boolean canMore = st.hasMore || st.pool.size() > st.displayed.size();
        if (action == 2) {
            float dy = st.downY - ev.getRawY();
            if (!busy && canMore && atBottom && !st.displayed.isEmpty() && dy > dp(act, 46f)) {
                if (!st.armed) {
                    st.armed = true;
                    TextView footer = footerOf(act);
                    if (footer != null) {
                        footer.setText("松开刷新更多");
                        footer.setTextColor(0xFF5B8CFF);
                    }
                }
            } else if (dy < dp(act, 22f) && st.armed) {
                st.armed = false;
                refreshPickerUi(act, st);
            }
        } else if (action == 1 || action == 3) {
            boolean fire = st.armed && atBottom;
            st.armed = false;
            if (fire) {
                loadMoreHot(act, st);
            } else {
                refreshPickerUi(act, st);
            }
        }
        return false;
    }

    private static void handlePickerChanged(Activity act, PickerState st) {
        if (st.internal) return;
        Object resObj = get(act, "results");
        if (!(resObj instanceof List)) return;
        List<MusicApi.Result> cur = (List<MusicApi.Result>) resObj;
        if (cur.isEmpty()) {
            st.inited = true;
            st.pool.clear();
            st.displayed = new ArrayList<>();
            st.hasMore = true;
            return;
        }
        List<MusicApi.Result> snapshot = new ArrayList<>(cur);
        String query = str(get(act, "lastQuery"));
        boolean append = st.inited && !st.forceNew && snapshot.size() >= st.displayed.size() && startsWith(snapshot, st.displayed);
        st.forceNew = false;
        final boolean nextMore;
        if (!append) {
            st.pool.clear();
            st.pool.addAll(snapshot);
            rank(st.pool, query);
            st.inited = true;
            int lim = Math.min(10, st.pool.size());
            st.hasMore = st.pool.size() > lim;
            st.displayed = new ArrayList<>(st.pool.subList(0, lim));
            nextMore = st.hasMore;
        } else {
            if (snapshot.size() > st.displayed.size()) {
                addUnique(st.pool, snapshot.subList(st.displayed.size(), snapshot.size()));
                rank(st.pool, query);
            }
            int newLimit = Math.min(st.pool.size(), st.displayed.size() + 10);
            st.displayed = new ArrayList<>(st.pool.subList(0, newLimit));
            st.hasMore = true;
            nextMore = true;
        }
        UI.post(new Runnable() {
            @Override
            public void run() {
                Object ro = get(act, "results");
                if (ro instanceof List) {
                    applyDisplay(act, st, (List<MusicApi.Result>) ro, nextMore);
                }
                refreshPickerUi(act, st);
            }
        });
    }

    private static void applyDisplay(Activity act, PickerState st, List<MusicApi.Result> cur, boolean hasMore) {
        Object ad = get(act, "adapter");
        st.internal = true;
        try {
            cur.clear();
            cur.addAll(st.displayed);
            if (ad instanceof BaseAdapter) {
                ((BaseAdapter) ad).notifyDataSetChanged();
            }
        } catch (Throwable ignored) {
        } finally {
            st.internal = false;
        }
        set(act, "offset", Integer.valueOf(st.pool.size()));
        set(act, "hasMore", Boolean.valueOf(hasMore));
    }

    private static void refreshPickerUi(Activity act, PickerState st) {
        try {
            Object resObj = get(act, "results");
            int shown = resObj instanceof List ? ((List) resObj).size() : 0;
            TextView footer = footerOf(act);
            boolean busy = bool(act, "busy");
            if (footer != null) {
                if (shown == 0) {
                    footer.setVisibility(View.GONE);
                } else {
                    footer.setVisibility(View.VISIBLE);
                    if (busy) {
                        footer.setText("加载中…");
                        footer.setTextColor(0xFF999999);
                    } else if (st.armed) {
                        footer.setText("松开刷新更多");
                        footer.setTextColor(0xFF5B8CFF);
                    } else if (st.hasMore || st.pool.size() > st.displayed.size()) {
                        footer.setText("上滑加载更多");
                        footer.setTextColor(0xFF5B8CFF);
                    } else {
                        footer.setText("没有更多了");
                        footer.setTextColor(0xFF999999);
                    }
                }
            }
            if (!busy && shown > 0) {
                TextView status = statusOf(act);
                if (status != null) {
                    if (st.hasMore || st.pool.size() > st.displayed.size()) {
                        status.setText("已显示 " + shown + " / 共 " + Math.max(st.pool.size(), shown) + " 条 · 点击一条应用 · 上滑刷新更多");
                    } else {
                        status.setText("共 " + shown + " 条结果 · 没有更多了");
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void loadMoreHot(final Activity act, final PickerState st) {
        try {
            if (bool(act, "busy")) return;
            if (st.pool.size() > st.displayed.size()) {
                int newLimit = Math.min(st.pool.size(), st.displayed.size() + 10);
                st.displayed = new ArrayList<>(st.pool.subList(0, newLimit));
                st.hasMore = true;
                Object resObj = get(act, "results");
                if (resObj instanceof List) {
                    applyDisplay(act, st, (List<MusicApi.Result>) resObj, true);
                }
                refreshPickerUi(act, st);
                return;
            }
            if (!st.hasMore) {
                refreshPickerUi(act, st);
                return;
            }
            set(act, "offset", Integer.valueOf(st.pool.size()));
            invokeNoArg(act, "loadMore");
            pollLoadMore(act, st, 0);
        } catch (Throwable ignored) {
        }
    }

    private static void pollLoadMore(final Activity act, final PickerState st, final int attempt) {
        if (act == null || act.isFinishing() || attempt > 100) return;
        UI.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    if (bool(act, "busy")) {
                        pollLoadMore(act, st, attempt + 1);
                    } else {
                        boolean more = bool(act, "hasMore");
                        if (!more) {
                            st.hasMore = false;
                        } else {
                            st.hasMore = true;
                        }
                        refreshPickerUi(act, st);
                    }
                } catch (Throwable ignored) {
                }
            }
        }, 140L);
    }

    private static TextView footerOf(Activity act) {
        Object o = get(act, "footer");
        return o instanceof TextView ? (TextView) o : null;
    }

    private static TextView statusOf(Activity act) {
        Object o = get(act, "statusView");
        return o instanceof TextView ? (TextView) o : null;
    }

    private static boolean startsWith(List<MusicApi.Result> all, List<MusicApi.Result> prefix) {
        if (prefix.isEmpty()) return true;
        if (all.size() < prefix.size()) return false;
        for (int i = 0; i < prefix.size(); i++) {
            MusicApi.Result a = all.get(i);
            MusicApi.Result b = prefix.get(i);
            if (a == null || b == null) {
                if (a != b) return false;
            } else if (!eq(a.title, b.title) || !eq(a.artist, b.artist) || !eq(a.source, b.source)) {
                return false;
            }
        }
        return true;
    }

    private static void addUnique(List<MusicApi.Result> pool, List<MusicApi.Result> items) {
        for (MusicApi.Result r : items) {
            if (r == null) continue;
            boolean dup = false;
            for (MusicApi.Result p : pool) {
                if (p != null && eq(p.title, r.title) && eq(p.artist, r.artist) && eq(p.source, r.source)) {
                    dup = true;
                    break;
                }
            }
            if (!dup) pool.add(r);
        }
    }

    private static boolean eq(String a, String b) {
        if (a == null) a = "";
        if (b == null) b = "";
        return a.equals(b);
    }

    private static String norm(String s) {
        if (s == null) return "";
        return s.toLowerCase(Locale.ROOT).replaceAll("[\\s\\(\\)\\[\\]【】《》<>·•\\-_/\\\\,，.。!！?？:：;；'\"“”‘’]+", "");
    }

    private static int score(MusicApi.Result r, String query) {
        if (r == null || query == null) return 0;
        String q = norm(query);
        if (q.length() == 0) return 0;
        String title = norm(r.title);
        String artist = norm(r.artist);
        String album = norm(r.album);
        int sc = 0;
        if (title.length() > 0) {
            if (title.equals(q)) sc += 120;
            else if (q.startsWith(title) && title.length() >= 2) sc += 85;
            else if (title.startsWith(q)) sc += 78;
            else if (title.contains(q)) sc += 62;
            else if (q.contains(title) && title.length() >= 2) sc += 52;
            if ((title + artist).equals(q) || (artist + title).equals(q)) sc += 45;
        }
        String[] tokens = query.trim().toLowerCase(Locale.ROOT).split("[\\s/|,，]+");
        for (String token : tokens) {
            String nt = norm(token);
            if (nt.length() == 0) continue;
            if (title.equals(nt)) sc += 36;
            else if (title.contains(nt)) sc += 22;
            else if (artist.contains(nt)) sc += 20;
            else if (album.contains(nt)) sc += 6;
        }
        if (artist.length() > 0) {
            if (artist.equals(q)) sc += 70;
            else if (q.contains(artist)) sc += 42;
            else if (artist.contains(q) && q.length() >= 2) sc += 34;
            if (title.length() > 0 && q.contains(title) && q.contains(artist)) sc += 40;
        }
        if (album.length() > 0 && q.contains(album) && album.length() >= 2) sc += 12;
        if (r.year != null && r.year.length() == 4) sc += 2;
        if ("netease".equals(r.source)) sc += 3;
        else if ("qq".equals(r.source)) sc += 2;
        else if ("kugou".equals(r.source)) sc += 1;
        return sc;
    }

    private static void rank(List<MusicApi.Result> list, final String query) {
        if (list == null || list.size() <= 1) return;
        try {
            Collections.sort(list, new Comparator<MusicApi.Result>() {
                @Override
                public int compare(MusicApi.Result a, MusicApi.Result b) {
                    int sa = score(a, query);
                    int sb = score(b, query);
                    if (sa != sb) return sb - sa;
                    return 0;
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static ListView findListView(View root) {
        if (root instanceof ListView) return (ListView) root;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                ListView r = findListView(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private static View findTextButton(View root, String label) {
        if (root instanceof TextView && !(root instanceof EditText) && label.contentEquals(((TextView) root).getText())) {
            return root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findTextButton(g.getChildAt(i), label);
                if (r != null) return r;
            }
        }
        return null;
    }

    /* ==================== 确认歌词后匹配封面与名称 ==================== */

    private static boolean loose(String a, String b) {
        String na = norm(a);
        String nb = norm(b);
        if (na.length() == 0 || nb.length() == 0) return false;
        if (na.equals(nb)) return true;
        return Math.min(na.length(), nb.length()) >= 2 && (na.contains(nb) || nb.contains(na));
    }

    private static void runEditorMatch(final Activity act) {
        try {
            final EditText etTitle = (EditText) get(act, "etTitle");
            final EditText etArtist = (EditText) get(act, "etArtist");
            final EditText etAlbum = (EditText) get(act, "etAlbum");
            final EditText etYear = (EditText) get(act, "etYear");
            final EditText etAlbumArtist = (EditText) get(act, "etAlbumArtist");
            if (etTitle == null || etArtist == null) return;
            final String wantTitle = etTitle.getText().toString().trim();
            final String wantArtist = etArtist.getText().toString().trim();
            final boolean scratch = wantTitle.length() == 0 && wantArtist.length() == 0;
            String q = wantTitle;
            if (q.length() == 0) {
                Object p = get(act, "path");
                if (p == null) {
                    Intent it = act.getIntent();
                    if (it != null) p = it.getStringExtra("path");
                }
                if (p != null) {
                    String name = new File(String.valueOf(p)).getName();
                    int dot = name.lastIndexOf(46);
                    if (dot > 0) name = name.substring(0, dot);
                    q = name.replaceFirst("^\\d+[\\s._-]+", "").trim();
                }
            }
            if (q.length() == 0) return;
            final String query = q;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    List<MusicApi.Result> list = null;
                    try {
                        list = MusicApi.searchAllForCover(act, query, 0, 8);
                    } catch (Throwable ignored) {
                    }
                    if (list == null || list.isEmpty()) {
                        try {
                            list = MusicApi.searchAll(act, query, 0, 8);
                        } catch (Throwable ignored2) {
                        }
                    }
                    MusicApi.Result best = null;
                    int bestSc = Integer.MIN_VALUE;
                    if (list != null) {
                        for (MusicApi.Result r : list) {
                            if (r == null || r.title == null || r.title.trim().length() == 0) continue;
                            boolean ok;
                            if (scratch) {
                                String qn = norm(query);
                                String tn = norm(r.title);
                                String an = norm(r.artist);
                                ok = score(r, query) >= 45 || (qn.length() > 0 && tn.length() >= 2 && (qn.contains(tn) || tn.contains(qn))) || (qn.length() > 0 && an.length() >= 2 && qn.contains(an));
                            } else {
                                ok = (wantTitle.length() == 0 || loose(r.title, wantTitle)) && (wantArtist.length() == 0 || loose(r.artist, wantArtist));
                            }
                            if (!ok) continue;
                            int sc = score(r, query);
                            if (r.coverUrl != null && r.coverUrl.length() > 0) sc += 5;
                            if (sc > bestSc) {
                                bestSc = sc;
                                best = r;
                            }
                        }
                    }
                    final MusicApi.Result matched = best;
                    byte[] coverBytes = null;
                    if (matched != null) {
                        try {
                            String path = MusicApi.downloadCoverToCache(act.getCacheDir(), matched);
                            if (path != null) {
                                File f = new File(path);
                                if (f.isFile() && f.length() > 0) {
                                    coverBytes = new byte[(int) f.length()];
                                    FileInputStream in = new FileInputStream(f);
                                    int off = 0;
                                    while (off < coverBytes.length) {
                                        int n = in.read(coverBytes, off, coverBytes.length - off);
                                        if (n < 0) break;
                                        off += n;
                                    }
                                    in.close();
                                }
                            }
                        } catch (Throwable ignored3) {
                        }
                    }
                    final byte[] finalCover = coverBytes;
                    UI.post(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (act.isFinishing()) return;
                                if (matched == null) {
                                    Toast.makeText(act, "未匹配到同名同歌手歌曲，保留原信息与封面", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                if (matched.title != null && matched.title.trim().length() > 0) etTitle.setText(matched.title.trim());
                                if (matched.artist != null && matched.artist.trim().length() > 0) etArtist.setText(matched.artist.trim());
                                if (etAlbumArtist != null && etAlbumArtist.getText().toString().trim().length() == 0) {
                                    etAlbumArtist.setText(etArtist.getText().toString().trim());
                                }
                                if (etAlbum != null && matched.album != null && matched.album.trim().length() > 0) etAlbum.setText(matched.album.trim());
                                if (etYear != null && matched.year != null && matched.year.trim().length() > 0) etYear.setText(matched.year.trim());
                                boolean coverOk = false;
                                if (finalCover != null && finalCover.length > 0) {
                                    try {
                                        Method m = act.getClass().getMethod("setCoverBytes", byte[].class);
                                        m.invoke(act, new Object[]{finalCover});
                                        coverOk = true;
                                    } catch (Throwable ignored4) {
                                    }
                                }
                                Toast.makeText(act, coverOk ? "已匹配歌曲信息并自动更新封面（保存后生效）" : "已匹配歌曲信息（保存后生效）", Toast.LENGTH_SHORT).show();
                            } catch (Throwable ignored5) {
                            }
                        }
                    });
                }
            }, "hotfix-editor-match").start();
        } catch (Throwable ignored) {
        }
    }

    /* ==================== 反射工具 ==================== */

    private static float dp(Activity act, float v) {
        return v * act.getResources().getDisplayMetrics().density;
    }

    private static Object get(Object target, String name) {
        try {
            Field f = findField(target.getClass(), name);
            if (f == null) return null;
            f.setAccessible(true);
            return f.get(target);
        } catch (Throwable th) {
            return null;
        }
    }

    private static Object getFieldVal(Object target, String name) {
        return get(target, name);
    }

    private static void set(Object target, String name, Object value) {
        try {
            Field f = findField(target.getClass(), name);
            if (f == null) return;
            f.setAccessible(true);
            f.set(target, value);
        } catch (Throwable ignored) {
        }
    }

    private static Field findField(Class<?> cls, String name) {
        while (cls != null) {
            try {
                return cls.getDeclaredField(name);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    private static boolean bool(Object target, String name) {
        Object o = get(target, name);
        return o instanceof Boolean && ((Boolean) o).booleanValue();
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static Object invokeNoArg(Object target, String name) {
        try {
            Method m = findMethod(target.getClass(), name, new Class[0]);
            if (m == null) return null;
            m.setAccessible(true);
            return m.invoke(target, new Object[0]);
        } catch (Throwable th) {
            return null;
        }
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object[] args) {
        try {
            Method m = findMethod(target.getClass(), name, types);
            if (m == null) return null;
            m.setAccessible(true);
            return m.invoke(target, args);
        } catch (Throwable th) {
            return null;
        }
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>[] types) {
        while (cls != null) {
            try {
                return cls.getDeclaredMethod(name, types);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }
}
