package com.xjcheng.musictageditor.glass.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.sin
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPress
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HyperHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onBackground,
                letterSpacing = (-0.4).sp,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.onBackgroundVariant,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        if (action != null) {
            Spacer(Modifier.width(12.dp))
            action()
        }
    }
}

/**
 * 通用磨砂玻璃面板：背景模糊透光 + 外圈阴影，不使用白色高光或亮边。
 * 用于替换原本的纯白/纯黑/实色按钮与分段控件底板。
 */
@Composable
fun Modifier.frostedGlassPanel(
    cornerRadius: Dp,
    backdrop: Backdrop? = LocalBackdrop.current,
    dark: Boolean = LocalHyperDark.current,
    tint: Color? = null,
    shadowElevation: Dp = 6.dp,
): Modifier {
    val round = RoundedCornerShape(cornerRadius)
    var base = this
        .shadow(
            elevation = shadowElevation,
            shape = round,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.28f),
            spotColor = Color.Black.copy(alpha = 0.38f),
        )
        .glassPanel(
            backdrop = backdrop,
            shape = GlassShape(cornerRadius),
            style = GlassDefaults.style(dark),
            material = GlassMaterials.puredThinGlass(dark),
            stroke = null,
            shadow = GlassShadows.Low,
            shading = false,
            fallback = Modifier.background(
                if (dark) Color(0xFF1E2025).copy(alpha = 0.86f) else Color.White.copy(alpha = 0.82f),
            ),
        )
        .clip(round)
    if (tint != null) {
        base = base.background(tint.copy(alpha = if (dark) 0.42f else 0.50f))
    }
    return base
}

@Composable
fun SegmentedControl(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?>? = null,
) {
    val colors = MiuixTheme.colorScheme
    if (tabs.isEmpty()) return
    val safeSelected = selected.coerceIn(0, tabs.lastIndex)
    val gap = 4.dp
    val pad = 4.dp
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .frostedGlassPanel(cornerRadius = 20.dp, shadowElevation = 7.dp)
            .padding(pad),
    ) {
        val count = tabs.size
        // 选中的标签略宽，未选中的标签略窄，让选中文字放大时两侧自然让出空间
        val selectedWeight = 1.18f
        val usable = maxWidth - gap * (count - 1)
        val unit = usable / (count - 1 + selectedWeight)
        val widths = tabs.indices.map { if (it == safeSelected) unit * selectedWeight else unit }
        val targetX = widths.take(safeSelected).fold(0.dp) { acc, w -> acc + w } + gap * safeSelected
        val animX by animateDpAsState(
            targetValue = targetX,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
            label = "segmentIndicatorX",
        )
        val animWidth by animateDpAsState(
            targetValue = widths[safeSelected],
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
            label = "segmentIndicatorWidth",
        )
        val activeBg by animateColorAsState(
            targetValue = if (LocalHyperDark.current) colors.surfaceContainerHigh else colors.surfaceContainer,
            animationSpec = tween(240),
            label = "segmentIndicatorBg",
        )
        Box(
            modifier = Modifier
                .offset(x = animX)
                .width(animWidth)
                .height(38.dp)
                .shadow(
                    elevation = 5.dp,
                    shape = RoundedCornerShape(17.dp),
                    ambientColor = colors.primary.copy(alpha = 0.22f),
                    spotColor = colors.primary.copy(alpha = 0.22f),
                )
                .clip(RoundedCornerShape(17.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            activeBg.copy(alpha = 0.86f),
                            activeBg.copy(alpha = 0.66f),
                        ),
                    ),
                ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, label ->
                val active = index == safeSelected
                val textColor by animateColorAsState(
                    targetValue = if (active) colors.primary else colors.onSurfaceVariantSummary,
                    animationSpec = tween(220),
                    label = "segmentText",
                )
                val interaction = remember(index) { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (pressed) 0.93f else 1f,
                    animationSpec = tween(110),
                    label = "segmentPress",
                )
                val textScale by animateFloatAsState(
                    targetValue = if (active) 1.13f else 0.95f,
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
                    label = "segmentTextScale",
                )
                val cellWidth by animateDpAsState(
                    targetValue = widths[index],
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
                    label = "segmentCellWidth",
                )
                Box(
                    modifier = Modifier
                        .width(cellWidth)
                        .height(38.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.scale(pressScale),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        val ic = icons?.getOrNull(index)
                        if (ic != null) {
                            Icon(
                                imageVector = ic,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                scaleX = textScale
                                scaleY = textScale
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    val accent = LocalAccentColor.current
    Row(
        modifier = modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(colors.primary, accent))),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onBackgroundVariant,
            letterSpacing = 0.5.sp,
        )
    }
}

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(text = text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

@Composable
fun ShimmerBox(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(12.dp)) {
    val colors = MiuixTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.13f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "shimmerAlpha",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.onSurface.copy(alpha = alpha)),
    )
}

@Composable
fun LoadingDots(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "dots")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "dotsPhase",
    )
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until 3) {
            val wave = sin((t * 2f * PI.toFloat()) - i * 1.5f)
            val alpha = 0.3f + 0.7f * ((wave + 1f) / 2f)
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha.coerceIn(0.25f, 1f))),
            )
        }
    }
}

