package org.uyghurai.hyrplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.uyghurai.hyrplayer.player.SubtitleParser

class SubtitleParserTest {
    @Test
    fun parsesUyghurSrtWithOffsetAndRtlEmbedding() {
        val srt = """
            1
            00:00:01,000 --> 00:00:04,000
            ياخشىمۇسىز، HYR Player!
        """.trimIndent()

        val cues = SubtitleParser.parseSrtOrVtt(srt, offsetMs = 500L)
        assertEquals(1, cues.size)
        assertEquals(1500L, cues[0].startMs)
        assertEquals(4500L, cues[0].endMs)
        assertTrue(cues[0].text.startsWith("\u202B"))
    }
}
