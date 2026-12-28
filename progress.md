# 进度日志

## 2026-12-28
- 计划经用户批准；用户补充：可以参考 GitHub 开源项目。
- 建立持久化规划文件（本文件、`task_plan.md`、`findings.md`）。
- 目标：从零实现离线本地音乐播放器 + 年度听歌总结，面向 Redmi K50 / HyperOS 2.0.10.0。
- 环境探测：JDK17 可用但默认 JAVA_HOME=JDK8；无 Android SDK/Gradle/adb；无连接手机痕迹/AVD。网络部分域名待验证。
- 调研 Auxio、Retro Music Player、Gramophone 等 GitHub 开源参考：借鉴其「本地离线、最小权限、MediaStore 曲库、Media3 播放、Material 设计」的产品与平台实践；不复制 GPL 源码。
- 下载并配置 JDK 17 构建环境、Gradle 8.9、Android SDK platforms/android-35 与 build-tools 34.0.0/35.0.0；应用依赖经阿里云镜像下载。
- 建立单模块 Kotlin/Compose 工程，配置 DataStore 每日目标、Room 数据库（`SongRecord`、`ListenEvent`）、Media3 `MediaSessionService` 与 ExoPlayer、FileProvider、竖屏主题。
- 实现本地曲库：`MediaStore` 扫描、跳过不足 15 秒的片段、元数据兜底、按名称/艺术家/专辑搜索、手动刷新、权限拒绝提示与空状态。
- 实现播放：后台媒体会话、音频焦点、耳机拔出暂停、通知/锁屏媒体控制、迷你播放器、沉浸播放页、进度拖动、随机、列表循环、单曲循环。
- 实现聆听账本：仅 `isPlaying == true` 时用单调时钟累计，约每 2.5 秒落盘；自然播完或累计满 30 秒计为有效播放；手动切歌不计完成；服务销毁刷入尾段；按开始时刻所在本地自然年/日归属。
- 实现统计与年度报告：今日进度和每日目标、年度总时长/有效播放/邂逅曲目/活跃天数/最长连续/月度分布/Top 5 单曲与歌手；可切换年份；Canvas 1080px 年度长图、应用内预览、SAF 保存 PNG 与系统分享。
- 实现数据主权：SAF JSON 备份导出/导入、schema/字段/范围校验、导入前预览确认、Room 事务整批替换、清空统计二次确认；应用清单移除 `INTERNET` 与 Media3 引入的 `ACCESS_NETWORK_STATE`。
- 构建排障：Windows 中文路径触发 Gradle native watcher 错误，设置 `android.overridePathCheck=true`、关闭 VFS watch 并显式指定临时/native 目录；同时设置 `ANDROID_USER_HOME`/`ANDROID_PREFS_ROOT` 冲突，最终只保留前者；依赖下载慢时切换阿里云镜像优先。
- 测试排障：通过纯 ASCII 目录联接 `D:\listenlocal-build` 绕过中文路径导致的 Gradle test worker 启动失败；修正两处不符合实际口径的测试期望，保留实现逻辑。
- 最终验证（在交付代码上重新执行 `lintDebug testDebugUnitTest assembleDebug`）：`BUILD SUCCESSFUL`。14 个单元测试全部通过（BackupCodec 4、Formatters 4、StatsCalculator 6）；`lintDebug` 0 错误、5 条非阻塞警告。
- 静态审计：`aapt2` 确认包名 `com.listenlocal.app.debug`、版本 `1.0.0-debug`、versionCode 1、minSdk 26、target/compileSdk 35、四个 ABI，最终权限无 `INTERNET`/`ACCESS_NETWORK_STATE`；APK v2 签名校验通过（Android Debug 证书）；ZIP 共 218 项。
- 交付 APK：`dist/tingji-1.0.0-debug.apk`，20,200,467 字节，SHA-256 `FF118C8E40E7B223C728B787F9AF2A6C33AD77E17C25664857C9DDDFBA40534B`。同步更新 README 功能、限制、构建与验证说明。
- 未完成/待验收：工作机无连接 Android 设备（`adb devices` 为空）也无可用模拟器，尚未做 K50 真机安装、实际音频播放、锁屏/通知、HyperOS 后台保活、报告图片目视与 SAF 分享验收；当前为第一阶段 MVP，高级功能见 `task_plan.md` 的待办项。

