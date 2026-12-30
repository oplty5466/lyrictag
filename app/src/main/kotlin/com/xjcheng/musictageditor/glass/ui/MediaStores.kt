package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.xjcheng.musictageditor.glass.data.CoverReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

private fun memoryCacheKb(): Int {
    val max = Runtime.getRuntime().maxMemory() / 1024L
    return (max / 16L).toInt().coerceIn(4 * 1024, 24 * 1024)
}

private fun decodeDownsampled(bytes: ByteArray, maxPx: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    } catch (t: Throwable) {
        null
    }
}

private fun decodeDownsampled(file: File, maxPx: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    } catch (t: Throwable) {
        null
    }
}

private fun saveBitmapJpeg(bitmap: Bitmap, target: File, quality: Int = 86) {
    try {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, target.name + ".tmp")
        FileOutputStream(tmp).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out) }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            FileOutputStream(target).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out) }
            tmp.delete()
        }
    } catch (t: Throwable) {
        try {
            target.delete()
        } catch (ignored: Throwable) {
        }
    }
}

private fun sha1Name(text: String): String {
    return try {
        val digest = MessageDigest.getInstance("SHA-1").digest(text.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder()
        for (b in digest) sb.append(String.format("%02x", b))
        sb.toString()
    } catch (t: Throwable) {
        Integer.toHexString(text.hashCode())
    }
}

private fun trimDirectory(dir: File?, maxFiles: Int) {
    if (dir == null) return
    try {
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        if (files.size <= maxFiles) return
        files.sortedBy { it.lastModified() }
            .take(files.size - maxFiles)
            .forEach { it.delete() }
    } catch (t: Throwable) {
    }
}

/**
 * 本地音频封面：优先读取内嵌封面，其次读取同目录 cover/folder 图片。
 * 解码为小尺寸缩略图并写入内存 + 应用缓存目录，避免列表滚动和重启后重复解析大文件。
 */
object LocalCoverStore {
    /** 每次清除/失效后自增，驱动列表里的封面重新加载，避免继续显示旧缓存。 */
    var revision by mutableIntStateOf(0)
        private set
    private val memory = LruCache<String, ImageBitmap>(memoryCacheKb())
    @OptIn(ExperimentalCoroutinesApi::class)
    private val dispatcher = Dispatchers.IO.limitedParallelism(3)

    private fun memoryKey(path: String, maxPx: Int) = "$path@$maxPx"

    fun peek(path: String, maxPx: Int = 192): ImageBitmap? = memory.get(memoryKey(path, maxPx))

    suspend fun load(context: Context, path: String, maxPx: Int = 192): ImageBitmap? {
        if (path.isBlank()) return null
        val key = memoryKey(path, maxPx)
        memory.get(key)?.let { return it }
        val appContext = context.applicationContext
        return withContext(dispatcher) {
            memory.get(key)?.let { return@withContext it }
            try {
                val dir = File(appContext.cacheDir, "local_covers")
                val disk = File(dir, sha1Name(path) + "_$maxPx.jpg")
                val audioModified = File(path).lastModified()
                var bitmap = if (disk.isFile && (audioModified <= 0L || disk.lastModified() >= audioModified)) {
                    decodeDownsampled(disk, maxPx)
                } else {
                    null
                }
                if (bitmap == null) {
                    val bytes = CoverReader.findCoverBytes(appContext, path)
                    if (bytes == null || bytes.isEmpty()) {
                        if (disk.exists()) disk.delete()
                        return@withContext null
                    }
                    bitmap = decodeDownsampled(bytes, maxPx)
                    if (bitmap == null) {
                        return@withContext null
                    }
                    saveBitmapJpeg(bitmap, disk)
                    if (disk.isFile) disk.setLastModified(System.currentTimeMillis())
                    trimDirectory(dir, 120)
                }
                val image = bitmap.asImageBitmap()
                memory.put(key, image)
                image
            } catch (t: Throwable) {
                null
            }
        }
    }

    fun invalidate(context: Context, path: String) {
        for (px in intArrayOf(120, 160, 192, 256, 320, 720)) {
            memory.remove(memoryKey(path, px))
        }
        try {
            val dir = File(context.applicationContext.cacheDir, "local_covers")
            val name = sha1Name(path)
            dir.listFiles()?.forEach { f ->
                if (f.name.startsWith(name + "_")) f.delete()
            }
        } catch (t: Throwable) {
        }
        revision++
    }

    fun clearAll(context: Context) {
        try {
            memory.evictAll()
        } catch (t: Throwable) {
        }
        try {
            File(context.applicationContext.cacheDir, "local_covers").deleteRecursively()
        } catch (t: Throwable) {
        }
        revision++
    }
}

/**
 * 网络封面：统一处理 UA/Referer 重试、内存缓存、磁盘缓存与下采样解码。
 * 24bit 搜索结果的 segmentfault 图片带 24bit Referer 会 403，因此先用无 Referer 的浏览器 UA，
 * 失败后再按域名携带对应 Referer 重试。
 */
object RemoteImageStore {
    var revision by mutableIntStateOf(0)
        private set
    private val memory = LruCache<String, ImageBitmap>(memoryCacheKb())
    private val failed = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    @OptIn(ExperimentalCoroutinesApi::class)
    private val dispatcher = Dispatchers.IO.limitedParallelism(6)

    private const val UA_BROWSER = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
    private const val UA_ANDROID = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    fun normalize(raw: String?): String? {
        var u = raw?.trim().orEmpty()
        if (u.isEmpty()) return null
        if (u.startsWith("//")) u = "https:$u"
        if (u.startsWith("http://")) u = "https://" + u.substring(7)
        return u
    }

    private fun cacheKey(url: String, maxPx: Int) = "$url@$maxPx"

    fun peek(url: String?, maxPx: Int = 300): ImageBitmap? {
        val normalized = normalize(url) ?: return null
        return memory.get(cacheKey(normalized, maxPx))
    }

    private fun refererFor(url: String): String? {
        val host = try {
            URL(url).host.lowercase()
        } catch (t: Throwable) {
            return null
        }
        return when {
            host.endsWith("24bit.net") -> "https://www.24bit.net/"
            host.contains("126.net") || host.contains("163.com") -> "https://music.163.com/"
            host.contains("gtimg.cn") || host.contains("qq.com") -> "https://y.qq.com/"
            else -> null
        }
    }

    private fun fetchBytes(url: String): ByteArray? {
        val attempts = listOf(
            UA_BROWSER to null,
            UA_ANDROID to refererFor(url),
        )
        for ((ua, referer) in attempts) {
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 8000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", ua)
                conn.setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
                if (referer != null) conn.setRequestProperty("Referer", referer)
                if (conn.responseCode != 200) {
                    conn.disconnect()
                    continue
                }
                val len = conn.contentLength
                if (len > 15 * 1024 * 1024) {
                    conn.disconnect()
                    return null
                }
                conn.inputStream.use { input ->
                    val out = ByteArrayOutputStream(if (len > 0) len else 16 * 1024)
                    val buf = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > 15 * 1024 * 1024) return null
                        out.write(buf, 0, n)
                    }
                    val bytes = out.toByteArray()
                    if (bytes.isNotEmpty()) return bytes
                }
            } catch (t: Throwable) {
                // 尝试下一组请求头
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }

    fun clearAll(context: Context) {
        try {
            memory.evictAll()
        } catch (t: Throwable) {
        }
        failed.clear()
        try {
            File(context.applicationContext.cacheDir, "remote_covers").deleteRecursively()
        } catch (t: Throwable) {
        }
        revision++
    }

    fun retryFailed() {
        failed.clear()
        revision++
    }

    suspend fun load(context: Context, rawUrl: String?, maxPx: Int = 300): ImageBitmap? {
        val url = normalize(rawUrl) ?: return null
        val key = cacheKey(url, maxPx)
        memory.get(key)?.let { return it }
        val appContext = context.applicationContext
        return withContext(dispatcher) {
            memory.get(key)?.let { return@withContext it }
            try {
                val dir = File(appContext.cacheDir, "remote_covers")
                val disk = File(dir, sha1Name(url) + "_$maxPx.jpg")
                var bitmap = if (disk.isFile) decodeDownsampled(disk, maxPx) else null
                if (bitmap == null) {
                    if (failed.contains(key)) return@withContext null
                    val bytes = fetchBytes(url)
                    if (bytes == null || bytes.isEmpty()) {
                        failed.add(key)
                        return@withContext null
                    }
                    bitmap = decodeDownsampled(bytes, maxPx)
                    if (bitmap == null) {
                        failed.add(key)
                        return@withContext null
                    }
                    saveBitmapJpeg(bitmap, disk)
                    trimDirectory(dir, 160)
                }
                val image = bitmap.asImageBitmap()
                memory.put(key, image)
                image
            } catch (t: Throwable) {
                failed.add(key)
                null
            }
        }
    }
}

