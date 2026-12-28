package com.listenlocal.app.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.listenlocal.app.data.AppDatabase
import com.listenlocal.app.data.AppPreferences
import com.listenlocal.app.data.ListenEvent
import com.listenlocal.app.data.MusicScanner
import com.listenlocal.app.data.SongSort
import com.listenlocal.app.data.SongRecord
import com.listenlocal.app.data.ThemeMode
import com.listenlocal.app.data.ThemePalette
import com.listenlocal.app.domain.BackupCodec
import com.listenlocal.app.domain.BackupPayload
import com.listenlocal.app.domain.ReportExporter
import com.listenlocal.app.domain.YearStats
import com.listenlocal.app.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

data class RestorePreview(
    val payload: BackupPayload,
    val oldestAt: Long?,
    val newestAt: Long?,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val dao = AppDatabase.get(application).listenDao()
    private val preferences = AppPreferences(application)

    val songs: StateFlow<List<SongRecord>> = dao.observeSongs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val events: StateFlow<List<ListenEvent>> = dao.observeEvents()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val dailyGoalMinutes: StateFlow<Int> = preferences.dailyGoalMinutes
    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
    val themePalette: StateFlow<ThemePalette> = preferences.themePalette
    val songSort: StateFlow<SongSort> = preferences.songSort
    val floatingLyricsEnabled: StateFlow<Boolean> = preferences.floatingLyricsEnabled

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()
    private val _restorePreview = MutableStateFlow<RestorePreview?>(null)
    val restorePreview: StateFlow<RestorePreview?> = _restorePreview.asStateFlow()

    fun refreshLibrary() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            try {
                val found = withContext(Dispatchers.IO) { MusicScanner.scan(app) }
                dao.replaceSongs(found)
                emitMessage("已更新曲库：${found.size} 首本地歌曲")
            } catch (_: SecurityException) {
                emitMessage("没有读取本地音频的权限，请先授权")
            } catch (error: Exception) {
                emitMessage("扫描失败：${error.message ?: "无法读取媒体库"}")
            } finally {
                _scanning.value = false
            }
        }
    }

    fun setDailyGoalMinutes(minutes: Int) = preferences.setDailyGoalMinutes(minutes)

    fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    fun setThemePalette(palette: ThemePalette) = preferences.setThemePalette(palette)

    fun setSongSort(sort: SongSort) = preferences.setSongSort(sort)

    fun setFloatingLyricsEnabled(enabled: Boolean) {
        preferences.setFloatingLyricsEnabled(enabled)
        app.startService(
            Intent(app, PlaybackService::class.java)
                .setAction(PlaybackService.ACTION_SET_FLOATING_LYRICS)
                .putExtra(PlaybackService.EXTRA_FLOATING_LYRICS_ENABLED, enabled),
        )
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val backup = BackupPayload(
                    schema = BackupCodec.SCHEMA_VERSION,
                    exportedAt = System.currentTimeMillis(),
                    dailyGoalMinutes = dailyGoalMinutes.value,
                    events = dao.getAllEvents(),
                )
                val json = BackupCodec.encode(backup)
                withContext(Dispatchers.IO) {
                    val output = app.contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("无法打开输出文件")
                    output.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                }
                emitMessage("备份已导出：${backup.events.size} 条聆听记录")
            } catch (error: Exception) {
                emitMessage("导出失败：${error.message ?: "未知错误"}")
            }
        }
    }

    fun readBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val input = app.contentResolver.openInputStream(uri)
                        ?: throw IOException("无法读取备份文件")
                    input.bufferedReader(Charsets.UTF_8).use { reader ->
                        val content = reader.readText()
                        if (content.length > MAX_BACKUP_CHARS) throw IllegalArgumentException("备份文件过大")
                        content
                    }
                }
                val payload = withContext(Dispatchers.Default) { BackupCodec.decode(text) }
                val timestamps = payload.events.map { it.startedAt }
                _restorePreview.value = RestorePreview(
                    payload = payload,
                    oldestAt = timestamps.minOrNull(),
                    newestAt = timestamps.maxOrNull(),
                )
            } catch (error: Exception) {
                emitMessage("读取备份失败：${error.message ?: "文件无效"}")
            }
        }
    }

    fun dismissRestorePreview() {
        _restorePreview.value = null
    }

    fun confirmRestore() {
        val preview = _restorePreview.value ?: return
        viewModelScope.launch {
            try {
                dao.replaceEvents(preview.payload.events.map { it.copy(id = 0L) })
                setDailyGoalMinutes(preview.payload.dailyGoalMinutes)
                _restorePreview.value = null
                emitMessage("已恢复 ${preview.payload.events.size} 条聆听记录")
            } catch (error: Exception) {
                emitMessage("恢复失败：${error.message ?: "数据库写入失败"}")
            }
        }
    }

    fun clearStats() {
        viewModelScope.launch {
            try {
                dao.clearEvents()
                emitMessage("聆听统计已清空")
            } catch (error: Exception) {
                emitMessage("清空失败：${error.message ?: "未知错误"}")
            }
        }
    }

    fun exportReport(uri: Uri, stats: YearStats) {
        viewModelScope.launch {
            try {
                ReportExporter.export(app, uri, stats)
                emitMessage("${stats.year} 年度长图已导出")
            } catch (error: Exception) {
                emitMessage("导出失败：${error.message ?: "未知错误"}")
            }
        }
    }

    private suspend fun emitMessage(message: String) {
        _messages.emit(message)
    }

    companion object {
        private const val MAX_BACKUP_CHARS = 64_000_000
    }
}
