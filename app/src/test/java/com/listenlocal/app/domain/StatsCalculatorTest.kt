package com.listenlocal.app.domain

import com.listenlocal.app.data.ListenEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

class StatsCalculatorTest {
    private val shanghai = ZoneId.of("Asia/Shanghai")

    @Test
    fun calculate_usesYearAndTimeZone_andQualifiesPlays() {
        val events = listOf(
            event(
                songId = 101,
                startedAt = local("2025-12-31T23:30:00"),
                listenedMs = 120_000,
            ),
            event(
                songId = 102,
                title = "跨年之歌",
                artist = "小林",
                startedAt = OffsetDateTime.parse("2025-12-31T16:30:00Z").toInstant().toEpochMilli(),
                listenedMs = 45_000,
            ),
            event(
                songId = 102,
                title = "跨年之歌",
                artist = "小林",
                startedAt = local("2026-01-02T12:00:00"),
                listenedMs = 90_000,
                completed = true,
            ),
            event(
                songId = 102,
                title = "跨年之歌",
                artist = "小林",
                startedAt = local("2026-01-03T12:00:00"),
                listenedMs = 10_000,
            ),
            event(
                songId = 103,
                startedAt = local("2026-02-01T08:00:00"),
                listenedMs = 0L,
                completed = true,
            ),
        )

        val stats = StatsCalculator.calculate(events, year = 2026, zone = shanghai)

        assertEquals(145_000L, stats.totalMs)
        assertEquals(2, stats.playCount)
        assertEquals(1, stats.uniqueSongs)
        // 1 月 3 日虽然不足 30 秒、不算有效播放，但仍贡献了 10 秒收听时长和活跃天数。
        assertEquals(3, stats.activeDays)
        assertEquals(3, stats.longestStreak)
        assertEquals(145_000L, stats.monthlyMs[0])
        assertTrue(stats.monthlyMs.drop(1).all { it == 0L })
        assertEquals(45_000L, stats.dailyMs[LocalDate.of(2026, 1, 1)])
        assertEquals(90_000L, stats.dailyMs[LocalDate.of(2026, 1, 2)])
        assertEquals(10_000L, stats.dailyMs[LocalDate.of(2026, 1, 3)])
        assertEquals(1, stats.topSongs.size)
        assertEquals("跨年之歌", stats.topSongs.single().title)
        assertEquals(145_000L, stats.topSongs.single().listenedMs)

        val previousYear = StatsCalculator.calculate(events, year = 2025, zone = shanghai)
        assertEquals(120_000L, previousYear.totalMs)
        assertEquals(1, previousYear.playCount)
        assertEquals(1, previousYear.activeDays)
        assertEquals(120_000L, previousYear.monthlyMs[11])
    }

