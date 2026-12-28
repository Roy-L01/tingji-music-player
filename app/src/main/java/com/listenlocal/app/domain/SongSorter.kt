package com.listenlocal.app.domain

import com.listenlocal.app.data.ListenEvent
import com.listenlocal.app.data.SongRecord
import com.listenlocal.app.data.SongSort
import net.sourceforge.pinyin4j.PinyinHelper
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType
import java.text.Collator
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure sorting helpers for the local library.
 *
 * Every title and artist gets one alphabetically comparable key: Han characters become their
 * Mandarin pinyin reading, Latin letters are case-folded, and diacritics/punctuation are ignored.
 * Sorting those mixed keys together puts "Adele", "陈奕迅", "Taylor Swift", "五月天" and
 * "周杰伦" in one true A–Z order instead of keeping Chinese and Latin names in separate groups.
 * Homophones fall back to the locale collator, then artist/title and MediaStore id so the
 * order never flickers between scans.
 */
object SongSorter {
    private data class SortKeys(val title: String, val artist: String)
    private const val MAX_KEY_CACHE_ENTRIES = 8192
    private val keyCache = ConcurrentHashMap<String, String>()

    private val pinyinFormat = HanyuPinyinOutputFormat().apply {
        caseType = HanyuPinyinCaseType.LOWERCASE
        toneType = HanyuPinyinToneType.WITHOUT_TONE
        vCharType = HanyuPinyinVCharType.WITH_V
    }

    fun playCounts(events: List<ListenEvent>): Map<Long, Int> = events.asSequence()
        .filter { event ->
            event.listenedMs > 0L && (event.listenedMs >= StatsCalculator.MIN_PLAY_MS || event.completed)
        }
        .groupingBy { it.songId }
        .eachCount()

    /** Case-insensitive search across title, artist and album; a blank query keeps the same list. */
    fun filter(songs: List<SongRecord>, query: String): List<SongRecord> {
        val needle = query.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) return songs
        return songs.filter { song ->
            song.title.lowercase(Locale.ROOT).contains(needle) ||
                song.artist.lowercase(Locale.ROOT).contains(needle) ||
                song.album.lowercase(Locale.ROOT).contains(needle)
        }
    }

    fun sort(
        songs: List<SongRecord>,
        sort: SongSort,
        playCounts: Map<Long, Int> = emptyMap(),
    ): List<SongRecord> {
        val collator = Collator.getInstance(Locale.CHINA).apply {
            strength = Collator.PRIMARY
        }
        val keys = songs.associate { song ->
            song.id to SortKeys(sortKey(song.title), sortKey(song.artist))
        }

        fun compareTitle(first: SongRecord, second: SongRecord): Int {
            val firstKeys = keys.getValue(first.id)
            val secondKeys = keys.getValue(second.id)
            val byTitle = compareKeys(firstKeys.title, secondKeys.title)
            if (byTitle != 0) return byTitle
            val byRawTitle = compareRaw(collator, first.title, second.title)
            if (byRawTitle != 0) return byRawTitle
            val byArtist = compareKeys(firstKeys.artist, secondKeys.artist)
            if (byArtist != 0) return byArtist
            val byRawArtist = compareRaw(collator, first.artist, second.artist)
            if (byRawArtist != 0) return byRawArtist
            return first.id.compareTo(second.id)
        }

        fun compareArtist(first: SongRecord, second: SongRecord): Int {
            val firstKeys = keys.getValue(first.id)
            val secondKeys = keys.getValue(second.id)
            val byArtist = compareKeys(firstKeys.artist, secondKeys.artist)
            if (byArtist != 0) return byArtist
            val byRawArtist = compareRaw(collator, first.artist, second.artist)
            if (byRawArtist != 0) return byRawArtist
            return compareTitle(first, second)
        }

        return when (sort) {
            SongSort.TITLE -> songs.sortedWith { first, second ->
                compareTitle(first, second)
            }
            SongSort.ARTIST -> songs.sortedWith { first, second ->
                compareArtist(first, second)
            }
            SongSort.PLAY_COUNT -> songs.sortedWith { first, second ->
                val firstPlays = playCounts[first.id] ?: 0
                val secondPlays = playCounts[second.id] ?: 0
                if (firstPlays != secondPlays) {
                    secondPlays.compareTo(firstPlays)
                } else {
                    compareTitle(first, second)
                }
            }
        }
    }

    /** Mixed Chinese/Latin sort key, e.g. "晴天" -> "qing tian", "Adele" -> "adele". */
    internal fun sortKey(text: String): String {
        keyCache[text]?.let { return it }
        val built = buildSortKey(text)
        if (keyCache.size >= MAX_KEY_CACHE_ENTRIES) keyCache.clear()
        keyCache[text] = built
        return built
    }

    private fun buildSortKey(text: String): String {
        val output = StringBuilder(text.length * 2)
        for (ch in Normalizer.normalize(text.trim(), Normalizer.Form.NFD)) {
            val reading = if (ch.code >= 0x3400) {
                runCatching { PinyinHelper.toHanyuPinyinStringArray(ch, pinyinFormat) }
                    .getOrNull()?.firstOrNull { it.isNotBlank() }
            } else {
                null
            }
            when {
                reading != null -> {
                    output.append(reading)
                    output.append(' ')
                }
                Character.getType(ch) == Character.NON_SPACING_MARK.toInt() -> Unit
                ch.isLetterOrDigit() -> output.append(ch.lowercaseChar())
                output.isNotEmpty() && output.last() != ' ' -> output.append(' ')
            }
        }
        return output.toString().trim().replace(Regex("\\s+"), " ")
    }

    private fun compareKeys(left: String, right: String): Int = when {
        left.isEmpty() && right.isEmpty() -> 0
        left.isEmpty() -> 1
        right.isEmpty() -> -1
        else -> left.compareTo(right)
    }

    private fun compareRaw(collator: Collator, first: String, second: String): Int {
        val left = first.trim()
        val right = second.trim()
        return when {
            left.isEmpty() && right.isEmpty() -> 0
            left.isEmpty() -> 1
            right.isEmpty() -> -1
            left == right -> 0
            else -> collator.compare(left, right)
        }
    }
}
