# 歌词标签 LyricTag 架构说明

## 多语言

应用以简体中文作为源语言：繁體中文通过 `data/TsConvert.toTraditional()` 基于 OpenCC 字表转换，English / 日本語通过 `res_apk/assets/i18n_en.json`、`i18n_ja.json` 词条映射。`Loc` 统一处理语言偏好、系统语言判定与运行时翻译；首次启动默认跟随系统语言，可在设置中切换。

## 1. 总体形态

歌词标签（LyricTag）是一个**单模块、纯 Java、原生 Android** 应用：

- 包名：`com.xjcheng.musictageditor.glass`
- 最低 Android 版本：API 21（Android 5.0）
- targetSdk：34，compileSdk：35
- 不使用 Gradle、Kotlin、AndroidX、Jetpack 或第三方网络/图片库
- UI 完全由 Java 代码动态创建，未使用 XML 布局
- 依赖仅来自 Android Framework 与 JDK 标准库

## 2. 分层结构

### 表现层（Activity）

| 页面 | 职责 |
| --- | --- |
| `AgreementActivity` | 首次启动的用户协议与隐私政策确认，随后进入主页 |
| `MainActivity` | 首页：扫描本地音乐、四类视图、搜索、下拉刷新、选择与批量操作入口 |
| `EditorActivity` | 单曲标签 / 封面 / 歌词编辑、逐字段检索、歌词工具、单曲更多操作 |
| `SettingsActivity` | 主题、显示、隐藏歌曲、缓存、用户反馈入口、检查更新等设置 |
| `DownloadActivity` | 24bit 双音源搜索、试听、音质选择、下载与登录入口 |
| `PickerActivity` | 在线匹配结果选择与分页加载 |
| `FeedbackActivity` | 用户反馈：自由文字、联系方式、可选错误日志、最多 5 张图片（每张 ≤3MB） |
| `BatchEditActivity` / `BatchMatchActivity` / `BatchReplaceActivity` / `BatchFixActivity` / `FileNameActivity` | 批量标签修改、自动匹配、查找替换、修正与文件名处理 |
| `AboutActivity` / `DonateActivity` | 关于、版本说明、来源署名与打赏入口 |
| `DownloadActivity` / `WebViewActivity` | 24bit 登录注册与网页授权；登录 / 注册地址由服务端临时链接跳转 |
| `ErrorLogActivity` | 本机错误日志查看、复制与清空 |

### UI 工具层（`ui`）

- `Ui`：统一创建 TextView / 按钮 / 输入框 / 弹窗 / 列表项、处理 dp 换算、按压反馈与安全区
- `GlassDrawable`：磨砂玻璃背景（高不透明度半透明底 + 细噪点纹理 + 细描边，不使用白色高光）
- `FocusDrawable`：输入框聚焦动效（底色染色、强调描边动画；下划线模式从左向右展开）
- `BlurUtil`：将当前页面低分辨率采样并做两遍盒式模糊，用于公告与离线模式弹窗背景快照
- `Spinner`、`Thumb`、`Toggle`：自定义加载动画、缩略图控件与开关
- `PageTemplates` / `TransitionHelper`：页面展开过渡与模板缓存
- `Theme`：亮 / 暗双主题色板

### 数据与领域层（`data`）

- 标签读写：`Id3`、`FlacTag`、`Mp4Tag`、`TagIO`
- 扫描与封面：`MusicScanner`、`CoverReader`、`Song`
- 在线检索：`MusicApi`（网易云、QQ 音乐、酷狗、iTunes、LRCLIB，通过服务端临时链接调用）
- 服务端链接：`Endpoint`（字节混淆服务端地址，运行时还原）、`LinkStore`（`/api/links` 拉取、缓存、临时链接拼接与 410 失效重拉）、`CardStore`（主服务请求与设备标识）
- 文本处理：`LyricTools`、`TsConvert`（OpenCC 简繁字表）
- 持久化：`TagHistory`、`ErrorLog`、`Prefs`、`FeedbackApi`

### 基础设施层

- `BaseActivity`：统一页面生命周期、圆角窗口、安全区、主题、临时链接缓存初始化、前后台计数与页面过渡
- `Net`：轻量网络状态判断（只检查活动网络是否具备 Internet 能力，不检测 Root / VPN / 代理 / 抓包）
- `KeyPermissions`：各 Android 版本关键权限检测（音频读取 / 存储 / 所有文件访问）；首页每次 `onResume` 被动复查并重新申请
- `Prefs`：SharedPreferences 配置读写
- `NoticeCenter`：启动时检查网络：有网拉取并展示公告；无网展示“离线模式”弹窗（点击确定关闭）
- `UpdateCenter`：版本更新检查与 APK 下载校验；离线时跳过自动检查或提示无网络
- `HotUpdateCenter`：热更新后台静默下载、校验、待生效标记与退后台静默重启
- `HotHooks`：热更新加载与能力扩展，详见下方“热更新机制”
- `External`：外部应用检测与跳转前二次确认
- `ApkProvider`：通过 FileProvider 暴露安装包文件

## 离线模式与网络访问

- 每次进入应用只检查网络状态，不进行卡密或服务器强校验；公告拉取失败不阻断进入应用。
- 有网络时：拉取公告、检查版本更新、检查热更新、按需拉取 `/api/links` 临时链接。
- 无网络时：弹出“离线模式”弹窗，点击“确定”关闭；首页扫描、单曲编辑、批量修改本地文件、标签历史等功能可用；在线搜歌词 / 搜封面、字段检索、批量自动匹配、音乐下载、登录注册、检查更新、提交反馈点击时提示“当前无网络，请联网后再试”。
- 客户端不保存第三方接口硬编码地址；`LinkStore` 缓存服务端下发的临时链接，并在过期或收到 410 时重新拉取。

