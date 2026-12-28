package com.listenlocal.app.domain

import com.listenlocal.app.data.ListenEvent
import com.listenlocal.app.data.SongRecord
import com.listenlocal.app.data.SongSort
import java.text.Collator
import java.util.Locale

/**
 * Pure sorting helpers for the local library.
 *
 * Chinese text is ordered by the JDK/Android zh-CN collator, which compares Han characters by
 * their Mandarin pinyin reading. English letters are compared case-insensitively; exact ties
 * fall back to artist, title, then the MediaStore id so the order never flickers between scans.
 */
object SongSorter {
    fun playCounts(events: List<ListenEvent>): Map<Long, Int> = events.asSequence()
        .filter { event ->
            event.listenedMs > 0L && (event.listenedMs >= StatsCalculator.MIN_PLAY_MS || event.completed)
        }
        .groupingBy { it.songId }
        .eachCount()

    fun sort(
        songs: List<SongRecord>,
        sort: SongSort,
        playCounts: Map<Long, Int> = emptyMap(),
    ): List<SongRecord> {
        val collator = Collator.getInstance(Locale.CHINA).apply {
            strength = Collator.PRIMARY
        }
        return when (sort) {
            SongSort.TITLE -> songs.sortedWith { first, second ->
                compareTitle(collator, first, second)
            }
            SongSort.ARTIST -> songs.sortedWith { first, second ->
                val byArtist = compareText(collator, first.artist, second.artist)
                if (byArtist != 0) byArtist else compareTitle(collator, first, second)
            }
            SongSort.PLAY_COUNT -> songs.sortedWith { first, second ->
                val firstPlays = playCounts[first.id] ?: 0
                val secondPlays = playCounts[second.id] ?: 0
                if (firstPlays != secondPlays) {
                    secondPlays.compareTo(firstPlays)
                } else {
                    compareTitle(collator, first, second)
                }
            }
        }
    }

    private fun compareTitle(collator: Collator, first: SongRecord, second: SongRecord): Int {
        val byTitle = compareText(collator, first.title, second.title)
        if (byTitle != 0) return byTitle
        val byArtist = compareText(collator, first.artist, second.artist)
        if (byArtist != 0) return byArtist
        return first.id.compareTo(second.id)
    }

    private fun compareText(collator: Collator, first: String, second: String): Int {
        val left = first.trim()
        val right = second.trim()
        return when {
            left.isEmpty() && right.isEmpty() -> 0
            left.isEmpty() -> 1
            right.isEmpty() -> -1
            else -> collator.compare(left, right)
        }
    }
}
