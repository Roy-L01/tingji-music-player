# 听迹 · 本地音乐与年度聆听统计
这是一个作者个人自用的 Android 本地音乐播放器小软件，多少带点“重复造轮子”的意思——市面上已有不少成熟播放器，但自己写一个更方便按个人习惯随手加功能、改统计口径。它读取手机里的音频文件，不联网、不建账号、不上传播放记录；把每一次真实播放累计成聆听账本，并生成可保存、可分享的年度聆听长图。

一个面向个人离线使用的 Android 本地音乐播放器。它读取手机里的音频文件，不联网、不建账号、不上传播放记录；把每一次真实播放累计成聆听账本，并生成可保存、可分享的年度聆听长图。

项目针对 **Android 14 / API 34** 设计，最低支持 Android 8.0（API 26），使用 Kotlin、Jetpack Compose Material 3、Media3（ExoPlayer + MediaSessionService）、Room 和 SharedPreferences。

> 版本：`1.3.0`（debug 构建，版本号 4，应用 ID `com.listenlocal.app.debug`）。这是可侧载的开发签名 APK，不是上架应用商店的正式签名包。

本版重点：曲库改为更接近成熟本地播放器的**紧凑文字列表**（不再显示封面缩略图、首字母分组标题或首字图标）；播放队列准备、排序/搜索过滤与播放次数计算移出主线程，并缓存拼音排序键；播放页与歌词页支持左右滑动切换。主题与拼音排序、内嵌封面、同目录 LRC、桌面歌词和小部件继续保留。

## 已实现功能

### 本地音乐
- 曲库扫描只申请音频权限：Android 13+ 使用 `READ_MEDIA_AUDIO`，Android 12 及以下使用 `READ_EXTERNAL_STORAGE`。歌词与桌面歌词的额外权限均为可选，不授予时基础播放与曲库仍可用。
- 通过 `MediaStore` 扫描设备上的本地音乐，保存到 Room；支持手动刷新曲库。
- 按歌曲名、艺术家、专辑实时搜索；无歌曲、无权限、无搜索结果均有对应空状态。
- 支持按歌名首字母、歌手首字母或播放次数排序；中文经 `pinyin4j` 转写为不带声调的拼音后与英文统一比较，实现中英混排的真实 A–Z 顺序（如 Adele → 陈奕迅 → Taylor Swift → 五月天 → 周杰伦），同音时用中文 Collator、原始文本与 MediaStore ID 稳定排序；播放次数从有效聆听历史计算，相同次数按歌名排序。
- 曲库页采用文字优先的紧凑单行布局：每行只保留歌名、歌手·专辑、时长/有效播放次数与右侧播放按钮；排序结果直接展示歌曲，不插入字母分组标题、封面缩略图或首字占位图案。播放全部、歌名/歌手/次数排序、刷新和点击整行播放均在紧凑头部区域完成；播放次数列表会显示 `N 次播放`，其余排序仅在听过时显示次数。
- 列表刷新和切歌保持轻量：歌名/歌手的拼音排序键带线程安全的小容量缓存；排序、搜索过滤和播放次数统计放到 `Dispatchers.Default` 执行；点击「播放全部」时先取消上一轮队列准备，再在后台映射 `MediaItem`，随后交回主线程控制播放器。
- 点击任意歌曲从该位置连续播放；支持播放全部、上一首/下一首、拖动进度、随机播放、列表循环、单曲循环。
- 播放由 Media3 `MediaSessionService` 承载，支持音频焦点、耳机拔出暂停、锁屏/通知栏媒体控制（由 Media3 提供），应用退到后台仍由前台服务播放。
- 底部迷你播放条与沉浸式播放页；自动读取 FLAC、MP3、M4A 等本地音频内嵌的专辑封面，带内存与磁盘缓存，并以当前封面生成页面氛围背景；无封面时回退到渐变底 + 音符图形，不再用首字充当封面。

