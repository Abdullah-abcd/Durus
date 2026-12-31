package com.durus.core.cards

/**
 * One session: a fixed number of cards, no time limit. Immutable. Leaving it needs nothing: every answer is already saved.
 * A card answered « À revoir » comes back once, at the end, without counting.
 */
data class CardSession(
    val queue: List<Card>,
    /** The number of lines at the top: it never changes during the session. */
    val size: Int,
    /** Lines filled. */
    val done: Int = 0,
    /** Cards that came back, still to answer: they are the last ones of [queue]. */
    val again: Int = 0,
    /** Words seen for the first time, in order. */
    val newWords: List<Card> = emptyList(),
) {
    /** The card to show; null when it is over. */
    val current: Card? get() = queue.firstOrNull()
    val over: Boolean get() = queue.isEmpty()

    /** The card on screen is back: show that it does not count. */
    val isAgain: Boolean get() = queue.isNotEmpty() && queue.size <= again

    /** « 3 sur 10 » */
    val position: Int get() = if (isAgain || over) size else done + 1

    /** The bigger line in the middle; null when the session is too short to have one. */
    val milestone: Int? get() = if (size >= MIN_FOR_MILESTONE) size / 2 else null

    /** « environ 3 min » */
    val aboutMinutes: Int get() = (size * SECONDS_PER_CARD + 59) / 60

    /** After [Evening.answer]. An answer for another card than the one on screen (double touch) changes nothing. */
    fun answered(reviewed: Reviewed): CardSession {
        val card = current ?: return this
        if (reviewed.card.guid != card.guid) return this
        val rest = queue.drop(1)
        if (isAgain) return copy(queue = rest, again = again - 1)
        val back = reviewed.log.rating == Rating.AGAIN
        return copy(
            queue = if (back) rest + reviewed.card else rest,
            done = done + 1,
            again = if (back) again + 1 else again,
            newWords = if (card.memory == null) newWords + reviewed.card else newWords,
        )
    }

    /** « La phrase est fausse », or its « Annuler »: the card on screen goes on, changed. */
    fun changed(card: Card): CardSession = copy(queue = queue.map { if (it.guid == card.guid) card else it })

    /** « Je le connais » during a session: the line is filled, the card does not come back. */
    fun skipped(): CardSession = when {
        over -> this
        isAgain -> copy(queue = queue.drop(1), again = again - 1)
        else -> copy(queue = queue.drop(1), done = done + 1)
    }

    /** A card taken out of the way by [aside]. [again]: it had already come back once. */
    data class Aside(val card: Card, val again: Boolean)

    /** Without looking, a card that has nothing to be heard: it waits, unanswered, and does not count. */
    fun aside(): CardSession = if (over) this else copy(queue = queue.drop(1), again = if (isAgain) again - 1 else again)

    /** The cards of [aside] are there again, just after the card on screen. Those that had come back stay the last ones. */
    fun rejoined(cards: List<Aside>): CardSession {
        if (cards.isEmpty()) return this
        val fresh = queue.dropLast(again)
        val (late, first) = cards.partition { it.again }
        return copy(queue = fresh.take(1) + first.map { it.card } + fresh.drop(1) + queue.takeLast(again) + late.map { it.card }, again = again + late.size)
    }

    companion object {
        const val SECONDS_PER_CARD = 18
        private const val MIN_FOR_MILESTONE = 6

        internal fun of(cards: List<Card>) = cards.distinctBy { it.guid }.let { CardSession(it, it.size) }
    }
}
