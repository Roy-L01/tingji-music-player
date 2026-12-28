package com.listenlocal.app.domain

import com.listenlocal.app.data.ListenEvent
import com.listenlocal.app.data.SongRecord
import com.listenlocal.app.data.SongSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SongSorterTest {
    @Test
    fun titleSort_ordersChineseByPinyinInitial() {
        val songs = listOf(
            song(1, "晴天", "周杰伦"),
            song(2, "稻香", "周杰伦"),
            song(3, "爱在西元前", "周杰伦"),
            song(4, "轨迹", "周杰伦"),
        )

        val sorted = SongSorter.sort(songs, SongSort.TITLE)

        assertEquals(listOf("爱在西元前", "稻香", "轨迹", "晴天"), sorted.map { it.title })
    }

    @Test
    fun artistSort_ordersByPinyinInitial_andTiesBreakByTitle() {
        val songs = listOf(
            song(1, "晴天", "周杰伦"),
            song(2, "好久不见", "陈奕迅"),
            song(3, "江南", "林俊杰"),
            song(4, "突然好想你", "五月天"),
            song(5, "稻香", "周杰伦"),
        )

        val sorted = SongSorter.sort(songs, SongSort.ARTIST)

        assertEquals(
            listOf("陈奕迅", "林俊杰", "五月天", "周杰伦", "周杰伦"),
            sorted.map { it.artist },
        )
        assertEquals(listOf("稻香", "晴天"), sorted.takeLast(2).map { it.title })
    }

    @Test
    fun titleSort_isCaseInsensitiveForLatinText() {
        val songs = listOf(
            song(1, "beta", "Artist"),
            song(2, "Alpha", "Artist"),
            song(3, "gamma", "Artist"),
        )

        assertEquals(
            listOf("Alpha", "beta", "gamma"),
            SongSorter.sort(songs, SongSort.TITLE).map { it.title },
        )
    }

    @Test
    fun titleSort_mixesPinyinAndLatinInOneAlphabeticalOrder() {
        val songs = listOf(
            song(1, "晴天", "周杰伦"),
            song(2, "Rolling in the Deep", "Adele"),
            song(3, "夜曲", "周杰伦"),
            song(4, "Love Story", "Taylor Swift"),
            song(5, "富士山下", "陈奕迅"),
            song(6, "倔强", "五月天"),
        )

        val sorted = SongSorter.sort(songs, SongSort.TITLE)

        assertEquals(
            listOf("富士山下", "倔强", "Love Story", "晴天", "Rolling in the Deep", "夜曲"),
            sorted.map { it.title },
        )
    }

    @Test
    fun artistSort_mixesPinyinAndLatinInOneAlphabeticalOrder() {
        val songs = listOf(
            song(1, "Rolling in the Deep", "Adele"),
            song(2, "晴天", "周杰伦"),
            song(3, "富士山下", "陈奕迅"),
            song(4, "Love Story", "Taylor Swift"),
            song(5, "倔强", "五月天"),
        )

        val sorted = SongSorter.sort(songs, SongSort.ARTIST)

        assertEquals(
            listOf("Adele", "陈奕迅", "Taylor Swift", "五月天", "周杰伦"),
            sorted.map { it.artist },
        )
    }

    @Test
    fun sortKey_handlesPunctuation_accentsAndCase() {
        assertEquals("ai zai xi yuan qian", SongSorter.sortKey("《爱在西元前》"))
        assertEquals("love story", SongSorter.sortKey("  LOVE   Story "))
        assertEquals("cafe", SongSorter.sortKey("Café"))
        assertEquals("lv se", SongSorter.sortKey("绿色"))
    }

    @Test
    fun playCounts_onlyIncludeEffectivePlays() {
        val events = listOf(
            event(songId = 10, listenedMs = 30_000),
            event(songId = 10, listenedMs = 10_000),
            event(songId = 11, listenedMs = 5_000, completed = true),
            event(songId = 12, listenedMs = 0L, completed = true),
            event(songId = 13, listenedMs = 60_000, completed = true),
        )

        assertEquals(mapOf(10L to 1, 11L to 1, 13L to 1), SongSorter.playCounts(events))
    }

    @Test
    fun playCountSort_ordersMostPlayedFirst_andTiesByTitle() {
        val songs = listOf(
            song(1, "B 歌", "歌手"),
            song(2, "A 歌", "歌手"),
            song(3, "C 歌", "歌手"),
            song(4, "D 歌", "歌手"),
        )
        val counts = mapOf(1L to 2, 2L to 2, 3L to 5)

        val sorted = SongSorter.sort(songs, SongSort.PLAY_COUNT, counts)

        assertEquals(listOf(3L, 2L, 1L, 4L), sorted.map { it.id })
    }

    @Test
    fun filter_matchesTitleArtistOrAlbum_andIgnoresCase() {
        val songs = listOf(
            song(1, "晴天", "周杰伦", "叶惠美"),
            song(2, "Love Story", "Taylor Swift", "Fearless"),
            song(3, "夜曲", "周杰伦", "十一月的萧邦"),
        )

        assertEquals(listOf(1L), SongSorter.filter(songs, "晴天").map { it.id })
        assertEquals(listOf(1L, 3L), SongSorter.filter(songs, "周杰伦").map { it.id })
        assertEquals(listOf(2L), SongSorter.filter(songs, "fearless").map { it.id })
        assertEquals(listOf(2L), SongSorter.filter(songs, "  LOVE ").map { it.id })
    }

    @Test
    fun filter_blankQuery_returnsOriginalList() {
        val songs = listOf(song(1, "晴天", "周杰伦"), song(2, "夜曲", "周杰伦"))

        assertSame(songs, SongSorter.filter(songs, "   "))
    }

    private fun song(
        id: Long,
        title: String,
        artist: String,
        album: String = "测试专辑",
    ): SongRecord = SongRecord(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 180_000,
        uri = "content://media/external/audio/media/$id",
    )

    private fun event(
        songId: Long,
        listenedMs: Long,
        completed: Boolean = false,
    ): ListenEvent = ListenEvent(
        songId = songId,
        title = "歌曲 $songId",
        artist = "歌手",
        album = "专辑",
        durationMs = 180_000,
        startedAt = 1_767_225_600_000L + songId * 1_000L,
        listenedMs = listenedMs,
        completed = completed,
    )
}
