package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xjcheng.musictageditor.glass.Prefs
import com.xjcheng.musictageditor.glass.data.ErrorLog
import com.xjcheng.musictageditor.glass.data.DirectMusicSearch
import com.xjcheng.musictageditor.glass.data.LinkStore
import com.xjcheng.musictageditor.glass.data.MusicWeb
import com.xjcheng.musictageditor.glass.data.NetDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Music
import top.yukonga.miuix.kmp.icon.symbol.PauseFill
import top.yukonga.miuix.kmp.icon.symbol.PlayFill
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class PreviewStatus { IDLE, LOADING, PLAYING }

class SourceList(val source: String) {
    var items by mutableStateOf<List<DirectMusicSearch.Song>>(emptyList())
    var loading by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var done by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    internal var seq = 0
}

data class DownloadProgress(val label: String, val percent: Int = -1)

/**
 * 音乐下载页状态：网易云与 QQ 音乐双源并发搜索并各自保留结果，切源只切换显示不清空。
 * 离开下载页时调用 [onLeave] 重置搜索与播放，但保留最近 8 条搜索历史。
 */
class DownloadState {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var appContext: Context? = null
    private var previewJob: Job? = null
    private var prepareTimeoutJob: Job? = null
    private var player: MediaPlayer? = null

    val queryState = TextFieldState()
    var sourceIndex by mutableIntStateOf(0)
    val netease = SourceList("netease")
    val qq = SourceList("qq")
    var hasSearched by mutableStateOf(false)
        private set
    var searchKeyword by mutableStateOf("")
        private set
    var history by mutableStateOf<List<String>>(emptyList())
        private set
    var notice by mutableStateOf<String?>(null)
        private set
    var qualityTarget by mutableStateOf<DirectMusicSearch.Song?>(null)
        private set
    var qualitySource by mutableStateOf("netease")
        private set

    var previewKey by mutableStateOf<String?>(null)
        private set
    var previewStatus by mutableStateOf(PreviewStatus.IDLE)
        private set

    var downloadProgress by mutableStateOf<Map<String, DownloadProgress>>(emptyMap())
        private set

    fun attach(context: Context) {
        val app = context.applicationContext
        if (appContext == null) {
            appContext = app
            history = Prefs.searchHistory(app)
        }
    }

    fun currentList(): SourceList = if (sourceIndex == 0) netease else qq
    fun listFor(index: Int): SourceList = if (index == 0) netease else qq

    fun selectSource(index: Int) {
        sourceIndex = index.coerceIn(0, 1)
    }

    fun dismissNotice() {
        notice = null
    }

    fun submitSearch(keyword: String) {
        val kw = keyword.trim()
        if (kw.isEmpty()) {
            notice = "请输入要搜索的歌名、歌手或专辑"
            return
        }
        val ctx = appContext ?: return
        queryState.setTextAndPlaceCursorAtEnd(kw)
        searchKeyword = kw
        hasSearched = true
        stopPreview()
        Prefs.addSearchHistory(ctx, kw)
        history = Prefs.searchHistory(ctx)
        downloadProgress = emptyMap()
        startSource(netease, kw, append = false)
        startSource(qq, kw, append = false)
    }

    private fun startSource(src: SourceList, keyword: String, append: Boolean) {
        val seq = ++src.seq
        if (!append) {
            src.items = emptyList()
            src.error = null
            src.done = false
        }
        src.loadingMore = append
        src.loading = !append
        val offset = if (append) src.items.size else 0
        scope.launch {
            val result = try {
                withContext(Dispatchers.IO) { DirectMusicSearch.search(src.source, keyword, offset, PAGE_SIZE) }
            } catch (_: Throwable) {
                null
            }
            if (seq != src.seq) return@launch
            src.loading = false
            src.loadingMore = false
            if (result == null) {
                ErrorLog.event(appContext, "搜索歌曲", "${src.source} · $keyword", false)
                val failure = withContext(Dispatchers.IO) {
                    NetDiagnostics.describeFailure(appContext, "https://www.24bit.net/")
                }
                if (append) {
                    notice = failure
                } else {
                    src.error = failure
                }
            } else {
                if (!append) ErrorLog.event(appContext, "搜索歌曲", "${src.source} · $keyword · ${result.size} 条", true)
                if (append) {
                    val existing = src.items.map { it.id }.toSet()
                    val merged = ArrayList(src.items)
                    for (s in result) if (s.id !in existing) merged.add(s)
                    src.items = merged
                    src.done = result.size < PAGE_SIZE
                } else {
                    src.items = result
                    src.done = result.size < PAGE_SIZE
                    if (result.isEmpty()) src.error = "没有找到相关歌曲"
                }
            }
        }
    }

