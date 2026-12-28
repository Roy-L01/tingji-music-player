package com.listenlocal.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.listenlocal.app.BuildConfig
import com.listenlocal.app.viewmodel.RestorePreview
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    songsCount: Int,
    eventsCount: Int,
    dailyGoalMinutes: Int,
    scanning: Boolean,
    restorePreview: RestorePreview?,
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

        // Daily goal
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("每日聆听目标", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "只用于今日进度提示，不影响聆听统计。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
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

        // Library
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("本地曲库", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "已收录 $songsCount 首离线歌曲",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !scanning,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (scanning) "扫描中…" else "刷新")
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "重新扫描只会更新曲库索引，不会删除你的聆听记录。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Data and backup
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Backup,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("数据与备份", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "当前共 $eventsCount 条聆听记录",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    "导出的 JSON 备份包含全部聆听记录与每日目标；导入时会先显示预览，确认后才覆盖本机统计。备份不包含音乐文件。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("listening_backup_${System.currentTimeMillis()}.json") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("导出备份")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("导入备份")
                    }
                }
                TextButton(
                    onClick = { confirmClear = true },
                    enabled = eventsCount > 0,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    ),
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("清空全部聆听统计")
                }
            }
        }

        // Privacy
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text("离线与隐私承诺", style = MaterialTheme.typography.titleLarge)
                PrivacyBullet("无网络权限：应用不请求联网，也不含在线音乐或广告")
                PrivacyBullet("不登录、不云同步、不上传任何曲目或聆听数据")
                PrivacyBullet("不接入统计 SDK、崩溃上报或广告追踪器")
                PrivacyBullet("卸载应用会清除本机统计与曲库索引，请先导出备份")
            }
        }

        // Rules
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("统计口径", style = MaterialTheme.typography.titleLarge)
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
        )
    }
}
