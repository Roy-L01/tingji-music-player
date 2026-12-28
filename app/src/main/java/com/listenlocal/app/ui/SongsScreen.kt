package com.listenlocal.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.listenlocal.app.data.ListenEvent
import com.listenlocal.app.data.SongRecord
import com.listenlocal.app.data.SongSort
import com.listenlocal.app.domain.SongSorter
import com.listenlocal.app.domain.StatsCalculator
import com.listenlocal.app.domain.formatCompactDuration
import com.listenlocal.app.domain.formatTrackDuration
import com.listenlocal.app.domain.minutesLabel
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsScreen(
    songs: List<SongRecord>,
    events: List<ListenEvent>,
    dailyGoalMinutes: Int,
    currentSongId: Long?,
    permissionGranted: Boolean,
    scanning: Boolean,
    sort: SongSort,
    onSortChange: (SongSort) -> Unit,
    onOpenStats: () -> Unit,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (List<SongRecord>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val today = LocalDate.now()
    val todayMs = remember(events, today) {
        StatsCalculator.listenedOn(events, today)
    }
    val yearMs = remember(events, today.year) {
        StatsCalculator.calculate(events, today.year).totalMs
    }
    val goalMs = dailyGoalMinutes * 60_000f
    val todayProgress = if (goalMs > 0f) (todayMs / goalMs).coerceIn(0f, 1f) else 0f
    val playCounts = remember(events) { SongSorter.playCounts(events) }
    val sortedSongs = remember(songs, sort, playCounts) {
        SongSorter.sort(songs, sort, playCounts)
    }
    val filtered = remember(sortedSongs, query) {
        val needle = query.trim().lowercase(Locale.ROOT)
        if (needle.isBlank()) sortedSongs
        else sortedSongs.filter { song ->
            song.title.lowercase(Locale.ROOT).contains(needle) ||
                song.artist.lowercase(Locale.ROOT).contains(needle) ||
                song.album.lowercase(Locale.ROOT).contains(needle)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") {
            PageHeader(
                eyebrow = "LOCAL · OFFLINE",
                title = "听迹",
                subtitle = "你的本地音乐，和每一分钟的聆听足迹。",
            )
            Spacer(Modifier.height(16.dp))
            ListeningSnapshotCard(
                todayMs = todayMs,
                dailyGoalMinutes = dailyGoalMinutes,
                todayProgress = todayProgress,
                yearMs = yearMs,
                onClick = onOpenStats,
            )
            Spacer(Modifier.height(14.dp))
        }

        if (!permissionGranted) {
            item(key = "permission") {
                GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(Modifier.size(12.dp))
                            Column {
                                Text("先读取你的本地曲库", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "只扫描手机里的离线音频，不上传任何内容",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text("允许访问本地音频")
                        }
                    }
                }
            }
        }

        if (permissionGranted) {
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    placeholder = { Text("搜索歌曲、艺术家或专辑") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        AnimatedVisibility(visible = query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "清空搜索")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = if (query.isBlank()) "${songs.size} 首本地歌曲" else "找到 ${filtered.size} 首",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = sortDescription(sort),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = onRefresh,
                            enabled = !scanning,
                            modifier = Modifier.size(42.dp),
                        ) {
                            if (scanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = "刷新曲库")
                            }
                        }
                        Button(
                            onClick = { onPlaySong(filtered, 0) },
                            enabled = filtered.isNotEmpty(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("播放全部")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                SortChips(sort = sort, onSortChange = onSortChange)
            }
        }

        if (permissionGranted && scanning && songs.isEmpty()) {
            item(key = "scanning") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(12.dp))
                    Text("正在扫描本地音频…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (permissionGranted && songs.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = "还没有找到本地音乐",
                    message = "把 MP3、FLAC、M4A、AAC、OGG 等音频放进手机，再点一下刷新。听迹只读取本机已有文件。",
                    action = {
                        Button(onClick = onRefresh, enabled = !scanning) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("重新扫描")
                        }
                    },
                )
            }
        } else if (permissionGranted && filtered.isEmpty()) {
            item(key = "no-results") {
                EmptyState(
                    title = "没有匹配的音乐",
                    message = "换个关键词试试，支持搜索歌曲名、艺术家和专辑。",
                )
            }
        }

        itemsIndexed(filtered, key = { _, song -> song.id }) { index, song ->
            val isActive = song.id == currentSongId
            val plays = playCounts[song.id] ?: 0
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onPlaySong(filtered, index) },
                shape = RoundedCornerShape(20.dp),
                color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverArt(
                        songId = song.id,
                        songUri = song.uri,
                        label = song.title,
                        modifier = Modifier.size(54.dp),
                        corner = 14.dp,
                        glyphSize = 18,
                    )
                    Spacer(Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${song.artist} · ${song.album}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatTrackDuration(song.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (isActive) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "播放中",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else if (plays > 0) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "$plays 次播放",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sortDescription(sort: SongSort): String = when (sort) {
    SongSort.TITLE -> "按歌名首字母 · 中文按拼音排序"
    SongSort.ARTIST -> "按歌手首字母 · 中文按拼音排序"
    SongSort.PLAY_COUNT -> "按播放次数 · 从高到低排序"
}

@Composable
private fun ListeningSnapshotCard(
    todayMs: Long,
    dailyGoalMinutes: Int,
    todayProgress: Float,
    yearMs: Long,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        padding = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "今日聆听",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${minutesLabel(todayMs)} 分钟",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { todayProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "每日目标 $dailyGoalMinutes 分钟",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.size(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "今年累计",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = formatCompactDuration(yearMs),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "统计与年度长图  ›",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SortChips(
    sort: SongSort,
    onSortChange: (SongSort) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SongSort.entries.forEach { option ->
            val label = when (option) {
                SongSort.TITLE -> "歌名 A–Z"
                SongSort.ARTIST -> "歌手 A–Z"
                SongSort.PLAY_COUNT -> "播放次数"
            }
            FilterChip(
                selected = sort == option,
                onClick = { onSortChange(option) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = sort == option,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}
