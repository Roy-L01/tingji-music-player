package com.listenlocal.app.widget

import android.content.Context
import androidx.media3.common.Player
import com.listenlocal.app.R

/** Persists the last visible player state so AppWidget hosts can render without binding. */
object WidgetStateStore {
    private const val PREFS = "music_widget_state"
    private const val KEY_SONG_ID = "song_id"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_URI = "media_uri"
    private const val KEY_IS_PLAYING = "is_playing"

    data class WidgetState(
        val songId: Long?,
        val title: String,
        val artist: String,
        val mediaUri: String?,
        val isPlaying: Boolean,
    )

    fun read(context: Context): WidgetState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val songId = if (prefs.contains(KEY_SONG_ID)) prefs.getLong(KEY_SONG_ID, 0L) else null
        return WidgetState(
            songId = songId,
            title = prefs.getString(KEY_TITLE, null) ?: context.getString(R.string.app_name),
            artist = prefs.getString(KEY_ARTIST, null) ?: context.getString(R.string.widget_empty),
            mediaUri = prefs.getString(KEY_URI, null),
            isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false),
        )
    }

    fun saveFromPlayer(context: Context, player: Player) {
        val item = player.currentMediaItem ?: return
        val metadata = item.mediaMetadata
        save(
            context = context,
            songId = item.mediaId.toLongOrNull(),
            title = metadata.title?.toString()?.ifBlank { null } ?: context.getString(R.string.unknown_title),
            artist = metadata.artist?.toString()?.ifBlank { null } ?: context.getString(R.string.unknown_artist),
            mediaUri = item.localConfiguration?.uri?.toString(),
            isPlaying = player.isPlaying,
        )
    }

    private fun save(
        context: Context,
        songId: Long?,
        title: String,
        artist: String,
        mediaUri: String?,
        isPlaying: Boolean,
    ) {
        val appContext = context.applicationContext
        val current = read(appContext)
        if (current.songId == songId &&
            current.title == title &&
            current.artist == artist &&
            current.mediaUri == mediaUri &&
            current.isPlaying == isPlaying
        ) {
            return
        }
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putBoolean(KEY_IS_PLAYING, isPlaying)
        if (songId == null) editor.remove(KEY_SONG_ID) else editor.putLong(KEY_SONG_ID, songId)
        if (mediaUri == null) editor.remove(KEY_URI) else editor.putString(KEY_URI, mediaUri)
        editor.apply()
        MusicWidgetProvider.refreshAll(appContext)
    }
}
