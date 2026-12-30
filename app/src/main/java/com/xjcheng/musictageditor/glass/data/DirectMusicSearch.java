package com.xjcheng.musictageditor.glass.data;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 音乐下载页的客户端直连搜索与专辑封面匹配。
 * 搜索、分页、关键词回退、官方封面匹配与详情页封面兜底均在手机端完成，不经过业务服务器。
 */
public final class DirectMusicSearch {
    private static final String UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";
    private static final String SEARCH_NETEASE = "https://www.24bit.net/api/player/searchOnlineMusicOne";
    private static final String SEARCH_QQ = "https://www.24bit.net/api/player/searchOnlineMusicTwo";
    private static final String DETAIL_BASE = "https://www.24bit.net/music/";
    private static final String NETEASE_CLOUDSEARCH = "https://music.163.com/api/cloudsearch/pc";
    private static final String QQ_SMARTBOX = "https://c.y.qq.com/splcloud/fcgi-bin/smartbox_new.fcg";
    private static final String QQ_PLAY_SINGLE = "https://c.y.qq.com/v8/fcg-bin/fcg_play_single_song.fcg";
    private static final String QQ_COVER_BASE = "https://y.gtimg.cn/music/photo_new/T002R500x500M000";
    private static final String REFERER_24BIT = "https://www.24bit.net/";
    private static final String REFERER_NETEASE = "https://music.163.com/";
    private static final String REFERER_QQ = "https://y.qq.com/";
    private static final String COOKIE_NETEASE = "appver=1.5.0.75771; os=android";
    private static final int PAGE_SIZE = 30;
    private static final long PAGE_TTL_OK = 10L * 60L * 1000L;
    private static final long PAGE_TTL_EMPTY = 2L * 60L * 1000L;
    private static final long COVER_TTL_OK = 6L * 60L * 60L * 1000L;
    private static final long COVER_TTL_FAIL = 10L * 60L * 1000L;

