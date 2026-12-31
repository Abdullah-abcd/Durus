package com.durus.app.ui2.cards

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** A voice of Android, when the person has one: Arabic, or the language of the sense for « Sans regarder ». */
class PhoneVoice(private val context: Context, private val language: String = "ar") : SpeakVoice {
    private var engine: TextToSpeech? = null
    private var asked: CompletableDeferred<Boolean>? = null
    /** A name for each thing said: « stopped » of the one before comes late, and must not end the new one. */
    private var said = 0

    override suspend fun exists(): Boolean = withContext(Dispatchers.Main.immediate) {
        val answer = asked ?: CompletableDeferred<Boolean>().also { a ->
            asked = a
            engine = TextToSpeech(context.applicationContext) { status ->
                val e = engine
                // LANG_MISSING_DATA is negative too: no download is started, nothing is asked.
                a.complete(status == TextToSpeech.SUCCESS && e != null && e.setLanguage(Locale(language)) >= TextToSpeech.LANG_AVAILABLE)
            }
        }
        withTimeoutOrNull(5_000) { answer.await() } ?: false
    }

    override suspend fun speak(text: String, speed: Float, onSound: () -> Unit): Boolean = withContext(Dispatchers.Main.immediate) {
        if (!exists()) return@withContext false
        val e = engine ?: return@withContext false
        val end = CompletableDeferred<Boolean>()
        val name = "card-${++said}"
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        e.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { if (id == name) main.post { if (!end.isCompleted) onSound() } }
            override fun onDone(id: String?) { if (id == name) end.complete(true) }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { if (id == name) end.complete(false) }
            override fun onError(id: String?, code: Int) { if (id == name) end.complete(false) }
            override fun onStop(id: String?, interrupted: Boolean) { if (id == name) end.complete(true) }
        })
        e.setSpeechRate(speed)
        try {
            if (e.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), name) != TextToSpeech.SUCCESS) false
            else withTimeoutOrNull(40_000) { end.await() } ?: false
        } finally { e.stop() }
    }

    override fun release() { engine?.shutdown(); engine = null; asked = null }
}
