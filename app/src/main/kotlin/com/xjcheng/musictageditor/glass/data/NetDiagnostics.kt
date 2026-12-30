package com.xjcheng.musictageditor.glass.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.xjcheng.musictageditor.glass.ui.tr
import java.net.HttpURLConnection
import java.net.URL

/** 在线请求失败时的简易网络诊断：先判断本机是否有可用网络，再探测目标服务状态码。 */
object NetDiagnostics {
    data class Probe(val reachable: Boolean, val code: Int)

    @Volatile
    private var cached: Pair<Long, Probe>? = null

    fun localNetworkAvailable(context: Context?): Boolean {
        if (context == null) return true
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            true
        }
    }

    fun probe(url: String, connectTimeoutMs: Int = 4500, readTimeoutMs: Int = 5000): Probe {
        val now = System.currentTimeMillis()
        cached?.let { (at, p) -> if (now - at < 6000L) return p }
        var conn: HttpURLConnection? = null
        val result = try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) LyricTag")
            }
            val code = conn.responseCode
            Probe(true, code)
        } catch (_: Throwable) {
            Probe(false, -1)
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
        cached = now to result
        return result
    }

    /**
     * 返回可直接显示的失败原因：
     * - 本机无网络 / 飞行模式：提示检查本地网络；
     * - 服务返回 HTTP 5xx：提示服务器开小差并带上状态码；
     * - 服务可达但返回 4xx 或探测失败：提示服务暂时不可用 / 无法连接服务器。
     */
    fun describeFailure(context: Context?, probeUrl: String? = null): String {
        if (!localNetworkAvailable(context)) return tr("本地网络不可用，请检查网络连接后重试")
        if (!probeUrl.isNullOrBlank()) {
            val p = probe(probeUrl)
            if (p.reachable) {
                if (p.code >= 500) {
                    val code = p.code
                    return tr("服务器开小差了（HTTP $code），请稍后重试")
                }
                if (p.code in 400..499) {
                    val code = p.code
                    return tr("服务请求异常（HTTP $code），请稍后重试")
                }
            } else {
                return tr("无法连接服务器，请检查网络或稍后重试")
            }
        }
        return tr("网络异常，请检查网络后重试")
    }
}
