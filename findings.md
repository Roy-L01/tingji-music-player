# 调研与发现

## 运行环境（2026-12-28）
- 工作区 `D:\mystream\工作` 初始为空；项目目录 `local-music`。
- 本机已找到 JDK 17：`C:\Program Files\Java\jdk-17\bin\java.exe`（17.0.14 LTS），但 `JAVA_HOME` 默认指向 JDK 8；构建时显式覆盖 `JAVA_HOME`。
- `gradle`、`adb`、`sdkmanager` 不在 PATH；`ANDROID_HOME`/`ANDROID_SDK_ROOT` 未设置；`%USERPROFILE%\.android\avd` 为空；无预装 Android SDK / Android Studio。
- Node.js 在 `D:\JAVA\nodejs\node.exe`，Python 在 `D:\python\python.exe`；Windows curl/git Schannel 此前出现过 `SEC_E_NO_CREDENTIALS`，优先用 Node 或 Python 下载。
- 本轮已下载 Gradle 8.9 与 Android SDK（platform-tools、platforms/android-35、build-tools 34.0.0/35.0.0）；项目依赖经阿里云镜像下载。
- 工作机没有连接 Android 设备，也无可用 Android 模拟器。

## 开源项目参考

### Auxio — OxygenCobalt/Auxio
来源：https://github.com/OxygenCobalt/Auxio （README 经 raw.githubusercontent.com 获取，默认分支 dev，版本 v4.1.5，GPLv3，API 24+）
- 定位：轻量、离线、只做本地播放；基于 Media3 ExoPlayer；UI 遵循 Material Design；强调快速可靠。
- 可借鉴点：私有离线产品定位；权限最小集（`READ_MEDIA_AUDIO`、`READ_EXTERNAL_STORAGE`、`FOREGROUND_SERVICE`、`WAKE_LOCK`、通知）；播放状态持久化；嵌入封面；搜索；SD 卡/文件夹感知；高级艺术家统一。
- 构建注意：dev 版依赖定制 Media3 + taglib，需要 CMake/Ninja 和 submodules，Windows 不能直接构建；**不直接复用它**，仅作架构/需求参照。

### Retro Music Player — RetroMusicPlayer/RetroMusicPlayer
来源：https://github.com/RetroMusicPlayer/RetroMusicPlayer （README，默认分支 master，GPLv3）
- 定位：本地 Material Design 音乐播放器，基于 MediaStore；功能有休眠定时、文件夹浏览、小组件、主题、均衡、专辑艺术家、黑名单。
- 可借鉴点：本地 MediaStore 曲库；休眠定时/文件夹/专辑艺术家/黑名单等后续需求；播放/主题分离思路。不直接复制 GPL 代码。

### Gramophone — FoedusProgramme/Gramophone
来源：https://github.com/FoedusProgramme/Gramophone
- 定位：Media3 + Material Design，遵循 Android 标准，轻量稳定，Material 3 动态取色，GPLv3。
- 可借鉴点：面向本地曲库的现代 Material 视觉与简洁导航。

### 本轮开源借鉴落地
- 只参考上述项目的产品与平台实践，不引入其 GPL 源码或定制原生依赖；最终选择官方 Jetpack Compose、Media3、Room、DataStore 实现。
- Auxio：沿用私有离线、最小权限、MediaStore 曲库、Media3 播放与异常元数据兜底的思路。
- Gramophone：参考现代 Material 视觉与简洁导航。
- Retro Music Player：记录其本地曲库、统计/报告与后续高级体验方向；本轮未复制的功能列入 `task_plan.md` 待办。

## 设计决策记录
- 只参考开源项目，不把开源代码复制进项目，避免 GPL 污染与重依赖；核心使用官方 Jetpack/Media3 API。
- 采用单个 `:app` 模块降低 Gradle/Windows 构建复杂度；包内按 `data`/`domain`/`playback`/`ui`/`viewmodel` 分层。
- 本轮以「可安装的播放器 + 真实聆听账本 + 年度报告 + 本地备份」为第一条可验收主线，未完成的高级项明确保留为后续阶段，而非宣称全部实现。
- 离线审计要求运行期完全离线：最终 APK 通过 manifest 移除 `INTERNET`，并用 `tools:node="remove"` 移除 Media3 传递合并的 `ACCESS_NETWORK_STATE`；媒体通知与前台播放所需权限保留。
- 统计采用较原计划简化的 MVP 口径：按开始时刻归属自然日/年；有效播放 = 累计满 30 秒或自然播完；不保存跨会话持久状态。后续可升级为跨午夜拆分、会话幂等与年度快照，历史数据模型需迁移。
- Media3 的 `UnstableApi` 是 AndroidX 实验性注解，Kotlin 编译器会忽略 Kotlin `@OptIn` 且 lint 会报错；正确写法为 `@androidx.annotation.OptIn(UnstableApi::class)`。
- Windows 中文路径影响 Gradle native watcher 与 test worker；保留原路径，构建时重定向临时目录，测试时用纯 ASCII 目录联接 `D:\listenlocal-build`，不移动用户交付物。
