package com.durus.core.cards

import com.durus.core.words.SenseState
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EveningTest {
    private val zone = ZoneId.of("Europe/Paris")
    private var now = at("2026-12-24T21:30")
    private val evening = Evening(Fsrs6(), { now }, zone)

    private fun at(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()

    private fun card(lemma: String, state: CardState = CardState.NEW, s: Double = 5.0, due: String? = null, last: String? = null) =
        Card(
            guid = Card.guidOf(lemma), lemma = lemma, surface = lemma, senseFr = lemma, senseState = SenseState.OK, sentenceAr = lemma, videoId = "v", startMs = 0, endMs = 1,
            state = state, memory = if (state == CardState.REVIEW) Memory(s, 5.0) else null,
            dueAt = due?.let(::at) ?: 0, lastReviewAt = last?.let(::at), createdAt = 0,
        )

    private fun CardSession?.lemmas() = this?.queue.orEmpty().map { it.lemma }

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

    private val rank = { l: String -> l.drop(1).toIntOrNull() }
    private fun new(n: Int) = (1..n).map { card("w$it") }
    private fun due(n: Int) = (1..n).map { card("d$it", CardState.REVIEW, it.toDouble(), "2026-12-24T08:00", "2026-12-20T21:00") }
    private fun evening(perDay: Int) = Evening(Fsrs6(), { now }, zone, SessionRules(perDay))

    @Test
    fun `ten cards, five new at most, none when ten wait`() {
        assertEquals(5, evening.start(new(20), emptyList(), rank)!!.size)
        assertEquals((1..10).map { "d$it" }, evening.start(due(14) + new(20), emptyList(), rank).lemmas())
        assertEquals((1..7).map { "d$it" } + listOf("w1", "w2", "w3"), evening.start(due(7) + new(20), emptyList(), rank).lemmas())
        assertEquals(8, evening.start(due(3) + new(20), emptyList(), rank)!!.size)
        assertNull(evening.start(emptyList(), emptyList(), rank))
        assertEquals(10, evening.available(due(14), emptyList()))
    }

    @Test
    fun `the limit of the day over several sessions`() {
        val today = listOf(at("2026-12-24T00:05"), at("2026-12-24T09:00"), at("2026-12-23T23:59"))
        assertEquals(listOf("w1", "w2", "w3"), evening(5).start(new(9), today, rank).lemmas())
        assertEquals(5, evening(15).more(new(9), List(10) { now }, rank)!!.size)
        assertNull(evening(10).more(new(9), List(10) { now }, rank))
        assertNull("the limit was lowered during the day", evening(5).more(new(9), List(10) { now }, rank))
        assertEquals("cards to review do not depend on it", 3, evening(5).more(due(3), List(10) { now }, rank)!!.size)
        assertEquals((1..5).map { "d$it" }, evening.more(due(12) + new(9), emptyList(), rank).lemmas())
    }

    @Test
    fun `a card to see again comes back once and does not count`() {
        var s = evening.start(due(2) + new(1), emptyList(), rank)!!
        val first = s.current!!
        s = s.answered(evening.answer(first, Answer.REVIEW_AGAIN))
        assertEquals("a double touch changes nothing", s, s.answered(evening.answer(first, Answer.KNOW)))
        assertEquals(2 to 1, s.position to s.done)
        s = s.answered(evening.answer(s.current!!, Answer.KNOW))
        s = s.answered(evening.answer(s.current!!, Answer.REVIEW_AGAIN))
        assertEquals("3 sur 3", 3 to 3, s.position to s.done)
        assertTrue(s.isAgain)
        assertEquals("with its new memory, not the old one", 1, s.current!!.reps)
        s = s.answered(evening.answer(s.current!!, Answer.REVIEW_AGAIN))
        assertEquals("w1", s.current!!.lemma)
        s = s.answered(evening.answer(s.current!!, Answer.KNOW))
        assertTrue(s.over)
        assertEquals(3, s.done)
        assertEquals("the word is new once", listOf("w1"), s.newWords.map { it.lemma })
    }

    @Test
    fun `random sessions always end with every line filled`() {
        val r = Random(5)
        repeat(300) {
            val cards = (due(r.nextInt(14)) + new(r.nextInt(14))).associateByTo(LinkedHashMap()) { c -> c.guid }
            val firsts = ArrayList<Long>()
            val e = evening(SessionRules.NEW_PER_DAY_CHOICES.random(r))
            var session = e.start(cards.values.toList(), firsts, rank)
            var guard = 0
            while (session != null) {
                assertTrue(session.size <= 10 && session.queue.count { c -> c.memory == null } <= 5)
                var s: CardSession = session
                var steps = 0
                while (!s.over) {
                    val answer = e.answer(s.current!!, if (r.nextInt(3) == 0) Answer.REVIEW_AGAIN else Answer.KNOW)
                    if (answer.log.before == null) firsts += now
                    cards[answer.card.guid] = answer.card
                    s = s.answered(answer)
                    assertTrue(s.done <= s.size && ++steps <= 2 * s.size)
                }
                assertEquals(s.size, s.done)
                session = e.more(cards.values.toList(), firsts, rank)
                assertTrue("it must end", ++guard < 10)
            }
            assertTrue(cards.values.none { c -> c.state == CardState.REVIEW && c.dueAt <= now })
        }
    }

    @Test
    fun `the words of the lesson, completed by reviews only`() {
        val lesson = (1..7).map { card("l$it").copy(videoId = "tonight") }
        val all = due(8) + new(5) + lesson
        assertEquals((1..5).map { "l$it" } + (1..5).map { "d$it" }, evening.startLesson("tonight", all, emptyList(), rank).lemmas())
        assertEquals((1..8).map { "d$it" }, evening.startLesson("none", all, emptyList(), rank).lemmas())
        assertNull(evening.startLesson("none", new(5), emptyList(), rank))
        assertEquals((1..10).map { "d$it" }, evening.startLesson("tonight", due(12) + lesson, emptyList(), rank).lemmas())
        assertEquals(listOf("l1"), evening(5).startLesson("tonight", lesson, List(4) { now }, rank).lemmas())
    }

    @Test
    fun `a word known or without a sense is not in the sessions`() {
        val missing = card("b").copy(senseFr = null, senseState = SenseState.MISSING)
        assertNull(evening.start(listOf(card("a").known(), missing), emptyList(), rank))
    }

    @Test
    fun `a wrong sentence is put aside, the word stays`() {
        val card = card("a").copy(endMs = 5000, audioPath = "/a.m4a")
        val s = evening.start(listOf(card), emptyList(), rank)!!
        val aside = s.changed(card.setAside(SentenceFault.SOUND_CUT))
        assertEquals(CardFace.WORD_ONLY, aside.current!!.face)
        assertEquals(SoundSource.NONE, soundOf(aside.current!!, true) { true })
        assertEquals(SentenceFault.SOUND_CUT, evening.answer(aside.current!!, Answer.KNOW).card.fault)
        assertEquals(card, aside.current!!.restoreSentence())
        assertEquals(CardFace.WORD_ONLY, card.copy(sentenceAr = " ").face)
    }

    @Test
    fun `the three cases of sound`() {
        val card = card("a").copy(endMs = 5000, audioPath = "/a.m4a")
        assertEquals(SoundSource.FILE, soundOf(card, false) { it == "/a.m4a" })
        assertEquals("the file was deleted", SoundSource.PLAYER, soundOf(card, true) { false })
        assertEquals(SoundSource.NONE, soundOf(card, false) { false })
        assertEquals(SoundSource.NONE, soundOf(card.copy(audioPath = null, endMs = 0), true) { true })
    }

    @Test
    fun `sound and sentence are never both off`() {
        val noSound = CardShow().withSound(false)
        assertTrue(noSound.sentence && !noSound.sound)
        assertEquals(CardShow(sentence = false), noSound.withSentence(false))
        assertEquals(noSound, CardShow().withSentence(false).withSound(false))
    }

    @Test
    fun `the numbers of the entry card`() {
        val s = evening.start(due(10), emptyList(), rank)!!
        assertEquals(3 to 5, s.aboutMinutes to s.milestone)
        assertFalse(s.over)
        assertNull(evening.start(due(3), emptyList(), rank)!!.milestone)
        assertEquals(1, s.skipped().done)
    }
}
