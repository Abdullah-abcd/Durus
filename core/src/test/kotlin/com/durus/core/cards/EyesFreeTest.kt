package com.durus.core.cards

import com.durus.core.util.Clock
import com.durus.core.words.SenseState
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.durus.core.cards.EyesFreeState.Phase

/** « Sans regarder » in virtual time: docs/refonte/SANS-REGARDER.md §10, line by line. No sound is made. */
class EyesFreeTest {
    private fun card(name: String, new: Boolean = false, phrase: Boolean = false, tr: String? = "la phrase") = Card(
        guid = name, lemma = if (phrase) "phrase:$name" else name, surface = name, senseFr = "sens $name", senseState = SenseState.OK, sentenceAr = "جملة $name", sentenceTr = tr, videoId = "v", startMs = 0, endMs = 3_000,
        state = if (new) CardState.NEW else CardState.REVIEW, memory = if (new) null else Memory(3.0, 5.0), dueAt = 5, lastReviewAt = if (new) null else 1, reps = if (new) 0 else 4, createdAt = 0,
    )

    /** A phone: the words last [WORD], a sentence [SENTENCE], everything else [SAID]. [stored] is what the database holds. */
    private inner class Phone(
        vararg cards: Card, arabic: Boolean = true, first: Boolean = false, var sound: Set<String> = cards.map { it.guid }.toSet(), canSay: (Card) -> Boolean = { true },
    ) : EyesFreeHands {
        var now = 1_000_000L
        val heard = ArrayList<String>()
        val said = ArrayList<Saying>(); val looked = ArrayList<String>()
        val stored = cards.associateBy { it.guid }.toMutableMap()
        val log = ArrayList<ReviewLog>()
        var state: EyesFreeState? = null
        var offline = false; var call = false; var talkBack = false; var taught = 0; var present = 0
        var readyAfter: Long? = 0
        var broken: Line? = null
        /** From the order to the first sound. */
        var lag = 0L
        private var queue = ArrayList<Pair<Long, () -> Unit>>()
        private var wake: Long? = null
        private var playing = 0
        private val evening = Evening(Fsrs6(), Clock { now }, ZoneId.of("UTC"))
        val mode = EyesFree(CardSession(cards.toList(), cards.size), this, Clock { now }, arabic, canSay, first, { talkBack })
        val phase get() = mode.state.phase
        val at get() = mode.state.session

        override fun look(turn: Int, card: Card, next: Card?, before: Card?) { looked += "${card.guid}<${before?.guid}"; readyAfter?.let { queue += now + it to { mode.ready(turn, Hearing(card.guid in sound, offline && card.guid !in sound)) } } }
        override fun online() = !offline
        override fun play(turn: Int, card: Card?, lines: List<Line>) {
            val mine = ++playing
            var t = now + lag
            for (l in lines) {
                if (l == broken || l is Line.Said && broken is Line.Said) { queue += t to { if (mine == playing) mode.lost(turn, l) }; return }
                queue += t to { if (mine == playing) when (l) { is Line.Said -> said += l.what; is Line.Silence -> heard += "${l.ms}"; else -> heard += "$l ${card!!.guid}" }.also { if (l !is Line.Silence) mode.sounding(turn) } }
                t += when (l) { Line.Word -> WORD; Line.Sound -> SENTENCE; is Line.Silence -> l.ms; else -> SAID }
            }
            queue += t to { if (mine == playing) mode.heard(turn) }
        }
        override fun beep(beep: Beep) { heard += beep.name }
        override fun hush() { playing++ }
        override fun wake(at: Long?) { wake = at }
        override fun takeSound() = !call
        override fun rate(card: Card, answer: Answer, origin: ReviewOrigin) = evening.answer(card, answer, origin)
        override fun keep(note: EyesFree.Note) { stored[note.before.guid] = note.reviewed.card; log += note.reviewed.log }
        override fun undo(note: EyesFree.Note) { stored[note.before.guid] = note.before; assertTrue(log.remove(note.reviewed.log)) }
        override fun present() { present++ }
        override fun taught() { taught++ }
        override fun changed(state: EyesFreeState) { this.state = state; assertEquals(state, mode.state) }

        fun pass(ms: Long) {
            val end = now + ms
            while (true) {
                val next = listOfNotNull(queue.minOfOrNull { it.first }, wake).minOrNull()?.takeIf { it <= end } ?: break
                now = maxOf(now, next)
                val due = queue.filter { it.first <= now }
                if (due.isNotEmpty()) { queue.remove(due.minBy { it.first }.also { it.second() }) } else { wake = null; mode.tick() }
            }
            now = end
        }
        fun until(phase: Phase, most: Long = 60_000): Long { val from = now; while (this.phase != phase) { if (now - from > most) throw AssertionError("never $phase, still ${this.phase}"); pass(1) }; return now - from }
        /** The person is not here. */
        fun silent(cards: Int) = repeat(cards) { until(Phase.WAIT); until(Phase.BEEP) }
        /** Touched to hear the answer, then nothing. */
        fun half() { until(Phase.THINK); pass(500); mode.tap(); until(Phase.BEEP); assertFalse(state!!.good) }
        fun know() { until(Phase.THINK); pass(500); mode.tap(); assertEquals(Phase.ANSWER, phase); pass(500); mode.tap(); assertEquals(Phase.BEEP, phase) }
    }
    private fun phone(n: Int = 5) = Phone(*Array(n) { card("c$it") }).also { it.mode.start() }

