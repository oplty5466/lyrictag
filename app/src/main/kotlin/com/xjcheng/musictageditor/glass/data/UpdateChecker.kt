package com.xjcheng.musictageditor.glass.data

import android.content.Context
import com.xjcheng.musictageditor.glass.AppInfo
import com.xjcheng.musictageditor.glass.ui.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val title: String,
    val changelog: String,
    val apkUrl: String,
    val size: Long,
    val md5: String,
    val force: Boolean,
)

sealed class UpdateCheckResult {
    data object Latest : UpdateCheckResult()
    data class Available(val info: UpdateInfo) : UpdateCheckResult()
    data class Failed(val message: String = "") : UpdateCheckResult()
}

object UpdateChecker {
    suspend fun check(context: Context? = null): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!NetDiagnostics.localNetworkAvailable(context)) {
            return@withContext UpdateCheckResult.Failed(tr("本地网络不可用，请检查网络连接后重试"))
        }
        var conn: HttpURLConnection? = null
        try {
            val url = CardStore.BASE + "/api/update?app=lyrictag&vc=" + AppInfo.VERSION_CODE
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 6000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) LyricTag")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val message = if (code >= 500) {
                    tr("服务器开小差了（HTTP $code），请稍后重试")
                } else {
                    tr("服务请求异常（HTTP $code），请稍后重试")
                }
                return@withContext UpdateCheckResult.Failed(message)
            }
            val resp = conn.inputStream.bufferedReader().use { it.readText() }
            if (resp.isBlank()) {
                return@withContext UpdateCheckResult.Failed(tr("服务暂时不可用，请稍后重试"))
            }
            val j = JSONObject(resp)
            if (!j.optBoolean("ok", false)) {
                return@withContext UpdateCheckResult.Failed(j.optString("message", "").ifBlank { tr("检查更新失败，请稍后重试") })
            }
            val remoteCode = j.optInt("versionCode", 0)
            val hasUpdate = j.optBoolean("hasUpdate", false) && remoteCode > AppInfo.VERSION_CODE
            if (!hasUpdate) return@withContext UpdateCheckResult.Latest
            UpdateCheckResult.Available(
                UpdateInfo(
                    versionCode = remoteCode,
                    versionName = j.optString("versionName", ""),
                    title = j.optString("title", "").ifBlank { "发现新版本" },
                    changelog = j.optString("changelog", ""),
                    apkUrl = j.optString("apkUrl", ""),
                    size = j.optLong("size", 0L),
                    md5 = j.optString("md5", ""),
                    force = j.optBoolean("force", false),
                )
            )
        } catch (t: Throwable) {
            val localOk = NetDiagnostics.localNetworkAvailable(context)
            if (localOk) {
                UpdateCheckResult.Failed(tr("无法连接服务器，请检查网络或稍后重试"))
            } else {
                UpdateCheckResult.Failed(tr("本地网络不可用，请检查网络连接后重试"))
            }
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }
}
