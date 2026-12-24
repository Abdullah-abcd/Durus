package com.durus.core.plan

import java.time.DayOfWeek
import java.time.LocalDate

enum class PlanState { TODO, DONE, REMOVED }

/** One planned video. [day] null = "Plus tard". [id] 0 = not saved yet. At most one TODO per video. */
data class PlanItem(
    val videoId: String,
    val day: LocalDate? = null,
    val ord: Int = 0,
    val state: PlanState = PlanState.TODO,
    val slips: Int = 0,
    val ruleId: Long? = null,
    val createdAt: Long = 0,
    val id: Long = 0,
) {
    val todo get() = state == PlanState.TODO
}

/** "Prévoir : 1 leçon tous les…" for one followed book. */
data class PlanRule(
    val id: Long,
    val days: Set<DayOfWeek>,
    val fromDay: LocalDate,
    val perDay: Int = 1,
    val active: Boolean = true,
)

data class PlanDay(val day: LocalDate, val items: List<PlanItem>)

/** "À venir": the next 7 days, then [after], then "Plus tard". Days without anything are not listed. */
data class Upcoming(val week: List<PlanDay>, val after: List<PlanDay>, val later: List<PlanItem>) {
    val empty get() = week.isEmpty() && after.isEmpty() && later.isEmpty()
}

/** Pure functions: the whole plan goes in, the new plan comes out (EXPERIENCE §5.3 and §5.4). */
object Planner {
    const val MAX_SLIPS = 3
    const val RULE_DAYS = 14L

    /** The bookmark: one gesture, no question. Something already planned keeps its day. */
    fun keep(plan: List<PlanItem>, videoId: String, now: Long): List<PlanItem> =
        if (plan.any { it.todo && it.videoId == videoId }) plan else plan + PlanItem(videoId, createdAt = now)

    /** "Choisir un jour", or moving a line. It is then the person's own choice: no rule moves it any more. */
    fun schedule(plan: List<PlanItem>, videoId: String, day: LocalDate, today: LocalDate, now: Long): List<PlanItem> {
        val target = maxOf(day, today)
        val kept = keep(plan, videoId, now)
        val ord = nextOrd(kept.filter { it.videoId != videoId }, target)
        return kept.map {
            if (it.todo && it.videoId == videoId) it.copy(day = target, ord = ord, slips = 0, ruleId = null) else it
        }
    }

    /** Back to "Plus tard" by hand. */
    fun later(plan: List<PlanItem>, videoId: String): List<PlanItem> =
        change(plan, videoId) { it.copy(day = null, ord = 0, slips = 0, ruleId = null) }

    /** Finished: it belongs to the day it was done, whatever day it was planned for. */
    fun done(plan: List<PlanItem>, videoId: String, today: LocalDate): List<PlanItem> =
        change(plan, videoId) { it.copy(state = PlanState.DONE, day = today) }

    fun remove(plan: List<PlanItem>, videoId: String): List<PlanItem> =
        change(plan, videoId) { it.copy(state = PlanState.REMOVED) }

    /** The 7 choices of "Choisir un jour". */
    fun dayChoices(today: LocalDate): List<LocalDate> = (0L..6L).map(today::plusDays)

    /**
     * First opening of the day. What was not done moves to today, ahead of today's own lines; the third time it goes
     * to "Plus tard". A long absence is one single slip. Calling it twice on the same day changes nothing.
     */
    fun rollOver(plan: List<PlanItem>, today: LocalDate): List<PlanItem> {
        val late = plan.filter { it.todo && it.day != null && it.day < today }
        if (late.isEmpty()) return plan
        val slipped = late.sortedWith(compareBy<PlanItem> { it.day }.then(lineOrder)).map { it.videoId }
        val staying = late.filter { it.slips + 1 < MAX_SLIPS }.mapTo(HashSet()) { it.videoId }
        val order = slipped.filter { it in staying } +
            plan.filter { it.todo && it.day == today }.sortedWith(lineOrder).map { it.videoId }
        val ord = order.withIndex().associate { (i, id) -> id to i + 1 }
        return plan.map {
            when {
                !it.todo || it.day == null || it.day > today -> it
                it.day == today -> it.copy(ord = ord.getValue(it.videoId))
                it.videoId in staying -> it.copy(day = today, ord = ord.getValue(it.videoId), slips = it.slips + 1)
                else -> it.copy(day = null, ord = 0, slips = MAX_SLIPS)
            }
        }
    }