### 歌词、主题与桌面体验
- 播放页点击「歌词」，或直接在封面/歌词区域向右滑动，进入歌词视图；在歌词视图向左滑动或返回可回到播放页。顶部展示封面、歌名、歌手与专辑，下面按 LRC 时间戳逐行高亮并自动滚动到当前句，保留同一时间戳的双语/翻译行；无时间戳歌词以纯文本滚动显示。
- 查找与音频同目录、同主文件名的 `.lrc` 歌词（不区分扩展名大小写，兼容 UTF-8 BOM、`[offset:]`、一行多时间标签）。Android 11+ 读取非媒体文件需要用户主动开启「所有文件访问权限」，应用内提供说明与跳转按钮，仅用于读取歌词。
- 外观支持「跟随系统 / 浅色 / 深色」三种模式；配色支持「跟随壁纸取色 / 琥珀 / 薄荷 / 深海 / 樱粉 / 星紫」。Android 12 以下选择「跟随」时回退到内置主题色。主题、配色、排序与桌面歌词开关均会持久化。
- 桌面歌词：在设置中开启并授予「显示在其他应用上层」后，播放时会在其他应用上方显示一行当前歌词；可按住上下左右拖动，切歌时同步更新；暂停时自动隐藏，恢复播放时重现，关闭开关或销毁播放服务时移除。
- 桌面小部件：在设置中点击「添加到桌面」，或长按桌面空白处 → 小部件 → 听迹。支持 4×2 及可调整尺寸，显示专辑封面、歌名、歌手，上一首 / 播放或暂停 / 下一首按钮通过 MediaSession 控制当前播放。HyperOS 可能需要在系统授权弹窗中确认。

### 聆听统计
- 只在 ExoPlayer 报告 `isPlaying == true` 时累计有效收听时长；暂停与缓冲不计时。
- 计时使用单调时钟 `SystemClock.elapsedRealtime()`，避免系统时间被修改导致时长异常；播放期间约每 2.5 秒写入 Room。
- 单次有效播放口径：累计聆听满 30 秒，或自然播放到结尾；手动切歌不计为完成。
- 统计页展示今日已听与自定义每日目标、年度累计时长、有效播放次数、邂逅曲目数、活跃天数、最长连续天数、12 个月聆听分布、年度 Top 5 单曲与 Top 5 歌手。
- 可切换年份，默认展示当前年；切换年份后统计和年度长图同步变化。

### 年度聆听长图
- 完全在本机用 Android Canvas 绘制长图：年度累计时长、有效播放、邂逅曲目、活跃天数、月度聆听节奏、年度单曲与年度歌手。
- 生成前可在应用内预览；支持通过系统文件选择器保存 PNG，或通过系统分享面板发送给朋友。
- 不申请存储权限，不访问网络；导出通过 `FileProvider` 临时授权完成。

### 每日目标与设置
- 每日目标以 5 分钟为一档，可在 5–600 分钟之间调整，默认 30 分钟；只影响今日进度提示，不影响统计事实。
- 设置页按卡片分区：外观主题、播放与歌词体验、曲库与排序、每日目标、数据与隐私、关于；聆听统计不再单独占用设置页的一个区块，曲库页顶部保留直达统计页的入口。

### 备份与恢复
- 使用系统文件选择器（SAF）导出/导入 UTF-8 JSON 备份；不申请存储权限。
- 备份包含 schema 版本、导出时间、每日目标、全部聆听事件；**不包含音乐文件本身**。
- 导入时先校验格式、版本、字段范围与数量，并展示记录数及时间范围，用户再次确认后才替换本机聆听记录与每日目标。
- 恢复在 Room 事务内整批替换，避免中途失败留下半份数据。
- 导出与恢复均在设置页完成；清空统计需二次确认。

## 隐私与权限

