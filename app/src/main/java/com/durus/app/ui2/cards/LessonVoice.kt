@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui2.cards

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.source.ClippingMediaSource
import androidx.media3.exoplayer.source.SilenceMediaSource
import com.durus.app.core.BackgroundErrors
import com.durus.app.data.model.QueueItem
import com.durus.app.player2.AdaptiveMedia
import com.durus.app.player2.AppMedia
import com.durus.app.player2.Media3Adapter
import com.durus.app.player2.MediaSources
import com.durus.core.catalog.AuthorizedVideo
import com.durus.core.gate.GatePriority
import com.durus.core.gate.GateRequest
import com.durus.core.gate.GateResult
import com.durus.core.gate.YoutubeGate
import com.durus.core.player.ErrorSignal
import com.durus.core.player.FailureClass
import com.durus.core.player.ResolveMode
import com.durus.core.player.StreamEngine
import com.durus.core.player.classify
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers

/**
 * The sentence of a card, played again from its lesson: the sound alone, with the same permissions, the same door to YouTube and
 * the same requests as the player of the lessons. Two small players, one for the card on the screen and one for the next (and one for
 * the card before in « Sans regarder »), so that « Réécouter » and the next card start without a wait. Nothing is written: no place in the lesson, no listening time, no file.
 */
