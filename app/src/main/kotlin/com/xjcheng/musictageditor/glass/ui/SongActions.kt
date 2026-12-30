package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.xjcheng.musictageditor.glass.Prefs
import com.xjcheng.musictageditor.glass.data.Id3
import com.xjcheng.musictageditor.glass.data.Song
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 轻量本地音频播放器：用于首页/编辑页菜单里的“播放音乐”，同一时间只播放一首。 */
object LocalAudioPlayer {
    private var player: MediaPlayer? = null
    var playingPath by mutableStateOf<String?>(null)
        private set

    fun toggle(context: Context, path: String): Boolean {
        try {
            if (playingPath == path) {
                stop()
                return false
            }
            stop()
            val mp = MediaPlayer()
            mp.setDataSource(path)
            mp.setOnCompletionListener { stop() }
            mp.setOnErrorListener { _, _, _ -> stop(); true }
            mp.prepare()
            mp.start()
            player = mp
            playingPath = path
            return true
        } catch (t: Throwable) {
            stop()
            return false
        }
    }

    fun stop() {
        try {
            player?.stop()
        } catch (_: Throwable) {
        }
        try {
            player?.release()
        } catch (_: Throwable) {
        }
        player = null
        playingPath = null
    }

    fun isPlaying(path: String): Boolean = playingPath == path
}

object SongActions {
    fun rename(song: Song, input: String): Pair<String?, String?> {
        val raw = input.trim()
        if (raw.isEmpty()) return null to "文件名不能为空"
        val src = File(song.path)
        if (!src.isFile) return null to "原文件不存在"
        var name = raw.replace("/", "_").replace("\\", "_")
        if (!name.contains('.')) {
            val ext = src.name.substringAfterLast('.', "")
            if (ext.isNotEmpty()) name = "$name.$ext"
        }
        val dst = File(src.parentFile, name)
        if (dst.absolutePath == src.absolutePath) return song.path to null
        if (dst.exists()) return null to "同名文件已存在"
        return if (src.renameTo(dst)) dst.absolutePath to null else null to "重命名失败"
    }

