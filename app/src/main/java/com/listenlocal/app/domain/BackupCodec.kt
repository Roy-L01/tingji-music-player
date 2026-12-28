package com.listenlocal.app.domain

import com.listenlocal.app.data.AppPreferences
import com.listenlocal.app.data.ListenEvent
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class BackupPayload(
    val schema: Int,
    val exportedAt: Long,
    val dailyGoalMinutes: Int,
    val events: List<ListenEvent>,
)

object BackupCodec {
    const val SCHEMA_VERSION = 1
    private const val MAX_EVENTS = 100_000
    private const val MIN_TIMESTAMP = 946_684_800_000L // 2000-01-01 UTC
    private const val MAX_SINGLE_SESSION_MS = 86_400_000L

    fun encode(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("schema", SCHEMA_VERSION)
        root.put("exportedAt", payload.exportedAt)
        root.put("dailyGoalMinutes", payload.dailyGoalMinutes)
        val events = JSONArray()
        payload.events.forEach { event ->
            events.put(
                JSONObject().apply {
                    put("songId", event.songId)
                    put("title", event.title)
                    put("artist", event.artist)
                    put("album", event.album)
                    put("durationMs", event.durationMs)
                    put("startedAt", event.startedAt)
                    put("listenedMs", event.listenedMs)
                    put("completed", event.completed)
                }
            )
        }
        root.put("events", events)
        return root.toString(2)
    }

    fun decode(text: String): BackupPayload {
        if (text.isBlank()) throw IllegalArgumentException("备份文件为空")
        val root = try {
            JSONObject(text)
        } catch (_: JSONException) {
            throw IllegalArgumentException("不是有效的备份文件")
        }
        val schema = root.optInt("schema", -1)
        require(schema == SCHEMA_VERSION) { "不支持的备份版本：$schema" }
        val array = root.optJSONArray("events") ?: throw IllegalArgumentException("备份缺少聆听记录")
        require(array.length() <= MAX_EVENTS) { "备份记录数量超过上限" }
        val upperBound = System.currentTimeMillis() + 86_400_000L
        val events = ArrayList<ListenEvent>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: throw IllegalArgumentException("第 ${index + 1} 条记录格式错误")
            val songId = item.optLong("songId", -1L)
            val startedAt = item.optLong("startedAt", -1L)
            val listenedMs = item.optLong("listenedMs", -1L)
            val durationMs = item.optLong("durationMs", 0L)
            val completed = item.optBoolean("completed", false)
            require(songId >= 0) { "第 ${index + 1} 条记录的歌曲标识无效" }
            require(startedAt in MIN_TIMESTAMP..upperBound) { "第 ${index + 1} 条记录的时间无效" }
            require(listenedMs in 0..MAX_SINGLE_SESSION_MS) { "第 ${index + 1} 条记录的时长无效" }
            require(durationMs in 0..604_800_000L) { "第 ${index + 1} 条记录的歌曲时长无效" }
            events += ListenEvent(
                id = 0L,
                songId = songId,
                title = item.stringOrEmpty("title").clean(300, "未知曲目"),
                artist = item.stringOrEmpty("artist").clean(200, "未知艺术家"),
                album = item.stringOrEmpty("album").clean(200, "未知专辑"),
                durationMs = durationMs,
                startedAt = startedAt,
                listenedMs = listenedMs,
                completed = completed,
            )
        }
        return BackupPayload(
            schema = schema,
            exportedAt = root.optLong("exportedAt", 0L),
            dailyGoalMinutes = root.optInt("dailyGoalMinutes", AppPreferences.DEFAULT_GOAL)
                .coerceIn(AppPreferences.MIN_GOAL, AppPreferences.MAX_GOAL),
            events = events,
        )
    }

    private fun JSONObject.stringOrEmpty(key: String): String =
        if (isNull(key)) "" else optString(key, "")

    private fun String.clean(maxLength: Int, fallback: String): String {
        val value = trim().take(maxLength)
        return value.ifBlank { fallback }
    }
}