    // ---- 1 ----

    @Test fun `a click in each phase`() {
        val p = phone()
        assertEquals(Phase.ENTRY, p.phase); p.mode.tap(); assertEquals("0: nothing", Phase.ENTRY, p.phase)
        assertEquals(300, p.until(Phase.QUESTION)); p.pass(399); p.mode.tap(); assertEquals("1, before 400: nothing", Phase.QUESTION, p.phase)
        p.pass(401); p.mode.tap(); assertEquals("1: the answer at once", Phase.ANSWER, p.phase)
        p.pass(1); assertEquals("the question is cut, the sentence was never said", listOf("Word c0", "Sense c0"), p.heard)
        p.pass(298); p.mode.tap(); assertEquals("3, before 300: nothing", Phase.ANSWER, p.phase); assertEquals(0, p.log.size)
        p.pass(401); p.mode.tap(); assertEquals("3: known, and the voice is cut", Phase.BEEP, p.phase); assertTrue(p.state!!.good)
        assertEquals(ReviewOrigin.TAP to Rating.GOOD, p.log.single().let { it.origin to it.rating }); assertEquals("GOOD", p.heard.last())
        p.pass(405); p.mode.tap(); assertEquals("5: nothing", 1, p.log.size); assertEquals(Phase.BEEP, p.phase)
        assertEquals("sound and 300", 460 - 405L, p.until(Phase.ENTRY)); assertEquals("c1", p.state!!.card!!.guid)
    }
    @Test fun `a click while thinking is not an answer, one after the answer is`() {
        val p = phone(); p.until(Phase.THINK); p.pass(1_000); p.mode.tap(); assertEquals(Phase.ANSWER, p.phase); assertEquals(0, p.log.size)
        p.until(Phase.WAIT); assertEquals(2_000, p.state!!.waitMs); p.pass(1_999); p.mode.tap(); assertTrue(p.state!!.good); assertEquals(ReviewOrigin.TAP, p.log.single().origin)
        assertEquals("the counter", 1, p.at.done)
    }
    @Test fun `the length of each phase without a click`() {
        val p = phone(); p.until(Phase.QUESTION); assertEquals(WORD + 400 + SENTENCE, p.until(Phase.THINK)); assertEquals(4_000, p.until(Phase.ANSWER)); assertEquals(SAID, p.until(Phase.WAIT))
        assertEquals("2", 2_000, p.until(Phase.BEEP)); assertFalse(p.state!!.good); assertEquals(500, p.until(Phase.ENTRY))
        assertEquals(ReviewOrigin.SILENCE to Rating.AGAIN, p.log.single().let { it.origin to it.rating }); assertEquals("MISSED", p.heard.last())
    }

    // ---- 2 ----

    @Test fun `TalkBack has 4 seconds`() { val p = phone(); p.talkBack = true; p.until(Phase.WAIT); assertEquals(4_000, p.state!!.waitMs); assertEquals(4_000, p.until(Phase.BEEP)) }
    @Test fun `two clicks at 399 are one, at 401 two`() {
        for ((gap, answers) in listOf(399L to 0, 401L to 1)) {
            val p = phone(); p.until(Phase.THINK); p.mode.tap(); p.pass(gap); p.mode.tap(); assertEquals("$gap", answers, p.log.size)
        }
        val p = phone(); p.know(); p.pass(200); p.mode.back(); assertEquals("the middle then the bottom too", 1, p.log.size)
    }

    // ---- 3 ----