    /**
     * Fills the next 14 days with the lessons of a book, in order. Run it again after each finished lesson, each
     * [rollOver] and each change of the rule: lines of the rule that did not slip are laid out afresh, so a late
     * lesson pushes the following ones instead of piling up.
     *
     * Lines placed by hand stay, and later lessons never come before them. A lesson that went to "Plus tard" after
     * 3 slips pauses the book until the person picks it up again. A removed lesson does not come back.
     * [lessons]: video ids in lesson order. [skip]: finished or dismissed.
     */
    fun refill(
        plan: List<PlanItem>,
        rule: PlanRule,
        lessons: List<String>,
        today: LocalDate,
        now: Long,
        skip: (String) -> Boolean,
    ): List<PlanItem> {
        val place = lessons.withIndex().associate { (i, id) -> id to i }
        val mine = plan.filter { it.todo && it.ruleId == rule.id && it.day != null }
        val slipped = mine.filter { it.slips > 0 && it.day!! <= today && !skip(it.videoId) }
            .sortedBy { place[it.videoId] ?: Int.MAX_VALUE }.take(rule.perDay.coerceAtLeast(0))
            .mapTo(HashSet()) { it.videoId }
        val old = mine.filter { !rule.active || it.videoId !in slipped }.associateBy { it.videoId }
        val out = plan.filterTo(ArrayList()) { !(it.todo && it.videoId in old) }
        if (!rule.active || rule.days.isEmpty() || rule.perDay <= 0) return out

        val waiting = out.filter { it.todo }.associateBy { it.videoId }
        val removed = out.filter { it.state == PlanState.REMOVED && it.ruleId == rule.id }.mapTo(HashSet()) { it.videoId }
        val used = HashMap<LocalDate, Int>()
        out.filter { it.ruleId == rule.id && it.day != null }.forEach { used.merge(it.day!!, 1, Int::plus) }
        val ords = HashMap<LocalDate, Int>()
        plan.forEach { p -> p.day?.let { ords.merge(it, p.ord, ::maxOf) } }

        val last = today.plusDays(RULE_DAYS - 1)
        var day = maxOf(today, rule.fromDay)
        for (id in lessons.distinct()) {
            if (skip(id) || id in removed) continue
            val there = waiting[id]
            if (there?.day != null) {
                day = maxOf(day, there.day)
                if (there.ruleId != rule.id) used.merge(there.day, 1, Int::plus)
                continue
            }
            if (there != null && there.slips >= MAX_SLIPS) break
            while (day <= last && (day.dayOfWeek !in rule.days || (used[day] ?: 0) >= rule.perDay)) day = day.plusDays(1)
            if (day > last) break
            used.merge(day, 1, Int::plus)
            val before = old[id] ?: there
            val ord = if (before?.day == day) before.ord else (ords[day] ?: 0) + 1
            ords.merge(day, ord, ::maxOf)
            if (there != null) out.remove(there)
            out += (before ?: PlanItem(id, createdAt = now)).copy(day = day, ord = ord, slips = 0, ruleId = rule.id)
        }
        return out
    }

    /** What is late shows under today, without a word about it. */
    fun upcoming(plan: List<PlanItem>, today: LocalDate): Upcoming {
        val days = plan.filter { it.todo && it.day != null }.groupBy { maxOf(it.day!!, today) }.toSortedMap()
            .map { (day, items) -> PlanDay(day, items.sortedWith(compareBy<PlanItem> { it.day }.then(lineOrder))) }
        val (week, after) = days.partition { it.day < today.plusDays(7) }
        return Upcoming(week, after, laterOldestFirst(plan))
    }

    fun laterOldestFirst(plan: List<PlanItem>): List<PlanItem> =
        plan.filter { it.todo && it.day == null }.sortedWith(compareBy<PlanItem> { it.createdAt }.thenBy { it.videoId })

    private val lineOrder: Comparator<PlanItem> = compareBy<PlanItem> { it.ord }.thenBy { it.createdAt }.thenBy { it.videoId }

    private fun nextOrd(plan: List<PlanItem>, day: LocalDate) = (plan.filter { it.day == day }.maxOfOrNull { it.ord } ?: 0) + 1

    private fun change(plan: List<PlanItem>, videoId: String, how: (PlanItem) -> PlanItem) =
        plan.map { if (it.todo && it.videoId == videoId) how(it) else it }
}
