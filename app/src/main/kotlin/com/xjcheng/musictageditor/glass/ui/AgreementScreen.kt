package com.xjcheng.musictageditor.glass.ui

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.xjcheng.musictageditor.glass.R
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AgreementScreen(onAgree: () -> Unit, onDecline: () -> Unit) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    var checked by remember { mutableStateOf(false) }
    var openedDoc by remember { mutableStateOf<LegalDoc?>(null) }
    val bounce = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val checkBg by animateColorAsState(
        targetValue = if (checked) colors.primary else Color.Transparent,
        animationSpec = tween(180),
        label = "agreeCheckBg",
    )
    val agreeTint by animateColorAsState(
        targetValue = if (checked) colors.primary else Color(0xFF878D98),
        animationSpec = tween(220),
        label = "agreeButtonTint",
    )

    fun toggleCheck() {
        checked = !checked
        scope.launch {
            bounce.snapTo(0.78f)
            bounce.animateTo(1f, spring(dampingRatio = 0.34f, stiffness = 560f))
        }
    }

    BackHandler(enabled = openedDoc != null) { openedDoc = null }

    Box(Modifier.fillMaxSize()) {
        val doc = openedDoc
        if (doc == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(R.mipmap.ic_launcher),
                        contentDescription = "歌词标签",
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = tr("提示"),
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onBackground,
                        letterSpacing = (-0.3).sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("欢迎使用「歌词标签」。请阅读并同意以下条款后继续使用："),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = colors.onBackgroundVariant,
                    )
                }

                HyperCard(
                    modifier = Modifier.padding(top = 20.dp),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    LegalCenter.docs.forEachIndexed { index, item ->
                        if (index > 0) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.dividerLine.copy(alpha = 0.6f)),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { openedDoc = item }
                                .padding(horizontal = 4.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "《${tr(item.title)}》",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = tr("查看"),
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Icon(
                                imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { toggleCheck() }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(25.dp)
                            .graphicsLayer {
                                scaleX = bounce.value
                                scaleY = bounce.value
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(checkBg)
                            .border(
                                width = 1.6.dp,
                                color = if (checked) colors.primary else colors.onSurfaceVariantSummary.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(8.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (checked) {
                            Canvas(Modifier.size(14.dp)) {
                                val w = size.width
                                val h = size.height
                                val path = Path().apply {
                                    moveTo(w * 0.14f, h * 0.52f)
                                    lineTo(w * 0.40f, h * 0.78f)
                                    lineTo(w * 0.88f, h * 0.24f)
                                }
                                drawPath(
                                    path = path,
                                    color = Color.White,
                                    style = Stroke(
                                        width = 2.2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                    ),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    Text(
                        text = tr("我已阅读并同意上述全部条款"),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = colors.onSurface,
                    )
                }

                Spacer(Modifier.height(14.dp))
                GlassPillButton(
                    onClick = onAgree,
                    enabled = checked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    cornerRadius = 26.dp,
                    tint = agreeTint,
                ) {
                    Text(tr("同意并继续"), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onDecline)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("不同意并退出软件"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onBackgroundVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        } else {
            LegalDocOverlay(doc = doc, onBack = { openedDoc = null })
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LegalDocOverlay(doc: LegalDoc, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val pageBg = if (dark) Color(0xFF0D0F13) else Color(0xFFF4F5F7)
    val url = remember(doc.id, dark) { LegalCenter.url(context, doc, dark) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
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
            Text(
                text = tr(doc.title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground,
            )
        }
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(if (dark) 0xFF0D0F13.toInt() else 0xFFF4F5F7.toInt())
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    loadUrl(url)
                }
            },
            update = { view ->
                if (view.url != url) view.loadUrl(url)
            },
        )
    }
}
