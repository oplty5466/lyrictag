package com.xjcheng.musictageditor.glass.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.xjcheng.musictageditor.glass.Prefs
import com.xjcheng.musictageditor.glass.data.Song
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.sqrt
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.HomeButton
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private sealed class AppPage {
    data class Editor(val song: Song) : AppPage()
    data class Web(val request: WebPageRequest) : AppPage()
    data class SettingsSub(val id: String) : AppPage()
    object About : AppPage()
}

private data class PageEntry(
    val id: Int,
    val page: AppPage,
    val origin: Offset?,
)

@Composable
fun LyricTagApp(activity: ComponentActivity) {
    val context = LocalContext.current
    remember { I18n.init(context) }
    val appLang = I18n.current.value
    var languagePref by remember { mutableStateOf(Prefs.language(context).ifBlank { appLang.code }) }
    var accepted by remember { mutableStateOf(Prefs.agreementAccepted(context)) }
    var themeMode by remember { mutableIntStateOf(Prefs.themeMode(context)) }
    var primaryIndex by remember { mutableIntStateOf(Prefs.primaryColor(context)) }
    var accentIndex by remember { mutableIntStateOf(Prefs.accentColor(context)) }

    var permissionVersion by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissionVersion++ }
    LaunchedEffect(accepted) {
        if (!accepted) return@LaunchedEffect
        val needed = ArrayList<String>()
        if (Build.VERSION.SDK_INT >= 33) {
            if (context.checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.READ_MEDIA_AUDIO)
            }
        } else if (context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (needed.isNotEmpty()) permissionLauncher.launch(needed.toTypedArray())
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (appLang == AppLang.AR) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
    LyricTagAppTheme(
        themeMode = themeMode,
        primaryIndex = primaryIndex,
        accentIndex = accentIndex,
    ) {
        HyperBackground {
            if (!accepted) {
                AgreementScreen(
                    onAgree = {
                        Prefs.setAgreementAccepted(context, true)
                        accepted = true
                    },
                    onDecline = { activity.finish() },
                )
            } else {
                RootScaffold(
                    permissionVersion = permissionVersion,
                    themeMode = themeMode,
                    onThemeModeChange = {
                        Prefs.setThemeMode(context, it)
                        themeMode = it
                    },
                    primaryIndex = primaryIndex,
                    onPrimaryIndexChange = {
                        Prefs.setPrimaryColor(context, it)
                        primaryIndex = it
                    },
                    accentIndex = accentIndex,
                    onAccentIndexChange = {
                        Prefs.setAccentColor(context, it)
                        accentIndex = it
                    },
                    languagePref = languagePref,
                    onLanguageChange = { code ->
                        I18n.setLanguage(context, code)
                        languagePref = code
                    },
                )
            }
        }
    }
    }
}

