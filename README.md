<div align="center">

# 歌词标签 · LyricTag

**本地优先的音乐标签编辑器 · Miuix 磨砂玻璃界面**

扫描本机音乐，匹配歌曲信息、封面与歌词，再将修改直接写回文件。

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
      <img src="https://aka.doubaocdn.com/s/pV2LNtrKLw" width="88%" alt="歌词标签首页">
      <br><sub>首页 · 本地音乐与分类筛选</sub>
    </td>
    <td align="center" width="50%">
      <img src="https://aka.doubaocdn.com/s/BPLPpaiirm" width="88%" alt="歌词标签设置页">
      <br><sub>设置 · 主题、颜色与歌曲列表图片</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="https://aka.doubaocdn.com/s/vMhEU9grh0" width="88%" alt="歌词标签音乐下载页">
      <br><sub>音乐下载 · 多音源搜索与无损音质</sub>
    </td>
    <td align="center" width="50%">
      <img src="https://aka.doubaocdn.com/s/PXSLbGHvb1" width="88%" alt="歌词标签编辑页">
      <br><sub>编辑标签 · 封面、歌词与元数据</sub>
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
| 当前版本 | **v6.2.18Beta**（6.2.18-R7 · versionCode `50`） |
| 安装包 | [GitHub Releases](https://github.com/oplty5466/lyrictag/releases/latest) |
| 系统要求 | Android 7.0+（API 24+），targetSdk 34 |
| 版本发布 | [Releases](https://github.com/oplty5466/lyrictag/releases) |
| 问题反馈 | 应用内「设置 → 用户反馈」或 [GitHub Issues](https://github.com/oplty5466/lyrictag/issues) |

**安装提示**

1. 在 Releases 页面下载最新版本 APK，并在系统提示时允许安装未知来源应用。
2. 首次启动需同意用户协议与隐私政策，并按引导授予音频读取 / 存储 / 所有文件访问权限。
3. 完成卡密验证后即可进入应用；使用在线功能前请确保设备已连接网络。

## 功能特性

| 模块 | 能力 |
| :--- | :--- |
| **音乐管理** | 本地音乐扫描；歌曲 / 专辑 / 艺术家 / 文件夹分类；搜索与筛选；下拉刷新；歌曲操作菜单；多选批量处理 |
| **标签编辑** | MP3（ID3v2.2 / 2.3 / 2.4）、FLAC（Vorbis Comment）、M4A / MP4（iTunes atoms）；标题、艺术家、专辑、专辑艺术家、曲目号、年份、流派、注释、歌词与内嵌封面读写 |
| **编辑页体验** | 专辑封面模糊背景与光晕；返回键、标题与格式标签直接浮动在页面上，上滑时向两侧淡出；标签有改动且未保存退出时提供保存确认 |
| **在线匹配** | 搜歌词 / 搜封面优先按标题，其次按文件名；支持网易云音乐、QQ 音乐、酷狗音乐等来源检索歌词与封面 |
| **音乐下载** | 24bit 双音源搜索（网易云 / QQ 音乐）、试听、音质选择与下载；搜索框回车直接搜索；登录 / 注册入口 |
| **多选与动效** | 全选 / 取消全选保留选择模式；选择模式隐藏底部导航栏；批量操作栏按钮回弹与水珠星屑动效 |
| **界面体验** | Miuix + HyperOS 风格；浅色 / 深色 / 跟随系统 / 自定义主题；磨砂玻璃面板与按钮；全宽自适应弹窗；网页与协议页全宽显示 |
| **多语言** | 简体中文、繁體中文、English、日本語、Español、Français、Português、العربية；首次启动跟随系统语言，可在设置中切换 |
| **授权与更新** | 卡密授权校验；启动自动检查更新并展示更新内容；应用内下载安装包、校验完整性并调起系统安装；强制更新需完成安装后继续使用；支持公告展示与代码热更新 |
| **安全保护** | 安装包签名完整性校验；授权数据加密存储并绑定设备 |
| **用户反馈** | 自由填写反馈内容与选填联系方式；最多 5 张图片（单张不超过 3MB，自动压缩）；可选附带错误日志 |

## 更新日志

### v6.2.18Beta · 6.2.18-R7（versionCode 50）

- **启动自动检查更新**：进入应用自动检测版本，发现新版本弹出更新说明；支持应用内下载安装包、MD5 校验并调起系统安装器，首次安装会引导开启「安装未知应用」权限。
- **强制更新**：服务端标记为强制更新时，更新弹窗不可关闭，需完成下载并安装新版本后继续使用。
- **卡密授权**：新增卡密验证与设备绑定，授权信息加密保存；启动时自动校验，支持后台配置验证文案与购买入口。
- **公告与热更新**：支持启动公告弹窗、已读与不再提示设置；热更新补丁后台静默下载并在下次启动加载。
- **编辑标签页**：移除独立顶栏，返回键、标题与音质标签直接浮动在页面上，上滑时向两侧淡出；标签有改动未保存退出时提醒保存。
- **界面细节**：扩大封面操作按钮点击区域；关于页图标更新；登录网页与用户协议页面全宽铺满，移除多余留白与圆角边框。

### 更早版本

完整版本记录请查看 [GitHub Releases](https://github.com/oplty5466/lyrictag/releases)。

## 技术架构

歌词标签客户端采用 **Kotlin + Jetpack Compose + Miuix** 构建界面与交互，数据层使用 Java 实现标签解析、读写、日志与反馈上传，单模块 Gradle 工程。

- **表现层**：Compose 页面栈（首页 / 下载 / 设置）、编辑页、用户反馈、法律条款与子页面；基于 `miuix-ui`、`miuix-glass`、`miuix-icons-symbol` 0.9.5-rc08。
- **动效层**：页面切换圆形蒙版、多选顶栏退场、列表弹簧回弹、底部按钮水珠星屑、弹窗入场弹簧。
- **数据层**：`Id3`、`TagIO`、`CoverReader`、`LyricTools`、`TagHistory`、`DirectMusicSearch`、`MusicApi`、`UpdateChecker`、`NetDiagnostics` 等模块。
- **更新与授权**：启动自动更新检查、应用内下载安装、卡密授权校验、公告弹窗、代码热更新，以及安装包签名校验与授权文件加密保存。
- **构建管线**：Gradle 9.9.4（wrapper）→ `:app:assembleRelease` → `zipalign` → `apksigner`；GitHub Actions 负责版本发布。
- **本地化**：`assets/i18n.json` 统一维护八种语言词条与动态文案模板。

## 构建

环境要求：JDK 17、Android SDK Platform 37.2 与 Build-Tools 36.0.0。

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

./gradlew :app:assembleRelease --no-daemon
```

构建输出：`app/build/outputs/apk/release/app-release-unsigned.apk`。发布前使用 `zipalign` 与 `apksigner` 签名。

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
├── docs/                      开发文档
├── .github/workflows/         发布工作流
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
| **本地数据** | 音乐文件、标签、封面、歌词与历史记录均在设备本地处理；仅在线搜索、下载、授权校验、更新检查与反馈提交时联网 |
| **权限** | 音频读取 / 存储 / 所有文件访问权限用于扫描本地音乐并写回标签；安装更新时需要安装未知应用权限，可在系统设置中随时管理 |
| **服务端** | 客户端开源；在线服务与接口配置由部署者自行维护，不在仓库中提供 |

## 注意事项

- **签名密钥**：仓库不包含签名密钥、服务器密码或管理员凭据；本地构建请使用自己的 keystore。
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