| 权限 | 用途 |
|---|---|
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`（≤32） | 只读扫描本地音频 |
| `POST_NOTIFICATIONS` | Android 13+ 显示媒体播放通知（拒绝也不影响应用内播放控制） |
| `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK` | 后台播放的媒体前台服务 |
| `WAKE_LOCK` | 播放期间保持必要的 CPU 唤醒，避免后台断音 |
| `MANAGE_EXTERNAL_STORAGE`（可选） | 仅在用户主动开启后读取与音频同目录的 `.lrc` 歌词；Android 11+ 的存储隔离要求。不开启时曲库扫描与播放不受影响 |
| `SYSTEM_ALERT_WINDOW`（可选） | 仅在用户开启桌面歌词并授权后显示可拖动的悬浮歌词；不开启时不会显示悬浮窗 |

应用**没有** `INTERNET` 与 `ACCESS_NETWORK_STATE` 权限（对 Media3 合并进来的网络状态权限做了显式移除），也不使用统计 SDK、崩溃上报或广告组件。`android:allowBackup="false"` 禁用系统云备份，只有用户主动导出的本地 JSON 会离开应用私有目录。卸载应用会清除本机曲库索引与聆听记录，请先导出备份。

应用不会修改或上传歌词与音频文件；封面与歌词都在本机读取。若 Android 14 未向第三方应用开放某个目录的绝对路径，对应 LRC 可能无法定位，此时应用会提示未找到歌词而不会崩溃。

JSON 备份是明文文件，包含歌名、艺术家、专辑名与收听历史；请自行妥善保管，不要上传到不受信任的位置。

## 统计口径与当前版本限制

- 事件归属按**开始播放时刻所在的本地自然日/自然年**计算；当前版本**不会把跨午夜的一次播放拆分到两天**。
- 同一次播放中暂停后继续，只要仍在同一曲目，会继续累计到同一条事件。
- 手动切歌结束当前事件但不计完成；自然播完或自动过渡到下一首（且上一首已接近结尾）才计完成。
- 服务正常销毁时会同步刷入最后一段时长；如果进程被系统直接杀死，最多可能丢失最近约 2.5 秒的检查点后时长。
- 本版已包含主题/排序、紧凑曲库列表、右滑歌词、内嵌封面、同目录 LRC、桌面歌词与桌面小部件；原始规划中的**高级功能仍未全部实现**：歌单、收藏、独立播放队列界面、文件夹浏览、睡眠定时、音频均衡器、曲库持久化队列恢复、跨午夜按日拆分、会话级防重复幂等 ID、年度快照表与季度/上下半年同比等高级报告维度。年度统计是实时从聆听事实表计算，因此始终与账本一致。
- 歌词当前仅解析音频同目录的外部 `.lrc`，尚未读取音频文件内嵌的 USLT/LYRICS 标签，也不含自动翻译、偏移微调或长按复制；没有 LRC 时不会联网搜索。
- 拼音排序使用每个汉字的首个标准读音；歌名或歌手中的多音字、生僻字可能需要人工校正标签后才能得到符合语境的次序。
- 桌面歌词为单行悬浮文字，不是逐句滚动歌词窗；需保持播放服务存活并授予悬浮窗权限。部分 HyperOS 版本会限制后台悬浮窗，需在系统设置中允许显示在其他应用上层并允许后台运行。
- 桌面小部件展示最近一次播放状态；应用进程被系统彻底回收后，小部件可继续显示最近封面与信息，但播放控制依赖仍在运行的 MediaSession，冷启动恢复上次播放队列尚未实现。

## 环境与构建

- JDK 17（本机：`C:\Program Files\Java\jdk-17`）
- Gradle 8.9（本机：`.android-toolchain/gradle/gradle-8.9`）
- Android SDK：`platforms;android-35`、`build-tools;34.0.0` 与 `35.0.0`，`ANDROID_HOME` 指向本机 SDK
- Android Gradle Plugin 8.7.3、Kotlin 2.0.21、Compose BOM 2024.12.01、Media3 1.5.1、Room 2.7.1

工作区路径含中文。项目已在 `gradle.properties` 中设置 `android.overridePathCheck=true` 和 `org.gradle.vfs.watch=false`（规避 Windows 下 Gradle native file watcher 的线程打开错误），并只设置单一 `ANDROID_USER_HOME`，不要再同时设置 `ANDROID_PREFS_ROOT`，否则 AGP 会因路径冲突报 `AndroidLocationsException`。

PowerShell 构建示例：

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:GRADLE_USER_HOME = 'D:\mystream\工作\.gradle-home'
$env:GRADLE_OPTS = '-Djava.io.tmpdir=D:\mystream\工作\.tmp -Dorg.gradle.native.dir=D:\mystream\工作\.tmp\native'
$env:ANDROID_HOME = 'D:\mystream\工作\.android-toolchain\android-sdk'
$env:ANDROID_USER_HOME = 'D:\mystream\工作\.android-home'
Remove-Item Env:ANDROID_PREFS_ROOT -ErrorAction SilentlyContinue
& 'D:\mystream\工作\.android-toolchain\gradle\gradle-8.9\bin\gradle.bat' `
  -p 'D:\mystream\工作\local-music' assembleDebug --no-daemon --no-watch-fs --console=plain
