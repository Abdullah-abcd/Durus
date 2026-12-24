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

        /**
         * Worked out again from the journal each time. [waiting]: cards a session would show now, 0 = nothing: the step
         * of the words then does not exist, unless some were done today. The words are done with 10 cards, or with none left.
         *
         * It says nothing about whether the day counts: that stays the rule of [Progress.doneDays], which is easier.
         */
        fun of(today: LocalDate, journal: List<JournalEntry>, waiting: Int, later: Boolean = false): DayPath {
            val now = journal.filter { it.day == today }
            val watched = now.any { it.type == JournalType.LESSON_DONE }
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