    fun loadMore() {
        val src = currentList()
        if (src.loading || src.loadingMore || src.done || searchKeyword.isEmpty()) return
        startSource(src, searchKeyword, append = true)
    }

    fun requestDownload(source: String, song: DirectMusicSearch.Song) {
        qualitySource = source
        qualityTarget = song
    }

    fun dismissQualityDialog() {
        qualityTarget = null
    }

    fun confirmDownload(quality: Int) {
        val song = qualityTarget ?: return
        val source = qualitySource
        qualityTarget = null
        val ctx = appContext ?: return
        val key = source + "|" + song.id
        if (downloadProgress.containsKey(key)) return
        downloadProgress = downloadProgress + (key to DownloadProgress("准备下载…"))
        scope.launch {
            val prepared = withContext(Dispatchers.IO) {
                MusicWeb.prepareDownload(source, song.id, song.name, song.player, song.album, quality)
            }
            if (prepared.url.isBlank()) {
                downloadProgress = downloadProgress - key
                notice = prepared.error.ifBlank { "无法获取下载链接，请稍后重试" }
                ErrorLog.event(ctx, "下载歌曲", "${song.name} · 获取链接失败", false)
                return@launch
            }
            downloadProgress = downloadProgress + (key to DownloadProgress("正在下载…", 0))
            val fileResult = withContext(Dispatchers.IO) {
                MusicWeb.downloadFile(ctx, prepared.url, prepared.name.ifBlank { song.name }, prepared.player.ifBlank { song.player }, prepared.format) { percent, _, _ ->
                    scope.launch {
                        downloadProgress = downloadProgress + (key to DownloadProgress("正在下载…", percent.coerceAtLeast(0)))
                    }
                }
            }
            downloadProgress = downloadProgress - key
            if (fileResult.path.isNotBlank()) {
                notice = "下载完成：${prepared.name.ifBlank { song.name }}\n已保存到 音乐/歌词标签下载"
                ErrorLog.event(ctx, "下载歌曲", "${prepared.name.ifBlank { song.name }} · 成功", true)
            } else {
                notice = fileResult.error.ifBlank { "下载失败，请稍后重试" }
                ErrorLog.event(ctx, "下载歌曲", "${song.name} · ${fileResult.error.ifBlank { "失败" }}", false)
            }
        }
    }

    /* ===================== 试听 ===================== */

    fun togglePreview(source: String, song: DirectMusicSearch.Song) {
        val key = source + "|" + song.id
        if (previewKey == key) {
            stopPreview()
            return
        }
        stopPreview()
        previewKey = key
        previewStatus = PreviewStatus.LOADING
        val quality = if (source == "qq") 2 else 0
        previewJob = scope.launch {
            val result = withTimeoutOrNull(12_000L) {
                withContext(Dispatchers.IO) { MusicWeb.resolvePreview(source, song, quality) }
            }
            if (previewKey != key) return@launch
            if (result == null) {
                failPreview(key, "试听加载超时，请检查网络后重试")
                return@launch
            }
            if (result.url.isBlank()) {
                val reason = when {
                    result.verify -> "试听资源需要人机验证，可稍后重试或前往网页查看"
                    result.quota -> "今日试听额度已用完，请明天再试"
                    result.networkError -> "网络异常，无法加载试听"
                    else -> "暂时无法获取试听资源，请稍后重试"
                }
                failPreview(key, reason)
                return@launch
            }
            startPlayback(key, result.url)
        }
    }