@Composable
fun rememberLocalCover(path: String, maxPx: Int = 192): ImageBitmap? {
    val context = LocalContext.current
    val rev = LocalCoverStore.revision
    var image by remember(path, maxPx) { mutableStateOf(LocalCoverStore.peek(path, maxPx)) }
    LaunchedEffect(path, maxPx, rev) {
        image = LocalCoverStore.peek(path, maxPx) ?: LocalCoverStore.load(context, path, maxPx)
    }
    return image
}

@Composable
fun rememberRemoteImage(
    url: String?,
    maxPx: Int = 300,
    onResult: ((Boolean) -> Unit)? = null,
): ImageBitmap? {
    val context = LocalContext.current
    val normalized = remember(url) { RemoteImageStore.normalize(url) }
    val rev = RemoteImageStore.revision
    val callback by rememberUpdatedState(onResult)
    var image by remember(normalized) { mutableStateOf(RemoteImageStore.peek(normalized, maxPx)) }
    var lastShown by remember { mutableStateOf(image) }
    LaunchedEffect(normalized, rev) {
        if (normalized == null) {
            image = null
            lastShown = null
            return@LaunchedEffect
        }
        val cached = RemoteImageStore.peek(normalized, maxPx)
        if (cached != null) {
            image = cached
            lastShown = cached
            return@LaunchedEffect
        }
        // 加载新图期间保留 lastShown 避免列表占位闪烁；失败时清掉，交给兜底封面
        val loaded = RemoteImageStore.load(context, normalized, maxPx)
        image = loaded
        if (loaded != null) lastShown = loaded else lastShown = null
        callback?.invoke(loaded != null)
    }
    return image ?: lastShown
}


