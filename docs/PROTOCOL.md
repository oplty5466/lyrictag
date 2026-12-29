# 歌词标签 LyricTag 协议与数据格式

## 1. 开源协议

- 歌词标签 LyricTag 自有代码采用 **MIT License**（见根目录 `LICENSE`）。
- 简繁转换字表来自 OpenCC 词典，遵循 **Apache License 2.0**。
- 项目基于原作者 vincentlwc 的「音乐标签（MusicTag）」公开功能与界面重写，保留署名；与原作者无官方关联。
- 应用名称、品牌图标及第三方服务名称归各自权利人所有。

## 2. 网络协议

### 2.1 主服务（公告 / 更新 / 热更新 / 临时链接 / 反馈）

- 传输协议：HTTP/1.1，不使用 HTTPS；请求体与响应体为 JSON（`application/json` 或表单）。
- 服务端地址不在 APK 中明文保存：客户端通过字节混淆数据在运行时还原主服务地址，所有自有接口都基于该地址拼接。
- 主服务路径与用途：

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/health` | 服务健康检查，返回版本与时间 |
| GET | `/api/links?app=lyrictag&v=<版本>` | 获取服务端配置的第三方链接与约 15 分钟有效期的临时链接 |
| GET / POST | `/t/<token>` | 临时链接代理：转发到对应第三方接口，返回原始响应 |
| GET | `/go/<token>` | 临时链接跳转：302 到登录、注册或音乐页面 |
| GET | `/api/quote` | 从服务端链接配置读取每日一言来源并代理返回 |
| GET | `/api/notice?app=lyrictag&v=<版本>` | 获取公告与购买链接配置 |
| GET | `/api/update?app=lyrictag&vc=<versionCode>` | 检查版本更新 |
| GET | `/api/hotfix?app=lyrictag&ver=<补丁版本>` | 检查热更新补丁 |
| POST | `/api/feedback` | 提交用户反馈（文字、联系方式、日志、最多 5 张图片） |
| GET | `/apk/lyrictag.apk` | 下载最新 APK |
| POST | `/api/card/verify`、`/api/card/check` | 兼容保留的卡密接口；客户端启动与运行期间不再强制调用 |

> `app=lyrictag` 为服务端兼容标识，不应随意更改；应用显示名与项目名变更不影响该参数。

**临时链接机制**

- 服务端在配置文件保存以下链接键，客户端不再内置第三方 API 地址：`music_search_netease`、`music_search_qq`、`music_download_api`、`music_page`、`login_page`、`register_page`、`netease_search`、`netease_stream`、`netease_cloudsearch`、`netease_lyric`、`qq_search`、`qq_detail`、`qq_lyric`、`qq_cover`、`kugou_search`、`kugou_lyric_search`、`kugou_lyric_download`、`itunes_search`、`lrclib_search`、`quote_source`。
- `/api/links` 返回形如 `http://<服务端>/t/<token>` 的临时链接、`ttl`（默认 900 秒）、`expiresAt`、`links`、`raw` 与 `webOrigin`。
- 客户端缓存临时链接，按 `ttl - 30` 秒提前失效；链接过期或 `/t/<token>` 返回 410 时自动重新拉取；离线时若本地缓存未过期仍可使用，否则提示无网络。
- `/t/<token>?p=<suffix>` 将 `p` 解码后拼接到对应第三方地址；`/go/<token>` 用于 WebView 打开登录 / 注册页与音乐详情页。
- 代理会自动补充对应站点的 Referer、Origin（24bit）与必要 Cookie，并将客户端 `X-LT-Cookie` 转发给 24bit；响应体原样返回，超过 20MB 拒绝。

更新接口返回字段：`ok`、`hasUpdate`、`enabled`、`versionCode`、`versionName`、`title`、`changelog`、`apkUrl`、`size`、`md5`、`force`、`publishedAt`。

**反馈接口**

请求 JSON 字段：`type`、`app`、`version`、`device`、`android`、`sdk`、`time`、`content`（反馈内容）、`logs`（最近错误日志，可选）、`contact`（联系方式，可选）、`images`（数组，最多 5 项，每项 `{name, mime, data}`，`data` 为 Base64）。`content`、`logs`、`images` 至少一项非空；单张图片解码后不超过 3MB，校验 JPG / PNG / GIF / WebP 魔数。服务端将图片保存到反馈上传目录，并在后台反馈列表展示缩略图与日志内容。

