package com.durus.core.progress

import java.time.LocalDate

enum class PathStep { WATCH, WORDS, FINISHED }

/** LATER: « Plus tard » was touched. It is not a reproach and nothing else changes. */
enum class PathState { DONE, CURRENT, TODO, LATER }

data class PathDot(val step: PathStep, val state: PathState)

/** « Le jour en trois pas » (EXPERIENCE-2 §6). */
data class DayPath(val dots: List<PathDot>, val words: Int) {
    val current: PathStep? get() = dots.firstOrNull { it.state == PathState.CURRENT }?.step
    val finished: Boolean get() = dots.last().state == PathState.DONE

    companion object {
        private const val SESSION = 10
        /** The step of the day: a whole lesson, or this much of a longer one. */
        const val STEP_SECONDS = 15 * 60
        /** Up to here, what is left of a lesson is offered whole. */
        const val WHOLE_SECONDS = 20 * 60

        /** At least [seconds] listened in [entries]. */
        fun takes(entries: List<JournalEntry>, seconds: Long): Boolean = entries.sumOf { it.listened } >= seconds

        /** Seconds listened today on the lessons that [counts]. */
        fun listened(today: LocalDate, journal: List<JournalEntry>, counts: (String) -> Boolean = { true }): Long =
            journal.filter { it.day == today && counts(it.ref) }.sumOf { it.listened }

        /** The video of the day: a lesson finished, or [STEP_SECONDS] listened. The next day, the player goes on where it stopped. */
        fun watched(today: LocalDate, journal: List<JournalEntry>, counts: (String) -> Boolean = { true }): Boolean =
            journal.any { it.day == today && it.type == JournalType.LESSON_DONE && counts(it.ref) } || listened(today, journal, counts) >= STEP_SECONDS

        /**
         * Worked out again from the journal each time. [waiting]: cards a session would show now, 0 = nothing: the step
         * of the words then does not exist, unless some were done today. The words are done with 10 cards, or with none left.
         *
         * The day is complete when the video ([watched], on the lessons that [counts]) and the words are done.
         * It says nothing about whether the day counts in the week: that stays the rule of [Progress.doneDays], which is easier.
         */
        fun of(today: LocalDate, journal: List<JournalEntry>, waiting: Int, later: Boolean = false, counts: (String) -> Boolean = { true }): DayPath {
            val now = journal.filter { it.day == today }
            val watched = watched(today, now, counts)
            val reviewed = now.filter { it.type == JournalType.CARD_REVIEW }.distinctBy { it.ref }.size
            val wordsDone = reviewed > 0 && (waiting <= 0 || reviewed >= SESSION)
            val hasWords = reviewed > 0 || waiting > 0
            val dots = ArrayList<PathDot>()
            dots += PathDot(PathStep.WATCH, if (watched) PathState.DONE else PathState.CURRENT)
            if (hasWords) dots += PathDot(
                PathStep.WORDS,
                when {
                    wordsDone -> PathState.DONE
                    later -> PathState.LATER
                    watched -> PathState.CURRENT
                    else -> PathState.TODO
                },
            )
            val all = watched && (!hasWords || wordsDone)
            dots += PathDot(PathStep.FINISHED, if (all) PathState.DONE else PathState.TODO)
            return DayPath(dots, waiting.coerceAtLeast(0))
        }
    }
}