## 2026-12-29 — 1.1.0 体验迭代
- 用户反馈四类改进：主题动态取色/跟随系统；按歌手首字母、歌名首字母、播放次数排序；设置与隐私页重排、移除独立「聆听统计」块；补充 FLAC 内嵌封面、歌词展示、小部件和桌面歌词参考成熟音乐软件。
- 完成主题系统：`ThemeMode`（SYSTEM/LIGHT/DARK）、`ThemePalette`（SYSTEM/AMBER/MINT/OCEAN/SAKURA/VIOLET），Android 12+ 动态取色、启动页与 Compose 界面同步，持久化并即时生效。
- 完成排序系统：`SongSorter` 使用 `Collator(Locale.CHINA, PRIMARY)` 支持歌名/歌手拼音首字母与有效播放次数排序，列表不显示首字母分组。
- 重构设置页为卡片分区，统计入口移出设置；新增 `PlaybackService.kt` 注入 `@androidx.annotation.OptIn(UnstableApi::class)`，`ListenApp.kt` 改为等待偏好加载后再构造播放状态。
- 完成内嵌封面：`ArtworkRepository` + `CoverImage`，支持 FLAC/MP3 等内嵌图片提取、磁盘缓存、首字回退；完整播放页改为封面、标题、作者、进度、歌词入口与播放控制。
- 完成外部 LRC 歌词：`LyricsRepository`、`LrcParser`、播放页歌词视图与同步滚动；Android 11+ 通过可选所有文件访问读取同目录 `.lrc`，附权限说明与跳转。
- 完成桌面歌词：`FloatingLyricsOverlay` + 设置开关 + 权限引导 + 播放服务更新当前歌词；支持拖动和跨应用显示。
- 完成桌面小部件：`MusicWidgetProvider`、`WidgetStateStore`、布局与资源、Widget 元数据、设置页「添加到桌面」；支持封面、曲目信息、上一首/播放暂停/下一首。
- 构建修复与验证：修正 `PlaybackService` 的 `@OptIn` 注解与 `YearReportScreen` 的 `produceState` lint；新增 LrcParser 6 项、SongSorter 5 项单测；最终 25 项测试全部通过、lint 0 错误、`assembleDebug` 成功。
- 交付 1.1.0 debug APK 至 `dist/tingji-1.1.0-debug.apk`，20,147,681 字节；aapt2 审计版本/权限通过，最终清单仍无网络权限，v2 签名校验通过。README、task_plan、findings 同步更新。
- 仍需真机验收：无连接设备或可用模拟器，本轮所有新功能只完成构建与单测/静态验证；FLAC 真实曲库、LRC 权限、HyperOS 悬浮窗/后台、小部件交互与动态取色需在 K50 上实测。

