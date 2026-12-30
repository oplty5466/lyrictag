package com.xjcheng.musictageditor.glass.data;

import android.content.Context;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Environment;
import android.webkit.CookieManager;
import com.xjcheng.musictageditor.glass.AppInfo;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 24bit 音乐服务：试听解析、音质下载接口提交与文件下载。
 * 所有业务 API 地址均通过 LinkStore 从服务器拉取，不在此处硬编码后台接口。
 */
public final class MusicWeb {
    public static final String WEB_BASE = "https://www.24bit.net";
    private static final String UA = "Mozilla/5.0 (Linux; Android 13) Chrome/120 Mobile Safari/537.36";

    private MusicWeb() {
    }

    public static class PreviewResult {
        public String url = "";
        public boolean verify = false;
        public boolean quota = false;
        public boolean networkError = false;
        public String pageUrl = "";
    }

    public static class DownloadResult {
        public String url = "";
        public String format = "flac";
        public String name = "";
        public String player = "";
        public String album = "";
        public String error = "";
        public boolean verify = false;
        public boolean quota = false;
        public boolean limit = false;
        public String pageUrl = "";
    }

    public static class FileResult {
        public String path = "";
        public String error = "";
    }

    public interface ProgressListener {
        void onProgress(int percent, long done, long total);
    }

    /* ===================== 登录状态 / Cookie ===================== */

    public static boolean is24LoggedIn() {
        try {
            String origin = LinkStore.webOrigin();
            if (origin == null || origin.length() == 0) return false;
            String cookie = CookieManager.getInstance().getCookie(origin);
            if (cookie == null) return false;
            boolean hasToken = false;
            boolean hasAccount = false;
            String[] parts = cookie.split(";");
            for (String part : parts) {
                String item = part.trim();
                if (item.startsWith("token=") && item.length() > 6) hasToken = true;
                else if (item.startsWith("account=") && item.length() > 8) hasAccount = true;
            }
            return hasToken && hasAccount;
        } catch (Throwable th) {
            return false;
        }
    }