    @Test
    fun calculate_ranksTopSongsAndArtists_andMergesMetadataBySongId() {
        val events = listOf(
            event(1, "旧标题", "旧歌手", local("2026-03-01T10:00:00"), 100_000),
            event(1, "新标题", "阿青", local("2026-03-02T10:00:00"), 80_000),
            event(2, "第二首", "阿青", local("2026-03-03T10:00:00"), 70_000),
            event(3, "第三首", "丙", local("2026-03-04T10:00:00"), 60_000),
            event(4, "第四首", "丁", local("2026-03-05T10:00:00"), 50_000),
            event(5, "第五首", "戊", local("2026-03-06T10:00:00"), 40_000),
            event(6, "第六首", "己", local("2026-03-07T10:00:00"), 30_000),
            event(7, "低播放", " ", local("2026-03-08T10:00:00"), 10_000),
        )

        val stats = StatsCalculator.calculate(events, year = 2026, zone = shanghai)

        assertEquals(7, stats.uniqueSongs)
        assertEquals(7, stats.playCount)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), stats.topSongs.map { it.songId })
        assertEquals("新标题", stats.topSongs.first().title)
        assertEquals("阿青", stats.topSongs.first().artist)
        assertEquals(180_000L, stats.topSongs.first().listenedMs)
        assertEquals(listOf("阿青", "旧歌手", "丙", "丁", "戊"), stats.topArtists.map { it.name })
        assertEquals(150_000L, stats.topArtists[0].listenedMs)
        assertEquals(100_000L, stats.topArtists[1].listenedMs)
        // 10 秒的空白歌手排在第六，不应进入前五；单独用下面的测试验证“未知艺术家”归并。
        assertFalse(stats.topArtists.any { it.name == "未知艺术家" })
    }

    @Test
    fun calculate_mapsBlankArtistToUnknownArtist() {
        val events = listOf(
            event(1, "无标签歌曲", " ", local("2026-04-01T10:00:00"), 10_000),
        )

        val stats = StatsCalculator.calculate(events, year = 2026, zone = shanghai)

        assertEquals(1, stats.activeDays)
        assertEquals(0, stats.playCount)
        assertEquals("未知艺术家", stats.topArtists.single().name)
        assertEquals(10_000L, stats.topArtists.single().listenedMs)
    }

    @Test
    fun calculate_computesLongestStreakAcrossMonthBoundary() {
        val events = listOf(
            event(1, startedAt = local("2026-01-30T09:00:00"), listenedMs = 60_000),
            event(1, startedAt = local("2026-01-31T09:00:00"), listenedMs = 60_000),
            event(1, startedAt = local("2026-02-01T09:00:00"), listenedMs = 60_000),
            event(1, startedAt = local("2026-02-02T09:00:00"), listenedMs = 60_000),
            event(1, startedAt = local("2026-02-04T09:00:00"), listenedMs = 60_000),
            event(1, startedAt = local("2026-02-05T09:00:00"), listenedMs = 60_000),
        )

        val stats = StatsCalculator.calculate(events, year = 2026, zone = shanghai)

        assertEquals(6, stats.activeDays)
        assertEquals(4, stats.longestStreak)
    }

    @Test
    fun lastDays_fillsMissingDates_andHonorsZone() {
        val end = LocalDate.of(2026, 1, 3)
        val events = listOf(
            event(1, startedAt = local("2025-12-29T23:00:00"), listenedMs = 999_000),
            event(1, startedAt = local("2025-12-30T23:30:00"), listenedMs = 10_000),
            event(
                1,
                startedAt = OffsetDateTime.parse("2025-12-31T16:30:00Z").toInstant().toEpochMilli(),
                listenedMs = 20_000,
            ),
            event(1, startedAt = local("2026-01-03T00:00:00"), listenedMs = 30_000),
        )

        val days = StatsCalculator.lastDays(events, end, days = 5, zone = shanghai)

        assertEquals(
            listOf(
                LocalDate.of(2025, 12, 30) to 10_000L,
                LocalDate.of(2025, 12, 31) to 0L,
                LocalDate.of(2026, 1, 1) to 20_000L,
                LocalDate.of(2026, 1, 2) to 0L,
                LocalDate.of(2026, 1, 3) to 30_000L,
            ),
            days,
        )
        assertEquals(20_000L, StatsCalculator.listenedOn(events, LocalDate.of(2026, 1, 1), shanghai))
    }

    @Test
    fun availableYears_includesCurrentYear_andDropsInvalidYears() {
        val events = listOf(
            event(1, startedAt = local("1999-12-31T12:00:00"), listenedMs = 10_000),
            event(1, startedAt = local("2024-05-01T12:00:00"), listenedMs = 10_000),
            event(1, startedAt = local("2026-01-01T00:01:00"), listenedMs = 10_000),
        )

        assertEquals(
            listOf(2026, 2025, 2024),
            StatsCalculator.availableYears(events, shanghai, currentYear = 2025),
        )
    }

    @Test
    fun listeningTotals_separatesTodayFromYear_andIgnoresZeroTime() {
        val events = listOf(
            event(1, startedAt = local("2025-12-31T23:50:00"), listenedMs = 30_000),
            event(2, startedAt = local("2026-01-01T00:00:10"), listenedMs = 40_000),
            event(3, startedAt = local("2026-06-01T12:00:00"), listenedMs = 60_000),
            event(4, startedAt = local("2026-06-01T13:00:00"), listenedMs = 0, completed = true),
        )

        val totals = StatsCalculator.listeningTotals(
            events = events,
            today = LocalDate.of(2026, 6, 1),
            zone = shanghai,
        )

        assertEquals(60_000L, totals.todayMs)
        assertEquals(100_000L, totals.yearMs)
    }

    private fun event(
        songId: Long,
        title: String = "歌曲$songId",
        artist: String = "歌手$songId",
        startedAt: Long,
        listenedMs: Long,
        completed: Boolean = false,
    ) = ListenEvent(
        id = 0L,
        songId = songId,
        title = title,
        artist = artist,
        album = "专辑",
        durationMs = 180_000L,
        startedAt = startedAt,
        listenedMs = listenedMs,
        completed = completed,
    )

    private fun local(value: String): Long =
        OffsetDateTime.parse("$value+08:00").toInstant().toEpochMilli()
}
