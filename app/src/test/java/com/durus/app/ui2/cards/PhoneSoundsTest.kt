package com.durus.app.ui2.cards

import android.app.Application
import android.content.Intent
import android.media.AudioManager
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowTextToSpeech

/** What the phone does to « Sans regarder »: the other apps, the earphones, the voice. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PhoneSoundsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lesson = 0
    private val sounds = PhoneSounds(app, emptyList(), CardRig.FakeVoice()) { lesson++ }
    private val seen = ArrayList<String>()
    private val cuts = object : EyesFreeSounds.Cuts { override fun cut() { seen += "cut" }; override fun lower() { seen += "lower" }; override fun raise() { seen += "raise" } }
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test fun `calls, notifications, earphones, and all is given back`() {
        val audio = shadowOf(app.getSystemService(AudioManager::class.java))
        assertTrue(sounds.take(cuts)); assertEquals("the lesson is stopped", 1, lesson)
        val asked = audio.lastAudioFocusRequest
        assertTrue(asked.audioFocusRequest.willPauseWhenDucked()); assertEquals(AudioManager.AUDIOFOCUS_GAIN, asked.durationHint)
        sounds.focus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK); sounds.focus(AudioManager.AUDIOFOCUS_GAIN); sounds.focus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT); sounds.focus(AudioManager.AUDIOFOCUS_LOSS)
        app.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY)); idle()
        assertEquals(listOf("lower", "raise", "cut", "cut", "cut"), seen)
        audio.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED); assertFalse("a call", sounds.take(cuts))
        audio.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED); assertTrue(sounds.take(cuts))
        sounds.release(); assertEquals(asked.audioFocusRequest, audio.lastAbandonedAudioFocusRequest)
        app.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY)); idle(); assertEquals(5, seen.size)
    }

    @Test fun `the volume - zero, almost zero, and high enough`() {
        val audio = app.getSystemService(AudioManager::class.java); val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        fun at(v: Int) = audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0).let { sounds.loud() }
        assertFalse(at(0)); if (max == 15) assertFalse(at(1)); assertTrue(at(max / 3)); assertTrue(at(max))
    }

    @Test fun `the voice of the sense - there or not, and the end of the one before does not end this one`() {
        ShadowTextToSpeech.addLanguageAvailability(Locale("fr"))
        val fr = PhoneVoice(app, "fr"); val en = PhoneVoice(app, "en")
        val there = scope.async { fr.exists() }; idle(); shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance()).onInitListener.onInit(TextToSpeech.SUCCESS); idle(); assertTrue(there.getCompleted())
        val tts = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
        val missing = scope.async { en.exists() }; idle(); shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance()).onInitListener.onInit(TextToSpeech.SUCCESS); idle(); assertFalse(missing.getCompleted())

        val one = scope.async { fr.speak("un", 1f) {} }; val old = tts.utteranceProgressListener; one.cancel()
        val two = scope.async { fr.speak("deux", 1f) {} }
        old.onStop("card-1", true); tts.utteranceProgressListener.onStop("card-1", true); assertFalse("still speaking", two.isCompleted)
        tts.utteranceProgressListener.onDone("card-2"); idle(); assertTrue(two.getCompleted())
    }
}
