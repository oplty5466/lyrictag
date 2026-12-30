package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import android.media.MediaScannerConnection
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xjcheng.musictageditor.glass.Prefs
import com.xjcheng.musictageditor.glass.data.ErrorLog
import com.xjcheng.musictageditor.glass.data.FuzzyMatch
import com.xjcheng.musictageditor.glass.data.MusicScanner
import com.xjcheng.musictageditor.glass.data.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.CheckCircleFill
import top.yukonga.miuix.kmp.icon.symbol.CloseSmall
import top.yukonga.miuix.kmp.icon.symbol.DeleteFill
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Music
import top.yukonga.miuix.kmp.icon.symbol.PauseFill
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.text.Collator
import java.util.Locale

/**
 * 首页状态控制器：拥有独立协程作用域，切换 Tab、重建页面不会取消正在进行的扫描与删除任务，
 * 同时用 generation 防止旧一次扫描的结果覆盖新结果。
 */
class HomeState {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var scanJob: Job? = null
    private var scanGeneration = 0
    private var permissionVersion = -1
    private var appliedScanConfigVersion = 0
    private var appContext: Context? = null

    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var filtered by mutableIntStateOf(0)
        private set
    var scanning by mutableStateOf(false)
        private set
    var scannedOnce by mutableStateOf(false)
        private set
    var notice by mutableStateOf<String?>(null)
        private set

    fun attach(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    fun showNotice(message: String) {
        notice = message
    }

    fun onPermissionVersion(version: Int) {
        if (version == permissionVersion) return
        val first = permissionVersion == -1
        permissionVersion = version
        if (first && scanning) return
        startScan(force = true)
    }

    fun ensureLoaded() {
        if (!scannedOnce && !scanning) startScan(force = false)
    }

    fun refresh() {
        startScan(force = true)
    }

    fun onScanConfigVersion(version: Int) {
        if (version <= 0 || version == appliedScanConfigVersion) return
        appliedScanConfigVersion = version
        refresh()
    }

    fun dismissNotice() {
        notice = null
    }

    private fun startScan(force: Boolean) {
        val ctx = appContext ?: return
        if (!force && (scanning || scannedOnce)) return
        scanJob?.cancel()
        val generation = ++scanGeneration
        scanning = true
        val minDurationSec = Prefs.minDurationSec(ctx)
        scanJob = scope.launch {
            try {
                val fastResult = withContext(Dispatchers.IO) { MusicScanner.scanMediaStore(ctx, minDurationSec) }
                if (generation != scanGeneration) return@launch
                val fastSongs = fastResult.songs.distinctBy { it.path }
                val fastFiltered = fastResult.filtered
                if (fastSongs.isNotEmpty()) {
                    songs = fastSongs
                    filtered = fastFiltered
                    scannedOnce = true
                    scanning = false
                }
                val existing = HashSet<String>()
                for (s in songs) existing.add(s.path)
                for (s in fastSongs) existing.add(s.path)
                val extra = withContext(Dispatchers.IO) {
                    MusicScanner.scanFilesystemOnly(ctx, minDurationSec, existing)
                }
                if (generation != scanGeneration) return@launch
                if (extra.songs.isNotEmpty()) {
                    val merged = ArrayList<Song>(songs.size + extra.songs.size)
                    merged.addAll(songs)
                    merged.addAll(extra.songs)
                    sortSongs(merged)
                    songs = merged
                }
                filtered = fastFiltered + extra.filtered
                scannedOnce = true
                scanning = false
                ErrorLog.event(ctx, "扫描媒体库", "共 ${songs.size} 首，过滤 ${filtered} 首", true)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (generation == scanGeneration) {
                    scannedOnce = true
                    scanning = false
                    notice = "扫描本地音乐失败：${t.message ?: "未知错误"}"
                    ErrorLog.event(ctx, "扫描媒体库", t.message ?: t.javaClass.simpleName, false)
                }
            }
        }
    }

    fun updateSongMeta(path: String, title: String, artist: String, album: String) {
        var changed = false
        val updated = ArrayList<Song>(songs.size)
        for (old in songs) {
            if (old.path == path) {
                updated.add(copySong(old, path = old.path, title = title, artist = artist, album = album))
                changed = true
            } else {
                updated.add(old)
            }
        }
        if (changed) songs = updated
    }

    fun updateSongPath(oldPath: String, newPath: String) {
        if (oldPath == newPath) return
        val updated = ArrayList<Song>(songs.size)
        for (old in songs) {
            if (old.path == oldPath) {
                val copy = copySong(old, path = newPath)
                copy.title = File(newPath).nameWithoutExtension
                updated.add(copy)
            } else {
                updated.add(old)
            }
        }
        songs = updated
    }

    private fun copySong(
        old: Song,
        path: String = old.path,
        title: String = old.title,
        artist: String = old.artist,
        album: String = old.album,
    ): Song {
        val copy = Song()
        copy.id = old.id
        copy.title = title
        copy.artist = artist
        copy.album = album
        copy.path = path
        copy.duration = old.duration
        copy.size = if (path == old.path) old.size else File(path).length()
        copy.locked = old.locked
        copy.lockType = old.lockType
        copy.readonly = old.readonly
        copy.format = old.format
        copy.writable = old.writable
        return copy
    }

    fun deleteSong(context: Context, song: Song) {
        deleteSongs(context, listOf(song))
    }

    fun deleteSongs(context: Context, targets: List<Song>) {
        if (targets.isEmpty()) return
        val ctx = context.applicationContext
        scope.launch {
            val (removed, failed) = withContext(Dispatchers.IO) {
                var okCount = 0
                var failCount = 0
                for (target in targets) {
                    try {
                        val file = File(target.path)
                        if (file.delete()) {
                            MediaScannerConnection.scanFile(ctx, arrayOf(target.path), null, null)
                            LocalCoverStore.invalidate(ctx, target.path)
                            okCount++
                        } else {
                            failCount++
                        }
                    } catch (_: Throwable) {
                        failCount++
                    }
                }
                okCount to failCount
            }
            val targetPaths = targets.map { it.path }.toSet()
            val stillThere = targets.filter { File(it.path).exists() }.map { it.path }.toSet()
            songs = songs.filter { it.path !in targetPaths || it.path in stillThere }
            if (failed > 0) {
                notice = "有 $failed 个文件无法删除，请检查存储权限或文件是否被占用"
            }
        }
    }

    fun close() {
        scope.cancel()
    }

    private fun sortSongs(list: MutableList<Song>) {
        try {
            val collator = Collator.getInstance(Locale.CHINA)
            list.sortWith { a, b ->
                val ta = a.title?.trim().orEmpty().ifEmpty { File(a.path).name }
                val tb = b.title?.trim().orEmpty().ifEmpty { File(b.path).name }
                collator.compare(ta, tb)
            }
        } catch (_: Throwable) {
            list.sortBy { it.title?.lowercase(Locale.ROOT) ?: "" }
        }
    }
}

@Composable
fun HomeScreen(
    state: HomeState,
    permissionVersion: Int,
    scanRevision: Int,
    onOpenEditor: (Song) -> Unit,
    onOpenAbout: () -> Unit,
    onSearchModeChange: (Boolean) -> Unit = {},
    onSelectionModeChange: (Boolean) -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var searchMode by remember { mutableStateOf(false) }
    var searchState by remember { mutableStateOf(TextFieldState()) }
    val query = searchState.text.toString()
    val focusRequester = remember { FocusRequester() }
    var tab by remember { mutableIntStateOf(0) }
    var localHistory by remember { mutableStateOf(Prefs.localSearchHistory(context)) }

    var selectionMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }

