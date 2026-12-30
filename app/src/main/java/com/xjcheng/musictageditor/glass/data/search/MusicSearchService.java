package com.xjcheng.musictageditor.glass.data.search;

import android.content.Context;
import com.xjcheng.musictageditor.glass.Prefs;
import com.xjcheng.musictageditor.glass.data.MusicApi;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 多源聚合检索服务：
 * 1. 各音源并发执行，单轮总耗时受统一超时保护，慢源不会拖住整个列表；
 * 2. 结果按「模式 + 关键词 + 分页 + 已启用音源」做短期 LRU 缓存，减少重复请求与限流风险；
 * 3. 共享 20 线程工作池，QQ / 网易云等音源并行执行；完成一个音源即流式回调页面；
 * 4. 页面层只依赖 {@link #search(Context, String, int, int, int)}，不再关心具体音源顺序。
 */
public final class MusicSearchService {
    public static final int MODE_ALL = 0;
    public static final int MODE_COVER = 1;
    public static final int MODE_LYRICS = 2;

    private static final long CACHE_TTL_MS = 5L * 60L * 1000L;
    private static final int CACHE_MAX = 48;
    private static final long ROUND_TIMEOUT_MS = 5000L;

    private static final ExecutorService POOL = Executors.newFixedThreadPool(20, new ThreadFactory() {
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "lyrictag-search-" + seq.getAndIncrement());
            t.setDaemon(true);
            return t;
        }
    });

    private static final LinkedHashMap<String, CacheEntry> CACHE = new LinkedHashMap<String, CacheEntry>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
            return size() > CACHE_MAX;
        }
    };

    private static final class CacheEntry {
        final long expiresAt;
        final List<MusicApi.Result> items;

        CacheEntry(long expiresAt, List<MusicApi.Result> items) {
            this.expiresAt = expiresAt;
            this.items = items;
        }
    }

    private MusicSearchService() {
    }

    public static List<MusicApi.Result> search(Context context, String keyword, int offset, int limit, int mode) {
        ArrayList<MusicApi.Result> empty = new ArrayList<>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return empty;
        }
        final String query = keyword.trim();
        final int safeOffset = Math.max(0, offset);
        int lim = limit <= 0 ? 12 : limit;

        boolean netease = Prefs.neteaseEnabled(context);
        boolean qq = Prefs.qqEnabled(context);
        boolean kugou = Prefs.kugouEnabled(context);
        boolean itunes = Prefs.itunesEnabled(context);
        if (!netease && !qq && !kugou && !itunes) {
            netease = true;
        }

        String key = mode + "|" + query.toLowerCase(Locale.ROOT) + "|" + safeOffset + "|" + lim
                + "|" + (netease ? 1 : 0) + (qq ? 1 : 0) + (kugou ? 1 : 0) + (itunes ? 1 : 0);
        long now = System.currentTimeMillis();
        synchronized (CACHE) {
            CacheEntry cached = CACHE.get(key);
            if (cached != null) {
                if (cached.expiresAt > now) {
                    return new ArrayList<>(cached.items);
                }
                CACHE.remove(key);
            }
        }

        final boolean useNetease = netease;
        final boolean useQQ = qq && safeOffset <= 0;
        final boolean useKugou = kugou;
        final boolean useItunes = itunes && mode != MODE_LYRICS;
        final int finalLim = lim;

        List<SearchProvider> providers = new ArrayList<>();
        if (useNetease) {
            providers.add(new SearchProvider() {
                @Override
                public String id() {
                    return "netease";
                }

                @Override
                public List<MusicApi.Result> search(String kw, int off, int lmt) throws Exception {
                    return MusicApi.searchNetEase(kw, off, Math.max(12, lmt));
                }
            });
        }
        if (useQQ) {
            providers.add(new SearchProvider() {
                @Override
                public String id() {
                    return "qq";
                }

                @Override
                public List<MusicApi.Result> search(String kw, int off, int lmt) throws Exception {
                    return MusicApi.searchQQ(kw, Math.max(4, Math.min(6, lmt)));
                }
            });
        }
        if (useKugou) {
            providers.add(new SearchProvider() {
                @Override
                public String id() {
                    return "kugou";
                }

                @Override
                public List<MusicApi.Result> search(String kw, int off, int lmt) throws Exception {
                    return MusicApi.searchKugou(kw, off, Math.max(8, Math.min(12, lmt)));
                }
            });
        }
        if (useItunes) {
            providers.add(new SearchProvider() {
                @Override
                public String id() {
                    return "itunes";
                }

                @Override
                public List<MusicApi.Result> search(String kw, int off, int lmt) throws Exception {
                    int cap = mode == MODE_COVER ? 6 : (off > 0 ? 6 : 8);
                    return MusicApi.searchItunes(kw, off, Math.min(lmt, cap));
                }
            });
        }

        ArrayList<MusicApi.Result> merged = new ArrayList<>();
        if (!providers.isEmpty()) {
            List<Callable<List<MusicApi.Result>>> tasks = new ArrayList<>();
            for (final SearchProvider provider : providers) {
                tasks.add(new Callable<List<MusicApi.Result>>() {
                    @Override
                    public List<MusicApi.Result> call() throws Exception {
                        try {
                            return provider.search(query, safeOffset, finalLim);
                        } catch (Exception e) {
                            return new ArrayList<>();
                        } catch (Throwable t) {
                            return new ArrayList<>();
                        }
                    }
                });
            }
            try {
                List<Future<List<MusicApi.Result>>> futures = POOL.invokeAll(tasks, ROUND_TIMEOUT_MS, TimeUnit.MILLISECONDS);
                for (Future<List<MusicApi.Result>> future : futures) {
                    try {
                        List<MusicApi.Result> part = future.get();
                        if (part != null && !part.isEmpty()) {
                            merged.addAll(part);
                        }
                    } catch (ExecutionException ignored) {
                    } catch (Throwable ignored) {
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Throwable ignored) {
            }
        }

        if (merged.isEmpty()) {
            try {
                merged.addAll(MusicApi.searchNetEase(query, safeOffset, Math.max(12, lim)));
            } catch (Throwable ignored) {
            }
        }
        if (safeOffset <= 0) {
            MusicApi.rankResults(merged, query);
        }

        if (!merged.isEmpty()) {
            synchronized (CACHE) {
                CACHE.put(key, new CacheEntry(System.currentTimeMillis() + CACHE_TTL_MS, new ArrayList<>(merged)));
            }
        }
        return merged;
    }

    public interface StreamListener {
        void onProviderResults(String providerId, List<MusicApi.Result> items);
    }

    /**
     * 逐源流式检索：每个音源独立并发执行，哪个音源先完成就先回调该音源结果。
     * 达到统一超时后取消尚未完成的任务；超时/中断时不缓存不完整结果。
     */
    public static void searchStream(Context context, String keyword, int offset, int limit, int mode, StreamListener listener) {
        if (context == null || keyword == null || keyword.trim().isEmpty() || listener == null) {
            return;
        }
        final String query = keyword.trim();
        final int safeOffset = Math.max(0, offset);
        final int lim = limit <= 0 ? 10 : limit;

        boolean netease = Prefs.neteaseEnabled(context);
        boolean qq = Prefs.qqEnabled(context);
        boolean kugou = Prefs.kugouEnabled(context);
        boolean itunes = Prefs.itunesEnabled(context);

        // Apply mode/page restrictions before choosing the default source. For example,
        // an iTunes-only configuration cannot serve lyrics, so fall back to NetEase.
        boolean useNetease = netease;
        boolean useQQ = qq && safeOffset <= 0;
        boolean useKugou = kugou;
        boolean useItunes = itunes && mode != MODE_LYRICS;
        if (!useNetease && !useQQ && !useKugou && !useItunes) {
            useNetease = true;
        }
        final boolean searchNetease = useNetease;
        final boolean searchQQ = useQQ;
        final boolean searchKugou = useKugou;
        final boolean searchItunes = useItunes;
        final String cacheKey = mode + "|" + query.toLowerCase(Locale.ROOT) + "|" + safeOffset + "|" + lim
                + "|" + (searchNetease ? 1 : 0) + (searchQQ ? 1 : 0) + (searchKugou ? 1 : 0) + (searchItunes ? 1 : 0);

        List<MusicApi.Result> cachedItems = null;
        long now = System.currentTimeMillis();
        synchronized (CACHE) {
            CacheEntry cached = CACHE.get(cacheKey);
            if (cached != null) {
                if (cached.expiresAt > now && cached.items != null && !cached.items.isEmpty()) {
                    cachedItems = new ArrayList<>(cached.items);
                } else {
                    CACHE.remove(cacheKey);
                }
            }
        }
        if (cachedItems != null) {
            try {
                listener.onProviderResults("cache", cachedItems);
            } catch (Throwable ignored) {
            }
            return;
        }

        List<SearchProvider> providers = new ArrayList<>();
        if (searchNetease) {
            providers.add(new SearchProvider() {
                @Override public String id() { return "netease"; }
                @Override public List<MusicApi.Result> search(String kw, int off, int lmt) throws Exception {
                    return MusicApi.searchNetEase(kw, off, Math.max(12, lmt));
                }
            });
        }
        if (searchQQ) {
            providers.add(new SearchProvider() {
                @Override public String id() { return "qq"; }
                @Override public List<MusicApi.Result> search(String kw, int off, int lmt) throws Exception {
                    return MusicApi.searchQQ(kw, Math.max(4, Math.min(10, lmt)));
                }
            });
        }
        if (searchKugou) {
            providers.add(new SearchProvider() {
                @Override public String id() { return "kugou"; }
                @Override public List<MusicApi.Result> search(String kw, int off, int lmt) throws Exception {
                    return MusicApi.searchKugou(kw, off, Math.max(8, Math.min(12, lmt)));
                }
            });
        }
        if (searchItunes) {
            providers.add(new SearchProvider() {
                @Override public String id() { return "itunes"; }
                @Override public List<MusicApi.Result> search(String kw, int off, int lmt) throws Exception {
                    return MusicApi.searchItunes(kw, off, Math.min(lmt, 10));
                }
            });
        }

        final class Batch {
            final String id;
            final List<MusicApi.Result> items;
            Batch(String id, List<MusicApi.Result> items) {
                this.id = id;
                this.items = items;
            }
        }

        final ArrayList<MusicApi.Result> merged = new ArrayList<>();
        boolean allProvidersCompleted = providers.isEmpty();
        if (!providers.isEmpty()) {
            ExecutorCompletionService<Batch> completion = new ExecutorCompletionService<>(POOL);
            List<Future<Batch>> futures = new ArrayList<>();
            for (final SearchProvider provider : providers) {
                futures.add(completion.submit(new Callable<Batch>() {
                    @Override
                    public Batch call() {
                        try {
                            List<MusicApi.Result> items = provider.search(query, safeOffset, lim);
                            return new Batch(provider.id(), items == null ? new ArrayList<MusicApi.Result>() : items);
                        } catch (Exception e) {
                            return new Batch(provider.id(), new ArrayList<MusicApi.Result>());
                        }
                    }
                }));
            }

            int completed = 0;
            boolean interrupted = false;
            long deadline = System.currentTimeMillis() + ROUND_TIMEOUT_MS;
            try {
                while (completed < providers.size()) {
                    long remaining = deadline - System.currentTimeMillis();
                    if (remaining <= 0L) {
                        break;
                    }
                    Future<Batch> finished = completion.poll(remaining, TimeUnit.MILLISECONDS);
                    if (finished == null) {
                        break;
                    }
                    completed++;
                    try {
                        Batch batch = finished.get();
                        if (batch != null && batch.items != null && !batch.items.isEmpty()) {
                            ArrayList<MusicApi.Result> delivered = new ArrayList<>(batch.items);
                            merged.addAll(delivered);
                            try {
                                listener.onProviderResults(batch.id, delivered);
                            } catch (Throwable ignored) {
                                // A UI callback failure must not prevent other providers from completing.
                            }
                        }
                    } catch (ExecutionException ignored) {
                        // A failed provider is isolated; other providers can still return useful results.
                    } catch (java.util.concurrent.CancellationException ignored) {
                        // Count this completed task and continue collecting the remaining providers.
                    }
                }
            } catch (InterruptedException e) {
                interrupted = true;
            } finally {
                for (Future<Batch> future : futures) {
                    if (future != null && !future.isDone()) {
                        future.cancel(true);
                    }
                }
                if (interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
            allProvidersCompleted = completed == providers.size() && !interrupted;
        }

        // Do not poison the cache with an empty response or a partial response caused by timeout.
        if (allProvidersCompleted && !merged.isEmpty()) {
            synchronized (CACHE) {
                CACHE.put(cacheKey, new CacheEntry(System.currentTimeMillis() + CACHE_TTL_MS, new ArrayList<>(merged)));
            }
        }
    }

    /** 关闭或调整搜索源配置后可调用，避免旧缓存继续命中。 */
    public static synchronized void clearCache() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }
}