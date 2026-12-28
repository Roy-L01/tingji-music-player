package com.listenlocal.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.listenlocal.app.BuildConfig
import com.listenlocal.app.data.SongSort
import com.listenlocal.app.data.ThemeMode
import com.listenlocal.app.data.ThemePalette
import com.listenlocal.app.ui.theme.previewColors
import com.listenlocal.app.viewmodel.RestorePreview
import com.listenlocal.app.widget.MusicWidgetProvider
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    songsCount: Int,
    eventsCount: Int,
    dailyGoalMinutes: Int,
    themeMode: ThemeMode,
    themePalette: ThemePalette,
    songSort: SongSort,
    floatingLyricsEnabled: Boolean,
    scanning: Boolean,
    restorePreview: RestorePreview?,
    onThemeModeChange: (ThemeMode) -> Unit,
    onThemePaletteChange: (ThemePalette) -> Unit,
    onSongSortChange: (SongSort) -> Unit,
    onFloatingLyricsToggle: (Boolean) -> Unit,
    onGoalChange: (Int) -> Unit,
    onRefresh: () -> Unit,
    onExport: (Uri) -> Unit,
    onReadBackup: (Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onDismissRestore: () -> Unit,
    onClearStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmClear by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) onExport(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onReadBackup(uri) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageHeader(
            eyebrow = "PRIVACY · CONTROL",
            title = "设置与隐私",
            subtitle = "完全离线，所有数据只属于你。",
        )
        Spacer(Modifier.height(4.dp))

        // Appearance
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SettingsHeader(
                    icon = Icons.Rounded.Palette,
                    tint = MaterialTheme.colorScheme.primary,
                    title = "外观与主题",
                    subtitle = "跟随系统，或选一套喜欢的配色。",
                )
                Text(
                    "深浅模式",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = ThemeMode.entries
                    modes.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                        ) {
                            Text(
                                text = when (mode) {
                                    ThemeMode.SYSTEM -> "跟随系统"
                                    ThemeMode.LIGHT -> "浅色"
                                    ThemeMode.DARK -> "深色"
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    "主题配色",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ThemePalette.entries.forEach { palette ->
                        PaletteOption(
                            palette = palette,
                            selected = themePalette == palette,
                            onClick = { onThemePaletteChange(palette) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    "跟随系统在 Android 12 及以上使用壁纸取色，并自动匹配浅色 / 深色。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Playback experience: floating lyrics and home-screen widget
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SettingsHeader(
                    icon = Icons.Rounded.MusicNote,
                    tint = MaterialTheme.colorScheme.secondary,
                    title = "播放与歌词体验",
                    subtitle = "把正在听的歌带到桌面，不必一直停留在应用里。",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "桌面歌词",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "播放时在其他应用上方显示同步歌词，暂停后自动隐藏，可按住拖动；只有在应用内授予「所有文件访问」后才能读取同目录的 LRC。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = floatingLyricsEnabled,
                        onCheckedChange = onFloatingLyricsToggle,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "桌面小部件",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "在桌面查看专辑封面、歌名和歌手，并直接切换上一首、播放或暂停、下一首。支持调整尺寸。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { requestMusicWidget(context) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("添加到桌面")
                    }
                    Text(
                        "如果系统不支持一键添加，请长按桌面空白处 → 小部件 → 选择「听迹」。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Library and song sorting
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsHeader(
                    icon = Icons.Rounded.LibraryMusic,
                    tint = MaterialTheme.colorScheme.secondary,
                    title = "本地曲库与排序",
                    subtitle = "已收录 $songsCount 首离线歌曲",
                )
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !scanning,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (scanning) "正在扫描…" else "刷新本地曲库")
                }
                Text(
                    "重新扫描只会更新曲库索引，不会删除你的聆听记录。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Text(
                    "歌曲排序",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SortOptionRow(
                    title = "按歌名首字母",
                    subtitle = "中文按拼音首字母，英文不区分大小写",
                    selected = songSort == SongSort.TITLE,
                    onClick = { onSongSortChange(SongSort.TITLE) },
                )
                SortOptionRow(
                    title = "按歌手首字母",
                    subtitle = "同歌手的歌曲再按歌名排序",
                    selected = songSort == SongSort.ARTIST,
                    onClick = { onSongSortChange(SongSort.ARTIST) },
                )
                SortOptionRow(
                    title = "按播放次数",
                    subtitle = "有效播放从高到低，相同时按歌名排序",
                    selected = songSort == SongSort.PLAY_COUNT,
                    onClick = { onSongSortChange(SongSort.PLAY_COUNT) },
                )
            }
        }

        // Daily goal
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SettingsHeader(
                    icon = Icons.Rounded.CheckCircle,
                    tint = MaterialTheme.colorScheme.primary,
                    title = "每日聆听目标",
                    subtitle = "只用于今日进度提示，不影响聆听统计。",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FilledTonalIconButton(
                        onClick = { onGoalChange((dailyGoalMinutes - 5).coerceAtLeast(5)) },
                        enabled = dailyGoalMinutes > 5,
                        modifier = Modifier.size(46.dp),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "减少目标 5 分钟")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$dailyGoalMinutes 分钟",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "每天听一点，慢慢积累",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { onGoalChange((dailyGoalMinutes + 5).coerceAtMost(180)) },
                        enabled = dailyGoalMinutes < 180,
                        modifier = Modifier.size(46.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "增加目标 5 分钟")
                    }
                }
            }
        }

        // Data and backup
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsHeader(
                    icon = Icons.Rounded.Backup,
                    tint = MaterialTheme.colorScheme.primary,
                    title = "数据与备份",
                    subtitle = "当前共 $eventsCount 条聆听记录",
                )
                Text(
                    "导出的 JSON 备份包含全部聆听记录与每日目标；导入时会先显示预览，确认后才覆盖本机统计。备份不包含音乐文件。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { exportLauncher.launch("listening_backup_${System.currentTimeMillis()}.json") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("导出听迹备份")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("从备份恢复数据")
                }
                OutlinedButton(
                    onClick = { confirmClear = true },
                    enabled = eventsCount > 0,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("清空全部聆听统计")
                }
            }
        }

        // Privacy promise and statistical rules, grouped into one calm card
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                SettingsHeader(
                    icon = Icons.Rounded.CheckCircle,
                    tint = MaterialTheme.colorScheme.secondary,
                    title = "隐私与统计口径",
                    subtitle = "离线承诺与统计规则，一次说清楚。",
                )
                Text(
                    "离线与隐私",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                PrivacyBullet("无网络权限：应用不请求联网，也不含在线音乐或广告")
                PrivacyBullet("不登录、不云同步、不上传任何曲目或聆听数据")
                PrivacyBullet("不接入统计 SDK、崩溃上报或广告追踪器")
                PrivacyBullet("卸载应用会清除本机统计与曲库索引，请先导出备份")
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 3.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                )
                Text(
                    "统计口径",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                RuleNote("计时：只在音频实际播放时累计，暂停、缓冲和静音期间不计入。")
                RuleNote("有效播放：单次完整聆听满 30 秒，或自然播放到结尾。切歌不算完成。")
                RuleNote("年度归属：按本地时区的自然年统计；跨午夜播放按开始时间归入当天。")
                RuleNote("年度长图中的时长是年度累计，不是听歌人格测试。")
            }
        }

        // About
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("关于听迹", style = MaterialTheme.typography.titleLarge)
                Text(
                    "版本 ${BuildConfig.VERSION_NAME} · 本地音乐与年度聆听统计",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "交互与架构设计参考了 Auxio、Gramophone、Metro 等开源项目公开的本地音乐播放器实践，未复制其源码。技术栈：Jetpack Compose、Media3、Room，全部本机运行。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空聆听统计？") },
            text = { Text("全部历史聆听记录将从这台设备永久删除，且无法撤销。曲库与每日目标不受影响。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearStats()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("确认清空") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消") }
            },
        )
    }

    if (restorePreview != null) {
        val formatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
        val zone = remember { ZoneId.systemDefault() }
        val rangeText = if (restorePreview.oldestAt == null || restorePreview.newestAt == null) {
            "备份中没有聆听记录"
        } else {
            val oldest = Instant.ofEpochMilli(restorePreview.oldestAt).atZone(zone).toLocalDate()
            val newest = Instant.ofEpochMilli(restorePreview.newestAt).atZone(zone).toLocalDate()
            "时间范围：${oldest.format(formatter)} 至 ${newest.format(formatter)}"
        }
        AlertDialog(
            onDismissRequest = onDismissRestore,
            title = { Text("确认恢复备份？") },
            text = {
                Text(
                    "即将导入 ${restorePreview.payload.events.size} 条聆听记录。\n$rangeText\n\n恢复会覆盖当前全部聆听统计和每日目标，曲库文件不会改动。",
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmRestore) { Text("覆盖恢复") }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestore) { Text("取消") }
            },
        )
    }
}

private fun requestMusicWidget(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    val provider = ComponentName(context, MusicWidgetProvider::class.java)
    if (manager.isRequestPinAppWidgetSupported) {
        val requested = manager.requestPinAppWidget(provider, null, null)
        if (requested) return
    }
    Toast.makeText(context, "请长按桌面空白处，在小部件中选择「听迹」", Toast.LENGTH_LONG).show()
}

@Composable
private fun SettingsHeader(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaletteOption(
    palette: ThemePalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when (palette) {
        ThemePalette.SYSTEM -> "跟随"
        ThemePalette.AMBER -> "琥珀"
        ThemePalette.MINT -> "薄荷"
        ThemePalette.OCEAN -> "深海"
        ThemePalette.SAKURA -> "樱粉"
        ThemePalette.VIOLET -> "星紫"
    }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (selected) 2.dp else 1.dp
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .border(borderWidth, borderColor, CircleShape)
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Brush.linearGradient(previewColors(palette))),
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.32f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "已选择",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun SortOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PrivacyBullet(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(17.dp),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RuleNote(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            "·",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}
