package com.durus.app.ui2.cards

import android.app.Application
import android.os.Looper
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.durus.core.cards.Answer
import com.durus.core.cards.CardState
import com.durus.core.cards.EyesFreeState.Phase
import com.durus.core.cards.Saying
import java.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** « Sans regarder » in the session of the cards, on the real database: what is written, what is taken back, where one comes out. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class EyesFreeRunTest {
    private val rig = CardRig(ApplicationProvider.getApplicationContext())
    @After fun close() = rig.close()
    private val words = object : EyesFreeWords { override val arabic = false; override fun text(what: Saying, lang: String) = what.toString() }

    private fun pass(ms: Long) = repeat((ms / 10).toInt()) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10)) }
    private fun until(what: String, done: () -> Boolean) { repeat(400) { shadowOf(Looper.getMainLooper()).idle(); if (done()) return; Thread.sleep(5) }; throw AssertionError("not after 2 s: $what ${rig.eyes?.log}") }
    private fun rows() = rig.io { rig.db.user().cards().first() }
    private val CardsModel.phase get() = state.value.eyesFree?.phase
    private fun CardsModel.wait(p: Phase) { repeat(3_000) { if (phase == p) return; pass(10); Thread.yield() }; throw AssertionError("never $p: ${state.value.eyesFree} ${rig.eyes?.log}") }

    private fun enter(known: Boolean = true, eyes: (CardRig.FakeEyes) -> Unit = {}): CardsModel {
        if (known) rig.settings[CardOptions.EYES_FREE_KNOWN] = "1"
        rig.whenEyes = eyes
        val m = CardsModel(rig.kit, null, "fr"); until("opened") { m.state.value.phase == CardsUi.Phase.CARD }
        m.withoutLooking(words); until("in, or not") { m.state.value.eyesFree != null || m.state.value.noEyesFree != null }
        return m
    }
    private fun CardsModel.know() { wait(Phase.THINK); eyesFree!!.tap(); wait(Phase.WAIT); eyesFree!!.tap() }

    @Test fun `known by a touch, missed by silence - the real answers, with their origin, in the same session`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = enter(); val first = m.state.value.card!!
        m.know(); assertEquals(Phase.BEEP, m.phase)
        until("written at the beep") { rig.reviews().size == 1 }
        m.wait(Phase.WAIT); val second = m.state.value.card!!; m.wait(Phase.BEEP)
        until("the second") { rig.reviews().size == 2 }
        assertEquals(listOf(3 to "tap", 1 to "silence"), rig.reviews().map { it.rating to it.origin })
        assertTrue(rig.card(first.lemma)!!.reps > first.reps)
        // The first card, the silence, its sound; then the sense in the language of the person.
        assertEquals(listOf("ar: ${first.surface}", "sound", "fr: ${first.senseFr}", "GOOD"), rig.eyes!!.log.take(4))
        m.wait(Phase.QUESTION); val third = m.state.value.card!!
        m.eyesFree!!.leave()
        assertNull(m.state.value.eyesFree); assertTrue(rig.eyes!!.released)
        val s = m.state.value.session!!
        assertEquals(third.guid, m.state.value.card!!.guid); assertFalse(m.state.value.open); assertEquals(2, s.done)
        assertTrue("« Raté » comes back at the end, as with « À revoir »", s.queue.last().guid == second.guid)
        until("both days count: somebody closed") { rig.journal().count { it.first == "card_review" } == 2 }
        assertTrue("silent, on the front", rig.voice.asked.none { !it.stopped && !it.end.isCompleted })
        m.open(); m.answer(third.guid, Answer.KNOW); until("the buttons again") { rig.reviews().size == 3 }; assertNull(rig.reviews().last().origin)
    }

    @Test fun `back - the card and its history are what they were, even when the answer is still being written`() {
        rig.put(*CardRig.ten(null).toTypedArray(), CardRig.word("n", "n", "n"))
        val before = rows()
        val m = enter(); val first = m.state.value.card!!
        // Something else holds the database.
        val hold = CompletableDeferred<Unit>(); val held = CompletableDeferred<Unit>()
        val busy = Thread { rig.io { rig.db.withTransaction { held.complete(Unit); hold.await() } } }.also { it.start() }
        rig.io { held.await() }
        m.know(); m.wait(Phase.QUESTION); m.eyesFree!!.back()
        assertEquals(first.guid, m.state.value.eyesFree!!.card!!.guid); assertEquals(0, m.state.value.session!!.done)
        hold.complete(Unit); busy.join()
        m.wait(Phase.THINK) // the first card again
        Thread.sleep(200); until("both writes are over") { rig.reviews().isEmpty() }
        assertEquals(before, rows())
        m.know(); until("this time it stays") { rig.reviews().size == 1 }
        // Three in a row, then nothing left to take back.
        m.know(); m.know(); until("three") { rig.reviews().size == 3 }
        repeat(4) { pass(500); m.eyesFree!!.back() }
        until("nothing") { rig.reviews().isEmpty() }; assertEquals(before, rows()); assertFalse(m.state.value.eyesFree!!.canGoBack)
    }

    @Test fun `asleep - four answers that never were, and no day`() {
        rig.put(*CardRig.ten(null).toTypedArray()); val before = rows()
        val m = enter(); val first = m.state.value.card!!
        repeat(4) { m.wait(Phase.WAIT); m.wait(Phase.BEEP) }
        m.wait(Phase.PAUSED); until("four") { rig.reviews().size == 4 }; assertEquals(0, rig.journal().count { it.first == "card_review" })
        pass(22_000); until("taken back") { rig.reviews().isEmpty() }
        assertEquals(before, rows()); assertEquals(first.guid, m.state.value.card!!.guid); assertEquals(0, rig.journal().count { it.first == "card_review" })
        assertTrue("the screen may still be on", m.state.value.eyesFree!!.awake); pass(100_000); assertFalse(m.state.value.eyesFree!!.awake)
    }

    @Test fun `a call, the earphones, another screen - a pause without an answer, and only a touch goes on`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = enter()
        for (p in listOf(Phase.QUESTION, Phase.THINK, Phase.ANSWER, Phase.WAIT)) {
            m.wait(p); rig.eyes!!.cuts!!.cut(); assertEquals(Phase.PAUSED, m.phase); pass(8_000); assertEquals(Phase.PAUSED, m.phase); assertEquals("silent", 0, rig.eyes!!.now)
            m.eyesFree!!.tap(); assertEquals(Phase.ENTRY, m.phase)
        }
        rig.eyes!!.given = false; m.wait(Phase.THINK); m.eyesFree!!.cut(); pass(500); m.eyesFree!!.tap(); assertEquals("a call goes on", Phase.PAUSED, m.phase)
        rig.eyes!!.given = true; pass(500); m.eyesFree!!.tap(); m.wait(Phase.THINK)
        rig.eyes!!.cuts!!.lower(); assertEquals("a notification", Phase.PAUSED, m.phase); rig.eyes!!.cuts!!.raise(); assertEquals("by itself", Phase.ENTRY, m.phase)
        assertEquals(0, rig.reviews().size)
    }

    @Test fun `no voice for the sense, or nothing to hear - it does not start, and nothing was heard`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = enter { it.voices -= "fr" }
        assertEquals(CardsUi.NoEyesFree.VOICE, m.state.value.noEyesFree); assertNull(m.state.value.eyesFree); assertEquals(emptyList<String>(), rig.eyes!!.log); assertTrue(rig.eyes!!.released)
        m.noEyesFreeSeen(); assertEquals(CardsUi.Phase.CARD, m.state.value.phase)
        rig.whenEyes = { it.voices -= "ar"; it.clips = false }; m.withoutLooking(words)
        until("said") { m.state.value.noEyesFree == CardsUi.NoEyesFree.SOUND }; assertEquals(emptyList<String>(), rig.eyes!!.log)
        rig.whenEyes = { }; m.noEyesFreeSeen(); m.withoutLooking(words); until("the voice was installed meanwhile") { m.phase != null }
    }

    @Test fun `to the end - the count is said, then the usual end, or the cards left for the screen`() {
        rig.put(*CardRig.ten(null).take(3).toTypedArray())
        val m = enter(); repeat(3) { m.know() }
        m.wait(Phase.ENDING); pass(3_000); until("the end") { m.state.value.phase == CardsUi.Phase.END }
        assertEquals(3, m.state.value.end!!.cards); assertTrue(rig.eyes!!.log.last(), rig.eyes!!.log.last().contains("known=3, of=3"))
    }

    @Test fun `cards that cannot be heard wait for the screen, untouched`() {
        val cards = CardRig.ten(null).take(3); rig.put(cards[0].copy(sentenceAr = "", endMs = 0), cards[1], cards[2].copy(sentenceAr = "", endMs = 0))
        val m = enter { it.voices -= "ar" }; m.know(); m.wait(Phase.ENDING)
        pass(4_000); until("back on the cards") { m.state.value.eyesFree == null }
        assertTrue(rig.eyes!!.log.toString(), rig.eyes!!.log.last().contains("Waiting(cards=2)"))
        assertEquals(CardsUi.Phase.CARD, m.state.value.phase); assertEquals(1, m.state.value.session!!.done); assertEquals(2, m.state.value.session!!.queue.size); assertEquals(1, rig.reviews().size)
    }

    @Test fun `the first time - three phrases, once`() {
        rig.put(*CardRig.ten(null).toTypedArray(), CardRig.word("n", "n", "n", state = CardState.NEW))
        val m = enter(known = false); assertEquals(1, m.state.value.eyesFree!!.lesson)
        pass(30_000); assertEquals("it waits", Phase.LESSON, m.phase); m.eyesFree!!.tap(); m.wait(Phase.QUESTION)
        assertEquals(listOf("fr: IfYouKnow", "GOOD", "fr: IfNot", "MISSED", "fr: ToGoBack"), rig.eyes!!.log.take(5))
        until("learnt") { rig.settings[CardOptions.EYES_FREE_KNOWN] == "1" }; assertEquals(0, rig.reviews().size)
    }
}
