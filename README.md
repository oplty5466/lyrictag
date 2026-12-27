# 歌词标签 LyricTag

Android 本地音乐标签编辑器，支持 MP3 / FLAC / M4A 标签与封面编辑、歌词匹配、批量处理与音乐下载。

## 版本

- 当前版本：v6.2.15Beta（versionCode 26）
- 发布页面：https://github.com/oplty5466/lyrictag/releases/tag/v6.2.15Beta
- 安装包：`LyricTag-6.2.15Beta.apk`
- MD5：`2a47f1a1d61dc5b631b6468fce818a79`

## 目录结构

- `src/`：Java 源码
- `res_apk/`：AndroidManifest、资源文件与 apktool 配置
- `build.sh`：命令行构建脚本
- `.github/workflows/`：GitHub 发布流程

## 构建

需要 JDK 17、Android build-tools 35、android-35 平台包与 apktool。将工具放在工程上级 `tools/` 目录，或通过 `TOOLS` 指定路径：

```bash
TOOLS=/path/to/tools KS_PASS=你的签名密码 KEY_PASS=你的密钥密码 ./build.sh dist
```

签名密钥不随仓库提供，可通过 `KEYSTORE`、`KEY_ALIAS`、`KS_PASS`、`KEY_PASS` 配置。

## v6.2.15Beta 更新说明

- 整理源代码结构，清理反编译生成的冗余注释与未使用导入；
- 还原简洁经典界面，移除磨砂玻璃、玻璃材质与椒盐音乐风格布局；
- 保留音乐下载、24bit 登录、更新推送、歌曲删除与卡密校验等功能。
