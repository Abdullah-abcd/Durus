package com.durus.core.progress

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class DayPathTest {
    private val day = LocalDate.parse("2026-12-24")
    private val lesson = JournalEntry(day, JournalType.LESSON_DONE, "v")
    private fun cards(n: Int, d: LocalDate = day) = List(n) { JournalEntry(d, JournalType.CARD_REVIEW, "c$it") }
    private fun path(journal: List<JournalEntry>, waiting: Int, later: Boolean = false) = DayPath.of(day, journal, waiting, later)
    private fun DayPath.states() = dots.map { it.state.name.first() }.joinToString("")

    @Test fun theWholeWay() {
        assertEquals("CTT", path(emptyList(), 5).states())
        assertEquals("DCT", path(listOf(lesson), 5).states())
        assertEquals("left after 3 cards", "DCT", path(listOf(lesson) + cards(3), 2).states())
        assertEquals("DDD", path(listOf(lesson) + cards(5), 0).states())
        assertEquals("10 cards are enough", "DDD", path(listOf(lesson) + cards(10), 7).states())
        assertTrue(path(listOf(lesson) + cards(10), 7).finished)
        assertNull(path(listOf(lesson) + cards(10), 7).current)
    }

    @Test fun aPieceOfALongLessonIsTheVideoOfTheDay() {
        fun heard(sec: Int, ref: String = "v", d: LocalDate = day) = JournalEntry(d, JournalType.LISTEN, ref, sec)
        assertEquals("CT", path(listOf(heard(14 * 60)), 0).states())
        assertEquals("in two sittings", "DD", path(listOf(heard(14 * 60), heard(60, "w")), 0).states())
        assertEquals("the next day, another piece", "CT", path(listOf(heard(3_600, d = day.minusDays(1))), 0).states())
        val onPath = { ref: String -> ref == "v" }
        assertEquals("another lesson is free", "CT", DayPath.of(day, listOf(heard(3_600, "w"), lesson.copy(ref = "w")), 0, counts = onPath).states())
        assertEquals("DD", DayPath.of(day, listOf(lesson), 0, counts = onPath).states())
        assertEquals("the cards alone are not the day", "CDT", path(cards(5), 0).states())
    }

    @Test fun noWordsNoSecondStep() {
        assertEquals(listOf(PathStep.WATCH, PathStep.FINISHED), path(emptyList(), 0).dots.map { it.step })
        assertEquals("DD", path(listOf(lesson), 0).states())
    }

    @Test fun laterAndCardsFirst() {
        assertEquals("DLT", path(listOf(lesson), 5, later = true).states())
        assertEquals("done after all", "DDD", path(listOf(lesson) + cards(5), 0, later = true).states())
        assertEquals("CDT", path(cards(5), 0).states())
        assertEquals("yesterday is not today", "CTT", path(listOf(lesson.copy(day = day.minusDays(1))) + cards(5, day.minusDays(1)), 5).states())
    }
}
