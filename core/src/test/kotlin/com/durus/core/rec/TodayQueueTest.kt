package com.durus.core.rec

import com.durus.core.plan.PlanItem
import com.durus.core.rank.*
import com.durus.core.util.Clock
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TodayQueueTest {
    private val today = LocalDate.parse("2026-12-24")
    private val liked = Taste(likedSubjects = setOf("fiqh"))
    private fun fiqh(id: String, visual: String = "V", min: Int? = 10, date: String? = null) =
        video(id, visual, min = min, date = date, subjects = listOf("fiqh"))

    private fun queue(
        library: Library, plan: List<PlanItem> = emptyList(), followed: List<SeriesTrack> = emptyList(),
        clock: Clock = NOON, taste: Taste = liked, welcome: RankedVideo? = null, limit: Int = 30,
    ) = todayQueue(library, taste, plan, followed, 900, clock, PARIS, welcome, limit)

    private fun TodayQueue.ids() = cards.map { it.video.id }

    @Test fun theFiveReasonsInOrder() {
        val lessons = book(1..3)
        val videos = lessons + listOf("begun", "begunOld", "plan1", "plan2", "tomorrow", "later1", "later2", "sugg").map { fiqh(it) }
        val plan = listOf(
            PlanItem("plan2", today, 2), PlanItem("plan1", today, 1), PlanItem("tomorrow", today.plusDays(1), 1),
            PlanItem("later2", createdAt = 20), PlanItem("later1", createdAt = 10),
        )
        val library = Library(videos, listOf(begun("begunOld", updated = 1), begun("begun", updated = 2), finished("L1")), plan.map { VideoRef(it.videoId) })
        val q = queue(library, plan, listOf(library.track(lessons[0].series!!)!!))
        assertEquals(listOf("begun", "plan1", "plan2", "L2", "later1", "later2", "sugg", "L3"), q.ids())
        assertEquals(
            listOf(TodayReason.RESUME, TodayReason.PLANNED, TodayReason.PLANNED, TodayReason.NEXT_LESSON, TodayReason.LATER, TodayReason.LATER, TodayReason.SUGGESTED, TodayReason.SUGGESTED),
            q.cards.map { it.reason },
        )
        assertEquals(300_000L, q.first!!.resumeAtMs)
    }

    @Test fun somethingElseIsTheNextOneThenBackToTheStart() {
        val q = queue(Library(listOf(fiqh("a"), fiqh("b"), fiqh("c"))))
        assertEquals(listOf("b", "c", "a"), listOf("a", "b", "c").map { q.after(it)!!.video.id })
        assertEquals("a", q.after("gone")!!.video.id)
        assertNull(TodayQueue(emptyList()).after("a"))
    }

    @Test fun suggestionsLikedShortAndFilmedFirst() {
        val videos = listOf(fiqh("long", min = 16), fiqh("text", "T"), video("other"), fiqh("fits", min = 15), fiqh("unknown", min = null))
        assertEquals(listOf("fits", "other", "text", "long", "unknown"), queue(Library(videos)).ids())
    }

    @Test fun inTheEveningTheShortestWinsATie() {
        val library = Library(listOf(fiqh("a", min = 12), fiqh("b", min = 6), fiqh("c", min = 9, date = "2020-01-01")))
        fun at(time: String) = queue(library, clock = clockAt("2026-12-24T$time")).ids()
        assertEquals(listOf("c", "a", "b"), at("20:59"))
        assertEquals(listOf("b", "c", "a"), at("21:00"))
        assertEquals(listOf("c", "a", "b"), at("00:00"))
        val better = Library(listOf(fiqh("a", min = 12, date = "2026-12-20"), fiqh("b", min = 6)))
        assertEquals("only at equal score", "a", queue(better, clock = clockAt("2026-12-24T22:00")).first!!.video.id)
    }

    @Test fun theHourIsTheLocalOne() {
        val library = Library(listOf(fiqh("a", min = 12), fiqh("b", min = 6)))
        val moment = clockAt("2026-12-24T22:00")
        assertEquals("b", todayQueue(library, liked, emptyList(), emptyList(), 900, moment, PARIS).first!!.video.id)
        assertEquals("a", todayQueue(library, liked, emptyList(), emptyList(), 900, moment, java.time.ZoneId.of("America/New_York")).first!!.video.id)
    }

    @Test fun aLessonPlannedForTomorrowArrivesAtMidnight() {
        val library = Library(listOf(fiqh("p"), fiqh("a")), kept = listOf(VideoRef("p")))
        val plan = listOf(PlanItem("p", today.plusDays(1), 1))
        assertEquals("a", queue(library, plan, clock = clockAt("2026-12-24T23:59")).first!!.video.id)
        assertEquals("p", queue(library, plan, clock = clockAt("2026-12-25T00:00")).first!!.video.id)
    }

    @Test fun finishedElsewhereIsNotProposedAgain() {
        val a = fiqh("a").copy(group = "g")
        val b = fiqh("b").copy(group = "g")
        val plan = listOf(PlanItem("b", today, 1))
        assertEquals(emptyList<String>(), queue(Library(listOf(a, b), listOf(begun("b"), finished("a"))), plan).ids())
    }

    @Test fun emptyOrAllSeenGivesTheWelcomeLesson() {
        val w = video("w")
        assertEquals(TodayReason.WELCOME, queue(Library(emptyList()), welcome = w).first!!.reason)
        assertEquals("w", queue(Library(listOf(fiqh("a")), listOf(finished("a"))), welcome = w).first!!.video.id)
        assertEquals(listOf("a"), queue(Library(listOf(fiqh("a"))), welcome = w).ids())
        assertNull(queue(Library(emptyList())).first)
    }

    @Test fun aVideoOutOfTheCatalogueIsFoundByItsSavedCopy() {
        val plan = listOf(PlanItem("old", today, 1), PlanItem("nowhere", today, 2))
        assertEquals(listOf("old"), queue(Library(emptyList(), snapshots = listOf(fiqh("old"))), plan).ids())
    }
}