## 2026-12-29 — 1.2.0 迭代与验收
- 用户反馈：需要完善主题变化/跟随系统、按歌名首字母/歌手首字母/播放次数排序；设置页排版需改善且聆听统计不单独占区块。随后补充：主要听 FLAC，含内嵌封面和同名 LRC；排序列表不要前置字母分组；点进歌曲应展示封面与歌词，希望有桌面小部件与桌面歌词，参考成熟音乐软件。
- 主题：保留「跟随系统/浅色/深色」与「跟随壁纸/琥珀/薄荷/深海/樱粉/星紫」，修复深色模式卡片/设置页正文的对比度问题（正文与标题分别使用 onSurface/onSurfaceVariant，不再误用 primary）。
- 排序：`Collator` 在中文环境会把汉字和拉丁字母分组；改用 `pinyin4j` 将汉字转成去声拼音，与英文统一生成 key 后排序，实现中英混排的真实 A–Z，并保留同拼音、原始文本、歌曲 ID 的稳定排序。按歌手排序先比歌手、再比歌名；按播放次数降序、次数相同按歌名。
- 设置页重排：外观与主题、播放与歌词体验（桌面歌词、小部件）、本地曲库与排序（刷新、三种排序）、每日聆听目标、数据与备份、隐私与统计口径/关于；统计只从曲库页顶部入口进入。
- 播放页/歌词：FLAC 内嵌封面与缓存、沉浸式封面背景、全屏 LRC 同步歌词与同目录 `.lrc` 读取均保留并验收。
- 桌面歌词：修复暂停后悬浮层仍显示的问题，暂停/停止时移除，恢复播放时重现；仍支持拖动、跨应用显示与开关持久化。
- 桌面小部件：添加后可在桌面显示封面、歌名、歌手，并可用上一首/播放暂停/下一首控制正在运行的 MediaSession。
- 统计显示修复：首页卡片统一用 `formatRoundedDuration` 按同一规则四舍五入到分钟；修复今日/今年取整不一致（111 秒曾显示今日 2 分钟、今年 1 分钟）。
- 最终验证：`lintDebug testDebugUnitTest assembleDebug` 成功；29 项单测通过（BackupCodec 4、Formatters 5、LrcParser 6、SongSorter 8、StatsCalculator 6），lint 0 错误、仅余 1 条 kapt→KSP 警告。已打包 `dist/tingji-1.2.0-debug.apk`（versionCode 3、20,665,744 字节、SHA-256 `5D8D9066ECE5D793F8E6F7D3CFBA6D74DD3A376371B046B5119AF48A96174927`），v2 签名通过，最终权限无 `INTERNET`/`ACCESS_NETWORK_STATE`。
- 模拟器上以 6 首带内嵌封面与同名 LRC 的合成 FLAC 验收：两种字母排序与播放次数排序正确；浅色/深色/跟随系统切换正常；深色设置正文可读；全屏歌词和首页分钟统计正常；桌面歌词在播放时跨应用显示、可拖动，暂停自动隐藏；小部件可添加并能控制播放、暂停、切歌。
- 用户指出模拟器流程太慢，明确要求「删掉虚拟机，以后我来真机测试」。已删除工作区内 AndroidEmulator/AVD、模拟器与系统镜像、临时副本及 AEHD 驱动，确认没有 emulator/qemu/crashpad 进程；保留 JDK/Gradle/SDK 构建工具，不再继续耗时设备测试。
- 待用户真机验收：K50/HyperOS 下真实 FLAC 曲库封面与 LRC 定位、悬浮窗/小部件授权与后台保活、通知栏/锁屏、SAF 与备份恢复。后续可选优化：按歌词内容搜索、收藏/歌单与队列界面、持久化队列、睡眠定时、均衡器/ReplayGain、小部件尺寸/样式自定义、桌面歌词字号/透明度/锁定等。

## 2026-12-29 — 1.3.0 紧凑列表、性能与手势迭代
- 用户反馈（附图参考成熟本地播放器）：按钮响应迟钝；快速滑动后仍看到字母/首字占位；列表应改为紧凑、文字优先的成熟音乐软件样式。此前还要求播放页右滑查看歌词。
- 曲库页重构：`SongsScreen.kt` 改为紧凑头部（听迹、统计摘要、搜索、全部播放 (N)、排序下拉、刷新）与紧凑文字行；移除列表封面缩略图、首字母分组标题和首字图案；行内保留歌名、歌手·专辑、时长/有效次数与快捷播放按钮。
- 性能：`PlayerViewModel.playSongs` 取消上一轮队列任务，并在 `Dispatchers.Default` 预构建 `MediaItem`；排序、搜索过滤与播放次数统计移至后台；`SongSorter` 对拼音/字母排序键使用线程安全小容量缓存；根界面只收集派生出的当前歌曲/播放状态，减少全局重组。
- 手势与封面：`PlayerScreen.kt` 支持在播放页右滑 ≥64dp 打开歌词、歌词页左滑返回；保留「歌词」按钮。无封面时 `Components.kt` 改为渐变底 + 音符图形，不再显示首字。
- 统计：`StatsCalculator.listeningTotals` 统一汇总今日/年度毫秒，避免首页取整口径不一致；首页摘要改为后台计算。
- 验证：最终 `testDebugUnitTest lintDebug assembleDebug` 成功；32 项单测全部通过（BackupCodec 4、Formatters 5、LrcParser 6、SongSorter 10、StatsCalculator 7），lint 0 错误、1 条 kapt→KSP 警告。期间修复 compile 的 `formatMinutes` 导入错误，以及 Compose lint 的 `ProduceStateDoesNotAssignValue`、`StateFlowValueCalledInComposition`。最终 APK 为 `1.3.0-debug`（versionCode 4），20,699,731 字节，SHA-256 `24B12B52FD4685B3233AB4A0DAF07E22321F87D89E074455D669B7EC2D9D7F55`，v2 签名通过，232 项 ZIP，仍无网络/网络状态权限。
- 交付：`dist/tingji-1.3.0-debug.apk`。模拟器已按用户要求删除且不再重建；本轮没有真机，新性能表现、大曲库流畅度、首字残留和滑动手势需用户 K50 真机验证。
