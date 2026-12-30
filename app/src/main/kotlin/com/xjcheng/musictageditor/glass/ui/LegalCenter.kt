package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import com.xjcheng.musictageditor.glass.data.LinkStore

/** 一项法律条款文档。 */
data class LegalDoc(
    val id: String,
    val title: String,
    val anchor: String,
)

/**
 * 用户协议、隐私政策、免责声明与服务条款统一由服务端页面提供。
 * 服务端在 /api/links 的 raw.legal 中下发地址时优先使用远程页面；
 * 服务端尚未配置或处于离线状态时，回退到安装包内置的同内容 HTML 页面。
 */
object LegalCenter {
    const val ASSET_URL = "file:///android_asset/legal/index.html"

    val docs = listOf(
        LegalDoc("terms", "用户协议", "#terms"),
        LegalDoc("privacy", "隐私政策", "#privacy"),
        LegalDoc("disclaimer", "免责声明", "#disclaimer"),
        LegalDoc("service", "服务条款", "#service"),
    )

    fun baseUrl(context: Context): String {
        try {
            LinkStore.init(context)
            val remote = LinkStore.cachedRaw("legal").trim()
            if (remote.startsWith("http://") || remote.startsWith("https://")) return remote
        } catch (_: Throwable) {
        }
        return ASSET_URL
    }

    fun url(context: Context, doc: LegalDoc? = null, dark: Boolean? = null): String {
        var base = baseUrl(context)
        if (dark != null && !base.contains("theme=")) {
            val hashAt = base.indexOf('#')
            val hash = if (hashAt >= 0) base.substring(hashAt) else ""
            val plain = if (hashAt >= 0) base.substring(0, hashAt) else base
            val sep = if (plain.contains("?")) "&" else "?"
            base = plain + sep + "theme=" + (if (dark) "dark" else "light") + hash
        }
        if (doc == null) return base
        return if (base.contains("#")) base else base + doc.anchor
    }
}
