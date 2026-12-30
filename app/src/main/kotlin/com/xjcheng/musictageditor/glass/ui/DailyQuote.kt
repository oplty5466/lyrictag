package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import com.xjcheng.musictageditor.glass.data.LinkStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

data class DailyQuote(val text: String, val from: String = "")

/** 每日一言：优先展示本地缓存，再从服务器下发的 quote_source 链接拉取并回写缓存。 */
object DailyQuoteRepository {
    private const val SP = "daily_quote_prefs"
    private val FALLBACK = listOf(
        "慢慢来，比较快。" to "日常",
        "把喜欢的事做得久一点。" to "歌词标签",
        "今天也要认真听一首歌。" to "歌词标签",
        "答案在路上，自由在风里。" to "日常",
        "允许一切发生，然后继续向前。" to "日常",
        "每一次整理，都是和过去好好告别。" to "歌词标签",
        "保持热爱，奔赴山海。" to "日常",
        "愿你走过的每一步都算数。" to "日常",
    )

    fun cached(context: Context): DailyQuote? {
        val sp = context.applicationContext.getSharedPreferences(SP, Context.MODE_PRIVATE)
        val text = sp.getString("text", null)?.trim().orEmpty()
        if (text.isEmpty()) return null
        return DailyQuote(text, sp.getString("from", "").orEmpty())
    }

    suspend fun load(context: Context): DailyQuote = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val sp = app.getSharedPreferences(SP, Context.MODE_PRIVATE)
        var fetched: DailyQuote? = null
        try {
            val link = LinkStore.t("quote_source")
            if (link.isNotBlank()) {
                val conn = (URL(link).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Chrome/120 Mobile Safari/537.36")
                    setRequestProperty("Accept", "application/json, text/plain, */*")
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use(BufferedReader::readText)
                    fetched = parse(body)
                }
                conn.disconnect()
            }
        } catch (_: Throwable) {
        }
        val result = fetched ?: cached(app) ?: fallbackForToday()
        if (fetched != null) {
            sp.edit().putString("text", fetched.text).putString("from", fetched.from).apply()
        }
        result
    }

    private fun parse(body: String): DailyQuote? {
        return try {
            val obj = JSONObject(body.trim())
            var text = obj.optString("hitokoto", "").trim()
            if (text.isEmpty()) text = obj.optString("text", "").trim()
            if (text.isEmpty() || text.equals("null", true) || text.equals("undefined", true)) return null
            var from = obj.optString("from", "").trim()
            val who = obj.optString("from_who", "").trim()
            if (from.equals("null", true) || from.equals("undefined", true)) from = ""
            if (who.isNotBlank() && !who.equals("null", true) && !who.equals("undefined", true)) {
                from = if (from.isBlank()) who else "$who · $from"
            }
            DailyQuote(text, from)
        } catch (_: Throwable) {
            null
        }
    }

    private fun fallbackForToday(): DailyQuote {
        val day = Calendar.getInstance().let { it.get(Calendar.YEAR) * 400 + it.get(Calendar.DAY_OF_YEAR) }
        val pair = FALLBACK[Math.floorMod(day, FALLBACK.size)]
        return DailyQuote(pair.first, pair.second)
    }
}