    fun share(context: Context, song: Song): String? {
        return try {
            val file = File(song.path)
            if (!file.isFile) return "文件不存在"
            val uri: Uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase(Locale.ROOT)) ?: "audio/*"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, song.title.ifBlank { file.name })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "分享音乐").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            null
        } catch (t: Throwable) {
            "无法分享：${t.message ?: "系统不支持"}"
        }
    }

    fun properties(context: Context, song: Song, mediaStore: Boolean): String {
        val sb = StringBuilder()
        val file = File(song.path)
        sb.appendLine("文件名称：${file.name}")
        sb.appendLine("文件路径：${file.absolutePath}")
        sb.appendLine("文件大小：${formatBytes(file.length())}")
        sb.appendLine("修改时间：${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(file.lastModified()))}")
        sb.appendLine("格式：${file.extension.uppercase(Locale.ROOT)}")
        try {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(song.path)
            val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val bitrate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
            val sr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
            val mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            sb.appendLine("时长：${formatDuration(dur)}")
            if (!bitrate.isNullOrBlank()) sb.appendLine("码率：${bitrate.toLongOrNull()?.div(1000) ?: bitrate} kbps")
            if (!sr.isNullOrBlank()) sb.appendLine("采样率：$sr Hz")
            if (!mime.isNullOrBlank()) sb.appendLine("MIME：$mime")
            mmr.release()
        } catch (_: Throwable) {
        }
        sb.appendLine("标题：${song.title}")
        sb.appendLine("艺术家：${song.artist}")
        sb.appendLine("专辑：${song.album}")
        if (mediaStore) {
            sb.appendLine("—— 媒体库属性 ——")
            try {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.ALBUM_ID,
                        MediaStore.Audio.Media.DATE_ADDED,
                        MediaStore.Audio.Media.IS_MUSIC,
                    ),
                    "${MediaStore.Audio.Media.DATA} = ?",
                    arrayOf(song.path),
                    null,
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val id = c.getLong(0)
                        val albumId = c.getLong(1)
                        val added = c.getLong(2) * 1000L
                        val isMusic = c.getInt(3)
                        sb.appendLine("媒体库 ID：$id")
                        sb.appendLine("专辑 ID：$albumId")
                        sb.appendLine("加入媒体库：${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(added))}")
                        sb.appendLine("标记为音乐：${if (isMusic == 1) "是" else "否"}")
                    } else {
                        sb.appendLine("媒体库中未找到该歌曲（可能尚未扫描）")
                    }
                } ?: sb.appendLine("无法访问媒体库")
            } catch (t: Throwable) {
                sb.appendLine("读取媒体库失败：${t.message ?: "未知错误"}")
            }
        }
        return sb.toString().trim()
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.ROOT, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.ROOT, "%.2f MB", mb)
    }

    /** 按设置中的内置图片大小 / 格式限制处理封面字节。 */
    fun limitCover(context: Context, bytes: ByteArray): ByteArray {
        val maxKb = Prefs.coverMaxKb(context)
        val formatLimit = Prefs.coverFormatLimit(context)
        if (maxKb <= 0 && formatLimit == 0) return bytes
        val bitmap = try {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Throwable) {
            null
        } ?: return bytes
        fun compress(quality: Int): ByteArray {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            return out.toByteArray()
        }
        var result = bytes
        if (formatLimit == 1) {
            // 仅 JPG：无论大小都转为 JPEG
            result = compress(92)
        }
        if (maxKb > 0 && result.size > maxKb * 1024) {
            var q = 90
            while (q >= 40) {
                result = compress(q)
                if (result.size <= maxKb * 1024) break
                q -= 10
            }
        }
        return result
    }

    /** 修复常见的标签乱码（UTF-8 被误读为 Latin-1 / GBK 的情况）。 */
    fun fixTagEncoding(tag: Id3.Tag): Id3.Tag {
        tag.title = fixString(tag.title)
        tag.artist = fixString(tag.artist)
        tag.album = fixString(tag.album)
        tag.albumArtist = fixString(tag.albumArtist)
        tag.genre = fixString(tag.genre)
        tag.comment = fixString(tag.comment)
        return tag
    }

    private fun fixString(s: String?): String {
        if (s.isNullOrBlank()) return s ?: ""
        if (looksNormal(s)) return s
        val candidates = listOf(
            runCatching { String(s.toByteArray(Charsets.ISO_8859_1), Charsets.UTF_8) }.getOrNull(),
            runCatching { String(s.toByteArray(charset("GBK")), Charsets.UTF_8) }.getOrNull(),
            runCatching { String(s.toByteArray(Charsets.ISO_8859_1), charset("GBK")) }.getOrNull(),
        )
        var best: String = s
        var bestScore = scoreString(s)
        for (c in candidates) {
            if (c.isNullOrBlank() || c == s) continue
            val sc = scoreString(c)
            if (sc > bestScore) {
                best = c
                bestScore = sc
            }
        }
        return best
    }

    private fun looksNormal(s: String): Boolean {
        var cjk = 0
        var bad = 0
        for (ch in s) {
            if (ch.code in 0x4E00..0x9FFF) cjk++
            if (ch == '\uFFFD' || ch.code in 0x80..0xFF) bad++
        }
        return cjk > 0 && bad <= 1
    }

    private fun scoreString(s: String): Int {
        var score = 0
        for (ch in s) {
            when {
                ch.code in 0x4E00..0x9FFF -> score += 3
                ch.isLetterOrDigit() || ch.isWhitespace() -> score += 1
                ch == '\uFFFD' -> score -= 8
                ch.code in 0x80..0x9F -> score -= 6
                ch.code in 0xA0..0xFF -> score -= 3
                else -> score += 0
            }
        }
        return score
    }
}
