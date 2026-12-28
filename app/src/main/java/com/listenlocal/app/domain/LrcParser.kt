package com.listenlocal.app.domain

data class LrcLine(
    val timeMs: Long,
    val text: String,
)

data class LrcDocument(
    val lines: List<LrcLine>,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val synced: Boolean = true,
) {
    /** Index of the last line whose timestamp is at or before [positionMs], or -1. */
    fun currentLineIndex(positionMs: Long): Int {
        if (!synced || lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }
}

object LrcParser {
    private val timeTag = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
    private val metadataTag = Regex("^\\[(ti|ar|al|by|offset):(.*)]$", RegexOption.IGNORE_CASE)
    private val wordTimeTag = Regex("<\\d{1,3}:\\d{1,2}(?:[.:]\\d{1,3})?>")

    fun parse(raw: String): LrcDocument {
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var offsetMs = 0L
        val timed = mutableListOf<Pair<Long, String>>()
        val plain = mutableListOf<String>()

        raw.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            val metadata = metadataTag.matchEntire(line)
            if (metadata != null) {
                val key = metadata.groupValues[1].lowercase()
                val value = metadata.groupValues[2].trim()
                when (key) {
                    "ti" -> title = value.ifBlank { null }
                    "ar" -> artist = value.ifBlank { null }
                    "al" -> album = value.ifBlank { null }
                    "offset" -> offsetMs = value.toLongOrNull() ?: 0L
                }
                return@forEach
            }

            val tags = timeTag.findAll(line).toList()
            if (tags.isEmpty()) {
                plain += line
                return@forEach
            }
            val text = wordTimeTag.replace(timeTag.replace(line, ""), "").trim()
            if (text.isBlank()) return@forEach
            tags.forEach { tag ->
                val minutes = tag.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = tag.groupValues[2].toLongOrNull() ?: return@forEach
                val fraction = tag.groupValues[3]
                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> (fraction.toLongOrNull() ?: 0L) * 100L
                    2 -> (fraction.toLongOrNull() ?: 0L) * 10L
                    else -> fraction.take(3).toLongOrNull() ?: 0L
                }
                val time = minutes * 60_000L + seconds * 1_000L + millis
                timed += time to text
            }
        }

        if (timed.isEmpty()) {
            val text = plain.joinToString("\n").trim()
            return LrcDocument(
                lines = if (text.isEmpty()) emptyList() else listOf(LrcLine(0L, text)),
                title = title,
                artist = artist,
                album = album,
                synced = false,
            )
        }

        // Multiple tags with the same timestamp (e.g. original + translation) stay together.
        val lines = timed
            .map { (time, text) -> (time + offsetMs).coerceAtLeast(0L) to text }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
            .map { (time, texts) -> LrcLine(time, texts.distinct().joinToString("\n")) }

        return LrcDocument(
            lines = lines,
            title = title,
            artist = artist,
            album = album,
            synced = true,
        )
    }
}
