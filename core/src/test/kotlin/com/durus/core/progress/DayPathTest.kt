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
