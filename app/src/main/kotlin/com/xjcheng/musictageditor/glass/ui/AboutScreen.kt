package com.xjcheng.musictageditor.glass.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xjcheng.musictageditor.glass.AppInfo
import com.xjcheng.musictageditor.glass.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Music
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLegal: () -> Unit = {},
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme

    fun copy(text: String, label: String) {
        try {
            val cm = context.getSystemService(ClipboardManager::class.java)
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
            Toast.makeText(context, tr("$label 已复制"), Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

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
            Text("关于本应用", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HyperCard(insideMargin = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(R.mipmap.ic_launcher),
                            contentDescription = "歌词标签",
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(24.dp)),
                            contentScale = ContentScale.Fit,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("歌词标签", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("版本 ${AppInfo.VERSION_NAME} · ${AppInfo.VERSION_CODE}", fontSize = 12.sp, color = colors.onSurfaceVariantSummary)
                        Spacer(Modifier.height(8.dp))
                        StatusPill("开源学习项目", colors.primary)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "本地音乐标签编辑器，可修改 MP3 / FLAC 专辑封面、嵌入 LRC 歌词并批量修改音频元数据。",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }

            item { SectionLabel("二次重构来源") }
            item {
                HyperCard(insideMargin = PaddingValues(18.dp)) {
                    Text(
                        tr("本软件「歌词标签」基于以下软件进行二次重构：\n\n") +
                            tr("• 原软件：音乐标签（MusicTag）Android 版 v1.2.7.2\n") +
                            tr("• 原包名：com.xjcheng.musictageditor\n") +
                            tr("• 原作者：vincentlwc（网名 vinlxc）\n") +
                            tr("• 原作者博客：https://www.cnblogs.com/vinlxc/\n") +
                            tr("• 原作者邮箱：vincentleilwc@126.com\n") +
                            tr("• 原版状态：官方渠道已停止更新"),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = colors.onSurface,
                    )
                }
            }

            item { SectionLabel("二创作者") }
            item {
                HyperCard(insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    Column {
                        AuthorRow(
                            avatarRes = R.drawable.avatar_luo,
                            name = "洛",
                            role = "UI 与前端页面优化",
                            contact = "QQ：3193995466",
                        ) { copy("3193995466", "QQ") }
                        AuthorRow(
                            avatarRes = R.drawable.avatar_xiaolin,
                            name = "小林",
                            role = "后端与测试工作",
                            contact = "QQ：3396234717",
                        ) { copy("3396234717", "QQ") }
                    }
                }
            }

            item { SectionLabel("应用架构") }
            item {
                HyperCard(insideMargin = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ArchRow("客户端", "Android 原生，Kotlin + Jetpack Compose，界面使用 Miuix 组件与玻璃材质；数据层使用 Java 实现标签解析与写入。")
                        ArchRow("本地能力", "扫描本地音频、读取与写入 ID3 / FLAC / M4A 标签、内嵌封面、歌词处理、标签历史与批量匹配。")
                        ArchRow("在线服务", "歌词与封面检索直连公开音源；音乐下载、登录注册、每日一言与更新公告通过服务端临时链接访问。")
                        ArchRow("开源性", "客户端源码开源；配套图片代理服务端、授权校验逻辑与下载接口不包含在开源范围内。")
                    }
                }
            }

            item { SectionLabel("反馈与支持") }
            item {
                HyperCard(insideMargin = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr("如在使用过程中遇到问题或有改进建议，可通过以下方式反馈：\n") +
                                tr("• 应用内：「设置 → 用户反馈」可填写反馈内容，并可附带错误日志\n") +
                                tr("• 反馈邮箱：3193995466@qq.com"),
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = colors.onSurface,
                        )
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassPillButton(
                                onClick = onOpenLegal,
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                modifier = Modifier.height(42.dp),
                            ) {
                                Text("用户协议与隐私政策", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item { SectionLabel("捐献支持") }
            item { DonateInlineSection() }

            item { SectionLabel("声明") }
            item {
                HyperCard(insideMargin = PaddingValues(18.dp)) {
                    Text(
                        tr("1. 本软件为开源学习项目，仅用于学习、研究与技术交流，不提供任何形式的商业服务或保证。\n") +
                            tr("2. 用户应自行承担使用本软件的全部风险与责任；因使用本软件产生的任何直接或间接损失，开发者不承担责任。\n") +
                            tr("3. 「音乐标签」的名称与相关权利归原作者 vincentlwc 所有；本软件与原作者无任何官方关联。\n") +
                            tr("4. 本软件不会收集用户的个人隐私信息；反馈内容、主动附带的错误日志仅用于排查问题与支撑软件更新迭代。\n") +
                            tr("5. 本软件支持离线使用：无网络时本地标签编辑功能仍可正常使用，在线功能需在联网环境下使用。"),
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }


}

@Composable
private fun AuthorRow(
    avatarRes: Int,
    name: String,
    role: String,
    contact: String,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(avatarRes),
            contentDescription = name,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            Text(role, fontSize = 12.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(top = 2.dp))
            Text(contact, fontSize = 12.sp, color = colors.primary, modifier = Modifier.padding(top = 2.dp))
        }
        Text("点击复制", fontSize = 10.sp, color = colors.onSurfaceVariantSummary)
    }
}

@Composable
private fun ArchRow(title: String, desc: String) {
    val colors = MiuixTheme.colorScheme
    Column {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
        Text(desc, fontSize = 12.sp, lineHeight = 18.sp, color = colors.onSurfaceVariantSummary, modifier = Modifier.padding(top = 3.dp))
    }
}
