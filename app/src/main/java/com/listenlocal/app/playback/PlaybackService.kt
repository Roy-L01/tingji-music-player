package com.listenlocal.app.playback

import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.listenlocal.app.data.AppDatabase
import com.listenlocal.app.data.AppPreferences
import com.listenlocal.app.data.ArtworkRepository
import com.listenlocal.app.data.ListenDao
import com.listenlocal.app.data.ListenEvent
import com.listenlocal.app.data.LyricsRepository
import com.listenlocal.app.data.LyricsResult
import com.listenlocal.app.domain.LrcDocument
import com.listenlocal.app.widget.MusicWidgetProvider
import com.listenlocal.app.widget.WidgetStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * Hosts ExoPlayer and the media notification. Listening time is measured only while
 * ExoPlayer reports isPlaying == true, and is flushed to Room every few seconds.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var dao: ListenDao
    private var ticker: Job? = null

    private var activeSongId: Long? = null
    private var activeEventId: Long? = null
    private var activeStartedAt: Long = 0L
    private var accumulatedMs: Long = 0L
    private var lastFlushMs: Long = 0L
    private var lastTickRealtime: Long = 0L
    private var lastKnownPosition: Long = 0L
    private var lastKnownDuration: Long = 0L
    private var completedFlag: Boolean = false
    private var lyricsOverlay: FloatingLyricsOverlay? = null
    private var lyricsSongId: Long? = null
    private var lyricsSongUri: String? = null
    private var lyricsDocument: LrcDocument? = null
    private var lyricsNeedsPermission: Boolean = false

    override fun onCreate() {
        super.onCreate()
        dao = AppDatabase.get(applicationContext).listenDao()
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(attributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        setMediaNotificationProvider(DefaultMediaNotificationProvider.Builder(this).build())
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val autoAdvance = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
                val previousNearEnd = lastKnownDuration > 0L &&
                    lastKnownPosition >= lastKnownDuration - 2_000L
                serviceScope.launch {
                    // AUTO means the previous track ended naturally. Manual skip is not "completed".
                    finalizeActive(completed = autoAdvance && previousNearEnd)
                    resetForItem(mediaItem)
                }
                WidgetStateStore.saveFromPlayer(applicationContext, player)
                val widgetSongId = mediaItem?.mediaId?.toLongOrNull()
                val widgetUri = mediaItem?.localConfiguration?.uri?.toString()
                if (widgetSongId != null && widgetUri != null) {
                    serviceScope.launch {
                        ArtworkRepository.load(applicationContext, widgetSongId, widgetUri)
                        MusicWidgetProvider.refreshAll(applicationContext)
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                lastTickRealtime = if (isPlaying) SystemClock.elapsedRealtime() else 0L
                WidgetStateStore.saveFromPlayer(applicationContext, player)
                if (floatingLyricsEnabled()) {
                    if (isPlaying) showFloatingLyrics() else hideFloatingLyrics()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    serviceScope.launch {
                        finalizeActive(completed = true)
                        resetCounters(null)
                    }
                }
            }
        })
        mediaSession = MediaSession.Builder(this, player).build()
        ticker = serviceScope.launch {
            while (isActive) {
                delay(TICK_MS)
                tick()
            }
        }
        if (floatingLyricsEnabled() && player.isPlaying) {
            showFloatingLyrics()
        }
    }

    private suspend fun tick() {
        updateFloatingLyrics()
        if (!player.isPlaying) {
            lastTickRealtime = 0L
            return
        }
        val item = player.currentMediaItem ?: return
        val songId = item.mediaId.toLongOrNull() ?: return
        if (songId != activeSongId) {
            finalizeActive(completed = false)
            resetForItem(item)
        }
        val now = SystemClock.elapsedRealtime()
        if (lastTickRealtime == 0L) lastTickRealtime = now
        val delta = (now - lastTickRealtime).coerceIn(0L, MAX_TICK_DELTA_MS)
        lastTickRealtime = now
        accumulatedMs += delta
        lastKnownPosition = player.currentPosition.coerceAtLeast(0L)
        val duration = player.duration
        if (duration != C.TIME_UNSET && duration > 0L) lastKnownDuration = duration

        if (activeEventId == null && accumulatedMs > 0L) {
            val metadata = item.mediaMetadata
            val declaredDuration = metadata.extras?.getLong(EXTRA_DURATION_MS, 0L) ?: 0L
            activeStartedAt = System.currentTimeMillis() - accumulatedMs
            activeEventId = dao.insertEvent(
                ListenEvent(
                    songId = songId,
                    title = metadata.title?.toString().orEmpty().ifBlank { "未知曲目" },
                    artist = metadata.artist?.toString().orEmpty().ifBlank { "未知艺术家" },
                    album = metadata.albumTitle?.toString().orEmpty().ifBlank { "未知专辑" },
                    durationMs = if (lastKnownDuration > 0L) lastKnownDuration else declaredDuration,
                    startedAt = activeStartedAt,
                    listenedMs = accumulatedMs,
                    completed = false,
                )
            )
            lastFlushMs = accumulatedMs
        } else {
            val id = activeEventId
            if (id != null && (accumulatedMs - lastFlushMs >= FLUSH_EVERY_MS || completedFlag)) {
                dao.updateEvent(id, accumulatedMs, completedFlag)
                lastFlushMs = accumulatedMs
            }
        }
        if (player.playbackState == Player.STATE_ENDED) {
            finalizeActive(completed = true)
            resetCounters(null)
        }
    }

    private fun showFloatingLyrics() {
        if (!Settings.canDrawOverlays(this)) return
        val overlay = lyricsOverlay ?: FloatingLyricsOverlay(this).also { lyricsOverlay = it }
        if (!overlay.show()) {
            lyricsOverlay = null
            return
        }
        serviceScope.launch { updateFloatingLyrics() }
    }

    private fun hideFloatingLyrics() {
        lyricsOverlay?.hide()
        lyricsOverlay = null
        lyricsSongId = null
        lyricsSongUri = null
        lyricsDocument = null
        lyricsNeedsPermission = false
    }

    private suspend fun updateFloatingLyrics() {
        val overlay = lyricsOverlay ?: return
        val item = player.currentMediaItem
        if (item == null) {
            overlay.update("听迹 · 暂无播放")
            return
        }
        val metadata = item.mediaMetadata
        val title = metadata.title?.toString().orEmpty().ifBlank { "未知曲目" }
        val artist = metadata.artist?.toString().orEmpty().ifBlank { "未知艺术家" }
        val songId = item.mediaId.toLongOrNull()
        val songUri = item.localConfiguration?.uri?.toString()
        if (songId == null) {
            overlay.update("♪ $title — $artist")
            return
        }
        val mayRetryPermission = lyricsNeedsPermission && LyricsRepository.hasFileAccess(applicationContext)
        if (songId != lyricsSongId || songUri != lyricsSongUri || mayRetryPermission) {
            lyricsSongId = songId
            lyricsSongUri = songUri
            when (val result = LyricsRepository.load(applicationContext, songId, songUri)) {
                is LyricsResult.Found -> {
                    lyricsDocument = result.document
                    lyricsNeedsPermission = false
                }
                LyricsResult.NeedsPermission -> {
                    lyricsDocument = null
                    lyricsNeedsPermission = true
                }
                LyricsResult.NotFound -> {
                    lyricsDocument = null
                    lyricsNeedsPermission = false
                }
            }
        }
        val document = lyricsDocument
        val text = when {
            document == null -> if (lyricsNeedsPermission) {
                "需在听迹内授权 LRC 歌词"
            } else {
                "♪ $title — $artist"
            }
            document.lines.isEmpty() -> "♪ $title — $artist"
            document.synced -> {
                val index = document.currentLineIndex(player.currentPosition)
                if (index >= 0) document.lines[index].text.trim().ifBlank { "♪" }
                else "♪ $title — $artist"
            }
            else -> document.lines.firstOrNull { it.text.isNotBlank() }?.text?.trim()
                ?: "♪ $title — $artist"
        }
        overlay.update(text)
    }

    /** Finalizes the active event; onDestroy calls this directly outside serviceScope. */
    private suspend fun finalizeActive(completed: Boolean) {
        val id = activeEventId ?: return
        val finalCompleted = completed || completedFlag
        completedFlag = finalCompleted
        activeEventId = null
        dao.updateEvent(id, accumulatedMs, finalCompleted)
    }

    private fun resetForItem(item: MediaItem?) {
        if (item == null) {
            resetCounters(null)
            return
        }
        val declaredDuration = item.mediaMetadata.extras?.getLong(EXTRA_DURATION_MS, 0L) ?: 0L
        resetCounters(item.mediaId.toLongOrNull(), declaredDuration)
    }

    private fun resetCounters(songId: Long?, initialDuration: Long = 0L) {
        activeSongId = songId
        activeEventId = null
        activeStartedAt = 0L
        accumulatedMs = 0L
        lastFlushMs = 0L
        lastTickRealtime = 0L
        lastKnownPosition = 0L
        lastKnownDuration = initialDuration
        completedFlag = false
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SET_FLOATING_LYRICS) {
            if (intent.getBooleanExtra(EXTRA_FLOATING_LYRICS_ENABLED, false) && player.isPlaying) {
                showFloatingLyrics()
            } else {
                hideFloatingLyrics()
            }
            return START_STICKY
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun floatingLyricsEnabled(): Boolean = getSharedPreferences(
        AppPreferences.PREFS_NAME,
        MODE_PRIVATE,
    ).getBoolean(AppPreferences.KEY_FLOATING_LYRICS, false)

    override fun onDestroy() {
        ticker?.cancel()
        val id = activeEventId
        if (id != null) {
            runBlocking {
                withContext(NonCancellable + Dispatchers.IO) {
                    dao.updateEvent(id, accumulatedMs, completedFlag)
                }
            }
        }
        activeEventId = null
        lyricsOverlay?.hide()
        lyricsOverlay = null
        serviceScope.cancel()
        mediaSession.release()
        player.release()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_DURATION_MS = "com.listenlocal.app.extra.DURATION_MS"
        const val ACTION_SET_FLOATING_LYRICS = "com.listenlocal.app.action.SET_FLOATING_LYRICS"
        const val EXTRA_FLOATING_LYRICS_ENABLED = "com.listenlocal.app.extra.FLOATING_LYRICS_ENABLED"
        private const val TICK_MS = 500L
        private const val FLUSH_EVERY_MS = 2_500L
        private const val MAX_TICK_DELTA_MS = 1_500L
    }
}
