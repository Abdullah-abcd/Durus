@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player2

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import com.durus.core.player.Classified
import com.durus.core.player.DevicePort
import com.durus.core.player.Effect
import com.durus.core.player.ErrorSignal
import com.durus.core.player.Event
import com.durus.core.player.PlayId
import com.durus.core.player.classify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Carries out the orders of the player machine on ExoPlayer, and tells it what happens, always with the playback id and the
 * epoch the player really holds (§3.1). Main thread only. ExoPlayer belongs to the service and may come later than the
 * orders, or go away: the state does not live here.
 */
class Media3Adapter(
    private val scope: CoroutineScope,
    private val source: (AppMedia, MediaItem, audioLang: String?) -> MediaSource,
    private val describe: (videoId: String) -> MediaMetadata,
    private val bytes: () -> Long,
    private val send: (Event) -> Unit,
    private val hooks: Hooks = object : Hooks {},
) : DevicePort {
    interface Hooks {
        /** An order arrived and the service is not there. */
        fun playerNeeded() = Unit
        /** Where to jump when [posMs] is inside a part to skip. */
        fun skipTo(videoId: String, posMs: Long): Long? = null
        /** Half a second of real playback. */
        fun heard() = Unit
    }

    private class Held(val playId: PlayId, var epoch: Int, val videoId: String, val media: AppMedia, val startAtMs: Long = 0)

    var exo: ExoPlayer? = null
        private set
    private var held: Held? = null
    private var appended: Held? = null
    /** What was playing before Media3 moved to the appended item by itself. */
    private var before: Held? = null

    private val waiting = ArrayList<Effect.Device>()
    private var noPlayer: Job? = null
    private var ticker: Job? = null

    private var videoWanted = true
    private var speed = 1f
    private var maxQuality: Int? = null
    /** "Listen only": the picture is not even downloaded. */
    var soundOnly = false
        set(value) { field = value; applyLimits() }

    /** ExoPlayer waits for the end of a call: it must not be paused, or Android would never tell us that the call ended. */
    private var waitsForFocus = false

    /** The playback ExoPlayer holds, for the notification and the screens. */
    val holds: PlayId? get() = held?.playId

    fun attach(player: ExoPlayer) {
        detach()
        exo = player
        player.addListener(listener)
        player.setPlaybackSpeed(speed)
        applyLimits()
        noPlayer?.cancel(); noPlayer = null
        val orders = waiting.toList()
        waiting.clear()
        orders.forEach(::apply)
        ticker = scope.launch { var n = 0; while (true) { delay(HALF_SECOND); tick(++n) } }
    }

    /** The service goes away. */
    fun detach() {
        val player = exo ?: return
        tellPosition()
        ticker?.cancel(); ticker = null
        player.removeListener(listener)
        exo = null
        held?.let { send(Event.PlayerLost(it.playId, it.epoch)) }
        forget()
    }

    private fun forget() { held = null; appended = null; before = null; waitsForFocus = false }

    override fun apply(effect: Effect.Device) {
        when (effect) { // kept for the next player as well
            is Effect.EnableVideoTrack -> { videoWanted = effect.enabled; return applyLimits() }
            is Effect.ApplySettings -> {
                maxQuality = effect.maxHeight
                if (speed != effect.speed) { speed = effect.speed; exo?.setPlaybackSpeed(speed) }
                return applyLimits()
            }
            else -> Unit
        }
        val player = exo ?: return keepForLater(effect)
        when (effect) {
            is Effect.Prepare -> prepare(player, effect)
            is Effect.PlayerPlay -> if (held?.playId == effect.playId) play(player)
            is Effect.PlayerPause -> if (held?.playId == effect.playId && !waitsForFocus) player.pause()
            is Effect.PlayerSeek -> held?.takeIf { it.playId == effect.playId }?.let { it.epoch = effect.epoch; player.seekTo(effect.posMs) }
            is Effect.PlayerStop -> if (held?.playId == effect.playId) empty(player)
            is Effect.Append -> append(player, effect)
            is Effect.RemoveAppended -> removeAppended(player, effect.playId)
            is Effect.EnableVideoTrack, is Effect.ApplySettings -> Unit
        }
    }

    // ---- Orders -----------------------------------------------------------------------------------------------------

    private fun keepForLater(effect: Effect.Device) {
        if (effect is Effect.Prepare || effect is Effect.PlayerStop) waiting.clear()
        if (effect is Effect.PlayerStop) { noPlayer?.cancel(); noPlayer = null; return }
        waiting += effect
        val order = effect as? Effect.Prepare ?: return
        hooks.playerNeeded()
        noPlayer?.cancel()
        noPlayer = scope.launch {
            delay(NO_PLAYER_MS)
            waiting.clear()
            // Android refuses the service: paused at the right place, never a spinner without end.
            send(Event.PlayerLost(order.playId, order.epoch))
        }
    }

    private fun prepare(player: ExoPlayer, e: Effect.Prepare) {
        val media = e.media as AppMedia
        val item = item(e.playId, e.videoId)
        val new = source(media, item, e.audioLang) // first: if it throws, what plays is not touched
        forget()
        held = Held(e.playId, e.epoch, e.videoId, media)
        applyLimits()
        player.setMediaSource(new, e.startAtMs)
        player.playWhenReady = e.play
        player.prepare()
    }

    private fun play(player: ExoPlayer) {
        if (waitsForFocus) { waitsForFocus = false; player.pause() } // asks for the sound again
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
        if (player.playbackState == Player.STATE_READY) tellReady(player)
    }

    private fun empty(player: ExoPlayer) {
        forget()
        player.stop()
        player.clearMediaItems()
    }

    private fun append(player: ExoPlayer, e: Effect.Append) {
        val media = e.media as AppMedia
        appended?.let { if (player.mediaItemCount > 1) player.removeMediaItem(player.mediaItemCount - 1) }
        player.addMediaSource(source(media, item(e.playId, e.videoId), null))
        appended = Held(e.playId, 1, e.videoId, media, e.startAtMs)
    }

    private fun removeAppended(player: ExoPlayer, id: PlayId) {
        if (appended?.playId == id) {
            appended = null
            if (player.mediaItemCount > 1) player.removeMediaItem(player.mediaItemCount - 1)
        } else if (held?.playId == id) {
            // Media3 moved to it a moment before the machine took it back: for the machine, the old lesson has just ended.
            val old = before
            empty(player)
            old?.let { send(Event.PlayerEnded(it.playId, it.epoch)) }
        }
    }

    private fun item(id: PlayId, videoId: String) =
        MediaItem.Builder().setMediaId("$id:$videoId").setMediaMetadata(describe(videoId)).build()

    /** A title is known better (translation, other language): the notification and the lock screen follow, the lesson plays on. */
    fun renamed() {
        val player = exo ?: return
        for (i in 0 until player.mediaItemCount) {
            val old = player.getMediaItemAt(i)
            val new = describe(old.mediaId.substringAfter(':'))
            // Same address: Media3 changes the words of the source it already plays.
            if (new.title != null && new.title != old.mediaMetadata.title) player.replaceMediaItem(i, old.buildUpon().setMediaMetadata(new).build())
        }
    }

    /** Picture or not, and up to which quality. Exact sizes when they are known, so that an upright video is not cut down. */
    private fun applyLimits() {
        val player = exo ?: return
        val quality = maxQuality ?: NewPipeEngine.USUAL_QUALITY
        val sizes = held?.media?.sizes.orEmpty().filter { it.quality > 0 }
        val allowed = sizes.filter { it.quality <= quality }.ifEmpty { listOfNotNull(sizes.minByOrNull { it.quality }) }
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoWanted || soundOnly)
            // Subtitles are drawn by Captions (over the video), never by the engine.
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .setMaxVideoSize(allowed.maxOfOrNull { it.width } ?: Int.MAX_VALUE, allowed.maxOfOrNull { it.height } ?: quality)
            .build()
    }

    // ---- News -------------------------------------------------------------------------------------------------------

    private fun tellReady(player: ExoPlayer) {
        val h = held ?: return
        send(Event.PlayerReady(h.playId, h.epoch, player.duration.takeIf { it != C.TIME_UNSET && !player.isCurrentMediaItemLive } ?: 0))
    }

    private fun tellPosition() {
        val player = exo ?: return
        val h = held ?: return
        if (player.playbackState != Player.STATE_READY && player.playbackState != Player.STATE_BUFFERING) return
        send(Event.PositionTick(h.playId, h.epoch, player.currentPosition.coerceAtLeast(0), player.bufferedPosition.coerceAtLeast(0), bytes()))
    }

    private fun tick(n: Int) {
        val player = exo ?: return
        val h = held ?: return
        if (n % 2 == 0 && player.playWhenReady) tellPosition()
        if (!player.isPlaying) return
        hooks.heard()
        hooks.skipTo(h.videoId, player.currentPosition)?.let { send(Event.SeekTo(it, h.playId)) }
    }

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = exo ?: return
            val h = held ?: return
            when (playbackState) {
                Player.STATE_BUFFERING -> send(Event.PlayerBuffering(h.playId, h.epoch))
                Player.STATE_READY -> tellReady(player)
                Player.STATE_ENDED -> send(Event.PlayerEnded(h.playId, h.epoch))
                Player.STATE_IDLE -> Unit
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val h = held ?: return
            tellPosition()
            send(Event.PlayerError(h.playId, h.epoch, classified(error, h.media is LocalFile)))
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val next = appended ?: return
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || mediaItem?.mediaId != "${next.playId}:${next.videoId}") return
            val player = exo ?: return
            before = held
            held = next
            appended = null
            if (next.startAtMs > 0) player.seekTo(next.startAtMs)
            send(Event.Transitioned(next.playId))
            applyLimits()
            if (player.currentMediaItemIndex > 0) player.removeMediaItems(0, player.currentMediaItemIndex)
            if (player.playbackState == Player.STATE_READY) tellReady(player)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (playWhenReady) return
            when (reason) {
                Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS, Player.PLAY_WHEN_READY_CHANGE_REASON_SUPPRESSED_TOO_LONG -> {
                    waitsForFocus = false
                    tellPosition(); send(Event.FocusChanged(false))
                }
                Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> {
                    waitsForFocus = false
                    tellPosition(); send(Event.Noisy)
                }
            }
        }

        override fun onPlaybackSuppressionReasonChanged(reason: Int) {
            val player = exo ?: return
            if (reason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                waitsForFocus = true
                tellPosition(); send(Event.FocusChanged(false))
            } else if (reason == Player.PLAYBACK_SUPPRESSION_REASON_NONE && waitsForFocus) {
                waitsForFocus = false
                // The machine decides: the person may have paused during the call.
                if (player.playWhenReady) player.pause()
                send(Event.FocusChanged(true))
            }
        }
    }

    companion object {
        private const val HALF_SECOND = 500L
        private const val NO_PLAYER_MS = 10_000L

        fun classified(error: PlaybackException, fromFile: Boolean): Classified {
            val refused = generateSequence<Throwable>(error) { it.cause }.take(8)
                .filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()
            return classify(ErrorSignal(error, error.message.orEmpty(), refused?.responseCode, refused?.dataSpec?.uri?.host, error.errorCode, fromFile))
        }
    }
}
