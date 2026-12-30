package com.xjcheng.musictageditor.glass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

val HyperViolet = Color(0xFF6B5BFF)
val HyperSky = Color(0xFF3AC8FF)
val HyperGreen = Color(0xFF22C55E)
val HyperAmber = Color(0xFFFFB020)

/** 可在设置中选择的主色调 / 强调色。 */
val PrimaryPalette = listOf(
    Color(0xFF4D93FF),
    Color(0xFF8B6CFF),
    Color(0xFF22C55E),
    Color(0xFFFF9F1C),
    Color(0xFFFF5C7A),
    Color(0xFF18C7D8),
)
val AccentPalette = listOf(
    Color(0xFF6B5BFF),
    Color(0xFF3AC8FF),
    Color(0xFFFF5CA8),
    Color(0xFF22C55E),
    Color(0xFFFFB020),
    Color(0xFF9CA3AF),
)

val LocalHyperDark = staticCompositionLocalOf { false }
val LocalAccentColor = staticCompositionLocalOf { HyperViolet }

/** 仅包含底层环境光的采样源，供页面内的玻璃按钮、玻璃图标按钮使用。 */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** 包含当前整页内容的采样源，供根 Scaffold 承载的玻璃弹窗使用。 */
val LocalPageBackdrop = staticCompositionLocalOf<Backdrop?> { null }

private val HyperLightColors = lightColorScheme(
    primary = Color(0xFF2F7DFF),
    onPrimary = Color.White,
    primaryVariant = Color(0xFF2F7DFF),
    onPrimaryVariant = Color(0xFFDCEBFF),
    disabledPrimary = Color(0xFFC5DBFF),
    disabledOnPrimary = Color(0xFFF4F8FF),
    disabledPrimaryButton = Color(0xFFC5DBFF),
    disabledOnPrimaryButton = Color.White,
    primaryContainer = Color(0xFF5C9BFF),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFE9EEF7),
    onSecondary = Color(0xFF1A2334),
    secondaryVariant = Color(0xFFF1F4FA),
    onSecondaryVariant = Color(0xFF2B3548),
    disabledSecondary = Color(0xFFEEF2F8),
    disabledSecondaryVariant = Color(0xFFEEF2F8),
    disabledOnSecondaryVariant = Color(0xFFB3BCCB),
    secondaryContainer = Color(0xFFEEF3FB),
    onSecondaryContainer = Color(0xFF6B7689),
    secondaryContainerVariant = Color(0xFFF4F7FC),
    onSecondaryContainerVariant = Color(0xFF6B7689),
    tertiaryContainer = Color(0xFFE8F1FF),
    onTertiaryContainer = Color(0xFF2F7DFF),
    tertiaryContainerVariant = Color(0xFFE8F1FF),
    background = Color(0xFFF3F5FA),
    onBackground = Color(0xFF0B1220),
    onBackgroundVariant = Color(0xFF748096),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1728),
    surfaceVariant = Color(0xFFEEF2F8),
    onSurfaceSecondary = Color(0xFF5A667A),
    onSurfaceVariantSummary = Color(0xFF7C889B),
    onSurfaceVariantActions = Color(0xFF465368),
    disabledOnSurface = Color(0xFFB3BCCB),
    surfaceContainer = Color(0xFFFFFFFF),
    onSurfaceContainer = Color(0xFF0F1728),
    onSurfaceContainerVariant = Color(0xFF7C889B),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    onSurfaceContainerHigh = Color(0xFF0F1728),
    surfaceContainerHighest = Color(0xFFE9EEF7),
    onSurfaceContainerHighest = Color(0xFF0F1728),
    outline = Color(0xFFDCE4F0),
    dividerLine = Color(0xFFE8EDF5),
    windowDimming = Color(0x66090D16),
    error = Color(0xFFE5484D),
    onError = Color.White,
)

