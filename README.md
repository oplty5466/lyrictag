<div align="center">

# 歌词标签 · LyricTag

**本地优先的音乐标签编辑器 · Miuix 磨砂玻璃界面**

扫描本机音乐，匹配歌曲信息、封面与歌词，再把修改直接写回文件。

[![GitHub release](https://img.shields.io/github/v/release/oplty5466/lyrictag?style=flat-square&label=release&color=2EA36B)](https://github.com/oplty5466/lyrictag/releases/latest)
![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Miuix%200.9.5-4285F4?style=flat-square)
![License](https://img.shields.io/badge/license-MIT-5B8CFF?style=flat-square)

[界面预览](#界面预览) · [下载与安装](#下载与安装) · [功能特性](#功能特性) · [更新日志](#更新日志) · [技术架构](#技术架构) · [构建](#构建)

</div>

---

## 界面预览

<table align="center">
  <tr>
    <td align="center" width="50%">
      <img src="assets/readme/internal8/home-dark.png" width="88%" alt="歌词标签深色首页">
      <br><sub>深色模式 · 首页与每日一言</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/readme/internal8/home-light.png" width="88%" alt="歌词标签浅色首页">
      <br><sub>浅色模式 · 歌曲列表与分类标签</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="assets/readme/internal8/home-light-2.png" width="88%" alt="歌词标签浅色首页列表">
      <br><sub>列表滚动 · 磨砂玻璃卡片与底部导航</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/readme/internal8/settings-light.png" width="88%" alt="歌词标签浅色设置页">
      <br><sub>设置 · 语言、主题模式与歌曲列表图片</sub>
    </td>
  </tr>
</table>

## 下载与安装

<p align="center">
  <a href="https://github.com/oplty5466/lyrictag/releases/latest">
    <img src="https://img.shields.io/badge/%E4%B8%8B%E8%BD%BD%E6%9C%80%E6%96%B0%E7%89%88-v6.2.18Beta-2EA36B?style=for-the-badge&logo=android&logoColor=white" alt="下载最新版 v6.2.18Beta">
  </a>
</p>

| 项目 | 信息 |
| :--- | :--- |
| 当前版本 | **v6.2.18Beta**（6.2.18-Internal8 · versionCode `46`） |
| 安装包 | [`LyricTag-6.2.18Beta.apk`](https://github.com/oplty5466/lyrictag/releases/latest) |
| 系统要求 | Android 7.0+（API 24+），targetSdk 34 |
| 历史版本 | [GitHub Releases](https://github.com/oplty5466/lyrictag/releases)（保留旧版安装包） |
| 问题反馈 | 应用内「设置 → 用户反馈」或 [GitHub Issues](https://github.com/oplty5466/lyrictag/issues) |

**安装提示**

1. 从 Releases 下载最新 APK，允许浏览器或文件管理器“安装未知来源应用”。
2. 首次启动需同意用户协议与隐私政策，并按提示授予音频读取 / 存储 / 所有文件访问权限；应用每次进入都会被动复查关键权限，缺失时重新申请。
3. 授权后即可扫描本地音乐。改写标签需要“所有文件访问”权限，建议在系统设置中保持开启。

## 功能特性

| 模块 | 能力 |
| :--- | :--- |
| **音乐管理** | 本地音乐扫描；歌曲 / 专辑 / 艺术家 / 文件夹四类视图；搜索与筛选；下拉刷新；歌曲操作菜单；多选批量处理 |
| **标签编辑** | MP3（ID3v2.2 / 2.3 / 2.4）、FLAC（Vorbis Comment）、M4A / MP4（iTunes atoms）；标题、艺术家、专辑、专辑艺术家、曲目号、年份、流派、注释、歌词与内嵌封面读写 |
| **编辑页体验** | 专辑封面模糊放大背景与光晕；封面主卡与专辑中性色按钮；内容上滑后顶栏才出现磨砂模糊与分界线 |
| **在线匹配** | 搜歌词 / 搜封面优先按标题，其次按文件名；支持网易云音乐、QQ 音乐、酷狗音乐等来源检索歌词与封面 |
| **音乐下载** | 24bit 双音源搜索（网易云 / QQ 音乐）、试听、音质选择与下载；搜索框回车直接搜索；登录 / 注册入口 |
| **多选与动效** | 全选 / 取消全选保留选择模式，只有左上角退出按钮才退出；选择模式隐藏底部导航栏；批量操作栏按钮按下回弹与水珠星屑动效 |
| **界面体验** | Miuix + HyperOS 风格；浅色 / 深色 / 跟随系统 / 自定义主题；磨砂玻璃面板与按钮（无白色高光）；贴底全宽自适应弹窗 |
| **多语言** | 简体中文、繁體中文、English、日本語、Español、Français、Português、العربية；首次启动跟随系统语言，可在设置中切换 |
| **更新与诊断** | 启动自动检查更新；搜索 / 更新失败区分本地网络不可用与服务器异常（如 HTTP 502 / 403 / 503 提示） |
| **用户反馈** | 自由填写反馈内容与选填联系方式；最多 5 张图片（单张不超过 3MB，自动压缩）；可选附带错误日志 |

## 更新日志

### v6.2.18Beta · 6.2.18-Internal8（versionCode 46）

- **法律条款页主题统一**：WebView 内容跟随应用当前浅色 / 深色主题，顶部返回栏与正文底色一致，不再出现一块黑一块白；客户端内置页面与服务端 `legal.html` 同步更新。
- **编辑标签页顶栏重做**：参考首页滚动逻辑，未上滑时顶栏透明不遮挡内容，内容滑到顶栏下方后才出现磨砂模糊与底部分界线；统一“更多”按钮为专辑中性色。
- **磨砂玻璃去高光**：移除玻璃面板、胶囊按钮与分段控件上的全部白色高光和亮边描边，只保留透光模糊、半透明色调与外圈阴影；修复透明玻璃按钮回退成纯橙色导致文字消失的问题。
- **贴底全宽弹窗**：首页歌曲操作与设置选项弹窗铺满屏幕宽度、贴合底部，高度随选项数量自适应，选项多时在屏幕内滚动，不再留空或被截断；选项按钮改为无高光磨砂玻璃。
- **下载页搜索简化**：移除橙色搜索按钮，搜索框占满整行，占位提示为“输入歌名或歌手（回车搜索）”，按回车直接搜索。
- **网络诊断提示**：搜索与检查更新失败时，区分本地网络不可用、无法连接服务器与服务器 HTTP 异常状态码，并给出对应提示；检查更新弹窗展示具体原因。
- **内部测试版 UI 体系**：Miuix 0.9.5 磨砂玻璃界面、编辑页专辑封面主卡、选择模式顶栏上抛退场与列表回弹、底部批量按钮水珠星屑动效、全部 8 种语言词条。

### 更早版本

完整历史与历史安装包请查看 [GitHub Releases](https://github.com/oplty5466/lyrictag/releases)。

## 技术架构

歌词标签客户端采用 **Kotlin + Jetpack Compose + Miuix** 重构界面与布局，数据层使用 Java 实现标签解析、读写、日志与反馈上传，单模块 Gradle 工程。

- **表现层**：Compose 页面栈（首页 / 下载 / 设置）、编辑页、用户反馈、法律条款与子页面；基于 `miuix-ui`、`miuix-glass`、`miuix-icons-symbol` 0.9.5-rc08。
- **动效层**：页面切换圆形蒙版、多选顶栏上抛虚化退场、列表弹簧回弹、底部按钮水珠星屑、弹窗入场弹簧；遵循动画 12 法则（预备、挤压拉伸、跟随回弹、次要动作等）。
- **数据层**：`Id3`、`TagIO`、`CoverReader`、`LyricTools`、`TagHistory`、`DirectMusicSearch`、`MusicApi`、`UpdateChecker`、`NetDiagnostics` 等 Java / Kotlin 模块。
- **权限与更新**：关键权限被动复查、缺失时引导授权；支持应用内检查更新、APK 下载与安装包校验。
- **构建管线**：Gradle 9.9.4（wrapper）→ `:app:assembleRelease` → `zipalign` → `apksigner`；GitHub Actions 从仓库源码构建并发布。
- **本地化**：`assets/i18n.json` 统一维护八种语言词条与动态文案模板。

## 构建

环境要求：JDK 17、Android SDK Platform 37.2 与 Build-Tools 36.0.0。

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

./gradlew :app:assembleRelease --no-daemon
```

构建输出：`app/build/outputs/apk/release/app-release-unsigned.apk`。发布前使用 `zipalign` 与 `apksigner` 签名。

**GitHub Actions**：`.github/workflows/publish-beta.yml` 与 `.github/workflows/release.yml` 会从仓库源码构建、签名并发布 GitHub Release。需要在仓库 Settings → Secrets and variables → Actions 中配置 `KEYSTORE_BASE64`、`KEY_ALIAS`、`KS_PASS`、`KEY_PASS`。

## 目录结构

```text
.
├── app/                       Android 客户端模块（Kotlin Compose + Java 数据层）
│   └── src/main/
│       ├── java/              Java 数据层：标签读写、扫描、搜索、日志等
│       ├── kotlin/            Compose 界面、主题、动效与状态
│       ├── assets/            i18n.json、legal/index.html 等内置资源
│       └── res/               图标、主题与清单资源
├── gradle/                    Gradle wrapper 与版本目录
├── assets/readme/             GitHub 首页截图与文档素材
├── docs/                      内部版本说明与开发文档
├── .github/workflows/         源码构建与发布工作流
├── build.gradle.kts / settings.gradle.kts
├── gradlew / gradle.properties
├── LICENSE                    MIT License
└── THIRD_PARTY_NOTICES.md     第三方组件许可说明
```

## 协议与数据

| 类型 | 说明 |
| :--- | :--- |
| **开源协议** | [MIT License](LICENSE) |
| **第三方组件** | Miuix（Apache-2.0）、Jetpack Compose / AndroidX（Apache-2.0）等，见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) |
| **本地数据** | 音乐文件、标签、封面、歌词与历史记录均在设备本地处理；仅在线搜索、下载、更新检查与反馈提交时联网 |
| **权限** | 音频读取 / 存储 / 所有文件访问权限用于扫描本地音乐并写回标签，可在系统设置中随时管理 |
| **服务端** | 客户端开源；在线服务与接口配置由部署者自行维护，不在仓库中提供 |

## 注意事项

- **签名密钥**：仓库不包含签名密钥、服务器密码或管理员凭据；本地构建请使用自己的 keystore，Actions 发布请配置仓库 Secrets。
- **所有文件访问**：Android 11+ 需要该权限才能改写任意目录下的音乐标签；上架应用商店前需评估分区存储 / SAF 方案并准备权限说明。
- **版权与范围**：仅处理用户有权访问的本地音乐文件，不绕过加密音频、付费内容或第三方平台 DRM。
- **第三方在线服务**：在线检索接口与下载额度由第三方提供，可能变化、限流或关闭，不保证长期可用。
- **磨砂玻璃回退**：真实背景模糊依赖 Android 13 及以上；Android 12 及以下自动使用半透明材质与阴影回退。
- **多语言回退**：未收录词条或部分服务端返回内容可能回退显示原文。

## 来源与致谢

基于原作者 **vincentlwc** 的「音乐标签（MusicTag）」Android 版功能与界面重写的开源学习项目，与原作者无官方关联。感谢 Miuix、Jetpack Compose、OpenCC 等开源项目作者，以及参与反馈和测试的用户。

---

<div align="center">

<sub>LyricTag · 歌词标签 — 本地优先的音乐标签编辑器</sub><br>
<sub>MIT License · 如果这个项目对你有帮助，欢迎点一个 Star ⭐</sub>

</div>
