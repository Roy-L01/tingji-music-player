package com.listenlocal.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.listenlocal.app.MainActivity
import com.listenlocal.app.R
import com.listenlocal.app.data.ArtworkRepository
import com.listenlocal.app.playback.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Home-screen controls: cover, current track and previous / play-pause / next. */
class MusicWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        val appContext = context.applicationContext
        render(appContext, appWidgetManager, appWidgetIds)
        val state = WidgetStateStore.read(appContext)
        val songId = state.songId
        val uri = state.mediaUri
        if (songId != null && !uri.isNullOrBlank() && ArtworkRepository.cachedFile(appContext, songId) == null) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    ArtworkRepository.load(appContext, songId, uri)
                    withContext(Dispatchers.Main) { refreshAll(appContext) }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action !in WIDGET_ACTIONS) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        dispatchMediaCommand(appContext, action) { pendingResult.finish() }
    }

    private fun dispatchMediaCommand(context: Context, action: String, onFinished: () -> Unit) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                try {
                    val controller = future.get()
                    try {
                        if (controller.currentMediaItem != null) {
                            when (action) {
                                ACTION_TOGGLE -> if (controller.isPlaying) {
                                    controller.pause()
                                } else {
                                    if (controller.playbackState == Player.STATE_ENDED) controller.seekTo(0L)
                                    controller.prepare()
                                    controller.play()
                                }
                                ACTION_NEXT -> {
                                    if (controller.hasNextMediaItem()) {
                                        controller.seekToNextMediaItem()
                                    } else {
                                        controller.seekTo(0L)
                                    }
                                }
                                ACTION_PREV -> {
                                    if (controller.currentPosition > RESTART_THRESHOLD_MS) {
                                        controller.seekTo(0L)
                                    } else if (controller.hasPreviousMediaItem()) {
                                        controller.seekToPreviousMediaItem()
                                    } else {
                                        controller.seekTo(0L)
                                    }
                                }
                            }
                        }
                    } finally {
                        controller.release()
                    }
                } catch (_: Exception) {
                    // The session may not exist if playback has not started yet.
                } finally {
                    onFinished()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    companion object {
        const val ACTION_TOGGLE = "com.listenlocal.app.widget.TOGGLE"
        const val ACTION_NEXT = "com.listenlocal.app.widget.NEXT"
        const val ACTION_PREV = "com.listenlocal.app.widget.PREV"
        private const val RESTART_THRESHOLD_MS = 3_000L
        private val WIDGET_ACTIONS = setOf(ACTION_TOGGLE, ACTION_NEXT, ACTION_PREV)

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, MusicWidgetProvider::class.java))
            if (ids.isNotEmpty()) render(appContext, manager, ids)
        }

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val state = WidgetStateStore.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_music)
            views.setTextViewText(R.id.widget_title, state.title)
            views.setTextViewText(R.id.widget_artist, state.artist)
            views.setImageViewResource(
                R.id.widget_toggle,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )
            views.setContentDescription(
                R.id.widget_toggle,
                context.getString(if (state.isPlaying) R.string.widget_pause else R.string.widget_play),
            )
            val cover = state.songId?.let { ArtworkRepository.loadCachedBitmap(context, it) }
            if (cover != null) {
                views.setImageViewBitmap(R.id.widget_cover, cover)
            } else {
                views.setImageViewResource(R.id.widget_cover, R.drawable.ic_widget_music)
            }
            val root = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, root)
            views.setOnClickPendingIntent(R.id.widget_prev, actionIntent(context, ACTION_PREV))
            views.setOnClickPendingIntent(R.id.widget_toggle, actionIntent(context, ACTION_TOGGLE))
            views.setOnClickPendingIntent(R.id.widget_next, actionIntent(context, ACTION_NEXT))
            manager.updateAppWidget(ids, views)
        }

        private fun actionIntent(context: Context, action: String): PendingIntent {
            val intent = Intent(context, MusicWidgetProvider::class.java).setAction(action)
            return PendingIntent.getBroadcast(
                context,
                action.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
