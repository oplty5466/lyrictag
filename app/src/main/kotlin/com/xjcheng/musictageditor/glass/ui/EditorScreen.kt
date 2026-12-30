package com.xjcheng.musictageditor.glass.ui

import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.media.MediaScannerConnection
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xjcheng.musictageditor.glass.Prefs
import com.xjcheng.musictageditor.glass.data.CoverReader
import com.xjcheng.musictageditor.glass.data.Id3
import com.xjcheng.musictageditor.glass.data.LyricTools
import com.xjcheng.musictageditor.glass.data.MusicApi
import com.xjcheng.musictageditor.glass.data.Song
import com.xjcheng.musictageditor.glass.data.TagHistory
import com.xjcheng.musictageditor.glass.data.TagIO
import com.xjcheng.musictageditor.glass.data.TsConvert
import com.xjcheng.musictageditor.glass.data.search.MusicSearchService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AddImage
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.CheckCircleFill
import top.yukonga.miuix.kmp.icon.symbol.CloseSmall
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Music
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.nio.charset.Charset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun EditorScreen(
    song: Song,
    onBack: () -> Unit,
    onSaved: (String, String, String) -> Unit,
    onDeleted: () -> Unit,
) {
    var loading by remember(song.path) { mutableStateOf(true) }
    var tag by remember(song.path) { mutableStateOf<Id3.Tag?>(null) }
    var error by remember(song.path) { mutableStateOf<String?>(null) }

    LaunchedEffect(song.path) {
        loading = true
        try {
            tag = withContext(Dispatchers.IO) { TagIO.read(song.path) }
            error = null
        } catch (t: Throwable) {
            error = t.message ?: "读取失败"
        }
        loading = false
    }

    val colors = MiuixTheme.colorScheme
    val topBarBackdrop = rememberLayerBackdrop()
    val scrollState = rememberScrollState()
    val scrolled by remember { derivedStateOf { scrollState.value > 4 } }
    val barAlpha by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "editorTopBarAlpha",
    )
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(topBarBackdrop),
        ) {
            val current = tag
            when {
                loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingDots(color = colors.primary)
                    }
                }
                current == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = 62.dp),
                    ) {
                        EmptyState(
                            icon = MiuixIcons.Symbol.Music.toImageVector(),
                            title = tr("读取标签失败"),
                            subtitle = error ?: "无法解析该音频文件的标签信息。",
                            actionLabel = "返回列表",
                            onAction = onBack,
                        )
                    }
                }
                else -> EditorBody(
                    song = song,
                    initial = current,
                    onSaved = onSaved,
                    onDeleted = onDeleted,
                    scrollState = scrollState,
                )
            }
        }
        EditorTopBarGlass(
            song = song,
            onBack = onBack,
            backdrop = topBarBackdrop,
            barAlpha = barAlpha,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun AlbumBackdrop(bitmap: ImageBitmap?) {
    val dark = LocalHyperDark.current
    val colors = MiuixTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "albumOrbs")
    val angleA by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(48000, easing = LinearEasing)),
        label = "orbitA",
    )
    val angleB by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(72000, easing = LinearEasing)),
        label = "orbitB",
    )
    Box(Modifier.fillMaxSize()) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(42.dp, BlurredEdgeTreatment.Unbounded)
                    .graphicsLayer {
                        scaleX = 1.22f
                        scaleY = 1.22f
                    },
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.primary.copy(alpha = 0.42f), colors.background),
                        ),
                    ),
            )
        }
        val scrim = if (dark) Color.Black else Color.White
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            scrim.copy(alpha = if (dark) 0.44f else 0.58f),
                            scrim.copy(alpha = if (dark) 0.60f else 0.72f),
                            scrim.copy(alpha = if (dark) 0.80f else 0.86f),
                        ),
                    ),
                ),
        )
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val base = minOf(w, h)
            fun orb(deg: Float, fx: Float, fy: Float, travel: Float, radiusFactor: Float, color: Color, alpha: Float) {
                if (alpha <= 0f) return
                val rad = deg * PI.toFloat() / 180f
                val cx = w * fx + cos(rad) * w * travel
                val cy = h * fy + sin(rad) * h * travel * 0.72f
                val radius = base * radiusFactor
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = alpha),
                            color.copy(alpha = alpha * 0.35f),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
            orb(angleA, 0.28f, 0.22f, 0.24f, 0.62f, colors.primary, if (dark) 0.30f else 0.32f)
            orb(angleB, 0.72f, 0.62f, 0.22f, 0.58f, colors.primary, if (dark) 0.24f else 0.22f)
            orb(angleA + 140f, 0.52f, 0.36f, 0.18f, 0.46f, Color.White, if (dark) 0.13f else 0.30f)
        }
    }
}

