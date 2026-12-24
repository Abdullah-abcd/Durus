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

/** The numbers of a session (EXPERIENCE-2 §1.4). [newPerDay] is the only setting: 5, 10 or 15. */
data class SessionRules(val newPerDay: Int = 10) {
    companion object {
        const val SIZE = 10
        const val MORE = 5
        const val NEW_PER_SESSION = 5
        val NEW_PER_DAY_CHOICES = listOf(5, 10, 15)
    }
}

/**
 * Evening cards. Days are the days of the phone's calendar, not blocks of 24 hours: a card seen at 21:30
 * and again the next day at 21:00 counts as one day.
 *
 * In every function, [cards] is the whole list as saved now, and `firstReviews` the times of the first reviews (logs with
 * `before == null`), any period. `rankOf` = frequency rank of a lemma, null if it is not in the list.
 */
class Evening(
    private val scheduler: Scheduler,
    private val clock: Clock,
    private val zone: ZoneId,
    private val rules: SessionRules = SessionRules(),
) {
    fun answer(card: Card, answer: Answer, origin: ReviewOrigin? = null): Reviewed {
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
            ReviewLog(card.guid, now, answer.rating, elapsed, next.intervalDays, card.memory, origin),
        )
    }

    /** « Réviser »: 10 cards at most. Null when there is nothing. */
    fun start(cards: List<Card>, firstReviews: List<Long>, rankOf: (String) -> Int?): CardSession? =
        session(waiting(cards, firstReviews, rankOf), SessionRules.SIZE)

    /** « Encore 5 », proposed as long as it is not null. */
    fun more(cards: List<Card>, firstReviews: List<Long>, rankOf: (String) -> Int?): CardSession? =
        session(waiting(cards, firstReviews, rankOf), SessionRules.MORE)

    /**
     * « Les mots de cette leçon » (§6): the new words kept from [videoId] first, then cards to review up to 10. Never a word
     * from another lesson, and no new word at all when 10 cards already wait.
     */
    fun startLesson(videoId: String, cards: List<Card>, firstReviews: List<Long>, rankOf: (String) -> Int?): CardSession? {
        val w = waiting(cards, firstReviews, rankOf)
        val words = if (w.due.size >= SessionRules.SIZE) emptyList() else
            w.new.filter { it.videoId == videoId }.take(minOf(w.newLeft, SessionRules.NEW_PER_SESSION))
        return (words + w.due.take(SessionRules.SIZE - words.size)).ifEmpty { null }?.let { CardSession.of(it) }
    }

    /** How many cards « Réviser » would show, for the entry card and the path of the day. */
    fun available(cards: List<Card>, firstReviews: List<Long>): Int = start(cards, firstReviews) { null }?.size ?: 0

    private class Waiting(val due: List<Card>, val new: List<Card>, val newLeft: Int)

    /** Due before the end of the day, the most fragile first; new words, the most frequent first. */
    private fun waiting(cards: List<Card>, firstReviews: List<Long>, rankOf: (String) -> Int?): Waiting {
        val now = clock.now()
        val today = day(now)
        val shown = cards.filter { it.hasSense }
        val due = shown.filter { it.state == CardState.REVIEW && it.memory != null && day(it.dueAt) <= today }
            .map { it to scheduler.retrievability(it.memory!!, elapsedDays(it, now)) }
            .sortedWith(compareBy({ it.second }, { it.first.dueAt }, { it.first.guid }))
            .map { it.first }
        val new = shown.filter { it.state == CardState.NEW }
            .sortedWith(compareBy({ rankOf(it.lemma) ?: Int.MAX_VALUE }, { it.createdAt }, { it.guid }))
        return Waiting(due, new, (rules.newPerDay - firstReviews.count { day(it) == today }).coerceAtLeast(0))
    }

    private fun session(w: Waiting, size: Int): CardSession? {
        val due = w.due.take(size)
        // With 10 cards waiting, no new word is added: the load settles by itself.
        val new = if (w.due.size >= SessionRules.SIZE) 0 else minOf(size - due.size, w.newLeft, SessionRules.NEW_PER_SESSION)
        return (due + w.new.take(new)).ifEmpty { null }?.let { CardSession.of(it) }
    }

    private fun day(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()

    private fun elapsedDays(card: Card, now: Long): Int = card.lastReviewAt
        ?.let { ChronoUnit.DAYS.between(day(it), day(now)).coerceIn(0, 36500).toInt() } ?: 0
}
