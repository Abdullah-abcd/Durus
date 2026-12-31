package com.durus.core.progress

import com.durus.core.progress.JournalType.*
import com.durus.core.rank.PARIS
import com.durus.core.rank.at
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    /** A Thursday. */
    private val today = LocalDate.parse("2026-12-24")
    private fun e(type: JournalType, ref: String, seconds: Int = 0, ago: Long = 0, at: Long = 0) = JournalEntry(today.minusDays(ago), type, ref, seconds, at)
    private fun done(vararg lines: JournalEntry) = today in Progress(lines.toList()).doneDays

    @Test fun whatMakesADay() {
        assertFalse(done(e(LISTEN, "a", 179)))
        assertTrue(done(e(LISTEN, "a", 100), e(LISTEN, "b", 80)))
        assertTrue("even a short one", done(e(LESSON_DONE, "a"), e(LISTEN, "a", 40)))
        assertFalse(done(e(CARD_REVIEW, "1"), e(CARD_REVIEW, "2"), e(CARD_REVIEW, "2")))
        assertTrue(done(e(CARD_REVIEW, "1"), e(CARD_REVIEW, "2"), e(CARD_REVIEW, "3")))
        assertFalse("nothing else counts", done(e(WORD_KNOWN, "x"), e(CARD_REVIEW, "1"), e(CARD_REVIEW, "2"), e(LISTEN, "a", 170)))
        assertFalse("two days are not added", done(e(LISTEN, "a", 100), e(LISTEN, "a", 100, ago = 1)))
    }

    @Test fun totals() {
        val p = Progress(listOf(e(LESSON_DONE, "a"), e(LESSON_DONE, "a", ago = 3), e(LESSON_DONE, "b"), e(LISTEN, "a", 7100), e(LISTEN, "b", 150, ago = 1), e(LISTEN, "b", -500), e(WORD_KNOWN, "x"), e(WORD_KNOWN, "x", ago = 1)))
        assertEquals(Totals(2, 7250, 1), p.totals)
        assertEquals(2, p.totals.hours)
        assertEquals(Totals(0, 0, 0), Progress(emptyList()).totals)
    }

    @Test fun totalsNeverGoDown() {
        val r = Random(11)
        val journal = ArrayList<JournalEntry>()
        var last = Progress(journal).totals
        var days = 0
        repeat(2_000) {
            journal += e(JournalType.entries.random(r), "r${r.nextInt(60)}", r.nextInt(-50, 400), r.nextLong(-3, 90))
            val p = Progress(journal.toList())
            assertTrue(p.totals.lessons >= last.lessons && p.totals.listenedSec >= last.listenedSec && p.totals.words >= last.words)
            assertTrue(p.doneDays.size >= days)
            last = p.totals
            days = p.doneDays.size
        }
    }

    @Test fun week() {
        val p = Progress(listOf(0L, 1, 3, 4).map { e(LESSON_DONE, "l$it", ago = it) })
        val week = p.week(today)
        assertEquals(LocalDate.parse("2026-12-21"), week.dots.first().day)
        assertEquals(listOf(true, false, true, true, false, false, false), week.dots.map { it.done })
        assertEquals(3, week.dots.indexOfFirst { it.today })
        assertEquals(3, week.dots.count { it.future })
        assertEquals(3, week.doneDays)
        assertTrue(week.reached(3) && !week.reached(5))
        assertEquals(today.minusDays(5), p.week(today, DayOfWeek.SATURDAY).dots.first().day)
    }

    @Test fun theTimelineHasNoGap() {
        val p = Progress(
            listOf(
                e(LESSON_DONE, "late", at = 9), e(LESSON_DONE, "early", at = 1), e(WORD_KNOWN, "w", at = 2), e(BOOK_DONE, "tawhid", at = 9),
                e(LISTEN, "x", 30, ago = 5), e(LESSON_DONE, "old", ago = 90), e(CHAPTER_DONE, "tawhid/1", ago = 90),
            ),
        )
        assertEquals(
            listOf(
                TimelineDay(today, listOf("early", "late"), listOf("w"), emptyList(), listOf("tawhid")),
                TimelineDay(today.minusDays(90), listOf("old"), emptyList(), listOf("tawhid/1"), emptyList()),
            ),
            p.timeline,
        )
    }

    @Test fun minutesBySubject() {
        val p = Progress(listOf(e(LISTEN, "a", 90), e(LISTEN, "a", 90, ago = 2), e(LISTEN, "b", 60), e(LISTEN, "?", 999)))
        val subjects = mapOf("a" to listOf("fiqh"), "b" to listOf("fiqh", "sira"))
        assertEquals(mapOf("fiqh" to 4L, "sira" to 1L), p.minutesBySubject { subjects[it].orEmpty() })
    }

    @Test fun comingBack() {
        assertFalse(Progress(emptyList()).comesBack(today))
        assertFalse(Progress(listOf(e(LESSON_DONE, "a", ago = 3))).comesBack(today))
        assertTrue(Progress(listOf(e(LESSON_DONE, "a", ago = 4))).comesBack(today))
    }

    @Test fun localDays() {
        assertEquals(today, dayOf(at("2026-12-24T23:59"), PARIS))
        assertEquals(today.plusDays(1), dayOf(at("2026-12-25T00:00"), PARIS))
        assertEquals(today, dayOf(at("2026-12-25T00:00"), ZoneId.of("America/New_York")))
        // Clocks go forward on 28 March 2027 (23 hours) and back on 25 October 2026 (25 hours).
        val spring = at("2027-03-28T00:00")
        assertEquals(LocalDate.parse("2027-03-28"), dayOf(spring + 23 * 3_600_000L - 1, PARIS))
        assertEquals(LocalDate.parse("2027-03-29"), dayOf(spring + 23 * 3_600_000L, PARIS))
        assertEquals(LocalDate.parse("2026-10-25"), dayOf(at("2026-10-25T00:00") + 25 * 3_600_000L - 1, PARIS))
    }

    @Test fun codes() {
        assertEquals(JournalType.entries, JournalType.entries.map { JournalType.of(it.code) })
        assertEquals(null, JournalType.of("later"))
    }
}
