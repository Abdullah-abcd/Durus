package com.durus.app.ui2.cards

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.durus.core.cards.Answer
import com.durus.core.cards.Card
import com.durus.core.cards.CardState
import com.durus.core.cards.SentenceFault
import com.durus.core.words.Cue
import com.durus.core.words.WordFinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A session, the list of words and « Garder », on the real database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CardsModelTest {
    private val rig = CardRig(ApplicationProvider.getApplicationContext())
    @After fun close() = rig.close()

    private fun until(what: String, done: () -> Boolean) {
        repeat(400) { shadowOf(Looper.getMainLooper()).idle(); if (done()) return; Thread.sleep(5) }
        throw AssertionError("not after 2 s: $what")
    }
    private fun model(video: String? = null, saved: String? = null) = CardsModel(rig.kit, video, "fr", saved).also { m -> until("opened") { m.state.value.phase != CardsUi.Phase.LOADING } }
    private fun CardsModel.say(answer: Answer) { open(); answer(state.value.card!!.guid, answer); shadowOf(Looper.getMainLooper()).idle() }
    private fun CardsModel.untilEnd() = until("the end") { state.value.phase == CardsUi.Phase.END }.let { state.value.end!! }

    @Test fun `ten cards, one comes back, the end, five more, and each answer is saved at once`() {
        rig.put(*CardRig.ten(null).toTypedArray(), *Array(7) { CardRig.word("n$it", "n$it", "n", 50 + it) })
        val m = model()
        assertEquals(10, m.state.value.session!!.size)
        m.say(Answer.REVIEW_AGAIN)
        until("saved before the next") { rig.reviews().size == 1 }
        repeat(9) { m.say(Answer.KNOW) }
        assertTrue(m.state.value.session!!.isAgain); assertEquals(CardsUi.Phase.CARD, m.state.value.phase)
        m.say(Answer.KNOW)
        val end = m.untilEnd()
        assertEquals(10, end.cards); assertTrue(end.more); assertTrue(end.week.dots.single { it.today }.done)
        assertEquals(11, rig.reviews().size)
        assertEquals("one line per card and day", 10, rig.journal().count { it.first == "card_review" })
        m.more(); until("five more") { m.state.value.phase == CardsUi.Phase.CARD }
        assertEquals(5, m.state.value.session!!.size)
        repeat(5) { m.say(Answer.KNOW) }
        assertEquals("5 new words", 5, m.untilEnd().new.size)
    }

    @Test fun `closed by Android in the middle - the same card, the same side, the same lines`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = model(); m.say(Answer.REVIEW_AGAIN); m.say(Answer.KNOW); m.open()
        until("saved") { rig.reviews().size == 2 }
        val before = m.state.value; val text = m.save()
        val back = model(saved = text)
        assertEquals(before.card!!.guid, back.state.value.card!!.guid); assertTrue(back.state.value.open)
        assertEquals(before.session!!.let { listOf(it.size, it.done, it.again, it.queue.size) }, back.state.value.session!!.let { listOf(it.size, it.done, it.again, it.queue.size) })
        assertEquals("silent: nobody asked", 0, rig.voice.asked.count { it.clip == rig.voice.asked.last().clip && it.tapped })
        assertEquals("damaged: a new session", 0, model(saved = "{").state.value.session!!.done)
    }

    @Test fun `a double touch answers one card`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = model(); val first = m.state.value.card!!.guid
        m.answer(first, Answer.KNOW); assertEquals("not seen yet, no answer", 0, m.state.value.session!!.done)
        m.open(); m.answer(first, Answer.KNOW); m.answer(first, Answer.KNOW)
        assertEquals(1, m.state.value.session!!.done)
    }

    @Test fun `the sentence is wrong - the word goes on alone, « Annuler » brings it back, even after the answer`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = model(); val card = m.state.value.card!!
        m.open(); val undo = m.fault(SentenceFault.WRONG_TRANSLATION)
        assertEquals(card.guid, m.state.value.card!!.guid); assertEquals(SentenceFault.WRONG_TRANSLATION, m.state.value.card!!.fault); assertTrue(m.state.value.open)
        until("saved") { rig.card(card.lemma)!!.fault == SentenceFault.WRONG_TRANSLATION }
        undo(); assertNull(m.state.value.card!!.fault); until("undone") { rig.card(card.lemma)!!.fault == null }
        val late = m.fault(SentenceFault.SOUND_CUT); m.answer(card.guid, Answer.KNOW)
        until("answered") { rig.reviews().size == 1 }
        assertEquals("the answer does not lose it", SentenceFault.SOUND_CUT, rig.card(card.lemma)!!.fault)
        late(); until("undone after the answer") { rig.card(card.lemma)!!.fault == null }
        assertEquals("nor the other way round", 1, rig.card(card.lemma)!!.reps)
    }

    @Test fun `a kept sentence said wrong leaves the session whole, and can come back`() {
        val sentence = Card.ofSentence(com.durus.core.words.Sentence(CardRig.SAID, 1, 2, 0, 3), "v", 5, "Aujourd’hui", true)!!
        rig.put(sentence, CardRig.word("z", "z", "z", 9))
        val m = model(); assertEquals(sentence.guid, m.state.value.card!!.guid)
        m.open(); val undo = m.fault(SentenceFault.ARABIC_NOT_AS_SAID)
        assertEquals("z", m.state.value.card!!.lemma)
        until("aside") { rig.card(sentence.lemma)!!.state == CardState.SUSPENDED }
        undo(); assertEquals(sentence.guid, m.state.value.card!!.guid); until("back") { rig.card(sentence.lemma)!!.let { it.state == CardState.NEW && it.fault == null } }
    }

    @Test fun `nothing kept, nothing left for today, and the words of one lesson`() {
        assertEquals(CardsUi.Phase.EMPTY, model().state.value.phase)
        rig.put(CardRig.word("a", "a", "a", 1, video = "one"), CardRig.word("b", "b", "b", 2, video = "two"))
        assertEquals(listOf("b"), model("two").state.value.session!!.queue.map { it.lemma })
        model().let { it.say(Answer.KNOW); it.say(Answer.KNOW); assertFalse(it.untilEnd().more) }
        model().let { assertEquals(0, it.untilEnd().cards) }
    }

    @Test fun `what the card shows is kept, and sound and sentence are never both off`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = model()
        until("the sound started by itself") { rig.voice.asked.size == 1 }
        assertTrue(m.show { it.withSentence(false) }); assertFalse("the other one came back", m.show { it.withSound(false) })
        assertTrue(m.state.value.show.sentence)
        until("written") { rig.settings[CardOptions.SHOW] == "1011" }
        val silent = model(); shadowOf(Looper.getMainLooper()).idle()
        assertFalse(silent.state.value.show.sound); assertEquals(1, rig.voice.asked.size)
    }

    // ---- Mots ----

    private fun words() = WordsModel(rig.kit, "fr").also { m -> until("read") { m.state.value.phase == WordsUi.Phase.READY } }

    @Test fun `known, undone, learnt again`() {
        rig.put(*CardRig.ten(null).toTypedArray())
        val m = words(); assertEquals(10, m.state.value.tonight); assertEquals(3, m.state.value.minutes)
        val word = m.state.value.learn.first(); var undo: (() -> Unit)? = null
        m.know(word) { undo = it }; until("moved") { m.state.value.known.map { it.key } == listOf(word.key) && undo != null && m.state.value.tonight == 9 }
        assertEquals(CardState.KNOWN, rig.card(word.key)!!.state); assertTrue("word_known" to word.key in rig.journal())
        undo!!(); until("undone") { m.state.value.known.isEmpty() && m.state.value.learn.size == 10 }
        m.know(word) { }; until("known") { m.state.value.known.size == 1 && m.state.value.tonight == 9 }
        m.relearn(m.state.value.known.single()) { }; until("back") { m.state.value.learn.size == 10 }
        until("with its history") { rig.card(word.key)!!.state == CardState.REVIEW }
    }

    @Test fun `never more than ten announced, whatever waits`() {
        rig.put(*Array(60) { CardRig.word("w$it", "w$it", "w", it, state = CardState.REVIEW) })
        assertEquals(10, words().state.value.tonight)
    }

    // ---- Garder ----

    private fun add(at: Long = 11_000, word: String? = null) = AddCard(rig.kit, CoroutineScope(Job() + Dispatchers.Main.immediate), "aaaaaaaaaaa", at, word, "fr").also { a -> until("read") { a.state.value.phase != AddUi.Phase.LOADING && !a.state.value.translating } }

    @Test fun `the sentence of this moment, its words, and the one after`() {
        val a = add()
        assertEquals(CardRig.SAID, a.state.value.pieces.joinToString("") { it.piece.text }); assertTrue(a.state.value.first); assertFalse(a.state.value.last)
        a.move(1); until("moved") { a.state.value.pieces.first().piece.text == "ثم" && !a.state.value.translating }
        assertTrue(a.state.value.last); assertEquals("Puis nous écrivons dans le cahier", a.state.value.translation)
        a.move(-1); until("back") { a.state.value.first }
    }

    @Test fun `keep a word, once`() {
        val a = add(word = "جديدا"); assertTrue(a.canKeepWord); var done = 0
        a.keepWord { done++ }; until("kept") { done == 1 }
        val card = rig.all().single(); assertEquals("nouveau", card.senseFr); assertEquals(CardRig.SAID, card.sentenceAr); assertEquals(9_700L to 13_300L, card.startMs to card.endMs); assertEquals("Aujourd’hui, nous lisons un nouveau chapitre", card.sentenceTr)
        until("said") { add(word = "جديدا").let { b -> until("checked") { b.state.value.kept }; true } }
        a.keepWord { done++ }; until("again") { done == 2 }; assertEquals(1, rig.all().size)
    }

    @Test fun `a word without a sense is never a card, the sentence can be`() {
        val a = add(word = "نقرأ"); assertNotNull(a.state.value.word); assertFalse(a.canKeepWord)
        a.keepWord { }; shadowOf(Looper.getMainLooper()).idle(); assertEquals(0, rig.all().size)
        var done = false; a.keepSentence { done = true }; until("kept") { done }
        assertTrue(rig.all().single().isPhrase); assertEquals("it comes tonight", 1, words().state.value.tonight)
    }

    @Test fun `no translation, no sentence card - no list of words, still usable`() {
        rig.text.translations = emptyMap(); rig.lexicon = WordFinder { emptyList() }
        val a = add(); assertNull(a.state.value.translation); assertFalse(a.state.value.anySense)
        a.keepSentence { }; shadowOf(Looper.getMainLooper()).idle(); assertEquals(0, rig.all().size)
        rig.text.translations = mapOf(CardRig.SAID to "x"); a.retranslate(); until("came") { a.state.value.translation == "x" }
    }

    @Test fun `known without being a card`() {
        val a = add(word = "جديدا"); var done = false
        a.know { done = true }; until("known") { done }
        assertEquals(0, rig.all().size); assertEquals("nouveau", words().state.value.known.single().sense)
    }

    @Test fun `no Arabic text, no internet, before the first line`() {
        rig.text.answer = LessonText.Answer.None; assertEquals(AddUi.Phase.NONE, add().state.value.phase)
        rig.text.answer = LessonText.Answer.Unreachable; assertEquals(AddUi.Phase.FAILED, add().state.value.phase)
        rig.online.value = false; assertEquals(AddUi.Phase.OFFLINE, add().state.value.phase)
        rig.text.answer = LessonText.Answer.Found(CardRig.CUES); assertEquals(AddUi.Phase.READY, add(at = 0).state.value.phase)
    }

    // ---- The text of a lesson ----

    private class Source(var saved: List<Cue>? = null, val tracks: () -> List<SubtitledLesson.Source.Track> = { emptyList() }, var on: Boolean = true) : SubtitledLesson.Source {
        val asked = ArrayList<String>()
        override fun saved(videoId: String) = saved
        override fun tracks(videoId: String) = tracks()
        override fun translate(text: String, lang: String): String? { asked += text; return "machine" }
        override fun online() = on
    }
    private fun track(lang: String, auto: Boolean, vararg cues: Cue) = SubtitledLesson.Source.Track(lang, auto, false) { cues.toList() }

    @Test fun `only Arabic is offered as Arabic, and somebody's translation comes before the machine`() = rig.io {
        val french = Cue(9_000, 12_000, "Bonjour à tous")
        assertEquals(LessonText.Answer.None, SubtitledLesson(Source(tracks = { listOf(track("fr", false, french)) })).arabic("v"))
        assertEquals("a wrong label", LessonText.Answer.None, SubtitledLesson(Source(tracks = { listOf(track("ar", true, french)) })).arabic("v"))
        val source = Source(tracks = { listOf(track("ar", true, *CardRig.CUES.toTypedArray()), track("fr", false, Cue(0, 9_000, "avant"), french, Cue(16_000, 18_000, "après"))) })
        val text = SubtitledLesson(source)
        assertEquals(LessonText.Answer.Found(CardRig.CUES), text.arabic("v"))
        assertEquals(LessonText.Translation("Bonjour à tous", byPerson = true), text.translate("v", CardRig.SAID, 9_700, 13_300, "fr"))
        assertEquals("nothing written in English", LessonText.Translation("machine", byPerson = false), text.translate("v", CardRig.SAID, 9_700, 13_300, "en"))
        assertEquals(LessonText.Answer.Unreachable, SubtitledLesson(Source(tracks = { throw java.io.IOException() })).arabic("v"))
        assertEquals(LessonText.Answer.Unreachable, SubtitledLesson(Source(on = false)).arabic("v"))
        assertEquals("saved with the lesson: without internet", LessonText.Answer.Found(CardRig.CUES), SubtitledLesson(Source(saved = CardRig.CUES, on = false)).arabic("v"))
    }

    @Test fun `the options, whatever is written`() {
        for (bad in listOf(null, "", "1", "1001", "abcd")) assertEquals(bad, com.durus.core.cards.CardShow(), CardOptions.show(bad))
        assertEquals(com.durus.core.cards.CardShow(image = false, autoPlay = false), CardOptions.show("0110"))
        rig.settings[CardOptions.NEW_PER_DAY] = "15"; assertEquals(15, rig.io { rig.kit.options.values() }.newPerDay)
        rig.settings[CardOptions.NEW_PER_DAY] = "500"; assertEquals(10, rig.io { rig.kit.options.values() }.newPerDay)
    }
}