    @Test fun `going back gives the card exactly as it was, three times, and is dead on the first`() {
        val p = Phone(card("a"), card("b", new = true), card("c"), card("d")); val before = p.stored.toMap(); p.mode.start()
        p.mode.back(); assertEquals("dead and mute", Phase.ENTRY, p.phase); assertFalse(p.state!!.canGoBack); assertTrue(p.heard.isEmpty())
        p.know(); p.silent(1); p.know(); assertEquals(3, p.at.done); assertEquals(1, p.at.again); assertEquals(listOf("b"), p.at.newWords.map { it.guid })
        p.until(Phase.QUESTION); p.pass(500); assertEquals("d", p.at.current!!.guid)
        p.mode.back(); assertEquals("BACK", p.heard.last()); assertEquals(2, p.at.done); assertEquals(before["c"], p.stored["c"]); assertEquals("the card cut comes just after", listOf("c", "d", "b"), p.at.queue.map { it.guid })
        assertEquals(120, p.until(Phase.ENTRY)); p.pass(400); p.mode.back(); p.pass(450); p.mode.back()
        assertEquals(before, p.stored); assertTrue(p.log.isEmpty()); assertEquals(CardSession(listOf(card("a"), card("b", new = true), card("c"), card("d")), 4), p.at); assertFalse(p.state!!.canGoBack)
        p.pass(450); val n = p.heard.count { it == "BACK" }; p.mode.back(); assertEquals(n, p.heard.count { it == "BACK" })
        p.know(); assertEquals("and it goes on", 1, p.at.done)
    }
    @Test fun `going back in every phase, and at the end`() {
        for (phase in listOf(Phase.ENTRY, Phase.QUESTION, Phase.THINK, Phase.ANSWER, Phase.WAIT, Phase.BEEP)) {
            val p = phone(3); val a = p.stored["c0"]; p.know(); p.pass(100); if (phase == Phase.BEEP) p.until(Phase.WAIT); p.until(phase); p.pass(401 - 200); p.pass(if (phase == Phase.ENTRY) 0 else 210)
            p.mode.back(); val undone = if (phase == Phase.BEEP) "c1" else "c0"
            assertEquals("$phase", undone, p.at.current!!.guid); if (phase != Phase.BEEP) assertEquals(a, p.stored["c0"])
        }
        val p = phone(1); p.know(); p.until(Phase.ENDING); p.mode.back(); assertEquals("the last one too", "c0", p.at.current!!.guid); p.until(Phase.QUESTION)
    }
    @Test fun `a missed card comes back at the end without counting`() {
        val p = phone(2); p.silent(1); p.know(); p.until(Phase.QUESTION); assertTrue(p.at.isAgain); assertEquals("c0", p.state!!.card!!.guid); p.know(); p.until(Phase.OVER)
        assertEquals(listOf<Saying>(Saying.Done(1, 2)), p.said); assertTrue(p.at.over); assertEquals(3, p.log.size); assertFalse(p.state!!.awake)
    }

    // ---- 4 ----

    @Test fun `what is heard, case by case`() {
        fun heard(card: Card, sound: Boolean, arabic: Boolean) = Phone(card, arabic = arabic, sound = if (sound) setOf(card.guid) else emptySet()).also { it.mode.start(); it.pass(20_000) }.heard.takeWhile { it != "MISSED" }
        assertEquals("A", listOf("Word a", "400", "Sound a", "Sense a"), heard(card("a"), sound = true, arabic = true))
        assertEquals("B", listOf("Sound a", "Sense a", "300", "Translation a"), heard(card("a"), sound = true, arabic = false))
        assertEquals("B without a translation", listOf("Sound a", "Sense a"), heard(card("a", tr = null), sound = true, arabic = false))
        assertEquals("C", listOf("Word a", "700", "Word a", "Sense a"), heard(card("a"), sound = false, arabic = true))
        assertEquals("D", emptyList<String>(), heard(card("a"), sound = false, arabic = false))
        assertEquals("a word alone with a sound", listOf("Sound a", "Sense a"), heard(card("a").setAside(SentenceFault.WRONG_TRANSLATION), sound = true, arabic = true))
        for (arabic in listOf(true, false)) assertEquals("the voice never reads a sentence", listOf("Sound a", "Sense a"), heard(card("a", phrase = true), sound = true, arabic = arabic))
        assertEquals(emptyList<String>(), heard(card("a", phrase = true), sound = false, arabic = true))
    }
    @Test fun `a card with nothing to hear is never answered nor changed, and waits for the screen`() {
        val p = Phone(card("a"), card("x"), card("b"), card("y"), arabic = false, sound = setOf("a", "b")); val x = p.stored["x"]; p.mode.start()
        p.know(); p.until(Phase.QUESTION); assertEquals("b", p.state!!.card!!.guid); assertEquals("2 of 4", 2, p.at.position); assertEquals(listOf("b", "x", "y"), p.at.queue.map { it.guid })
        p.mode.back(); p.until(Phase.QUESTION); assertEquals("going back jumps over it", "a", p.state!!.card!!.guid)
        p.know(); p.know(); p.until(Phase.OVER); assertEquals(x, p.stored["x"]); assertEquals(setOf("a", "b"), p.log.map { it.guid }.toSet())
        assertEquals(listOf(Saying.Done(2, 2), Saying.Waiting(2)), p.said); assertEquals(listOf("x", "y"), p.at.queue.map { it.guid }); assertEquals(3, p.at.position); assertFalse(p.at.isAgain)
    }
    @Test fun `only cards without a sound - it ends without inventing a score`() { val p = Phone(card("x"), arabic = false, sound = emptySet()); p.mode.start(); p.until(Phase.OVER); assertEquals(listOf<Saying>(Saying.Waiting(1)), p.said); assertEquals(CardSession(listOf(card("x")), 1), p.at) }
    @Test fun `no voice for the sense of one card - it is left for the screen`() { val p = Phone(card("x"), card("a"), canSay = { it.guid != "x" }); p.mode.start(); p.until(Phase.QUESTION); assertEquals("a", p.state!!.card!!.guid) }
    @Test fun `a sound that is late or damaged is done without`() {
        val late = phone().also { it.readyAfter = null }.let { Phone(card("a")).also { p -> p.readyAfter = 1_501; p.mode.start() } }
        assertEquals(1_500, late.until(Phase.QUESTION)); late.until(Phase.THINK); assertEquals("C", listOf("Word a", "700", "Word a"), late.heard)
        val none = Phone(card("a"), arabic = false).also { it.offline = true; it.readyAfter = null; it.mode.start() }; assertEquals("D, and why", 1_500 + SAID, none.until(Phase.ENDING)); assertEquals(Saying.NoInternet, none.said.first())
        val inTime = Phone(card("a")).also { it.readyAfter = 900; it.mode.start() }; assertEquals(900, inTime.until(Phase.QUESTION))
        val damaged = Phone(card("a")).also { it.broken = Line.Sound; it.mode.start() }; damaged.until(Phase.THINK); assertEquals(listOf("Word a", "400", "Word a", "700", "Word a"), damaged.heard)
        val mute = Phone(card("a")).also { it.broken = Line.Word; it.mode.start() }; mute.until(Phase.THINK); assertEquals(listOf("Sound a"), mute.heard)
        val both = Phone(card("a"), arabic = false).also { it.broken = Line.Sound; it.mode.start() }; both.until(Phase.ENDING); assertTrue(both.log.isEmpty())
    }
    @Test fun `a slow sound with the internet there - nothing is said about it`() {
        val p = Phone(card("a"), card("b"), arabic = false).also { it.readyAfter = null; it.mode.start() }; p.until(Phase.OVER); assertEquals(listOf<Saying>(Saying.Waiting(2)), p.said)
    }
    @Test fun `the card before is named each time, for its sound`() { val p = phone(3); p.know(); p.know(); p.until(Phase.QUESTION); p.mode.back(); p.until(Phase.QUESTION); assertEquals(listOf("c0<null", "c1<c0", "c2<c1", "c1<c0"), p.looked) }
    @Test fun `no internet is said once`() {
        val p = Phone(card("a"), card("b"), card("c"), arabic = false, sound = setOf("a")); p.offline = true; p.mode.start(); p.until(Phase.QUESTION); assertTrue(p.said.isEmpty())
        p.know(); p.until(Phase.OVER); assertEquals(listOf(Saying.NoInternet, Saying.Done(1, 1), Saying.Waiting(2)), p.said)
    }

