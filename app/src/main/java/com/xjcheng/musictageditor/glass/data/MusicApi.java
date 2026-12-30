package com.xjcheng.musictageditor.glass.data;

import android.content.Context;
import android.util.Base64;
import com.xjcheng.musictageditor.glass.EditorActivity;
import com.xjcheng.musictageditor.glass.Prefs;
import com.xjcheng.musictageditor.glass.data.search.MusicSearchService;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

public final class MusicApi {
    private static final String UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";
    private static final int SEARCH_CONNECT_TIMEOUT_MS = 2000;
    private static final int SEARCH_READ_TIMEOUT_MS = 3000;
    private static final int QQ_QUERY_TIMEOUT_MS = 2500;
    private static final int QQ_FALLBACK_CONNECT_TIMEOUT_MS = 1200;
    private static final int QQ_FALLBACK_READ_TIMEOUT_MS = 1800;
    private static final int QQ_DETAIL_CONNECT_TIMEOUT_MS = 1800;
    private static final int QQ_DETAIL_READ_TIMEOUT_MS = 2200;
    private static final java.util.concurrent.ExecutorService QQ_DETAIL_POOL = java.util.concurrent.Executors.newFixedThreadPool(8, new java.util.concurrent.ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "lyrictag-qq-detail");
            t.setDaemon(true);
            return t;
        }
    });

    public static class Result {
        public String title = "";
        public String artist = "";
        public String album = "";
        public String year = "";
        public String coverUrl = "";
        public String source = "";
        public long id = 0;
        public String extra = "";
        public long durationMs = 0;
    }

    private MusicApi() {
    }

    public static List<Result> searchAll(Context context, String str, int i, int i2) {
        return MusicSearchService.search(context, str, i, i2, MusicSearchService.MODE_ALL);
    }

    private static String normText(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(Locale.ROOT).replaceAll("[\\s\\(\\)\\[\\]【】《》<>·•\\-_/\\\\,，.。!！?？:：;；'\"“”‘’]+", "");
    }

    public static int relevance(Result r, String query) {
        if (r == null || query == null) {
            return 0;
        }
        String q = normText(query);
        if (q.length() == 0) {
            return 0;
        }
        String title = normText(r.title);
        String artist = normText(r.artist);
        String album = normText(r.album);
        int score = 0;
        if (title.length() > 0) {
            if (title.equals(q)) {
                score += 120;
            } else if (q.startsWith(title) && title.length() >= 2) {
                score += 85;
            } else if (title.startsWith(q)) {
                score += 78;
            } else if (title.contains(q)) {
                score += 62;
            } else if (q.contains(title) && title.length() >= 2) {
                score += 52;
            }
            if ((title + artist).equals(q) || (artist + title).equals(q)) {
                score += 45;
            }
        }
        String[] tokens = query.trim().toLowerCase(Locale.ROOT).split("[\\s/|,，]+");
        for (String token : tokens) {
            String nt = normText(token);
            if (nt.length() == 0) {
                continue;
            }
            if (title.equals(nt)) {
                score += 36;
            } else if (title.contains(nt)) {
                score += 22;
            } else if (artist.contains(nt)) {
                score += 20;
            } else if (album.contains(nt)) {
                score += 6;
            }
        }
        if (artist.length() > 0) {
            if (artist.equals(q)) {
                score += 70;
            } else if (q.contains(artist)) {
                score += 42;
            } else if (artist.contains(q) && q.length() >= 2) {
                score += 34;
            }
            if (title.length() > 0 && q.contains(title) && q.contains(artist)) {
                score += 40;
            }
        }
        if (album.length() > 0 && q.contains(album) && album.length() >= 2) {
            score += 12;
        }
        if (r.year != null && r.year.length() == 4) {
            score += 2;
        }
        if ("netease".equals(r.source)) {
            score += 3;
        } else if ("qq".equals(r.source)) {
            score += 2;
        } else if ("kugou".equals(r.source)) {
            score += 1;
        }
        return score;
    }

    public static void rankResults(List<Result> list, final String query) {
        if (list == null || list.size() <= 1) {
            return;
        }
        try {
            Collections.sort(list, new Comparator<Result>() {
                @Override
                public int compare(Result a, Result b) {
                    int sa = relevance(a, query);
                    int sb = relevance(b, query);
                    if (sa != sb) {
                        return sb - sa;
                    }
                    return 0;
                }
            });
        } catch (Throwable ignored) {
        }
    }

    public static List<Result> searchAllForCover(Context context, String str, int offset, int limit) {
        return MusicSearchService.search(context, str, offset, limit, MusicSearchService.MODE_COVER);
    }

    public static List<Result> searchAllForLyrics(Context context, String str, int offset, int limit) {
        return MusicSearchService.search(context, str, offset, limit, MusicSearchService.MODE_LYRICS);
    }

    public static List<Result> searchQQ(String str, int limit) throws Exception {
        final ArrayList<Result> out = new ArrayList<>();
        String url = "https://c.y.qq.com/splcloud/fcgi-bin/smartbox_new.fcg?key=" + enc(str) + "&format=json&inCharset=utf8&outCharset=utf-8&utf8=1";
        JSONObject data = new JSONObject(httpGetSearch(url, QQ_QUERY_TIMEOUT_MS, QQ_QUERY_TIMEOUT_MS)).optJSONObject("data");
        JSONObject song = data == null ? null : data.optJSONObject("song");
        JSONArray arr = song == null ? null : song.optJSONArray("itemlist");
        if (Thread.currentThread().isInterrupted()) {
            return out;
        }
        if ((arr == null || arr.length() == 0) && str != null) {
            String shortKey = str.trim();
            int cut = shortKey.indexOf(' ');
            if (cut < 0) {
                cut = shortKey.indexOf('/');
            }
            if (cut > 0) {
                shortKey = shortKey.substring(0, cut).trim();
                if (shortKey.length() > 0) {
                    String url2 = "https://c.y.qq.com/splcloud/fcgi-bin/smartbox_new.fcg?key=" + enc(shortKey) + "&format=json&inCharset=utf8&outCharset=utf-8&utf8=1";
                    JSONObject data2 = new JSONObject(httpGetSearch(url2, QQ_FALLBACK_CONNECT_TIMEOUT_MS, QQ_FALLBACK_READ_TIMEOUT_MS)).optJSONObject("data");
                    JSONObject song2 = data2 == null ? null : data2.optJSONObject("song");
                    arr = song2 == null ? null : song2.optJSONArray("itemlist");
                }
            }
        }
        if (arr == null) {
            return out;
        }
        int max = Math.max(1, limit);
        ArrayList<String> mids = new ArrayList<>();
        for (int i = 0; i < arr.length() && out.size() < max; i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) {
                continue;
            }
            String mid = o.optString("mid", "");
            String name = stripTags(o.optString("name", ""));
            String singer = stripTags(o.optString("singer", ""));
            if (mid.length() == 0 || name.length() == 0) {
                continue;
            }
            Result r = new Result();
            r.source = "qq";
            r.extra = mid;
            r.title = name;
            r.artist = singer;
            out.add(r);
            mids.add(mid);
        }
        if (out.isEmpty()) {
            return out;
        }
        // 并发补齐每首歌的专辑信息与官方封面，避免 10 次 detail 串行拖慢整页搜索
        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(out.size());
        final List<java.util.concurrent.Future<?>> detailTasks = new ArrayList<>();
        for (int i = 0; i < out.size(); i++) {
            final Result r = out.get(i);
            final String mid = mids.get(i);
            detailTasks.add(QQ_DETAIL_POOL.submit(new Runnable() {
                @Override
                public void run() {
                    try {
                        fillQQDetail(r, mid);
                    } catch (Throwable ignored) {
                    } finally {
                        latch.countDown();
                    }
                }
            }));
        }
        boolean detailsComplete = false;
        try {
            detailsComplete = latch.await(2800L, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (!detailsComplete || Thread.currentThread().isInterrupted()) {
            for (java.util.concurrent.Future<?> task : detailTasks) {
                if (task != null && !task.isDone()) {
                    task.cancel(true);
                }
            }
        }
        return out;
    }

    private static void fillQQDetail(Result r, String mid) throws Exception {
        String detail = httpGetSearch("https://c.y.qq.com/v8/fcg-bin/fcg_play_single_song.fcg?songmid=" + enc(mid) + "&format=json", QQ_DETAIL_CONNECT_TIMEOUT_MS, QQ_DETAIL_READ_TIMEOUT_MS);
        JSONArray d = new JSONObject(detail).optJSONArray("data");
        if (d == null || d.length() == 0) {
            return;
        }
        JSONObject s = d.optJSONObject(0);
        if (s == null) {
            return;
        }
        String n = stripTags(s.optString("name", ""));
        if (n.length() > 0) {
            r.title = n;
        }
        JSONArray singers = s.optJSONArray("singer");
        if (singers != null && singers.length() > 0) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < singers.length(); j++) {
                JSONObject sg = singers.optJSONObject(j);
                if (sg != null) {
                    if (sb.length() > 0) {
                        sb.append(" / ");
                    }
                    sb.append(stripTags(sg.optString("name", "")));
                }
            }
            if (sb.length() > 0) {
                r.artist = sb.toString();
            }
        }
        JSONObject album = s.optJSONObject("album");
        if (album != null) {
            r.album = stripTags(album.optString("name", ""));
            String amid = album.optString("mid", "");
            if (amid.length() > 0) {
                r.coverUrl = "https://y.gtimg.cn/music/photo_new/T002R500x500M000" + amid + ".jpg";
            }
            String pub = album.optString("time_public", "");
            if (pub.length() >= 4) {
                r.year = pub.substring(0, 4);
            }
        }
    }

    public static List<Result> searchKugou(String str, int offset, int limit) throws Exception {
        ArrayList<Result> out = new ArrayList<>();
        int size = Math.max(1, limit);
        int page = Math.max(0, offset) / size + 1;
        String url = "https://songsearch.kugou.com/song_search_v2?keyword=" + enc(str) + "&page=" + page + "&pagesize=" + size + "&platform=WebFilter&format=json";
        JSONObject data = new JSONObject(httpGetSearch(url, SEARCH_CONNECT_TIMEOUT_MS, SEARCH_READ_TIMEOUT_MS)).optJSONObject("data");
        JSONArray lists = data == null ? null : data.optJSONArray("lists");
        if (lists == null) {
            return out;
        }
        for (int i = 0; i < lists.length(); i++) {
            JSONObject o = lists.optJSONObject(i);
            if (o == null) {
                continue;
            }
            String name = stripTags(o.optString("SongName", ""));
            String singer = stripTags(o.optString("SingerName", ""));
            if (name.length() == 0) {
                continue;
            }
            Result r = new Result();
            r.source = "kugou";
            r.extra = o.optString("FileHash", o.optString("HQFileHash", ""));
            r.durationMs = o.optLong("Duration", 0L) * 1000L;
            r.title = name;
            r.artist = singer;
            r.album = stripTags(o.optString("AlbumName", ""));
            String img = o.optString("Image", "");
            if (img.length() > 0) {
                img = img.replace("{size}", "500").replace("http://", "https://");
            }
            r.coverUrl = img;
            try {
                r.id = o.optLong("ID", 0);
            } catch (Throwable unused) {
            }
            out.add(r);
        }
        return out;
    }

    private static String stripTags(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("<[^>]+>", "").trim();
    }

    public static List<Result> searchNetEase(String str, int i, int i2) throws Exception {
        JSONArray optJSONArray;
        ArrayList arrayList = new ArrayList();
        JSONObject optJSONObject = new JSONObject(httpGetSearch(
                "https://music.163.com/api/cloudsearch/pc?s=" + enc(str) + "&type=1&offset=" + Math.max(0, i) + "&limit=" + Math.max(1, i2),
                SEARCH_CONNECT_TIMEOUT_MS, SEARCH_READ_TIMEOUT_MS)).optJSONObject("result");
        if (optJSONObject == null || (optJSONArray = optJSONObject.optJSONArray("songs")) == null) {
            return arrayList;
        }
        for (int i3 = 0; i3 < optJSONArray.length(); i3++) {
            JSONObject optJSONObject2 = optJSONArray.optJSONObject(i3);
            if (optJSONObject2 != null) {
                Result result = new Result();
                result.source = "netease";
                result.id = optJSONObject2.optLong("id");
                result.title = optJSONObject2.optString("name");
                JSONArray optJSONArray2 = optJSONObject2.optJSONArray("ar");
                if (optJSONArray2 == null) {
                    optJSONArray2 = optJSONObject2.optJSONArray("artists");
                }
                StringBuilder sb = new StringBuilder();
                if (optJSONArray2 != null) {
                    for (int i4 = 0; i4 < optJSONArray2.length(); i4++) {
                        JSONObject optJSONObject3 = optJSONArray2.optJSONObject(i4);
                        if (optJSONObject3 != null) {
                            if (sb.length() > 0) {
                                sb.append(" / ");
                            }
                            sb.append(optJSONObject3.optString("name"));
                        }
                    }
                }
                result.artist = sb.toString();
                JSONObject optJSONObject4 = optJSONObject2.optJSONObject("al");
                if (optJSONObject4 == null) {
                    optJSONObject4 = optJSONObject2.optJSONObject(EditorActivity.EXTRA_ALBUM);
                }
                long optLong = optJSONObject2.optLong("publishTime", 0L);
                if (optJSONObject4 != null) {
                    result.album = optJSONObject4.optString("name");
                    result.coverUrl = optJSONObject4.optString("picUrl");
                    if (optLong <= 0) {
                        optLong = optJSONObject4.optLong("publishTime", 0L);
                    }
                }
                if (optLong > 0) {
                    try {
                        result.year = new SimpleDateFormat("yyyy", Locale.ROOT).format(new Date(optLong));
                    } catch (Throwable unused) {
                    }
                }
                arrayList.add(result);
            }
        }
        return arrayList;
    }

    public static List<Result> searchItunes(String str, int i, int i2) throws Exception {
        ArrayList arrayList = new ArrayList();
        JSONArray optJSONArray = new JSONObject(httpGetSearch(
                "https://itunes.apple.com/search?term=" + enc(str) + "&media=music&limit=" + Math.max(1, i2) + "&offset=" + Math.max(0, i) + "&country=CN",
                SEARCH_CONNECT_TIMEOUT_MS, SEARCH_READ_TIMEOUT_MS)).optJSONArray("results");
        if (optJSONArray == null) {
            return arrayList;
        }
        for (int i3 = 0; i3 < optJSONArray.length(); i3++) {
            JSONObject optJSONObject = optJSONArray.optJSONObject(i3);
            if (optJSONObject != null) {
                Result result = new Result();
                result.source = "itunes";
                result.title = optJSONObject.optString("trackName");
                result.artist = optJSONObject.optString("artistName");
                result.album = optJSONObject.optString("collectionName");
                String optString = optJSONObject.optString("releaseDate");
                if (optString != null && optString.length() >= 4) {
                    result.year = optString.substring(0, 4);
                }
                String optString2 = optJSONObject.optString("artworkUrl100");
                if (optString2 != null) {
                    optString2 = optString2.replace("100x100bb", "600x600bb");
                }
                result.coverUrl = optString2;
                arrayList.add(result);
            }
        }
        return arrayList;
    }

    public static String fetchLyrics(Result result) {
        if (result == null) {
            return null;
        }
        if (result.id > 0 && "netease".equals(result.source)) {
            try {
                String lyricsNetEase = lyricsNetEase(result.id);
                if (lyricsNetEase != null) {
                    if (lyricsNetEase.trim().length() > 0) {
                        return lyricsNetEase;
                    }
                }
            } catch (Throwable unused) {
            }
        }
        if ("qq".equals(result.source) && result.extra != null && result.extra.length() > 0) {
            try {
                String lyricsQq = lyricsQQ(result.extra);
                if (lyricsQq != null && lyricsQq.trim().length() > 0) {
                    return lyricsQq;
                }
            } catch (Throwable unused2) {
            }
        }
        if ("kugou".equals(result.source) && result.extra != null && result.extra.length() > 0) {
            try {
                String lyricsKg = lyricsKugou(result.extra, result.durationMs);
                if (lyricsKg != null && lyricsKg.trim().length() > 0) {
                    return lyricsKg;
                }
            } catch (Throwable unused3) {
            }
        }
        try {
            String lyricsLrclib = lyricsLrclib(result.title, result.artist);
            if (lyricsLrclib != null) {
                if (lyricsLrclib.trim().length() > 0) {
                    return lyricsLrclib;
                }
            }
        } catch (Throwable unused2) {
        }
        return null;
    }

    public static String lyricsNetEase(long j) throws Exception {
        String optString;
        JSONObject optJSONObject = new JSONObject(httpGet("https://music.163.com/api/song/lyric?id=" + j + "&lv=1&kv=1&tv=-1")).optJSONObject("lrc");
        if (optJSONObject == null || (optString = optJSONObject.optString("lyric")) == null || optString.trim().length() <= 0) {
            return null;
        }
        return optString;
    }

    /** 获取网易云翻译歌词（tlyric），供设置中的“下载翻译”使用。 */
    public static String lyricsNetEaseTranslation(long j) throws Exception {
        try {
            JSONObject optJSONObject = new JSONObject(httpGet("https://music.163.com/api/song/lyric?id=" + j + "&lv=1&kv=1&tv=-1")).optJSONObject("tlyric");
            if (optJSONObject == null) return "";
            String s = optJSONObject.optString("lyric", "");
            return s == null || "null".equals(s) ? "" : s;
        } catch (Throwable unused) {
            return "";
        }
    }

    public static String lyricsQQ(String mid) throws Exception {
        String url = "https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=" + enc(mid) + "&format=json&nobase64=1";
        JSONObject j = new JSONObject(httpGet(url));
        String lyric = j.optString("lyric", "");
        if (lyric == null || lyric.trim().length() == 0) {
            return null;
        }
        return decodeHtml(lyric);
    }

    public static String lyricsKugou(String hash, long durationMs) throws Exception {
        String searchUrl = "https://krcs.kugou.com/search?ver=1&man=yes&client=mobi&keyword=&duration=" + Math.max(0L, durationMs) + "&hash=" + enc(hash);
        JSONArray arr = new JSONObject(httpGet(searchUrl)).optJSONArray("candidates");
        if (arr == null || arr.length() == 0) {
            return null;
        }
        JSONObject c = arr.optJSONObject(0);
        if (c == null) {
            return null;
        }
        String id = c.optString("id", "");
        String accesskey = c.optString("accesskey", "");
        if (id.length() == 0 || accesskey.length() == 0) {
            return null;
        }
        String dlUrl = "https://lyrics.kugou.com/download?ver=1&client=pc&id=" + enc(id) + "&accesskey=" + enc(accesskey) + "&fmt=lrc&charset=utf8";
        JSONObject dl = new JSONObject(httpGet(dlUrl));
        String content = dl.optString("content", "");
        if (content == null || content.length() == 0) {
            return null;
        }
        byte[] bytes = Base64.decode(content, Base64.DEFAULT);
        String lyric = new String(bytes, "UTF-8");
        if (lyric.trim().length() == 0) {
            return null;
        }
        return lyric;
    }

    private static String decodeHtml(String s) {
        if (s == null) {
            return "";
        }
        String out = s.replace("&#10;", "\n").replace("&#13;", "").replace("&#39;", "'").replace("&apos;", "'").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
        Matcher m = Pattern.compile("&#(\\d+);").matcher(out);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            try {
                m.appendReplacement(sb, Matcher.quoteReplacement(new String(Character.toChars(Integer.parseInt(m.group(1))))));
            } catch (Throwable unused) {
                m.appendReplacement(sb, Matcher.quoteReplacement(m.group(0)));
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static String lyricsLrclib(String str, String str2) throws Exception {
        if (str == null) {
            str = "";
        }
        if (str2 == null) {
            str2 = "";
        }
        String url = "https://lrclib.net/api/search?track_name=" + enc(str) + "&artist_name=" + enc(str2);
        JSONArray jSONArray = new JSONArray(httpGet(url, null));
        for (int i = 0; i < jSONArray.length(); i++) {
            JSONObject optJSONObject = jSONArray.optJSONObject(i);
            if (optJSONObject != null) {
                String optString = optJSONObject.optString("syncedLyrics");
                if (optString == null || optString.trim().isEmpty()) {
                    optString = optJSONObject.optString("plainLyrics");
                }
                if (optString != null && optString.trim().length() > 0) {
                    return optString;
                }
            }
        }
        return null;
    }

    public static String downloadCoverToCache(File file, Result result) {
        if (result != null && result.coverUrl != null && !result.coverUrl.isEmpty()) {
            try {
                String str = result.coverUrl;
                if (str.contains("music.126.net")) {
                    StringBuilder sb = new StringBuilder();
                    sb.append(str);
                    sb.append(str.contains("?") ? "&" : "?");
                    sb.append("param=600y600");
                    str = sb.toString();
                }
                byte[] httpGetBytes = httpGetBytes(str, null);
                if (httpGetBytes != null && httpGetBytes.length >= 500) {
                    File file2 = new File(file, "cover_dl_" + System.currentTimeMillis() + ".img");
                    FileOutputStream fileOutputStream = new FileOutputStream(file2);
                    fileOutputStream.write(httpGetBytes);
                    fileOutputStream.close();
                    return file2.getAbsolutePath();
                }
            } catch (Throwable unused) {
            }
        }
        return null;
    }

    public static String resolutionLabel(String str) {
        Matcher matcher = null;
        if (str == null) {
            return "";
        }
        try {
            matcher = Pattern.compile("(\\d{2,4})x(\\d{2,4})bb").matcher(str);
        } catch (Throwable unused) {
        }
        if (matcher != null && matcher.find()) {
            return matcher.group(1) + "×" + matcher.group(2);
        }
        Matcher matcher2 = Pattern.compile("param=(\\d{2,4})y(\\d{2,4})").matcher(str);
        if (matcher2.find()) {
            return matcher2.group(1) + "×" + matcher2.group(2);
        }
        Matcher matcher3 = Pattern.compile("T002R(\\d{2,4})x(\\d{2,4})").matcher(str);
        if (matcher3.find()) {
            return matcher3.group(1) + "×" + matcher3.group(2);
        }
        return "";
    }

    private static String refererFor(String url) {
        if (url == null) {
            return null;
        }
        if (url.contains("music.163.com") || url.contains("music.126.net")) {
            return "https://music.163.com/";
        }
        if (url.contains("y.qq.com") || url.contains("gtimg.cn")) {
            return "https://y.qq.com/";
        }
        if (url.contains("kugou.com")) {
            return "https://www.kugou.com/";
        }
        if (url.contains("24bit.net")) {
            return "https://www.24bit.net/";
        }
        return null;
    }

    private static String enc(String str) {
        try {
            return URLEncoder.encode(str == null ? "" : str, "UTF-8");
        } catch (Exception unused) {
            return str;
        }
    }

    private static HttpURLConnection open(String str, String str2) throws IOException {
        return open(str, str2, 8000, 12000);
    }

    private static HttpURLConnection open(String str, String str2, int connectTimeout, int readTimeout) throws IOException {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str).openConnection();
        httpURLConnection.setConnectTimeout(Math.max(1000, connectTimeout));
        httpURLConnection.setReadTimeout(Math.max(1000, readTimeout));
        httpURLConnection.setInstanceFollowRedirects(true);
        httpURLConnection.setRequestProperty("User-Agent", UA);
        httpURLConnection.setRequestProperty("Accept", "application/json,text/plain,image/*,*/*");
        httpURLConnection.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
        String ref = (str2 != null && str2.length() > 0) ? str2 : refererFor(str);
        if (ref != null && ref.length() > 0) {
            httpURLConnection.setRequestProperty("Referer", ref);
        }
        if (str != null && str.contains("music.163.com")) {
            httpURLConnection.setRequestProperty("Cookie", "appver=1.5.0.75771; os=android");
        }
        return httpURLConnection;
    }

    private static byte[] httpGetBytes(String str, String str2) throws IOException {
        return httpGetBytes(str, str2, 8000, 12000);
    }

    private static byte[] httpGetBytes(String str, String str2, int connectTimeout, int readTimeout) throws IOException {
        HttpURLConnection open = open(str, str2, connectTimeout, readTimeout);
        try {
            int responseCode = open.getResponseCode();
            if (responseCode == 410) {
                LinkStore.invalidate();
            }
            InputStream errorStream = (responseCode < 200 || responseCode >= 400) ? open.getErrorStream() : open.getInputStream();
            if (errorStream != null) {
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                byte[] bArr = new byte[8192];
                while (true) {
                    int read = errorStream.read(bArr);
                    if (read <= 0) {
                        errorStream.close();
                        return byteArrayOutputStream.toByteArray();
                    }
                    byteArrayOutputStream.write(bArr, 0, read);
                }
            } else {
                open.disconnect();
                return null;
            }
        } finally {
            open.disconnect();
        }
    }

    private static String httpGet(String str) throws IOException {
        return httpGet(str, null);
    }

    private static String httpGet(String str, String str2) throws IOException {
        byte[] httpGetBytes = httpGetBytes(str, str2);
        if (httpGetBytes == null) {
            return "";
        }
        return new String(httpGetBytes, "UTF-8");
    }

    private static String httpGetSearch(String str, int connectTimeout, int readTimeout) throws IOException {
        byte[] httpGetBytes = httpGetBytes(str, null, connectTimeout, readTimeout);
        if (httpGetBytes == null) {
            return "";
        }
        return new String(httpGetBytes, "UTF-8");
    }
}
