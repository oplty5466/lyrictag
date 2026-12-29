<div align="center">
  <img src="assets/readme/banner.png" width="100%" alt="歌词标签 LyricTag — 本地优先的 Android 音乐标签编辑器">
</div>

<h1 align="center">歌词标签 · LyricTag</h1>

<p align="center">
  <b>本地优先的 Android 音乐标签编辑器</b><br>
  扫描本机音乐，匹配歌曲信息、封面与歌词，再把修改直接写回文件。
</p>

<p align="center">
  <a href="https://github.com/oplty5466/lyrictag/releases/latest"><img src="https://img.shields.io/github/v/release/oplty5466/lyrictag?style=flat-square&label=release&color=2EA36B" alt="GitHub release"></a>
  <img src="https://img.shields.io/badge/Android-5.0%2B%20(API%2021)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 5.0+">
  <img src="https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17">
  <img src="https://img.shields.io/github/license/oplty5466/lyrictag?style=flat-square&color=5B8CFF" alt="MIT License">
  <img src="https://img.shields.io/badge/i18n-%E7%AE%80%E4%BD%93%20%C2%B7%20%E7%B9%81%E9%AB%94%20%C2%B7%20EN%20%C2%B7%20%E6%97%A5%E6%9C%AC%E8%AA%9E-5B8CFF?style=flat-square" alt="简体中文 · 繁體中文 · English · 日本語">
</p>

<p align="center">
  <a href="#界面预览">界面预览</a> ·
  <a href="#下载与安装"><b>下载与安装</b></a> ·
  <a href="#功能特性">功能特性</a> ·
  <a href="#更新日志">更新日志</a> ·
  <a href="#技术架构">技术架构</a> ·
  <a href="#协议与数据">协议与数据</a> ·
  <a href="#注意事项">注意事项</a> ·
  <a href="#构建">构建</a>
</p>

---

## 界面预览

<table align="center">
  <tr>
    <td align="center" width="50%">
      <img src="assets/readme/home.png" width="92%" alt="歌词标签首页：每日一言、搜索与四类视图">
      <br><sub>首页 · 每日一言、搜索与歌曲 / 专辑 / 艺术家 / 文件夹视图</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/readme/editor.png" width="92%" alt="编辑标签页：封面、搜歌词、搜封面与逐字段多源检索">
      <br><sub>编辑标签 · 封面、搜歌词 / 搜封面与逐字段多源检索</sub>
    </td>
  </tr>
</table>

## 为什么是 LyricTag

| 本地优先 | 离线可用 | 批量高效 | 四语言 · 静默热更新 |
| :--- | :--- | :--- | :--- |
| 标签、封面与歌词直接写回本地文件，不依赖云端曲库，也不上传你的音乐。 | 无网络时提示离线模式，本地扫描、标签编辑、歌词与封面读写继续可用。 | 批量编辑、批量自动匹配、查找替换、批量修正与文件名处理，整理曲库更省事。 | 简体中文、繁體中文、English、日本語；支持应用内更新推送与后台静默 DEX 热更新。 |

## 下载与安装

<p align="center">
  <a href="https://github.com/oplty5466/lyrictag/releases/latest">
    <img src="https://img.shields.io/badge/%E4%B8%8B%E8%BD%BD%E6%9C%80%E6%96%B0%E7%89%88-v6.2.17Beta-2EA36B?style=for-the-badge&logo=android&logoColor=white" alt="下载最新版 v6.2.17Beta">
  </a>
</p>

