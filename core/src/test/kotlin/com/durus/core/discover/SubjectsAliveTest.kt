package com.durus.core.discover

import com.durus.core.rank.*
import org.junit.Assert.*
import org.junit.Test

class SubjectsAliveTest {
    private fun sec(day: String) = at("${day}T12:00") / 1000
    private val a = listOf("aqida")
    private val videos = listOf(
        video("today", date = "2026-12-24", subjects = a), video("monday", date = "2026-12-21", subjects = a),
        video("copy", date = "2026-12-21", subjects = a, group = "monday"),
        video("edge", date = "2026-12-18", subjects = a), video("eight", date = "2026-12-17", subjects = a),
        video("future", date = "2027-01-02", subjects = a), video("undated", subjects = a),
        video("other", date = "2026-12-24"), video("fiqh", date = "2020-01-01", subjects = listOf("fiqh")),
    )

    private fun alive(library: Library, vararg visits: SubjectVisit) = SubjectsAlive(library, NOON, PARIS, sec("2026-12-01"), visits.toList())

    @Test fun counts() {
        val (aqida, fiqh) = alive(Library(videos, listOf(finished("today")))).all(listOf("aqida", "fiqh"))
        assertEquals(SubjectLife("aqida", 3, 3, 1, 6), aqida)
        assertEquals(SubjectLife("fiqh", 0, 0, 0, 1), fiqh)
        assertTrue(aqida.dot && !fiqh.dot)
    }

    @Test fun theDotGoesOutThenComesBackEvenForALateArrival() {
        val before = alive(Library(videos.drop(1)))
        val visit = before.visit("aqida")
        assertEquals("a date in the future does not close the subject for ever", sec("2026-12-21"), visit.newestSec)
        assertFalse(alive(Library(videos.drop(1)), visit).all(a)[0].dot)
        assertEquals(1, alive(Library(videos), visit).all(a)[0].sinceVisit)
        assertEquals("never goes back", sec("2026-12-01"), alive(Library(emptyList())).visit("aqida").newestSec)
    }

    @Test fun pageHasEachLessonOnce() {
        val library = Library(videos, listOf(finished("eight")), dismissed = listOf(VideoRef("edge")))
        val page = alive(library, SubjectVisit("aqida", sec("2026-12-24"))).page("aqida", Taste())
        assertEquals(listOf("today", "copy"), ids(page.new))
        assertEquals(setOf("future", "undated"), ids(page.unseen).toSet())
        assertEquals(listOf("eight"), ids(page.seen))
    }
}
