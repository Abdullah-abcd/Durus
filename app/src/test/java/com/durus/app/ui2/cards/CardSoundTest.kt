package com.durus.app.ui2.cards

import android.app.Application
import android.os.Looper
import com.durus.app.player2.LocalFile
import com.durus.core.cards.Card
import com.durus.core.cards.SentenceFault
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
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

/** « Réécouter », « Lent », « En boucle », and the three cases of the sound. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CardSoundTest {
    private val scope = CoroutineScope(Job() + Dispatchers.Main.immediate)
    private val voice = CardRig.FakeVoice()
    private val phone = CardRig.FakePhone()
    private var saved = emptySet<String>()
    private val sound = CardSound(scope, listOf(SavedLesson { if (it in saved) LocalFile("file:///$it", 1) else null }, LessonOnline), voice, phone)
    private val card = CardRig.word("a", "a", "a")
    private val next = CardRig.word("b", "b", "b").copy(startMs = 20_000, endMs = 22_000)
    private val ui get() = sound.state.value
    private fun idle(ms: Long = 0) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    private fun begin() { voice.last.onSound(); idle() }
    private fun end(ok: Boolean = true) { voice.last.end.complete(ok); idle() }
    @After fun close() = scope.cancel()

    @Test fun `it starts by itself, the next card is made ready, and « Réécouter » has no limit`() {
        sound.show(card, next, online = true, start = true); idle()
        assertEquals(SoundStep.WAITING, ui.step); assertFalse(voice.last.tapped)
        assertEquals("the next one after the present one", listOf(next.startMs), voice.prepared.map { it.startMs })
        begin(); assertEquals(SoundStep.PLAYING, ui.step)
        end(); assertEquals(SoundStep.IDLE, ui.step)
        repeat(20) { sound.replay(); idle(); begin(); assertTrue(voice.last.tapped) }
        assertEquals(21, voice.asked.size)
        assertEquals("each one silences the one before", 19, voice.asked.drop(1).count { it.stopped })
    }

    @Test fun `the lesson in the phone comes first, then the internet, then nothing`() {
        saved = setOf(card.videoId)
        sound.show(card, null, online = true, start = false); idle(); assertTrue(ui.clip!!.inPhone)
        sound.show(card, null, online = false, start = false); idle(); assertTrue("without internet too", ui.clip!!.inPhone)
        saved = emptySet()
        sound.show(card, null, online = true, start = false); idle(); assertFalse(ui.clip!!.inPhone)
        sound.show(card, null, online = false, start = true); idle(); assertNull(ui.clip); assertTrue(ui.looked)
        sound.show(card.setAside(SentenceFault.SOUND_CUT), null, online = true, start = true); idle(); assertNull("a word alone has no passage", ui.clip)
        assertEquals(0, voice.asked.size)
    }

    @Test fun `loop - the sentence, a silence as long, 10 times at most`() {
        sound.show(card, null, true, start = false); idle()
        sound.loop(); idle()
        for (round in 1..10) {
            assertEquals(round, ui.round); assertTrue(ui.loop)
            begin(); end()
            assertEquals(SoundStep.SILENCE, ui.step)
            idle(card.endMs - card.startMs - 100); assertEquals("still the silence", round, voice.asked.size)
            idle(200)
        }
        assertEquals(10, voice.asked.size); assertFalse(ui.loop); assertEquals(SoundStep.IDLE, ui.step)
    }

    @Test fun `loop - stopped by its button, and slow makes the silence longer`() {
        sound.show(card, null, true, start = false); idle()
        sound.slow(); assertTrue(ui.slow); assertEquals("chosen, nothing plays", 0, voice.asked.size)
        sound.loop(); idle(); assertEquals(0.75f, voice.last.speed)
        begin(); end(); idle(3_700); assertEquals(1, voice.asked.size); idle(1_200); assertEquals(2, voice.asked.size)
        sound.loop(); idle(); assertFalse(ui.loop); assertTrue(voice.last.stopped); idle(20_000); assertEquals(2, voice.asked.size)
    }

    @Test fun `slow while it plays starts again slowly, and stays for the next card`() {
        sound.show(card, null, true, start = true); idle(); begin()
        sound.slow(); idle(); assertEquals(0.75f, voice.last.speed); assertEquals(2, voice.asked.size)
        sound.show(next, null, true, start = true); idle(); assertEquals(0.75f, voice.last.speed)
    }

    @Test fun `it does not answer - said, and another touch tries again`() {
        sound.show(card, null, true, start = true); idle(); end(false)
        assertEquals(SoundStep.FAILED, ui.step)
        sound.replay(); idle(); assertEquals(SoundStep.WAITING, ui.step); begin(); end(); assertEquals(SoundStep.IDLE, ui.step)
        sound.loop(); idle(); end(false); assertEquals(SoundStep.FAILED, ui.step); assertFalse(ui.loop)
    }

    @Test fun `only a sound that cannot be read is taken away`() {
        val told = ArrayList<Clip>()
        val kept = object : ClipSource {
            override suspend fun find(card: Card, online: Boolean) = if (told.isEmpty()) Clip(card.videoId, 0, 4_000, LocalFile("file:///kept", 4_000)) else null
            override suspend fun broken(card: Card, clip: Clip) = told.add(clip)
        }
        val s = CardSound(scope, listOf(kept, LessonOnline), voice, phone)
        s.show(card, null, online = true, start = true); idle()
        voice.last.end.complete(false); idle()
        assertTrue("no answer: it stays", told.isEmpty()); assertEquals(SoundStep.FAILED, s.state.value.step); assertTrue(s.state.value.clip!!.inPhone)
        s.replay(); idle(); voice.last.unreadable = true; voice.last.end.complete(false); idle()
        assertEquals(1, told.size); assertFalse("the lesson in its place", voice.last.clip.inPhone); assertEquals(SoundStep.WAITING, s.state.value.step)
    }

    @Test fun `the voice of the phone never speaks by itself, and says the sentence`() {
        phone.here = true
        sound.show(card, null, online = false, start = true); idle()
        assertTrue(ui.phoneExists); assertEquals(emptyList<String>(), phone.said)
        sound.speak(); idle(); assertEquals(listOf(card.sentenceAr), phone.said); assertTrue(ui.phone); assertEquals(SoundStep.PLAYING, ui.step)
        sound.stop(); idle(); assertFalse(ui.phone)
        sound.show(card.setAside(SentenceFault.ARABIC_NOT_AS_SAID), null, false, false); idle(); sound.speak(); idle()
        assertEquals("the sentence is wrong: only the word", card.surface, phone.said.last())
    }

    @Test fun `the internet comes and goes`() {
        sound.show(card, null, online = false, start = true); idle(); assertNull(ui.clip)
        sound.network(card, true); idle(); assertFalse(ui.clip!!.inPhone); assertEquals("nobody asked", 0, voice.asked.size)
        sound.replay(); idle(); begin()
        sound.network(card, false); idle(); assertEquals("what is heard goes on", SoundStep.PLAYING, ui.step)
        end(); sound.network(card, false); idle(); assertNull(ui.clip)
    }

    @Test fun `loop - another app or the earphones end it, in the sentence or in the silence, and nothing starts again`() {
        for (inSilence in listOf(false, true)) {
            voice.takenInSilence = inSilence; val before = voice.asked.size
            sound.show(card, null, true, start = false); idle(); sound.loop(); idle(); begin()
            if (inSilence) end() else { voice.last.left = true; end(false) }
            idle(60_000)
            assertEquals("said once", before + 1, voice.asked.size); assertFalse(ui.loop); assertEquals("not a failure", SoundStep.IDLE, ui.step)
        }
        voice.takenInSilence = false; sound.loop(); idle(); begin(); end(); idle(5_000); assertEquals("a touch starts it again", 2, ui.round)
    }

    @Test fun `only a sound heard to its end is said to be good`() {
        val good = ArrayList<Clip>()
        val kept = object : ClipSource {
            override suspend fun find(card: Card, online: Boolean) = Clip(card.videoId, 0, 4_000, LocalFile("file:///kept", 4_000))
            override suspend fun heard(card: Card, clip: Clip) { good += clip }
        }
        val s = CardSound(scope, listOf(kept), voice, phone)
        s.show(card, null, online = false, start = true); idle(); end(false); assertTrue(good.isEmpty())
        s.replay(); idle(); voice.last.left = true; end(false); assertTrue(good.isEmpty())
        s.replay(); idle(); begin(); end(); assertEquals(1, good.size)
    }
}
