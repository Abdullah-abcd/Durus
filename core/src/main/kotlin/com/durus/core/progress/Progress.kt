package com.durus.core.progress

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** The three totals. Built only from an append-only journal, by sums and distinct counts: they can only grow. */
data class Totals(val lessons: Int, val listenedSec: Long, val words: Int) {
    val hours: Long get() = listenedSec / 3600
}

/** One dot of the week strip. */
data class WeekDot(val day: LocalDate, val done: Boolean, val today: Boolean, val future: Boolean)

/** "4 jours cette semaine". No streak, nothing about missed days. */
data class Week(val dots: List<WeekDot>) {
    val doneDays: Int get() = dots.count { it.done }
    fun reached(goalDays: Int) = doneDays >= goalDays
}

/** One dot of "Déjà fait". Refs are in the order they happened. */
data class TimelineDay(
    val day: LocalDate,
    val lessons: List<String>,
    val words: List<String>,
    val chapters: List<String>,
    val books: List<String>,
)

/** Everything shown about progress, worked out again from the journal each time (EXPERIENCE §8). */
class Progress(private val journal: List<JournalEntry>) {
    /** 3 minutes listened, or a finished lesson, or 3 different cards reviewed. Nothing else counts. */
    val doneDays: Set<LocalDate> by lazy {
        journal.groupBy { it.day }.filterValues { day ->
            day.any { it.type == JournalType.LESSON_DONE } ||
                day.sumOf { it.listened } >= DAY_SECONDS ||
                refs(day, JournalType.CARD_REVIEW).size >= DAY_CARDS
        }.keys.toSortedSet()
    }

    /** A lesson finished twice counts once. */
    val totals: Totals by lazy {
        Totals(refs(journal, JournalType.LESSON_DONE).size, journal.sumOf { it.listened }, refs(journal, JournalType.WORD_KNOWN).size)
    }

    fun week(today: LocalDate, firstDay: DayOfWeek = DayOfWeek.MONDAY): Week {
        val start = today.with(TemporalAdjusters.previousOrSame(firstDay))
        return Week((0L..6L).map { start.plusDays(it) }.map { WeekDot(it, it in doneDays, it == today, it > today) })
    }

    /** Newest first. Days that are not done are simply absent: the line tightens, it shows no gap. */
    val timeline: List<TimelineDay> by lazy {
        val byDay = journal.groupBy { it.day }
        doneDays.sortedDescending().map { day ->
            val lines = byDay.getValue(day).sortedBy { it.at }
            TimelineDay(
                day,
                refs(lines, JournalType.LESSON_DONE),
                refs(lines, JournalType.WORD_KNOWN),
                refs(lines, JournalType.CHAPTER_DONE),
                refs(lines, JournalType.BOOK_DONE),
            )
        }
    }

    /** Whole minutes per subject. A lesson with two subjects counts for both; one without a subject for none. */
    fun minutesBySubject(subjectsOf: (String) -> List<String>): Map<String, Long> {
        val seconds = HashMap<String, Long>()
        for (e in journal) if (e.listened > 0) subjectsOf(e.ref).distinct().forEach { seconds.merge(it, e.listened, Long::plus) }
        return seconds.mapValues { it.value / 60 }
    }

    /** "On reprend ici." after a few days away. Only yes or no: the number of missed days is never given. */
    fun comesBack(today: LocalDate): Boolean {
        val last = doneDays.maxOrNull() ?: return false
        return last.plusDays(AWAY_DAYS) < today
    }

    private fun refs(lines: List<JournalEntry>, type: JournalType): List<String> =
        lines.filter { it.type == type }.map { it.ref }.distinct()

    companion object {
        const val DAY_SECONDS = 180L
        const val DAY_CARDS = 3
        const val AWAY_DAYS = 3L
    }
}