### 2.2 第三方音乐与内容服务

| 服务 | 协议 | 用途 |
| --- | --- | --- |
| 24bit.net | HTTPS（服务端代理） | 登录 / 注册、网易云与 QQ 音乐搜索、试听、下载 |
| 网易云音乐公开接口 | HTTPS（服务端代理） | 歌曲搜索、歌词、试听兜底、封面 |
| QQ 音乐公开接口 | HTTPS（服务端代理） | 歌曲搜索、歌词、封面 |
| 酷狗音乐公开接口 | HTTPS（服务端代理） | 歌曲搜索、歌词 |
| iTunes Search API | HTTPS（服务端代理） | 歌曲信息与封面检索 |
| Hitokoto（一言） | HTTPS（服务端代理） | 首页每日一言 |
| LRCLIB | HTTPS（服务端代理） | 歌词检索 |
| 微信 | `wxp://` | 打赏码保存到微信扫一扫 |

所有第三方接口均为公开 HTTP API，受第三方服务条款、频率限制和可用性影响。客户端仅保留自有服务端接口与核心封面图片下载；第三方 API 地址不硬编码在客户端。

### 2.3 外部跳转与 Intent

- 浏览器：`https://` / `http://`
- 邮件：`mailto:`
- 微信：`wxp://`、`weixin://`
- 安装 APK：`application/vnd.android.package-archive` + `ApkProvider`（FileProvider）
- 所有外部跳转前都会弹出离开确认

## 3. 数据格式

### 3.1 音频标签

| 格式 | 容器 | 标签标准 |
| --- | --- | --- |
| MP3 | MPEG Audio | ID3v2.2 / 2.3 / 2.4（含 USLT、TXXX、COMM 歌词兜底） |
| FLAC | FLAC | Vorbis Comment + PICTURE |
| M4A / MP4 | ISO BMFF | iTunes atoms（`©nam`、`©ART`、`©alb`、`covr` 等） |
| 歌词 | LRC | `[mm:ss.xx]` 时间轴文本，支持简繁转换与工具处理 |

可识别但不支持修改的加密格式：网易云 NCM、QQ 音乐 QMC / MFLAC / MGG、酷狗 KGM、酷我 KWM。应用只提示“加密文件不可修改”，不做解密。

### 3.2 本地配置与缓存

- SharedPreferences：主题、排序、过滤、隐藏歌曲、登录状态、临时链接缓存等
- JSON 文件：歌曲列表缓存、标签历史、公告配置等
- 错误日志：纯文本，可查看、复制或清空；仅在用户主动提交反馈并勾选附带时上传
- 临时链接缓存：`link_store_prefs`，保存服务端链接 JSON、原始链接、Web 来源与过期时间
- 历史卡密验证文件不再参与启动校验

### 3.3 版本、更新与热更新

- 版本号：`versionCode` 单调递增；`versionName` 形如 `6.2.17Beta`
- 启动行为：每次进入只检查网络；有网拉取公告并检查更新 / 热更新，无网弹出“离线模式”提示，点击确定关闭
- APK 校验：更新接口提供 `size` 与 `md5`，客户端下载后校验
- 热更新：服务端下发 DEX 补丁、版本号与 MD5；客户端后台静默下载并校验，写入 `hotfix/patch.dex` 与待生效标记
- 生效方式：下次进入应用自动加载新补丁；应用退到后台且有待生效补丁时静默结束进程，再次进入时生效
- 热更新响应字段：`ok`、`hasUpdate`、`enabled`、`version`、`versionName`（热更标签，如 `r4`）、`note`、`url`、`size`、`md5`；可选扩展字段 `app_name`、`icon_variant`（`default` / `lyrictag` / `beta`）、`app_version`
- 补丁加载协议：补丁 dex 内需提供类 `com.xjcheng.musictageditor.glass.hot.HotEntry`，包含 `version()` 与 `hook(String key, String fallback)` 静态方法；当前服务端补丁为 R4（`version=4`）