@Composable
private fun RootScaffold(
    permissionVersion: Int,
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit,
    primaryIndex: Int,
    onPrimaryIndexChange: (Int) -> Unit,
    accentIndex: Int,
    onAccentIndexChange: (Int) -> Unit,
    languagePref: String,
    onLanguageChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val rootDark = LocalHyperDark.current
    var section by remember { mutableIntStateOf(0) }
    var scanRevision by remember { mutableIntStateOf(0) }
    var tabRevision by remember { mutableIntStateOf(0) }
    val homeState = remember { HomeState() }
    val downloadState = remember { DownloadState() }
    val pageBackdrop = rememberLayerBackdrop()
    val settingsListState = rememberLazyListState()
    var homeSearchActive by remember { mutableStateOf(false) }
    var homeSelectionActive by remember { mutableStateOf(false) }

    // 页面栈：底层主页/页签始终保留在组合中，新页面以圆形蒙版覆盖在上方，返回时保留所有页面状态。
    val pages = remember { mutableStateListOf<PageEntry>() }
    var pageSeq by remember { mutableIntStateOf(0) }
    var closingId by remember { mutableIntStateOf(-1) }
    var lastPress by remember { mutableStateOf<Offset?>(null) }

    fun push(page: AppPage) {
        pageSeq += 1
        pages.add(PageEntry(pageSeq, page, lastPress))
    }

    fun requestClose(id: Int) {
        if (closingId == -1) closingId = id
    }

    DisposableEffect(Unit) {
        onDispose {
            homeState.close()
            downloadState.close()
        }
    }

    BackHandler(enabled = pages.isNotEmpty() && closingId == -1) {
        requestClose(pages.last().id)
    }

    // 根 Scaffold 负责承载磨砂玻璃弹窗；内容层单独交给 pageBackdrop 采样
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { rootPadding: PaddingValues ->
        CompositionLocalProvider(LocalPageBackdrop provides pageBackdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(rootPadding)
                    .layerBackdrop(pageBackdrop)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Press) {
                                    event.changes.firstOrNull()?.let { lastPress = it.position }
                                }
                            }
                        }
                    },
            ) {
                MainTabs(
                    section = section,
                    onSectionChange = { newSection ->
                        if (section == 1 && newSection != 1) downloadState.onLeave()
                        section = newSection
                    },
                    searchActive = section == 0 && homeSearchActive,
                    selectionActive = section == 0 && homeSelectionActive,
                    onHomeSearchModeChange = { homeSearchActive = it },
                    onHomeSelectionModeChange = { homeSelectionActive = it },
                    permissionVersion = permissionVersion,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    primaryIndex = primaryIndex,
                    onPrimaryIndexChange = onPrimaryIndexChange,
                    accentIndex = accentIndex,
                    onAccentIndexChange = onAccentIndexChange,
                    languagePref = languagePref,
                    onLanguageChange = onLanguageChange,
                    homeState = homeState,
                    downloadState = downloadState,
                    onOpenEditor = { push(AppPage.Editor(it)) },
                    onOpenAbout = { push(AppPage.About) },
                    onOpenLegal = { push(AppPage.Web(WebPageRequest(LegalCenter.url(context, null, rootDark), "用户协议与隐私政策"))) },
                    onOpenWeb = { push(AppPage.Web(it)) },
                    onOpenSettingsPage = { push(AppPage.SettingsSub(it)) },
                    settingsListState = settingsListState,
                    scanRevision = scanRevision,
                    onScanConfigChanged = { scanRevision++ },
                    tabRevision = tabRevision,
                    onTabOrderChanged = { tabRevision++ },
                )

                pages.forEach { entry ->
                    key(entry.id) {
                        RevealPage(
                            origin = entry.origin,
                            closing = closingId == entry.id,
                            onClosed = {
                                pages.removeAll { it.id == entry.id }
                                if (closingId == entry.id) closingId = -1
                            },
                        ) {
                            when (val page = entry.page) {
                                is AppPage.Editor -> EditorScreen(
                                    song = page.song,
                                    onBack = { requestClose(entry.id) },
                                    onSaved = { title, artist, album ->
                                        homeState.updateSongMeta(page.song.path, title, artist, album)
                                        requestClose(entry.id)
                                    },
                                    onDeleted = {
                                        homeState.deleteSongs(context, listOf(page.song))
                                        requestClose(entry.id)
                                    },
                                )
                                is AppPage.Web -> WebPageScreen(
                                    request = page.request,
                                    onBack = { requestClose(entry.id) },
                                )
                                is AppPage.SettingsSub -> FeedbackScreen(mode = "normal", onBack = { requestClose(entry.id) })
                                AppPage.About -> AboutScreen(
                                    onBack = { requestClose(entry.id) },
                                    onOpenLegal = {
                                        push(AppPage.Web(WebPageRequest(LegalCenter.url(context, null, rootDark), "用户协议与隐私政策")))
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 从按钮按下位置向外扩散的圆形蒙版过渡。
 * 打开时直接显示真实内容，关闭时蒙版反向收缩，露出下层已缓存的页面。
 */
@Composable
private fun RevealPage(
    origin: Offset?,
    closing: Boolean,
    onClosed: () -> Unit,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(closing) {
        if (closing && !finished) {
            try {
                progress.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
            } finally {
                finished = true
                onClosed()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                val p = progress.value.coerceIn(0f, 1f)
                if (p >= 0.999f) {
                    drawContent()
                } else if (p > 0f) {
                    val c = origin ?: Offset(size.width / 2f, size.height / 2f)
                    val dx = max(c.x, size.width - c.x)
                    val dy = max(c.y, size.height - c.y)
                    val radius = sqrt(dx * dx + dy * dy) * p
                    val path = Path().apply {
                        addOval(Rect(c.x - radius, c.y - radius, c.x + radius, c.y + radius))
                    }
                    clipPath(path) { this@drawWithContent.drawContent() }
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f * (1f - p)),
                        radius = radius,
                        center = c,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            },
    ) {
        HyperBackground {
            content()
        }
    }
}

@Composable
private fun MainTabs(
    section: Int,
    onSectionChange: (Int) -> Unit,
    permissionVersion: Int,
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit,
    primaryIndex: Int,
    onPrimaryIndexChange: (Int) -> Unit,
    accentIndex: Int,
    onAccentIndexChange: (Int) -> Unit,
    languagePref: String,
    onLanguageChange: (String) -> Unit,
    homeState: HomeState,
    downloadState: DownloadState,
    onOpenEditor: (Song) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenWeb: (WebPageRequest) -> Unit,
    onOpenSettingsPage: (String) -> Unit,
    settingsListState: LazyListState,
    scanRevision: Int,
    onScanConfigChanged: () -> Unit,
    tabRevision: Int = 0,
    onTabOrderChanged: () -> Unit = {},
    searchActive: Boolean = false,
    selectionActive: Boolean = false,
    onHomeSearchModeChange: (Boolean) -> Unit = {},
    onHomeSelectionModeChange: (Boolean) -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    val tabStateHolder = rememberSaveableStateHolder()
    val tabOrder = remember(tabRevision) {
        val parsed = Prefs.tabOrder(context).split(",").mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..2 }.distinct().toMutableList()
        for (i in 0..2) if (i !in parsed) parsed.add(i)
        parsed
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = !searchActive && !selectionActive,
                enter = fadeIn(tween(180)) + slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = tween(200),
                ),
                exit = fadeOut(tween(150)) + slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(180),
                ),
            ) {
                GlassNavigationBar(
                items = tabOrder.map { tab ->
                    when (tab) {
                        0 -> GlassNavigationItem(
                            icon = MiuixIcons.Symbol.HomeButton.toImageVector(),
                            label = tr("首页"),
                            contentDescription = "首页",
                        )
                        1 -> GlassNavigationItem(
                            icon = MiuixIcons.Symbol.Download.toImageVector(),
                            label = tr("下载"),
                            contentDescription = "下载",
                        )
                        else -> GlassNavigationItem(
                            icon = MiuixIcons.Symbol.Settings.toImageVector(),
                            label = tr("设置"),
                            contentDescription = "设置",
                        )
                    }
                },
                selectedIndex = tabOrder.indexOf(section).coerceAtLeast(0),
                onSelect = { pos -> tabOrder.getOrNull(pos)?.let(onSectionChange) },
                backdrop = LocalBackdrop.current,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                indicatorColor = colors.primary.copy(alpha = 0.16f),
                indicatorPressedColor = colors.primary.copy(alpha = 0.24f),
                selectedColor = colors.primary,
                    unselectedColor = colors.onSurfaceVariantSummary,
                )
            }
        },
    ) { padding: PaddingValues ->
        // 三个页签始终保留在组合中，切换时只做淡入淡出与轻微位移动画，返回时不重新加载、不丢失滚动位置与搜索状态
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            for (tab in listOf(0, 1, 2)) {
                val active = section == tab
                key(tab) {
                    tabStateHolder.SaveableStateProvider(tab) {
                        val tabAlpha by animateFloatAsState(
                            targetValue = if (active) 1f else 0f,
                            animationSpec = tween(200),
                            label = "tabAlpha$tab",
                        )
                        val tabShift by animateFloatAsState(
                            targetValue = if (active) 0f else 22f,
                            animationSpec = tween(220),
                            label = "tabShift$tab",
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (active) 1f else 0f)
                                .graphicsLayer {
                                    alpha = tabAlpha
                                    translationX = if (tab > section) tabShift else -tabShift
                                }
                                .then(
                                    if (active) {
                                        Modifier
                                    } else {
                                        Modifier.pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                        }
                                    },
                                ),
                        ) {
                            when (tab) {
                                0 -> HomeScreen(
                                    state = homeState,
                                    permissionVersion = permissionVersion,
                                    scanRevision = scanRevision,
                                    onOpenEditor = onOpenEditor,
                                    onOpenAbout = onOpenAbout,
                                    onSearchModeChange = onHomeSearchModeChange,
                                    onSelectionModeChange = onHomeSelectionModeChange,
                                )
                                1 -> DownloadScreen(
                                    state = downloadState,
                                    onOpenWeb = onOpenWeb,
                                )
                                else -> SettingsScreen(
                                    themeMode = themeMode,
                                    onThemeModeChange = onThemeModeChange,
                                    primaryIndex = primaryIndex,
                                    onPrimaryIndexChange = onPrimaryIndexChange,
                                    accentIndex = accentIndex,
                                    onAccentIndexChange = onAccentIndexChange,
                                    onOpenAbout = onOpenAbout,
                                    onOpenLegal = onOpenLegal,
                                    onScanConfigChanged = onScanConfigChanged,
                                    onTabOrderChanged = onTabOrderChanged,
                                    onOpenSubPage = onOpenSettingsPage,
                                    listState = settingsListState,
                                    languageCode = languagePref,
                                    onLanguageChange = onLanguageChange,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
