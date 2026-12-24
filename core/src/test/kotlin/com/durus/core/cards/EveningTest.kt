package com.durus.core.cards

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EveningTest {
    private val zone = ZoneId.of("Europe/Paris")
    private var now = at("2026-12-24T21:30")
    private val evening = Evening(Fsrs6(), { now }, zone)

    private fun at(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()

    private fun card(lemma: String, state: CardState = CardState.NEW, s: Double = 5.0, due: String? = null, last: String? = null) =
        Card(
            guid = Card.guidOf(lemma), lemma = lemma, surface = lemma, sentenceAr = lemma, videoId = "v", startMs = 0, endMs = 1,
            state = state, memory = if (state == CardState.REVIEW) Memory(s, 5.0) else null,
            dueAt = due?.let(::at) ?: 0, lastReviewAt = last?.let(::at), createdAt = 0,
        )

    private fun EveningSession.lemmas() = queue.map { it.lemma }

    @Test
    fun `the two buttons`() {
        val known = evening.answer(card("a"), Answer.KNOW)
        assertEquals(CardState.REVIEW, known.card.state)
        assertEquals(at("2026-12-26T21:30"), known.card.dueAt)
        assertEquals(ReviewLog(known.card.guid, now, Rating.GOOD, 0, 2, null), known.log)
        assertEquals(1 to 0, known.card.reps to known.card.lapses)

        val again = evening.answer(card("a"), Answer.REVIEW_AGAIN)
        assertEquals(at("2026-12-25T21:30"), again.card.dueAt)
        assertEquals("not yet learnt, so not forgotten", 0, again.card.lapses)

        now = at("2026-12-26T21:00")
        val forgotten = evening.answer(known.card, Answer.REVIEW_AGAIN)
        assertEquals(1, forgotten.card.lapses)
        assertEquals("calendar days, not 24 h blocks", 2, forgotten.log.elapsedDays)
        assertEquals(known.card.memory, forgotten.log.before)
    }

    @Test
    fun `clock change and clock set back`() {
        now = at("2026-03-28T21:30")
        val card = evening.answer(card("a"), Answer.REVIEW_AGAIN).card
        assertEquals(at("2026-03-29T21:30"), card.dueAt)
        now = at("2026-03-20T10:00")
        assertEquals(0, evening.answer(card, Answer.KNOW).log.elapsedDays)
    }

    @Test
    fun `due cards first, the most fragile first, then new words by frequency`() {
        val cards = listOf(
            card("rare"), card("unknown"), card("frequent"),
            card("solid", CardState.REVIEW, 50.0, "2026-12-24T08:00", "2026-12-20T21:00"),
            card("fragile", CardState.REVIEW, 1.0, "2026-12-24T23:50", "2026-12-20T21:00"),
            card("tomorrow", CardState.REVIEW, 1.0, "2026-12-25T00:10", "2026-12-20T21:00"),
            card("known", CardState.KNOWN), card("off", CardState.SUSPENDED),
        )
        val session = evening.start(cards, emptyList()) { mapOf("rare" to 900, "frequent" to 3)[it] }
        assertEquals(listOf("fragile", "solid", "frequent", "rare", "unknown"), session.lemmas())
    }

    @Test
    fun `five new words a day, even in several sessions`() {
        val cards = (1..9).map { card("w$it") }
        val rank = { l: String -> l.drop(1).toInt() }
        assertEquals(5, evening.start(cards, emptyList(), rank).queue.size)
        val today = listOf(at("2026-12-24T00:05"), at("2026-12-24T09:00"), at("2026-12-23T23:59"))
        assertEquals(listOf("w1", "w2", "w3"), evening.start(cards, today, rank).lemmas())
        assertEquals(0, evening.start(cards, List(7) { now }, rank).queue.size)
    }

    @Test
    fun `three minutes, and the card on screen can still be answered`() {
        val start = evening.start((1..5).map { card("w$it") }, emptyList()) { 1 }
        val second = start.next(now + 179_999)
        assertEquals(1, second.done)
        assertEquals(4, second.queue.size)
        val over = second.next(now + 180_000)
        assertNull(over.current)
        assertEquals(2, over.done)
        assertEquals(over, over.next(now + 200_000))
    }

    @Test
    fun `a word marked known leaves the sessions`() {
        assertEquals(0, evening.start(listOf(card("a").known()), emptyList()) { 1 }.queue.size)
    }
}
