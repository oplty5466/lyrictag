package com.xjcheng.musictageditor.glass.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xjcheng.musictageditor.glass.AppInfo
import com.xjcheng.musictageditor.glass.R
import com.xjcheng.musictageditor.glass.data.ErrorLog
import com.xjcheng.musictageditor.glass.data.FeedbackApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.CheckCircleFill
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
private fun SubPageScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconAction(
                onClick = onBack,
                icon = MiuixIcons.Symbol.Back.toImageVector(),
                contentDescription = "返回",
                size = 42.dp,
            )
            Spacer(Modifier.width(12.dp))
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
        }
        content()
    }
}

/* ===================== 捐赠支持 ===================== */

@Composable
fun DonateScreen(onBack: () -> Unit) {
    SubPageScaffold(title = "捐赠支持", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
        ) {
            DonateInlineSection()
        }
    }
}

/** 捐献支持内容：嵌入「关于本应用」页面，也可作为独立页面内容复用。 */
@Composable
fun DonateInlineSection() {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HyperCard(insideMargin = PaddingValues(20.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.primary.copy(alpha = if (dark) 0.24f else 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        MiuixIcons.Symbol.CheckCircleFill.toImageVector(),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = colors.primary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("感谢支持「歌词标签」的持续维护", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(
                    "UI 与前端：洛　后端与测试：小林",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }

        DonateQrCard(
            title = tr("支付宝"),
            subtitle = "打开支付宝扫一扫",
            painter = painterResource(R.drawable.donate_new),
        )
        DonateQrCard(
            title = tr("微信"),
            subtitle = "打开微信扫一扫或长按识别",
            painter = painterResource(R.drawable.wechat_donate),
        )

        Text(
            "捐赠完全自愿，金额不限，感谢你支持二创作者。",
            fontSize = 12.sp,
            color = colors.onSurfaceVariantSummary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun DonateQrCard(title: String, subtitle: String, painter: androidx.compose.ui.graphics.painter.Painter) {
    val colors = MiuixTheme.colorScheme
    HyperCard(insideMargin = PaddingValues(18.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painter,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

/* ===================== 操作指南 ===================== */

@Composable
fun GuideScreen(onBack: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val items = listOf(
        "主页" to "顶部显示每日一言；搜索按钮展开为搜索框，支持本地搜索历史；下拉列表刷新媒体库；长按歌曲进入多选，可批量删除与批量匹配。",
        "编辑标签" to "点击歌曲进入编辑页；可修改标题、艺术家、专辑、年份、音轨号、碟号、风格与注释，支持搜歌词、搜封面、替换封面、编码修正、标签历史与 LRC 导入导出。",
        "音乐下载" to "同时搜索网易云与 QQ 音乐，切换音源对比结果；点击试听，选择音质下载；登录后可获取更高音质。",
        "设置" to "可调整主题与配色、歌曲列表图片、标签源、歌词下载处理、LRC 规则、音频过滤与杂项参数。",
    )
    SubPageScaffold(title = "操作指南", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items.forEachIndexed { index, (title, body) ->
                HyperCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${index + 1}. $title",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(body, fontSize = 13.sp, lineHeight = 21.sp, color = colors.onSurfaceVariantSummary)
                    }
                }
            }
        }
    }
}

/* ===================== 版本信息 ===================== */

@Composable
fun VersionScreen(onBack: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    SubPageScaffold(title = "版本", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
        ) {
            HyperCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("歌词标签", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text("版本：${AppInfo.VERSION_NAME}", fontSize = 13.sp, color = colors.onSurface)
                    Text("构建号：${AppInfo.VERSION_CODE}", fontSize = 13.sp, color = colors.onSurface)
                    Text(
                        "Android 原生 / Kotlin + Jetpack Compose / Miuix",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Text(
                        "内部测试版本，不连接公测更新服务器。",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}

/* ===================== 用户反馈 / 错误报告 ===================== */

@Composable
fun FeedbackScreen(mode: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val isError = mode == "error"
    val contentState = rememberTextFieldState(if (isError) "错误报告" else "")
    val contactState = rememberTextFieldState("")
    var images by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var attachLogs by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            images = (images + uris).distinctBy { it.toString() }.take(5)
        }
    }

    SubPageScaffold(title = if (isError) "错误报告" else "用户反馈", onBack = { if (!sending) onBack() }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HyperCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (isError) "描述问题发生的过程" else "描述遇到的问题或建议",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    HyperTextField(
                        state = contentState,
                        label = if (isError) "问题描述" else "反馈内容",
                        minLines = 4,
                        maxLines = 8,
                        cornerRadius = 16.dp,
                    )
                    HyperTextField(
                        state = contactState,
                        label = "联系方式（选填）",
                        cornerRadius = 16.dp,
                    )
                }
            }

            HyperCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "图片（${images.size}/5）",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (images.isNotEmpty()) {
                            Text(
                                "清空",
                                fontSize = 12.sp,
                                color = colors.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { images = emptyList() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    val cells = images.map<Uri, Uri?> { it } +
                        if (images.size < 5) listOf<Uri?>(null) else emptyList()
                    cells.chunked(3).forEach { rowCells ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            rowCells.forEach { uri ->
                                if (uri == null) {
                                    Box(
                                        modifier = Modifier
                                            .size(78.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, colors.onSurface.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                                            .background(colors.onSurface.copy(alpha = 0.04f))
                                            .clickable { picker.launch("image/*") },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("＋", fontSize = 20.sp, color = colors.onSurfaceVariantSummary)
                                            Text("图片", fontSize = 11.sp, color = colors.onSurfaceVariantSummary)
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(78.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.surfaceContainerHigh),
                                    ) {
                                        UriThumb(uri = uri, modifier = Modifier.fillMaxSize())
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.55f))
                                                .clickable { images = images.filterNot { it == uri } },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text("×", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HyperCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("附带行为与错误日志", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                        Text(
                            "记录操作步骤、成功与报错情况",
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(checked = attachLogs, onCheckedChange = { attachLogs = it })
                }
            }

            message?.let {
                Text(
                    it,
                    fontSize = 12.sp,
                    color = if (it.contains("失败") || it.contains("错误")) colors.error else colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            GlassPillButton(
                onClick = {
                    val content = contentState.text.toString().trim()
                    if (content.isEmpty()) {
                        message = "请填写反馈内容"
                    } else if (!sending) {
                        sending = true
                        message = "正在提交…"
                        scope.launch {
                            val logs = if (attachLogs) {
                                withContext(Dispatchers.IO) {
                                    try {
                                        ErrorLog.buildReport(context)
                                    } catch (_: Throwable) {
                                        ""
                                    }
                                }
                            } else ""
                            FeedbackApi.submit(
                                context,
                                content,
                                logs,
                                contactState.text.toString().trim(),
                                images,
                            ) { ok, msg ->
                                scope.launch {
                                    sending = false
                                    ErrorLog.event(context, if (isError) "提交错误报告" else "提交用户反馈", "图片 ${images.size} 张", ok)
                                    if (ok) {
                                        message = "提交成功，感谢反馈"
                                        Toast.makeText(context, tr("提交成功，感谢反馈"), Toast.LENGTH_SHORT).show()
                                        onBack()
                                    } else {
                                        message = "提交失败：${msg.ifBlank { "请稍后重试" }}"
                                    }
                                }
                            }
                        }
                    }
                },
                enabled = !sending,
                tint = colors.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    if (sending) "提交中…" else "提交",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun UriThumb(uri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) { decodeThumb(context, uri) }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = "已选图片",
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier = modifier)
    }
}

private fun decodeThumb(context: Context, uri: Uri): ImageBitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 480 || bounds.outHeight / sample > 480) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
    } catch (_: Throwable) {
        null
    }
}