@Composable
fun HyperCard(
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.surfaceContainerHigh.copy(alpha = if (dark) 0.72f else 0.86f),
                        colors.surfaceContainer.copy(alpha = if (dark) 0.56f else 0.76f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.14f else 0.45f),
                        Color.White.copy(alpha = if (dark) 0.03f else 0.12f),
                    ),
                ),
                shape = shape,
            )
            .padding(insideMargin),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * 统一的 Miuix 输入框外观，减少各页面重复配置颜色、圆角与内边距。
 */
@Composable
fun HyperTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    minLines: Int = 1,
    maxLines: Int = 1,
    cornerRadius: Dp = 18.dp,
    insideMargin: DpSize = DpSize(14.dp, 13.dp),
    filled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val background = when {
        !filled -> colors.surfaceContainer
        dark -> colors.surfaceContainerHigh
        else -> colors.surfaceVariant
    }
    TextField(
        state = state,
        label = tr(label),
        useLabelAsPlaceholder = true,
        modifier = modifier.fillMaxWidth(),
        insideMargin = insideMargin,
        cornerRadius = cornerRadius,
        colors = TextFieldDefaults.textFieldColors(
            backgroundColor = background,
            labelColor = colors.onSurfaceVariantSummary,
            borderColor = colors.primary,
        ),
        lineLimits = if (maxLines == 1) {
            TextFieldLineLimits.SingleLine
        } else {
            TextFieldLineLimits.MultiLine(minHeightInLines = minLines, maxHeightInLines = maxLines)
        },
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.primary,
                )
            }
        },
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
    )
}

/**
 * 磨砂玻璃胶囊按钮：底层使用 Miuix glassPanel 采样环境光并做背景模糊，
 * 按下时用 glassPress 做即时缩放反馈（无长按延迟）。
 */
@Composable
fun GlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 22.dp,
    tint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val backdrop = LocalBackdrop.current
    val interaction = remember { MutableInteractionSource() }
    val shape = remember(cornerRadius) { GlassShape(cornerRadius) }
    val isTinted = tint != null
    val fallbackBg = if (tint != null) {
        tint.copy(alpha = if (dark) 0.80f else 0.88f)
    } else if (dark) {
        Color(0xFF1C1F26).copy(alpha = 0.86f)
    } else {
        Color.White.copy(alpha = 0.82f)
    }
    val contentColor = if (isTinted) Color.White else colors.onSurface
    val panel = modifier
        .alpha(if (enabled) 1f else 0.55f)
        .defaultMinSize(minHeight = 48.dp)
        .shadow(
            elevation = 7.dp,
            shape = RoundedCornerShape(cornerRadius),
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.28f),
            spotColor = Color.Black.copy(alpha = 0.38f),
        )
        .glassPress(interactionSource = interaction, enabled = enabled)
        .glassPanel(
            backdrop = backdrop,
            shape = shape,
            style = GlassDefaults.style(dark),
            material = GlassMaterials.puredThinGlass(dark),
            stroke = GlassEdgeStrokes.forTheme(dark),
            shadow = GlassShadows.Regular,
            shading = false,
            fallback = Modifier.background(fallbackBg),
        )
        .then(
            if (tint != null) {
                Modifier
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                tint.copy(alpha = if (dark) 0.46f else 0.54f),
                                tint.copy(alpha = if (dark) 0.32f else 0.40f),
                            ),
                        ),
                    )
            } else {
                Modifier
            },
        )
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
        .padding(contentPadding)
    Box(
        modifier = panel,
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content,
            )
        }
    }
}

