package com.durus.core.words

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentencesTest {
    private fun cues(vararg t: String, step: Long = 2_000) = t.mapIndexed { i, s -> Cue(i * step, (i + 1) * step, s) }

    @Test
    fun `goes to the strong punctuation on both sides`() {
        val s = Sentences.around(cues("سابق.", "أول", "ثان", "ثالث؟ بعد", "آخر"), 2, 0)
        assertEquals("أول ثان ثالث؟", s.text)
        assertEquals(2_000L to 8_000L, s.startMs to s.endMs)
        assertEquals(1_700L to 8_300L, s.soundStartMs to s.soundEndMs)
    }

    @Test
    fun `punctuation inside the lines`() {
        val c = cues("قبل. بداية", "وسط", "نهاية! غير")
        assertEquals("بداية وسط نهاية!", Sentences.around(c, 1, 0).text)
        assertEquals("قبل.", Sentences.around(c, 0, 0).text)
        assertEquals("بداية وسط نهاية!", Sentences.around(c, 0, 6).text)
        assertEquals("غير", Sentences.around(c, 2, 8).text)
        assertEquals("قال د.عبد في 3.5 نعم", Sentences.around(cues("قال د.عبد في 3.5 نعم"), 0, 0).text)
    }

    @Test
    fun `automatic subtitles - 12 s at most, a pause ends the sentence`() {
        val c = cues(*Array(20) { "كلمة$it" })
        for (i in c.indices) {
            val s = Sentences.around(c, i, 0)
            assertTrue(s.endMs - s.startMs <= 12_000)
            assertTrue(s.startMs <= c[i].startMs && s.endMs >= c[i].endMs)
            assertTrue(s.soundEndMs - s.soundStartMs <= 15_000)
        }
        val pause = listOf(Cue(0, 1_000, "أ"), Cue(1_100, 2_000, "ب"), Cue(3_500, 4_000, "ج"))
        assertEquals("أ ب", Sentences.around(pause, 0, 0).text)
        // Lines that stay on screen while the next one is spoken.
        val rolling = listOf(Cue(0, 5_000, "أ"), Cue(2_000, 7_000, "ب."), Cue(4_000, 9_000, "ج"))
        assertEquals(4_000L, Sentences.around(rolling, 0, 0).endMs)
    }

    @Test
    fun `sound stays inside the video and under 15 s`() {
        val s = Sentences.around(cues("نعم."), 0, 0, videoMs = 2_100)
        assertEquals(0L to 2_100L, s.soundStartMs to s.soundEndMs)
        val long = listOf(Cue(10_000, 70_000, "كلمة ".repeat(60).trim()))
        for (offset in listOf(0, 150, 298, 9_999)) {
            val l = Sentences.around(long, 0, offset, videoMs = 70_000)
            assertEquals(15_000L, l.soundEndMs - l.soundStartMs)
            assertTrue(l.soundStartMs >= 9_700 && l.soundEndMs <= 70_000)
        }
        assertEquals(32_500L, Sentences.around(long, 0, 150).soundStartMs / 500 * 500)
        assertEquals("", Sentences.around(listOf(Cue(0, 0, "")), 0, 0).text)
    }
}
