package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import android.os.Environment
import com.xjcheng.musictageditor.glass.Prefs
import com.xjcheng.musictageditor.glass.data.LyricTools
import java.io.File

/** 歌词下载后处理、翻译合并与 LRC 文件保存。 */
object LyricProcessor {
    fun applyPrefs(context: Context, raw: String?): String {
        var text = raw ?: return ""
        if (Prefs.lyricsRemoveHeader(context)) text = LyricTools.removeHeaderTags(text)
        if (Prefs.lyricsRemoveEmpty(context)) text = LyricTools.removeEmptyLines(text)
        if (Prefs.lyricsRemoveTimestamp(context)) {
            text = LyricTools.removeTimestamps(text)
        } else if (Prefs.lyricsFormatTimestamp(context)) {
            text = LyricTools.formatTimestamps(text)
        }
        return text
    }

    /** 把翻译歌词按时间轴合并到原文每行后面。 */
    fun mergeTranslation(main: String, translation: String?): String {
        if (translation.isNullOrBlank()) return main
        val transMap = HashMap<String, String>()
        val timeRegex = Regex("^\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]\\s*(.*)$")
        for (line in translation.lines()) {
            val m = timeRegex.find(line.trim()) ?: continue
            val ts = normalizeTs(m.groupValues[1], m.groupValues[2], m.groupValues[3])
            val body = m.groupValues[4].trim()
            if (body.isNotEmpty()) transMap[ts] = body
        }
        if (transMap.isEmpty()) return main
        val out = StringBuilder()
        for (line in main.lines()) {
            val m = timeRegex.find(line.trim())
            if (m != null) {
                val ts = normalizeTs(m.groupValues[1], m.groupValues[2], m.groupValues[3])
                val tr = transMap[ts]
                if (!tr.isNullOrBlank()) {
                    val body = m.groupValues[4].trim()
                    if (out.isNotEmpty()) out.append('\n')
                    out.append(line.trimEnd()).append(if (body.isEmpty()) "" else "  ").append(tr)
                    continue
                }
            }
            if (out.isNotEmpty()) out.append('\n')
            out.append(line)
        }
        return out.toString()
    }

    private fun normalizeTs(min: String, sec: String, frac: String): String {
        val f = when (frac.length) {
            0 -> "00"
            1 -> frac + "0"
            else -> frac.substring(0, 2)
        }
        return "${min.toIntOrNull() ?: 0}:${sec.padStart(2, '0')}.$f"
    }

    fun lrcFileFor(context: Context, songPath: String, title: String, artist: String): File {
        val audio = File(songPath)
        val dir = when (Prefs.lrcSaveDir(context)) {
            "music_lyrics" -> File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Lyrics")
            "download_lyrics" -> File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Lyrics")
            else -> audio.parentFile
        }
        if (!dir.exists()) dir.mkdirs()
        val base = when (Prefs.lrcNameFormat(context)) {
            1 -> listOf(title.trim(), artist.trim()).filter { it.isNotEmpty() }.joinToString(" - ")
            2 -> title.trim().ifEmpty { audio.nameWithoutExtension }
            else -> audio.nameWithoutExtension
        }.ifBlank { audio.nameWithoutExtension }
        val safe = base.replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_").take(90)
        return File(dir, "$safe.lrc")
    }

    fun saveLrc(context: Context, songPath: String, title: String, artist: String, lyrics: String): File? {
        return try {
            val file = lrcFileFor(context, songPath, title, artist)
            val encoding = Prefs.lrcEncoding(context).ifBlank { "UTF-8" }
            LyricTools.writeText(file, lyrics, encoding)
            file
        } catch (_: Throwable) {
            null
        }
    }
}