/** 应用缓存管理：统计与清理封面、歌词下载和在线搜索缓存。 */
object AppCache {
    fun sizeBytes(context: Context): Long {
        val app = context.applicationContext
        var total = 0L
        try {
            total += dirSize(File(app.cacheDir, "local_covers"))
            total += dirSize(File(app.cacheDir, "remote_covers"))
            app.cacheDir?.listFiles()?.forEach { f ->
                if (f.isFile && (f.name.endsWith(".jpg") || f.name.endsWith(".png") || f.name.endsWith(".webp") || f.name.endsWith(".cover"))) {
                    total += f.length()
                }
            }
        } catch (t: Throwable) {
        }
        return total
    }

    fun clear(context: Context) {
        val app = context.applicationContext
        LocalCoverStore.clearAll(app)
        RemoteImageStore.clearAll(app)
        try {
            app.cacheDir?.listFiles()?.forEach { f ->
                if (f.isFile && (f.name.endsWith(".jpg") || f.name.endsWith(".png") || f.name.endsWith(".webp") || f.name.endsWith(".cover"))) {
                    f.delete()
                }
            }
        } catch (t: Throwable) {
        }
        try {
            com.xjcheng.musictageditor.glass.data.search.MusicSearchService.clearCache()
        } catch (t: Throwable) {
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(java.util.Locale.ROOT, "%.1f KB", kb)
        return String.format(java.util.Locale.ROOT, "%.2f MB", kb / 1024.0)
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        dir.listFiles()?.forEach { f ->
            total += if (f.isDirectory) dirSize(f) else f.length()
        }
        return total
    }
}
