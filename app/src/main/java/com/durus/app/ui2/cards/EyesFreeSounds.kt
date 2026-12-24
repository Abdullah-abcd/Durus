package com.durus.app.ui2.cards

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.durus.core.cards.Beep
import com.durus.core.cards.Card
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** All that « Sans regarder » makes heard, on the media channel. One use: [release] at the end. Main thread. */
interface EyesFreeSounds {
    /** What the phone does with our sound. */
    interface Cuts {
        /** A call, another app, the earphones taken off. */
        fun cut()
        /** Lowered for a notification, then ours again. */
        fun lower()
        fun raise()
    }

    /** Is there a voice for this language in the phone? */
    suspend fun speaks(lang: String): Boolean
    suspend fun find(card: Card, online: Boolean): Clip?
    /** Waits until [clip] can start at once. */
    suspend fun ready(clip: Clip): Boolean
    fun prepare(clip: Clip)
    /** Cancelled: silent at once. True at the real end. [onSound]: it is really heard from now on. */
    suspend fun play(card: Card, clip: Clip, onSound: () -> Unit): Boolean
    suspend fun say(text: String, lang: String, onSound: () -> Unit): Boolean
    /** This voice did not answer: another try starts from nothing. */
    fun renew(lang: String)
    /** The media volume is high enough to hear something. */
    fun loud(): Boolean
    fun beep(beep: Beep)
    fun hushBeeps()
    /** The sound of the phone is ours. False: refused (a call). */
    fun take(cuts: Cuts): Boolean
    fun release()
}

/** The real ones. The voices, the sentences and the beeps share one place in front of the other apps: they never cut each other. */
class PhoneSounds(private val context: Context, private val sources: List<ClipSource>, private val lesson: ClipVoice, private val beforeSound: () -> Unit) : EyesFreeSounds {
    private val voices = HashMap<String, PhoneVoice>()
    private fun voice(lang: String) = voices.getOrPut(lang) { PhoneVoice(context, lang) }

    override suspend fun speaks(lang: String): Boolean { beeps(); return voice(lang).exists() }
    override suspend fun say(text: String, lang: String, onSound: () -> Unit): Boolean = voice(lang).speak(text, 1f, onSound)
    override fun renew(lang: String) { voices.remove(lang)?.release() }

    override suspend fun find(card: Card, online: Boolean): Clip? {
        for (s in sources) s.find(card, online)?.let { return it }
        return null
    }
    override suspend fun ready(clip: Clip) = lesson.ready(clip)
    override fun prepare(clip: Clip) = lesson.prepare(clip)
    override suspend fun play(card: Card, clip: Clip, onSound: () -> Unit): Boolean {
        val heard = lesson.play(clip, 1f, tapped = false, onSound)
        if (heard == Heard.YES) sources.forEach { it.heard(card, clip) }
        if (heard == Heard.UNREADABLE) sources.any { it.broken(card, clip) }
        return heard == Heard.YES
    }

    // ---- The three beeps ----

    private val pool: SoundPool by lazy { SoundPool.Builder().setMaxStreams(1).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build() }
    private var made: Map<Beep, Int>? = null
    private var stream = 0

    /** Made once for this phone, then read from its files. */
    private suspend fun beeps() {
        if (made != null) return
        val files = withContext(Dispatchers.IO) {
            val folder = File(context.noBackupFilesDir, "beeps").apply { mkdirs() }
            Beep.entries.associateWith { b -> File(folder, "${b.name.lowercase()}.wav").also { f -> b.wav().let { w -> if (f.length() != w.size.toLong()) f.writeBytes(w) } } }
        }
        val left = CompletableDeferred<Unit>()
        var n = 0
        pool.setOnLoadCompleteListener { _, _, _ -> if (++n == files.size) left.complete(Unit) }
        made = files.mapValues { pool.load(it.value.path, 1) }
        withTimeoutOrNull(1_000) { left.await() }
    }
    override fun beep(beep: Beep) { made?.get(beep)?.let { stream = pool.play(it, beep.volume, beep.volume, 1, 0, 1f) } }
    override fun hushBeeps() { if (stream != 0) pool.stop(stream); stream = 0 }

    // ---- The other apps, the calls, the earphones ----

    private val audio = context.getSystemService(AudioManager::class.java)
    /** At the last step before silence, nobody hears the words: that is zero too. Some devices (a car, a television) have no volume of their own. */
    override fun loud(): Boolean = audio.isVolumeFixed || !audio.isStreamMute(AudioManager.STREAM_MUSIC) &&
        audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 > audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * 7
    private var cuts: EyesFreeSounds.Cuts? = null
    private var held = false
    private val request: AudioFocusRequest by lazy {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            // A word under a ringtone is a word not heard.
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener(::focus, Handler(Looper.getMainLooper())).build()
    }
    internal fun focus(change: Int) {
        held = change == AudioManager.AUDIOFOCUS_GAIN
        when (change) { AudioManager.AUDIOFOCUS_GAIN -> cuts?.raise(); AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> cuts?.lower(); else -> cuts?.cut() }
    }
    private val noisy = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { cuts?.cut() } }

    override fun take(cuts: EyesFreeSounds.Cuts): Boolean {
        beforeSound()
        if (this.cuts == null) ContextCompat.registerReceiver(context, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        this.cuts = cuts
        if (!held) held = audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return held
    }

    override fun release() {
        if (cuts != null) { context.unregisterReceiver(noisy); audio.abandonAudioFocusRequest(request); cuts = null; held = false }
        if (made != null) pool.release()
        made = null; stream = 0
        lesson.release()
        voices.values.forEach { it.release() }
    }
}
