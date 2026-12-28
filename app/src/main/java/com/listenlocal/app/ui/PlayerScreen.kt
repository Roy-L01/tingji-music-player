package com.listenlocal.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import com.listenlocal.app.data.LyricsRepository
import com.listenlocal.app.data.LyricsResult
import com.listenlocal.app.data.openAllFilesAccessSettings
import com.listenlocal.app.domain.LrcDocument
import com.listenlocal.app.domain.formatTrackDuration
import com.listenlocal.app.ui.theme.appBackgroundBrush
import com.listenlocal.app.viewmodel.PlayerUiState

private sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Ready(val document: LrcDocument, val sourceName: String) : LyricsUiState
    data object NeedsPermission : LyricsUiState
    data object NotFound : LyricsUiState
}

@Composable
private fun rememberLyricsState(songId: Long?, songUri: String?): Pair<LyricsUiState, () -> Unit> {
    val context = LocalContext.current
    var reload by remember(songId, songUri) { mutableIntStateOf(0) }
    var state by remember(songId, songUri) { mutableStateOf<LyricsUiState>(LyricsUiState.Idle) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reload++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(songId, songUri, reload) {
        if (songId == null || songUri.isNullOrBlank()) {
            state = LyricsUiState.Idle
            return@LaunchedEffect
        }
        state = LyricsUiState.Loading
        state = when (val result = LyricsRepository.load(context.applicationContext, songId, songUri)) {
            is LyricsResult.Found -> LyricsUiState.Ready(result.document, result.fileName)
            LyricsResult.NeedsPermission -> LyricsUiState.NeedsPermission
            LyricsResult.NotFound -> LyricsUiState.NotFound
        }
    }
    return state to { reload++ }
}

@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasTrack = state.songId != null
    var showLyrics by rememberSaveable(state.songId) { mutableStateOf(false) }
    val (lyricsState, reloadLyrics) = rememberLyricsState(state.songId, state.mediaUri)
    val context = LocalContext.current

    BackHandler {
        if (showLyrics) showLyrics = false else onBack()
    }

    if (showLyrics) {
        LyricsView(
            state = state,
            lyricsState = lyricsState,
            onBackToPlayer = { showLyrics = false },
            onTogglePlayPause = onTogglePlayPause,
            onReload = reloadLyrics,
            onGrantPermission = { openAllFilesAccessSettings(context) },
            modifier = modifier,
        )
        return
    }

    var dragFraction by remember(state.songId) { mutableStateOf<Float?>(null) }
    val shownFraction = dragFraction ?: state.progress
    val shownPosition = if (dragFraction != null) {
        (shownFraction * state.durationMs).toLong()
    } else {
        state.positionMs
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(appBackgroundBrush())
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .pointerInput(hasTrack) {
                if (hasTrack) {
                    val threshold = 64.dp.toPx()
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onDragEnd = {
                            if (totalDrag >= threshold) showLyrics = true
                            totalDrag = 0f
                        },
                        onDragCancel = { totalDrag = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            totalDrag += dragAmount
                        },
                    )
                }
            }
            .padding(horizontal = 24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回")
            }
            Text(
                "正在播放",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            TextButton(
                onClick = { showLyrics = true },
                enabled = hasTrack,
            ) {
                Text("歌词")
            }
        }

        Spacer(Modifier.height(18.dp))
        CoverArt(
            songId = state.songId,
            songUri = state.mediaUri,
            label = state.title.ifBlank { "♪" },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp)
                .aspectRatio(1f)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(32.dp),
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.36f),
                )
                .clickable(enabled = hasTrack) { showLyrics = true },
            corner = 32.dp,
            iconSize = 92,
        )
        Spacer(Modifier.height(26.dp))

        Text(
            text = if (hasTrack) state.title else "还没有正在播放的歌曲",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasTrack) state.artist else "从本地曲库选择一首音乐开始聆听",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        if (hasTrack && state.album.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.album,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (hasTrack) {
            Spacer(Modifier.height(14.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showLyrics = true },
                padding = 14.dp,
            ) {
                LyricsPreview(
                    state = lyricsState,
                    positionMs = state.positionMs,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "在封面或歌词上右滑，查看完整歌词",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(18.dp))
        Slider(
            value = shownFraction.coerceIn(0f, 1f),
            onValueChange = { dragFraction = it },
            onValueChangeFinished = {
                dragFraction?.let(onSeek)
                dragFraction = null
            },
            enabled = hasTrack && state.durationMs > 0L,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                disabledThumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                disabledActiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                disabledInactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                formatTrackDuration(shownPosition),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                formatTrackDuration(state.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            IconButton(
                onClick = onToggleShuffle,
                enabled = hasTrack,
            ) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = if (state.shuffleEnabled) "关闭随机播放" else "开启随机播放",
                    tint = if (state.shuffleEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onPrevious, enabled = hasTrack) {
                Icon(
                    Icons.Rounded.SkipPrevious,
                    contentDescription = "上一首",
                    modifier = Modifier.size(36.dp),
                    tint = if (hasTrack) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledIconButton(
                onClick = onTogglePlayPause,
                enabled = hasTrack,
                modifier = Modifier.size(74.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                    modifier = Modifier.size(40.dp),
                )
            }
            val canGoNext = state.hasNext || state.repeatMode == Player.REPEAT_MODE_ALL
            IconButton(onClick = onNext, enabled = hasTrack && canGoNext) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "下一首",
                    modifier = Modifier.size(36.dp),
                    tint = if (hasTrack && canGoNext) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                )
            }
            IconButton(
                onClick = onCycleRepeat,
                enabled = hasTrack,
            ) {
                Icon(
                    imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne
                    else Icons.Rounded.Repeat,
                    contentDescription = when (state.repeatMode) {
                        Player.REPEAT_MODE_ALL -> "列表循环"
                        Player.REPEAT_MODE_ONE -> "单曲循环"
                        else -> "关闭循环"
                    },
                    tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.errorMessage != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "无法播放这个音频文件（${state.errorMessage}）",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                "来自本地曲库 · 离线播放",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LyricsPreview(
    state: LyricsUiState,
    positionMs: Long,
) {
    val ready = state as? LyricsUiState.Ready
    when {
        ready != null && ready.document.synced -> {
            val lines = ready.document.lines
            val index = ready.document.currentLineIndex(positionMs)
            val currentIndex = if (index >= 0) index else 0
            val current = lines.getOrNull(currentIndex)?.text.orEmpty()
            val next = lines.getOrNull(currentIndex + 1)?.text
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = current,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (next != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = next,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        ready != null -> Text(
            "点击查看歌词",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        state is LyricsUiState.Loading -> Text(
            "正在载入歌词…",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        state is LyricsUiState.NeedsPermission -> Text(
            "点击查看歌词 · 读取同目录 LRC",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        else -> Text(
            "点击查看歌词",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LyricsView(
    state: PlayerUiState,
    lyricsState: LyricsUiState,
    onBackToPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onReload: () -> Unit,
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasTrack = state.songId != null
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(appBackgroundBrush())
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(state.songId) {
                val threshold = 64.dp.toPx()
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragEnd = {
                        if (totalDrag <= -threshold) onBackToPlayer()
                        totalDrag = 0f
                    },
                    onDragCancel = { totalDrag = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                    },
                )
            }
            .padding(horizontal = 24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBackToPlayer) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回播放页")
            }
            Text(
                "歌词",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            IconButton(onClick = onTogglePlayPause, enabled = hasTrack) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArt(
                songId = state.songId,
                songUri = state.mediaUri,
                label = state.title.ifBlank { "♪" },
                modifier = Modifier.size(92.dp),
                corner = 22.dp,
                iconSize = 32,
            )
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = state.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.album.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = state.album,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val ready = lyricsState as? LyricsUiState.Ready
                if (ready != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (ready.document.synced) "同目录歌词 · ${ready.sourceName}" else "歌词 · ${ready.sourceName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        when (lyricsState) {
            LyricsUiState.Idle -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "选择一首歌曲后，这里会显示同目录的 LRC 歌词。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            LyricsUiState.Loading -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            LyricsUiState.NeedsPermission -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "允许读取同目录歌词",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "听迹会查找与音频同名的 .lrc 文件，例如「晴天.flac」对应「晴天.lrc」。Android 11 及以上读取这类非媒体文件需要开启「所有文件访问权限」；听迹只用它读取歌词，不会上传或修改你的文件。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        if (LyricsRepository.canOpenFileAccessSettings()) {
                            Button(onClick = onGrantPermission) {
                                Text("去开启权限")
                            }
                            Spacer(Modifier.height(4.dp))
                            TextButton(onClick = onReload) {
                                Text("已开启，重新检查")
                            }
                        } else {
                            TextButton(onClick = onReload) {
                                Text("重新检查")
                            }
                        }
                    }
                }
            }
            LyricsUiState.NotFound -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "没有找到 LRC 歌词",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "请确认 .lrc 文件与音频同名，并放在同一个文件夹中，例如「晴天.flac」与「晴天.lrc」。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = onReload) {
                            Text("重新检查")
                        }
                    }
                }
            }
            is LyricsUiState.Ready -> {
                val document = lyricsState.document
                if (document.synced) {
                    SyncedLyrics(
                        document = document,
                        positionMs = state.positionMs,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                    ) {
                        Text(
                            text = document.lines.joinToString("\n") { it.text },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.5f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedLyrics(
    document: LrcDocument,
    positionMs: Long,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val currentIndex = document.currentLineIndex(positionMs)
    LaunchedEffect(document, currentIndex) {
        if (currentIndex >= 0) {
            listState.animateScrollToItem(index = currentIndex + 1)
        }
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "top_space") { Spacer(Modifier.height(70.dp)) }
        itemsIndexed(document.lines) { index, line ->
            val active = index == currentIndex
            val passed = currentIndex >= 0 && index < currentIndex
            Text(
                text = line.text,
                style = if (active) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                color = when {
                    active -> MaterialTheme.colorScheme.primary
                    passed -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                lineHeight = MaterialTheme.typography.titleLarge.lineHeight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (active) 14.dp else 10.dp)
                    .padding(horizontal = 4.dp),
            )
        }
        item(key = "bottom_space") { Spacer(Modifier.height(180.dp)) }
    }
}
