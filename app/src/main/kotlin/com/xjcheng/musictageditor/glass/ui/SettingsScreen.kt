package com.xjcheng.musictageditor.glass.ui

import android.Manifest
import android.content.ClipData
import android.content.pm.PackageManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.xjcheng.musictageditor.glass.AppInfo
import com.xjcheng.musictageditor.glass.Prefs
import com.xjcheng.musictageditor.glass.R
import com.xjcheng.musictageditor.glass.data.ErrorLog
import com.xjcheng.musictageditor.glass.data.UpdateCheckResult
import com.xjcheng.musictageditor.glass.data.UpdateChecker
import com.xjcheng.musictageditor.glass.data.FeedbackApi
import com.xjcheng.musictageditor.glass.data.TagHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Music
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class ChoiceSpec(
    val title: String,
    val options: List<String>,
    val selected: Int,
    val onSelect: (Int) -> Unit,
)

private data class ColorPickerSpec(
    val title: String,
    val palette: List<Color>,
    val selected: Int,
    val onSelect: (Int) -> Unit,
)

private data class TextSpec(
    val title: String,
    val summary: String,
    val initial: String,
    val multiline: Boolean,
    val onApply: (String) -> Unit,
)

@Composable
fun SettingsScreen(
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit,
    primaryIndex: Int = 0,
    onPrimaryIndexChange: (Int) -> Unit = {},
    accentIndex: Int = 0,
    onAccentIndexChange: (Int) -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenLegal: () -> Unit = {},
    onScanConfigChanged: () -> Unit = {},
    onTabOrderChanged: () -> Unit = {},
    onOpenSubPage: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    languageCode: String = "zh-CN",
    onLanguageChange: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()

    var picker by remember { mutableStateOf<ChoiceSpec?>(null) }
    var textEdit by remember { mutableStateOf<TextSpec?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateDialog by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var permissionTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val hasMissingPermissions = remember(permissionTick) { hasAnyMissingPermission(context) }

    fun checkForUpdate() {
        if (checkingUpdate) return
        checkingUpdate = true
        scope.launch {
            val result = UpdateChecker.check(context)
            checkingUpdate = false
            updateResult = result
            updateDialog = true
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 0.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { HyperHeader(title = "设置", subtitle = "外观、扫描、歌词与关于") }

        item { SectionLabel("语言") }
        item {
            LanguageSection(
                languageCode = languageCode,
                onClick = {
                    val codes = listOf("system", "zh-CN", "zh-TW", "en", "ja", "es", "fr", "pt", "ar")
                    val labels = listOf("跟随系统", "简体中文", "繁體中文", "English", "日本語", "Español", "Français", "Português", "العربية")
                    picker = ChoiceSpec(
                        title = "语言",
                        options = labels,
                        selected = codes.indexOf(languageCode).coerceAtLeast(0),
                        onSelect = { index -> onLanguageChange(codes[index]) },
                    )
                },
            )
        }

        item { SectionLabel("颜色") }
        item {
            AppearanceSection(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                primaryIndex = primaryIndex,
                onPrimaryIndexChange = onPrimaryIndexChange,
                accentIndex = accentIndex,
                onAccentIndexChange = onAccentIndexChange,
            )
        }

        item { SectionLabel("歌曲列表图片") }
        item { CoverSourceSection() }

        item { SectionLabel("标签源") }
        item { TagSourceSection() }

        item { SectionLabel("搜索音源") }
        item { SearchSourceSection() }

        item { SectionLabel("歌词下载") }
        item { LyricsProcessSection() }

        item { SectionLabel("LRC 文件") }
        item {
            LrcSection(
                onShowPicker = { picker = it },
            )
        }

        item { SectionLabel("音频过滤") }
        item {
            FilterSection(
                onScanConfigChanged = onScanConfigChanged,
                onShowPicker = { picker = it },
                onShowText = { textEdit = it },
            )
        }

        item { SectionLabel("杂项") }
        item {
            MiscSection(
                onShowPicker = { picker = it },
                onShowText = { textEdit = it },
                onScanConfigChanged = onScanConfigChanged,
                onTabOrderChanged = onTabOrderChanged,
            )
        }

        if (hasMissingPermissions) {
            item { SectionLabel("权限") }
            item { PermissionSection(onPermissionChanged = { permissionTick++ }) }
        }

        item { SectionLabel("关于") }
        item {
            AboutSection(
                onOpenAbout = onOpenAbout,
                onOpenLegal = onOpenLegal,
                onOpenFeedback = { onOpenSubPage("feedback_normal") },
                onCheckUpdate = { checkForUpdate() },
                checkingUpdate = checkingUpdate,
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    // 选项选择弹窗：贴底全宽，高度随选项数量自适应
    val activePicker = picker
    FrostedSheetDialog(
        show = activePicker != null,
        onDismissRequest = { picker = null },
        title = tr(activePicker?.title ?: ""),
    ) {
        activePicker?.options?.forEachIndexed { index, option ->
            SheetActionButton(
                text = tr(option),
                selected = index == activePicker.selected,
                onClick = {
                    activePicker.onSelect(index)
                    picker = null
                },
            )
        }
    }

    // 文本编辑弹窗
    val activeText = textEdit
    if (activeText != null) {
        TextEditDialog(
            spec = activeText,
            onDismiss = { textEdit = null },
            onApply = { value ->
                activeText.onApply(value)
                textEdit = null
            },
        )
    }

    // 版本检查结果弹窗
    val activeUpdate = updateResult
    if (updateDialog && activeUpdate != null) {
        UpdateResultDialog(
            result = activeUpdate,
            onDismiss = { updateDialog = false },
        )
    }
}

/* ===================== 语言 ===================== */

private val languageOptions = listOf(
    "system" to "跟随系统",
    "zh-CN" to "简体中文",
    "zh-TW" to "繁體中文",
    "en" to "English",
    "ja" to "日本語",
    "es" to "Español",
    "fr" to "Français",
    "pt" to "Português",
    "ar" to "العربية",
)

@Composable
private fun LanguageSection(languageCode: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val currentLabel = languageOptions.firstOrNull { it.first == languageCode }?.second ?: "简体中文"
    HyperCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 6.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("语言", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Text(
                    tr(currentLabel),
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Icon(
                imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.onSurfaceVariantSummary,
            )
        }
    }
}

/* ===================== 颜色 ===================== */

@Composable
private fun AppearanceSection(
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit,
    primaryIndex: Int,
    onPrimaryIndexChange: (Int) -> Unit,
    accentIndex: Int,
    onAccentIndexChange: (Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var expanded by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(themeMode) {
        if (themeMode != 3) expanded = null
    }
    HyperCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("主题模式", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            SegmentedControl(
                tabs = listOf("跟随系统", "浅色", "深色", "自定义"),
                selected = themeMode.coerceIn(0, 3),
                onSelect = onThemeModeChange,
            )
            AnimatedVisibility(
                visible = themeMode == 3,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 380f),
                    expandFrom = Alignment.Top,
                ) + fadeIn(tween(180)),
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 440f),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(tween(130)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ColorExpandRow(
                        title = "主色调",
                        palette = PrimaryPalette,
                        selected = primaryIndex,
                        expanded = expanded == "primary",
                        onToggle = { expanded = if (expanded == "primary") null else "primary" },
                        onSelect = onPrimaryIndexChange,
                    )
                    ColorExpandRow(
                        title = "强调色",
                        palette = AccentPalette,
                        selected = accentIndex,
                        expanded = expanded == "accent",
                        onToggle = { expanded = if (expanded == "accent") null else "accent" },
                        onSelect = onAccentIndexChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorExpandRow(
    title: String,
    palette: List<Color>,
    selected: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "colorArrow",
    )
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 8.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(palette.getOrElse(selected) { palette.first() })
                    .border(1.5.dp, Color.White.copy(alpha = 0.38f), CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                contentDescription = "选择$title",
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = arrowRotation },
                tint = colors.onSurfaceVariantSummary,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(160)),
            exit = shrinkVertically(
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 460f),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(120)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 10.dp, start = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                palette.forEachIndexed { index, color ->
                    val isSelected = index == selected
                    val swatchScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1f,
                        animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f),
                        label = "swatchScale$index",
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .graphicsLayer {
                                scaleX = swatchScale
                                scaleY = swatchScale
                            }
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                                shape = CircleShape,
                            )
                            .clickable { onSelect(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateResultDialog(
    result: UpdateCheckResult,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    when (result) {
        is UpdateCheckResult.Latest -> {
            GlassDialog(
                onDismissRequest = onDismiss,
                show = true,
                backdrop = LocalPageBackdrop.current,
                title = tr("检查更新"),
                summary = tr("当前已是最新版本") + " · " + AppInfo.VERSION_NAME,
                content = {
                    GlassDialogButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("知道了", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                },
            )
        }
        is UpdateCheckResult.Failed -> {
            GlassDialog(
                onDismissRequest = onDismiss,
                show = true,
                backdrop = LocalPageBackdrop.current,
                title = tr("检查更新"),
                summary = tr(result.message.ifBlank { "检查更新失败，请检查网络后重试" }),
                content = {
                    GlassDialogButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("知道了", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                },
            )
        }
        is UpdateCheckResult.Available -> {
            val info = result.info
            val sizeText = if (info.size > 0L) " · " + formatUpdateSize(info.size) else ""
            GlassDialog(
                onDismissRequest = { if (!info.force) onDismiss() },
                show = true,
                backdrop = LocalPageBackdrop.current,
                title = tr(info.title.ifBlank { "发现新版本" }),
                summary = "v${info.versionName}$sizeText · " + tr("当前版本") + " " + AppInfo.VERSION_NAME,
                content = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 230.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = tr("更新内容"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = info.changelog.ifBlank { tr("暂未提供更新说明") },
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    GlassDialogButton(
                        onClick = {
                            onDismiss()
                            if (info.apkUrl.isNotBlank()) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl))
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                } catch (_: Throwable) {
                                    Toast.makeText(context, tr("无法打开下载链接"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("立即更新", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                    if (!info.force) {
                        GlassDialogButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            role = GlassDialogButtonRole.Normal,
                        ) { Text("稍后更新", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                    }
                },
            )
        }
    }
}

private fun formatUpdateSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) String.format("%.1f MB", kb / 1024.0) else String.format("%.0f KB", kb)
}

/* ===================== 图片与标签源 ===================== */

@Composable
private fun CoverSourceSection() {
    val context = LocalContext.current
    var tag by remember { mutableStateOf(Prefs.coverTag(context)) }
    var album by remember { mutableStateOf(Prefs.coverAlbum(context)) }
    var folder by remember { mutableStateOf(Prefs.coverFolder(context)) }
    var cacheText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    HyperCard(insideMargin = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
        Column {
            PrefSwitch("显示文件标签中的图片", "优先读取音频文件内嵌的专辑图", tag) {
                tag = it
                Prefs.setCoverTag(context, it)
                LocalCoverStore.clearAll(context)
            }
            PrefSwitch("显示专辑封面", "读取同目录下以专辑名命名的图片文件", album) {
                album = it
                Prefs.setCoverAlbum(context, it)
                LocalCoverStore.clearAll(context)
            }
            PrefSwitch("显示文件夹内的图片", "读取同目录下的 cover / folder 等图片", folder) {
                folder = it
                Prefs.setCoverFolder(context, it)
                LocalCoverStore.clearAll(context)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("清除图片与搜索缓存", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.onSurface)
                    Text(
                        text = cacheText ?: "清除本地封面缓存、网络图片缓存和在线搜索缓存",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                GlassPillButton(
                    onClick = {
                        scope.launch {
                            val before = withContext(Dispatchers.IO) { AppCache.sizeBytes(context) }
                            withContext(Dispatchers.IO) { AppCache.clear(context) }
                            LocalCoverStore.clearAll(context)
                            RemoteImageStore.clearAll(context)
                            cacheText = "已清除约 ${AppCache.formatSize(before)} 缓存"
                        }
                    },
                    cornerRadius = 16.dp,
                    tint = MiuixTheme.colorScheme.primary,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Text("清除", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TagSourceSection() {
    val context = LocalContext.current
    var combo by remember { mutableStateOf(Prefs.tagSourceCombo(context)) }
    var cover by remember { mutableStateOf(Prefs.tagSourceCover(context)) }
    var lyrics by remember { mutableStateOf(Prefs.tagSourceLyrics(context)) }
    HyperCard(insideMargin = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
        Column {
            Text(
                "在线匹配后，按下方开关自动补全或替换对应内容",
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
            PrefSwitch("组合标签源", "搜索结果写入时，自动补全为空的标题、艺术家、专辑、年份", combo) {
                combo = it
                Prefs.setTagSourceCombo(context, it)
            }
            PrefSwitch("图片标签源", "选择或匹配封面时写入封面", cover) {
                cover = it
                Prefs.setTagSourceCover(context, it)
            }
            PrefSwitch("歌词标签源", "选择或匹配歌词时写入 LRC 歌词", lyrics) {
                lyrics = it
                Prefs.setTagSourceLyrics(context, it)
            }
        }
    }
}

@Composable
private fun SearchSourceSection() {
    val context = LocalContext.current
    var netease by remember { mutableStateOf(Prefs.neteaseEnabled(context)) }
    var qq by remember { mutableStateOf(Prefs.qqEnabled(context)) }
    var kugou by remember { mutableStateOf(Prefs.kugouEnabled(context)) }
    var itunes by remember { mutableStateOf(Prefs.itunesEnabled(context)) }
    HyperCard(insideMargin = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
        Column {
            SourceRow(R.drawable.ic_brand_netease, "网易云音乐", "歌词、封面与翻译歌词", netease) {
                netease = it
                Prefs.setNeteaseEnabled(context, it)
            }
            SourceRow(R.drawable.ic_brand_qq, "QQ 音乐", "歌词与封面检索", qq) {
                qq = it
                Prefs.setQqEnabled(context, it)
            }
            SourceRow(R.drawable.ic_brand_kugou, "酷狗音乐", "歌词与封面检索", kugou) {
                kugou = it
                Prefs.setKugouEnabled(context, it)
            }
            SourceRow(R.drawable.ic_brand_itunes, "iTunes", "专辑封面检索", itunes) {
                itunes = it
                Prefs.setItunesEnabled(context, it)
            }
        }
    }
}

/* ===================== 歌词下载与 LRC ===================== */

@Composable
private fun LyricsProcessSection() {
    val context = LocalContext.current
    var translation by remember { mutableStateOf(Prefs.lyricsTranslation(context)) }
    var formatTs by remember { mutableStateOf(Prefs.lyricsFormatTimestamp(context)) }
    var removeTs by remember { mutableStateOf(Prefs.lyricsRemoveTimestamp(context)) }
    var removeEmpty by remember { mutableStateOf(Prefs.lyricsRemoveEmpty(context)) }
    var removeHeader by remember { mutableStateOf(Prefs.lyricsRemoveHeader(context)) }
    HyperCard(insideMargin = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
        Column {
            PrefSwitch("下载翻译", "网易云歌词同时拉取翻译，按时间戳拼接在原文之后", translation) {
                translation = it
                Prefs.setLyricsTranslation(context, it)
            }
            PrefSwitch("格式化时间轴", "把 [mm:ss] 统一补齐为 [mm:ss.xx]", formatTs) {
                formatTs = it
                Prefs.setLyricsFormatTimestamp(context, it)
                if (it && removeTs) {
                    removeTs = false
                    Prefs.setLyricsRemoveTimestamp(context, false)
                }
            }
            PrefSwitch("删除时间轴", "移除歌词中的全部时间标签（与格式化时间轴互斥）", removeTs) {
                removeTs = it
                Prefs.setLyricsRemoveTimestamp(context, it)
                if (it && formatTs) {
                    formatTs = false
                    Prefs.setLyricsFormatTimestamp(context, false)
                }
            }
            PrefSwitch("删除空白文字的行", "移除只有时间轴没有文字的行", removeEmpty) {
                removeEmpty = it
                Prefs.setLyricsRemoveEmpty(context, it)
            }
            PrefSwitch("删除头部标签", "移除 [ti:] [ar:] [al:] 等头部信息标签", removeHeader) {
                removeHeader = it
                Prefs.setLyricsRemoveHeader(context, it)
            }
        }
    }
}

@Composable
private fun LrcSection(onShowPicker: (ChoiceSpec) -> Unit) {
    val context = LocalContext.current
    var encoding by remember { mutableStateOf(Prefs.lrcEncoding(context)) }
    var saveDir by remember { mutableStateOf(Prefs.lrcSaveDir(context)) }
    var nameFmt by remember { mutableStateOf(Prefs.lrcNameFormat(context)) }
    var withTags by remember { mutableStateOf(Prefs.lrcSaveWithTags(context)) }
    val encodings = listOf("UTF-8", "UTF-16LE", "UTF-16BE", "GBK", "BIG5")
    val dirValues = listOf("same", "music_lyrics", "download_lyrics")
    val dirLabels = listOf("与音频文件同目录", "音乐/歌词标签歌词", "音乐/歌词标签下载")
    val nameLabels = listOf("与音频文件同名", "歌名 - 歌手", "歌名")
    HyperCard(insideMargin = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
        Column {
            ChoiceRow(
                title = tr("文件编码"),
                desc = "另存为 LRC 与随标签保存时使用的文本编码",
                value = encoding,
            ) {
                onShowPicker(
                    ChoiceSpec("文件编码", encodings, encodings.indexOf(encoding).coerceAtLeast(0)) { i ->
                        encoding = encodings[i]
                        Prefs.setLrcEncoding(context, encoding)
                    },
                )
            }
            ChoiceRow(
                title = tr("保存目录"),
                desc = "LRC 文件的保存位置",
                value = dirLabels[dirValues.indexOf(saveDir).coerceAtLeast(0)],
            ) {
                onShowPicker(
                    ChoiceSpec("保存目录", dirLabels, dirValues.indexOf(saveDir).coerceAtLeast(0)) { i ->
                        saveDir = dirValues[i]
                        Prefs.setLrcSaveDir(context, saveDir)
                    },
                )
            }
            ChoiceRow(
                title = tr("文件名格式"),
                desc = "LRC 文件名生成规则",
                value = nameLabels[nameFmt.coerceIn(0, 2)],
            ) {
                onShowPicker(
                    ChoiceSpec("文件名格式", nameLabels, nameFmt.coerceIn(0, 2)) { i ->
                        nameFmt = i
                        Prefs.setLrcNameFormat(context, i)
                    },
                )
            }
            PrefSwitch("保存文件标签的同时保存歌词 Lrc 文件", "编辑页保存标签时，按以上规则同步写出 .lrc 文件", withTags) {
                withTags = it
                Prefs.setLrcSaveWithTags(context, it)
            }
        }
    }
}

/* ===================== 过滤与杂项 ===================== */

@Composable
private fun FilterSection(
    onScanConfigChanged: () -> Unit,
    onShowPicker: (ChoiceSpec) -> Unit,
    onShowText: (TextSpec) -> Unit,
) {
    val context = LocalContext.current
    var minDur by remember { mutableStateOf(Prefs.minDurationSec(context)) }
    var ignoreMp4 by remember { mutableStateOf(Prefs.ignoreMp4(context)) }
    var pathsSummary by remember { mutableStateOf(Prefs.filterPaths(context)) }
    HyperCard(insideMargin = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
        Column {
            ChoiceRow(
                title = tr("按时间长短"),
                desc = "忽略短于该时长的音频",
                value = if (minDur <= 0) "不限制" else "$minDur 秒",
            ) {
                val options = listOf("不限制", "30 秒", "60 秒", "90 秒")
                val values = listOf(0, 30, 60, 90)
                val sel = values.indexOf(minDur).let { if (it < 0) 0 else it }
                onShowPicker(ChoiceSpec("按时间长短", options, sel) { i ->
                    minDur = values[i]
                    Prefs.setMinDurationSec(context, minDur)
                    onScanConfigChanged()
                })
            }
            ChoiceRow(
                title = tr("按文件夹路径"),
                desc = "每行一个路径关键词，含该关键词的文件夹不会扫描",
                value = if (pathsSummary.isBlank()) "未设置" else pathsSummary.lines().filter { it.isNotBlank() }.joinToString("、"),
            ) {
                onShowText(
                    TextSpec(
                        title = tr("按文件夹路径过滤"),
                        summary = tr("每行填写一个路径或文件夹名关键词（不区分大小写），命中的音频不会出现在列表。"),
                        initial = Prefs.filterPaths(context),
                        multiline = true,
                    ) { value ->
                        Prefs.setFilterPaths(context, value)
                        pathsSummary = value
                        onScanConfigChanged()
                    },
                )
            }
            PrefSwitch("忽略 MP4 视频文件", "扫描时跳过 .mp4 / .m4v / .mov / .3gp 文件", ignoreMp4) {
                ignoreMp4 = it
                Prefs.setIgnoreMp4(context, it)
                onScanConfigChanged()
            }
        }
    }
}

@Composable
private fun MiscSection(
    onShowPicker: (ChoiceSpec) -> Unit,
    onShowText: (TextSpec) -> Unit,
    onScanConfigChanged: () -> Unit,
    onTabOrderChanged: () -> Unit,
) {
    val context = LocalContext.current
    var tabOrder by remember { mutableStateOf(Prefs.tabOrder(context)) }
    var searchCondition by remember { mutableStateOf(Prefs.searchCondition(context)) }
    var searchLimit by remember { mutableStateOf(Prefs.searchLimit(context)) }
    var coverMaxKb by remember { mutableStateOf(Prefs.coverMaxKb(context)) }
    var coverFormat by remember { mutableStateOf(Prefs.coverFormatLimit(context)) }
    var artistSep by remember { mutableStateOf(Prefs.artistSeparator(context)) }
    var id3Version by remember { mutableStateOf(Prefs.id3Version(context)) }
    var write163Key by remember { mutableStateOf(Prefs.write163Key(context)) }
    var allowDff by remember { mutableStateOf(Prefs.allowDff(context)) }
    var alwaysShowBatch by remember { mutableStateOf(Prefs.alwaysShowBatch(context)) }
    var forceReplaceCover by remember { mutableStateOf(Prefs.forceReplaceCover(context)) }
    val colors = MiuixTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HyperCard(insideMargin = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
            Column {
                val tabValues = listOf("0,1,2", "0,2,1", "1,0,2", "2,0,1")
                val tabOptions = listOf("主页 · 下载 · 设置", "主页 · 设置 · 下载", "下载 · 主页 · 设置", "设置 · 主页 · 下载")
                ChoiceRow("更改页签", "调整底部导航三个页签的排列顺序", tabOptions[tabValues.indexOf(tabOrder).coerceAtLeast(0)]) {
                    onShowPicker(ChoiceSpec("更改页签", tabOptions, tabValues.indexOf(tabOrder).coerceAtLeast(0)) { i ->
                        tabOrder = tabValues[i]
                        Prefs.setTabOrder(context, tabOrder)
                        onTabOrderChanged()
                    })
                }
                val condOptions = listOf("歌名 + 歌手", "仅歌名", "文件名")
                ChoiceRow("网络搜索条件", "编辑页搜索歌词 / 封面时默认使用的关键词", condOptions[searchCondition.coerceIn(0, 2)]) {
                    onShowPicker(ChoiceSpec("网络搜索条件", condOptions, searchCondition.coerceIn(0, 2)) { i ->
                        searchCondition = i
                        Prefs.setSearchCondition(context, i)
                    })
                }
                val limitOptions = listOf("10 条", "20 条", "30 条", "50 条")
                val limitValues = listOf(10, 20, 30, 50)
                ChoiceRow("网络搜索项限制", "每次搜索最多返回的结果数量", limitOptions[limitValues.indexOf(searchLimit).coerceAtLeast(0)]) {
                    onShowPicker(ChoiceSpec("网络搜索项限制", limitOptions, limitValues.indexOf(searchLimit).coerceAtLeast(0)) { i ->
                        searchLimit = limitValues[i]
                        Prefs.setSearchLimit(context, searchLimit)
                    })
                }
                val kbOptions = listOf("不限制", "200 KB", "500 KB", "1024 KB", "2048 KB")
                val kbValues = listOf(0, 200, 500, 1024, 2048)
                ChoiceRow("内置图片大小限制", "写入与缓存封面时的最大体积，超出会压缩", kbOptions[kbValues.indexOf(coverMaxKb).coerceAtLeast(0)]) {
                    onShowPicker(ChoiceSpec("内置图片大小限制", kbOptions, kbValues.indexOf(coverMaxKb).coerceAtLeast(0)) { i ->
                        coverMaxKb = kbValues[i]
                        Prefs.setCoverMaxKb(context, coverMaxKb)
                    })
                }
                val fmtOptions = listOf("不限制", "仅 JPG")
                ChoiceRow("内置图片格式限制", "限制封面写入与图片缓存的格式", fmtOptions[coverFormat.coerceIn(0, 1)]) {
                    onShowPicker(ChoiceSpec("内置图片格式限制", fmtOptions, coverFormat.coerceIn(0, 1)) { i ->
                        coverFormat = i
                        Prefs.setCoverFormatLimit(context, i)
                    })
                }
                ChoiceRow("艺术家连接符", "多位艺术家同时存在时拼接使用的分隔符", artistSep.replace(" ", "␣")) {
                    onShowText(
                        TextSpec(
                            title = tr("艺术家连接符"),
                            summary = tr("用于批量匹配写入多位艺术家。留空则恢复默认 “ / ”。"),
                            initial = Prefs.artistSeparator(context),
                            multiline = false,
                        ) { value ->
                            val v = value.ifBlank { " / " }
                            Prefs.setArtistSeparator(context, v)
                            artistSep = v
                        },
                    )
                }
                val id3Options = listOf("ID3v2.3", "ID3v2.4")
                ChoiceRow("ID3v2 版本", "MP3 标签写入使用的 ID3 版本", id3Options[if (id3Version == 4) 1 else 0]) {
                    onShowPicker(ChoiceSpec("ID3v2 版本", id3Options, if (id3Version == 4) 1 else 0) { i ->
                        id3Version = if (i == 1) 4 else 3
                        Prefs.setId3Version(context, id3Version)
                    })
                }
                PrefSwitch("注释标签写入 163 key 标记", "保存时在注释开头写入 163 key(Don't modify): 标记", write163Key) {
                    write163Key = it
                    Prefs.setWrite163Key(context, it)
                }
                PrefSwitch("允许编辑 dff 格式文件标签", "当前版本仅保留开关，DFF 文件仍按只读处理", allowDff) {
                    allowDff = it
                    Prefs.setAllowDff(context, it)
                }
                PrefSwitch("总是显示批量按钮", "主页顶部常驻批量入口；关闭后仍可通过长按歌曲进入多选", alwaysShowBatch) {
                    alwaysShowBatch = it
                    Prefs.setAlwaysShowBatch(context, it)
                }
                PrefSwitch("强制替换专辑封面", "自动匹配时用匹配到的封面覆盖已有封面", forceReplaceCover) {
                    forceReplaceCover = it
                    Prefs.setForceReplaceCover(context, it)
                }
            }
        }
        HyperCard(insideMargin = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "媒体库与历史",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassPillButton(
                        onClick = {
                            onScanConfigChanged()
                            Toast.makeText(context, tr("正在重新扫描媒体库…"), Toast.LENGTH_SHORT).show()
                        },
                        cornerRadius = 16.dp,
                        tint = colors.primary,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text("刷新媒体库", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    GlassPillButton(
                        onClick = {
                            TagHistory.clear(context)
                            Toast.makeText(context, tr("已清除所有标签历史"), Toast.LENGTH_SHORT).show()
                        },
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text("清除所有标签历史", color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/* ===================== 权限与关于 ===================== */

private fun hasAllFilesAccess(context: Context): Boolean =
    Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()

private fun hasAudioAccess(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= 33) {
        context.checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
    } else {
        context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

private fun hasAnyMissingPermission(context: Context): Boolean =
    !hasAllFilesAccess(context) || !hasAudioAccess(context)

@Composable
private fun PermissionSection(onPermissionChanged: () -> Unit = {}) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    var tick by remember { mutableIntStateOf(0) }
    val allFilesGranted = remember(tick) { hasAllFilesAccess(context) }
    val audioGranted = remember(tick) { hasAudioAccess(context) }
    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        tick++
        onPermissionChanged()
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!allFilesGranted) {
            HyperCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("所有文件访问权限", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                            Text(
                                "未开启，部分歌曲可能无法显示或保存",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                        StatusPill(text = "未授权", color = HyperAmber)
                    }
                    GlassPillButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                                intent.data = Uri.parse("package:${context.packageName}")
                                context.startActivity(intent)
                            } catch (_: Throwable) {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                } catch (_: Throwable) {
                                    Toast.makeText(context, tr("无法打开系统设置"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .height(48.dp),
                        tint = colors.primary,
                        cornerRadius = 18.dp,
                    ) {
                        Text("前往开启", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (!audioGranted) {
            HyperCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("读取本地音频权限", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                            Text(
                                "未开启，无法扫描或编辑设备中的音乐文件",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                        StatusPill(text = "未授权", color = HyperAmber)
                    }
                    GlassPillButton(
                        onClick = {
                            val perm = if (Build.VERSION.SDK_INT >= 33) {
                                Manifest.permission.READ_MEDIA_AUDIO
                            } else {
                                Manifest.permission.READ_EXTERNAL_STORAGE
                            }
                            try {
                                audioLauncher.launch(arrayOf(perm))
                            } catch (_: Throwable) {
                                Toast.makeText(context, tr("无法打开系统设置"), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .height(48.dp),
                        tint = colors.primary,
                        cornerRadius = 18.dp,
                    ) {
                        Text("授权访问", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSection(
    onOpenAbout: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenFeedback: () -> Unit,
    onCheckUpdate: () -> Unit,
    checkingUpdate: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    HyperCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = androidx.compose.ui.res.painterResource(R.mipmap.ic_launcher),
                contentDescription = "歌词标签",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("歌词标签", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Spacer(Modifier.width(8.dp))
                    StatusPill("内部测试", HyperAmber)
                }
                Text(
                    "版本 ${AppInfo.VERSION_NAME}（${AppInfo.VERSION_CODE}）",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
        Text(
            "当前为 Miuix 重构的内部测试版本，仅供内部人员测试使用，请勿对外传播。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = colors.onSurfaceVariantSummary,
            modifier = Modifier.padding(top = 12.dp),
        )
        Column(modifier = Modifier.padding(top = 10.dp)) {
            AboutLinkRow("关于本应用", "架构说明、二创作者与捐献支持", icon = MiuixIcons.Symbol.Info.toImageVector(), onClick = onOpenAbout)
            AboutLinkRow("用户反馈", "问题与建议反馈", onClick = onOpenFeedback)
            AboutLinkRow(
                title = "版本",
                value = if (checkingUpdate) tr("正在检查更新…") else "${AppInfo.VERSION_NAME} · ${AppInfo.VERSION_CODE}",
                onClick = { if (!checkingUpdate) onCheckUpdate() },
            )
            AboutLinkRow("用户协议与隐私政策", "查看协议内容", onClick = onOpenLegal)
        }
    }
}

@Composable
private fun AboutLinkRow(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .frostedGlassPanel(cornerRadius = 16.dp, shadowElevation = 5.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = colors.primary)
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            if (value.isNotBlank()) {
                Text(value, fontSize = 11.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Icon(
            MiuixIcons.Symbol.ChevronForward.toImageVector(),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = colors.onSurfaceVariantSummary,
        )
    }
}

/* ===================== 通用子组件 ===================== */

@Composable
private fun PrefSwitch(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            Text(desc, fontSize = 11.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ChoiceRow(title: String, desc: String, value: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            Text(desc, fontSize = 11.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.primary,
            maxLines = 1,
        )
        Icon(
            MiuixIcons.Symbol.ChevronForward.toImageVector(),
            contentDescription = null,
            modifier = Modifier.padding(start = 2.dp).size(16.dp),
            tint = colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun SourceRow(
    iconRes: Int,
    title: String,
    summary: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                contentScale = ContentScale.Fit,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            Text(summary, fontSize = 11.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(top = 2.dp))
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun TextEditDialog(
    spec: TextSpec,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val fieldState = rememberTextFieldState(spec.initial)
    LaunchedEffect(spec) { fieldState.setTextAndPlaceCursorAtEnd(spec.initial) }
    GlassDialog(
        onDismissRequest = onDismiss,
        show = true,
        backdrop = LocalPageBackdrop.current,
        title = tr(spec.title),
        summary = tr(spec.summary),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HyperTextField(
                    state = fieldState,
                    label = spec.title,
                    minLines = if (spec.multiline) 4 else 1,
                    maxLines = if (spec.multiline) 8 else 2,
                    cornerRadius = 16.dp,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Normal,
                    ) { Text("取消", fontSize = 14.sp) }
                    GlassDialogButton(
                        onClick = { onApply(fieldState.text.toString()) },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("确定", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        },
    )
}

@Composable
private fun DonateDialog(show: Boolean, onDismiss: () -> Unit) {
    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = tr("捐赠支持"),
        summary = tr("感谢支持「歌词标签」的持续维护"),
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.donate_new),
                    contentDescription = "捐赠二维码",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.FillWidth,
                )
                Image(
                    painter = painterResource(R.drawable.wechat_donate),
                    contentDescription = "微信赞赏码",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.FillWidth,
                )
                Text(
                    "UI 与前端：洛　后端与测试：小林\n联系邮箱：3193995466@qq.com",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Spacer(Modifier.height(10.dp))
            GlassDialogButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) { Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        },
    )
}

@Composable
private fun FeedbackDialog(mode: String?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val isError = mode == "error"
    val contentState = rememberTextFieldState(if (isError) "错误报告" else "")
    val contactState = rememberTextFieldState("")
    var sending by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(mode) {
        if (mode != null) {
            contentState.setTextAndPlaceCursorAtEnd(if (isError) "错误报告" else "")
            contactState.setTextAndPlaceCursorAtEnd("")
            message = null
            sending = false
        }
    }
    GlassDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        show = mode != null,
        backdrop = LocalPageBackdrop.current,
        title = tr(if (isError) "错误报告" else "用户反馈"),
        summary = tr(if (isError) "会自动附带最近的错误日志，便于定位问题" else "请描述遇到的问题或建议"),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HyperTextField(
                    state = contentState,
                    label = if (isError) "问题描述" else "反馈内容",
                    minLines = 3,
                    maxLines = 6,
                    cornerRadius = 16.dp,
                )
                HyperTextField(
                    state = contactState,
                    label = "联系方式（选填）",
                    cornerRadius = 16.dp,
                )
                message?.let {
                    Text(it, fontSize = 12.sp, color = if (it.contains("失败") || it.contains("错误")) colors.error else colors.onSurfaceVariantSummary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Normal,
                    ) { Text("取消", fontSize = 14.sp) }
                    GlassDialogButton(
                        onClick = {
                            val content = contentState.text.toString().trim()
                            if (content.isEmpty()) {
                                message = "请填写反馈内容"
                            } else if (!sending) {
                                sending = true
                                message = "正在提交…"
                                scope.launch {
                                    val logs = withContext(Dispatchers.IO) {
                                        try {
                                            if (isError) ErrorLog.buildReport(context) else ""
                                        } catch (_: Throwable) {
                                            ""
                                        }
                                    }
                                    FeedbackApi.submit(
                                        context,
                                        content,
                                        logs,
                                        contactState.text.toString().trim(),
                                        emptyList(),
                                    ) { ok, msg ->
                                        scope.launch {
                                            sending = false
                                            if (ok) {
                                                message = "提交成功，感谢反馈"
                                                Toast.makeText(context, tr("提交成功，感谢反馈"), Toast.LENGTH_SHORT).show()
                                                onDismiss()
                                            } else {
                                                message = "提交失败：${msg.ifBlank { "请稍后重试" }}"
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text(if (sending) "提交中…" else "提交", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        },
    )
}

@Composable
private fun GuideDialog(show: Boolean, onDismiss: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val guide = """
        1. 主页：顶部显示每日一言；右侧搜索按钮可拉伸为搜索框，支持关键词容错与本地搜索历史；下拉列表可刷新媒体库。
        2. 歌曲列表：点击歌曲进入编辑标签；长按进入多选，可批量删除本地文件、批量自动匹配歌曲与封面；卡片右侧更多按钮提供播放、重命名、分享、属性等操作。
        3. 编辑标签：可修改标题、艺术家、专辑、年份、音轨号、碟号、风格与注释；支持搜歌词、搜封面、替换封面、编码修正、清除所有标签、标签历史、格式转换与 LRC 导入导出。
        4. 音乐下载：同时搜索网易云与 QQ 音乐两个音源，可切换对比结果；点击播放键试听，点击下载键选择音质后下载；登录或注册后可获取更高音质。
        5. 设置：可调整主题颜色、歌曲列表图片、标签源、歌词下载处理、LRC 文件规则、音频过滤与杂项参数。
    """.trimIndent()
    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = tr("操作指南"),
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(guide, fontSize = 13.sp, lineHeight = 21.sp, color = colors.onSurface)
            }
            Spacer(Modifier.height(10.dp))
            GlassDialogButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) { Text("我知道了", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        },
    )
}

@Composable
private fun VersionDialog(show: Boolean, onDismiss: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = tr("版本信息"),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("歌词标签", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Text("版本：${AppInfo.VERSION_NAME}", fontSize = 13.sp, color = colors.onSurface)
                Text("构建号：${AppInfo.VERSION_CODE}", fontSize = 13.sp, color = colors.onSurface)
                Text("客户端：Android 原生 / Kotlin + Jetpack Compose / Miuix 组件", fontSize = 12.sp, color = colors.onSurfaceVariantSummary, lineHeight = 18.sp)
                Text("当前为内部测试版本，不连接公测更新服务器。", fontSize = 12.sp, color = colors.onSurfaceVariantSummary, lineHeight = 18.sp)
            }
            Spacer(Modifier.height(10.dp))
            GlassDialogButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) { Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        },
    )
}