    private static final ExecutorService COVER_POOL = Executors.newFixedThreadPool(8, new ThreadFactory() {
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "lyrictag-dl-cover-" + seq.getAndIncrement());
            t.setDaemon(true);
            return t;
        }
    });

    private static final LinkedHashMap<String, PageEntry> PAGE_CACHE = new LinkedHashMap<String, PageEntry>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, PageEntry> eldest) {
            return size() > 24;
        }
    };

    private static final ConcurrentHashMap<String, CoverEntry> COVER_CACHE = new ConcurrentHashMap<>();

    public static final class Song {
        public String id = "";
        public String name = "";
        public String player = "";
        public String album = "";
        public String cover = "";
    }

    public interface CoverCallback {
        void onCover(String url);
    }

    private static final class PageEntry {
        final List<Song> items;
        final long expireAt;

        PageEntry(List<Song> items, long expireAt) {
            this.items = items;
            this.expireAt = expireAt;
        }
    }

    private static final class PageFetch {
        final boolean ok;
        final List<Song> items;

        PageFetch(boolean ok, List<Song> items) {
            this.ok = ok;
            this.items = items;
        }
    }

    private static final class CoverEntry {
        final String url;
        final long expireAt;

        CoverEntry(String url, long expireAt) {
            this.url = url;
            this.expireAt = expireAt;
        }
    }

    private static final class Candidate {
        String title = "";
        String artist = "";
        String cover = "";
        String mid = "";
    }

    private DirectMusicSearch() {
    }

    /**
     * 搜索一页歌曲；返回 null 表示音源不可用/网络失败，返回空列表表示搜索成功但没有结果。
     */
    public static List<Song> search(String source, String keyword, int offset, int limit) {
        if (keyword == null || keyword.trim().length() == 0) {
            return null;
        }
        String src = "qq".equals(source) ? "qq" : "netease";
        String q = keyword.trim();
        int safeOffset = Math.max(0, offset);
        int lim = limit <= 0 ? 10 : Math.min(limit, PAGE_SIZE);
        int page = safeOffset / PAGE_SIZE + 1;
        int within = safeOffset % PAGE_SIZE;
        List<Song> all = loadPage(src, q, page);
        if (all == null) {
            return null;
        }
        int from = Math.min(within, all.size());
        int to = Math.min(all.size(), from + lim);
        ArrayList<Song> out = new ArrayList<>();
        for (int i = from; i < to; i++) {
            Song s = all.get(i);
            if (s == null) {
                continue;
            }
            Song c = new Song();
            c.id = s.id;
            c.name = s.name;
            c.player = s.player;
            c.album = s.album;
            c.cover = s.cover;
            out.add(c);
        }
        return out;
    }

    private static List<Song> loadPage(String source, String keyword, int page) {
        String key = source + "|" + keyword.toLowerCase(Locale.ROOT) + "|p" + page;
        long now = System.currentTimeMillis();
        synchronized (PAGE_CACHE) {
            PageEntry cached = PAGE_CACHE.get(key);
            if (cached != null) {
                if (cached.expireAt > now) {
                    return new ArrayList<>(cached.items);
                }
                PAGE_CACHE.remove(key);
            }
        }
        PageFetch fetched = fetchWithFallback("qq".equals(source) ? 2 : 1, keyword, page);
        if (fetched == null || !fetched.ok) {
            return null;
        }
        long ttl = fetched.items.isEmpty() ? PAGE_TTL_EMPTY : PAGE_TTL_OK;
        synchronized (PAGE_CACHE) {
            PAGE_CACHE.put(key, new PageEntry(new ArrayList<>(fetched.items), now + ttl));
        }
        return new ArrayList<>(fetched.items);
    }

    private static PageFetch fetchWithFallback(int srcType, String keyword, int page) {
        String q = keyword == null ? "" : keyword.trim();
        if (q.length() == 0) {
            return null;
        }
        ArrayList<String> variants = new ArrayList<>();
        variants.add(q);
        String collapsed = q.replaceAll("[ \\t\\r\\n\\u3000]+", " ").trim();
        if (collapsed.length() > 0 && !variants.contains(collapsed)) {
            variants.add(collapsed);
        }
        String nospace = collapsed.replace(" ", "");
        if (nospace.length() > 0 && !variants.contains(nospace)) {
            variants.add(nospace);
        }
        String noParen = q;
        int lp = noParen.indexOf('（');
        if (lp > 0) {
            noParen = noParen.substring(0, lp).trim();
        }
        int lp2 = noParen.indexOf('(');
        if (lp2 > 0) {
            noParen = noParen.substring(0, lp2).trim();
        }
        if (noParen.length() > 0 && !variants.contains(noParen)) {
            variants.add(noParen);
        }
        String[] parts = collapsed.split(" ");
        if (parts.length >= 2) {
            String pair = parts[0] + " " + parts[1];
            if (!variants.contains(pair)) {
                variants.add(pair);
            }
        }
        PageFetch lastValid = null;
        for (String v : variants) {
            String resp = postSearch(srcType, v, page);
            if (resp == null || resp.length() == 0) {
                break;
            }
            PageFetch pf = parsePage(resp);
            if (!pf.ok) {
                break;
            }
            lastValid = pf;
            if (!pf.items.isEmpty()) {
                return pf;
            }
        }
        if (lastValid == null && parts.length > 1) {
            int tried = 0;
            for (String part : parts) {
                if (part.length() < 2) {
                    continue;
                }
                String resp = postSearch(srcType, part, page);
                if (resp == null || resp.length() == 0) {
                    break;
                }
                PageFetch pf = parsePage(resp);
                if (!pf.ok) {
                    break;
                }
                lastValid = pf;
                if (!pf.items.isEmpty()) {
                    return pf;
                }
                tried++;
                if (tried >= 3) {
                    break;
                }
            }
        }
        return lastValid != null ? lastValid : new PageFetch(false, Collections.<Song>emptyList());
    }

    private static String postSearch(int srcType, String keyword, int page) {
        HttpURLConnection conn = null;
        try {
            String api = srcType == 2 ? SEARCH_QQ : SEARCH_NETEASE;
            byte[] payload = new JSONObject().put("keyword", keyword).put("page", Math.max(1, page)).toString().getBytes("UTF-8");
            conn = (HttpURLConnection) new URL(api).openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(7000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Referer", REFERER_24BIT);
            conn.setRequestProperty("Origin", "https://www.24bit.net");
            conn.setRequestProperty("Accept", "application/json, text/plain, */*");
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
            conn.setFixedLengthStreamingMode(payload.length);
            OutputStream out = conn.getOutputStream();
            out.write(payload);
            out.flush();
            out.close();
            if (conn.getResponseCode() != 200) {
                return "";
            }
            return readString(conn.getInputStream());
        } catch (Throwable unused) {
            return "";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static PageFetch parsePage(String resp) {
        try {
            JSONObject json = new JSONObject(resp);
            if (!json.optBoolean("status", false)) {
                return new PageFetch(false, Collections.<Song>emptyList());
            }
            JSONArray arr = json.optJSONArray("result");
            ArrayList<Song> items = new ArrayList<>();
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) {
                        continue;
                    }
                    Song s = new Song();
                    s.id = o.optString("id", "").trim();
                    s.name = o.optString("name", "").trim();
                    s.player = o.optString("player", "").trim();
                    s.album = o.optString("album", "").trim();
                    s.cover = normalizeCoverUrl(o.optString("cover", ""));
                    if (s.id.length() > 0 && s.name.length() > 0) {
                        items.add(s);
                    }
                }
            }
            return new PageFetch(true, items);
        } catch (Throwable unused) {
            return new PageFetch(false, Collections.<Song>emptyList());
        }
    }

    /* ===================== 专辑封面：官方优先 + 第三方详情页兜底 ===================== */

    /**
     * 异步解析歌曲的专辑封面：先用搜索歌手名 + 歌曲名匹配 QQ 音乐 / 网易云音乐官方封面，
     * 匹配不到时读取 24bit 详情页自带封面，最后回退到搜索结果中的原始封面。
     */
    public static void resolveCoverAsync(final String source, final String id, final String name, final String player, final String rawCover, final CoverCallback callback) {
        if (callback == null) {
            return;
        }
        final String src = "qq".equals(source) ? "qq" : "netease";
        final String cacheKey = src + "|" + safeLower(id) + "|" + normText(name) + "|" + normText(player);
        long now = System.currentTimeMillis();
        CoverEntry cached = COVER_CACHE.get(cacheKey);
        if (cached != null && cached.expireAt > now) {
            if (cached.url.length() > 0) {
                callback.onCover(cached.url);
            }
            return;
        }
        COVER_POOL.execute(new Runnable() {
            @Override
            public void run() {
                String resolved = "";
                try {
                    resolved = resolveCoverBlocking(src, id, name, player, rawCover);
                } catch (Throwable ignored) {
                }
                if (resolved == null) {
                    resolved = "";
                }
                long ttl = resolved.length() > 0 ? COVER_TTL_OK : COVER_TTL_FAIL;
                if (COVER_CACHE.size() > 600) {
                    COVER_CACHE.clear();
                }
                COVER_CACHE.put(cacheKey, new CoverEntry(resolved, System.currentTimeMillis() + ttl));
                if (resolved.length() > 0) {
                    try {
                        callback.onCover(resolved);
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
    }

    private static String resolveCoverBlocking(String source, String id, String name, String player, String rawCover) {
        String official;
        if ("qq".equals(source)) {
            official = lookupQqCover(name, player);
            if (official.length() == 0) {
                official = lookupNeteaseCover(name, player);
            }
        } else {
            official = lookupNeteaseCover(name, player);
            if (official.length() == 0) {
                official = lookupQqCover(name, player);
            }
        }
        if (official.length() > 0) {
            return official;
        }
        String pageType = "qq".equals(source) ? "b" : "c";
        String detailCover = fetchDetailCover(pageType, id);
        if (detailCover.length() > 0) {
            return detailCover;
        }
        return normalizeCoverUrl(rawCover);
    }

    private static String lookupNeteaseCover(String name, String player) {
        for (String kw : coverVariants(name, player)) {
            List<Candidate> list = neteaseCandidates(kw);
            Candidate best = pickBest(name, player, list);
            if (best != null && best.cover.length() > 0) {
                return withNeteaseSize(best.cover);
            }
        }
        return "";
    }

    private static String lookupQqCover(String name, String player) {
        for (String kw : coverVariants(name, player)) {
            List<Candidate> list = qqCandidates(kw);
            Candidate best = pickBest(name, player, list);
            if (best != null && best.mid.length() > 0) {
                String cover = qqDetailCover(best.mid);
                if (cover.length() > 0) {
                    return cover;
                }
            }
        }
        return "";
    }

    private static List<String> coverVariants(String name, String player) {
        String title = name == null ? "" : name.trim();
        String artist = player == null ? "" : player.trim();
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (title.length() == 0) {
            return new ArrayList<>(out);
        }
        if (artist.length() > 0) {
            out.add(title + " " + artist);
        }
        String baseTitle = title;
        int cut = baseTitle.indexOf('(');
        if (cut <= 0) {
            cut = baseTitle.indexOf('（');
        }
        if (cut > 0) {
            baseTitle = baseTitle.substring(0, cut).trim();
        }
        if (baseTitle.length() > 0 && !baseTitle.equals(title) && artist.length() > 0) {
            out.add(baseTitle + " " + artist);
        }
        if (baseTitle.length() > 0) {
            out.add(baseTitle);
        }
        out.add(title);
        // 多歌手用 & / 、 连接时，补充只用第一位歌手的检索词，提高官方匹配率。
        String firstArtist = artist.split("\\s*(?:/|&|、|,|，|\\bfeat\\.?|\\bft\\.?)\\s*")[0].trim();
        if (firstArtist.length() > 0 && !firstArtist.equals(artist)) {
            out.add(title + " " + firstArtist);
            if (baseTitle.length() > 0 && !baseTitle.equals(title)) {
                out.add(baseTitle + " " + firstArtist);
            }
        }
        return new ArrayList<>(out);
    }

    private static List<Candidate> neteaseCandidates(String keyword) {
        ArrayList<Candidate> out = new ArrayList<>();
        String url = NETEASE_CLOUDSEARCH + "?s=" + enc(keyword) + "&type=1&limit=5&offset=0";
        String resp = httpGet(url, REFERER_NETEASE, COOKIE_NETEASE, 3000, 4000);
        if (resp.length() == 0) {
            return out;
        }
        try {
            JSONObject result = new JSONObject(resp).optJSONObject("result");
            JSONArray songs = result == null ? null : result.optJSONArray("songs");
            if (songs == null) {
                return out;
            }
            for (int i = 0; i < songs.length(); i++) {
                JSONObject s = songs.optJSONObject(i);
                if (s == null) {
                    continue;
                }
                Candidate c = new Candidate();
                c.title = s.optString("name", "");
                JSONArray ar = s.optJSONArray("ar");
                if (ar == null) {
                    ar = s.optJSONArray("artists");
                }
                StringBuilder sb = new StringBuilder();
                if (ar != null) {
                    for (int j = 0; j < ar.length(); j++) {
                        JSONObject a = ar.optJSONObject(j);
                        if (a != null) {
                            if (sb.length() > 0) {
                                sb.append(" / ");
                            }
                            sb.append(a.optString("name", ""));
                        }
                    }
                }
                c.artist = sb.toString();
                JSONObject al = s.optJSONObject("al");
                if (al == null) {
                    al = s.optJSONObject("album");
                }
                String pic = al == null ? "" : al.optString("picUrl", "");
                c.cover = normalizeCoverUrl(pic);
                out.add(c);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static List<Candidate> qqCandidates(String keyword) {
        ArrayList<Candidate> out = new ArrayList<>();
        String url = QQ_SMARTBOX + "?key=" + enc(keyword) + "&format=json&inCharset=utf8&outCharset=utf-8&utf8=1";
        String resp = httpGet(url, REFERER_QQ, null, 3000, 4000);
        if (resp.length() == 0) {
            return out;
        }
        try {
            JSONObject data = new JSONObject(resp).optJSONObject("data");
            JSONObject song = data == null ? null : data.optJSONObject("song");
            JSONArray arr = song == null ? null : song.optJSONArray("itemlist");
            if (arr == null) {
                return out;
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                Candidate c = new Candidate();
                c.mid = o.optString("mid", "");
                c.title = o.optString("name", "");
                c.artist = o.optString("singer", "");
                if (c.mid.length() > 0) {
                    out.add(c);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static String qqDetailCover(String mid) {
        String url = QQ_PLAY_SINGLE + "?songmid=" + enc(mid) + "&format=json";
        String resp = httpGet(url, REFERER_QQ, null, 3000, 4000);
        if (resp.length() == 0) {
            return "";
        }
        try {
            JSONArray data = new JSONObject(resp).optJSONArray("data");
            if (data == null || data.length() == 0) {
                return "";
            }
            JSONObject s = data.optJSONObject(0);
            JSONObject album = s == null ? null : s.optJSONObject("album");
            String amid = album == null ? "" : album.optString("mid", "");
            if (amid.length() == 0) {
                return "";
            }
            return QQ_COVER_BASE + amid + ".jpg";
        } catch (Throwable unused) {
            return "";
        }
    }

    private static Candidate pickBest(String title, String artist, List<Candidate> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        String targetTitle = normText(title);
        String targetArtist = normText(artist);
        Candidate best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Candidate c : list) {
            if (c == null) {
                continue;
            }
            String ct = normText(c.title);
            String ca = normText(c.artist);
            int titleScore = 0;
            if (targetTitle.length() > 0 && ct.length() > 0) {
                if (targetTitle.equals(ct)) {
                    titleScore = 60;
                } else if (ct.contains(targetTitle) || targetTitle.contains(ct)) {
                    titleScore = 32;
                } else {
                    titleScore = -30;
                }
            }
            int artistScore = 0;
            if (targetArtist.length() > 0 && ca.length() > 0) {
                if (targetArtist.equals(ca)) {
                    artistScore = 45;
                } else if (ca.contains(targetArtist) || targetArtist.contains(ca)) {
                    artistScore = 24;
                } else {
                    artistScore = -12;
                }
            }
            // 标题必须基本匹配，避免仅歌手相同却匹配到别的歌。
            if (titleScore < 32) {
                continue;
            }
            int score = titleScore + artistScore;
            if (score > bestScore) {
                bestScore = score;
                best = c;
            }
        }
        return best;
    }

    private static String fetchDetailCover(String pageType, String id) {
        if (!"a".equals(pageType) && !"b".equals(pageType) && !"c".equals(pageType)) {
            pageType = "c";
        }
        if (id == null || !Pattern.matches("^[A-Za-z0-9_-]{6,90}$", id)) {
            return "";
        }
        String html = httpGet(DETAIL_BASE + pageType + "/" + id, REFERER_24BIT, null, 4500, 6000);
        if (html.length() == 0) {
            return "";
        }
        try {
            String plain = html.replace("\\/", "/").replace("\\\"", "\"");
            Matcher m = Pattern.compile("\"cover\"\\s*:\\s*\"(https?://[^\"]+)\"").matcher(plain);
            if (!m.find()) {
                return "";
            }
            String cover = normalizeCoverUrl(m.group(1));
            if (!isAllowedCoverHost(cover)) {
                return "";
            }
            if (cover.contains("music.126.net")) {
                return withNeteaseSize(cover);
            }
            return cover;
        } catch (Throwable unused) {
            return "";
        }
    }

    private static boolean isAllowedCoverHost(String url) {
        try {
            String host = new URL(url).getHost();
            if (host == null) {
                return false;
            }
            host = host.toLowerCase(Locale.ROOT);
            return host.endsWith("segmentfault.com")
                    || host.endsWith("music.126.net")
                    || host.endsWith(".126.net")
                    || host.endsWith(".gtimg.cn")
                    || host.endsWith(".qq.com")
                    || host.endsWith(".24bit.net")
                    || host.equals("24bit.net")
                    || host.endsWith(".kugou.com")
                    || host.endsWith(".kuwo.cn");
        } catch (Throwable unused) {
            return false;
        }
    }

    private static String withNeteaseSize(String url) {
        if (url == null || url.length() == 0) {
            return "";
        }
        if (!url.contains("music.126.net")) {
            return url;
        }
        if (url.contains("param=")) {
            return url;
        }
        return url + (url.contains("?") ? "&" : "?") + "param=500y500";
    }

    private static String normalizeCoverUrl(String url) {
        if (url == null) {
            return "";
        }
        String u = url.trim();
        if (u.length() == 0) {
            return "";
        }
        if (u.startsWith("//")) {
            u = "https:" + u;
        } else if (u.startsWith("http://")) {
            u = "https://" + u.substring(7);
        }
        return u;
    }

    private static String httpGet(String url, String referer, String cookie, int connectMs, int readMs) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept", "application/json,text/plain,*/*");
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
            if (referer != null && referer.length() > 0) {
                conn.setRequestProperty("Referer", referer);
            }
            if (cookie != null && cookie.length() > 0) {
                conn.setRequestProperty("Cookie", cookie);
            }
            if (conn.getResponseCode() != 200) {
                return "";
            }
            return readString(conn.getInputStream());
        } catch (Throwable unused) {
            return "";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String readString(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), "UTF-8");
        } finally {
            try {
                in.close();
            } catch (Throwable ignored) {
            }
        }
    }

        private static String enc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, "UTF-8");
        } catch (Throwable unused) {
            return s == null ? "" : s;
        }
    }

    private static String safeLower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }

    private static String normText(String s) {
        if (s == null) {
            return "";
        }
        String t = s.toLowerCase(Locale.ROOT);
        t = t.replaceAll("[\\(（\\[【].*?[\\)）\\]】]", "");
        return t.replaceAll("[\\s\\p{Punct}，。！？、：；·•“”‘’《》<>\\-_/\\\\&]+", "");
    }
}