class LessonVoice(
    private val context: Context,
    private val engine: StreamEngine,
    private val gate: YoutubeGate,
    private val sources: MediaSources,
    private val authorize: suspend (QueueItem, tapped: Boolean) -> Outcome<AuthorizedVideo>,
    /** The links of this lesson did not work: ask for others next time. */
    private val forget: (videoId: String) -> Unit = {},
    /** The lesson that was playing goes silent. */
    private val beforeSound: () -> Unit = {},
    private val renderers: (Context) -> RenderersFactory = { DefaultRenderersFactory(it) },
    /** False: somebody else watches the calls, the other apps and the earphones for all the sounds together (« Sans regarder »). */
    private val alone: Boolean = true,
    /** So many sounds stay ready together. */
    private val kept: Int = 2,
) : ClipVoice {
    private val scope: CoroutineScope = BackgroundErrors.scope(Dispatchers.Main.immediate)

    private class Ready(val clip: Clip, val player: ExoPlayer) { lateinit var loaded: Deferred<Boolean> }
    /** The first one is the first to go: the last asked for or heard stays. */
    private val ready = ArrayList<Ready>()

    override fun prepare(clip: Clip) {
        ready.firstOrNull { it.clip == clip }?.let { ready.remove(it); ready.add(it); return }
        // YouTube refused somewhere in the app: nothing is asked that nobody waits for.
        if (!clip.inPhone && gate.closedUntil != null) return
        load(clip, GateRequest(GatePriority.Preload))
    }

    override suspend fun ready(clip: Clip): Boolean {
        val known = ready.firstOrNull { it.clip == clip }?.takeIf { !it.loaded.isCompleted || it.loaded.await() || run { drop(it); false } }
        val r = known ?: load(clip, GateRequest(GatePriority.Play))
        // It is the next one to be heard: what is prepared after it must take the place of another.
        if (ready.remove(r)) ready.add(r)
        if (!r.loaded.await()) return false
        val end = CompletableDeferred<Boolean>()
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) { said(state) }
            fun said(state: Int) { if (state == Player.STATE_READY || state == Player.STATE_ENDED) end.complete(true) }
            override fun onPlayerError(error: PlaybackException) { end.complete(false) }
        }
        r.player.addListener(listener)
        // An error stays there: « play » tries again with other links, and says it if the file is damaged.
        if (r.player.playerError != null) end.complete(clip.inPhone) else listener.said(r.player.playbackState)
        try { return end.await() } finally { r.player.removeListener(listener) }
    }

    override suspend fun play(clip: Clip, speed: Float, tapped: Boolean, onSound: () -> Unit): Heard {
        beforeSound()
        // Links live a few hours, and a player can fail once on a good file: a second try with new ones, then it is a failure.
        repeat(2) { attempt ->
            val r = usable(clip, tapped) ?: return Heard.NO
            val end = r.player.hear(speed, onSound)
            if (end == End.YES) return Heard.YES
            if (end == End.LEFT) return Heard.LEFT
            drop(r)
            if (end == End.TOO_LONG) return Heard.NO
            if (!clip.inPhone) forget(clip.videoId)
            if (attempt == 1) return if (clip.inPhone && end == End.UNREADABLE) Heard.UNREADABLE else Heard.NO
        }
        return Heard.NO
    }

    /** A silence that is really played: Android tells this player too when the sound is taken, or the earphones. */
    private var hush: ExoPlayer? = null
    override suspend fun quiet(ms: Long): Boolean {
        val player = hush ?: newPlayer().also { hush = it }
        player.setMediaSource(SilenceMediaSource(ms * 1_000))
        player.prepare()
        val from = SystemClock.elapsedRealtime()
        val end = player.hear(1f) {}
        if (end == End.LEFT) return false
        // This player failed: the silence stays as long.
        if (end != End.YES) { hush = null; player.release(); delay(ms - (SystemClock.elapsedRealtime() - from)) }
        return true
    }

    private suspend fun usable(clip: Clip, tapped: Boolean): Ready? {
        val known = ready.firstOrNull { it.clip == clip }
        if (known != null) {
            // Still waiting behind other work, or refused because nobody had asked: now somebody does.
            if (known.loaded.isCompleted && known.loaded.await()) { ready.remove(known); ready.add(known); return known }
            drop(known)
        }
        val asked = load(clip, GateRequest(GatePriority.Play, tapped = tapped))
        return if (withTimeoutOrNull(START_MS) { asked.loaded.await() } == true) asked else { drop(asked); null }
    }

    private fun load(clip: Clip, request: GateRequest): Ready {
        while (ready.size >= kept) drop(ready.first())
        val r = Ready(clip, newPlayer())
        ready += r
        r.loaded = scope.async {
            val media = when (val found = find(clip, request)) {
                is Outcome.Ok -> found.value
                is Outcome.Fail -> { tellGate(found, request); return@async false }
            }
            outcome("card_sound") {
                val whole = sources.create(media, MediaItem.Builder().setMediaId("card:${clip.videoId}").build(), ARABIC)
                r.player.setMediaSource(ClippingMediaSource.Builder(whole).setStartPositionMs(clip.startMs).setEndPositionMs(clip.endMs).build())
                r.player.prepare()
            }.also { if (it is Outcome.Fail) BackgroundErrors.note(it.cause) } is Outcome.Ok
        }
        return r
    }

    private suspend fun find(clip: Clip, request: GateRequest): Outcome<AppMedia> {
        clip.file?.let { return Outcome.Ok(it) }
        val allowed = authorize(QueueItem(clip.videoId, "", ""), request.tapped)
        if (allowed is Outcome.Fail) return allowed
        val answer = gate.run(request.priority) { engine.resolve(clip.videoId, ResolveMode.Normal, true, request) }
        return when (val media = (answer as? GateResult.Done)?.value) {
            null -> Outcome.Fail(com.durus.core.util.Failure("superseded", "something else was asked for"))
            is Outcome.Fail -> media
            is Outcome.Ok -> when (val m = media.value) {
                is AdaptiveMedia -> Outcome.Ok(m.copy(video = emptyList()))
                is AppMedia -> Outcome.Ok(m)
                else -> Outcome.Fail(com.durus.core.util.Failure("card_sound", "unknown media"))
            }
        }
    }

    /** YouTube takes us for a robot: like the player, stop asking for a while. */
    private fun tellGate(fail: Outcome.Fail, request: GateRequest) {
        val why = classify(ErrorSignal(fail.cause.error, fail.cause.message))
        if (why.cls == FailureClass.Refused && !why.fromGate && request.priority == GatePriority.Play) gate.refused()
    }

    private fun drop(r: Ready) {
        ready.remove(r)
        r.loaded.cancel()
        r.player.release()
    }

    private fun newPlayer(): ExoPlayer = ExoPlayer.Builder(context, renderers(context))
        // A few seconds of voice: small buffers, and what was heard stays, for « Réécouter ».
        .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(15_000, 20_000, 250, 500).setBackBuffer(20_000, true).build())
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), alone)
        .setHandleAudioBecomingNoisy(alone)
        .build().apply { trackSelectionParameters = trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).build() }

    private enum class End { YES, LEFT, ERROR, UNREADABLE, TOO_LONG }

    private suspend fun ExoPlayer.hear(speed: Float, onSound: () -> Unit): End {
        playerError?.let { note(it); return ended(it) } // failed while it was made ready
        val started = CompletableDeferred<Unit>()
        val end = CompletableDeferred<End>()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { if (isPlaying && started.complete(Unit)) onSound() }
            override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) end.complete(End.YES) }
            // A call, the earphones taken off: not a failure, and it must not start again by itself.
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { if (!playWhenReady && reason != Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) end.complete(End.LEFT) }
            // Taken for a moment only (a message, a call): Android would start it again alone.
            override fun onPlaybackSuppressionReasonChanged(reason: Int) { if (reason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) end.complete(End.LEFT) }
            override fun onPlayerError(error: PlaybackException) { note(error); end.complete(ended(error)) }
        }
        addListener(listener)
        try {
            seekTo(0)
            playbackParameters = PlaybackParameters(speed)
            playWhenReady = true
            // The end counts too: an error comes before any sound.
            val began = withTimeoutOrNull(START_MS) { kotlinx.coroutines.selects.select<Unit> { started.onAwait { }; end.onAwait { } } }
            if (began == null) return End.TOO_LONG
            val most = START_MS + ((duration.takeIf { it > 0 } ?: 15_000L) / speed).toLong()
            return withTimeoutOrNull(most) { end.await() } ?: End.TOO_LONG
        } finally {
            removeListener(listener)
            pause()
        }
    }

    /** What the file itself says. A decoder that is busy, or a phone without a free audio output, is not its fault. */
    private fun ended(error: PlaybackException) = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED, PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND, PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED, PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODING_FAILED, PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> End.UNREADABLE
        else -> End.ERROR
    }

    private fun note(error: PlaybackException) {
        val why = Media3Adapter.classified(error, fromFile = false)
        if (why.cls == FailureClass.Refused && !why.fromGate) gate.refused()
    }

    override fun release() {
        scope.cancel()
        ready.toList().forEach(::drop)
        hush?.release()
        hush = null
    }

    companion object {
        /** After this, the screen says that the sound does not answer. */
        const val START_MS = 20_000L
        private const val ARABIC = "ar"
    }
}