    // ---- 5 ----

    @Test fun `whatever cuts in, in any phase - a pause without an answer, and the card from its start`() {
        for (phase in listOf(Phase.ENTRY, Phase.QUESTION, Phase.THINK, Phase.ANSWER, Phase.WAIT)) {
            val p = phone(); p.until(phase); p.pass(100); val n = p.heard.size; p.mode.cut(); p.pass(60_000)
            assertEquals("$phase", Phase.PAUSED, p.phase); assertEquals("nothing is heard, no word either", n, p.heard.size); assertTrue(p.log.isEmpty()); assertTrue(p.said.isEmpty())
            p.mode.back(); assertEquals("dead in a pause", Phase.PAUSED, p.phase)
            p.pass(500); p.mode.tap(); assertEquals(Phase.ENTRY, p.phase); assertEquals("c0", p.state!!.card!!.guid); assertEquals(300, p.until(Phase.QUESTION))
        }
        val p = phone(); p.know(); p.mode.cut(); p.pass(5_000); assertEquals("answered before: kept", 1, p.log.size); p.mode.tap(); assertEquals("c1", p.state!!.card!!.guid)
    }
    @Test fun `the pause of the person - said, and the screen may go off after 2 minutes`() {
        val p = phone(); p.until(Phase.WAIT); p.mode.pauseButton(); p.pass(3_000); assertEquals(listOf<Saying>(Saying.Paused), p.said); assertTrue(p.state!!.awake)
        p.pass(116_900); assertTrue(p.state!!.awake); p.pass(200); assertFalse(p.state!!.awake); assertTrue(p.log.isEmpty())
        p.mode.pauseButton(); assertEquals(Phase.ENTRY, p.phase); assertTrue(p.state!!.awake)
    }
    @Test fun `during a call it does not start again`() { val p = phone(); p.until(Phase.THINK); p.mode.cut(); p.call = true; p.pass(1_000); p.mode.tap(); assertEquals(Phase.PAUSED, p.phase); p.call = false; p.pass(1_000); p.mode.tap(); assertEquals(Phase.ENTRY, p.phase) }
    @Test fun `opened during a call - a pause`() { val p = Phone(card("a")); p.call = true; p.mode.start(); assertEquals(Phase.PAUSED, p.phase) }
    @Test fun `lowered for a notification - the card starts again alone, but not if something else cut in`() {
        val p = phone(); p.until(Phase.WAIT); p.mode.lower(); p.pass(5_000); assertTrue(p.log.isEmpty()); p.mode.raise(); assertEquals(Phase.ENTRY, p.phase); assertEquals("c0", p.state!!.card!!.guid)
        p.until(Phase.THINK); p.mode.lower(); p.mode.cut(); p.mode.raise(); assertEquals(Phase.PAUSED, p.phase)
        p.mode.lower(); p.mode.raise(); assertEquals("a pause of the person is not ended by a notification", Phase.PAUSED, p.phase)
    }