## 用户反馈

- `FeedbackActivity` 提供多行文字输入、选填联系方式、默认勾选的“附带最近错误日志”以及图片选择（最多 5 张，每张不超过 3MB）。
- 图片选择使用 `ACTION_GET_CONTENT`，客户端读取 URI 后检查大小与文件魔数（JPG / PNG / GIF / WebP）；超过 3MB 时通过采样与 JPEG 质量压缩到限制以内。
- `FeedbackApi` 组装 JSON 提交到服务端 `/api/feedback`；服务端保存图片文件与反馈 JSON，后台可查看图片缩略图、错误日志与联系方式。

## 热更新机制

- 启动时 `HotHooks.prepareAndInit` 加载应用私有目录 `hotfix/patch.dex`，约定入口为：
  - `public static int version()`：返回补丁版本号（当前服务端为 R4 / version=4）
  - `public static String hook(String key, String fallback)`：按键覆盖宿主的配置或文案
- 宿主可热更项：
  - `app_name`：应用显示名（设置页、关于页、更新弹窗等）
  - `version_name`：界面与更新检查使用的版本名（`UpdateCenter.currentVersionName`）
  - `icon_variant`：桌面图标 / 名称样式（`default` / `lyrictag` / `beta`，对应预先声明的 `activity-alias`：`LauncherDefault`、`LauncherLyricTag`、`LauncherBeta`）
  - 任意界面文案：`Loc.t` 在翻译前调用 `HotHooks.overrideText(原文)`，补丁可覆盖任意经 `Loc` 输出的文本；未命中会缓存未命中结果
  - 其他配置：`HotHooks.string(context, key, fallback)` / `HotHooks.hook(context, key, fallback)`；补丁也可通过 `ActivityThread` 注册 `ActivityLifecycleCallbacks` 修改行为
- 服务端 `/api/hotfix` 可选下发 `app_name`、`icon_variant`、`app_version`，客户端下载成功并校验 MD5 后保存到 SharedPreferences
- 静默更新流程：`HotUpdateCenter.checkOnLaunch` 在联网时请求 `/api/hotfix`；发现新补丁后在后台静默下载并校验 size / md5，写入 `hotfix/patch.dex` 与 `pending_restart` 标记；不弹下载进度条、不提示重启
- 生效流程：下次进入应用自动加载新补丁；退到后台且 `pending_restart` 为真时，`BaseActivity` 在活动计数归零后通知 `HotUpdateCenter.onAppBackgrounded`，延迟约 800ms 后静默结束进程，下次进入加载新补丁
- 同一补丁版本下服务端替换 dex 时，客户端通过比较本地与远端 MD5 触发重新下载；已匹配的已下载补丁不会重复下载

## 3. 核心数据流

1. **启动**：`AgreementActivity` 检查协议确认 → 进入 `MainActivity`；`BaseActivity` 初始化 `LinkStore`，`MainActivity` 在 `onResume` 触发 `NoticeCenter.maybeShow`。
2. **网络检查与公告**：`Net.hasNetwork` 判断联网；有网请求 `/api/notice` 展示公告，无网展示离线模式弹窗；公告请求失败直接放行。
3. **扫描**：`MusicScanner` 优先查询 MediaStore，并用文件系统扫描补充；结果缓存为 JSON，首页先展示缓存再后台刷新。
4. **编辑**：`EditorActivity` 通过 `TagIO` 读取对应格式标签；保存时按格式写回（MP3 / FLAC / M4A）。
5. **在线匹配**：`MusicApi` 通过 `LinkStore` 获取临时链接调用网易云、QQ 音乐、酷狗、iTunes 等接口并排序结果；`PickerActivity` 展示并分页加载；用户选定后写回标签与封面。
6. **下载**：`DownloadActivity` 通过服务端临时链接与 24bit 页面搜索、试听和下载，使用 WebView Cookie 识别登录状态；登录 / 注册页通过 `LinkStore.go` 跳转。
7. **批量操作**：`MainActivity` 多选后进入对应批量页面，复用 `TagIO` 与 `MusicApi`。
8. **反馈**：`FeedbackActivity` 收集内容、日志与图片，`FeedbackApi` 上传到服务端 `/api/feedback`。
9. **发布与更新**：`UpdateCenter` 请求更新接口获取 APK 下载地址与校验信息；`ApkProvider` 调用系统安装器；`HotUpdateCenter` 静默下载并加载热更新 DEX。

## 4. 持久化与并发

- 配置：`SharedPreferences`
- 缓存 / 历史 / 错误日志：应用私有目录下的 JSON 或文本文件
- 临时链接缓存：`link_store_prefs`
- 隐藏歌曲列表、登录 Cookie：本地持久化
- 并发：Java `Thread`、`Handler`、`runOnUiThread`；没有协程或 Rx 框架
- 图片：`BitmapFactory` + 内存缓存，无第三方图片加载库

## 5. 构建与发布管线

`build.sh` 执行以下步骤：

1. `javac -source 8 -target 8` 编译 `src/` 下全部 Java 文件
2. `jar` 打包 + `d8` 转为 `classes.dex`
3. `apktool b res_apk` 编译资源、清单与 `apktool.yml`
4. 合并 `classes.dex` 与资源 APK
5. `zipalign` 对齐
6. `apksigner` 使用外部密钥签名

GitHub Actions 的 `publish-beta.yml` 与 `release.yml` 均从仓库源码开始：检出源码 → 安装 JDK 17、Android SDK 35 与 apktool → 从 Secrets 还原签名 keystore → 执行 `./build.sh dist` → 校验签名与产物 → 上传到 GitHub Releases。工作流不下载 CDN 上的现成 APK 或源码包。