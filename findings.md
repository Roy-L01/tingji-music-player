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

## 1.1.0 迭代（2026-12-29）
- 用户反馈：主题需变化或跟随系统；排序需按歌手首字母、歌名首字母或播放次数，列表中不要前置字母分组；设置与隐私页排版需整理，聆听统计不要单独占用设置页区块。
- 用户补充：曲库以 FLAC 为主，内含封面并配套同目录 LRC；点进歌曲需展示封面和歌词；希望有小部件、桌面歌词，参考成熟音乐软件。
- 主题：新增 `ThemeMode`（跟随系统/浅色/深色）与 5 套内置配色 + 壁纸取色；Android 12+ 使用动态取色，Android 8–11 的「跟随壁纸」回退到绿色品牌色。顶部栏、卡片、按钮、迷你播放器与导航均改用 `MaterialTheme.colorScheme`，不再依赖硬编码橙色。
- 排序：新增 `SongSorter` 与 `SongSort`（TITLE/ARTIST/PLAY_COUNT）；使用 `Collator`（Locale.CHINA，PRIMARY）实现拼音顺序，英文忽略大小写；次数从去重后的有效聆听会话计算，删除音频后保留历史播放次数；UI 不展示分组首字母。
- 设置页：重构为「外观主题 / 播放与歌词体验 / 曲库与排序 / 每日目标 / 数据与隐私 / 关于」卡片；统计入口只保留在曲库页，不再在设置页占卡片。
- 封面：`ArtworkRepository` 用 `MediaMetadataRetriever` 提取内嵌封面，支持内存 LRU 与磁盘缓存；缺失或失败时回退首字渐变；不申请存储读写权限。播放页用封面取色生成渐变氛围背景。
- 歌词：`LyricsRepository` 仅查找同目录同名 `.lrc`（忽略扩展名大小写）；Android 11+ 需可选「所有文件访问」权限，页面提供解释与跳转；`LrcParser` 支持多时间标签、offset、元数据行、保留同一时间戳译文行，并二分定位当前行；无 LRC 时 displayOnly。
- 桌面歌词：`FloatingLyricsOverlay` 使用 `TYPE_APPLICATION_OVERLAY`，不抢焦点、可拖动、限位到屏幕；由播放服务根据歌词行/暂停状态更新；需用户主动授予悬浮窗权限，关闭或服务销毁时移除。桌面歌词是单行悬浮文字，尚不是逐句滚动窗。
- 桌面小部件：`WidgetStateStore` 以 SharedPreferences 保存最近曲目封面/标题/控制状态；`MusicWidgetProvider` 渲染 4×2 封面与上一首/播放暂停/下一首按钮，通过 `MediaSession` 令牌给正在运行的服务发送命令；系统 `RemoteViews` 限制需要纯色背景与 `TextView` 动态内容，复杂 Compose 无法直接用于小部件。
- 成熟软件/开源参考：本轮交互参考 Auxio、Retro Music Player、Gramophone 及主流本地播放器常见的「主题/排序/内嵌封面/同步歌词/桌面歌词/小部件」做法；实现仍使用官方 Jetpack Compose、Media3、MediaMetadataRetriever、AppWidget 与 WindowManager API，未复制 GPL 源码或引入网络歌词源。
- 验证结论：25 项单测全部通过（BackupCodec 4、Formatters 4、LrcParser 6、SongSorter 5、StatsCalculator 6）；lint 0 错误、1 条 kapt→KSP 建议；`assembleDebug` 成功。APK 为 `1.1.0-debug`（versionCode 2）、20,147,681 字节、SHA-256 `CC1F65C5710F2DD73BC41FA548B81FADDE1BB78CE461A846880241D10507D8A7`，仍无网络权限。
- 仍未真机验证：无 Android 设备/模拟器，封面大图内存、HyperOS 悬浮窗与后台保活、FLAC 真实文件 LRC 定位、桌面小部件 onUpdate 刷新、主题取色观感及原有通知/SAF 流程需在 K50 实测。