    var menuSong by remember { mutableStateOf<Song?>(null) }
    var renameTarget by remember { mutableStateOf<Song?>(null) }
    var renameState by remember { mutableStateOf(TextFieldState()) }
    var deleteTargets by remember { mutableStateOf<List<Song>?>(null) }
    var deletingPaths by remember { mutableStateOf(setOf<String>()) }
    var propsText by remember { mutableStateOf<String?>(null) }

    var batchProgress by remember { mutableStateOf<BatchProgress?>(null) }
    var batchRunning by remember { mutableStateOf(false) }

    var quote by remember { mutableStateOf(DailyQuoteRepository.cached(context)) }

    LaunchedEffect(Unit) {
        state.attach(context)
        state.ensureLoaded()
        quote = DailyQuoteRepository.load(context)
    }
    LaunchedEffect(permissionVersion) { state.onPermissionVersion(permissionVersion) }
    LaunchedEffect(scanRevision) { state.onScanConfigVersion(scanRevision) }
    LaunchedEffect(searchMode) { onSearchModeChange(searchMode) }
    LaunchedEffect(selectionMode) { onSelectionModeChange(selectionMode) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            onSearchModeChange(false)
            onSelectionModeChange(false)
        }
    }
    LaunchedEffect(searchMode) {
        if (searchMode) {
            delay(260)
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        } else {
            keyboard?.hide()
        }
    }

    val pull = remember { mutableFloatStateOf(0f) }
    val thresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    val pullConnection = remember(state) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && !state.scanning && !searchMode && !selectionMode) {
                    pull.floatValue = (pull.floatValue + available.y * 0.45f).coerceIn(0f, thresholdPx * 1.4f)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pull.floatValue >= thresholdPx && !state.scanning) {
                    state.refresh()
                }
                pull.floatValue = 0f
                return Velocity.Zero
            }
        }
    }

    fun exitSearch() {
        val q = searchState.text.toString().trim()
        if (q.isNotEmpty()) {
            Prefs.addLocalSearchHistory(context, q)
            localHistory = Prefs.localSearchHistory(context)
        }
        searchState = TextFieldState()
        searchMode = false
    }

    androidx.activity.compose.BackHandler(enabled = searchMode) { exitSearch() }

    fun toggleSelected(path: String) {
        selected = if (path in selected) selected - path else selected + path
    }

    fun enterSelection(song: Song) {
        selectionMode = true
        searchMode = false
        selected = setOf(song.path)
    }

    fun startDeleteAnimation(targets: List<Song>) {
        if (targets.isEmpty() || deletingPaths.isNotEmpty()) return
        deletingPaths = targets.map { it.path }.toSet()
        scope.launch {
            // 等待条目旋转飞向右上角并淡出，再短暂停留后移除文件，让剩余条目回弹补齐队列
            delay(900)
            state.deleteSongs(context, targets)
            deletingPaths = emptySet()
            selected = emptySet()
        }
    }

    val displayed = remember(state.songs, query, tab, searchMode) {
        val q = query.trim()
        val base = state.songs.filter { song ->
            if (searchMode) return@filter true
            val ext = song.path.substringAfterLast('.', "").lowercase(Locale.ROOT)
            when (tab) {
                1 -> ext == "mp3"
                2 -> ext == "flac"
                3 -> ext != "mp3" && ext != "flac"
                else -> true
            }
        }
        if (q.isEmpty()) {
            base
        } else {
            base.mapNotNull { song ->
                val fileName = File(song.path).name
                val score = FuzzyMatch.score(q, song.title, song.artist, song.album, fileName)
                if (score > 0) song to score else null
            }.sortedByDescending { it.second }.map { it.first }
        }
    }

    // 进入/退出多选时：先让旧顶栏向上抛出、虚化淡出，完全消失后下方内容再随高度回弹归位
    var headerStage by remember { mutableIntStateOf(if (selectionMode) 1 else 0) }
    val headerExit = remember { Animatable(0f) }
    val headerEnter = remember { Animatable(1f) }
    var headerJob by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(selectionMode) {
        val target = if (selectionMode) 1 else 0
        headerJob?.cancel()
        if (headerStage == target) {
            if (headerExit.value > 0f) {
                headerJob = scope.launch {
                    headerExit.animateTo(0f, tween(140, easing = FastOutSlowInEasing))
                }
            }
        } else {
            headerJob = scope.launch {
                headerExit.snapTo(headerExit.value)
                headerExit.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                headerStage = target
                headerExit.snapTo(0f)
                headerEnter.snapTo(0f)
                headerEnter.animateTo(1f, spring(dampingRatio = 0.64f, stiffness = 420f))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(pullConnection)
            .statusBarsPadding()
            .padding(horizontal = 18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = 360f,
                        visibilityThreshold = IntSize(1, 1),
                    ),
                ),
        ) {
            if (headerStage == 1 && !searchMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .headerMotion(headerExit.value, headerEnter.value)
                        .padding(top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconAction(
                        onClick = {
                            selectionMode = false
                            selected = emptySet()
                        },
                        icon = MiuixIcons.Symbol.CloseSmall.toImageVector(),
                        contentDescription = "退出多选",
                        size = 42.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "已选 ${selected.size} 首",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    AnimatedContent(
                        targetState = deletingPaths.isNotEmpty(),
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f))) togetherWith
                                (fadeOut(tween(130)) + scaleOut(targetScale = 0.82f, animationSpec = tween(130)))
                        },
                        label = "selectionTrashMorph",
                    ) { deleting ->
                        if (deleting) {
                            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.DeleteFill.toImageVector(),
                                    contentDescription = "正在删除",
                                    modifier = Modifier.size(24.dp),
                                    tint = colors.onBackgroundVariant,
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.primary.copy(alpha = 0.14f))
                                    .clickable {
                                        selected = if (selected.size == displayed.size && displayed.isNotEmpty()) emptySet() else displayed.map { it.path }.toSet()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (selected.size == displayed.size && displayed.isNotEmpty()) "取消全选" else "全选",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }
            } else if (headerStage == 0) {
                AnimatedContent(
                    targetState = searchMode,
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.86f, animationSpec = tween(300))) togetherWith
                            fadeOut(tween(150)) using SizeTransform(clip = false)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .headerMotion(headerExit.value, headerEnter.value),
                    label = "homeSearchMorph",
                ) { searching ->
                if (!searching) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = quote?.text?.takeIf { it.isNotBlank() } ?: "每日一言",
                                fontSize = 23.sp,
                                lineHeight = 29.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = quote?.from?.takeIf { it.isNotBlank() }?.let { "— $it" } ?: "本地音乐 · ${state.songs.size} 首",
                                fontSize = 12.sp,
                                color = colors.onBackgroundVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        AnimatedContent(
                            targetState = deletingPaths.isNotEmpty(),
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f))) togetherWith
                                    (fadeOut(tween(130)) + scaleOut(targetScale = 0.82f, animationSpec = tween(130)))
                            },
                            label = "homeHeaderTrashMorph",
                        ) { deleting ->
                            if (deleting) {
                                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = MiuixIcons.Symbol.DeleteFill.toImageVector(),
                                        contentDescription = "正在删除",
                                        modifier = Modifier.size(24.dp),
                                        tint = colors.onBackgroundVariant,
                                    )
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassIconAction(
                                        onClick = { searchMode = true },
                                        icon = MiuixIcons.Symbol.Search.toImageVector(),
                                        contentDescription = "搜索",
                                        size = 42.dp,
                                    )
                                    if (Prefs.alwaysShowBatch(context)) {
                                        Spacer(Modifier.width(8.dp))
                                        GlassIconAction(
                                            onClick = {
                                                selectionMode = true
                                                selected = emptySet()
                                            },
                                            icon = MiuixIcons.Symbol.CheckCircleFill.toImageVector(),
                                            contentDescription = "批量选择",
                                            size = 42.dp,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    GlassIconAction(
                                        onClick = onOpenAbout,
                                        icon = MiuixIcons.Symbol.Info.toImageVector(),
                                        contentDescription = "关于本应用",
                                        size = 42.dp,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassIconAction(
                            onClick = { exitSearch() },
                            icon = MiuixIcons.Symbol.Back.toImageVector(),
                            contentDescription = "退出搜索",
                            size = 42.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        HyperTextField(
                            state = searchState,
                            label = "搜索歌曲、歌手或专辑",
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { searchState.setTextAndPlaceCursorAtEnd("") },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Symbol.CloseSmall.toImageVector(),
                                            contentDescription = "清空搜索",
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(colors.onSurface.copy(alpha = 0.08f))
                                                .padding(3.dp),
                                            tint = colors.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester),
                        )
                    }
                }                }
                AnimatedVisibility(
                    visible = !searchMode,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(120)) + shrinkVertically(
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 400f),
                        shrinkTowards = Alignment.Top,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .headerMotion(headerExit.value, headerEnter.value),
                    ) {
                        SegmentedControl(
                            tabs = listOf("全部", "MP3", "FLAC", "其他"),
                            selected = tab,
                            onSelect = { tab = it },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when {
                    searchMode && query.isNotBlank() -> "找到 ${displayed.size} 首"
                    searchMode -> "共 ${state.songs.size} 首 · 输入关键词开始搜索"
                    state.scanning && state.songs.isEmpty() -> "正在扫描本地音乐…"
                    state.scanning -> "正在刷新音乐库…"
                    else -> "共 ${displayed.size} 首"
                },
                fontSize = 12.sp,
                color = colors.onBackgroundVariant,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            if (!searchMode && state.filtered > 0) {
                Text(
                    text = "已过滤 ${state.filtered} 个短音频",
                    fontSize = 11.sp,
                    color = colors.onBackgroundVariant.copy(alpha = 0.8f),
                )
            }
        }

        if (!searchMode && !selectionMode && (pull.floatValue > 0.5f || state.scanning)) {
            val pullProgress = (pull.floatValue / thresholdPx).coerceIn(0f, 1.4f)
            val armed = pull.floatValue >= thresholdPx
            val density = LocalDensity.current
            val indicatorHeight = if (state.scanning) {
                30.dp
            } else {
                with(density) {
                    (pull.floatValue * 0.78f).coerceAtMost(thresholdPx * 1.16f).toDp()
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(indicatorHeight),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 3.dp, bottom = 3.dp)
                        .graphicsLayer {
                            val appear = if (state.scanning) 1f else (pullProgress * 2.4f).coerceIn(0f, 1f)
                            val scale = if (state.scanning) 1f else 0.68f + pullProgress.coerceAtMost(1.05f) * 0.44f
                            alpha = appear
                            scaleX = scale
                            scaleY = scale
                            translationY = if (state.scanning) {
                                0f
                            } else {
                                -24.dp.toPx() * (1f - appear) - (1f - pullProgress.coerceIn(0f, 1f)) * 8.dp.toPx()
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.scanning) {
                        LoadingDots(color = colors.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("正在刷新音乐库…", fontSize = 12.sp, color = colors.onBackgroundVariant)
                    } else {
                        Text(
                            text = if (armed) "松开刷新" else "下拉刷新",
                            fontSize = 12.sp,
                            fontWeight = if (armed) FontWeight.Bold else FontWeight.Medium,
                            color = if (armed) colors.primary else colors.onBackgroundVariant,
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            LazyColumn(
                state = rememberLazyListState(),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        val h = size.height.coerceAtLeast(1f)
                        val topEnd = (24.dp.toPx() / h).coerceIn(0f, 0.2f)
                        val bottomStart = (1f - 40.dp.toPx() / h).coerceIn(topEnd, 1f)
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                topEnd to Color.Black,
                                bottomStart to Color.Black,
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
                contentPadding = PaddingValues(top = 8.dp, bottom = 44.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (searchMode && query.isBlank() && localHistory.isNotEmpty()) {
                    item(key = "search_history") {
                        Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
                            Text(
                                text = "最近搜索",
                                fontSize = 11.sp,
                                color = colors.onBackgroundVariant,
                                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(localHistory) { word ->
                                    HistoryChip(text = word, onClick = {
                                        searchState.setTextAndPlaceCursorAtEnd(word)
                                    })
                                }
                            }
                        }
                    }
                }
                when {
                    state.scanning && state.songs.isEmpty() -> {
                        item(key = "scanning") {
                            Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                                LoadingDots(color = colors.primary)
                            }
                        }
                    }
                    state.songs.isEmpty() -> {
                        item(key = "empty") {
                            EmptyState(
                                icon = MiuixIcons.Symbol.Music.toImageVector(),
                                title = tr(if (state.scannedOnce) "没有找到本地音乐" else "准备扫描本地音乐"),
                                subtitle = "支持 MP3、FLAC 等常见格式。若已有本地音频，请确认已授予音频读取权限。",
                                actionLabel = if (state.scanning) null else "重新扫描",
                                onAction = if (state.scanning) null else ({ state.refresh() }),
                            )
                        }
                    }
                    displayed.isEmpty() -> {
                        item(key = "no_match") {
                            EmptyState(
                                icon = MiuixIcons.Symbol.Search.toImageVector(),
                                title = tr("没有匹配的歌曲"),
                                subtitle = if (searchMode) "换个关键词试试。" else "切换到其他格式分类看看。",
                            )
                        }
                    }
                    else -> {
                        items(displayed, key = { it.path }) { song ->
                            SongCard(
                                song = song,
                                selectionMode = selectionMode,
                                selected = song.path in selected,
                                onClick = {
                                    if (selectionMode) toggleSelected(song.path) else onOpenEditor(song)
                                },
                                onLongClick = {
                                    if (!state.scanning) {
                                        if (!selectionMode) enterSelection(song) else toggleSelected(song.path)
                                    }
                                },
                                onMenu = { menuSong = song },
                                deleting = song.path in deletingPaths,
                                modifier = Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = 0.56f,
                                        stiffness = 480f,
                                        visibilityThreshold = IntOffset(1, 1),
                                    ),
                                ),
                            )
                        }
                    }
                }
            }

            SelectionActionBar(
                visible = selectionMode && !searchMode && deletingPaths.isEmpty(),
                modifiable = selected.isNotEmpty() && !batchRunning,
                onDelete = { deleteTargets = state.songs.filter { it.path in selected } },
                onAutoMatch = {
                    val targets = state.songs.filter { it.path in selected }
                    if (targets.isNotEmpty()) {
                        batchRunning = true
                        scope.launch {
                            val result = BatchMatcher.run(context, targets) { p -> batchProgress = p }
                            batchProgress = null
                            batchRunning = false
                            selected = emptySet()
                            state.refresh()
                            state.showNotice("自动匹配完成：成功 ${result.success} 首，失败 ${result.failed} 首，未找到 ${result.skipped} 首")
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    FrostedSheetDialog(
        show = menuSong != null,
        onDismissRequest = { menuSong = null },
        title = tr(menuSong?.title?.takeIf { it.isNotBlank() } ?: "歌曲操作"),
        summary = tr(menuSong?.let { "${it.artist.ifBlank { "未知歌手" }} · ${it.album.ifBlank { "未知专辑" }}" }),
    ) {
        val target = menuSong
        if (target != null) {
            SheetActionButton(
                text = tr("编辑标签"),
                primary = true,
                onClick = { menuSong = null; onOpenEditor(target) },
            )
            SheetActionButton(
                text = tr(if (LocalAudioPlayer.isPlaying(target.path)) "暂停播放" else "播放音乐"),
                onClick = {
                    menuSong = null
                    val playing = LocalAudioPlayer.toggle(context, target.path)
                    state.showNotice(if (playing) "正在播放：${target.title.ifBlank { File(target.path).name }}" else "已停止播放")
                },
            )
            SheetActionButton(
                text = tr("重命名文件"),
                onClick = {
                    menuSong = null
                    renameState = TextFieldState(File(target.path).name)
                    renameTarget = target
                },
            )
            SheetActionButton(
                text = tr("删除文件"),
                destructive = true,
                onClick = { menuSong = null; deleteTargets = listOf(target) },
            )
            SheetActionButton(
                text = tr("分享"),
                onClick = {
                    menuSong = null
                    SongActions.share(context, target)?.let { state.showNotice(it) }
                },
            )
            SheetActionButton(
                text = tr("属性"),
                onClick = { menuSong = null; propsText = SongActions.properties(context, target, false) },
            )
            SheetActionButton(
                text = tr("属性（媒体库）"),
                onClick = { menuSong = null; propsText = SongActions.properties(context, target, true) },
            )
            SheetActionButton(
                text = tr("多选"),
                onClick = { menuSong = null; enterSelection(target) },
            )
            SheetActionButton(
                text = tr("取消"),
                onClick = { menuSong = null },
            )
        }
    }

    GlassDialog(
        onDismissRequest = { renameTarget = null },
        show = renameTarget != null,
        backdrop = LocalPageBackdrop.current,
        title = tr("重命名文件"),
        summary = tr("仅修改文件名，保持所在目录不变；不填写扩展名时自动沿用原扩展名。"),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HyperTextField(state = renameState, label = "新的文件名")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassDialogButton(
                        onClick = { renameTarget = null },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Normal,
                    ) { Text("取消", fontSize = 14.sp) }
                    GlassDialogButton(
                        onClick = {
                            val target = renameTarget ?: return@GlassDialogButton
                            val newName = renameState.text.toString()
                            val (newPath, err) = SongActions.rename(target, newName)
                            renameTarget = null
                            if (newPath == null) {
                                state.showNotice(err ?: "重命名失败")
                            } else {
                                LocalCoverStore.invalidate(context, target.path)
                                state.updateSongPath(target.path, newPath)
                                MediaScannerConnection.scanFile(context, arrayOf(target.path, newPath), null, null)
                                state.refresh()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("确定", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        },
    )

    GlassDialog(
        onDismissRequest = { deleteTargets = null },
        show = deleteTargets != null,
        backdrop = LocalPageBackdrop.current,
        title = tr(if ((deleteTargets?.size ?: 0) > 1) "批量删除本地文件" else "删除本地音乐"),
        summary = deleteTargets?.let { list ->
            if (list.size > 1) "将删除已选中的 ${list.size} 个音频文件，操作无法撤销。"
            else "${list.firstOrNull()?.title?.ifBlank { File(list.firstOrNull()?.path ?: "").name } ?: ""}\n仅移除手机中的音频文件，操作无法撤销。"
        },
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassDialogButton(
                    onClick = { deleteTargets = null },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("取消", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                GlassDialogButton(
                    onClick = {
                        val targets = deleteTargets ?: emptyList()
                        deleteTargets = null
                        startDeleteAnimation(targets)
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Destructive,
                ) { Text("删除", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        },
    )

    GlassDialog(
        onDismissRequest = { propsText = null },
        show = propsText != null,
        backdrop = LocalPageBackdrop.current,
        title = tr("歌曲属性"),
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = propsText ?: "",
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = colors.onSurface,
                )
            }
            Spacer(Modifier.height(10.dp))
            GlassDialogButton(
                onClick = { propsText = null },
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) { Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        },
    )

    GlassDialog(
        onDismissRequest = { },
        show = batchProgress != null,
        backdrop = LocalPageBackdrop.current,
        title = tr("正在自动匹配歌曲与封面"),
        summary = batchProgress?.let { p ->
            "进度 ${p.done} / ${p.total}\n成功 ${p.success} 首 · 失败 ${p.failed} 首\n${p.current}"
        },
        content = {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Center) {
                LoadingDots(color = colors.primary)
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
/** 顶栏显隐时的抛出、虚化与回弹入场动效。 */
private fun Modifier.headerMotion(exit: Float, enter: Float): Modifier = this
    .blur((10f * exit.coerceIn(0f, 1f)).dp, BlurredEdgeTreatment.Unbounded)
    .graphicsLayer {
        val e = exit.coerceIn(0f, 1f)
        val i = enter.coerceIn(0f, 1.05f)
        val settle = i.coerceIn(0f, 1f)
        alpha = ((1f - e) * settle).coerceIn(0f, 1f)
        translationY = -30.dp.toPx() * e - 12.dp.toPx() * (1f - i)
        val s = (1f - 0.05f * e) * (0.96f + 0.04f * i)
        scaleX = s
        scaleY = s
        transformOrigin = TransformOrigin(0.5f, 0f)
    }

@Composable
private fun SelectionActionBar(
    visible: Boolean,
    modifiable: Boolean,
    onDelete: () -> Unit,
    onAutoMatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
            ) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f)),
            exit = fadeOut(tween(130)) + slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = tween(150),
            ) + scaleOut(targetScale = 0.9f, animationSpec = tween(130)),
        ) {
            Row(
                modifier = Modifier
                    .padding(bottom = 8.dp, start = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BurstPillButton(
                    text = "删除本地文件",
                    tint = colors.error,
                    enabled = modifiable,
                    onClick = onDelete,
                )
                BurstPillButton(
                    text = "自动匹配封面",
                    tint = colors.primary,
                    enabled = modifiable,
                    onClick = onAutoMatch,
                )
            }
        }
    }
}

/**
 * 带按压回弹与星屑水花飞溅的多选操作按钮：
 * 按下先轻微缩小，松手回弹放大；点击时从按钮中心（“肚子”）涌出细小水珠与四角星屑，再散开虚化。
 */
@Composable
private fun BurstPillButton(
    text: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    var pressJob by remember { mutableStateOf<Job?>(null) }
    val density = LocalDensity.current
    val particles = remember {
        val list = ArrayList<BurstParticle>(18)
        // 水珠：从中心向上扇形喷出，落点带一点重力下坠
        for (i in 0 until 12) {
            val t = if (12 > 1) i / 11f else 0.5f
            val angleDeg = -168f + t * 156f + ((i * 37) % 11 - 5) * 1.8f
            val travel = 36f + ((i * 53) % 7) * 4.2f
            list.add(
                BurstParticle(
                    angle = Math.toRadians(angleDeg.toDouble()).toFloat(),
                    travelDp = travel,
                    sizeDp = 2.3f + (i % 4) * 0.7f,
                    star = false,
                    spin = 0f,
                    delay = (i % 4) * 0.03f,
                ),
            )
        }
        // 四角星屑：从“肚子”里冒出来，边转边散
        for (i in 0 until 5) {
            val t = if (5 > 1) i / 4f else 0.5f
            val angleDeg = -150f + t * 120f + (i - 2) * 4f
            list.add(
                BurstParticle(
                    angle = Math.toRadians(angleDeg.toDouble()).toFloat(),
                    travelDp = 40f + (i % 3) * 8f,
                    sizeDp = 4.4f + (i % 2) * 1.6f,
                    star = true,
                    spin = if (i % 2 == 0) 1f else -1f,
                    delay = 0.04f + i * 0.02f,
                ),
            )
        }
        list
    }

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    transformOrigin = TransformOrigin.Center
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        pressJob?.cancel()
                        pressJob = scope.launch {
                            scale.animateTo(0.88f, spring(dampingRatio = 0.62f, stiffness = 880f))
                        }
                        val up = waitForUpOrCancellation(PointerEventPass.Initial)
                        pressJob?.cancel()
                        pressJob = scope.launch {
                            if (up != null) {
                                scale.animateTo(1f, spring(dampingRatio = 0.30f, stiffness = 430f))
                            } else {
                                scale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 520f))
                            }
                        }
                    }
                },
        ) {
            GlassPillButton(
                onClick = {
                    scope.launch {
                        burst.snapTo(0f)
                        burst.animateTo(1f, tween(640, easing = FastOutSlowInEasing))
                    }
                    onClick()
                },
                enabled = enabled,
                tint = tint,
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.height(44.dp),
            ) {
                Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
        Canvas(Modifier.matchParentSize()) {
            val p = burst.value
            if (p <= 0f || p >= 1f) return@Canvas
            val cx = size.width / 2f
            val cy = size.height / 2f
            val base = 38.dp.toPx()
            // 中心水圈：像杯口涌出的涟漪，向外扩散淡去
            val ripple = p.coerceIn(0f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = (1f - ripple) * 0.34f),
                radius = (8f + ripple * 28f).dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = (1.6f * (1f - ripple * 0.5f)).dp.toPx()),
            )
            particles.forEach { particle ->
                val local = ((p - particle.delay) / (1f - particle.delay)).coerceIn(0f, 1f)
                if (local <= 0f) return@forEach
                val ease = 1f - (1f - local) * (1f - local)
                val dist = base * (particle.travelDp / 48f) * ease
                val px = cx + kotlin.math.cos(particle.angle) * dist
                val py = cy + kotlin.math.sin(particle.angle) * dist + (local * local) * 10.dp.toPx()
                val fade = (1f - local).coerceIn(0f, 1f)
                val particleColor = if (particle.star) {
                    tint.copy(alpha = 0.95f).let { c ->
                        // 星屑更亮，像被点亮的星
                        lerp(c, Color.White, 0.62f)
                    }
                } else {
                    Color.White.copy(alpha = 0.9f)
                }
                val r = particle.sizeDp.dp.toPx() * (0.7f + 0.5f * (1f - local))
                if (particle.star) {
                    drawSparkle(
                        center = Offset(px, py),
                        radius = r * 1.5f,
                        rotation = particle.spin * local * 110f,
                        color = particleColor.copy(alpha = fade),
                    )
                } else {
                    drawCircle(
                        color = particleColor.copy(alpha = fade * 0.85f),
                        radius = r,
                        center = Offset(px, py),
                    )
                }
            }
        }
    }
}

private data class BurstParticle(
    val angle: Float,
    val travelDp: Float,
    val sizeDp: Float,
    val star: Boolean,
    val spin: Float,
    val delay: Float,
)

private fun DrawScope.drawSparkle(center: Offset, radius: Float, rotation: Float, color: Color) {
    val inner = radius * 0.30f
    val path = Path()
    for (i in 0 until 8) {
        val a = Math.toRadians((rotation + i * 45f).toDouble()).toFloat()
        val r = if (i % 2 == 0) radius else inner
        val x = center.x + kotlin.math.cos(a) * r
        val y = center.y + kotlin.math.sin(a) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

@Composable
private fun SongCard(
    song: Song,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenu: () -> Unit,
    deleting: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.982f else 1f,
        animationSpec = tween(90),
        label = "songCardScale",
    )
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val deleteProgress = remember { Animatable(0f) }
    var cardCenter by remember { mutableStateOf(Offset.Zero) }
    val checkScale = remember { Animatable(1f) }
    LaunchedEffect(deleting) {
        if (deleting) {
            deleteProgress.snapTo(0f)
            delay(50)
            deleteProgress.animateTo(1f, tween(640, easing = FastOutSlowInEasing))
        } else {
            deleteProgress.snapTo(0f)
        }
    }
    LaunchedEffect(selected, selectionMode) {
        if (selected && selectionMode) {
            checkScale.snapTo(0.62f)
            checkScale.animateTo(1f, spring(dampingRatio = 0.30f, stiffness = 520f))
        } else {
            checkScale.snapTo(1f)
        }
    }
    val cover = rememberLocalCover(song.path, 160)
    val ext = song.path.substringAfterLast('.', "").uppercase().ifBlank { "AUDIO" }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val origin = coords.localToWindow(Offset.Zero)
                cardCenter = origin + Offset(coords.size.width / 2f, coords.size.height / 2f)
            }
            .graphicsLayer {
                val p = deleteProgress.value
                val shrink = 1f - 0.46f * p
                scaleX = scale * shrink
                scaleY = scale * shrink
                rotationZ = 34f * p
                if (p > 0f) {
                    val targetX = screenWidthPx - 30.dp.toPx()
                    val targetY = 62.dp.toPx()
                    translationX = (targetX - cardCenter.x) * p
                    translationY = (targetY - cardCenter.y) * p
                    alpha = (1f - p * p).coerceIn(0f, 1f)
                }
            }
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (dark) {
                    Brush.linearGradient(
                        listOf(
                            colors.surfaceContainerHigh.copy(alpha = 0.68f),
                            colors.surfaceContainer.copy(alpha = 0.52f),
                        ),
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            colors.surfaceContainerHighest.copy(alpha = 0.86f),
                            colors.surfaceContainer.copy(alpha = 0.74f),
                        ),
                    )
                },
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                brush = Brush.linearGradient(
                    if (selected) listOf(colors.primary, colors.primary.copy(alpha = 0.55f))
                    else listOf(
                        Color.White.copy(alpha = if (dark) 0.14f else 0.45f),
                        Color.White.copy(alpha = if (dark) 0.03f else 0.12f),
                    ),
                ),
                shape = RoundedCornerShape(22.dp),
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(gradientForSong(song.path))),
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
                    modifier = Modifier.size(26.dp),
                    tint = Color.White.copy(alpha = 0.92f),
                )
            }
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (selected) 0.25f else 0.35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.CheckCircleFill.toImageVector(),
                            contentDescription = "已选中",
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer {
                                    scaleX = checkScale.value
                                    scaleY = checkScale.value
                                },
                            tint = Color.White,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title?.takeIf { it.isNotBlank() } ?: File(song.path).name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${song.artist?.takeIf { it.isNotBlank() } ?: "未知歌手"} · ${song.album?.takeIf { it.isNotBlank() } ?: "未知专辑"}",
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = ext,
                    color = if (ext == "FLAC") LocalAccentColor.current else colors.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatDuration(song.duration),
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                if (song.locked) {
                    Spacer(Modifier.width(8.dp))
                    StatusPill(text = "加密", color = colors.error)
                }
                if (LocalAudioPlayer.isPlaying(song.path)) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = MiuixIcons.Symbol.PauseFill.toImageVector(),
                        contentDescription = "播放中",
                        modifier = Modifier.size(13.dp),
                        tint = colors.primary,
                    )
                }
            }
        }
        if (!selectionMode) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMenu),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIcons.Symbol.More.toImageVector(),
                    contentDescription = "更多操作",
                    modifier = Modifier.size(19.dp),
                    tint = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun HomeSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(5) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShimmerBox(Modifier.size(58.dp), RoundedCornerShape(14.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    ShimmerBox(Modifier.fillMaxWidth(0.55f).height(15.dp))
                    Spacer(Modifier.height(8.dp))
                    ShimmerBox(Modifier.fillMaxWidth(0.4f).height(11.dp))
                    Spacer(Modifier.height(8.dp))
                    ShimmerBox(Modifier.width(64.dp).height(16.dp), RoundedCornerShape(50))
                }
            }
        }
    }
}
