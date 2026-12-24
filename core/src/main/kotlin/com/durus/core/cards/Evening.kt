package com.durus.core.cards

import com.durus.core.util.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The two buttons of a card. */
enum class Answer(val rating: Rating) {
    /** « À revoir » */
    REVIEW_AGAIN(Rating.AGAIN),

    /** « Je sais » */
    KNOW(Rating.GOOD),
}

data class Reviewed(val card: Card, val log: ReviewLog)

/**
 * Evening cards. Days are the days of the phone's calendar, not blocks of 24 hours: a card seen at 21:30
 * and again the next day at 21:00 counts as one day.
 */
class Evening(
    private val scheduler: Scheduler,
    private val clock: Clock,
    private val zone: ZoneId,
    private val newPerDay: Int = 5,
    private val maxMs: Long = 3 * 60_000L,
) {
    fun answer(card: Card, answer: Answer): Reviewed {
        val now = clock.now()
        val elapsed = elapsedDays(card, now)
        val next = scheduler.review(card.memory, answer.rating, elapsed)
        val due = Instant.ofEpochMilli(now).atZone(zone).plusDays(next.intervalDays.toLong()).toInstant().toEpochMilli()
        val forgot = card.memory != null && answer == Answer.REVIEW_AGAIN
        return Reviewed(
            card.copy(
                state = CardState.REVIEW, memory = next.memory, dueAt = due, lastReviewAt = now,
                reps = card.reps + 1, lapses = card.lapses + if (forgot) 1 else 0,
            ),
            ReviewLog(card.guid, now, answer.rating, elapsed, next.intervalDays, card.memory),
        )
    }

    /**
     * Tonight's cards: those due before the end of the day, the most fragile first, then the new words, the most
     * frequent first. [firstReviews] = times of the first reviews (logs with `before == null`), any period.
     * [rankOf] = frequency rank of a lemma, null if it is not in the list.
     */
    fun start(cards: List<Card>, firstReviews: List<Long>, rankOf: (String) -> Int?): EveningSession {
        val now = clock.now()
        val today = day(now)
        val due = cards.filter { it.state == CardState.REVIEW && it.memory != null && day(it.dueAt) <= today }
            .map { it to scheduler.retrievability(it.memory!!, elapsedDays(it, now)) }
            .sortedWith(compareBy({ it.second }, { it.first.dueAt }, { it.first.guid }))
            .map { it.first }
        val newLeft = (newPerDay - firstReviews.count { day(it) == today }).coerceAtLeast(0)
        val new = cards.filter { it.state == CardState.NEW }
            .sortedWith(compareBy({ rankOf(it.lemma) ?: Int.MAX_VALUE }, { it.createdAt }, { it.guid }))
            .take(newLeft)
        return EveningSession(due + new, now, maxMs)
    }

    private fun day(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()

    private fun elapsedDays(card: Card, now: Long): Int = card.lastReviewAt
        ?.let { ChronoUnit.DAYS.between(day(it), day(now)).coerceIn(0, 36500).toInt() } ?: 0
}

/** Immutable. The time limit is looked at between two cards only: a card on screen can always be answered. */
data class EveningSession(val queue: List<Card>, val startedAt: Long, val maxMs: Long, val done: Int = 0) {
    /** The card to show, null when it is over (« C'est tout pour ce soir. »). */
    val current: Card? get() = queue.firstOrNull()

    /** After an answer: next card, or the end if the time is up. */
    fun next(now: Long): EveningSession = copy(
        queue = if (now - startedAt >= maxMs) emptyList() else queue.drop(1),
        done = if (queue.isEmpty()) done else done + 1,
    )
}
