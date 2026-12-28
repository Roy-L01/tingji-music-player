package com.listenlocal.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ThemePalette {
    SYSTEM,
    AMBER,
    MINT,
    OCEAN,
    SAKURA,
    VIOLET,
}

enum class SongSort {
    TITLE,
    ARTIST,
    PLAY_COUNT,
}

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _dailyGoalMinutes = MutableStateFlow(prefs.getInt(KEY_DAILY_GOAL, DEFAULT_GOAL).coerceIn(MIN_GOAL, MAX_GOAL))
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    private val _themeMode = MutableStateFlow(
        prefs.getString(KEY_THEME_MODE, null)
            ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
            ?: ThemeMode.SYSTEM,
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _themePalette = MutableStateFlow(
        prefs.getString(KEY_THEME_PALETTE, null)
            ?.let { stored -> ThemePalette.entries.firstOrNull { it.name == stored } }
            ?: ThemePalette.SYSTEM,
    )
    val themePalette: StateFlow<ThemePalette> = _themePalette.asStateFlow()

    private val _songSort = MutableStateFlow(
        prefs.getString(KEY_SONG_SORT, null)
            ?.let { stored -> SongSort.entries.firstOrNull { it.name == stored } }
            ?: SongSort.TITLE,
    )
    val songSort: StateFlow<SongSort> = _songSort.asStateFlow()

    private val _floatingLyricsEnabled = MutableStateFlow(prefs.getBoolean(KEY_FLOATING_LYRICS, false))
    val floatingLyricsEnabled: StateFlow<Boolean> = _floatingLyricsEnabled.asStateFlow()

    fun setDailyGoalMinutes(minutes: Int) {
        val value = minutes.coerceIn(MIN_GOAL, MAX_GOAL)
        prefs.edit().putInt(KEY_DAILY_GOAL, value).apply()
        _dailyGoalMinutes.value = value
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setThemePalette(palette: ThemePalette) {
        prefs.edit().putString(KEY_THEME_PALETTE, palette.name).apply()
        _themePalette.value = palette
    }

    fun setSongSort(sort: SongSort) {
        prefs.edit().putString(KEY_SONG_SORT, sort.name).apply()
        _songSort.value = sort
    }

    fun setFloatingLyricsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FLOATING_LYRICS, enabled).apply()
        _floatingLyricsEnabled.value = enabled
    }

    companion object {
        const val PREFS_NAME = "listen_prefs"
        const val KEY_FLOATING_LYRICS = "floating_lyrics_enabled"
        const val DEFAULT_GOAL = 30
        const val MIN_GOAL = 5
        const val MAX_GOAL = 600
        private const val KEY_DAILY_GOAL = "daily_goal_minutes"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_SONG_SORT = "song_sort"
    }
}