private val HyperDarkColors = darkColorScheme(
    primary = Color(0xFF4D93FF),
    onPrimary = Color.White,
    primaryVariant = Color(0xFF4D93FF),
    onPrimaryVariant = Color(0xFFC9DEFF),
    disabledPrimary = Color(0xFF243A5C),
    disabledOnPrimary = Color(0xFF6D82A0),
    disabledPrimaryButton = Color(0xFF243A5C),
    disabledOnPrimaryButton = Color(0xFF6D82A0),
    primaryContainer = Color(0xFF6AA6FF),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF222C3A),
    onSecondary = Color(0xFFF1F5FB),
    secondaryVariant = Color(0xFF1A222E),
    onSecondaryVariant = Color(0xFFD5DDEB),
    disabledSecondary = Color(0xFF1D2531),
    disabledSecondaryVariant = Color(0xFF1D2531),
    disabledOnSecondaryVariant = Color(0xFF5F6C80),
    secondaryContainer = Color(0xFF1C2532),
    onSecondaryContainer = Color(0xFF8E9BAF),
    secondaryContainerVariant = Color(0xFF222C3A),
    onSecondaryContainerVariant = Color(0xFF8E9BAF),
    tertiaryContainer = Color(0xFF172843),
    onTertiaryContainer = Color(0xFF6AA6FF),
    tertiaryContainerVariant = Color(0xFF172843),
    background = Color(0xFF0B0F15),
    onBackground = Color(0xFFF2F5FA),
    onBackgroundVariant = Color(0xFF8C98AB),
    surface = Color(0xFF10151D),
    onSurface = Color(0xFFF2F5FA),
    surfaceVariant = Color(0xFF161D27),
    onSurfaceSecondary = Color(0xFFB5BFCE),
    onSurfaceVariantSummary = Color(0xFF8F9BAE),
    onSurfaceVariantActions = Color(0xFFC5CFDD),
    disabledOnSurface = Color(0xFF5D697C),
    surfaceContainer = Color(0xFF161C26),
    onSurfaceContainer = Color(0xFFF2F5FA),
    onSurfaceContainerVariant = Color(0xFF8F9BAE),
    surfaceContainerHigh = Color(0xFF1C2532),
    onSurfaceContainerHigh = Color(0xFFE8EDF5),
    surfaceContainerHighest = Color(0xFF232E3D),
    onSurfaceContainerHighest = Color(0xFFF2F5FA),
    outline = Color(0xFF2B3647),
    dividerLine = Color(0xFF222C3A),
    windowDimming = Color(0xB8000000),
    error = Color(0xFFFF6B6B),
    onError = Color.White,
)


private fun dynamicLightScheme(primary: Color) = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryVariant = primary,
    onPrimaryVariant = Color(0xFFDCEBFF),
    disabledPrimary = primary.copy(alpha = 0.35f),
    disabledOnPrimary = Color(0xFFF4F8FF),
    disabledPrimaryButton = primary.copy(alpha = 0.35f),
    disabledOnPrimaryButton = Color.White,
    primaryContainer = primary,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFE9EEF7),
    onSecondary = Color(0xFF1A2334),
    secondaryVariant = Color(0xFFF1F4FA),
    onSecondaryVariant = Color(0xFF2B3548),
    disabledSecondary = Color(0xFFEEF2F8),
    disabledSecondaryVariant = Color(0xFFEEF2F8),
    disabledOnSecondaryVariant = Color(0xFFB3BCCB),
    secondaryContainer = Color(0xFFEEF3FB),
    onSecondaryContainer = Color(0xFF6B7689),
    secondaryContainerVariant = Color(0xFFF4F7FC),
    onSecondaryContainerVariant = Color(0xFF6B7689),
    tertiaryContainer = primary.copy(alpha = 0.12f),
    onTertiaryContainer = primary,
    tertiaryContainerVariant = primary.copy(alpha = 0.12f),
    background = Color(0xFFF3F5FA),
    onBackground = Color(0xFF0B1220),
    onBackgroundVariant = Color(0xFF748096),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1728),
    surfaceVariant = Color(0xFFEEF2F8),
    onSurfaceSecondary = Color(0xFF5A667A),
    onSurfaceVariantSummary = Color(0xFF7C889B),
    onSurfaceVariantActions = Color(0xFF465368),
    disabledOnSurface = Color(0xFFB3BCCB),
    surfaceContainer = Color(0xFFFFFFFF),
    onSurfaceContainer = Color(0xFF0F1728),
    onSurfaceContainerVariant = Color(0xFF7C889B),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    onSurfaceContainerHigh = Color(0xFF0F1728),
    surfaceContainerHighest = Color(0xFFE9EEF7),
    onSurfaceContainerHighest = Color(0xFF0F1728),
    outline = Color(0xFFDCE4F0),
    dividerLine = Color(0xFFE8EDF5),
    windowDimming = Color(0x66090D16),
    error = Color(0xFFE5484D),
    onError = Color.White,
)

