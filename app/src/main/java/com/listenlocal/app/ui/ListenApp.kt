package com.listenlocal.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.listenlocal.app.domain.SongSorter
import com.listenlocal.app.domain.YearStats
import com.listenlocal.app.ui.theme.appBackgroundBrush
import com.listenlocal.app.viewmodel.AppViewModel
import com.listenlocal.app.viewmodel.PlayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Composable
fun ListenApp(
    appViewModel: AppViewModel = viewModel(),
    playerViewModel: PlayerViewModel = viewModel(),
) {
    val context = LocalContext.current
    val songs by appViewModel.songs.collectAsStateWithLifecycle()
    val events by appViewModel.events.collectAsStateWithLifecycle()
    val dailyGoal by appViewModel.dailyGoalMinutes.collectAsStateWithLifecycle()
    val songSort by appViewModel.songSort.collectAsStateWithLifecycle()
    val floatingLyricsEnabled by appViewModel.floatingLyricsEnabled.collectAsStateWithLifecycle()
    val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
    val themePalette by appViewModel.themePalette.collectAsStateWithLifecycle()
    val scanning by appViewModel.scanning.collectAsStateWithLifecycle()
    val restorePreview by appViewModel.restorePreview.collectAsStateWithLifecycle()
    val currentSongId by remember(playerViewModel) {
        playerViewModel.state.map { it.songId }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by remember(playerViewModel) {
        playerViewModel.state.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    var playCounts by remember { mutableStateOf(emptyMap<Long, Int>()) }
    LaunchedEffect(events) {
        playCounts = withContext(Dispatchers.Default) { SongSorter.playCounts(events) }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showStats by rememberSaveable { mutableStateOf(false) }
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var reportStats by remember { mutableStateOf<YearStats?>(null) }

    var permissionGranted by remember { mutableStateOf(hasAudioPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[audioPermissionName()] == true || hasAudioPermission(context)
        permissionGranted = granted
        if (granted) {
            appViewModel.refreshLibrary()
        } else {
            Toast.makeText(context, "未授予音频权限，无法扫描本地音乐", Toast.LENGTH_SHORT).show()
        }
    }
    val requestPermission: () -> Unit = {
        val permissions = mutableListOf(audioPermissionName())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    LaunchedEffect(Unit) {
        if (hasAudioPermission(context)) {
            permissionGranted = true
            appViewModel.refreshLibrary()
        }
    }
    LaunchedEffect(Unit) {
        appViewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackgroundBrush()),
    ) {
        val activeReport = reportStats
        when {
            showPlayer -> PlayerRoute(
                viewModel = playerViewModel,
                onBack = { showPlayer = false },
            )

            activeReport != null -> YearReportScreen(
                stats = activeReport,
                onBack = { reportStats = null },
                onSave = { uri -> appViewModel.exportReport(uri, activeReport) },
            )

            else -> Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    Column {
                        if (currentSongId != null) {
                            MiniPlayerRoute(
                                viewModel = playerViewModel,
                                onClick = { showPlayer = true },
                            )
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.98f),
                            tonalElevation = 0.dp,
                        ) {
                            NavigationItem(
                                selected = selectedTab == 0,
                                onClick = {
                                    selectedTab = 0
                                    showStats = false
                                },
                                icon = Icons.Rounded.LibraryMusic,
                                label = "本地音乐",
                            )
                            NavigationItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = Icons.Rounded.Settings,
                                label = "设置",
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (selectedTab) {
                        0 -> if (showStats) {
                            StatsScreen(
                                events = events,
                                dailyGoalMinutes = dailyGoal,
                                onBack = { showStats = false },
                                onOpenReport = { stats -> reportStats = stats },
                            )
                        } else {
                            SongsScreen(
                                songs = songs,
                                events = events,
                                playCounts = playCounts,
                                dailyGoalMinutes = dailyGoal,
                                currentSongId = currentSongId,
                                isPlaying = isPlaying,
                                permissionGranted = permissionGranted,
                                scanning = scanning,
                                sort = songSort,
                                onSortChange = appViewModel::setSongSort,
                                onOpenStats = { showStats = true },
                                onRequestPermission = requestPermission,
                                onRefresh = appViewModel::refreshLibrary,
                                onPlaySong = playerViewModel::playSongs,
                                onTogglePlayPause = playerViewModel::togglePlayPause,
                            )
                        }

                        else -> SettingsScreen(
                            songsCount = songs.size,
                            eventsCount = events.size,
                            dailyGoalMinutes = dailyGoal,
                            themeMode = themeMode,
                            themePalette = themePalette,
                            songSort = songSort,
                            floatingLyricsEnabled = floatingLyricsEnabled,
                            scanning = scanning,
                            restorePreview = restorePreview,
                            onThemeModeChange = appViewModel::setThemeMode,
                            onThemePaletteChange = appViewModel::setThemePalette,
                            onSongSortChange = appViewModel::setSongSort,
                            onFloatingLyricsToggle = { enabled ->
                                if (enabled && !Settings.canDrawOverlays(context)) {
                                    Toast.makeText(
                                        context,
                                        "请允许「显示在其他应用的上层」，返回后再打开开关",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                    openOverlayPermissionSettings(context)
                                } else {
                                    appViewModel.setFloatingLyricsEnabled(enabled)
                                }
                            },
                            onGoalChange = appViewModel::setDailyGoalMinutes,
                            onRefresh = appViewModel::refreshLibrary,
                            onExport = appViewModel::exportBackup,
                            onReadBackup = appViewModel::readBackup,
                            onConfirmRestore = appViewModel::confirmRestore,
                            onDismissRestore = appViewModel::dismissRestorePreview,
                            onClearStats = appViewModel::clearStats,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerRoute(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayerScreen(
        state = state,
        onBack = onBack,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSeek = viewModel::seekToFraction,
        onPrevious = viewModel::previous,
        onNext = viewModel::next,
        onToggleShuffle = viewModel::toggleShuffle,
        onCycleRepeat = viewModel::cycleRepeatMode,
    )
}

@Composable
private fun MiniPlayerRoute(
    viewModel: PlayerViewModel,
    onClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val songId = state.songId ?: return
    MiniPlayer(
        title = state.title,
        artist = state.artist,
        songId = songId,
        songUri = state.mediaUri,
        isPlaying = state.isPlaying,
        progress = state.progress,
        onClick = onClick,
        onToggle = viewModel::togglePlayPause,
    )
}

@Composable
private fun RowScope.NavigationItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(23.dp)) },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primary,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun MiniPlayer(
    title: String,
    artist: String,
    songId: Long,
    songUri: String?,
    isPlaying: Boolean,
    progress: Float,
    onClick: () -> Unit,
    onToggle: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 10.dp,
        tonalElevation = 0.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, top = 9.dp, bottom = 8.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArt(
                    songId = songId,
                    songUri = songUri,
                    label = title.ifBlank { "♪" },
                    modifier = Modifier.size(44.dp),
                    corner = 12.dp,
                    iconSize = 16,
                )
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            )
        }
    }
}

private fun audioPermissionName(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

private fun hasAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, audioPermissionName()) == PackageManager.PERMISSION_GRANTED

private fun openOverlayPermissionSettings(context: Context) {
    val packageUri = Uri.parse("package:${context.packageName}")
    runCatching {
        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri))
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
        }
    }
}
