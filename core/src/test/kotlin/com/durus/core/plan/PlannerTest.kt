package com.durus.core.plan

import java.time.DayOfWeek
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerTest {
    /** A Thursday. */
    private val today = LocalDate.parse("2026-12-24")
    private fun day(n: Int) = today.plusDays(n.toLong())
    private val lessons = (1..40).map { "L$it" }
    private val everyDay = DayOfWeek.entries.toSet()

    private fun refill(plan: List<PlanItem>, rule: PlanRule, on: LocalDate = today, done: Set<String> = emptySet()) =
        Planner.refill(plan, rule, lessons, on, 0) { it in done }

    private fun days(plan: List<PlanItem>) = plan.filter { it.todo }.sortedBy { it.videoId.drop(1).toInt() }.associate { it.videoId to it.day }

    @Test fun keepIsOneGestureAndUnique() {
        val once = Planner.keep(emptyList(), "a", 5)
        assertEquals(listOf(PlanItem("a", createdAt = 5)), once)
        assertEquals(once, Planner.keep(once, "a", 9))
        val planned = Planner.schedule(once, "a", day(2), today, 9)
        assertEquals("keeping a planned video keeps its day", planned, Planner.keep(planned, "a", 10))
        assertEquals("kept again after it was removed", 1, Planner.keep(Planner.remove(once, "a"), "a", 9).count { it.todo })
    }

    @Test fun scheduleGoesAfterTheOthersOfThatDay() {
        var plan = Planner.schedule(emptyList(), "a", day(1), today, 0)
        plan = Planner.schedule(plan, "b", day(1), today, 0)
        assertEquals(listOf(1, 2), plan.map { it.ord })
        plan = Planner.schedule(plan, "a", day(1), today, 0)
        assertEquals(listOf("b", "a"), Planner.upcoming(plan, today).week.single().items.map { it.videoId })
        assertEquals("a day already gone is today", today, Planner.schedule(plan, "a", day(-3), today, 0).first().day)
    }

    @Test fun slidesTwiceThenGoesToLaterOnTheThird() {
        var plan = Planner.schedule(emptyList(), "a", today, today, 0)
        for (n in 1..2) {
            plan = Planner.rollOver(plan, day(n))
            assertEquals(day(n) to n, plan.single().day to plan.single().slips)
        }
        plan = Planner.rollOver(plan, day(3))
        assertEquals(null, plan.single().day)
        assertEquals(listOf("a"), Planner.upcoming(plan, day(3)).later.map { it.videoId })
        assertEquals("a new choice starts from zero", 0, Planner.schedule(plan, "a", day(4), day(3), 0).single().slips)
    }

    @Test fun aLongAbsenceIsOneSlipAndTwiceTheSameDayChangesNothing() {
        val plan = listOf(PlanItem("now", day(30), 1), PlanItem("b", day(1), 1), PlanItem("a", today, 7), PlanItem("later"), PlanItem("next", day(31), 1), PlanItem("old", today, 1, PlanState.DONE))
        val rolled = Planner.rollOver(plan, day(30))
        assertEquals(listOf("a", "b", "now"), Planner.upcoming(rolled, day(30)).week.first().items.map { it.videoId })
        assertEquals(1, rolled.first { it.videoId == "a" }.slips)
        assertEquals(rolled, Planner.rollOver(rolled, day(30)))
        assertEquals(plan.last(), rolled.last())
    }

    @Test fun upcomingListsOnlyDaysWithSomething() {
        val plan = listOf(PlanItem("later2", createdAt = 2), PlanItem("later1", createdAt = 1), PlanItem("far", day(7), 1), PlanItem("w", day(6), 1), PlanItem("late", day(-1), 1), PlanItem("gone", today, 1, PlanState.REMOVED))
        val up = Planner.upcoming(plan, today)
        assertEquals(listOf(today, day(6)), up.week.map { it.day })
        assertEquals(listOf(day(7)), up.after.map { it.day })
        assertEquals(listOf("later1", "later2"), up.later.map { it.videoId })
        assertTrue(Planner.upcoming(emptyList(), today).empty)
        assertEquals(7, Planner.dayChoices(today).size)
    }

    @Test fun aBookFillsTheChosenDaysForTwoWeeks() {
        val rule = PlanRule(1, setOf(MONDAY, THURSDAY), today)
        val plan = refill(emptyList(), rule)
        assertEquals(mapOf("L1" to day(0), "L2" to day(4), "L3" to day(7), "L4" to day(11)), days(plan))
        assertEquals("running it again changes nothing", plan, refill(plan, rule))
        assertEquals(mapOf("L1" to day(11)), days(refill(emptyList(), rule.copy(fromDay = day(8)))))
        assertEquals(28, refill(emptyList(), PlanRule(1, everyDay, today, perDay = 2)).size)
    }

    @Test fun stoppingTheBookTakesOnlyItsOwnLines() {
        val rule = PlanRule(1, everyDay, today)
        val plan = refill(listOf(PlanItem("mine", day(1), 1)), rule)
        assertEquals(listOf("mine"), refill(plan, rule.copy(active = false)).map { it.videoId })
        assertEquals(listOf("mine"), refill(plan, rule.copy(days = emptySet())).map { it.videoId })
    }

    @Test fun aLateLessonPushesTheOthersInsteadOfPilingUp() {
        val rule = PlanRule(1, everyDay, today)
        val plan = refill(emptyList(), rule)
        val tomorrow = refill(Planner.rollOver(plan, day(1)), rule, day(1))
        assertEquals(listOf("L1" to day(1), "L2" to day(2), "L3" to day(3)), days(tomorrow).toList().take(3))
        val back = refill(Planner.rollOver(plan, day(10)), rule, day(10))
        assertEquals("ten days away: one lesson waits, not ten", listOf("L1"), back.filter { it.day == day(10) }.map { it.videoId })
        assertEquals(day(11), days(back)["L2"])
        assertEquals(back, refill(back, rule, day(10)))
    }

    @Test fun afterThreeSlipsTheBookWaitsForThePerson() {
        val rule = PlanRule(1, everyDay, today)
        var plan = refill(emptyList(), rule)
        for (n in 1..3) plan = refill(Planner.rollOver(plan, day(n)), rule, day(n))
        assertEquals(mapOf("L1" to null), days(plan))
        plan = refill(Planner.schedule(plan, "L1", day(5), day(3), 0), rule, day(3))
        assertEquals(listOf("L1" to day(5), "L2" to day(6)), days(plan).toList().take(2))
    }

    @Test fun aFinishedLessonBringsTheNextOneOnItsDay() {
        val rule = PlanRule(1, everyDay, today)
        val plan = Planner.done(refill(emptyList(), rule), "L1", today)
        val next = refill(plan, rule, done = setOf("L1"))
        assertEquals("not two on the same day", day(1), days(next)["L2"])
        val ahead = refill(Planner.done(next, "L2", today), rule, done = setOf("L1", "L2"))
        assertEquals("done ahead: tomorrow gets the following one", day(1), days(ahead)["L3"])
        assertEquals("a book finished leaves nothing", emptyMap<String, LocalDate?>(), days(refill(plan, rule, done = lessons.toSet())))
    }

    @Test fun handPlacedKeptAndRemovedLessons() {
        val rule = PlanRule(1, everyDay, today)
        val moved = refill(Planner.schedule(refill(emptyList(), rule), "L2", day(4), today, 0), rule)
        assertEquals(listOf("L1" to today, "L2" to day(4), "L3" to day(5)), days(moved).toList().take(3))
        val kept = refill(Planner.keep(emptyList(), "L2", 5), rule)
        assertEquals(day(1), days(kept)["L2"])
        assertEquals(1, kept.count { it.videoId == "L2" })
        val removed = refill(Planner.remove(refill(emptyList(), rule), "L1"), rule)
        assertEquals(day(1), days(removed)["L2"])
        assertTrue("L1" !in days(removed))
    }

    @Test fun clockChangeDaysAreOrdinaryDays() {
        val march = LocalDate.parse("2027-03-27")
        val plan = Planner.refill(emptyList(), PlanRule(1, everyDay, march), lessons, march, 0) { false }
        assertEquals((0L..13L).map(march::plusDays), plan.map { it.day })
    }
}
