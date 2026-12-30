package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.xjcheng.musictageditor.glass.Prefs
import org.json.JSONObject
import java.util.Locale

enum class AppLang(val code: String, val label: String) {
    ZH_CN("zh-CN", "简体中文"),
    ZH_TW("zh-TW", "繁體中文"),
    EN("en", "English"),
    JA("ja", "日本語"),
    ES("es", "Español"),
    FR("fr", "Français"),
    PT("pt", "Português"),
    AR("ar", "العربية"),
    ;

    companion object {
        fun fromCode(code: String?): AppLang? = entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

object I18n {
    val current = mutableStateOf(AppLang.EN)
    private var initialized = false
    private var dict: Map<String, Map<String, String>> = emptyMap()
    private var patternKeys: List<String> = emptyList()
    private val regexCache = HashMap<String, Regex>()

    fun init(context: Context) {
        if (initialized) return
        load(context)
        val saved = Prefs.language(context)
        val lang = when {
            saved.isNullOrBlank() -> detectDevice().also { Prefs.setLanguage(context, it.code) }
            saved == "system" -> detectDevice()
            else -> AppLang.fromCode(saved) ?: detectDevice()
        }
        current.value = lang
        initialized = true
    }

    fun setLanguage(context: Context, code: String) {
        Prefs.setLanguage(context, code)
        current.value = if (code == "system") detectDevice() else AppLang.fromCode(code) ?: detectDevice()
    }

    fun detectDevice(): AppLang {
        val locale: Locale = try {
            val cfg = android.content.res.Resources.getSystem().configuration
            if (android.os.Build.VERSION.SDK_INT >= 24) cfg.locales[0] else @Suppress("DEPRECATION") cfg.locale
        } catch (_: Throwable) {
            Locale.getDefault()
        } ?: Locale.getDefault()
        val lang = locale.language.lowercase(Locale.ROOT)
        val country = locale.country.uppercase(Locale.ROOT)
        val script = try { locale.script } catch (_: Throwable) { "" }
        return when (lang) {
            "zh" -> if (country in setOf("TW", "HK", "MO") || script.equals("Hant", true)) AppLang.ZH_TW else AppLang.ZH_CN
            "ja" -> AppLang.JA
            "es" -> AppLang.ES
            "fr" -> AppLang.FR
            "pt" -> AppLang.PT
            "ar" -> AppLang.AR
            else -> AppLang.EN
        }
    }

    private fun load(context: Context) {
        if (dict.isNotEmpty()) return
        try {
            val text = context.assets.open("i18n.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(text)
            val map = HashMap<String, Map<String, String>>()
            val it = root.keys()
            while (it.hasNext()) {
                val lang = it.next()
                if (lang == "patterns") {
                    val p = root.optJSONObject(lang) ?: continue
                    val keys = ArrayList<String>()
                    val pk = p.keys()
                    while (pk.hasNext()) keys.add(pk.next())
                    patternKeys = keys
                    continue
                }
                val obj = root.optJSONObject(lang) ?: continue
                val m = HashMap<String, String>()
                val kt = obj.keys()
                while (kt.hasNext()) {
                    val k = kt.next()
                    m[k] = obj.optString(k)
                }
                map[lang] = m
            }
            dict = map
        } catch (_: Throwable) {
            dict = emptyMap()
        }
    }

    private fun templateRegex(template: String): Regex? {
        return regexCache.getOrPut(template) {
            val parts = template.split(Regex("§\\d+§"))
            val sb = StringBuilder("^")
            parts.forEachIndexed { i, p ->
                if (i > 0) sb.append("(.+?)")
                sb.append(Regex.escape(p))
            }
            sb.append("$")
            Regex(sb.toString())
        }.takeIf { template.contains("§") }
    }

    fun translate(text: String, lang: AppLang): String {
        if (lang == AppLang.ZH_CN || text.isEmpty()) return text
        val primary = dict[lang.code].orEmpty()
        primary[text]?.let { return it }
        // 模板匹配（含插值的动态文案）
        for (tpl in patternKeys) {
            val regex = templateRegex(tpl) ?: continue
            val m = regex.matchEntire(text) ?: continue
            val translated = primary[tpl] ?: dict["en"]?.get(tpl) ?: continue
            var out = translated
            for (i in 0 until m.groupValues.size - 1) {
                out = out.replace("{" + i + "}", m.groupValues[i + 1])
            }
            return out
        }
        if (lang != AppLang.EN) {
            dict["en"]?.get(text)?.let { return it }
        }
        return text
    }
}

fun tr(text: String): String {
    val lang = I18n.current.value
    if (lang == AppLang.ZH_CN) return text
    return I18n.translate(text, lang)
}

@JvmName("trNullable")
fun tr(text: String?): String = if (text == null) "" else tr(text)

/**
 * 统一文本入口：渲染前按当前应用语言翻译。调用签名与 Miuix Text 常用参数保持一致。
 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = TextStyle.Default,
) {
    top.yukonga.miuix.kmp.basic.Text(
        text = tr(text),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}