    // ---- 6 ----

    @Test fun `four silences, somebody is there - the four answers stay`() {
        val p = phone(6); p.silent(4); p.until(Phase.PAUSED); p.pass(SAID); assertEquals(listOf<Saying>(Saying.StillThere), p.said); p.pass(19_999); assertEquals(4, p.log.size)
        p.mode.tap(); assertEquals(Phase.ENTRY, p.phase); assertEquals(4, p.log.size); assertEquals("c4", p.state!!.card!!.guid)
        p.silent(3); assertEquals("counted again from zero", Phase.BEEP, p.phase); p.until(Phase.ENTRY)
    }
    @Test fun `four silences, nobody - the four answers never were`() {
        val p = phone(6); val before = p.stored.toMap(); p.know(); val after = p.stored.toMap(); val at = p.at; p.silent(4); p.until(Phase.PAUSED); p.pass(SAID + 20_000)
        assertEquals(after, p.stored); assertNotEquals(before, p.stored); assertEquals(1, p.log.size); assertEquals(at, p.at); assertEquals(Phase.PAUSED, p.phase)
        p.pass(600_000); assertFalse(p.state!!.awake); assertEquals(1, p.log.size); p.mode.tap(); assertEquals("from the first of the four", "c1", p.state!!.card!!.guid); p.mode.pauseButton(); p.pass(500)
    }
    @Test fun `the phone slept during the question - too late is too late`() { val p = phone(); p.silent(4); p.until(Phase.PAUSED); p.pass(SAID); p.now += 30_000; p.mode.tap(); assertTrue(p.log.isEmpty()); assertEquals("c0", p.state!!.card!!.guid); assertEquals(Phase.ENTRY, p.phase) }
    @Test fun `three silences then a touch, even an empty one - nothing is taken back`() {
        val p = phone(9); p.silent(3); p.until(Phase.QUESTION); p.mode.touched(); p.silent(4); assertEquals(7, p.log.size); p.until(Phase.QUESTION); assertTrue(p.said.isEmpty())
        p.silent(1); p.until(Phase.PAUSED); p.pass(60_000); assertEquals("only the last four", 4, p.log.size)
    }
    @Test fun `the screen goes off during the question - still nobody`() { val p = phone(); p.silent(4); p.until(Phase.PAUSED); p.pass(100); p.mode.cut(); p.pass(20_000); assertTrue(p.log.isEmpty()) }
    @Test fun `the four silences are the last cards - the question comes before the end`() { val p = phone(4); p.silent(4); p.until(Phase.PAUSED); p.pass(SAID + 100); p.mode.back(); assertEquals("any click says I am here", 4, p.log.size); assertTrue(p.at.isAgain) }

    // ---- 7 ----

    @Test fun `left in the middle - the same card, unanswered, those before are kept`() {
        val p = phone(); p.know(); p.until(Phase.WAIT); val s = p.mode.leave(); assertEquals("c1", s.current!!.guid); assertEquals(1, s.done); assertEquals(1, p.log.size); assertEquals(Phase.OVER, p.phase)
        p.pass(60_000); p.mode.tap(); p.mode.back(); p.mode.cut(); p.mode.raise(); assertEquals(Phase.OVER, p.phase); assertEquals(1, p.log.size)
    }
    @Test fun `closed by Android while it asks - the answers that wait for a yes never were, nor the day`() {
        val p = phone(1); p.silent(1); p.until(Phase.PAUSED); p.pass(3_000); p.mode.gone(); assertTrue(p.log.isEmpty()); assertEquals(0, p.present); assertEquals("c0", p.mode.resting.current!!.guid)
        val q = phone(3); q.know(); q.silent(1); val n = q.present; q.mode.gone(); assertEquals("missed before: kept", 2, q.log.size); assertTrue(q.present > n)
    }
    @Test fun `the clock goes on alone, never a call for nothing`() { val p = phone(2); p.know(); p.know(); p.until(Phase.OVER); p.pass(1_000_000); assertEquals(2, p.log.size) }

    // ---- The first time, the sounds ----

    private fun lesson(vararg cards: Card = arrayOf(card("a"), card("z")), arabic: Boolean = true, set: (Phone) -> Unit = {}) = Phone(*cards, arabic = arabic, first = true).also { set(it); it.mode.start() }
    /** The first question and « Touche le milieu… », heard. */
    private fun Phone.toldOnce() { repeat(30_000) { if (said.isNotEmpty()) { pass(SAID); return }; pass(1) }; throw AssertionError("nothing said") }

