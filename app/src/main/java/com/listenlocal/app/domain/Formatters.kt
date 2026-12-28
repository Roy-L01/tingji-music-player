package com.listenlocal.app.domain

import java.util.Locale
import kotlin.math.roundToInt

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0 分钟"
    if (ms < 60_000L) return "${(ms / 1000L).coerceAtLeast(1L)} 秒"
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "$hours 小时 $minutes 分钟"
        hours > 0L -> "$hours 小时"
        else -> "$minutes 分钟"
    }
}

fun formatCompactDuration(ms: Long): String {
    if (ms <= 0L) return "0 分钟"
    if (ms < 60_000L) return "${(ms / 1000L).coerceAtLeast(1L)} 秒"
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "${hours} 小时 ${minutes} 分" else "${minutes} 分钟"
}

fun formatTrackDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    return String.format(Locale.US, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}

fun minutesLabel(ms: Long): String {
    if (ms <= 0L) return "0"
    if (ms < 60_000L) return "<1"
    return (ms / 60_000.0).roundToInt().toString()
}

/**
 * Summary duration used by every headline card, yearly report and exported poster.
 * Rounding once here keeps "today" and "this year" from showing different minute counts
 * for the same sessions (e.g. 1m51s is consistently shown as 2 分钟).
 */
fun formatRoundedDuration(ms: Long): String {
    if (ms <= 0L) return "0 分钟"
    if (ms < 60_000L) return "<1 分钟"
    val totalMinutes = (ms / 60_000.0).roundToInt()
    if (totalMinutes < 60) return "$totalMinutes 分钟"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (minutes == 0) "$hours 小时" else "$hours 小时 $minutes 分钟"
}