@Composable
private fun EditorTopBarGlass(
    song: Song,
    onBack: () -> Unit,
    backdrop: Backdrop,
    barAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val dividerColor = if (dark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f)
    val scrimColor = if (dark) Color(0xFF0F1116) else Color(0xFFF7F4EF)
    Box(modifier = modifier.fillMaxWidth()) {
        // 参考首页：内容未上滑时顶栏完全透明不遮挡任何文字；上滑到顶栏下方后才出现模糊玻璃与底部分界线。
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = barAlpha }
                .glassPanel(
                    backdrop = backdrop,
                    shape = GlassShape(0.dp),
                    style = GlassDefaults.style(dark),
                    material = GlassMaterials.puredThinGlass(dark),
                    stroke = null,
                    shadow = GlassShadows.Low,
                    shading = false,
                )
                .background(scrimColor.copy(alpha = if (dark) 0.52f else 0.60f)),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconAction(
                    onClick = onBack,
                    icon = MiuixIcons.Symbol.Back.toImageVector(),
                    contentDescription = "返回",
                    size = 42.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "编辑标签",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground,
                    )
                    Text(
                        text = song.path.substringAfterLast('/'),
                        fontSize = 11.sp,
                        color = colors.onBackgroundVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(song.format.uppercase().ifBlank { "AUDIO" }, colors.primary)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .graphicsLayer { alpha = barAlpha }
                    .background(dividerColor),
            )
        }
    }
}

