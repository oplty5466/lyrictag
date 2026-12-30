package com.xjcheng.musictageditor.glass.data;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.os.Environment;
import android.provider.MediaStore;
import com.xjcheng.musictageditor.glass.EditorActivity;
import com.xjcheng.musictageditor.glass.Prefs;
import java.io.File;
import java.text.Collator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class MusicScanner {
    private static final String[] BAD_PATH = {"/ringtones/", "/notifications/", "/alarms/", "/ui/", "/sounds/", "/audio/alarms/", "/audio/notifications/", "/audio/ringtones/", "/recordings/", "/recorder/"};
    private static final String[] LOCK_EXTS = {"ncm", "qmc", "qmc0", "qmc3", "qmcflac", "qmcogg", "qmcoga", "mflac", "mflac0", "mgg", "mgg1", "mggl", "kgm", "kgma", "kwm", "vpr", "xm", "xmq", "tm", "tm0", "tm2", "tm3", "tm6"};
    private static final String[] SKIP_DIRS = {"android", "dcim", "pictures", "movies", "cache", "tencent", "weixin", "wechat", "whatsapp", "telegram", "backups", "huawei"};
    private static final String[] AUDIO_EXTS = {"mp3", "flac", "m4a", "mp4", "m4b", "wav", "ape", "ogg", "oga", "opus", "aac", "wma"};
    private static final String[] FAST_DIR_HINTS = {"/download/", "/music/", "/documents/", "/歌词标签下载/"};

    public interface Progress {
        void onProgress(int found, String stage);
    }

    public static class Result {
        public final List<Song> songs = new ArrayList<>();
        public int filtered = 0;
    }

    private MusicScanner() {
    }

    public static Result scan(Context context, int minDurationSec) {
        return scan(context, minDurationSec, null);
    }

    public static Result scan(Context context, int minDurationSec, Progress progress) {
        return scanInternal(context, minDurationSec, progress, true);
    }

    /* 快速刷新：媒体库 + 常用下载/音乐目录，用于已有缓存时的秒级刷新 */
    public static Result scanQuick(Context context, int minDurationSec, Progress progress) {
        return scanInternal(context, minDurationSec, progress, false);
    }

    /* 第一阶段：只读系统媒体库，通常几百毫秒内返回，界面可立即展示歌曲列表 */
    public static Result scanMediaStore(Context context, int minDurationSec) {
        Result result = new Result();
        long minDurMs = minDurationSec > 0 ? minDurationSec * 1000L : 0L;
        HashSet<String> seen = new HashSet<>();
        try {
            queryMediaStore(context, result, seen, minDurMs, parseFilters(Prefs.filterPaths(context)), Prefs.ignoreMp4(context));
        } catch (Throwable ignored) {
        }
        sortSongs(result.songs);
        return result;
    }

    /* 第二阶段：只做文件系统补充扫描（加密音频与媒体库未收录的文件），不重复返回已有路径 */
    public static Result scanFilesystemOnly(Context context, int minDurationSec, Set<String> existingPaths) {
        Result result = new Result();
        long minDurMs = minDurationSec > 0 ? minDurationSec * 1000L : 0L;
        HashSet<String> seen = new HashSet<>();
        if (existingPaths != null) {
            seen.addAll(existingPaths);
        }
        try {
            scanFilesystem(context, result, seen, minDurMs, null, parseFilters(Prefs.filterPaths(context)), Prefs.ignoreMp4(context));
        } catch (Throwable ignored) {
        }
        sortSongs(result.songs);
        return result;
    }

    private static void sortSongs(final List<Song> songs) {
        try {
            final Collator collator = Collator.getInstance(Locale.CHINA);
            Collections.sort(songs, new Comparator<Song>() {
                @Override
                public int compare(Song a, Song b) {
                    String ta = a.title == null ? "" : a.title;
                    String tb = b.title == null ? "" : b.title;
                    int r = collator.compare(ta, tb);
                    if (r != 0) {
                        return r;
                    }
                    String aa = a.artist == null ? "" : a.artist;
                    String bb = b.artist == null ? "" : b.artist;
                    return collator.compare(aa, bb);
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static Result scanInternal(Context context, int minDurationSec, Progress progress, boolean deep) {
        Result result = new Result();
        long minDurMs = minDurationSec > 0 ? minDurationSec * 1000L : 0L;
        HashSet<String> seen = new HashSet<>();
        long start = System.currentTimeMillis();
        if (progress != null) {
            progress.onProgress(0, "正在读取媒体库");
        }
        List<String> filters = parseFilters(Prefs.filterPaths(context));
        boolean ignoreMp4 = Prefs.ignoreMp4(context);
        try {
            queryMediaStore(context, result, seen, minDurMs, filters, ignoreMp4);
        } catch (Throwable ignored) {
        }
        if (progress != null) {
            progress.onProgress(result.songs.size(), deep ? "正在查找加密音频" : "正在检查最近文件");
        }
        try {
            if (deep) {
                scanFilesystem(context, result, seen, minDurMs, progress, filters, ignoreMp4);
            } else {
                scanFastDirs(context, result, seen, minDurMs, filters, ignoreMp4);
            }
        } catch (Throwable ignored) {
        }
        try {
            final Collator collator = Collator.getInstance(Locale.CHINA);
            Collections.sort(result.songs, new Comparator<Song>() {
                @Override
                public int compare(Song a, Song b) {
                    String ta = a.title == null ? "" : a.title;
                    String tb = b.title == null ? "" : b.title;
                    int r = collator.compare(ta, tb);
                    if (r != 0) {
                        return r;
                    }
                    String aa = a.artist == null ? "" : a.artist;
                    String bb = b.artist == null ? "" : b.artist;
                    return collator.compare(aa, bb);
                }
            });
        } catch (Throwable ignored) {
        }
        if (progress != null) {
            progress.onProgress(result.songs.size(), "扫描完成");
        }
        return result;
    }

    private static void queryMediaStore(Context context, Result result, Set<String> seen, long minDurMs, List<String> filters, boolean ignoreMp4) {
        Cursor cursor = null;
        boolean hasFlags = false;
        ContentResolver resolver = context.getContentResolver();
        try {
            cursor = resolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    new String[]{"_id", "title", "artist", EditorActivity.EXTRA_ALBUM, "_data", "duration", "_size", "is_music", "is_alarm", "is_notification", "is_ringtone", "is_podcast", "is_audiobook"},
                    null, null, "title COLLATE NOCASE ASC");
            hasFlags = cursor != null;
        } catch (Throwable ignored) {
        }
        if (cursor == null) {
            try {
                cursor = resolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        new String[]{"_id", "title", "artist", EditorActivity.EXTRA_ALBUM, "_data", "duration", "_size", "is_music"},
                        null, null, "title COLLATE NOCASE ASC");
            } catch (Throwable ignored2) {
            }
        }
        if (cursor == null) {
            return;
        }
        try {
            while (cursor.moveToNext()) {
                String path = cursor.getString(4);
                if (path == null || path.length() == 0) {
                    continue;
                }
                String lowerPath = path.toLowerCase(Locale.ROOT);
                String lockType = FileFormats.lockType(path);
                // 不按 IS_MUSIC 过滤：部分机型下载目录中的音频会被标记为非音乐，导致媒体库阶段漏歌。
                boolean filtered = false;
                if (!filtered && hasFlags && lockType == null && (cursor.getInt(8) != 0 || cursor.getInt(9) != 0 || cursor.getInt(10) != 0 || cursor.getInt(11) != 0 || cursor.getInt(12) != 0)) {
                    filtered = true;
                }
                if (!filtered && lockType == null) {
                    for (String bad : BAD_PATH) {
                        if (lowerPath.contains(bad)) {
                            filtered = true;
                            break;
                        }
                    }
                }
                long duration = cursor.getLong(5);
                long size = cursor.getLong(6);
                if (!filtered && lockType == null && minDurMs > 0 && duration > 0 && duration < minDurMs) {
                    filtered = true;
                }
                if (!filtered && lockType == null && size > 0 && size < 204800) {
                    filtered = true;
                }
                if (!filtered && lockType == null && (isFilteredPath(lowerPath, filters) || (ignoreMp4 && isMp4Ext(lowerPath)))) {
                    filtered = true;
                }
                if (filtered) {
                    result.filtered++;
                } else {
                    Song song = new Song();
                    song.id = cursor.getLong(0);
                    song.title = clean(cursor.getString(1));
                    song.artist = clean(cursor.getString(2));
                    song.album = clean(cursor.getString(3));
                    song.path = path;
                    song.duration = duration;
                    song.size = size;
                    fillFormat(song, lockType);
                    seen.add(path);
                    result.songs.add(song);
                }
            }
        } catch (Throwable ignored3) {
        } finally {
            try {
                cursor.close();
            } catch (Throwable ignored4) {
            }
        }
    }

    private static void fillFormat(Song song, String lockedType) {
        song.format = FileFormats.formatLabel(song.path);
        song.locked = lockedType != null;
        song.lockType = lockedType == null ? "" : lockedType;
        File file = new File(song.path);
        boolean canWrite = file.canWrite() && (file.getParentFile() == null || file.getParentFile().canWrite());
        song.readonly = !canWrite;
        song.writable = FileFormats.canWrite(song.path) && canWrite;
    }

    private static boolean isExt(String[] list, String ext) {
        for (String item : list) {
            if (item.equals(ext)) {
                return true;
            }
        }
        return false;
    }

    /* 轻量文件系统扫描：只查找加密音频与最近下载目录中媒体库尚未收录的音频，避免逐个读取标签导致扫描缓慢 */
    private static void scanFilesystem(Context context, Result result, Set<String> seen, long minDurMs, Progress progress, List<String> filters, boolean ignoreMp4) {
        File root = Environment.getExternalStorageDirectory();
        if (root == null || !root.isDirectory()) {
            return;
        }
        long recentThreshold = System.currentTimeMillis() - 3L * 24L * 3600L * 1000L;
        ArrayDeque<File> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depthQueue = new ArrayDeque<>();
        queue.add(root);
        depthQueue.add(0);
        int visited = 0;
        int built = 0;
        int lastReport = 0;
        while (!queue.isEmpty() && visited < 2500) {
            File dir = queue.poll();
            int depth = depthQueue.poll().intValue();
            visited++;
            if (progress != null && visited - lastReport >= 60) {
                lastReport = visited;
                progress.onProgress(result.songs.size(), "正在扫描存储目录");
            }
            File[] children = dir.listFiles();
            if (children == null) {
                continue;
            }
            for (File child : children) {
                String name = child.getName();
                if (child.isDirectory()) {
                    if (depth < 6 && !name.startsWith(".")) {
                        String lowerDir = name.toLowerCase(Locale.ROOT);
                        if (!isExt(SKIP_DIRS, lowerDir)) {
                            queue.add(child);
                            depthQueue.add(depth + 1);
                        }
                    }
                    continue;
                }
                if (!child.isFile()) {
                    continue;
                }
                String lowerName = name.toLowerCase(Locale.ROOT);
                int dot = lowerName.lastIndexOf(46);
                if (dot <= 0) {
                    continue;
                }
                String ext = lowerName.substring(dot + 1);
                String absolutePath = child.getAbsolutePath();
                if (isExt(LOCK_EXTS, ext)) {
                    if (!seen.contains(absolutePath)) {
                        String lockType = FileFormats.lockType(absolutePath);
                        if (lockType != null) {
                            Song song = new Song();
                            song.path = absolutePath;
                            song.size = child.length();
                            song.title = name.substring(0, dot);
                            song.artist = "";
                            song.album = "";
                            fillFormat(song, lockType);
                            seen.add(absolutePath);
                            result.songs.add(song);
                        }
                    }
                    continue;
                }
                if (!isExt(AUDIO_EXTS, ext) || seen.contains(absolutePath) || built >= 80) {
                    continue;
                }
                String lowerPath = absolutePath.toLowerCase(Locale.ROOT);
                if (isFilteredPath(lowerPath, filters) || (ignoreMp4 && isMp4Ext(lowerPath))) {
                    continue;
                }
                boolean bad = false;
                for (String badSeg : BAD_PATH) {
                    if (lowerPath.contains(badSeg)) {
                        bad = true;
                        break;
                    }
                }
                if (bad || child.length() < 102400L || !child.canRead()) {
                    continue;
                }
                boolean fastDir = false;
                for (String hint : FAST_DIR_HINTS) {
                    if (lowerPath.contains(hint)) {
                        fastDir = true;
                        break;
                    }
                }
                if (!fastDir && child.lastModified() < recentThreshold) {
                    continue;
                }
                Song song2 = buildSongFromFile(context, absolutePath);
                built++;
                if (song2 == null) {
                    continue;
                }
                if (minDurMs > 0 && song2.duration > 0 && song2.duration < minDurMs) {
                    result.filtered++;
                    seen.add(absolutePath);
                    continue;
                }
                seen.add(absolutePath);
                result.songs.add(song2);
            }
        }
    }

    /* 快速目录检查：只查看根目录下的下载、音乐与歌词标签下载目录，最多 3 层，避免整盘遍历 */
    private static void scanFastDirs(Context context, Result result, Set<String> seen, long minDurMs, List<String> filters, boolean ignoreMp4) {
        try {
            File root = Environment.getExternalStorageDirectory();
            if (root == null || !root.isDirectory()) {
                return;
            }
            String[] roots = {"Download", "Music", "歌词标签下载", "netease", "kgmusic", "qqmusic", "KuwoMusic", "Documents"};
            ArrayDeque<File> queue = new ArrayDeque<>();
            ArrayDeque<Integer> depthQueue = new ArrayDeque<>();
            for (String name : roots) {
                File d = new File(root, name);
                if (d.isDirectory()) {
                    queue.add(d);
                    depthQueue.add(0);
                }
            }
            int visited = 0;
            int built = 0;
            while (!queue.isEmpty() && visited < 160 && built < 40) {
                File dir = queue.poll();
                int depth = depthQueue.poll().intValue();
                visited++;
                File[] children = dir.listFiles();
                if (children == null) {
                    continue;
                }
                for (File child : children) {
                    String name = child.getName();
                    if (child.isDirectory()) {
                        if (depth < 3 && !name.startsWith(".")) {
                            String lowerDir = name.toLowerCase(Locale.ROOT);
                            if (!isExt(SKIP_DIRS, lowerDir)) {
                                queue.add(child);
                                depthQueue.add(depth + 1);
                            }
                        }
                        continue;
                    }
                    if (!child.isFile()) {
                        continue;
                    }
                    String lowerName = name.toLowerCase(Locale.ROOT);
                    int dot = lowerName.lastIndexOf(46);
                    if (dot <= 0) {
                        continue;
                    }
                    String ext = lowerName.substring(dot + 1);
                    String absolutePath = child.getAbsolutePath();
                    if (isExt(LOCK_EXTS, ext)) {
                        if (!seen.contains(absolutePath)) {
                            String lockType = FileFormats.lockType(absolutePath);
                            if (lockType != null) {
                                Song song = new Song();
                                song.path = absolutePath;
                                song.size = child.length();
                                song.title = name.substring(0, dot);
                                song.artist = "";
                                song.album = "";
                                fillFormat(song, lockType);
                                seen.add(absolutePath);
                                result.songs.add(song);
                            }
                        }
                        continue;
                    }
                    if (!isExt(AUDIO_EXTS, ext) || seen.contains(absolutePath) || built >= 40) {
                        continue;
                    }
                    String lowerPath = absolutePath.toLowerCase(Locale.ROOT);
                    if (isFilteredPath(lowerPath, filters) || (ignoreMp4 && isMp4Ext(lowerPath))) {
                        continue;
                    }
                    boolean bad = false;
                    for (String badSeg : BAD_PATH) {
                        if (lowerPath.contains(badSeg)) {
                            bad = true;
                            break;
                        }
                    }
                    if (bad || child.length() < 102400L || !child.canRead()) {
                        continue;
                    }
                    Song song2 = buildSongFromFile(context, absolutePath);
                    built++;
                    if (song2 == null) {
                        continue;
                    }
                    if (minDurMs > 0 && song2.duration > 0 && song2.duration < minDurMs) {
                        result.filtered++;
                        seen.add(absolutePath);
                        continue;
                    }
                    seen.add(absolutePath);
                    result.songs.add(song2);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /* 直接根据文件读取标签与时长，用于媒体库缺失时的兜底 */
    public static Song buildSongFromFile(Context context, String path) {
        try {
            File file = new File(path);
            if (!file.isFile() || !file.canRead()) {
                return null;
            }
            Song song = new Song();
            song.path = path;
            song.size = file.length();
            try {
                Id3.Tag tag = TagIO.read(path);
                song.title = clean(tag.title);
                song.artist = clean(tag.artist);
                song.album = clean(tag.album);
            } catch (Throwable ignored) {
            }
            if (song.title.isEmpty()) {
                String name = file.getName();
                int dot = name.lastIndexOf(46);
                song.title = dot > 0 ? name.substring(0, dot) : name;
            }
            long duration = 0;
            try {
                MediaMetadataRetriever mmr = new MediaMetadataRetriever();
                mmr.setDataSource(path);
                String d = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                if (d != null) {
                    duration = Long.parseLong(d);
                }
                mmr.release();
            } catch (Throwable ignored) {
            }
            song.duration = duration;
            fillFormat(song, FileFormats.lockType(path));
            return song;
        } catch (Throwable unused) {
            return null;
        }
    }

    private static List<String> parseFilters(String raw) {
        ArrayList<String> out = new ArrayList<>();
        if (raw == null) return out;
        for (String line : raw.split("[\\n;,]+")) {
            String v = line.trim().toLowerCase(Locale.ROOT).replace('\\', '/');
            if (v.length() > 0) out.add(v);
        }
        return out;
    }

    private static boolean isFilteredPath(String lowerPath, List<String> filters) {
        if (filters == null || filters.isEmpty()) return false;
        for (String f : filters) {
            if (f != null && f.length() > 0 && lowerPath.contains(f)) return true;
        }
        return false;
    }

    private static boolean isMp4Ext(String lowerPath) {
        return lowerPath.endsWith(".mp4") || lowerPath.endsWith(".m4v") || lowerPath.endsWith(".mov") || lowerPath.endsWith(".3gp");
    }

    private static String clean(String str) {
        return (str == null || "<unknown>".equals(str)) ? "" : str;
    }
}