private fun dynamicDarkScheme(primary: Color, black: Boolean) = darkColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryVariant = primary,
    onPrimaryVariant = Color(0xFFC9DEFF),
    disabledPrimary = primary.copy(alpha = 0.30f),
    disabledOnPrimary = Color(0xFF6D82A0),
    disabledPrimaryButton = primary.copy(alpha = 0.30f),
    disabledOnPrimaryButton = Color(0xFF6D82A0),
    primaryContainer = primary,
    onPrimaryContainer = Color.White,
    secondary = if (black) Color(0xFF14171D) else Color(0xFF222C3A),
    onSecondary = Color(0xFFF1F5FB),
    secondaryVariant = if (black) Color(0xFF0E1015) else Color(0xFF1A222E),
    onSecondaryVariant = Color(0xFFD5DDEB),
    disabledSecondary = Color(0xFF1D2531),
    disabledSecondaryVariant = Color(0xFF1D2531),
    disabledOnSecondaryVariant = Color(0xFF5F6C80),
    secondaryContainer = if (black) Color(0xFF101318) else Color(0xFF1C2532),
    onSecondaryContainer = Color(0xFF8E9BAF),
    secondaryContainerVariant = if (black) Color(0xFF14171D) else Color(0xFF222C3A),
    onSecondaryContainerVariant = Color(0xFF8E9BAF),
    tertiaryContainer = if (black) Color(0xFF0A0C10) else Color(0xFF172843),
    onTertiaryContainer = primary,
    tertiaryContainerVariant = if (black) Color(0xFF0A0C10) else Color(0xFF172843),
    background = if (black) Color(0xFF000000) else Color(0xFF0B0F15),
    onBackground = Color(0xFFF2F5FA),
    onBackgroundVariant = Color(0xFF8C98AB),
    surface = if (black) Color(0xFF050608) else Color(0xFF10151D),
    onSurface = Color(0xFFF2F5FA),
    surfaceVariant = if (black) Color(0xFF0A0C10) else Color(0xFF161D27),
    onSurfaceSecondary = Color(0xFFB5BFCE),
    onSurfaceVariantSummary = Color(0xFF8F9BAE),
    onSurfaceVariantActions = Color(0xFFC5CFDD),
    disabledOnSurface = Color(0xFF5D697C),
    surfaceContainer = if (black) Color(0xFF0C0E12) else Color(0xFF161C26),
    onSurfaceContainer = Color(0xFFF2F5FA),
    onSurfaceContainerVariant = Color(0xFF8F9BAE),
    surfaceContainerHigh = if (black) Color(0xFF11141A) else Color(0xFF1C2532),
    onSurfaceContainerHigh = Color(0xFFE8EDF5),
    surfaceContainerHighest = if (black) Color(0xFF181C24) else Color(0xFF232E3D),
    onSurfaceContainerHighest = Color(0xFFF2F5FA),
    outline = if (black) Color(0xFF20242C) else Color(0xFF2B3647),
    dividerLine = if (black) Color(0xFF1A1E25) else Color(0xFF222C3A),
    windowDimming = Color(0xB8000000),
    error = Color(0xFFFF6B6B),
    onError = Color.White,
)

@Composable
fun LyricTagAppTheme(
    themeMode: Int,
    primaryIndex: Int = 0,
    accentIndex: Int = 0,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    // 0 跟随系统 / 1 浅色 / 2 深色 / 3 自定义（自定义模式下才启用主色调与强调色）
    val custom = themeMode == 3
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }
    val primary = if (custom) PrimaryPalette[primaryIndex.coerceIn(0, PrimaryPalette.lastIndex)] else PrimaryPalette[0]
    val accent = if (custom) AccentPalette[accentIndex.coerceIn(0, AccentPalette.lastIndex)] else AccentPalette[0]
    val scheme = remember(dark, primary) {
        if (dark) dynamicDarkScheme(primary, false) else dynamicLightScheme(primary)
    }
    val controller = remember(dark, scheme) {
        ThemeController(
            colorSchemeMode = if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
            lightColors = if (dark) scheme else scheme,
            darkColors = scheme,
        )
    }
    CompositionLocalProvider(
        LocalHyperDark provides dark,
        LocalAccentColor provides accent,
    ) {
        MiuixTheme(controller = controller, content = content)
    }
}

@Composable
fun HyperBackground(content: @Composable () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val dark = LocalHyperDark.current
    val accent = LocalAccentColor.current
    val black = colors.background == Color(0xFF000000)
    val backdrop = rememberLayerBackdrop(backgroundColor = colors.background)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(backdrop)
                .background(colors.background)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val topRadius = w * 0.95f
                    val topCenter = Offset(w * 0.92f, h * 0.02f)
                    val topBrush = Brush.radialGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = if (dark) 0.26f else 0.16f),
                            Color.Transparent,
                        ),
                        center = topCenter,
                        radius = topRadius,
                    )
                    val violetRadius = w * 0.85f
                    val violetCenter = Offset(w * 0.05f, h * 0.36f)
                    val violetBrush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (dark) 0.18f else 0.09f),
                            Color.Transparent,
                        ),
                        center = violetCenter,
                        radius = violetRadius,
                    )
                    val bottomRadius = w * 0.8f
                    val bottomCenter = Offset(w * 0.9f, h * 0.92f)
                    val bottomBrush = Brush.radialGradient(
                        colors = listOf(
                            HyperSky.copy(alpha = if (dark) 0.10f else 0.07f),
                            Color.Transparent,
                        ),
                        center = bottomCenter,
                        radius = bottomRadius,
                    )
                    onDrawBehind {
                        if (black) {
                            drawRect(color = Color.Black)
                        } else {
                            drawCircle(brush = topBrush, radius = topRadius, center = topCenter)
                            drawCircle(brush = violetBrush, radius = violetRadius, center = violetCenter)
                            drawCircle(brush = bottomBrush, radius = bottomRadius, center = bottomCenter)
                        }
                    }
                },
        )
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            content()
        }
    }
}