@Composable
private fun EditorBody(
    song: Song,
    initial: Id3.Tag,
    onSaved: (String, String, String) -> Unit,
    onDeleted: () -> Unit,
    scrollState: ScrollState,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()

    val titleState = rememberTextFieldState(song.title.ifBlank { initial.title ?: "" })
    val artistState = rememberTextFieldState(song.artist.ifBlank { initial.artist ?: "" })
    val albumState = rememberTextFieldState(song.album.ifBlank { initial.album ?: "" })
    val albumArtistState = rememberTextFieldState(initial.albumArtist ?: "")
    val yearState = rememberTextFieldState(initial.year ?: "")
    val trackState = rememberTextFieldState(initial.track ?: "")
    val discState = rememberTextFieldState(initial.disc ?: "")
    val genreState = rememberTextFieldState(initial.genre ?: "")
    val commentState = rememberTextFieldState(initial.comment ?: "")
    val lyricsState = rememberTextFieldState(initial.lyrics ?: "")
    val adjustState = rememberTextFieldState("0")
    val historyQueryOffset = rememberTextFieldState("")

    var cover by remember(song.path) { mutableStateOf(initial.cover) }
    var bitmap by remember(song.path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(initial.cover, song.path) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                val embedded = initial.cover
                val bytes = if (embedded != null && embedded.isNotEmpty()) embedded else CoverReader.findCoverBytes(context, song.path)
                bytes?.let { decodeBitmap(it) }
            } catch (t: Throwable) {
                null
            }
        }
    }

    var saving by remember { mutableStateOf(false) }
    var showLyricsDialog by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }
    var showMoreDialog by remember { mutableStateOf(false) }
    var showReplaceCoverDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAdjustDialog by remember { mutableStateOf(false) }
    var propsText by remember { mutableStateOf<String?>(null) }
    var historyItems by remember { mutableStateOf<List<String>?>(null) }

    fun decodeAndSetCover(bytes: ByteArray?) {
        cover = bytes
        if (bytes == null) {
            bitmap = null
            return
        }
        scope.launch {
            bitmap = withContext(Dispatchers.IO) { decodeBitmap(bytes) }
        }
    }

    fun applyTagFields(t: Id3.Tag) {
        titleState.setTextAndPlaceCursorAtEnd(t.title ?: "")
        artistState.setTextAndPlaceCursorAtEnd(t.artist ?: "")
        albumState.setTextAndPlaceCursorAtEnd(t.album ?: "")
        albumArtistState.setTextAndPlaceCursorAtEnd(t.albumArtist ?: "")
        yearState.setTextAndPlaceCursorAtEnd(t.year ?: "")
        trackState.setTextAndPlaceCursorAtEnd(t.track ?: "")
        discState.setTextAndPlaceCursorAtEnd(t.disc ?: "")
        genreState.setTextAndPlaceCursorAtEnd(t.genre ?: "")
        commentState.setTextAndPlaceCursorAtEnd(t.comment ?: "")
        lyricsState.setTextAndPlaceCursorAtEnd(t.lyrics ?: "")
        decodeAndSetCover(t.cover)
    }

    fun toast(message: String) {
        Toast.makeText(context, tr(message), Toast.LENGTH_SHORT).show()
    }

    fun autoFill(result: MusicApi.Result?) {
        if (result == null || !Prefs.tagSourceCombo(context)) return
        if (titleState.text.isBlank() && result.title.isNotBlank()) titleState.setTextAndPlaceCursorAtEnd(result.title)
        if (artistState.text.isBlank() && result.artist.isNotBlank()) {
            artistState.setTextAndPlaceCursorAtEnd(result.artist)
        }
        if (albumState.text.isBlank() && result.album.isNotBlank()) albumState.setTextAndPlaceCursorAtEnd(result.album)
        if (yearState.text.isBlank() && result.year.isNotBlank()) yearState.setTextAndPlaceCursorAtEnd(result.year)
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        if (raw == null) null else SongActions.limitCover(context, raw) to decodeBitmap(SongActions.limitCover(context, raw))
                    } catch (t: Throwable) {
                        null
                    }
                }
                if (result == null) {
                    toast("读取图片失败")
                } else {
                    cover = result.first
                    bitmap = result.second
                }
            }
        }
    }

    val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    try {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
                        decodeLrcBytes(bytes)
                    } catch (_: Throwable) {
                        null
                    }
                }
                if (text == null) {
                    toast("读取 LRC 文件失败")
                } else {
                    lyricsState.setTextAndPlaceCursorAtEnd(text)
                    toast("已导入 LRC 歌词")
                }
            }
        }
    }

    fun saveLrcNow() {
        val lyrics = lyricsState.text.toString()
        if (lyrics.isBlank()) {
            toast("当前没有可保存的歌词")
            return
        }
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                LyricProcessor.saveLrc(
                    context,
                    song.path,
                    titleState.text.toString().trim(),
                    artistState.text.toString().trim(),
                    lyrics,
                )
            }
            if (file != null) toast("歌词已保存：${file.absolutePath}") else toast("保存 LRC 失败，请检查存储权限")
        }
    }

    fun doSave() {
        if (saving) return
        saving = true
        val newTag = Id3.Tag().apply {
            title = titleState.text.toString().trim()
            artist = artistState.text.toString().trim()
            album = albumState.text.toString().trim()
            albumArtist = albumArtistState.text.toString().trim()
            year = yearState.text.toString().trim()
            track = trackState.text.toString().trim()
            disc = discState.text.toString().trim()
            genre = genreState.text.toString().trim()
            comment = commentState.text.toString().trim()
            lyrics = lyricsState.text.toString()
            this.cover = cover
        }
        if (Prefs.write163Key(context) && newTag.comment.isNotBlank() && !newTag.comment.startsWith("163 key")) {
            newTag.comment = "163 key(Don't modify):" + newTag.comment
        }
        scope.launch {
            var err: String? = null
            var lrcSaved: Boolean? = null
            val ok = withContext(Dispatchers.IO) {
                try {
                    TagIO.write(song.path, newTag, Prefs.id3Version(context))
                    TagHistory.add(context, song.path, "编辑标签")
                    try {
                        MediaScannerConnection.scanFile(context.applicationContext, arrayOf(song.path), null, null)
                    } catch (ignored: Throwable) {
                    }
                    if (Prefs.lrcSaveWithTags(context) && newTag.lyrics.isNotBlank()) {
                        lrcSaved = LyricProcessor.saveLrc(
                            context,
                            song.path,
                            newTag.title,
                            newTag.artist,
                            newTag.lyrics,
                        ) != null
                    }
                    true
                } catch (t: Throwable) {
                    err = t.message ?: "保存失败"
                    false
                }
            }
            if (ok) {
                LocalCoverStore.invalidate(context, song.path)
            }
            saving = false
            val message = when {
                !ok -> "保存失败：${err ?: "未知错误"}"
                lrcSaved == false -> "标签已保存，但 LRC 文件保存失败"
                lrcSaved == true -> "标签与 LRC 歌词已保存"
                else -> "标签已保存"
            }
            toast(message)
            if (ok) onSaved(newTag.title ?: "", newTag.artist ?: "", newTag.album ?: "")
        }
    }

    val tone = remember(bitmap) { albumTone(bitmap, colors.primary) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxSize()) {
    AlbumBackdrop(bitmap)
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(statusTop + 78.dp))
            CoverHero(
                song = song,
                shownTitle = titleState.text.toString().ifBlank { song.title },
                shownArtist = artistState.text.toString().ifBlank { song.artist },
                bitmap = bitmap,
                hasCover = cover != null,
                tone = tone,
                onPickCover = {
                    showReplaceCoverDialog = true
                },
                onRemoveCover = { decodeAndSetCover(null) },
            )

            // 快捷按钮：歌词 / 搜索封面 / 更多 / 保存
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassPillButton(
                    onClick = { showLyricsDialog = true },
                    cornerRadius = 19.dp,
                    tint = tone.button,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text("搜歌词", color = tone.onButton, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                GlassPillButton(
                    onClick = { showCoverDialog = true },
                    cornerRadius = 19.dp,
                    tint = tone.button,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text("搜封面", color = tone.onButton, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                GlassPillButton(
                    onClick = { showMoreDialog = true },
                    cornerRadius = 19.dp,
                    tint = tone.button,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Icon(
                        MiuixIcons.Symbol.More.toImageVector(),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = tone.onButton,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("更多", color = tone.onButton, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                GlassPillButton(
                    onClick = { doSave() },
                    enabled = !saving,
                    cornerRadius = 19.dp,
                    tint = tone.button,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(if (saving) "保存中…" else "保存", color = tone.onButton, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("基础信息")
            Spacer(Modifier.height(10.dp))
            HyperCard(insideMargin = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HyperTextField(state = titleState, label = "标题", cornerRadius = 16.dp)
                    HyperTextField(state = artistState, label = "艺术家", cornerRadius = 16.dp)
                    HyperTextField(state = albumState, label = "专辑", cornerRadius = 16.dp)
                    HyperTextField(state = albumArtistState, label = "专辑艺术家", cornerRadius = 16.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) {
                            HyperTextField(state = yearState, label = "年份", cornerRadius = 16.dp)
                        }
                        Box(Modifier.weight(1f)) {
                            HyperTextField(state = trackState, label = "音轨号", cornerRadius = 16.dp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) {
                            HyperTextField(state = discState, label = "碟号", cornerRadius = 16.dp)
                        }
                        Box(Modifier.weight(1f)) {
                            HyperTextField(state = genreState, label = "风格", cornerRadius = 16.dp)
                        }
                    }
                    HyperTextField(state = commentState, label = "注释", cornerRadius = 16.dp, maxLines = 3)
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("歌词")
            Spacer(Modifier.height(10.dp))
            HyperCard(insideMargin = PaddingValues(16.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "LRC 歌词",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        GlassPillButton(
                            onClick = { showLyricsDialog = true },
                            cornerRadius = 18.dp,
                            tint = tone.button,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(38.dp),
                        ) {
                            Text("搜歌词", color = tone.onButton, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BasicTextField(
                        state = lyricsState,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(
                            color = colors.onSurface,
                            fontSize = 14.sp,
                            lineHeight = 23.sp,
                        ),
                        cursorBrush = SolidColor(colors.primary),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LyricsToolChip("格式化时间轴") {
                            lyricsState.setTextAndPlaceCursorAtEnd(LyricTools.formatTimestamps(lyricsState.text.toString()))
                        }
                        LyricsToolChip("删除时间轴") {
                            lyricsState.setTextAndPlaceCursorAtEnd(LyricTools.removeTimestamps(lyricsState.text.toString()))
                        }
                        LyricsToolChip("删除空行") {
                            lyricsState.setTextAndPlaceCursorAtEnd(LyricTools.removeEmptyLines(lyricsState.text.toString()))
                        }
                        LyricsToolChip("删除头部") {
                            lyricsState.setTextAndPlaceCursorAtEnd(LyricTools.removeHeaderTags(lyricsState.text.toString()))
                        }
                        LyricsToolChip("调整时间轴") { showAdjustDialog = true }
                        LyricsToolChip("繁转简") {
                            lyricsState.setTextAndPlaceCursorAtEnd(TsConvert.toSimplified(lyricsState.text.toString()))
                        }
                        LyricsToolChip("简转繁") {
                            lyricsState.setTextAndPlaceCursorAtEnd(TsConvert.toTraditional(lyricsState.text.toString()))
                        }
                        LyricsToolChip("另存为 LRC") { saveLrcNow() }
                        LyricsToolChip("从 LRC 导入") {
                            try {
                                lrcPicker.launch(arrayOf("*/*"))
                            } catch (_: Throwable) {
                                toast("无法打开文件选择器")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
        SaveBar(saving = saving, tone = tone, onSave = { doSave() })
    }

    // ===================== 弹窗区 =====================
    Dialogs(
        song = song,
        scope = scope,
        showLyricsDialog = showLyricsDialog,
        onDismissLyrics = { showLyricsDialog = false },
        onPickLyrics = { text, result ->
            lyricsState.setTextAndPlaceCursorAtEnd(text)
            autoFill(result)
            showLyricsDialog = false
        },
        showCoverDialog = showCoverDialog,
        onDismissCover = { showCoverDialog = false },
        onPickCoverBytes = { bytes, result ->
            decodeAndSetCover(bytes)
            autoFill(result)
            showCoverDialog = false
        },
        showReplaceCoverDialog = showReplaceCoverDialog,
        onDismissReplaceCover = { showReplaceCoverDialog = false },
        onPickLocalCover = {
            showReplaceCoverDialog = false
            try {
                imagePicker.launch("image/*")
            } catch (_: Throwable) {
                toast("无法打开图片选择器")
            }
        },
        onOpenOnlineCover = {
            showReplaceCoverDialog = false
            showCoverDialog = true
        },
        showMoreDialog = showMoreDialog,
        onDismissMore = { showMoreDialog = false },
        onReset = {
            showMoreDialog = false
            scope.launch {
                val t = withContext(Dispatchers.IO) {
                    try {
                        TagIO.read(song.path)
                    } catch (_: Throwable) {
                        null
                    }
                }
                if (t != null) {
                    applyTagFields(t)
                    toast("已重新读取文件标签")
                } else toast("重新读取失败")
            }
        },
        onPlay = {
            showMoreDialog = false
            val playing = LocalAudioPlayer.toggle(context, song.path)
            toast(if (playing) "正在播放" else "已停止播放")
        },
        onDelete = {
            showMoreDialog = false
            showDeleteConfirm = true
        },
        onShare = {
            showMoreDialog = false
            SongActions.share(context, song)?.let { toast(it) }
        },
        onProps = { media ->
            showMoreDialog = false
            propsText = SongActions.properties(context, song, media)
        },
        onReplaceCover = {
            showMoreDialog = false
            showReplaceCoverDialog = true
        },
        onFixEncoding = {
            showMoreDialog = false
            scope.launch {
                val t = withContext(Dispatchers.IO) {
                    try {
                        val read = TagIO.read(song.path)
                        SongActions.fixTagEncoding(read)
                    } catch (_: Throwable) {
                        null
                    }
                }
                if (t != null) {
                    applyTagFields(t)
                    toast("已尝试修正乱码，请检查字段后保存")
                } else toast("编码修正失败")
            }
        },
        onClearAll = {
            showMoreDialog = false
            showClearConfirm = true
        },
        onHistory = {
            showMoreDialog = false
            historyItems = try {
                TagHistory.list(context, song.path)
            } catch (_: Throwable) {
                emptyList()
            }
        },
    )

    // 清除所有标签确认
    GlassDialog(
        onDismissRequest = { showClearConfirm = false },
        show = showClearConfirm,
        backdrop = LocalPageBackdrop.current,
        title = tr("清除所有标签"),
        summary = tr("将清空当前表单中的标题、艺术家、专辑、歌词与封面等内容，保存后才会写入文件。"),
        content = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassDialogButton(
                    onClick = { showClearConfirm = false },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("取消", fontSize = 14.sp) }
                GlassDialogButton(
                    onClick = {
                        showClearConfirm = false
                        val empty = Id3.Tag()
                        applyTagFields(empty)
                        toast("已清空所有标签字段，保存后生效")
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Destructive,
                ) { Text("清空", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        },
    )

    // 删除文件确认
    GlassDialog(
        onDismissRequest = { showDeleteConfirm = false },
        show = showDeleteConfirm,
        backdrop = LocalPageBackdrop.current,
        title = tr("删除文件"),
        summary = tr("${File(song.path).name}\n仅移除手机中的音频文件，操作无法撤销。"),
        content = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassDialogButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("取消", fontSize = 14.sp) }
                GlassDialogButton(
                    onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                try {
                                    val deleted = File(song.path).delete()
                                    if (deleted) {
                                        MediaScannerConnection.scanFile(context, arrayOf(song.path), null, null)
                                        LocalCoverStore.invalidate(context, song.path)
                                    }
                                    deleted
                                } catch (_: Throwable) {
                                    false
                                }
                            }
                            if (ok) {
                                toast("文件已删除")
                                LocalAudioPlayer.stop()
                                onDeleted()
                            } else {
                                toast("无法删除该文件，请检查存储权限或文件是否被占用")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Destructive,
                ) { Text("删除", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
        },
    )

    // 调整时间轴
    GlassDialog(
        onDismissRequest = { showAdjustDialog = false },
        show = showAdjustDialog,
        backdrop = LocalPageBackdrop.current,
        title = tr("调整时间轴"),
        summary = tr("输入偏移秒数，正数向后延后，负数向前提前，例如 1.5 或 -0.8。"),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HyperTextField(state = adjustState, label = "偏移秒数")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = { showAdjustDialog = false },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Normal,
                    ) { Text("取消", fontSize = 14.sp) }
                    GlassDialogButton(
                        onClick = {
                            val sec = adjustState.text.toString().trim().toDoubleOrNull()
                            showAdjustDialog = false
                            if (sec == null) {
                                toast("请输入有效的数字秒数")
                            } else {
                                lyricsState.setTextAndPlaceCursorAtEnd(
                                    LyricTools.shiftTimestamps(lyricsState.text.toString(), (sec * 1000).toLong()),
                                )
                                toast("时间轴已调整")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("应用", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        },
    )

    // 属性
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
                Text(propsText ?: "", fontSize = 12.sp, lineHeight = 19.sp, color = colors.onSurface)
            }
            Spacer(Modifier.height(10.dp))
            GlassDialogButton(
                onClick = { propsText = null },
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) { Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        },
    )

    // 标签历史
    GlassDialog(
        onDismissRequest = { historyItems = null },
        show = historyItems != null,
        backdrop = LocalPageBackdrop.current,
        title = tr("标签历史"),
        summary = tr("该歌曲最近保存标签的记录"),
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val items = historyItems ?: emptyList()
                if (items.isEmpty()) {
                    Text("暂无标签历史记录", fontSize = 13.sp, color = colors.onSurfaceVariantSummary)
                } else {
                    for (item in items) {
                        Text(item, fontSize = 12.sp, color = colors.onSurface, lineHeight = 18.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            GlassDialogButton(
                onClick = { historyItems = null },
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) { Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        },
    )
    }
}

@Composable
private fun Dialogs(
    song: Song,
    scope: kotlinx.coroutines.CoroutineScope,
    showLyricsDialog: Boolean,
    onDismissLyrics: () -> Unit,
    onPickLyrics: (String, MusicApi.Result?) -> Unit,
    showCoverDialog: Boolean,
    onDismissCover: () -> Unit,
    onPickCoverBytes: (ByteArray, MusicApi.Result?) -> Unit,
    showReplaceCoverDialog: Boolean,
    onDismissReplaceCover: () -> Unit,
    onPickLocalCover: () -> Unit,
    onOpenOnlineCover: () -> Unit,
    showMoreDialog: Boolean,
    onDismissMore: () -> Unit,
    onReset: () -> Unit,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onProps: (Boolean) -> Unit,
    onReplaceCover: () -> Unit,
    onFixEncoding: () -> Unit,
    onClearAll: () -> Unit,
    onHistory: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    LyricsDialog(
        song = song,
        show = showLyricsDialog,
        onDismiss = onDismissLyrics,
        onPick = onPickLyrics,
    )
    CoverDialog(
        song = song,
        scope = scope,
        show = showCoverDialog,
        onDismiss = onDismissCover,
        onPick = onPickCoverBytes,
    )
    GlassDialog(
        onDismissRequest = onDismissReplaceCover,
        show = showReplaceCoverDialog,
        backdrop = LocalPageBackdrop.current,
        title = tr("替换专辑封面"),
        summary = tr("选择本地图片，或在线搜索后写入封面"),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassDialogButton(
                    onClick = onPickLocalCover,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                ) { Text("从本地选择图片", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                GlassDialogButton(
                    onClick = onOpenOnlineCover,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("在线搜索封面", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                GlassDialogButton(
                    onClick = onDismissReplaceCover,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("取消", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            }
        },
    )
    GlassDialog(
        onDismissRequest = onDismissMore,
        show = showMoreDialog,
        backdrop = LocalPageBackdrop.current,
        title = tr("更多操作"),
        summary = "${song.title.ifBlank { File(song.path).name }}",
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassDialogButton(onClick = onReset, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("重置（重新读取文件）", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = onPlay, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text(if (LocalAudioPlayer.isPlaying(song.path)) "暂停播放" else "播放音乐", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = onReplaceCover, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("替换专辑封面", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = onFixEncoding, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("编码修正", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = onClearAll, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("清除所有标签", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = onHistory, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("标签历史", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = onShare, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("分享", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = { onProps(false) }, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("属性", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = { onProps(true) }, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("属性（媒体库）", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                GlassDialogButton(onClick = onDelete, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Destructive) {
                    Text("删除文件", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                GlassDialogButton(onClick = onDismissMore, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
                    Text("取消", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        },
    )
}

@Composable
private fun LyricsToolChip(label: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .frostedGlassPanel(cornerRadius = 17.dp, shadowElevation = 4.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
    }
}

private data class AlbumTone(
    val button: Color,
    val onButton: Color,
    val glow: Color,
)

/** 从专辑封面提取低饱和中性色，用于编辑页按钮与保存栏，让整体配色与封面保持和谐。 */
private fun albumTone(bitmap: ImageBitmap?, fallback: Color): AlbumTone {
    try {
        if (bitmap != null) {
            val bmp = bitmap.asAndroidBitmap()
            val w = bmp.width
            val h = bmp.height
            if (w > 0 && h > 0) {
                val stepX = (w / 12).coerceAtLeast(1)
                val stepY = (h / 12).coerceAtLeast(1)
                var r = 0.0
                var g = 0.0
                var b = 0.0
                var count = 0
                var y = stepY / 2
                while (y < h) {
                    var x = stepX / 2
                    while (x < w) {
                        val pixel = bmp.getPixel(x, y)
                        r += AndroidColor.red(pixel)
                        g += AndroidColor.green(pixel)
                        b += AndroidColor.blue(pixel)
                        count++
                        x += stepX
                    }
                    y += stepY
                }
                if (count > 0) {
                    val hsv = floatArrayOf(0f, 0f, 0f)
                    AndroidColor.RGBToHSV(
                        (r / count).toInt().coerceIn(0, 255),
                        (g / count).toInt().coerceIn(0, 255),
                        (b / count).toInt().coerceIn(0, 255),
                        hsv,
                    )
                    hsv[1] = (hsv[1] * 0.52f + 0.05f).coerceIn(0.16f, 0.40f)
                    hsv[2] = hsv[2].coerceIn(0.34f, 0.46f)
                    val button = Color(AndroidColor.HSVToColor(hsv))
                    hsv[2] = 0.64f
                    val glow = Color(AndroidColor.HSVToColor(hsv))
                    return AlbumTone(button = button, onButton = Color.White, glow = glow)
                }
            }
        }
    } catch (_: Throwable) {
    }
    val hsv = floatArrayOf(0f, 0f, 0f)
    AndroidColor.colorToHSV(fallback.toArgb(), hsv)
    hsv[1] = (hsv[1] * 0.45f).coerceIn(0.14f, 0.36f)
    hsv[2] = hsv[2].coerceIn(0.36f, 0.46f)
    val button = Color(AndroidColor.HSVToColor(hsv))
    hsv[2] = 0.64f
    return AlbumTone(button = button, onButton = Color.White, glow = Color(AndroidColor.HSVToColor(hsv)))
}

@Composable
private fun CoverHero(
    song: Song,
    shownTitle: String,
    shownArtist: String,
    bitmap: ImageBitmap?,
    hasCover: Boolean,
    tone: AlbumTone,
    onPickCover: () -> Unit,
    onRemoveCover: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tone.button),
    ) {
        // 用专辑封面中心放大并模糊后的画面作为背景
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(30.dp, BlurredEdgeTreatment.Unbounded)
                    .graphicsLayer {
                        scaleX = 1.7f
                        scaleY = 1.7f
                        alpha = 0.96f
                    },
            )
        }
        // 暗色渐变保证标题与按钮文字清晰
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.26f),
                            Color.Black.copy(alpha = 0.42f),
                            Color.Black.copy(alpha = 0.52f),
                        ),
                    ),
                ),
        )
        // 右侧三个半圆与柔和光晕
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w + h * 0.16f
            data class Halo(val cy: Float, val radius: Float, val strength: Float)
            val halos = listOf(
                Halo(h * 0.06f, h * 0.66f, 0.20f),
                Halo(h * 0.50f, h * 0.84f, 0.16f),
                Halo(h * 0.98f, h * 0.58f, 0.18f),
            )
            halos.forEach { halo ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tone.glow.copy(alpha = halo.strength),
                            tone.glow.copy(alpha = halo.strength * 0.55f),
                            Color.Transparent,
                        ),
                        center = Offset(cx, halo.cy),
                        radius = halo.radius * 1.28f,
                    ),
                    radius = halo.radius * 1.28f,
                    center = Offset(cx, halo.cy),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.075f),
                    radius = halo.radius,
                    center = Offset(cx, halo.cy),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "专辑封面",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Icon(
                        MiuixIcons.Symbol.Music.toImageVector(),
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = shownTitle.ifBlank { "未知标题" },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = shownArtist.ifBlank { "未知艺术家" },
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(song.format.uppercase().ifBlank { "AUDIO" }, Color.White)
                    if (song.duration > 0) StatusPill(formatDuration(song.duration), Color.White)
                    if (!song.writable) StatusPill("只读", Color.White)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroAction(
                        text = "换封面",
                        icon = MiuixIcons.Symbol.AddImage.toImageVector(),
                        onClick = onPickCover,
                    )
                    if (hasCover) {
                        HeroAction(
                            text = "移除",
                            icon = MiuixIcons.Symbol.CloseSmall.toImageVector(),
                            onClick = onRemoveCover,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroAction(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .frostedGlassPanel(cornerRadius = 16.dp, dark = true, shadowElevation = 4.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = Color.White,
        )
        Spacer(Modifier.width(4.dp))
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

@Composable
private fun SaveBar(saving: Boolean, tone: AlbumTone, onSave: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val barScrim = if (LocalHyperDark.current) Color.Black else Color.White
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, barScrim.copy(alpha = 0.62f)),
                ),
            )
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        GlassPillButton(
            onClick = onSave,
            enabled = !saving,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            cornerRadius = 26.dp,
            tint = tone.button,
        ) {
            if (saving) {
                LoadingDots(tone.onButton)
                Spacer(Modifier.width(8.dp))
                Text("正在保存…", color = tone.onButton, fontWeight = FontWeight.SemiBold)
            } else {
                Icon(
                    MiuixIcons.Symbol.CheckCircleFill.toImageVector(),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = tone.onButton,
                )
                Spacer(Modifier.width(6.dp))
                Text("保存标签", color = tone.onButton, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun LyricsDialog(
    song: Song,
    show: Boolean,
    onDismiss: () -> Unit,
    onPick: (String, MusicApi.Result?) -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val queryState = rememberTextFieldState(
        buildSearchQuery(context, song.title, song.artist, song.path),
    )
    var searching by remember { mutableStateOf(false) }
    var fetching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<MusicApi.Result>?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var initialized by remember { mutableStateOf(false) }

    fun doSearch() {
        val keyword = queryState.text.toString().trim()
        if (keyword.isEmpty()) {
            message = "请输入歌名或歌手"
            return
        }
        if (searching) return
        searching = true
        message = null
        results = null
        scope.launch {
            try {
                val limit = Prefs.searchLimit(context).coerceIn(5, 40)
                val list = withContext(Dispatchers.IO) {
                    MusicSearchService.search(context.applicationContext, keyword, 0, limit, MusicSearchService.MODE_LYRICS)
                }
                results = list ?: emptyList()
                if (list.isNullOrEmpty()) message = "没有搜索到相关歌词"
            } catch (t: Throwable) {
                message = "搜索失败：${t.message ?: "网络异常"}"
            }
            searching = false
        }
    }

    LaunchedEffect(show) {
        if (show) {
            queryState.setTextAndPlaceCursorAtEnd(buildSearchQuery(context, song.title, song.artist, song.path))
            doSearch()
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = tr("在线搜索歌词"),
        summary = tr("从已启用的音源检索，并按歌词下载设置自动处理"),
        content = {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        HyperTextField(
                            state = queryState,
                            label = "歌名 歌手",
                            cornerRadius = 16.dp,
                            modifier = Modifier.height(50.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    GlassPillButton(
                        onClick = { doSearch() },
                        enabled = !searching && !fetching,
                        cornerRadius = 16.dp,
                        tint = colors.primary,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.height(50.dp),
                    ) {
                        if (searching) {
                            LoadingDots(Color.White)
                        } else {
                            Text("搜索", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                message?.let {
                    Text(
                        text = it,
                        fontSize = 12.sp,
                        color = if (it.startsWith("搜索失败")) colors.error else colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                results?.let { list ->
                    if (list.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(list) { _, result ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.surfaceVariant.copy(alpha = 0.72f))
                                        .clickable(enabled = !fetching) {
                                            fetching = true
                                            message = "正在获取歌词…"
                                            scope.launch {
                                                try {
                                                    val text = withContext(Dispatchers.IO) {
                                                        var main = MusicApi.fetchLyrics(result)
                                                        if (!main.isNullOrBlank()) {
                                                            if (Prefs.lyricsTranslation(context) && result.source.contains("netease", true)) {
                                                                val lyrId = result.id
                                                                if (lyrId > 0) {
                                                                    val tr = MusicApi.lyricsNetEaseTranslation(lyrId)
                                                                    if (!tr.isNullOrBlank()) main = LyricProcessor.mergeTranslation(main, tr)
                                                                }
                                                            }
                                                            LyricProcessor.applyPrefs(context, main)
                                                        } else null
                                                    }
                                                    if (text.isNullOrBlank()) {
                                                        message = "该结果没有可用歌词"
                                                    } else {
                                                        onPick(text, result)
                                                    }
                                                } catch (t: Throwable) {
                                                    message = "获取歌词失败：${t.message ?: "网络异常"}"
                                                }
                                                fetching = false
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = result.title.ifBlank { "未知歌曲" },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOf(
                                                result.artist.ifBlank { "未知歌手" },
                                                result.album.ifBlank { "未知专辑" },
                                                sourceLabel(result.source),
                                            ).joinToString(" · "),
                                            fontSize = 11.sp,
                                            color = colors.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp),
                                        )
                                    }
                                    if (fetching) {
                                        LoadingDots(colors.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GlassDialogButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        },
    )
}

@Composable
private fun CoverDialog(
    song: Song,
    scope: kotlinx.coroutines.CoroutineScope,
    show: Boolean,
    onDismiss: () -> Unit,
    onPick: (ByteArray, MusicApi.Result?) -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val queryState = rememberTextFieldState(
        buildSearchQuery(context, song.title, song.artist, song.path),
    )
    var searching by remember { mutableStateOf(false) }
    var fetching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<MusicApi.Result>?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun doSearch() {
        val keyword = queryState.text.toString().trim()
        if (keyword.isEmpty()) {
            message = "请输入歌名或歌手"
            return
        }
        if (searching) return
        searching = true
        message = null
        results = null
        scope.launch {
            try {
                val limit = Prefs.searchLimit(context).coerceIn(5, 40)
                val list = withContext(Dispatchers.IO) {
                    MusicSearchService.search(context.applicationContext, keyword, 0, limit, MusicSearchService.MODE_COVER)
                }
                results = list ?: emptyList()
                if (list.isNullOrEmpty()) message = "没有搜索到相关封面"
            } catch (t: Throwable) {
                message = "搜索失败：${t.message ?: "网络异常"}"
            }
            searching = false
        }
    }

    LaunchedEffect(show) {
        if (show) {
            queryState.setTextAndPlaceCursorAtEnd(buildSearchQuery(context, song.title, song.artist, song.path))
            doSearch()
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = tr("在线搜索封面"),
        summary = tr("从已启用的音源检索专辑封面，点击即可替换"),
        content = {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        HyperTextField(
                            state = queryState,
                            label = "歌名 歌手",
                            cornerRadius = 16.dp,
                            modifier = Modifier.height(50.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    GlassPillButton(
                        onClick = { doSearch() },
                        enabled = !searching && !fetching,
                        cornerRadius = 16.dp,
                        tint = colors.primary,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.height(50.dp),
                    ) {
                        if (searching) LoadingDots(Color.White) else Text("搜索", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
                message?.let {
                    Text(
                        text = it,
                        fontSize = 12.sp,
                        color = if (it.startsWith("搜索失败")) colors.error else colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                results?.let { list ->
                    if (list.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(list) { _, result ->
                                val thumb = rememberRemoteImage(result.coverUrl, maxPx = 140)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.surfaceVariant.copy(alpha = 0.72f))
                                        .clickable(enabled = !fetching) {
                                            fetching = true
                                            message = "正在下载封面…"
                                            scope.launch {
                                                try {
                                                    val bytes = withContext(Dispatchers.IO) {
                                                        val path = MusicApi.downloadCoverToCache(context.cacheDir, result)
                                                        if (path.isNullOrBlank()) null else {
                                                            val f = File(path)
                                                            if (f.isFile) SongActions.limitCover(context, f.readBytes()) else null
                                                        }
                                                    }
                                                    if (bytes == null || bytes.isEmpty()) {
                                                        message = "封面下载失败，请换一个结果试试"
                                                    } else {
                                                        onPick(bytes, result)
                                                    }
                                                } catch (t: Throwable) {
                                                    message = "封面下载失败：${t.message ?: "网络异常"}"
                                                }
                                                fetching = false
                                            }
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.linearGradient(gradientForSong(result.title + result.artist))),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (thumb != null) {
                                            Image(thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                        } else {
                                            Icon(MiuixIcons.Symbol.Music.toImageVector(), null, Modifier.size(24.dp), tint = Color.White)
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = result.title.ifBlank { "未知歌曲" },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOf(
                                                result.artist.ifBlank { "未知歌手" },
                                                result.album.ifBlank { "未知专辑" },
                                                sourceLabel(result.source),
                                            ).joinToString(" · "),
                                            fontSize = 11.sp,
                                            color = colors.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp),
                                        )
                                    }
                                    if (fetching) LoadingDots(colors.primary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GlassDialogButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            }
        },
    )
}

private fun buildSearchQuery(context: android.content.Context, title: String, artist: String, path: String): String {
    val name = title.ifBlank { File(path).nameWithoutExtension }
    return when (Prefs.searchCondition(context)) {
        1 -> name
        2 -> File(path).name
        else -> listOf(name, artist).filter { it.isNotBlank() }.joinToString(" ")
    }
}

private fun sourceLabel(source: String): String = when {
    source.contains("netease", ignoreCase = true) -> "网易云"
    source.contains("qq", ignoreCase = true) -> "QQ 音乐"
    source.contains("kugou", ignoreCase = true) -> "酷狗"
    else -> source.ifBlank { "在线音源" }
}

private fun decodeLrcBytes(bytes: ByteArray): String {
    if (bytes.size >= 2) {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        if (b0 == 0xFF && b1 == 0xFE) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        if (b0 == 0xFE && b1 == 0xFF) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
    }
    if (bytes.size >= 3) {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        if (b0 == 0xEF && b1 == 0xBB && b2 == 0xBF) return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
    }
    val utf8 = String(bytes, Charsets.UTF_8)
    if (!utf8.contains('\uFFFD')) return utf8
    return try {
        String(bytes, Charset.forName("GBK"))
    } catch (_: Throwable) {
        utf8
    }
}

private fun decodeBitmap(bytes: ByteArray, maxPx: Int = 720): ImageBitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        null
    } else {
        var sample = 1
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
    }
} catch (t: Throwable) {
    null
}