| 项目 | 信息 |
| :--- | :--- |
| 当前版本 | **v6.2.17Beta**（versionCode `32`） |
| 安装包 | [`LyricTag-6.2.17Beta.apk`](https://github.com/oplty5466/lyrictag/releases/latest) |
| MD5 | `b16e1f89b241ff9d06ec690ee0720409` |
| 系统要求 | Android 5.0+（API 21+），targetSdk 34 |
| 历史版本 | [GitHub Releases](https://github.com/oplty5466/lyrictag/releases) |
| 问题反馈 | 应用内「设置 → 用户反馈」或 [GitHub Issues](https://github.com/oplty5466/lyrictag/issues) |

**安装提示**

1. 从 Releases 下载最新 APK，允许浏览器或文件管理器“安装未知来源应用”。
2. 首次启动需同意用户协议与隐私政策，并按提示授予音频读取 / 存储 / 所有文件访问权限；应用每次进入都会被动复查关键权限，缺失时重新申请。
3. 授权后即可扫描本地音乐。改写标签需要“所有文件访问”权限，建议在系统设置中保持开启。

## 功能特性

| 模块 | 能力 |
| :--- | :--- |
| **音乐管理** | 本地音乐扫描；歌曲 / 专辑 / 艺术家 / 文件夹四类视图；搜索与筛选；下拉刷新；隐藏歌曲与彻底删除；错误日志 |
| **标签编辑** | MP3（ID3v2.2 / 2.3 / 2.4）、FLAC（Vorbis Comment）、M4A / MP4（iTunes atoms）；标题、艺术家、专辑、专辑艺术家、曲目号、年份、流派、注释、歌词与内嵌封面读写 |
| **在线匹配** | 网易云音乐、QQ 音乐、酷狗音乐、iTunes 多源检索；逐字段匹配；歌词与封面匹配；歌词工具与简繁转换；音源接口经服务端临时链接调用 |
| **批量处理** | 批量修改、批量自动匹配、批量查找替换、批量修正、文件名处理；标签历史记录 |
| **音乐下载** | 24bit 双音源搜索、试听、音质选择与下载；登录 / 注册页与音乐接口由服务端下发约 15 分钟临时链接，过期自动重拉 |
| **离线模式** | 启动只检查网络：有网拉取公告，无网弹“离线模式”可点确定关闭；本地功能可用，在线搜索 / 音乐下载 / 登录注册 / 检查更新 / 提交反馈点击时提示无网络 |
| **用户反馈** | 自由填写反馈内容与选填联系方式；可附带最近错误日志（默认勾选）和最多 5 张图片（每张不超过 3MB，超大自动压缩）；不限制 VPN、代理或抓包环境 |
| **界面体验** | 亮 / 暗双主题；磨砂玻璃卡片与弹窗；弹窗背景模糊；输入框聚焦动效；底部菜单贴边滑入 |
| **多语言** | 简体中文、繁體中文、English、日本語；首次启动自动跟随系统语言，可在设置中切换 |
| **更新与热更** | 公告弹窗、版本更新推送、APK 下载校验覆盖安装；热更新改为后台静默下载，无下载条与重启提示，下次进入或退到后台时自动生效 |

## 更新日志

### v6.2.17Beta · versionCode 32

- **音乐详情页精简**：移除页面内多余的标题、搜索栏、音质标识与下载提示，详情页面内容更集中。
- **搜索结果专辑封面**：音乐搜索结果展示真实专辑封面；封面优先通过带时效的临时链接加载，加载失败时自动回退显示原专辑图片。
- **视觉与交互升级**：采用更明亮的蓝青配色与层次；新增顶部渐变主视觉区、胶囊式分段切换、渐变圆角按钮与更柔和的卡片圆角；轻触按键加入细腻触感反馈，并优化按压回弹动效。
- **渐进式重构**：新增 `AppInfo` 统一版本信息，抽取 `MusicCoverResolver` 独立管理封面加载与回退策略，抽取 `MusicWebCleaner` 管理内置网页展示清理逻辑；现有 Java / View 架构与构建流程保持不变，降低后续模块迁移风险。

### v6.2.16Beta · versionCode 31

- **用户反馈完善**：支持填写文字、联系方式、附带最近错误日志及最多 5 张图片；支持 JPG、PNG、GIF、WebP、BMP、HEIC、AVIF、TIFF 等常见图片格式，超出大小限制的图片将自动压缩。
- **反馈问题修复**：修复提交反馈时偶发提示“图片数据格式不正确”的问题，修复打开“用户反馈”时意外退出的问题。
- **更新体验优化**：更新文件下载状态改由系统通知栏展示，应用内不再弹出提示；下次启动或切至后台后自动完成更新。
- **离线与启动优化**：优化离线使用体验，精简多余校验流程，提升启动与使用流畅度。
- **文案规范化**：统一应用内版本说明、用户协议与隐私政策的表述方式。

### v6.2.15Beta · versionCode 30

- **离线模式与取消强校验**：取消卡密、验证服务器轮询与运行环境强校验；启动只检查是否有网络，有网拉取公告，无网弹出“离线模式”弹窗，点击确定即可关闭；本地标签编辑继续可用，在线功能点击时提示无网络；不再限制 VPN、代理或抓包环境。
- **服务端链接临时化**：音乐下载地址、第三方登录 / 注册地址、各音源 API 地址与每日一言接口全部移至服务端配置；客户端通过 `/api/links` 获取有效期约 15 分钟的临时链接，过期自动重拉，服务端通过 `/t/<token>` 代理与 `/go/<token>` 跳转。
- **服务端域名不明文入库**：客户端服务端地址改为字节混淆与运行时还原，构建后的 DEX 中不出现明文服务域名或完整地址；第三方 API 不再硬编码在客户端源码中。
- **用户反馈重写**：反馈页支持自由文字、选填联系方式、可选错误日志与最多 5 张图片（每张不超过 3MB，客户端自动压缩并校验魔数）；服务端保存图片、日志与反馈内容，后台可查看图片与日志。
- **静默热更新**：热更新改为后台静默下载与校验，不再弹出下载进度条和重启确认；下次进入应用或应用退到后台时自动重启加载新补丁。
- **构建与发布流程**：GitHub Actions 改为从仓库源码编译、签名并发布，不再下载外部 CDN 上的现成 APK 或源码包；对外文档与发布说明仅保留“由 AI 辅助构建完成”。

### v6.2.15Beta · versionCode 29

- **编辑页快捷操作精简**：移除“搜歌名”按钮，只保留“搜歌词”与“搜封面”两个等宽入口。
- **字段检索接入多音源**：标题、艺术家、专辑、专辑艺术家后的“检索”会按设置页音源开关聚合搜索网易云音乐、QQ 音乐、酷狗音乐与 iTunes，并按相关度排序。
- **GitHub 首页重做**：新增品牌横幅、实机界面预览与更清晰的功能 / 架构 / 协议 / 注意事项排版。

<details>
<summary>查看更早的 6.2.x 更新摘要</summary>

- **v6.2.15Beta · versionCode 28**：权限授权更顺手，申请关键权限跳转系统设置时直接进入；每次进入被动复查权限；新增 English / 日本語；磨砂玻璃与动效；修复筛选与设置页排版；热更新标签仅保留 `R4`；补丁可覆盖版本名、应用名、文案与预置图标样式。
- **v6.2.0 — v6.2.10**：首页每日一言、搜索与四类视图重排；页面过渡动画；亮 / 暗主题与安全区适配；音乐下载页双列结果、后选音质、试听与提速；歌曲删除（彻底删除 / 仅隐藏）；公告弹窗与运行环境拦截历史版本；自动检查更新与 APK 下载安装；DEX 热更新加载器；登录与注册页简化。
- **更早版本**：来源署名、二创作者捐献页与赞赏码入口；用户协议与隐私政策确认。

</details>

完整历史请查看 [GitHub Releases](https://github.com/oplty5466/lyrictag/releases)。

## 技术架构

歌词标签采用**单模块、纯 Java、原生 Android** 架构：不使用 Gradle、Kotlin、AndroidX 或 Jetpack，UI 全部由 Java 代码构建，依赖仅来自 Android Framework 与 JDK 标准库。

```mermaid
flowchart TB
    subgraph UI["表现层 · Activity"]
        A["MainActivity · EditorActivity · SettingsActivity<br/>DownloadActivity · PickerActivity · FeedbackActivity<br/>Batch*Activity · AboutActivity · ErrorLogActivity"]
    end
    subgraph TOOL["UI 工具层"]
        B["Ui · Theme · GlassDrawable · FocusDrawable<br/>BlurUtil · Spinner · Thumb · Toggle · PageTemplates"]
    end
    subgraph DOMAIN["数据与领域层"]
        C["Id3 · FlacTag · Mp4Tag · TagIO<br/>MusicScanner · CoverReader · Song · MusicApi<br/>LyricTools · TsConvert · TagHistory<br/>Endpoint · LinkStore · CardStore · FeedbackApi<br/>MusicCoverResolver · MusicWebCleaner · AppInfo"]
    end
    subgraph CORE["基础设施层"]
        D["BaseActivity · Net · KeyPermissions · Prefs · Loc<br/>NoticeCenter · UpdateCenter · HotUpdateCenter<br/>HotHooks · External · ApkProvider"]
    end
    subgraph BUILD["构建管线"]
        E["javac → d8 → apktool b → zipalign → apksigner<br/>GitHub Actions 源码构建发布"]
    end
    UI --> TOOL
    UI --> DOMAIN
    DOMAIN --> CORE
    CORE --> BUILD
```

- **表现层**：`Activity` 页面 + 代码创建的 View；`AgreementActivity` 负责首次协议确认，`MainActivity` 负责扫描与四类视图，`EditorActivity` 负责单曲编辑，`FeedbackActivity` 负责用户反馈。
- **UI 工具层**：统一控件、弹窗、主题、磨砂玻璃、输入框聚焦动效与背景模糊。
- **数据与领域层**：标签读写、音乐扫描、封面读取、在线检索、歌词工具、简繁转换、服务端地址还原、临时链接缓存与反馈提交。
- **基础设施层**：权限、配置、网络状态、公告、更新与静默热更新、外部跳转与安装包共享。
- **本地化**：`Loc` 统一处理语言偏好与系统语言；繁體中文基于 OpenCC 字表转换，English / 日本語读取 `res_apk/assets/i18n_*.json`。
- **渐进式重构**：版本信息、搜索结果封面解析与内置网页清理已拆为独立模块；核心标签读写与现有 Java / View 架构保持稳定，便于后续按模块逐步迁移。
- **构建管线**：`javac` → `d8` → `apktool b` → `zipalign` → `apksigner`，命令行 `build.sh` 一键完成。

详细说明见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 协议与数据

| 类型 | 说明 |
| :--- | :--- |
| **开源协议** | [MIT License](LICENSE) |
| **第三方组件** | OpenCC 简繁转换字表（Apache-2.0）等，见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) |
| **网络协议** | 服务端接口：HTTP/1.1 + JSON；服务端地址在客户端运行时还原，不在 APK 中明文保存；第三方音乐接口、登录注册与下载地址由服务端签发约 15 分钟临时链接，过期自动重拉 |
| **接口文档** | 路径、参数与数据结构见 [docs/PROTOCOL.md](docs/PROTOCOL.md) |
| **反馈数据** | 反馈内容、选填联系方式、最近错误日志与最多 5 张图片（每张不超过 3MB）；仅在用户主动提交时上传 |
| **音频标签** | ID3v2.2 / 2.3 / 2.4、Vorbis Comment、MP4 / iTunes atoms |
| **歌词格式** | LRC 文本；支持逐字段匹配与内嵌歌词读写 |

## 注意事项

- **签名密钥**：仓库不包含签名密钥、服务端后台密码或管理员凭据；本地构建需要通过 `KEYSTORE`、`KEY_ALIAS`、`KS_PASS`、`KEY_PASS` 提供。GitHub Actions 签名需要配置仓库 Secrets：`KEYSTORE_BASE64`（签名 keystore 的 base64）、`KEY_ALIAS`、`KS_PASS`、`KEY_PASS`。
- **网络传输**：服务端按设计继续使用 HTTP/1.1，不启用 HTTPS；客户端不把服务端域名以明文写入安装包，但 HTTP 链路本身没有 TLS 加密，请避免在不可信网络中用该通道提交敏感信息。
- **离线模式**：无网络时本地扫描、标签编辑与读写正常可用；在线搜索、音乐下载、登录注册、检查更新与提交反馈会提示无网络。
- **所有文件访问**：Android 11+ 需要该权限才能改写任意目录下的音乐标签；上架应用商店前需评估分区存储 / SAF 方案并准备权限说明。
- **版权与范围**：仅处理用户有权访问的本地音乐文件，不绕过加密音频、付费内容或第三方平台 DRM。
- **第三方在线服务**：在线检索接口与 24bit 下载额度由第三方提供，可能变化、限流或关闭；客户端通过服务端临时链接调用，不保证长期可用。
- **多语言回退**：未收录词条、服务端下发内容与部分错误日志可能回退显示原文。
- **热更新边界**：热更新在后台静默下载，下次进入应用或退到后台时自动生效；依赖服务端 MD5 校验与下载校验，无法修改系统“应用信息”中的 `versionCode` / `versionName` 与安装包签名。
- **安全提示**：不要在 Issue、日志或提交中公开密钥、签名文件、服务器账号或用户隐私数据；提交反馈前可查看并清空本机错误日志。

完整说明见 [docs/NOTES.md](docs/NOTES.md)。

## 构建

环境要求：JDK 17、Android build-tools 35、`android-35` 平台包与 `apktool`。本地可将工具放在工程上级 `tools/` 目录，或通过 `TOOLS` 指定绝对路径。

```bash
TOOLS=/path/to/tools \
KEYSTORE=keystore/glass.keystore \
KEY_ALIAS=glass \
KS_PASS=你的签名密码 \
KEY_PASS=你的密钥密码 \
./build.sh dist
```

构建产物：`dist/歌词标签_6.2.17Beta.apk`。仓库不包含 keystore，请使用自己的签名文件或按上述环境变量指定。

**GitHub Actions**：`.github/workflows/publish-beta.yml` 与 `.github/workflows/release.yml` 都会从仓库源码开始，安装 JDK 17、Android SDK 35 与 apktool，执行 `./build.sh dist` 完成编译、对齐与签名，再上传到 GitHub Releases；不再下载 CDN 上的现成 APK 或源码包。首次使用前请在仓库 Settings → Secrets and variables → Actions 中配置 `KEYSTORE_BASE64`、`KEY_ALIAS`、`KS_PASS`、`KEY_PASS`。

## 目录结构

```text
.
├── src/                       Java 源码（按表现层 / 流程 / 数据 / UI / 热更新分包）
├── res_apk/                   AndroidManifest、资源、assets 多语言词条与 apktool 配置
├── docs/                      架构、协议与注意事项文档
├── assets/readme/             GitHub 首页横幅等文档素材
├── .github/workflows/         源码构建与发布工作流
├── build.sh                   一键构建脚本
├── LICENSE                    MIT License
└── THIRD_PARTY_NOTICES.md     第三方组件许可说明
```

## 文档导航

| 文档 | 内容 |
| :--- | :--- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 分层架构、页面与模块职责、离线模式、临时链接与热更新机制 |
| [docs/PROTOCOL.md](docs/PROTOCOL.md) | 服务端临时链接、公告、更新、热更新、反馈接口与数据结构 |
| [docs/NOTES.md](docs/NOTES.md) | 权限、隐私、网络、离线模式、第三方服务与发布注意事项 |
| [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) | 第三方组件与许可声明 |
| [LICENSE](LICENSE) | MIT License 全文 |

## 来源与致谢

基于原作者 **vincentlwc** 的「音乐标签（MusicTag）」Android 版功能与界面重写的开源学习项目，与原作者无官方关联。感谢所有开源工具与词典作者，以及参与反馈和测试的用户。

本项目在重构、文档与构建发布流程中由 AI 辅助构建完成。

---

<div align="center">
  <sub>LyricTag · 歌词标签 — 本地优先的 Android 音乐标签编辑器</sub><br>
  <sub>MIT License · 如果这个项目对你有帮助，欢迎点一个 Star ⭐</sub>
</div>