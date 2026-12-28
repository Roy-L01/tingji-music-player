package com.listenlocal.app.viewmodel

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.listenlocal.app.data.SongRecord
import com.listenlocal.app.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val songId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val mediaUri: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val errorMessage: String? = null,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

@androidx.annotation.OptIn(UnstableApi::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingPlay: (() -> Unit)? = null
    private var playJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            refresh(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(errorMessage = error.errorCodeName) }
        }
    }

    init {
        connect()
        viewModelScope.launch {
            while (isActive) {
                delay(500L)
                controller?.let { refresh(it) }
            }
        }
    }

    private fun connect() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val connected = future.get()
                    controller = connected
                    connected.addListener(listener)
                    refresh(connected)
                    pendingPlay?.invoke()
                    pendingPlay = null
                } catch (error: Exception) {
                    _state.update { it.copy(errorMessage = error.message ?: "播放器连接失败") }
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun refresh(player: Player) {
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val declaredDuration = metadata?.extras?.getLong(PlaybackService.EXTRA_DURATION_MS, 0L) ?: 0L
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: declaredDuration
        _state.update { current ->
            current.copy(
                connected = true,
                isPlaying = player.isPlaying,
                songId = item?.mediaId?.toLongOrNull(),
                title = metadata?.title?.toString().orEmpty(),
                artist = metadata?.artist?.toString().orEmpty(),
                album = metadata?.albumTitle?.toString().orEmpty(),
                mediaUri = item?.localConfiguration?.uri?.toString(),
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration.coerceAtLeast(0L),
                hasNext = player.hasNextMediaItem(),
                hasPrevious = player.hasPreviousMediaItem(),
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
            )
        }
    }

    fun playSongs(songs: List<SongRecord>, startIndex: Int) {
        if (songs.isEmpty()) return
        val connected = controller
        if (connected == null) {
            pendingPlay = { playSongs(songs, startIndex) }
            return
        }
        _state.update { it.copy(errorMessage = null) }
        playJob?.cancel()
        val queue = ArrayList(songs)
        val index = startIndex.coerceIn(0, queue.lastIndex)
        playJob = viewModelScope.launch {
            // Building metadata for hundreds of large tracks can take tens of milliseconds.
            // Keep it off the main thread and let a newer tap cancel an older request.
            val items = withContext(Dispatchers.Default) { queue.map { it.toMediaItem() } }
            val activeController = controller ?: return@launch
            activeController.setMediaItems(items, index, 0L)
            activeController.prepare()
            activeController.play()
        }
    }

    fun togglePlayPause() {
        val connected = controller ?: return
        if (connected.isPlaying) {
            connected.pause()
        } else {
            if (connected.currentMediaItem == null) return
            if (connected.playbackState == Player.STATE_ENDED) connected.seekTo(0L)
            if (connected.playbackState == Player.STATE_IDLE) connected.prepare()
            connected.play()
        }
    }

    fun seekToFraction(fraction: Float) {
        val connected = controller ?: return
        val duration = _state.value.durationMs
        if (duration <= 0L) return
        connected.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
        refresh(connected)
    }

    fun next() {
        val connected = controller ?: return
        if (connected.hasNextMediaItem()) {
            connected.seekToNextMediaItem()
        } else if (connected.repeatMode == Player.REPEAT_MODE_ALL && connected.mediaItemCount > 0) {
            connected.seekTo(0, 0L)
            connected.play()
        }
    }

    fun previous() {
        val connected = controller ?: return
        if (connected.currentPosition > 3_000L) {
            connected.seekTo(0L)
        } else if (connected.hasPreviousMediaItem()) {
            connected.seekToPreviousMediaItem()
        } else {
            connected.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val connected = controller ?: return
        connected.shuffleModeEnabled = !connected.shuffleModeEnabled
        refresh(connected)
    }

    fun cycleRepeatMode() {
        val connected = controller ?: return
        connected.repeatMode = when (connected.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        refresh(connected)
    }

    private fun SongRecord.toMediaItem(): MediaItem {
        val extras = Bundle().apply { putLong(PlaybackService.EXTRA_DURATION_MS, durationMs) }
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setExtras(extras)
                    .build()
            )
            .build()
    }

    override fun onCleared() {
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onCleared()
    }
}
