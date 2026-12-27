# 歌词标签 LyricTag

歌词标签（LyricTag）是一款本地优先的 Android 音乐标签编辑器，支持 MP3、FLAC、M4A / MP4 标签与封面读写、在线歌词与封面匹配、批量处理以及音乐下载。

## 当前版本

- 版本：**v6.2.15Beta**（versionCode 28）
- Release：https://github.com/oplty5466/lyrictag/releases/tag/v6.2.15Beta
- 安装包：`LyricTag-6.2.15Beta.apk`
- MD5：`52b22b3c6d7df71fd36fa41e03a67273`

### 更新内容（v6.2.15Beta）

- 整理源码结构，清理反编译冗余注释与未使用导入，补齐架构 / 协议 / 注意事项文档
- 新增多语言：简体中文、繁體中文、English、日本語；首次启动自动跟随系统语言，可在设置中切换
- 设置页热更新状态只保留 `R4` 标签；检查更新右侧显示为 `v6.2.15Beta · R4`
- 修复首页专辑 / 艺术家 / 文件夹筛选不生效的问题
- 全局卡片、弹窗、底部栏采用磨砂玻璃材质：细噪点磨砂 + 半透明底 + 细描边，不添加白色高光 / 闪光；背景保持纯灰 / 纯白无渐变
- 输入框获得焦点时底色轻微染色，并动态渐显蓝色描边（下划线输入框从左向右展开强调线）
- 每次进入应用被动复查关键权限（音频读取、存储与所有文件访问）；缺失时重新申请，被永久拒绝时引导到系统设置；进入系统设置授权时直接跳转，不再弹出“即将离开应用”的确认框
- 公告、卡密、无网络 / 环境拦截、版本更新与热更新弹窗弹出时对背景做模糊；无网络拦截页使用当前画面快照模糊叠加层
- 底部选择菜单改为全屏容器内底部贴边的滑入布局，修复弹出时先偏上再跳到底部的 UI 偏移
- 增强热更新：补丁可覆盖应用版本号（界面显示）、应用名、界面文案，并可切换桌面图标 / 名称样式；支持与 R4 补丁协同
- 保留音乐下载、24bit 登录、更新推送、歌曲删除、卡密校验与热更新补丁功能

## 功能概览

- 本地音乐扫描与歌曲 / 专辑 / 艺术家 / 文件夹四类视图
- MP3（ID3v2.2 / 2.3 / 2.4）、FLAC、M4A / MP4 标签与内嵌封面编辑
- 在线检索歌曲信息、歌词、封面，支持逐字段匹配
- 批量编辑、批量自动匹配、批量替换、文件名处理、批量修正
- 歌词工具、简繁转换、标签历史、隐藏歌曲与错误日志
- 音乐下载、24bit 登录、应用更新推送与热更新补丁
- 多语言界面：简体中文、繁體中文、English、日本語

## 技术架构

歌词标签（LyricTag）采用**单模块原生 Android Java 应用**架构：

- **表现层**：`Activity` 页面 + 代码构建的 View；没有 XML 布局，也没有 AndroidX / Jetpack 依赖。
- **UI 工具层**：`ui/Ui`、`GlassDrawable`（磨砂玻璃噪点 / 高光 / 描边）、`BlurUtil`（弹窗背景模糊与快照模糊）、`Spinner`、`Thumb`、`Toggle` 提供控件、弹窗、主题与动画。
- **数据与领域层**：标签读写（`Id3`、`FlacTag`、`Mp4Tag`、`TagIO`）、扫描（`MusicScanner`、`CoverReader`）、在线接口（`MusicApi`）、历史与错误日志。
- **基础设施层**：`BaseActivity`、`Guard`、`Prefs`、`Loc`、`NoticeCenter`、`CardStore`、`UpdateCenter`、`HotUpdateCenter`、`HotHooks`、`FeedbackApi`。
- **本地化层**：`Loc` 统一处理语言偏好与系统语言判定；繁體中文复用 `TsConvert`，English / 日本語读取 `res_apk/assets/i18n_*.json`。
- **构建管线**：`javac` → `d8` → `apktool b` → `zipalign` → `apksigner`，不使用 Gradle。

详细说明见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 协议与数据格式

- 开源协议：**MIT License**，见 [LICENSE](LICENSE)
- 第三方组件：OpenCC 简繁转换词典（Apache-2.0）等，见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)
- 网络协议：应用更新 / 公告 / 卡密 / 反馈服务使用 **HTTP/1.1 + JSON**；在线音乐检索与下载主要使用 **HTTPS**；接口路径与数据结构见 [docs/PROTOCOL.md](docs/PROTOCOL.md)
- 音频标签格式：ID3v2.2/2.3/2.4、Vorbis Comment、MP4 / iTunes atoms；歌词使用 LRC 文本

## 注意事项

- 仓库不包含签名密钥；构建需通过环境变量提供 `KEYSTORE`、`KEY_ALIAS`、`KS_PASS`、`KEY_PASS`
- 更新 / 卡密服务当前使用明文 HTTP，正式环境建议迁移 HTTPS 并校验证书
- 应用需要“所有文件访问”权限才能改写任意目录下的音乐标签，Android 11+ 与商店审核需注意权限说明
- 只支持本地已授权音乐文件；不绕过加密音频、付费内容或第三方平台 DRM
- 在线音乐接口和 24bit 下载额度由第三方提供，可能变化或受限
- 多语言未收录词条会回退显示原文；服务端下发内容由服务端决定语言

完整说明见 [docs/NOTES.md](docs/NOTES.md)。

## 构建

需要 JDK 17、Android build-tools 35、android-35 平台包与 apktool。将工具放在工程上级 `tools/` 目录，或通过 `TOOLS` 指定绝对路径：

```bash
TOOLS=/path/to/tools KS_PASS=你的签名密码 KEY_PASS=你的密钥密码 ./build.sh dist
```

## 目录结构

```text
src/                  Java 源码
res_apk/              AndroidManifest、资源、assets 多语言词条与 apktool 配置
docs/                 架构、协议与注意事项文档
build.sh              命令行构建脚本
.github/workflows/    GitHub 发布流程
```

## 来源与致谢

基于原作者 vincentlwc 的「音乐标签（MusicTag）」Android 版功能与界面重写的开源学习项目，与原作者无官方关联。