    @Test fun `the first time - learnt by doing it, on an example without an answer`() {
        val p = lesson(); assertEquals(1, p.state!!.lesson); p.toldOnce(); assertEquals("it waits", 1, p.state!!.lesson); assertTrue(p.state!!.awake)
        assertEquals("the last card, asked as it always is", listOf("Word z", "400", "Sound z", "400"), p.heard); assertEquals(listOf<Saying>(Saying.ToHear), p.said); assertFalse(p.state!!.open)
        p.mode.back(); p.pass(500); assertEquals(1, p.state!!.lesson)
        p.mode.tap(); assertEquals("the answer, no beep", 2, p.state!!.lesson); assertTrue(p.state!!.open); p.pass(100); p.mode.tap(); assertEquals("too early", 2, p.state!!.lesson)
        p.pass(SAID + 400 + SAID); assertEquals("Sense z", p.heard[4]); assertEquals(listOf(Saying.ToHear, Saying.IfRight), p.said); assertEquals("it waits too", 2, p.state!!.lesson); assertFalse("GOOD" in p.heard)
        p.mode.tap(); assertEquals("GOOD", p.heard.last()); assertTrue(p.state!!.good)
        p.pass(460); assertEquals(3, p.state!!.lesson); p.pass(500); p.mode.tap(); p.pass(SAID); assertEquals("MISSED", p.heard.last()); assertEquals(0, p.taught); p.until(Phase.ENTRY); assertEquals(1, p.taught)
        assertEquals(listOf(Saying.ToHear, Saying.IfRight, Saying.IfNot, Saying.ToGoBack), p.said); assertTrue(p.log.isEmpty()); assertEquals("a", p.state!!.card!!.guid); p.know()
    }
    @Test fun `the lesson - not touching after the answer is an honest answer, and it goes on alone`() {
        val p = lesson(); p.toldOnce(); p.mode.tap(); p.pass(SAID + 400 + SAID); assertEquals(Saying.IfRight, p.said.last()); p.pass(3_990); assertFalse("MISSED" in p.heard); assertEquals(2, p.state!!.lesson)
        p.pass(20); assertEquals("MISSED", p.heard.last()); assertFalse(p.state!!.good); p.pass(500); assertEquals(Saying.IfNot, p.said.last()); assertEquals(3, p.state!!.lesson)
        p.until(Phase.ENTRY); assertEquals("one beep only", 1, p.heard.count { it == "MISSED" }); assertEquals(listOf(Saying.ToHear, Saying.IfRight, Saying.IfNot, Saying.ToGoBack), p.said); assertEquals(1, p.taught); assertTrue(p.log.isEmpty())
        // The finger is down in time.
        val q = lesson(); q.toldOnce(); q.mode.tap(); q.pass(SAID + 400 + SAID + 3_900); q.mode.press(); q.pass(200); q.mode.tap(); assertEquals("GOOD", q.heard.last())
    }
    @Test fun `the lesson - what to do is told again twice, then a pause that goes on where it was`() {
        val p = lesson(); p.toldOnce(); p.pass(5_990); assertEquals(1, p.said.size); p.pass(20); assertEquals(listOf<Saying>(Saying.ToHear, Saying.ToHear), p.said)
        p.pass(SAID + 5_990); assertEquals(3, p.said.size); p.pass(SAID + 5_990); assertEquals(3, p.said.size); assertEquals(Phase.LESSON, p.phase); p.pass(20); assertEquals(Phase.PAUSED, p.phase); assertEquals(Saying.Paused, p.said.last())
        p.pass(119_000); assertTrue(p.state!!.awake); p.pass(1_500); assertFalse("not on all night", p.state!!.awake); assertEquals("the example was asked once", 1, p.heard.count { it == "Sound z" })
        p.mode.tap(); p.pass(100); assertEquals(1, p.state!!.lesson); assertTrue(p.state!!.awake); assertEquals(Saying.ToHear, p.said.last()); assertEquals("not from the start", 1, p.heard.count { it == "Sound z" })
        p.pass(400); p.mode.tap(); assertEquals("what was asked for is heard", 2, p.state!!.lesson)
        // A touch at the very moment it is told again.
        val q = lesson(); q.toldOnce(); q.pass(6_100); assertEquals(2, q.said.size); q.mode.tap(); assertEquals(2, q.state!!.lesson)
    }
    @Test fun `the lesson, cut - each step goes on where it was`() {
        fun Phone.cutAndOn() { mode.cut(); pass(1_000); assertEquals(Phase.PAUSED, phase); mode.tap(); pass(20) }
        val p = lesson(); p.pass(1_000); p.cutAndOn(); assertEquals(1, p.state!!.lesson); assertEquals("not heard whole: again", 2, p.heard.count { it == "Word z" }); p.toldOnce()
        p.mode.tap(); p.pass(1_000); p.cutAndOn(); assertEquals(2, p.state!!.lesson); assertEquals(2, p.heard.count { it == "Sense z" }); p.pass(SAID + 400 + SAID); p.cutAndOn(); assertEquals(2, p.state!!.lesson)
        p.pass(500); p.mode.tap(); assertEquals("GOOD", p.heard.last()); p.pass(100); p.cutAndOn(); assertEquals(3, p.state!!.lesson); p.pass(600); p.cutAndOn(); assertEquals(3, p.state!!.lesson)
        p.pass(SAID + 100); p.cutAndOn(); assertEquals(4, p.state!!.lesson); p.pass(600); p.cutAndOn(); assertEquals(4, p.state!!.lesson); assertEquals(0, p.taught); p.until(Phase.ENTRY); assertEquals(1, p.taught); assertTrue(p.log.isEmpty())
        val q = lesson(); q.call = true; q.mode.cut(); q.call = false; q.pass(500); q.mode.tap(); q.toldOnce(); assertEquals("cut before anything", "Word z", q.heard.first())
    }
    @Test fun `the lesson only uses a card that is heard`() {
        val p = lesson(card("a"), card("b"), card("x"), card("y"), arabic = false) { it.sound = setOf("a", "b") }; p.toldOnce(); assertEquals(listOf("Sound b", "400"), p.heard); assertEquals("b", p.state!!.card!!.guid); assertTrue("no wait for the others", p.now < 1_000_000 + 300 + SENTENCE + 400 + SAID + 50)
        // The last one is ready, but it cannot be played.
        val q = lesson(card("a"), arabic = false) { it.broken = Line.Sound }; q.until(Phase.OVER); assertEquals("nothing heard: nothing taught", listOf<Saying>(Saying.Waiting(1)), q.said); assertEquals(0, q.taught); assertTrue(q.log.isEmpty())
        // All too slow now: the first card that is heard is the example.
        val s = lesson(card("a"), card("b"), card("c"), card("d"), arabic = false) { it.readyAfter = null }; s.pass(3_100); assertEquals(Phase.ENTRY, s.phase); s.readyAfter = 0; s.toldOnce(); assertEquals(listOf("Sound b", "400"), s.heard); assertEquals(1, s.state!!.lesson)
        s.mode.tap(); s.until(Phase.QUESTION); assertEquals(1, s.taught); assertEquals("b", s.state!!.card!!.guid); assertTrue(s.log.isEmpty())
        val gone = lesson(card("a"), card("b")) { it.readyAfter = null; it.broken = Line.Word }; gone.until(Phase.OVER); assertTrue(Saying.ToHear !in gone.said); assertEquals(0, gone.taught)
    }
    @Test fun `taught as said - one who does what the lesson says is right each time`() {
        val p = Phone(*Array(10) { card("c$it") }, first = true); p.mode.start(); p.toldOnce(); p.mode.tap(); p.pass(4_000); p.mode.tap(); repeat(10) { p.know() }; p.until(Phase.OVER)
        assertEquals(List(10) { Rating.GOOD }, p.log.map { it.rating })
    }
    @Test fun `the lesson without a voice`() { val q = lesson(card("a")) { it.broken = Line.Said(Saying.ToHear) }; q.until(Phase.OVER); assertTrue(q.state!!.broken); assertEquals(0, q.taught) }
    @Test fun `three cards touched before the answer and never after - told once, the answers stay`() {
        val p = phone(12); p.half(); p.half(); p.know(); repeat(2) { p.half() }; p.until(Phase.QUESTION); assertTrue("not in a row", p.said.isEmpty())
        p.half(); val at = p.at; val n = p.log.size; p.pass(600); assertEquals(Phase.ENTRY, p.phase); p.mode.tap(); p.until(Phase.QUESTION)
        assertEquals(listOf<Saying>(Saying.TouchAfter), p.said); assertEquals(n, p.log.size); assertEquals(at, p.at)
        repeat(4) { p.half() }; p.until(Phase.QUESTION); assertEquals("once", 1, p.said.size)
    }