    public static String get24Account() {
        try {
            String origin = LinkStore.webOrigin();
            if (origin == null || origin.length() == 0) return "";
            String cookie = CookieManager.getInstance().getCookie(origin);
            if (cookie == null) return "";
            for (String part : cookie.split(";")) {
                String item = part.trim();
                if (item.startsWith("account=")) {
                    String value = item.substring(8);
                    try {
                        return URLDecoder.decode(value, "UTF-8");
                    } catch (Throwable th) {
                        return value;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    public static String cookie24() {
        try {
            String origin = LinkStore.webOrigin();
            if (origin == null || origin.length() == 0) return null;
            String cookie = CookieManager.getInstance().getCookie(origin);
            if (cookie != null && cookie.length() > 0 && cookie.contains("token=")) return cookie;
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String cookieFor(String url) {
        if (url == null) return null;
        if (url.startsWith(CardStore.BASE) || LinkStore.isWebHost(url)) return cookie24();
        return null;
    }

    /* ===================== 音质 / 类型映射 ===================== */

    /** quality: 0 = 24bit 192kHz, 1 = 24bit 96kHz, 2 = 16bit 44kHz。 */
    public static String pageType(String source, int quality) {
        if ("qq".equals(source)) return quality == 2 ? "b" : null;
        if (quality == 0) return "a";
        if (quality == 1) return "c";
        return null;
    }

    public static String qualityLabel(int quality) {
        if (quality == 0) return "24bit 192kHz";
        if (quality == 1) return "24bit 96kHz";
        return "16bit 44kHz";
    }

    public static String pageUrl(String type, String id) {
        return WEB_BASE + "/music/" + type + "/" + id;
    }

    /* ===================== 试听 ===================== */

    public static PreviewResult resolvePreview(String source, DirectMusicSearch.Song item, int quality) {
        PreviewResult out = new PreviewResult();
        if (item == null) {
            out.networkError = true;
            return out;
        }
        String type = pageType("qq".equals(source) ? "qq" : "netease", quality);
        if (type == null) type = "a";
        String pageKey = type + "/" + item.id;
        out.pageUrl = pageUrl(type, item.id);
        String official = resolveOfficialPreview(item.name, item.player);
        if (official.length() > 0) {
            out.url = official;
            return out;
        }
        String html = fetchMusicHtml(pageKey);
        if (html == null) {
            out.networkError = true;
            return out;
        }
        JSONObject music = extractItemMusic(html);
        if (music == null) {
            out.quota = isQuotaPage(html);
            out.verify = !out.quota && isVerifyPage(html);
            return out;
        }
        out.url = music.optString("url", "");
        return out;
    }

    private static String resolveOfficialPreview(String name, String player) {
        try {
            String kw = ((name == null ? "" : name) + " " + (player == null ? "" : player)).trim();
            String searchUrl = "https://music.163.com/api/search/get/web?s=" + Uri.encode(kw) + "&type=1&limit=8&offset=0";
            String resp = httpGetRaw(searchUrl, 3500, 5000, "https://music.163.com/");
            if (resp == null || resp.length() == 0) return "";
            JSONObject result = new JSONObject(resp).optJSONObject("result");
            JSONArray songs = result == null ? null : result.optJSONArray("songs");
            if (songs == null || songs.length() == 0) return "";
            String targetName = normalizeName(name);
            String targetArtist = normalizeName(player);
            long bestId = 0;
            int bestScore = Integer.MIN_VALUE;
            for (int i = 0; i < songs.length(); i++) {
                JSONObject s = songs.optJSONObject(i);
                if (s == null) continue;
                long id = s.optLong("id", 0);
                if (id <= 0) continue;
                String n = normalizeName(s.optString("name", ""));
                int score = 0;
                if (targetName.length() > 0 && n.equals(targetName)) score += 4;
                else if (targetName.length() > 0 && (n.contains(targetName) || targetName.contains(n))) score += 2;
                else score -= 2;
                StringBuilder artists = new StringBuilder();
                JSONArray ar = s.optJSONArray("artists");
                if (ar != null) {
                    for (int j = 0; j < ar.length(); j++) {
                        JSONObject a = ar.optJSONObject(j);
                        if (a != null) artists.append(normalizeName(a.optString("name", "")));
                    }
                }
                String aNorm = artists.toString();
                if (targetArtist.length() > 0 && aNorm.length() > 0 && (aNorm.contains(targetArtist) || targetArtist.contains(aNorm))) score += 3;
                if (s.optInt("fee", 0) == 0) score += 1;
                if (score > bestScore) {
                    bestScore = score;
                    bestId = id;
                }
            }
            if (bestId <= 0) return "";
            return resolveAudioUrl("https://music.163.com/song/media/outer/url?id=" + bestId + ".mp3");
        } catch (Throwable unused) {
            return "";
        }
    }

    private static String normalizeName(String s) {
        if (s == null) return "";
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
            conn.setRequestProperty("User-Agent", UA);
            int code = conn.getResponseCode();
            String ct = conn.getContentType();
            String finalUrl = conn.getURL().toString();
            String ctLower = ct == null ? "" : ct.toLowerCase(Locale.ROOT);
            String urlLower = finalUrl == null ? "" : finalUrl.toLowerCase(Locale.ROOT);
            boolean audioType = ctLower.startsWith("audio") || ctLower.startsWith("video/mp4") || ctLower.startsWith("application/octet-stream");
            boolean audioExt = urlLower.contains(".mp3") || urlLower.contains(".flac") || urlLower.contains(".m4a") || urlLower.contains(".aac") || urlLower.contains(".ogg");
            if ((code == 200 || code == 206) && !ctLower.startsWith("text/html") && (audioType || audioExt)) return finalUrl;
            return "";
        } catch (Throwable unused) {
            return "";
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /* ===================== 下载 ===================== */

    public static DownloadResult prepareDownload(String source, String id, String name, String player, String album, int quality) {
        DownloadResult out = new DownloadResult();
        out.name = name == null ? "" : name;
        out.player = player == null ? "" : player;
        out.album = album == null ? "" : album;
        String type = pageType(source, quality);
        if (type == null) {
            out.error = "该音源不支持所选音质";
            return out;
        }
        String pageKey = type + "/" + id;
        out.pageUrl = pageUrl(type, id);
        String html = fetchMusicHtml(pageKey);
        if (html == null) {
            out.error = "无法访问音乐服务，请检查网络后重试";
            return out;
        }
        JSONObject music = extractItemMusic(html);
        if (music == null) {
            out.quota = isQuotaPage(html);
            out.verify = !out.quota && isVerifyPage(html);
            if (out.quota) out.error = "今日访问额度已用完，可明天再试；登录后可获取更多额度。";
            else if (out.verify) out.error = "音乐服务要求完成人机验证，可前往网页完成验证后再试";
            else out.error = "暂时无法获取下载链接，请稍后重试或改选其他音质";
            return out;
        }
        String mName = music.optString("name", out.name);
        String mPlayer = music.optString("player", out.player);
        String mAlbum = music.optString("album", out.album);
        String url = music.optString("url", "");
        String format = music.optString("format", "flac");
        out.name = mName;
        out.player = mPlayer;
        out.album = mAlbum;
        out.format = format;
        if (url.length() == 0) {
            out.error = "该音质暂无下载链接，请稍后重试或改选其他音质";
            return out;
        }
        try {
            JSONObject body = new JSONObject();
            body.put("type", type);
            body.put("name", mName);
            body.put("player", mPlayer);
            body.put("album", mAlbum);
            String downloadApi = LinkStore.t("music_download_api");
            String resp = downloadApi.length() == 0 ? null : httpPostJson(downloadApi, body.toString());
            if (resp == null) {
                out.error = "无法提交下载请求，请检查网络后重试";
                return out;
            }
            JSONObject rj = new JSONObject(resp);
            String result = rj.optString("result", "");
            if (!rj.optBoolean("status", false) || "limit".equals(result)) {
                out.limit = "limit".equals(result);
                out.error = out.limit ? "今日下载额度已用完，请明天再试；登录后可获取更多额度。" : "音乐服务暂时限制了本次下载，请稍后重试或前往网页完成验证。";
                return out;
            }
            out.url = url;
            return out;
        } catch (Throwable th) {
            out.error = "音乐服务返回异常，请稍后重试";
            return out;
        }
    }

    public static FileResult downloadFile(Context context, String url, String name, String player, String format, ProgressListener listener) {
        FileResult res = new FileResult();
        HttpURLConnection conn = null;
        InputStream in = null;
        OutputStream out = null;
        File tmp = null;
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "歌词标签下载");
            if (!dir.exists() && !dir.mkdirs()) {
                dir = new File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "歌词标签下载");
                if (!dir.exists()) dir.mkdirs();
            }
            if (!dir.canWrite()) {
                res.error = "存储空间不可写，无法保存文件";
                return res;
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
            conn.setRequestProperty("User-Agent", UA);
            String origin = LinkStore.webOrigin();
            if (origin.length() > 0) conn.setRequestProperty("Referer", origin);
            String fileCookie = cookieFor(url);
            if (fileCookie != null) {
                if (url.startsWith(CardStore.BASE)) conn.setRequestProperty("X-LT-Cookie", fileCookie);
                else conn.setRequestProperty("Cookie", fileCookie);
            }
            int code = conn.getResponseCode();
            if (code != 200) {
                res.error = "下载失败（HTTP " + code + "）";
                return res;
            }
            long total = conn.getContentLengthLong();
            in = conn.getInputStream();
            out = new BufferedOutputStream(new FileOutputStream(tmp), 131072);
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
                    if (listener != null) listener.onProgress(percent, done, total);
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
                while ((r = fis.read(b)) > 0) fos.write(b, 0, r);
                fis.close();
                fos.close();
                tmp.delete();
            }
            tmp = null;
            try {
                MediaScannerConnection.scanFile(context.getApplicationContext(), new String[]{target.getAbsolutePath()}, null, null);
            } catch (Throwable ignored) {
            }
            res.path = target.getAbsolutePath();
            if (listener != null) listener.onProgress(100, target.length(), target.length());
            return res;
        } catch (Throwable th) {
            res.error = "下载失败：" + (th.getMessage() == null ? "网络异常" : th.getMessage());
            return res;
        } finally {
            try { if (out != null) out.close(); } catch (Throwable ignored) {}
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            if (conn != null) conn.disconnect();
            if (tmp != null) tmp.delete();
        }
    }

    private static String stripExt(String name) {
        int i = name.lastIndexOf(46);
        return i > 0 ? name.substring(0, i) : name;
    }

    private static String sanitize(String s) {
        if (s == null) return "未知歌曲";
        String r = s.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        if (r.length() == 0) r = "未知歌曲";
        if (r.length() > 70) r = r.substring(0, 70);
        return r;
    }

    private static String sanitizeExt(String s) {
        if (s == null) return "flac";
        String r = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return r.length() == 0 ? "flac" : r;
    }

    /* ===================== 网页抓取与解析 ===================== */

    public static String fetchMusicHtml(String pageKey) {
        return httpGet(WEB_BASE + "/music/" + pageKey, 7000, 10000, WEB_BASE + "/");
    }

    public static String httpGet(String url, int connectTimeout, int readTimeout, String referer) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
            String cookie = cookieFor(url);
            if (cookie != null) {
                if (url.startsWith(CardStore.BASE)) conn.setRequestProperty("X-LT-Cookie", cookie);
                else conn.setRequestProperty("Cookie", cookie);
            }
            if (referer != null) conn.setRequestProperty("Referer", referer);
            int code = conn.getResponseCode();
            if (code == 410) LinkStore.invalidate();
            if (code != 200) return null;
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) baos.write(buf, 0, n);
            in.close();
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable unused) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String httpGetRaw(String url, int connectTimeout, int readTimeout, String referer) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
            if (referer != null) conn.setRequestProperty("Referer", referer);
            if (conn.getResponseCode() != 200) return null;
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) baos.write(buf, 0, n);
            in.close();
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable unused) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String httpPostJson(String url, String json) {
        HttpURLConnection conn = null;
        try {
            byte[] payload = json.getBytes(StandardCharsets.UTF_8);
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("User-Agent", UA);
            String cookie = cookieFor(url);
            if (cookie != null) {
                if (url.startsWith(CardStore.BASE)) conn.setRequestProperty("X-LT-Cookie", cookie);
                else conn.setRequestProperty("Cookie", cookie);
            }
            OutputStream out = conn.getOutputStream();
            out.write(payload);
            out.flush();
            out.close();
            int code = conn.getResponseCode();
            if (code == 410) LinkStore.invalidate();
            if (code != 200) return null;
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) baos.write(buf, 0, n);
            in.close();
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable unused) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static boolean isQuotaPage(String html) {
        return html != null && (html.contains("今日访问已达限额") || html.contains("访问已达限额"));
    }

    public static boolean isVerifyPage(String html) {
        if (html == null || isQuotaPage(html)) return false;
        String lower = html.toLowerCase(Locale.ROOT);
        boolean titleMark = html.contains("人机验证") || html.contains("安全验证") || html.contains("请完成验证");
        boolean challengeMark = lower.contains("just a moment") || lower.contains("cf-browser-verification") || lower.contains("cf-challenge") || lower.contains("geetest_holder") || lower.contains("captcha-container");
        return titleMark || challengeMark;
    }

    /** 从详情页的 Next.js 飞行数据中解析 itemMusic 对象。 */
    public static JSONObject extractItemMusic(String html) {
        try {
            int idx = html.indexOf("itemMusic");
            if (idx < 0) return null;
            int start = html.indexOf('{', idx);
            if (start < 0) return null;
            int depth = 0;
            int k = start;
            int len = html.length();
            while (k < len) {
                char c = html.charAt(k);
                if (c == '\\') {
                    k += 2;
                    continue;
                }
                if (c == '{') depth++;
                else if (c == '}') {
                    depth--;
                    if (depth == 0) break;
                }
                k++;
            }
            if (k >= len) return null;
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
                if (n == '"') { sb.append('"'); i += 2; continue; }
                if (n == '\\') { sb.append('\\'); i += 2; continue; }
                if (n == '/') { sb.append('/'); i += 2; continue; }
                if (n == 'u' && i + 5 < len) {
                    try {
                        sb.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
                        i += 6;
                        continue;
                    } catch (Throwable ignored) {
                    }
                }
                if (n == 'n') { sb.append('\n'); i += 2; continue; }
                if (n == 't') { sb.append('\t'); i += 2; continue; }
                if (n == 'r') { sb.append('\r'); i += 2; continue; }
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }
}