/**
 * 贴底全宽磨砂玻璃弹窗：左右铺满屏幕、无侧边缝隙；高度随内容自适应，
 * 内容较少时弹窗较短，内容较多时在屏幕内滚动，不会在底部留下空白。
 */
@Composable
fun FrostedSheetDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    summary: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!show) return
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val backdrop = LocalPageBackdrop.current ?: LocalBackdrop.current
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
    val maxContentHeight = (LocalConfiguration.current.screenHeightDp.dp - 190.dp).coerceAtLeast(160.dp)
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 420f))
    }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = appear.value.coerceIn(0f, 1f) * 0.48f }
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest,
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = appear.value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 280.dp.toPx()
                    }
                    .clip(sheetShape)
                    .glassPanel(
                        backdrop = backdrop,
                        shape = GlassShape(0.dp),
                        style = GlassDefaults.style(dark),
                        material = GlassMaterials.puredThinGlass(dark),
                        stroke = null,
                        shadow = GlassShadows.Low,
                        shading = false,
                        fallback = Modifier.background(
                            if (dark) Color(0xFF15181F).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.96f),
                        ),
                    )
                    .background(
                        if (dark) Color(0xFF15181F).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.66f),
                    )
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    if (!summary.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = summary,
                            fontSize = 13.sp,
                            color = colors.onBackgroundVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .heightIn(max = maxContentHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

/** 磨砂玻璃弹窗选项按钮：无白色高光；选中或主操作使用主题色半透明玻璃，不使用实底填充。 */
@Composable
fun SheetActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    selected: Boolean = false,
    destructive: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val tinted = primary || selected
    val contentColor = when {
        tinted -> Color.White
        destructive -> colors.error
        else -> colors.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .frostedGlassPanel(
                cornerRadius = 17.dp,
                tint = if (tinted) colors.primary else null,
                shadowElevation = 4.dp,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (tinted) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = "✓",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
            )
        }
    }
}

/** 磨砂玻璃圆形图标按钮（Miuix GlassIconButton）。 */
@Composable
fun GlassIconSlot(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    backdrop: Backdrop? = LocalBackdrop.current,
    content: @Composable () -> Unit,
) {
    GlassIconButton(
        onClick = onClick,
        modifier = modifier,
        inheritTopBarMaterial = false,
        backdrop = backdrop,
        size = size,
        content = content,
    )
}

@Composable
fun GlassIconAction(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = MiuixTheme.colorScheme.onSurface,
    backdrop: Backdrop? = LocalBackdrop.current,
) {
    GlassIconSlot(onClick = onClick, modifier = modifier, size = size, backdrop = backdrop) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(22.dp),
            tint = tint,
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val accent = LocalAccentColor.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(colors.primary.copy(alpha = 0.18f), accent.copy(alpha = 0.12f)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(38.dp), tint = colors.primary)
        }
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = colors.onBackgroundVariant,
            modifier = Modifier.padding(top = 6.dp, start = 12.dp, end = 12.dp),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            GlassPillButton(
                onClick = onAction,
                tint = colors.primary,
                contentPadding = PaddingValues(horizontal = 22.dp),
                modifier = Modifier.height(44.dp),
            ) {
                Text(actionLabel, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** 灰色气泡样式的搜索历史标签（白色文字，不使用蓝色按钮）。 */
@Composable
fun HistoryChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(100), label = "chipScale")
    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(50))
            .background(
                if (dark) Color.White.copy(alpha = 0.12f) else colors.onSurface.copy(alpha = 0.08f),
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (dark) Color.White else colors.onSurface.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val songGradients = listOf(
    Color(0xFF2F7DFF) to Color(0xFF6B5BFF),
    Color(0xFF00A6FF) to Color(0xFF2F7DFF),
    Color(0xFF7B61FF) to Color(0xFFC86BFF),
    Color(0xFF00B8A9) to Color(0xFF2F7DFF),
    Color(0xFFFF7A59) to Color(0xFFFFB020),
)

fun gradientForSong(key: String): List<Color> {
    val pair = songGradients[(key.hashCode() and 0x7fffffff) % songGradients.size]
    return listOf(pair.first, pair.second)
}

fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