```

依赖仓库在 `settings.gradle.kts` 中优先使用阿里云镜像，`google()`、`mavenCentral()` 作为回退。产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

Windows 下若工作区路径含中文，Gradle 单元测试工作进程可能因系统编码无法启动。本机通过创建纯 ASCII 目录联接后再执行测试解决：`New-Item -ItemType Junction -Path D:\listenlocal-build -Target 'D:\mystream\工作'`，并把上面的 `-p` 参数改为 `D:\listenlocal-build\local-music`、把各缓存/工具目录指向该联接路径，再执行 `testDebugUnitTest`。

安装到已开启 USB 调试的 K50：

```powershell
adb install -r .\dist\tingji-1.3.0-debug.apk
```

首次启动后允许「音乐和音频」权限；Android 13+ 可同时允许通知权限以显示媒体通知。进入播放页查看封面与歌词后，如提示缺少歌词权限，可按页面按钮前往开启「所有文件访问权限」；如要使用桌面歌词，在设置中打开开关并按提示授予悬浮窗权限。若 HyperOS 在锁屏或后台中断播放、悬浮歌词或小部件刷新，请在系统设置中允许本应用自启动/无限制省电、允许通知，并允许显示在其他应用上层。

## 代码结构

```
app/src/main/java/com/listenlocal/app/
├── MainActivity.kt               # 单 Activity Compose 入口
├── data/
│   ├── Models.kt                 # SongRecord、ListenEvent 实体
│   ├── AppDatabase.kt            # Room 数据库
│   ├── ListenDao.kt              # 曲库、事件读写与事务替换
│   ├── MusicScanner.kt           # MediaStore 扫描与元数据兜底
│   ├── AppPreferences.kt         # 每日目标、主题、排序、桌面歌词偏好
│   ├── ArtworkRepository.kt      # 内嵌封面提取、内存与磁盘缓存
│   └── LyricsRepository.kt       # 同目录 LRC 定位与可选权限
├── domain/
│   ├── StatsCalculator.kt        # 年度/日统计纯函数
│   ├── BackupCodec.kt            # JSON 备份编解码与校验
│   ├── ReportExporter.kt         # Canvas 年度长图绘制
│   ├── SongSorter.kt             # 歌名/歌手/播放次数排序
│   ├── LrcParser.kt              # LRC 时间戳、元数据、双语行解析
│   └── Formatters.kt             # 时长/数字格式化
├── playback/
│   ├── PlaybackService.kt        # Media3 播放、通知、计时落盘与悬浮歌词调度
│   └── FloatingLyricsOverlay.kt  # 可拖动桌面歌词悬浮层
├── widget/
│   ├── MusicWidgetProvider.kt    # 桌面小部件布局与媒体控制
│   └── WidgetStateStore.kt       # 小部件最近播放状态
├── viewmodel/
│   ├── AppViewModel.kt           # 曲库、备份、导出与设置状态
│   └── PlayerViewModel.kt        # MediaController 连接与播放状态
└── ui/                           # Compose 页面、歌词页、设置卡片与主题
```

单元测试位于 `app/src/test/java/com/listenlocal/app/domain/`，共 32 个测试，覆盖统计计算、格式化、备份编解码与校验、LRC 解析、中英混排拼音排序、有效播放次数排序、搜索过滤，以及今日/年度时长汇总。

## 开源参考与许可

设计阶段参考了 GitHub 上以下公开项目的产品定位、交互与平台实践，**没有复制其源码或素材**：

- [Auxio](https://github.com/OxygenCobalt/Auxio)：私有离线的本地音乐定位、Media3 播放、权限最小化、元数据兜底。
- [Gramophone](https://github.com/FoedusProgramme/Gramophone)：Media3 + 现代 Material 设计，专注本地曲库。
- [Retro Music Player](https://github.com/RetroMusicPlayer/RetroMusicPlayer)：MediaStore 本地曲库与统计/报告类体验参考。

本项目自身代码为原创实现；引入的 Jetpack Compose、Media3、Room、SharedPreferences、`pinyin4j` 等依赖遵循各自的开源许可。详见 [findings.md](findings.md)。

## 验证状态

见 [progress.md](progress.md) 获取完整构建与测试记录。当前版本 `1.3.0` 的验证结果：

- `testDebugUnitTest`：32 个测试全部通过（BackupCodec 4、Formatters 5、LrcParser 6、SongSorter 10、StatsCalculator 7；0 失败、0 错误、0 跳过）。
- `lintDebug`：通过，0 个错误；剩余 1 条非阻塞提示：Room 仍使用 kapt 而建议迁移 KSP（保留现有注解处理配置，避免引入构建风险）。
- `assembleDebug`：构建成功；`aapt2` 确认包名 `com.listenlocal.app.debug`、版本 `1.3.0-debug`、versionCode 4、minSdk 26、target/compileSdk 35。可选权限 `MANAGE_EXTERNAL_STORAGE` 与 `SYSTEM_ALERT_WINDOW` 已声明用于歌词与悬浮歌词；最终清单仍不含 `INTERNET` 和 `ACCESS_NETWORK_STATE`。
- 交付 APK：[dist/tingji-1.3.0-debug.apk](dist/tingji-1.3.0-debug.apk)，20,699,731 字节，SHA-256 `24B12B52FD4685B3233AB4A0DAF07E22321F87D89E074455D669B7EC2D9D7F55`，APK 签名方案 v2 验证通过（Android Debug 证书，v1/v3 未启用），ZIP 共 232 项。
- 上一版 `1.2.0` 在已删除的 Android 14（API 34）x86_64 模拟器上，用 6 首带内嵌封面和同目录 LRC 的合成 FLAC 测试曲目验收了中英混排歌名/歌手排序、播放次数排序、主题与配色、深色设置页、聆听分钟统计、全屏歌词、桌面歌词与小部件。模拟器已按用户要求于 2026-12-28/29 删除，后续不再使用模拟器。
- `1.3.0` 当前没有连接真机，本轮仅完成构建、32 项单测、lint 与 APK 静态审计。**尚未在真机验收**：约 769 首真实 FLAC 大列表的滚动流畅度、按钮与排序响应速度、首字母残留是否完全消失、左右滑动手势阈值与灵敏度，以及上述 1.2.0 真机验收项。请以 K50 实测结果为准；性能改动没有真机帧率/耗时数据。

尚未在 K50 / HyperOS 真机验证的是真实曲库的 FLAC 内嵌封面读取与内存占用、同目录 LRC 权限与定位、HyperOS 对悬浮窗/小部件的授权与后台保活、壁纸取色观感，以及通知栏、锁屏控制和 SAF 保存/分享、备份恢复路径。这些交由用户在真机上验收。
