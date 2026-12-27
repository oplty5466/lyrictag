# 歌词标签 LyricTag 协议与数据格式

## 1. 开源协议

- 歌词标签 LyricTag 自有代码采用 **MIT License**（见根目录 `LICENSE`）。
- 简繁转换字表来自 OpenCC 词典，遵循 **Apache License 2.0**。
- 项目基于原作者 vincentlwc 的「音乐标签（MusicTag）」公开功能与界面重写，保留署名；与原作者无官方关联。
- 应用名称、品牌图标及第三方服务名称归各自权利人所有。

## 2. 网络协议

### 2.1 主服务（更新 / 公告 / 卡密 / 反馈）

- 地址：`http://hu.wwszxc.tax:42378`
- 传输协议：HTTP/1.1，明文；请求体与响应体为 JSON（`application/json` 或表单）
- 主要接口：

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| POST | `/api/card/verify` | 卡密首次验证并保存加密验证文件 |
| POST | `/api/card/check` | 启动及运行期间复核卡密状态 |
| GET | `/api/notice?app=lyrictag&v=<版本>` | 获取公告与购买链接配置 |
| GET | `/api/update?app=lyrictag&vc=<versionCode>` | 检查版本更新 |
| GET | `/api/hotfix?app=lyrictag&ver=<补丁版本>` | 检查热更新补丁 |
| POST | `/api/feedback` | 提交错误日志反馈 |
| GET | `/apk/lyrictag.apk` | 下载最新 APK |

> `app=lyrictag` 为服务端兼容标识，不应随意更改；应用显示名与项目名变更不影响该参数。

更新接口返回字段：`ok`、`hasUpdate`、`enabled`、`versionCode`、`versionName`、`title`、`changelog`、`apkUrl`、`size`、`md5`、`force`、`publishedAt`。

### 2.2 第三方音乐与内容服务

| 服务 | 协议 | 用途 |
| --- | --- | --- |
| 24bit.net | HTTPS | 登录 / 注册、网易云与 QQ 音乐搜索、试听、下载 |
| 网易云音乐公开接口 | HTTPS | 歌曲搜索、歌词、试听兜底、封面 |
| QQ 音乐公开接口 | HTTPS | 歌曲搜索、歌词、封面 |
| 酷狗音乐公开接口 | HTTPS | 歌曲搜索、歌词 |
| iTunes Search API | HTTPS | 歌曲信息与封面检索 |
| Hitokoto（一言） | HTTPS | 首页每日一言 |
| LRCLIB | HTTPS | 歌词检索 |
| 微信 | `wxp://` | 打赏码保存到微信扫一扫 |

所有第三方接口均为公开 HTTP API，受第三方服务条款、频率限制和可用性影响。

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

- SharedPreferences：主题、排序、过滤、隐藏歌曲、登录状态等
- JSON 文件：歌曲列表缓存、标签历史、公告配置等
- 错误日志：纯文本，可复制或提交反馈
- 卡密验证文件：应用存储目录 `.LyricTagData` 下的加密文件

### 3.3 版本与更新

- 版本号：`versionCode` 单调递增；`versionName` 形如 `6.2.15Beta`
- APK 校验：更新接口提供 `size` 与 `md5`，客户端下载后校验
- 热更新：服务端下发 DEX 补丁、版本号与 MD5；客户端校验通过后提示重启生效
- 热更新响应字段：`ok`、`hasUpdate`、`enabled`、`version`、`versionName`（热更标签，如 `r4`）、`note`、`url`、`size`、`md5`；可选扩展字段 `app_name`、`icon_variant`（`default` / `lyrictag` / `beta`）、`app_version`
- 补丁加载协议：补丁 dex 内需提供类 `com.xjcheng.musictageditor.glass.hot.HotEntry`，包含 `version()` 与 `hook(String key, String fallback)` 静态方法；当前服务端补丁为 R4（`version=4`）
