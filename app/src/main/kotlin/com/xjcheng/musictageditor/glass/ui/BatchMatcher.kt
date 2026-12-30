package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import android.os.Environment
import com.xjcheng.musictageditor.glass.Prefs
import com.xjcheng.musictageditor.glass.data.Id3
import com.xjcheng.musictageditor.glass.data.MusicApi
import com.xjcheng.musictageditor.glass.data.Song
import com.xjcheng.musictageditor.glass.data.TagHistory
import com.xjcheng.musictageditor.glass.data.TagIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class BatchProgress(
    val total: Int,
    val done: Int,
    val success: Int,
    val failed: Int,
    val current: String = "",
)

data class BatchResult(val success: Int, val failed: Int, val skipped: Int)

/** 批量自动匹配歌曲基础信息、专辑封面与歌词，并写回标签。 */
object BatchMatcher {
    suspend fun run(
        context: Context,
        songs: List<Song>,
        onProgress: (BatchProgress) -> Unit,
    ): BatchResult = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        var success = 0
        var failed = 0
        var skipped = 0
        val limit = Prefs.searchLimit(app).coerceIn(5, 40)
        songs.forEachIndexed { index, song ->
            val display = song.title.ifBlank { File(song.path).name }
            withContext(Dispatchers.Main) {
                onProgress(BatchProgress(songs.size, index, success, failed, display))
            }
            try {
                val title = song.title.trim().ifEmpty { File(song.path).nameWithoutExtension }
                val artist = song.artist.trim()
                val query = (title + " " + artist).trim()
                var list = MusicApi.searchAll(app, query, 0, limit)
                if (list.isEmpty()) list = MusicApi.searchAll(app, title, 0, limit)
                val best = chooseBest(list, title, artist)
                if (best == null) {
                    skipped++
                } else {
                    val tag = try {
                        TagIO.read(song.path)
                    } catch (_: Throwable) {
                        Id3.Tag()
                    }
                    if (Prefs.tagSourceCombo(app)) {
                        if (tag.title.isBlank() && best.title.isNotBlank()) tag.title = best.title
                        if (tag.artist.isBlank() && best.artist.isNotBlank()) tag.artist = best.artist
                        if (tag.album.isBlank() && best.album.isNotBlank()) tag.album = best.album
                        if (tag.year.isBlank() && best.year.isNotBlank()) tag.year = best.year
                    }
                    // 封面
                    if (Prefs.tagSourceCover(app)) try {
                        var coverResult = best
                        if (coverResult.coverUrl.isNullOrBlank()) {
                            val covers = MusicApi.searchAllForCover(app, query, 0, 5)
                            coverResult = covers.firstOrNull { it.coverUrl.isNotBlank() } ?: coverResult
                        }
                        if (coverResult.coverUrl.isNotBlank()) {
                            val path = MusicApi.downloadCoverToCache(app.cacheDir, coverResult)
                            if (!path.isNullOrBlank()) {
                                val file = File(path)
                                if (file.isFile) {
                                    val bytes = SongActions.limitCover(app, file.readBytes())
                                    if (bytes.isNotEmpty() && (Prefs.forceReplaceCover(app) || tag.cover == null || tag.cover.isEmpty())) {
                                        tag.cover = bytes
                                    }
                                }
                            }
                        }
                    } catch (_: Throwable) {
                    }
                    // 歌词
                    if (Prefs.tagSourceLyrics(app)) try {
                        var lyr = MusicApi.fetchLyrics(best)
                        if (!lyr.isNullOrBlank()) {
                            lyr = LyricProcessor.applyPrefs(app, lyr)
                            if (lyr.isNotBlank()) tag.lyrics = lyr
                        }
                    } catch (_: Throwable) {
                    }
                    // 设置中的 163 key 标记
                    if (Prefs.write163Key(app) && tag.comment.isNotBlank() && !tag.comment.startsWith("163 key")) {
                        tag.comment = "163 key(Don't modify):" + tag.comment
                    }
                    TagIO.write(song.path, tag, Prefs.id3Version(app))
                    TagHistory.add(app, song.path, "批量自动匹配标签")
                    try {
                        if (File(song.path).canonicalPath.startsWith(Environment.getExternalStorageDirectory().canonicalPath)) {
                            android.media.MediaScannerConnection.scanFile(app, arrayOf(song.path), null, null)
                        }
                    } catch (_: Throwable) {
                    }
                    LocalCoverStore.invalidate(app, song.path)
                    success++
                }
            } catch (_: Throwable) {
                failed++
            }
        }
        withContext(Dispatchers.Main) {
            onProgress(BatchProgress(songs.size, songs.size, success, failed, ""))
        }
        BatchResult(success, failed, skipped)
    }

    private fun norm(s: String): String = s.lowercase().replace(Regex("[\\s()（）\\[\\]【】·'\"\\-_/]+"), "")

    private fun chooseBest(list: List<MusicApi.Result>, title: String, artist: String): MusicApi.Result? {
        val nt = norm(title)
        val na = norm(artist)
        var best: MusicApi.Result? = null
        var bestScore = Int.MIN_VALUE
        for (r in list) {
            if (r.title.isBlank()) continue
            val rt = norm(r.title)
            val ra = norm(r.artist)
            var score = MusicApi.relevance(r, "$title $artist")
            if (nt.isNotEmpty() && (rt.contains(nt) || nt.contains(rt))) score += 35
            if (na.isNotEmpty() && ra.isNotEmpty() && (ra.contains(na) || na.contains(ra))) score += 25
            if (score < 28) continue
            if (r.coverUrl.isNotBlank()) score += 4
            if (score > bestScore) {
                bestScore = score
                best = r
            }
        }
        return best
    }
}
