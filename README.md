# 听迹 · 本地音乐与年度聆听统计

一个面向个人离线使用的 Android 本地音乐播放器。它读取手机里的音频文件，不联网、不建账号、不上传播放记录；把每一次真实播放累计成聆听账本，并生成可保存、可分享的年度聆听长图。

项目针对 **Redmi K50 / HyperOS 2.0.10.0（Android 14 / API 34）** 设计，最低支持 Android 8.0（API 26），使用 Kotlin、Jetpack Compose Material 3、Media3（ExoPlayer + MediaSessionService）、Room 和 DataStore。

> 版本：`1.0.0`（第一阶段可用 MVP，debug 构建，应用 ID `com.listenlocal.app.debug`）。这是可侧载的开发签名 APK，不是上架应用商店的正式签名包。

## 已实现功能

### 本地音乐
- 申请最小音频权限：Android 13+ 使用 `READ_MEDIA_AUDIO`，Android 12 及以下使用 `READ_EXTERNAL_STORAGE`；不申请 `MANAGE_EXTERNAL_STORAGE`。
- 通过 `MediaStore` 扫描设备上的本地音乐，保存到 Room；支持手动刷新曲库。
- 按歌曲名、艺术家、专辑实时搜索；无歌曲、无权限、无搜索结果均有对应空状态。
- 点击任意歌曲从该位置连续播放；支持播放全部、上一首/下一首、拖动进度、随机播放、列表循环、单曲循环。
- 播放由 Media3 `MediaSessionService` 承载，支持音频焦点、耳机拔出暂停、锁屏/通知栏媒体控制（由 Media3 提供），应用退到后台仍由前台服务播放。
- 底部迷你播放条与沉浸式播放页；曲目封面目前使用根据歌曲 ID 生成的渐变色块与首字/音符图案，不读取嵌入封面。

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
- 设置页说明权限用途、离线承诺、统计口径、版本信息与开源参考。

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

应用**没有** `INTERNET` 与 `ACCESS_NETWORK_STATE` 权限（对 Media3 合并进来的网络状态权限做了显式移除），也不使用统计 SDK、崩溃上报或广告组件。`android:allowBackup="false"` 禁用系统云备份，只有用户主动导出的本地 JSON 会离开应用私有目录。卸载应用会清除本机曲库索引与聆听记录，请先导出备份。

JSON 备份是明文文件，包含歌名、艺术家、专辑名与收听历史；请自行妥善保管，不要上传到不受信任的位置。

## 统计口径与当前版本限制

- 事件归属按**开始播放时刻所在的本地自然日/自然年**计算；当前版本**不会把跨午夜的一次播放拆分到两天**。
- 同一次播放中暂停后继续，只要仍在同一曲目，会继续累计到同一条事件。
- 手动切歌结束当前事件但不计完成；自然播完或自动过渡到下一首（且上一首已接近结尾）才计完成。
- 服务正常销毁时会同步刷入最后一段时长；如果进程被系统直接杀死，最多可能丢失最近约 2.5 秒的检查点后时长。
- 本版是核心播放、统计、年度报告与备份均可用的第一阶段 MVP；原始规划中的**高级功能尚未实现**：歌单、收藏、独立播放队列界面、嵌入专辑封面读取、文件夹浏览、睡眠定时、音频均衡器、曲库持久化队列恢复、跨午夜按日拆分、会话级防重复幂等 ID、年度快照表与季度/上下半年同比等高级报告维度。年度统计是实时从聆听事实表计算，因此始终与账本一致。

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
adb install -r .\dist\tingji-1.0.0-debug.apk
```

首次启动后允许「音乐和音频」权限；Android 13+ 可同时允许通知权限以显示媒体通知。若 HyperOS 在锁屏或后台中断播放，请在系统设置中允许本应用自启动/无限制省电，并允许通知。

## 代码结构

```
app/src/main/java/com/listenlocal/app/
├── MainActivity.kt               # 单 Activity Compose 入口
├── data/
│   ├── Models.kt                 # SongRecord、ListenEvent 实体
│   ├── AppDatabase.kt            # Room 数据库
│   ├── ListenDao.kt              # 曲库、事件读写与事务替换
│   ├── MusicScanner.kt           # MediaStore 扫描与元数据兜底
│   └── AppPreferences.kt         # DataStore 每日目标
├── domain/
│   ├── StatsCalculator.kt        # 年度/日统计纯函数
│   ├── BackupCodec.kt            # JSON 备份编解码与校验
│   ├── ReportExporter.kt         # Canvas 年度长图绘制
│   └── Formatters.kt             # 时长/数字格式化
├── playback/PlaybackService.kt   # Media3 播放、通知与计时落盘
├── viewmodel/
│   ├── AppViewModel.kt           # 曲库、备份、导出与设置状态
│   └── PlayerViewModel.kt        # MediaController 连接与播放状态
└── ui/                           # Compose 页面与主题
```

单元测试位于 `app/src/test/java/com/listenlocal/app/domain/`，共 14 个测试，覆盖统计计算、格式化、备份编解码与校验。

## 开源参考与许可

设计阶段参考了 GitHub 上以下公开项目的产品定位、交互与平台实践，**没有复制其源码或素材**：

- [Auxio](https://github.com/OxygenCobalt/Auxio)：私有离线的本地音乐定位、Media3 播放、权限最小化、元数据兜底。
- [Gramophone](https://github.com/FoedusProgramme/Gramophone)：Media3 + 现代 Material 设计，专注本地曲库。
- [Retro Music Player](https://github.com/RetroMusicPlayer/RetroMusicPlayer)：MediaStore 本地曲库与统计/报告类体验参考。

本项目自身代码为原创实现；引入的 Jetpack Compose、Media3、Room、DataStore 等遵循各自 Apache 2.0 等开源许可。详见 [findings.md](findings.md)。

## 验证状态

见 [progress.md](progress.md) 获取完整构建与测试记录。当前版本 `1.0.0` 的验证结果：

- `testDebugUnitTest`：14 个测试全部通过（0 失败、0 错误、0 跳过）。
- `lintDebug`：通过，0 个错误；保留 5 条不阻塞构建的警告（竖屏锁定、Media3 导出服务、Compose 参数顺序、kapt 建议等）。
- `assembleDebug`：构建成功；`aapt2` 确认包名、版本、SDK 范围及权限，最终清单不含 `INTERNET` 和 `ACCESS_NETWORK_STATE`。
- 交付 APK：[dist/tingji-1.0.0-debug.apk](dist/tingji-1.0.0-debug.apk)，20,200,467 字节，SHA-256 `FF118C8E40E7B223C728B787F9AF2A6C33AD77E17C25664857C9DDDFBA40534B`，APK 签名方案 v2 验证通过（Android Debug 证书）。

当前工作机没有连接 Android 设备，也无可用 Android 模拟器，因此上述均为构建与静态/单元测试验证；真机播放、HyperOS 后台保活、通知栏、SAF 保存/分享路径仍需在 K50 上完成首次安装验收。
