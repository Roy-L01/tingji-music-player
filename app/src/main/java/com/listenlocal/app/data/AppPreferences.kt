package com.listenlocal.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("listen_prefs", Context.MODE_PRIVATE)
    private val _dailyGoalMinutes = MutableStateFlow(prefs.getInt(KEY_DAILY_GOAL, DEFAULT_GOAL).coerceIn(MIN_GOAL, MAX_GOAL))
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    fun setDailyGoalMinutes(minutes: Int) {
        val value = minutes.coerceIn(MIN_GOAL, MAX_GOAL)
        prefs.edit().putInt(KEY_DAILY_GOAL, value).apply()
        _dailyGoalMinutes.value = value
    }

    companion object {
        const val DEFAULT_GOAL = 30
        const val MIN_GOAL = 5
        const val MAX_GOAL = 600
        private const val KEY_DAILY_GOAL = "daily_goal_minutes"
    }
}
