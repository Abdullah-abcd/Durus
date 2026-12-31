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
import kotlin.random.Random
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
    private var rig = CardRig(ApplicationProvider.getApplicationContext())
    @After fun close() = rig.close()
    private val words = object : EyesFreeWords { override val arabic = false; override fun text(what: Saying, lang: String) = what.toString() }

    private fun pass(ms: Long) = repeat((ms / 10).toInt()) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10)) }
    private fun until(what: String, done: () -> Boolean) { repeat(400) { shadowOf(Looper.getMainLooper()).idle(); if (done()) return; Thread.sleep(5) }; throw AssertionError("not after 2 s: $what ${rig.eyes?.log}") }
    private fun rows() = rig.io { rig.db.user().cards().first() }
    private val CardsModel.phase get() = state.value.eyesFree?.phase
    private fun CardsModel.wait(p: Phase) { repeat(3_000) { if (phase == p) return; pass(10); Thread.yield() }; throw AssertionError("never $p: ${state.value.eyesFree} ${rig.eyes?.log}") }

    private fun enter(known: Boolean = true, wait: Boolean = true, eyes: (CardRig.FakeEyes) -> Unit = {}): CardsModel {
        if (known) rig.settings[CardOptions.EYES_FREE_KNOWN] = "1"
        rig.whenEyes = eyes
        val m = CardsModel(rig.kit, null, "fr"); until("opened") { m.state.value.phase == CardsUi.Phase.CARD }
        m.withoutLooking(words); if (wait) until("in, or not") { m.state.value.eyesFree != null || m.state.value.noEyesFree != null }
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

    @Test fun `the first time - by doing it, once, on an example that gets no answer`() {
        rig.put(*CardRig.ten(null).toTypedArray(), CardRig.word("n", "n", "n", state = CardState.NEW)); val before = rows()
        val m = enter(known = false); assertEquals(1, m.state.value.eyesFree!!.lesson); val example = m.state.value.session!!.queue.last()
        pass(8_000); assertEquals("it waits", Phase.LESSON, m.phase); m.eyesFree!!.tap(); pass(4_000); assertEquals("it waits again", 2, m.state.value.eyesFree!!.lesson); m.eyesFree!!.tap(); m.wait(Phase.QUESTION)
        assertEquals(listOf("ar: ${example.surface}", "sound", "fr: ToHear", "fr: ${example.senseFr}", "fr: IfRight", "GOOD", "fr: IfNot", "MISSED", "fr: ToGoBack"), rig.eyes!!.log.take(9))
        until("learnt") { rig.settings[CardOptions.EYES_FREE_KNOWN] == "1" }; assertEquals(0, rig.reviews().size); assertEquals(before, rows())
    }

    @Test fun `the first time - nobody touches, then somebody who did not know`() {
        rig.put(*CardRig.ten(null).toTypedArray()); val m = enter(known = false); m.wait(Phase.PAUSED); pass(2_000); val e = rig.eyes!!
        assertEquals(listOf("sound", "fr: ToHear", "fr: ToHear", "fr: ToHear", "fr: Paused"), e.log.drop(1)); pass(600_000); assertEquals("silent", 6, e.log.size); assertFalse(m.state.value.eyesFree!!.awake)
        m.eyesFree!!.tap(); pass(1_500); assertEquals("fr: ToHear", e.log.last()); m.eyesFree!!.tap(); m.wait(Phase.QUESTION)
        assertEquals(listOf("fr: IfRight", "MISSED", "fr: IfNot", "fr: ToGoBack"), e.log.drop(8).take(4)); until("learnt") { rig.settings[CardOptions.EYES_FREE_KNOWN] == "1" }; assertEquals(0, rig.reviews().size)
    }
    @Test fun `the first time - the example is a card that is heard`() {
        rig.put(*CardRig.ten(null).map { if (it.surface == "نَكْتُبُ") it.copy(sentenceAr = "", endMs = 0) else it }.toTypedArray()); val m = enter(known = false) { it.voices -= "ar" }; pass(3_000)
        assertEquals("the mute one is the last", "نَكْتُبُ", m.state.value.session!!.queue.last().surface); assertEquals(listOf("sound", "fr: ToHear"), rig.eyes!!.log); assertEquals(m.state.value.session!!.queue.dropLast(1).last().guid, m.state.value.eyesFree!!.card!!.guid)
    }

    @Test fun `going back without the internet - the card before is heard again, and the one before it if there was time`() {
        rig.put(*CardRig.ten(null).toTypedArray()); val m = enter { it.voices -= "ar" }; val e = rig.eyes!!; val q = m.state.value.session!!.queue.map { it.guid }
        fun back(to: Int) { val n = e.log.size; m.eyesFree!!.back(); m.wait(Phase.THINK); assertEquals("no word about the internet", listOf("BACK", "sound"), e.log.drop(n)); assertEquals(q[to], m.state.value.eyesFree!!.card!!.guid) }
        m.know(); m.know(); m.wait(Phase.THINK); rig.online.value = false; back(1); rig.online.value = true
        m.know(); m.wait(Phase.THINK); back(1); pass(500); rig.online.value = false; back(0); m.know(); m.wait(Phase.THINK); assertEquals("and forward again", "sound", e.log.last())
    }
    @Test fun `a slow internet is not no internet`() {
        for (online in listOf(true, false)) {
            if (rig.all().isNotEmpty()) { rig.close(); rig = CardRig(ApplicationProvider.getApplicationContext()) }
            rig.put(*CardRig.ten(null).take(4).toTypedArray()); val m = enter { it.voices -= "ar"; it.loadMs = 600_000 }; if (!online) rig.online.value = false; repeat(1_500) { if (m.phase != null) pass(10) }
            val said = rig.eyes!!.log; assertEquals("$said", if (online) 0 else 1, said.count { "NoInternet" in it }); assertTrue("$said", said.last().contains("Waiting(cards=4)")); assertEquals(0, rig.reviews().size)
        }
    }

    @Test fun `the screen goes off or the app is left while it is made ready - nothing starts, nothing is answered`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = enter(wait = false) { it.slow = 700 }; assertTrue(m.state.value.entering); val first = rig.eyes!!
        pass(300); m.inFront(false); pass(60_000); assertEquals(emptyList<String>(), first.log); assertNull(m.state.value.eyesFree); assertTrue(first.released); assertFalse(m.state.value.entering); assertEquals(0, rig.reviews().size)
        m.withoutLooking(words); pass(5_000); assertNull("not even asked from behind", m.state.value.eyesFree)
        m.inFront(true); pass(60_000); assertNull("nor by itself on return", m.state.value.eyesFree); m.withoutLooking(words); m.wait(Phase.THINK)
        // Left during the mode: neither a touch nor the sound given back starts it from behind.
        rig.eyes!!.cuts!!.lower(); m.inFront(false); rig.eyes!!.cuts!!.raise(); pass(500); m.eyesFree!!.tap(); pass(60_000); assertEquals(Phase.PAUSED, m.phase); assertEquals(0, rig.reviews().size)
        m.inFront(true); m.eyesFree!!.tap(); m.wait(Phase.THINK)
    }

    @Test fun `the internet goes - this sound and the next one stay ready, never 1,5 s of silence`() {
        rig.put(*CardRig.ten(null).toTypedArray()); val m = enter(); m.wait(Phase.THINK); val e = rig.eyes!!
        assertEquals("the next is made ready", 1, e.prepared.size); rig.online.value = false
        m.know(); m.wait(Phase.THINK); assertEquals("the sound made ready before", "sound", e.log.last())
        m.know(); m.wait(Phase.THINK); assertTrue("then the Arabic voice", e.log.last().startsWith("ar:")); assertTrue("and nothing to say about it", e.log.none { "NoInternet" in it })
        rig.online.value = true; e.hangs = { it == "sound" }; m.know(); m.wait(Phase.QUESTION); until("the word") { e.now == 1 }; pass(1_000); var mute = 0; while (e.now == 0) { pass(50); mute += 50; assertTrue("$mute ms", mute <= 2_000) } // 400 of the drawing, then 1 500
        e.hangs = { false }; e.stalls = true; m.know(); m.wait(Phase.QUESTION); m.wait(Phase.THINK); assertTrue("a sound that stops in the middle does not hold the card", rig.reviews().size >= 2)
    }

    @Test fun `asleep on the last card - asked, taken back, no end and no day for it`() {
        rig.put(*CardRig.ten(null).take(3).toTypedArray()); val m = enter(); repeat(2) { m.know() }; m.wait(Phase.ENTRY); until("two") { rig.reviews().size == 2 }; val before = rows(); val days = rig.journal()
        m.wait(Phase.PAUSED); pass(30_000); until("taken back") { rig.reviews().size == 2 }; assertEquals(before, rows()); assertEquals(days, rig.journal())
        assertEquals(1, rig.eyes!!.log.count { "StillThere" in it }); assertEquals(CardsUi.Phase.CARD, m.state.value.phase); assertTrue(rig.eyes!!.log.none { "Done" in it }); assertEquals(2, m.state.value.session!!.done)
        m.eyesFree!!.tap(); m.know(); m.wait(Phase.ENDING)
    }
    @Test fun `asleep from the first card - no day at all`() {
        rig.put(CardRig.ten(null).first()); val m = enter(); m.wait(Phase.PAUSED); pass(40_000); until("taken back") { rig.reviews().isEmpty() }; assertEquals(0, rig.journal().count { it.first == "card_review" })
    }

    @Test fun `the voice of the sense stops answering - one other try, then the card on the screen and why`() {
        for (broken in listOf<(CardRig.FakeEyes) -> Unit>({ it.fails = { l -> l == "fr" } }, { it.hangs = { l -> l == "fr" } })) {
            if (rig.all().isEmpty()) rig.put(*CardRig.ten(null).toTypedArray())
            val m = enter(); val e = rig.eyes!!; val card = m.state.value.card!!; m.wait(Phase.THINK); broken(e); val tries = e.tries; m.eyesFree!!.tap()
            var ms = 0; while (m.state.value.eyesFree != null) { pass(50); ms += 50; assertTrue("$ms ms", ms <= 6_300) }
            assertEquals("two tries", tries + 2, e.tries); assertEquals(1, e.renewed); assertEquals(CardsUi.NoEyesFree.BROKEN, m.state.value.noEyesFree); assertEquals(card.guid, m.state.value.card!!.guid); assertFalse(m.state.value.open); assertTrue(e.released); assertEquals(0, rig.reviews().size)
            m.open(); assertTrue("the usual screen works", m.state.value.open)
        }
    }
    @Test fun `the voice fails once - the second try is heard, nobody sees it`() {
        rig.put(*CardRig.ten(null).toTypedArray()); val m = enter(); m.wait(Phase.THINK); val e = rig.eyes!!; e.fails = { it == "fr" && e.renewed == 0 }; m.eyesFree!!.tap(); m.wait(Phase.WAIT); assertTrue(e.log.last().startsWith("fr:")); assertEquals(1, e.renewed)
    }
    @Test fun `the Arabic voice hangs - 3 s, the sentence instead, and after two cards no wait at all`() {
        rig.put(*CardRig.ten(null).toTypedArray()); val m = enter { it.hangs = { l -> l == "ar" } }; val e = rig.eyes!!
        m.wait(Phase.QUESTION); var ms = 0; while (e.now == 0) { pass(50); ms += 50 }; assertTrue("$ms", ms in 2_800..3_200); assertEquals("sound", e.log.single())
        m.know(); m.know(); m.wait(Phase.QUESTION); ms = 0; while (e.now == 0) { pass(50); ms += 50 }; assertTrue("$ms", ms <= 100)
    }

    @Test fun `a slow voice - Reussi only once the answer is heard`() {
        rig.put(*CardRig.ten(null).toTypedArray()); val m = enter { it.lag = 600 }; m.wait(Phase.ANSWER); pass(350); m.eyesFree!!.tap(); assertEquals(Phase.ANSWER, m.phase); assertTrue(rig.eyes!!.log.none { it.startsWith("fr:") })
        pass(700); m.eyesFree!!.tap(); assertEquals(Phase.BEEP, m.phase); until("written") { rig.reviews().map { it.origin } == listOf("tap") }
    }

    @Test fun `no volume - it waits with its sheet, starts when it is raised, and stops when it goes`() {
        rig.put(*CardRig.ten(null).toTypedArray()); val m = enter { it.loud = false }; val e = rig.eyes!!
        assertEquals(CardsUi.NoEyesFree.QUIET, m.state.value.noEyesFree); pass(60_000); assertNull(m.state.value.eyesFree); assertEquals(emptyList<String>(), e.log)
        e.loud = true; m.wait(Phase.WAIT); assertNull(m.state.value.noEyesFree)
        e.loud = false; pass(600); assertEquals(Phase.PAUSED, m.phase); assertTrue(m.eyesFree!!.quiet.value); m.eyesFree!!.tap(); pass(60_000); assertEquals("still nothing to hear", Phase.PAUSED, m.phase); assertEquals(0, rig.reviews().size)
        e.loud = true; pass(600); assertFalse(m.eyesFree!!.quiet.value); assertEquals("never by itself", Phase.PAUSED, m.phase); m.eyesFree!!.tap(); m.wait(Phase.THINK); m.eyesFree!!.leave()
        // The sheet closed, or the app left: it does not wait any more.
        for (stop in listOf<() -> Unit>({ m.noEyesFreeSeen() }, { m.inFront(false); m.inFront(true) })) {
            rig.whenEyes = { it.loud = false }; m.withoutLooking(words); until("the sheet") { m.state.value.noEyesFree == CardsUi.NoEyesFree.QUIET }; stop(); pass(500); assertNull(m.state.value.noEyesFree); rig.eyes!!.loud = true; pass(5_000); assertNull(m.state.value.eyesFree); assertTrue(rig.eyes!!.released)
        }
    }

    private fun cards(n: Int) = (0 until n).map { CardRig.word("w$it", "w$it", "s$it", it, state = CardState.REVIEW) }
    private fun settle() = repeat(20) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10); rig.reviews() }
    /** Anything at any time; the database must say the same as the session. */
    @Test fun `twenty people who touch anything at any time - the answers, the cards and the session say the same`() {
        for (seed in 1..20) {
            if (seed > 1) { rig.close(); rig = CardRig(ApplicationProvider.getApplicationContext()) }
            val r = Random(seed)
            val all = cards(12).mapIndexed { i, c -> if (i % 4 == 3) c.copy(state = CardState.NEW, memory = null, lastReviewAt = null) else if (i % 5 == 2) c.copy(sentenceAr = "", endMs = 0) else c }
            rig.put(*all.toTypedArray()); val origin = rig.all().associateBy { it.guid }
            val m = enter { if (seed % 3 == 0) it.voices -= "ar" }; if (m.phase == null) continue
            val story = ArrayList<String>(); val inIt = m.state.value.session!!.queue.map { it.guid }.toSet()
            repeat(120) {
                val run = m.eyesFree ?: return@repeat
                val a = r.nextInt(100); val what = when { a < 45 -> "tap"; a < 65 -> "back"; a < 68 -> "pause"; a < 71 -> "cut"; a < 74 -> "lower"; a < 78 -> "raise"; a < 80 -> "touched"; a < 82 -> "long"; a < 85 -> "press"; a < 87 -> "away"; a < 89 -> "volume"; else -> "wait" }
                story += "$what@${m.phase}"
                when (what) { "tap" -> run.tap(); "back" -> run.back(); "pause" -> run.pause(); "cut" -> run.cut(); "lower" -> run.lower(); "raise" -> run.raise(); "touched" -> run.touched(); "long" -> pass(45_000)
                    "press" -> { run.press(); pass(r.nextLong(700)); if (r.nextBoolean()) run.tap() else run.unpress() }; "away" -> { m.inFront(false); pass(r.nextLong(40_000)); m.inFront(true) }
                    "volume" -> { rig.eyes!!.loud = false; pass(r.nextLong(3_000)); rig.eyes!!.loud = true } }
                pass(listOf(50L, 200L, 450L, 900L, 2_500L, 7_000L)[r.nextInt(6)])
            }
            if (m.eyesFree != null) m.eyesFree!!.leave()
            settle(); val s = m.state.value.session!!; val logs = rig.reviews().groupBy { it.cardId }
            val rows = rows()
            val byId = rows.associate { it.id to it.guid }
            val done = logs.keys.size
            fun bad(why: String): Nothing = throw AssertionError("seed $seed: $why\n$story\n${rig.eyes!!.log}\nqueue=${s.queue.map { it.lemma }} done=${s.done} again=${s.again}\nlogs=${logs.map { byId[it.key] to it.value.map { l -> l.rating } }}")
            if (done != s.done) bad("done ${s.done}, answered $done")
            for (row in rows) {
                val n = logs[row.id].orEmpty().sortedBy { it.id }; val o = origin.getValue(row.guid)
                if (row.reps != o.reps + n.size) bad("${row.lemma} reps ${row.reps}")
                if (n.isEmpty() && rig.all().first { it.guid == row.guid } != o) bad("${row.lemma} changed")
                val inQueue = s.queue.count { it.guid == row.guid }
                val expect = when { row.guid !in inIt -> 0; n.isEmpty() -> 1; n.size == 1 && n[0].rating == 1 -> 1; else -> 0 }
                if (inQueue != expect) bad("${row.lemma} in queue $inQueue, expected $expect")
                if (n.size > 2 || n.size == 2 && n[0].rating != 1) bad("${row.lemma} too many ${n.map { it.rating }}")
                if (n.isNotEmpty() && n[0].sBefore != o.memory?.stability) bad("${row.lemma} before")
                s.queue.firstOrNull { it.guid == row.guid }?.let { q -> if (q.memory != rig.all().first { it.guid == row.guid }.memory) bad("${row.lemma} memory in queue") }
            }
            // Killed, then opened again.
            if (!s.over) { val saved = m.save(); val again = CardsModel(rig.kit, null, "fr", saved); until("again") { again.state.value.phase == CardsUi.Phase.CARD }; if (again.state.value.session!!.queue.map { it.guid } != s.queue.map { it.guid }) bad("reopened") }
        }
    }
}
