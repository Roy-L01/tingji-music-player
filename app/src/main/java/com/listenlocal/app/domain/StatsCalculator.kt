package com.listenlocal.app.domain

import com.listenlocal.app.data.ListenEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class TopSong(
    val songId: Long,
    val title: String,
    val artist: String,
    val listenedMs: Long,
    val plays: Int,
)

data class TopArtist(
    val name: String,
    val listenedMs: Long,
    val plays: Int,
)

data class YearStats(
    val year: Int,
    val totalMs: Long,
    val playCount: Int,
    val uniqueSongs: Int,
    val activeDays: Int,
    val longestStreak: Int,
    val monthlyMs: List<Long>,
    val dailyMs: Map<LocalDate, Long>,
    val topSongs: List<TopSong>,
    val topArtists: List<TopArtist>,
)

data class ListeningTotals(
    val todayMs: Long,
    val yearMs: Long,
)

object StatsCalculator {
    const val MIN_PLAY_MS = 30_000L

    fun calculate(
        events: List<ListenEvent>,
        year: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): YearStats {
        val inYear = events.filter { event ->
            event.listenedMs > 0 && dateOf(event.startedAt, zone).year == year
        }
        val monthly = LongArray(12)
        val daily = mutableMapOf<LocalDate, Long>()
        val songTotals = mutableMapOf<Long, SongAccumulator>()
        val artistTotals = mutableMapOf<String, ArtistAccumulator>()
        var playCount = 0

        for (event in inYear) {
            val date = dateOf(event.startedAt, zone)
            monthly[date.monthValue - 1] += event.listenedMs
            daily[date] = (daily[date] ?: 0L) + event.listenedMs

            val qualified = event.listenedMs >= MIN_PLAY_MS || event.completed
            if (qualified) playCount++

            val song = songTotals.getOrPut(event.songId) {
                SongAccumulator(event.title, event.artist)
            }
            song.title = event.title
            song.artist = event.artist
            song.listenedMs += event.listenedMs
            if (qualified) song.plays++

            val artistName = event.artist.ifBlank { "未知艺术家" }
            val artist = artistTotals.getOrPut(artistName) { ArtistAccumulator() }
            artist.listenedMs += event.listenedMs
            if (qualified) artist.plays++
        }

        val topSongs = songTotals.map { (songId, acc) ->
            TopSong(songId, acc.title, acc.artist, acc.listenedMs, acc.plays)
        }.sortedWith(compareByDescending<TopSong> { it.listenedMs }.thenByDescending { it.plays })
            .take(5)

        val topArtists = artistTotals.map { (name, acc) ->
            TopArtist(name, acc.listenedMs, acc.plays)
        }.sortedWith(compareByDescending<TopArtist> { it.listenedMs }.thenByDescending { it.plays })
            .take(5)

        return YearStats(
            year = year,
            totalMs = inYear.sumOf { it.listenedMs },
            playCount = playCount,
            uniqueSongs = inYear.map { it.songId }.distinct().size,
            activeDays = daily.size,
            longestStreak = longestStreak(daily.keys),
            monthlyMs = monthly.toList(),
            dailyMs = daily,
            topSongs = topSongs,
            topArtists = topArtists,
        )
    }

    fun listenedOn(
        events: List<ListenEvent>,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long = events.sumOf { event ->
        if (event.listenedMs > 0 && dateOf(event.startedAt, zone) == date) event.listenedMs else 0L
    }

    /** Lightweight totals for the library header; avoids building the whole annual report on every tick. */
    fun listeningTotals(
        events: List<ListenEvent>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): ListeningTotals {
        var todayMs = 0L
        var yearMs = 0L
        for (event in events) {
            if (event.listenedMs <= 0L) continue
            val date = dateOf(event.startedAt, zone)
            if (date.year == today.year) {
                yearMs += event.listenedMs
                if (date == today) todayMs += event.listenedMs
            }
        }
        return ListeningTotals(todayMs = todayMs, yearMs = yearMs)
    }

    fun lastDays(
        events: List<ListenEvent>,
        endDate: LocalDate,
        days: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Pair<LocalDate, Long>> {
        val start = endDate.minusDays((days - 1).toLong())
        val totals = mutableMapOf<LocalDate, Long>()
        (0 until days).forEach { offset -> totals[start.plusDays(offset.toLong())] = 0L }
        events.forEach { event ->
            val date = dateOf(event.startedAt, zone)
            if (event.listenedMs > 0 && date in totals) {
                totals[date] = (totals[date] ?: 0L) + event.listenedMs
            }
        }
        return (0 until days).map { offset ->
            val date = start.plusDays(offset.toLong())
            date to (totals[date] ?: 0L)
        }
    }

    fun availableYears(
        events: List<ListenEvent>,
        zone: ZoneId = ZoneId.systemDefault(),
        currentYear: Int = LocalDate.now(zone).year,
    ): List<Int> = (events.map { dateOf(it.startedAt, zone).year } + currentYear)
        .filter { it in 2000..2100 }
        .distinct()
        .sortedDescending()

    private fun dateOf(timestamp: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()

    private fun longestStreak(dates: Set<LocalDate>): Int {
        val sorted = dates.sorted()
        var best = 0
        var current = 0
        var previous: LocalDate? = null
        for (date in sorted) {
            current = if (previous != null && date == previous.plusDays(1)) current + 1 else 1
            if (current > best) best = current
            previous = date
        }
        return best
    }

    private class SongAccumulator(var title: String, var artist: String) {
        var listenedMs: Long = 0L
        var plays: Int = 0
    }

    private class ArtistAccumulator {
        var listenedMs: Long = 0L
        var plays: Int = 0
    }
}
