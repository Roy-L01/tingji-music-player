package com.listenlocal.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {
    @Test
    fun parsesMetadataAndMultipleTimestampsPerLine() {
        val doc = LrcParser.parse(
            """
            [ti:晴天]
            [ar:周杰伦]
            [al:叶惠美]
            [00:12.34][01:02.50]故事的小黄花
            [00:15.5]从出生那年就飘着
            """.trimIndent()
        )
        assertEquals("晴天", doc.title)
        assertEquals("周杰伦", doc.artist)
        assertEquals("叶惠美", doc.album)
        assertTrue(doc.synced)
        assertEquals(3, doc.lines.size)
        assertEquals(12_340L, doc.lines[0].timeMs)
        assertEquals("故事的小黄花", doc.lines[0].text)
        assertEquals(15_500L, doc.lines[1].timeMs)
        assertEquals(62_500L, doc.lines[2].timeMs)
    }

    @Test
    fun groupsSameTimestampAndAppliesPositiveOffset() {
        val doc = LrcParser.parse(
            """
            [offset:500]
            [00:01.00]Hello
            [00:01.00]你好
            [00:02.00]World
            """.trimIndent()
        )
        assertEquals(2, doc.lines.size)
        assertEquals(1_500L, doc.lines[0].timeMs)
        assertEquals("Hello\n你好", doc.lines[0].text)
        assertEquals(2_500L, doc.lines[1].timeMs)
    }

    @Test
    fun clampsNegativeTimestampsAfterOffset() {
        val doc = LrcParser.parse("[offset:-2000]\n[00:01.00]开场")
        assertEquals(0L, doc.lines.single().timeMs)
    }

    @Test
    fun plainTextIsReturnedUnsynced() {
        val doc = LrcParser.parse("第一行\n第二行")
        assertFalse(doc.synced)
        assertEquals("第一行\n第二行", doc.lines.single().text)
        assertEquals(-1, doc.currentLineIndex(5_000L))
    }

    @Test
    fun currentLineIndexFindsLastLineBeforePosition() {
        val doc = LrcParser.parse("[00:01.00]一\n[00:03.00]二\n[00:05.00]三")
        assertEquals(-1, doc.currentLineIndex(999L))
        assertEquals(0, doc.currentLineIndex(1_000L))
        assertEquals(1, doc.currentLineIndex(4_999L))
        assertEquals(2, doc.currentLineIndex(50_000L))
    }

    @Test
    fun stripsEnhancedWordTimingTags() {
        val doc = LrcParser.parse("[00:01.00]<00:01.00>故<00:01.20>事")
        assertEquals("故事", doc.lines.single().text)
    }
}
