package com.listenlocal.app.domain

import com.listenlocal.app.data.ListenEvent
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    @Test
    fun encodeAndDecode_roundTripWithChineseAndBlankMetadata() {
        val payload = BackupPayload(
            schema = BackupCodec.SCHEMA_VERSION,
            exportedAt = 1_767_196_800_000L,
            dailyGoalMinutes = 45,
            events = listOf(
                ListenEvent(
                    songId = 42L,
                    title = "流星雨 · Live",
                    artist = "阿青 / 小满",
                    album = "夏夜",
                    durationMs = 245_000L,
                    startedAt = 1_767_000_000_000L,
                    listenedMs = 123_456L,
                    completed = true,
                ),
                ListenEvent(
                    songId = 7L,
                    title = "   ",
                    artist = "",
                    album = " ",
                    durationMs = 0L,
                    startedAt = 1_767_000_100_000L,
                    listenedMs = 5_000L,
                    completed = false,
                ),
            ),
        )

        val encoded = BackupCodec.encode(payload)
        val decoded = BackupCodec.decode(encoded)

        assertTrue(encoded.contains("\"schema\": 1"))
        assertEquals(1, decoded.schema)
        assertEquals(payload.exportedAt, decoded.exportedAt)
        assertEquals(45, decoded.dailyGoalMinutes)
        assertEquals(2, decoded.events.size)
        assertEquals(0L, decoded.events[0].id)
        assertEquals("流星雨 · Live", decoded.events[0].title)
        assertEquals("阿青 / 小满", decoded.events[0].artist)
        assertEquals("夏夜", decoded.events[0].album)
        assertEquals(42L, decoded.events[0].songId)
        assertEquals(245_000L, decoded.events[0].durationMs)
        assertEquals(123_456L, decoded.events[0].listenedMs)
        assertTrue(decoded.events[0].completed)
        assertEquals("未知曲目", decoded.events[1].title)
        assertEquals("未知艺术家", decoded.events[1].artist)
        assertEquals("未知专辑", decoded.events[1].album)
        assertFalse(decoded.events[1].completed)
    }

    @Test
    fun decode_clampsGoalAndTruncatesLongMetadata() {
        val title = "曲".repeat(350)
        val artist = "人".repeat(250)
        val album = "专".repeat(250)
        val root = validRoot().put("dailyGoalMinutes", 9_999)
        root.getJSONArray("events").put(
            JSONObject()
                .put("songId", 1)
                .put("title", title)
                .put("artist", artist)
                .put("album", album)
                .put("durationMs", 0)
                .put("startedAt", 1_767_000_000_000L)
                .put("listenedMs", 0)
                .put("completed", false),
        )

        val decoded = BackupCodec.decode(root.toString())
        assertEquals(600, decoded.dailyGoalMinutes)
        assertEquals(300, decoded.events.single().title.length)
        assertEquals(200, decoded.events.single().artist.length)
        assertEquals(200, decoded.events.single().album.length)

        assertEquals(5, BackupCodec.decode(validRoot().put("dailyGoalMinutes", -1).toString()).dailyGoalMinutes)
        assertEquals(30, BackupCodec.decode(validRoot().toString()).dailyGoalMinutes)
    }

    @Test
    fun decode_rejectsMalformedOrOutOfRangeBackups() {
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("") }
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("{not json") }
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("{}") }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(JSONObject().put("schema", 2).put("events", JSONArray()).toString())
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(JSONObject().put("schema", 1).put("events", JSONObject()).toString())
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(JSONObject().put("schema", 1).put("events", JSONArray().put("bad")).toString())
        }

        val invalidEvents = listOf(
            eventJson("songId", -1L),
            eventJson("startedAt", 0L),
            eventJson("startedAt", Long.MAX_VALUE),
            eventJson("listenedMs", -1L),
            eventJson("listenedMs", 86_400_001L),
            eventJson("durationMs", -1L),
            eventJson("durationMs", 604_800_001L),
        )
        invalidEvents.forEach { item ->
            val root = validRoot()
            root.put("events", JSONArray().put(item))
            assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(root.toString()) }
        }
    }

    @Test
    fun decode_rejectsTooManyEvents() {
        val events = JSONArray()
        repeat(100_001) { events.put(JSONObject()) }
        val root = JSONObject().put("schema", 1).put("events", events)

        val error = assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(root.toString())
        }
        assertTrue(error.message.orEmpty().contains("上限"))
    }

    private fun validRoot() = JSONObject()
        .put("schema", BackupCodec.SCHEMA_VERSION)
        .put("exportedAt", 1_767_000_000_000L)
        .put("days", 0)
        .put("events", JSONArray())

    private fun eventJson(field: String, value: Long): JSONObject {
        val item = JSONObject()
            .put("songId", 1L)
            .put("durationMs", 180_000L)
            .put("startedAt", 1_767_000_000_000L)
            .put("listenedMs", 60_000L)
            .put("completed", false)
        item.put(field, value)
        return item
    }
}
