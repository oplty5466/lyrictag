package com.xjcheng.musictageditor.glass.ui

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.xjcheng.musictageditor.glass.AppInfo
import com.xjcheng.musictageditor.glass.MusicWebCleaner
import com.xjcheng.musictageditor.glass.data.LinkStore
import com.xjcheng.musictageditor.glass.data.MusicWeb
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.delay

/** 应用内网页请求：auth = true 表示登录/注册页（隐藏并拦截所有回首页入口），否则为歌曲详情页。 */
data class WebPageRequest(
    val url: String,
    val title: String,
    val auth: Boolean = false,
    val onAuthSuccess: (() -> Unit)? = null,
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPageScreen(
    request: WebPageRequest,
    onBack: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(request.url) }
    var pageTitle by remember { mutableStateOf(request.title) }
    var isRegister by remember { mutableStateOf(request.title == "注册") }
    var completed by remember { mutableStateOf(false) }
    val startedLoggedIn = remember { MusicWeb.is24LoggedIn() }

    fun handleLoginSuccess() {
        if (completed || !request.auth) return
        if (!startedLoggedIn && MusicWeb.is24LoggedIn()) {
            completed = true
            try {
                CookieManager.getInstance().flush()
            } catch (_: Throwable) {
            }
            Toast.makeText(context, tr("登录成功"), Toast.LENGTH_SHORT).show()
            request.onAuthSuccess?.invoke()
            onBack()
        }
    }

    fun isBlockedHome(url: String?): Boolean {
        if (!request.auth || url.isNullOrBlank()) return false
        return try {
            val origin = Uri.parse(LinkStore.webOrigin())
            val target = Uri.parse(url)
            if (origin.host == null || target.host != origin.host) return false
            val path = target.path?.trim('/')?.lowercase().orEmpty()
            path.isEmpty() || path == "index" || path == "index.html" || path == "home"
        } catch (_: Throwable) {
            false
        }
    }

    val webBack: () -> Boolean = {
        val wv = webView
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    BackHandler {
        if (!webBack()) onBack()
    }

    // 单页应用内完成登录时不一定触发 onPageFinished，这里定时检查 Cookie 状态。
    LaunchedEffect(request.auth) {
        if (!request.auth) return@LaunchedEffect
        while (!completed) {
            delay(700L)
            handleLoginSuccess()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                CookieManager.getInstance().flush()
            } catch (_: Throwable) {
            }
            try {
                webView?.let { wv ->
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.destroy()
                }
            } catch (_: Throwable) {
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconAction(
                onClick = { if (!webBack()) onBack() },
                icon = MiuixIcons.Symbol.Back.toImageVector(),
                contentDescription = "返回",
                size = 42.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = pageTitle.ifBlank { request.title },
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Uri.parse(currentUrl).host ?: "网页",
                    fontSize = 11.sp,
                    color = colors.onBackgroundVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (request.auth) {
                Spacer(Modifier.width(8.dp))
                GlassPillButton(
                    onClick = {
                        val nextRegister = !isRegister
                        val link = LinkStore.go(if (nextRegister) "register_page" else "login_page", "")
                        if (link.isNotBlank()) {
                            isRegister = nextRegister
                            pageTitle = if (nextRegister) "注册" else "登录"
                            currentUrl = link
                            webView?.loadUrl(link)
                        } else {
                            Toast.makeText(context, tr("页面地址尚未加载完成，请稍后重试"), Toast.LENGTH_SHORT).show()
                        }
                    },
                    tint = colors.primary,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 13.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Text(
                        text = if (isRegister) "去登录" else "去注册",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surfaceContainer)
                .border(1.dp, colors.outline.copy(alpha = 0.7f), RoundedCornerShape(22.dp)),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            mediaPlaybackRequiresUserGesture = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            userAgentString = userAgentString + " " + AppInfo.USER_AGENT
                        }
                        try {
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        } catch (_: Throwable) {
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                if (isBlockedHome(url)) return true
                                return false
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                if (!url.isNullOrBlank()) currentUrl = url
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                if (view == null || url.isNullOrBlank() || url.startsWith("about:")) return
                                currentUrl = url
                                if (request.auth) {
                                    MusicWebCleaner.applyForAuth(view)
                                    handleLoginSuccess()
                                } else {
                                    MusicWebCleaner.applyForMusic(view, url)
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (view == null || url.isNullOrBlank()) return
                                currentUrl = url
                                if (request.auth) {
                                    MusicWebCleaner.applyForAuth(view)
                                    handleLoginSuccess()
                                } else {
                                    MusicWebCleaner.applyForMusic(view, url)
                                }
                            }
                        }
                        setDownloadListener { _, _, _, _, _ ->
                            Toast.makeText(ctx, tr("当前页面不支持直接下载文件"), Toast.LENGTH_SHORT).show()
                        }
                        loadUrl(request.url)
                        webView = this
                    }
                },
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
