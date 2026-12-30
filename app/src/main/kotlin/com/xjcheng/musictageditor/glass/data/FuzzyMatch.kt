package com.xjcheng.musictageditor.glass.data

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * 本地歌曲关键词模糊匹配：
 * 1. 子串直接命中（最高分）；
 * 2. 顺序子序列命中，例如输入 5123 可命中 51223（少打一个字符也能搜到）；
 * 3. 滑动窗口编辑距离容错，例如 5123 与 51223 编辑距离为 1，允许少量漏字 / 错字。
 */
object FuzzyMatch {
    private val STRIP = Regex("[\\s()（）\\[\\]【】《》<>·•\\-_/\\\\,，.。!！?？:：;；'\"“”‘’]+")

    fun normalize(text: String?): String {
        if (text.isNullOrEmpty()) return ""
        return STRIP.replace(text, "").lowercase(Locale.ROOT)
    }

    fun score(query: String, vararg fields: String?): Int {
        val q = normalize(query)
        if (q.isEmpty()) return 1
        val normalized = fields.map { normalize(it) }.filter { it.isNotEmpty() }
        if (normalized.isEmpty()) return 0
        var best = 0
        for (f in normalized) {
            val s = scoreNormalized(q, f)
            if (s > best) best = s
        }
        val joined = normalized.joinToString("")
        val combined = scoreNormalized(q, joined)
        if (combined > best) best = combined
        return best
    }

    fun matches(query: String, vararg fields: String?): Boolean = score(query, *fields) > 0

    private fun scoreNormalized(q: String, target: String): Int {
        if (q.isEmpty()) return 1
        if (target.isEmpty()) return 0
        // 1. 直接包含
        if (target.contains(q)) return 100 - (target.length - q.length).coerceAtMost(30)
        if (q.length < 2) return 0
        // 2. 顺序子序列（漏字容错）
        if (isSubsequence(q, target)) {
            val density = q.length.toFloat() / target.length.coerceAtLeast(1)
            return 65 + (density * 20).toInt()
        }
        // 3. 编辑距离容错（对 3 个字以上的关键词生效）
        if (q.length >= 3) {
            val allowed = max(1, q.length / 4)
            var bestDist = Int.MAX_VALUE
            val len = q.length
            for (win in max(1, len - 1)..(len + 1)) {
                if (win <= 0 || target.length < win) continue
                var start = 0
                while (start + win <= target.length) {
                    val d = levenshtein(q, target.substring(start, start + win))
                    if (d < bestDist) bestDist = d
                    if (bestDist == 0) break
                    start += if (win > 5) 2 else 1
                }
                if (bestDist == 0) break
            }
            if (bestDist <= allowed) {
                return 55 - bestDist * 10
            }
        }
        return 0
    }

    fun isSubsequence(q: String, target: String): Boolean {
        var qi = 0
        for (ch in target) {
            if (qi < q.length && q[qi] == ch) qi++
            if (qi == q.length) return true
        }
        return qi == q.length
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return prev[b.length]
    }
}
