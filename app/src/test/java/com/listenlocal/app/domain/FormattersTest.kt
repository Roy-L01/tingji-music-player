package com.listenlocal.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun formatDuration_coversSecondsMinutesAndHours() {
        assertEquals("0 分钟", formatDuration(0L))
        assertEquals("0 分钟", formatDuration(-5_000L))
        assertEquals("1 秒", formatDuration(500L))
        assertEquals("59 秒", formatDuration(59_999L))
        assertEquals("1 分钟", formatDuration(60_000L))
        assertEquals("1 小时", formatDuration(3_600_000L))
        assertEquals("1 小时 5 分钟", formatDuration(3_900_000L))
        assertEquals("2 小时 3 分钟", formatDuration(7_380_000L))
    }

    @Test
    fun formatCompactDuration_keepsHoursAndMinutesSeparate() {
        assertEquals("0 分钟", formatCompactDuration(0L))
        assertEquals("1 秒", formatCompactDuration(500L))
        assertEquals("10 分钟", formatCompactDuration(600_000L))
        assertEquals("1 小时 0 分", formatCompactDuration(3_600_000L))
        assertEquals("1 小时 5 分", formatCompactDuration(3_900_000L))
        assertEquals("15 小时 40 分", formatCompactDuration(56_400_000L))
    }

    @Test
    fun formatTrackDuration_usesClockNotation() {
        assertEquals("0:00", formatTrackDuration(-1L))
        assertEquals("0:00", formatTrackDuration(0L))
        assertEquals("0:05", formatTrackDuration(5_999L))
        assertEquals("1:05", formatTrackDuration(65_999L))
        assertEquals("60:00", formatTrackDuration(3_600_000L))
    }

    @Test
    fun minutesLabel_handlesSubMinuteAndRounding() {
        assertEquals("0", minutesLabel(0L))
        assertEquals("<1", minutesLabel(30_000L))
        assertEquals("<1", minutesLabel(59_999L))
        assertEquals("1", minutesLabel(60_000L))
        assertEquals("1", minutesLabel(89_000L))
        assertEquals("2", minutesLabel(90_000L))
        assertEquals("11", minutesLabel(660_000L))
    }

    @Test
    fun formatRoundedDuration_isConsistentAcrossSummaryCards() {
        assertEquals("0 分钟", formatRoundedDuration(0L))
        assertEquals("<1 分钟", formatRoundedDuration(30_000L))
        assertEquals("1 分钟", formatRoundedDuration(89_000L))
        assertEquals("2 分钟", formatRoundedDuration(111_267L))
        assertEquals("1 小时", formatRoundedDuration(3_590_000L))
        assertEquals("2 小时 3 分钟", formatRoundedDuration(7_380_000L))
    }
}