    // ---- Heard for real, in time, by somebody ----

    @Test fun `a slow voice - no answer counts before 300 ms of it were heard`() {
        val p = phone(); p.lag = 600; p.until(Phase.ANSWER); p.pass(350); p.mode.tap(); assertEquals("nothing heard yet", Phase.ANSWER, p.phase); p.pass(500); p.mode.tap(); assertEquals("250 ms of it", 0, p.log.size); p.pass(450); p.mode.tap(); assertEquals(ReviewOrigin.TAP, p.log.single().origin)
    }
    @Test fun `the finger is down in time and lifted too late - it counts`() {
        val p = phone(); p.until(Phase.WAIT); p.pass(1_900); p.mode.touched(); p.mode.press(); p.pass(250); assertEquals(Phase.WAIT, p.phase); p.mode.tap(); assertTrue(p.state!!.good)
        p.until(Phase.WAIT); p.pass(1_900); p.mode.press(); p.pass(3_000); assertEquals("not a click: the time is over", 2, p.log.size); assertEquals(Rating.AGAIN, p.log.last().rating)
        val q = phone(); q.until(Phase.WAIT); q.pass(1_900); q.mode.press(); q.pass(200); q.mode.release(); assertEquals("a slide: at once", Phase.BEEP, q.phase)
        val r = phone(); r.until(Phase.THINK); r.pass(3_900); r.mode.press(); r.pass(420); assertEquals(Phase.ANSWER, r.phase); r.mode.tap(); assertEquals("put down before the answer: it asked for it", 0, r.log.size)
    }
    @Test fun `asleep on the last card - asked before the end, and that answer never was`() {
        val p = phone(3); p.know(); p.know(); val stored = p.stored.toMap(); val n = p.present; p.silent(2); p.until(Phase.PAUSED); p.pass(SAID); assertEquals(listOf<Saying>(Saying.StillThere), p.said)
        p.pass(20_000); assertEquals(stored, p.stored); assertEquals(2, p.log.size); assertEquals("c2", p.at.current!!.guid); assertEquals(2, p.at.done); assertEquals("no work said for it", n, p.present)
        val q = phone(1); q.silent(1); q.until(Phase.PAUSED); q.pass(SAID + 20_000); assertTrue(q.log.isEmpty()); q.pass(600_000); q.mode.gone(); assertEquals("nobody touched: no day", 0, q.present)
        val r = phone(1); r.silent(2); r.until(Phase.PAUSED); r.pass(5_000); r.mode.tap(); r.until(Phase.OVER); assertEquals("somebody: they stay, then the end", 2, r.log.size); assertTrue(r.present > 0); assertEquals(Saying.Done(0, 1), r.said.last())
        val s = phone(1); s.half(); s.until(Phase.QUESTION); s.half(); s.until(Phase.ENDING); assertTrue("touched on that card: not asleep", Saying.StillThere !in s.said)
    }
    @Test fun `the voice of the sense is gone - out, on the same card, no answer`() {
        val p = phone(); p.know(); p.broken = Line.Sense; p.until(Phase.OVER); assertTrue(p.state!!.broken); assertEquals("c1", p.at.current!!.guid); assertEquals(1, p.log.size); p.pass(60_000); assertEquals(1, p.log.size)
    }
    @Test fun `the Arabic voice is gone - the other cases, and after two cards it is not waited for`() {
        val p = phone(4); p.broken = Line.Word; repeat(3) { p.know() }; assertEquals("asked for twice, never again", listOf("Sound c0", "Sense c0", "GOOD", "Sound c1"), p.heard.take(4)); assertEquals(3, p.log.size)
        p.until(Phase.WAIT); assertTrue("the sentence was the question: its translation is said", "Translation c3" in p.heard)
        val q = Phone(card("a"), card("b"), card("c"), sound = setOf("c")).also { it.broken = Line.Word; it.mode.start() }; q.until(Phase.THINK); assertEquals("c", q.state!!.card!!.guid); assertTrue(q.log.isEmpty())
    }
    @Test fun `no internet, but the Arabic voice asks every card - nothing is said about it`() { val p = Phone(card("a"), card("b"), sound = emptySet()); p.offline = true; p.mode.start(); p.know(); p.know(); p.until(Phase.OVER); assertEquals(listOf<Saying>(Saying.Done(2, 2)), p.said) }
    @Test fun `lowered, then given back when nobody can hear - it stays stopped`() { val p = phone(); p.until(Phase.THINK); p.mode.lower(); p.call = true; p.mode.raise(); assertEquals(Phase.PAUSED, p.phase) }
    @Test fun `the three sounds - their length, soft at both ends, never saturated`() {
        for ((b, ms) in mapOf(Beep.GOOD to 160, Beep.MISSED to 200, Beep.BACK to 120)) {
            val s = b.pcm(); assertEquals(ms, b.ms); assertEquals(ms * 44_100 / 1000, s.size); assertEquals(0, s.first().toInt()); assertTrue(abs(s.last().toInt()) < 300); assertTrue(s.maxOf { abs(it.toInt()) } in 25_000..30_000)
            assertEquals(44 + 2 * s.size, b.wav().size)
        }
        fun crossings(s: List<Short>) = s.zipWithNext().count { (a, c) -> a < 0 && c >= 0 }
        val good = Beep.GOOD.pcm().toList(); assertEquals("660 Hz", 46.0, crossings(good.take(3_087)).toDouble(), 1.0); assertEquals("880 Hz", 79.0, crossings(good.drop(3_087)).toDouble(), 1.0)
    }
    @Test fun `the word is read with its vowels`() {
        assertEquals("بَيْت", card("x").copy(surface = "البيت", lemma = "بَيْت").spokenWord); assertEquals("الْبَيْتِ", card("x").copy(surface = "الْبَيْتِ", lemma = "بَيْت").spokenWord); assertEquals("بيت", card("x").copy(surface = "بيت", lemma = "بيت").spokenWord)
    }

    private companion object { const val WORD = 1_000L; const val SENTENCE = 3_000L; const val SAID = 1_200L }
}
