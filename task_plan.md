# 本地音乐播放器（Local Music）实施计划

## 目标
在 `D:\mystream\工作\local-music` 从零实现个人离线 Android 音乐播放器，面向 Redmi K50 / HyperOS 2.0.10.0（API 34）。运行期完全离线：最终 APK 不含 `INTERNET` / `ACCESS_NETWORK_STATE`，无遥测、广告、远程资源。核心亮点是可靠的听歌账本、网易云式年度总结、长图导出和本地备份恢复。

## 已批准方案（摘要）
- 单模块 Kotlin / Jetpack Compose Material3 / Coroutines+Flow / Room / SharedPreferences / Media3 (`MediaSessionService` + ExoPlayer) / 手写依赖容器 / Gradle Version Catalog。
- 数据流：`MediaStore → LibraryRepository → Room → ViewModel → Compose`；`Media3 播放状态 → PlaybackService 内 PlaybackTracker → Room 事实表 → StatsRepository → 统计/年度报告`。
- 权限：曲库核心仅需 `READ_MEDIA_AUDIO`（API 33+）/`READ_EXTERNAL_STORAGE`（≤32）、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK`、`WAKE_LOCK`；1.1.0 为外部 LRC 与桌面歌词新增用户主动开启的可选 `MANAGE_EXTERNAL_STORAGE` 与 `SYSTEM_ALERT_WINDOW`，未授予时不影响基础播放。`allowBackup=false`，禁止系统云备份；手动本地备份。
- 数据表：`tracks`、`playlists`/`playlist_tracks`、`playback_sessions`、`playback_time_entries`、`annual_reports`。
- 统计规则：单调时钟计有效播放；暂停/失焦 30 分钟内恢复同一会话；切歌/循环重播/清空/服务销毁/暂停超过 30 分钟结束会话；播放中每 30 秒落盘、暂停/停止立即写入；崩溃后以最后检查点截止且不重复；跨午夜按本地日期拆分；达标 = `activeMs ≥ min(30s, duration×50%)` 每会话一次；自然播完单独记录；按有效时长排序；删文件保留历史；写入事务且幂等。
- 年度报告：总时长、听歌天数/最长连续、热力日历、月度/24 小时分布、Top 歌曲/歌手/专辑、最长单次、最晚/最早、深夜占比、最常听一天、上下半年变化、同比（有数据时）。当前年「年度进行时」，跨年首次固定最终快照；曲风仅在标签存在时显示。
- 备份：SAF 选择本地文件，带 schema 版本与校验，整库替换前自动回滚副本，校验失败不改动数据。
- 曲库：`MediaStore.IS_MUSIC`，元数据缺失用文件名/未知兜底；嵌入封面+本地占位图；MP3/FLAC/AAC/M4A/OGG/WAV，不支持格式标记跳过不崩溃；缺失文件标记不可用不删除历史。
- 播放：队列、随机、循环、进度、歌单、收藏、搜索、休眠定时、封面、音频焦点、耳机拔出、通知/锁屏/蓝牙、持久化队列/进度但不自动开播；HyperOS 后台设置引导。
- 权限拒绝不崩溃；先统计内核后界面。
- 预计阶段：0 环境 1d，1 曲库 2–3d，2 播放+统计 3–4d，3 播放体验 3–4d，4 报告+备份 3–4d，5 加固发布 2–3d（总量约 3–4 周）。

## 当前阶段
1.0.0 MVP、1.1.0、1.2.0 与 1.3.0 已交付。1.2.0 完成真实中英混排拼音排序、深色模式对比度与设置页层级修复、首页分钟统计一致性、暂停自动隐藏的桌面歌词、桌面小部件，以及 FLAC 内嵌封面/同目录 LRC 流程；1.3.0 按用户参考将曲库改为紧凑文字列表，移除列表封面/分组首字母/首字回退图标，播放队列准备与排序/过滤/播放次数计算移出主线程，并增加播放页右滑看歌词。1.3.0 已通过构建、32 项单测、lint 与离线权限审计；模拟器已按用户要求删除，1.3.0 性能与手势尚待真机验收。歌单、均衡器、睡眠定时等原始规划高级项仍未全部实现。

## 分阶段状态
| 阶段 | 状态 | 完成标准 |
|---|---|---|
| 0 环境与基线 | completed | JDK 17/Gradle 8.9/Android SDK 就绪；项目骨架；成功构建 APK；记录开源参考 |
| 1 离线曲库骨架 | completed | Room + MediaStore + 最小权限 + 搜索列表 + 扫描/空状态；最终清单无网络权限 |
| 2 播放核心与统计内核 | completed（MVP 口径） | Media3 服务/控制器/通知/音频焦点/耳机拔出；有效播放计时与检查点落盘；纯逻辑单测通过。尚未实现暂停 30 分钟会话恢复、跨午夜拆分、幂等会话 ID |
| 3 完整播放体验 | partial | 已实现基础播放器、迷你播放器、搜索、随机/循环；1.2.0 完成主题跟随系统/配色、中英混排三种排序、内嵌封面、同目录 LRC/全屏歌词、桌面歌词、小部件、设置页整理；1.3.0 完成紧凑文字列表、后台队列/排序与右滑歌词；仍待独立队列界面、歌单/收藏、持久化队列、文件夹、睡眠定时、均衡器 |
| 4 统计、年度报告与备份 | partial | 已实现统计页、年度长图预览/保存/分享、JSON 备份导出与确认恢复；待实现年度快照、热力日历、24 小时分布、上下半年/同比等高级维度 |
| 5 加固与交付 | in_progress | 1.3.0 的 32 项单测、lint 0 错误、离线权限审计、APK v2 签名与 ZIP 校验交付完成；模拟器已删除，待用户 K50 真机验收 1.3.0 性能/手势及原有功能，再决定正式发布签名 |

## 后续待办
- 用户自行在 K50 真机上安装 `dist/tingji-1.3.0-debug.apk`，先验收 769 首真实曲库的快速滑动、刷新/排序/播放全部响应、首字残留和右滑看歌词，再验收真实 FLAC 内嵌封面、同目录 LRC 与可选权限、悬浮歌词/小部件、主题/三种排序，以及原有播放/统计/报告/备份。
- 根据真机结果修复问题，再决定是否继续实现上表阶段 3/4 的高级功能。
- 上架或长期使用前配置正式签名、版本升级策略；当前仅为 debug 签名。
- 候选优化（未实现）：按歌词内容搜索、收藏/歌单、独立队列与队列持久化、文件夹过滤、睡眠定时、均衡器/ReplayGain、桌面歌词字号/透明度/锁定、小部件主题与尺寸样式。

## 开源参考
详见 `findings.md`。原则：只借鉴架构、交互与已验证的平台用法，不逐字复制 GPL 代码；本项目代码原创实现。

## 错误记录
| 错误 | 尝试 | 解决方案 |
|---|---|---|
| 中文工作区触发 Gradle native watcher 路径错误 | 默认构建 | `gradle.properties` 设置 `android.overridePathCheck=true`、`org.gradle.vfs.watch=false`，并重定向 temp/native 目录 |
| 测试 worker 因非 ASCII 路径无法启动 | 直接运行 `testDebugUnitTest` | 使用 ASCII 目录联接 `D:\listenlocal-build` 执行 Gradle |
| Gradle 下载依赖长期停滞 | 官方仓库 | 配置阿里云镜像优先、官方仓库回退 |
| Lint 报 `UnsafeOptInUsageError` 与 `ProduceStateDoesNotAssignValue` | 使用 Kotlin `@OptIn` 与 `produceState` | 改用 `@androidx.annotation.OptIn(UnstableApi::class)`；报告位图改用 `remember + LaunchedEffect + mutableStateOf` |
| 1.1.0 Lint 报 `UnsafeOptInUsageError`（播放服务转发 Media3 控制器命令）与 `ProduceStateDoesNotAssignValue`（年度报告封面位图） | Kotlin `@OptIn` + `produceState` | 使用 `@androidx.annotation.OptIn(UnstableApi::class)`；位图改成 `remember + LaunchedEffect + mutableStateOf` |
| 1.1.0 修改后首次单测 1 项失败 | 新排序测试断言「少年」排在「晴天」之前 | 校正测试期望：`Collator` 按 `shào nián` / `qíng tiān` 排序，q 在 s 之前；产品逻辑不变，25 项测试全部通过 |
| 1.3.0 编译报 `Unresolved reference: formatMinutes` | `SongsScreen` 引入旧的分钟格式化函数名 | 统一改用现有 `formatRoundedDuration`，首页今日/年度取整一致 |
| 1.3.0 Lint 报 `ProduceStateDoesNotAssignValue` 与 `StateFlowValueCalledInComposition` | 后台统计/排序重新使用 `produceState`，根布局读取 `state.value` 作为初值 | 改为 `remember + mutableStateOf + LaunchedEffect`；根布局只收集派生的当前歌曲/播放中 Flow，使用 `null/false` 初值 |
