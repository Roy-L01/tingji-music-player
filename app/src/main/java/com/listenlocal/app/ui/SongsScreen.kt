package com.listenlocal.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.listenlocal.app.data.ListenEvent
import com.listenlocal.app.data.SongRecord
import com.listenlocal.app.data.SongSort
import com.listenlocal.app.domain.ListeningTotals
import com.listenlocal.app.domain.SongSorter
import com.listenlocal.app.domain.StatsCalculator
import com.listenlocal.app.domain.formatRoundedDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Compact, text-first library. Album art is deliberately reserved for the player and widgets:
 * decoding hundreds of embedded covers while scrolling was the main source of jank.
 */
@Composable
fun SongsScreen(
    songs: List<SongRecord>,
    events: List<ListenEvent>,
    playCounts: Map<Long, Int>,
    dailyGoalMinutes: Int,
    currentSongId: Long?,
    isPlaying: Boolean,
    permissionGranted: Boolean,
    scanning: Boolean,
    sort: SongSort,
    onSortChange: (SongSort) -> Unit,
    onOpenStats: () -> Unit,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (List<SongRecord>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    var totals by remember { mutableStateOf(ListeningTotals(0L, 0L)) }
    LaunchedEffect(events, today) {
        totals = withContext(Dispatchers.Default) {
            StatsCalculator.listeningTotals(events, today)
        }
    }
    var sortedSongs by remember { mutableStateOf(songs) }
    LaunchedEffect(songs, sort, playCounts) {
        sortedSongs = withContext(Dispatchers.Default) {
            SongSorter.sort(songs, sort, playCounts)
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    val filteredSongs = remember(sortedSongs, query) { SongSorter.filter(sortedSongs, query) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(sort, query) {
        if (filteredSongs.isNotEmpty()) listState.scrollToItem(0)
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            item(key = "library-header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "听迹",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.width(10.dp))
                        ListeningSummaryPill(
                            totals = totals,
                            dailyGoalMinutes = dailyGoalMinutes,
                            onClick = onOpenStats,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    SearchField(query = query, onQueryChange = { query = it })
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledIconButton(
                            onClick = {
                                if (filteredSongs.isNotEmpty()) onPlaySong(filteredSongs, 0)
                            },
                            enabled = filteredSongs.isNotEmpty(),
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "播放全部",
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "全部播放 (${filteredSongs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box {
                            OutlinedButton(
                                onClick = { sortMenuOpen = true },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = sortLabel(sort),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = "更改歌曲排序",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = sortMenuOpen,
                                onDismissRequest = { sortMenuOpen = false },
                            ) {
                                SongSort.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = sortLabel(option),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (option == sort) {
                                                        FontWeight.Bold
                                                    } else {
                                                        FontWeight.Medium
                                                    },
                                                    color = if (option == sort) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                )
                                                Text(
                                                    text = sortHint(option),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        onClick = {
                                            sortMenuOpen = false
                                            onSortChange(option)
                                        },
                                        leadingIcon = {
                                            if (option == sort) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "当前排序",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            } else {
                                                Spacer(Modifier.size(24.dp))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(2.dp))
                        IconButton(onClick = onRefresh, enabled = !scanning) {
                            if (scanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "刷新曲库",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (permissionGranted && songs.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${filteredSongs.size} 首本地歌曲 · ${sortHint(sort)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }

            when {
                !permissionGranted -> item(key = "permission") {
                    LibraryState(
                        title = "允许访问本地音乐",
                        description = "授权后即可扫描手机里的 FLAC、MP3 等音频。听迹只在设备本地读取歌曲、封面和歌词，不会联网。",
                        actionLabel = "授权并扫描",
                        onAction = onRequestPermission,
                    )
                }

                scanning && songs.isEmpty() -> item(key = "scanning") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 72.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "正在扫描本地音乐…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                songs.isEmpty() -> item(key = "empty") {
                    LibraryState(
                        title = "还没有发现本地歌曲",
                        description = "把音乐文件复制到手机后点击刷新。支持 FLAC、MP3、AAC、M4A、OGG、WAV 等常见格式。",
                        actionLabel = "重新扫描",
                        onAction = onRefresh,
                    )
                }

                filteredSongs.isEmpty() -> item(key = "no-results") {
                    LibraryState(
                        title = "没有匹配的歌曲",
                        description = "换个歌名、歌手或专辑关键词试试。",
                        actionLabel = "清空搜索",
                        onAction = { query = "" },
                    )
                }

                else -> itemsIndexed(
                    items = filteredSongs,
                    key = { _, song -> song.id },
                    contentType = { _, _ -> "song" },
                ) { index, song ->
                    SongRow(
                        song = song,
                        playCount = playCounts[song.id] ?: 0,
                        isCurrent = currentSongId == song.id,
                        isPlaying = isPlaying,
                        showPlayCount = sort == SongSort.PLAY_COUNT,
                        showDivider = index < filteredSongs.lastIndex,
                        onPlay = { onPlaySong(filteredSongs, index) },
                        onToggle = onTogglePlayPause,
                    )
                }
            }
        }
    }
}

@Composable
private fun ListeningSummaryPill(
    totals: ListeningTotals,
    dailyGoalMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val goalMs = (dailyGoalMinutes.coerceAtLeast(1) * 60_000L).toFloat()
    val progress = (totals.todayMs / goalMs).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "今日 ${formatRoundedDuration(totals.todayMs)} · 今年 ${formatRoundedDuration(totals.yearMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Spacer(Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(9.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "搜索歌曲、歌手或专辑",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清空搜索",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun SongRow(
    song: SongRecord,
    playCount: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    showPlayCount: Boolean,
    showDivider: Boolean,
    onPlay: () -> Unit,
    onToggle: () -> Unit,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isCurrent) activeColor.copy(alpha = 0.09f) else Color.Transparent,
                )
                .clickable(onClick = onPlay)
                .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isCurrent) activeColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val subtitle = buildString {
                    append(song.artist.ifBlank { "未知歌手" })
                    if (song.album.isNotBlank()) append(" · ").append(song.album)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (playCount > 0 || showPlayCount) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (playCount > 0) "$playCount 次" else "未播放",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCurrent) {
                        activeColor
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
            if (isCurrent) {
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "暂停 ${song.title}" else "继续播放 ${song.title}",
                        tint = activeColor,
                        modifier = Modifier.size(26.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = onPlay,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "播放 ${song.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 10.dp, end = 10.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun LibraryState(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp),
        padding = 22.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun sortLabel(sort: SongSort): String = when (sort) {
    SongSort.TITLE -> "歌名"
    SongSort.ARTIST -> "歌手"
    SongSort.PLAY_COUNT -> "播放次数"
}

private fun sortHint(sort: SongSort): String = when (sort) {
    SongSort.TITLE -> "按歌名首字母 · 中文按拼音"
    SongSort.ARTIST -> "按歌手首字母 · 中文按拼音"
    SongSort.PLAY_COUNT -> "按有效播放次数从高到低"
}