    private fun startPlayback(key: String, url: String) {
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build(),
            )
            mp.setDataSource(url)
            mp.setOnPreparedListener { player ->
                if (previewKey != key) {
                    runCatching { player.release() }
                    return@setOnPreparedListener
                }
                prepareTimeoutJob?.cancel()
                runCatching { player.start() }
                previewStatus = PreviewStatus.PLAYING
            }
            mp.setOnCompletionListener {
                if (previewKey == key) stopPreview()
            }
            mp.setOnErrorListener { _, _, _ ->
                failPreview(key, "试听播放失败，请稍后重试")
                true
            }
            player = mp
            mp.prepareAsync()
            prepareTimeoutJob?.cancel()
            prepareTimeoutJob = scope.launch {
                delay(8_000L)
                if (previewKey == key && previewStatus == PreviewStatus.LOADING) {
                    failPreview(key, "试听加载超时，请检查网络后重试")
                }
            }
        } catch (_: Throwable) {
            failPreview(key, "试听播放失败，请稍后重试")
        }
    }

    fun showNotice(message: String) {
        notice = message
    }

    private fun failPreview(key: String, message: String) {
        if (previewKey != key) return
        stopPreview()
        notice = message
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
        prepareTimeoutJob?.cancel()
        prepareTimeoutJob = null
        try {
            player?.stop()
        } catch (_: Throwable) {
        }
        try {
            player?.release()
        } catch (_: Throwable) {
        }
        player = null
        previewKey = null
        previewStatus = PreviewStatus.IDLE
    }

    /** 离开下载页时回到初始搜索页，并停止正在播放的试听。 */
    fun onLeave() {
        stopPreview()
        netease.seq++
        qq.seq++
        netease.items = emptyList()
        qq.items = emptyList()
        netease.loading = false
        qq.loading = false
        netease.loadingMore = false
        qq.loadingMore = false
        netease.done = false
        qq.done = false
        netease.error = null
        qq.error = null
        hasSearched = false
        searchKeyword = ""
        sourceIndex = 0
        queryState.setTextAndPlaceCursorAtEnd("")
        downloadProgress = emptyMap()
        qualityTarget = null
        notice = null
    }

    fun close() {
        stopPreview()
        scope.cancel()
    }

    private companion object {
        const val PAGE_SIZE = 10
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadScreen(
    state: DownloadState,
    onOpenWeb: (WebPageRequest) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    var loggedIn by remember { mutableStateOf(MusicWeb.is24LoggedIn()) }
    var account by remember { mutableStateOf(MusicWeb.get24Account()) }

    LaunchedEffect(Unit) {
        state.attach(context)
        loggedIn = MusicWeb.is24LoggedIn()
        account = MusicWeb.get24Account()
    }

    fun openAuthPage(register: Boolean) {
        val link = LinkStore.go(if (register) "register_page" else "login_page", "")
        if (link.isBlank()) {
            LinkStore.prefetchAsync(null)
            state.showNotice("登录服务地址尚未加载完成，请稍后重试")
            return
        }
        onOpenWeb(
            WebPageRequest(
                url = link,
                title = tr(if (register) "注册" else "登录"),
                auth = true,
                onAuthSuccess = {
                    loggedIn = MusicWeb.is24LoggedIn()
                    account = MusicWeb.get24Account()
                },
            ),
        )
    }

    val current = state.currentList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp),
    ) {
        // 顶栏：标题 + 登录 / 已登录用户名
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "音乐下载",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.onBackground,
                    letterSpacing = (-0.4).sp,
                )
            }
            if (loggedIn) {
                Box(
                    modifier = Modifier
                        .frostedGlassPanel(cornerRadius = 19.dp, shadowElevation = 4.dp)
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = account.ifBlank { "已登录" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(96.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                GlassPillButton(
                    onClick = { openAuthPage(false) },
                    tint = null,
                    cornerRadius = 19.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.height(38.dp),
                ) {
                    Text("登录 / 注册", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                }
            }
        }

        // 搜索栏：输入歌名或歌手后直接回车搜索（占满整行，不再使用独立搜索按钮）
        HyperTextField(
            state = state.queryState,
            label = "输入歌名或歌手（回车搜索）",
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            cornerRadius = 20.dp,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = KeyboardActionHandler {
                keyboard?.hide()
                state.submitSearch(state.queryState.text.toString())
            },
        )

        Spacer(Modifier.height(12.dp))
        SegmentedControl(
            tabs = listOf("网易云音乐", "QQ 音乐"),
            selected = state.sourceIndex,
            onSelect = { state.selectSource(it) },
        )
        Spacer(Modifier.height(8.dp))

        if (!state.hasSearched) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(28.dp))
                EmptyState(
                    icon = MiuixIcons.Symbol.Download.toImageVector(),
                    title = tr("搜索你想下载的歌曲"),
                    subtitle = "输入歌名、歌手或专辑开始搜索。",
                )
                if (state.history.isNotEmpty()) {
                    Text(
                        text = "最近搜索",
                        fontSize = 12.sp,
                        color = colors.onBackgroundVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, bottom = 8.dp),
                    )
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.history) { word ->
                            HistoryChip(text = word, onClick = {
                                state.submitSearch(word)
                            })
                        }
                    }
                }
            }
        } else {
            // 两边搜索进度 / 结果数一览，方便对比
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = buildString {
                        append("网易云 ")
                        append(if (state.netease.loading) "…" else "${state.netease.items.size} 首")
                        append("  ·  QQ ")
                        append(if (state.qq.loading) "…" else "${state.qq.items.size} 首")
                    },
                    fontSize = 11.sp,
                    color = colors.onBackgroundVariant,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.weight(1f))
                if (state.searchKeyword.isNotBlank()) {
                    Text(
                        text = "“${state.searchKeyword}”",
                        fontSize = 11.sp,
                        color = colors.onBackgroundVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(130.dp),
                        textAlign = TextAlign.End,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    current.loading && current.items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoadingDots(color = colors.primary)
                        }
                    }
                    current.items.isEmpty() && current.error != null -> {
                        EmptyState(
                            icon = MiuixIcons.Symbol.Music.toImageVector(),
                            title = tr(current.error ?: "没有找到相关歌曲"),
                            subtitle = if (current.error == "没有找到相关歌曲") "换个关键词试试，或切换到另一个音源看看。" else "",
                            actionLabel = "重新搜索",
                            onAction = { state.submitSearch(state.searchKeyword) },
                        )
                    }
                    current.items.isEmpty() && current.done -> {
                        EmptyState(
                            icon = MiuixIcons.Symbol.Music.toImageVector(),
                            title = tr("没有找到相关歌曲"),
                            subtitle = "换个关键词试试，或切换到另一个音源看看。",
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 26.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (current.error != null && current.items.isNotEmpty()) {
                                item(key = "error_banner") {
                                    Text(
                                        text = current.error ?: "",
                                        fontSize = 11.sp,
                                        color = colors.error,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            items(current.items, key = { it.id }) { song ->
                                DownloadCard(
                                    source = current.source,
                                    song = song,
                                    previewActive = state.previewKey == current.source + "|" + song.id && state.previewStatus != PreviewStatus.IDLE,
                                    previewLoading = state.previewKey == current.source + "|" + song.id && state.previewStatus == PreviewStatus.LOADING,
                                    previewPlaying = state.previewKey == current.source + "|" + song.id && state.previewStatus == PreviewStatus.PLAYING,
                                    download = state.downloadProgress[current.source + "|" + song.id],
                                    onTogglePreview = { state.togglePreview(current.source, song) },
                                    onDownload = { state.requestDownload(current.source, song) },
                                    onLongClick = {
                                        val type = if (current.source == "qq") "b" else "a"
                                        onOpenWeb(
                                            WebPageRequest(
                                                url = MusicWeb.pageUrl(type, song.id),
                                                title = tr(song.name.ifBlank { "歌曲详情" }),
                                                auth = false,
                                            ),
                                        )
                                    },
                                )
                            }
                            item(key = "footer") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        current.loadingMore -> LoadingDots(color = colors.primary)
                                        !current.done -> GlassPillButton(
                                            onClick = { state.loadMore() },
                                            tint = colors.primary,
                                            cornerRadius = 20.dp,
                                            contentPadding = PaddingValues(horizontal = 26.dp),
                                            modifier = Modifier.height(42.dp),
                                        ) {
                                            Text("加载更多", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                        else -> Text(
                                            text = "没有更多了",
                                            fontSize = 11.sp,
                                            color = colors.onBackgroundVariant.copy(alpha = 0.75f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 下载音质选择
    GlassDialog(
        onDismissRequest = { state.dismissQualityDialog() },
        show = state.qualityTarget != null,
        backdrop = LocalPageBackdrop.current,
        title = tr("选择下载音质"),
        summary = state.qualityTarget?.let { "${it.name} · ${it.player}" },
        content = {
            val song = state.qualityTarget
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val qualities = if (state.qualitySource == "qq") listOf(2) else listOf(0, 1)
                for (q in qualities) {
                    GlassDialogButton(
                        onClick = { state.confirmDownload(q) },
                        modifier = Modifier.fillMaxWidth(),
                        role = if (q == qualities.first()) GlassDialogButtonRole.Primary else GlassDialogButtonRole.Normal,
                    ) {
                        Text(
                            text = when (q) {
                                0 -> "24bit 192kHz · 无损"
                                1 -> "24bit 96kHz · 无损"
                                else -> "16bit 44kHz · 无损"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (song != null) {
                    Text(
                        text = if (state.qualitySource == "qq") "QQ 音乐当前仅提供 16bit 44kHz 音质。" else "选择后可能消耗下载额度，登录后可获得更多额度。",
                        fontSize = 11.sp,
                        color = colors.onBackgroundVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                GlassDialogButton(
                    onClick = { state.dismissQualityDialog() },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("取消", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            }
        },
    )

    GlassDialog(
        onDismissRequest = { state.dismissNotice() },
        show = state.notice != null,
        backdrop = LocalPageBackdrop.current,
        title = tr("提示"),
        summary = state.notice ?: "",
        content = {
            GlassDialogButton(
                onClick = { state.dismissNotice() },
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) { Text("知道了", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadCard(
    source: String,
    song: DirectMusicSearch.Song,
    previewActive: Boolean,
    previewLoading: Boolean,
    previewPlaying: Boolean,
    download: DownloadProgress?,
    onTogglePreview: () -> Unit,
    onDownload: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = androidx.compose.animation.core.tween(90),
        label = "downloadCardScale",
    )
    var coverUrl by remember(song.id) { mutableStateOf(song.cover) }
    LaunchedEffect(source, song.id, song.name, song.player) {
        DirectMusicSearch.resolveCoverAsync(source, song.id, song.name, song.player, song.cover) { resolved ->
            if (!resolved.isNullOrBlank()) coverUrl = resolved
        }
    }
    val cover = rememberRemoteImage(coverUrl, maxPx = 180)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (dark) {
                    Brush.linearGradient(
                        listOf(
                            colors.surfaceContainerHigh.copy(alpha = 0.92f),
                            colors.surfaceContainer.copy(alpha = 0.86f),
                        ),
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            colors.surfaceContainerHighest.copy(alpha = 0.94f),
                            colors.surfaceContainer.copy(alpha = 0.86f),
                        ),
                    )
                },
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        colors.onSurface.copy(alpha = if (dark) 0.10f else 0.07f),
                        colors.primary.copy(alpha = if (dark) 0.20f else 0.10f),
                    ),
                ),
                shape = RoundedCornerShape(20.dp),
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onTogglePreview,
                onLongClick = onLongClick,
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(gradientForSong(song.id + song.name))),
            contentAlignment = Alignment.Center,
        ) {
            if (cover != null) {
                Image(
                    bitmap = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = MiuixIcons.Symbol.Music.toImageVector(),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = Color.White.copy(alpha = 0.9f),
                )
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.name.ifBlank { "未知歌曲" },
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${song.player.ifBlank { "未知歌手" }} · ${song.album.ifBlank { "未知专辑" }}",
                fontSize = 11.5.sp,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (download != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (download.percent >= 0) "${download.label} ${download.percent}%" else download.label,
                    fontSize = 10.5.sp,
                    color = colors.primary,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        // 试听按钮：播放键 / 加载中 / 播放中（暂停）
        GlassIconSlot(onClick = onTogglePreview, size = 38.dp, backdrop = LocalBackdrop.current) {
            when {
                previewLoading -> LoadingDots(color = colors.primary)
                previewPlaying -> Icon(
                    imageVector = MiuixIcons.Symbol.PauseFill.toImageVector(),
                    contentDescription = "播放中",
                    modifier = Modifier.size(19.dp),
                    tint = colors.primary,
                )
                else -> Icon(
                    imageVector = MiuixIcons.Symbol.PlayFill.toImageVector(),
                    contentDescription = "播放",
                    modifier = Modifier.size(19.dp),
                    tint = if (previewActive) colors.primary else colors.onSurface,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        // 下载按钮
        GlassIconSlot(onClick = onDownload, size = 38.dp, backdrop = LocalBackdrop.current) {
            if (download != null) {
                if (download.percent >= 0) {
                    Text(
                        text = "${download.percent}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                } else {
                    LoadingDots(color = colors.primary)
                }
            } else {
                Icon(
                    imageVector = MiuixIcons.Symbol.Download.toImageVector(),
                    contentDescription = "下载",
                    modifier = Modifier.size(18.dp),
                    tint = colors.onSurface,
                )
            }
        }
    }
}