## 1.2.0 迭代（2026-12-29）
- 用户补充与最终要求：主题可变化或跟随系统；歌曲按歌名首字母、歌手首字母或播放次数排序；设置与隐私页重排且聆听统计不独立占块；以 FLAC、内嵌封面、同名 LRC 为主要场景，点进歌曲可看封面和歌词，排序列表不显示前置首字母，并加入桌面歌词与桌面小部件；参考成熟音乐软件。
- Android 的中文 `Collator` 会把汉字和拉丁字母分组，不能直接混合排序；最终用 `pinyin4j` 把汉字转成去声拼音，和 case-fold 后的英文生成统一 key，再做 A–Z 比较。同音用中文 Collator/原文/ID 回退，保证稳定。多音字默认取首个标准读音，是已知限制。
- 深色模式设置页标题/正文曾误用主题 `primary`，在近黑背景上对比度低；改为 `onSurface`/`onSurfaceVariant`，并检查卡片分隔线和强调色。
- 桌面歌词暂停后仍停留是状态同步缺陷：悬浮层只随歌词/曲目更新；增加 based on `isPlaying` 的显示/移除，暂停时隐藏、恢复时重现、关闭开关时移除，并保留拖动位置。
- 统计摘要曾出现今日 2 分钟、今年 1 分钟：今年使用 `formatDuration` 向下取整而今日使用 `minutesLabel` 四舍五入。统一摘要卡片为 `formatRoundedDuration`，<60 秒为「不到 1 分钟」，避免口径不一致。
- 验收方式：通过 API 34 模拟器用 6 首合成 FLAC（真实内嵌 JPEG/PNG 封面与同名 LRC）验证 UI/交互、媒体会话、桌面悬浮层与 AppWidget；最终用户因模拟器速度删除整套虚拟机与系统镜像，后续仅交付 APK 给真机测试。
- 最终交付：1.2.0 debug（versionCode 3），29 项单测全部通过，lint 0 错误，APK 20,665,744 字节，SHA-256 `5D8D9066ECE5D793F8E6F7D3CFBA6D74DD3A376371B046B5119AF48A96174927`，v2 签名，无网络/网络状态权限。

## 1.3.0 迭代（2026-12-29）
- 用户以成熟本地播放器截图作参考，要求紧凑列表、按钮/滑动响应更快、快速滑动后不能看到首字母占位；并要求播放页可以右滑看歌词。
- 旧列表的三个首字来源已逐一移除：列表封面槽位不参与合成，不再插入字母分组标题，回退封面不再是带首字的渐变卡片。新行仅用文字 + 小图标，不加载列表图片，降低快速滑动时的布局与绘制负担。
- 性能架构：播放全部的后台队列准备可取消；排序/搜索/播放次数计算在 `Dispatchers.Default`；拼音/字母 key 线程安全缓存（上限 8192）；播放状态只在根布局收集派生字段。单元测试无法测 UI 帧率或真实 769 首 FLAC 曲库延迟，真机性能未量化。
- 手势：播放页用 `detectHorizontalDragGestures`，右滑累计 ≥64dp 打开歌词，歌词页左滑累计 ≤-64dp 返回；按钮路径保留，阈值可在真机按手感再调。
- 验证：32 项单测全部通过，lint 0 错误（保留 1 条 kapt→KSP 建议），assembleDebug 成功；APK `1.3.0-debug`（versionCode 4）20,699,731 字节，SHA-256 `24B12B52FD4685B3233AB4A0DAF07E22321F87D89E074455D669B7EC2D9D7F55`，v2 签名，无网络/网络状态权限，ZIP 232 项。
- 真机待验：约 769 首曲库的快速滑动与按钮/排序延迟、首字残留是否消失、右滑手势灵敏度；模拟器已删除，本轮不再做设备端验收。
