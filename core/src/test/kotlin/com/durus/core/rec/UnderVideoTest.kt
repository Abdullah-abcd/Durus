package com.durus.core.rec

import com.durus.core.rank.*
import org.junit.Assert.*
import org.junit.Test

class UnderVideoTest {
    private val a = listOf("aqida")
    private val cur = video("cur", channel = "ch", scholar = "S1", min = 10, subjects = a)
    private val videos = listOf(cur, video("same", scholar = "S1", min = 5, subjects = a)) +
        (1..9).map { video("w$it", scholar = "S${it + 1}", min = 20 + it, subjects = a) }

    private fun under(library: Library = Library(videos), chain: Chain = Chain(), today: TodayQueue = TodayQueue(emptyList()), event: List<RankedVideo> = emptyList()) =
        underVideo(cur, library, Taste(), emptyMap(), NOON, PARIS, chain, today, event)

    @Test fun fiveLinesNoCountdown() {
        val u = under()
        assertEquals("same", u.next!!.video.id)
        assertNull(u.next!!.countdownSec)
        assertEquals(listOf(2, 2), listOf(u.further.size, u.complement.size))
        assertEquals(5, u.all.map { it.key }.toSet().size)
    }

    @Test fun eventFirstStillFiveLines() {
        val event = listOf(cur, videos[2], videos[2], videos[3], videos[4])
        val u = under(event = event)
        assertEquals(listOf("w1", "w2"), ids(u.event))
        assertEquals(5, u.all.map { it.key }.toSet().size)
        assertEquals("a seen lesson leaves the block", listOf("w2", "w3"), ids(under(Library(videos, listOf(finished("w1"))), event = event).event))
    }

    @Test fun planFirstAfterThreeRecommendedLessons() {
        val plan = TodayQueue(listOf(TodayCard(cur, TodayReason.RESUME), TodayCard(videos[3], TodayReason.SUGGESTED), TodayCard(videos[4], TodayReason.NEXT_LESSON)))
        var chain = Chain()
        repeat(2) { chain = chain.finished(OpenedFrom.RECOMMENDED) }
        assertFalse(under(chain = chain, today = plan).planFirst)
        chain = chain.finished(OpenedFrom.BOOK_NEXT).finished(OpenedFrom.RECOMMENDED)
        assertTrue(under(chain = chain, today = plan).planFirst)
        assertEquals("w3", under(chain = chain, today = plan).plan!!.video.id)
        assertFalse("nothing planned", under(chain = chain).planFirst)
        assertEquals(Chain(0), chain.finished(OpenedFrom.PLAN))
    }
}
