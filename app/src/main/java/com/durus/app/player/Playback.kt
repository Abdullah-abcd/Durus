@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.durus.app.core.AppGraph
import com.durus.app.data.model.QueueContext
import com.durus.app.player.engine.FallbackEngine
import com.durus.app.player.engine.NewPipeEngine
import com.durus.app.player.engine.StreamEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The play queue. Keeps you inside the list you started from (playlist, channel, single video),
 * remembers the exact second in every video and every list, skips marked segments,
 * and plays in the background.
 */
object Playback {
    data class UiState(
        /** What the user opened (shown in the player screen). */
        val context: QueueContext? = null,
        /** What is really loaded in the player. Differs from [context] while a new video loads or fails. */
        val playing: QueueContext? = null,
        val isPlaying: Boolean = false,
        val loading: Boolean = false,
        val error: String? = null,
        /** The current video reached its end (clips show a replay button). */
        val ended: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    var player: ExoPlayer? = null
        private set
    /** Given to the notification and on-screen controls: next/previous follow our list. */
    var sessionPlayer: Player? = null
        private set

    /** Video fills the screen, sideways. */
    val fullscreen = kotlinx.coroutines.flow.MutableStateFlow(false)
    fun setFullscreen(context: android.content.Context, on: Boolean) {
        fullscreen.value = on
        (context as? android.app.Activity)?.requestedOrientation =
            if (on) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            // Leaving full screen puts the phone upright, even if it was turned sideways.
            else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    /** Chosen speed (the 2× of a long press is temporary and not stored here). */
    val speed = kotlinx.coroutines.flow.MutableStateFlow(1f)
    fun setSpeed(value: Float) {
        speed.value = value
        player?.setPlaybackSpeed(value)
    }

    private val engine: StreamEngine = FallbackEngine(listOf(NewPipeEngine()))
    private val skipper by lazy { SegmentSkipper(AppGraph.sponsorBlock) }
    private val library get() = AppGraph.library
    private val settings get() = AppGraph.settings

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pending: (() -> Unit)? = null
    private var loadJob: Job? = null
    private var tickJob: Job? = null
    /** 0 = normal, 1 = without subtitles, 2 = safe mode. Goes up after each failure of the same video. */
    private var attempt = 0

    private var foreground = true

    fun attach(exo: ExoPlayer): Player {
        player = exo
        exo.addListener(listener)
        val fwd = QueueForwardingPlayer(exo)
        sessionPlayer = fwd
        startTicker()
        pending?.let { pending = null; it() }
        return fwd
    }

    fun detach() {
        save()
        player?.removeListener(listener)
        player = null
        sessionPlayer = null
        tickJob?.cancel()
        loadJob?.cancel()
        _state.update { it.copy(isPlaying = false, loading = false) }
    }

    // ---------------------------------------------------------------- queue control

    /** Start (or resume) a list at [index]. [startMs] null = resume where you stopped. */
    fun play(ctx: QueueContext, index: Int = ctx.index, startMs: Long? = null) {
        if (player == null) {
            pending = { play(ctx, index, startMs) }
            return
        }
        save()
        val safeIndex = index.coerceIn(0, (ctx.items.size - 1).coerceAtLeast(0))
        _state.update {
            it.copy(context = ctx.copy(index = safeIndex, finished = false, updatedAt = now()), error = null)
        }
        loadCurrent(startMs, isRetry = false)
    }

    fun next() = moveTo { ctx -> if (ctx.index < ctx.items.lastIndex) ctx.index + 1 else null }

    fun previous() {
        val p = player ?: return
        val ctx = _state.value.context ?: return
        if (p.currentPosition > 5_000 || ctx.index == 0) p.seekTo(0)
        else moveTo { it.index - 1 }
    }

    fun jumpTo(index: Int) = moveTo { ctx -> index.takeIf { it in ctx.items.indices } }

    private fun moveTo(target: (QueueContext) -> Int?) {
        val ctx = _state.value.context ?: return
        val index = target(ctx) ?: return
        save()
        _state.update { it.copy(context = ctx.copy(index = index, positionMs = 0)) }
        loadCurrent(null, isRetry = false)
    }

    fun togglePlay() {
        val p = player ?: return
        when {
            p.isPlaying -> p.pause()
            p.playbackState == Player.STATE_IDLE -> loadCurrent(_state.value.context?.positionMs, false)
            else -> p.play()
        }
    }

    /** Instant switch: the image track is simply turned off (no reload, no data used for video). */
    fun setAudioOnly(on: Boolean) {
        settings.setAudioOnly(on)
        applyVideoPolicy()
    }

    class SubtitleTrack(
        val label: String,
        val language: String?,
        val selected: Boolean,
        internal val group: androidx.media3.common.TrackGroup,
    )

    /** Subtitle tracks of the current video, for the CC menu. */
    fun subtitleTracks(): List<SubtitleTrack> {
        val p = player ?: return emptyList()
        return p.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }.map { g ->
            val f = g.getTrackFormat(0)
            SubtitleTrack(f.label ?: f.language ?: "?", f.language, g.isSelected, g.mediaTrackGroup)
        }
    }

    /** Picks a subtitle language (remembered for the next videos). */
    fun selectSubtitle(track: SubtitleTrack) {
        val p = player ?: return
        track.language?.let { settings.setSubtitleLanguage(it) } ?: settings.setSubtitles(true)
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(androidx.media3.common.TrackSelectionOverride(track.group, 0))
            .build()
    }

    fun setSubtitles(on: Boolean) {
        settings.setSubtitles(on)
        applyVideoPolicy()
    }

    /** When the app is in the background, stop downloading the image: sound only, less data. */
    fun setForeground(isForeground: Boolean) {
        foreground = isForeground
        applyVideoPolicy()
        if (!isForeground) save()
    }

    private fun applyVideoPolicy() {
        val p = player ?: return
        val phone = java.util.Locale.getDefault().language
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !foreground || settings.current.audioOnly)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !settings.current.subtitles)
            .setPreferredTextLanguages(*listOfNotNull(settings.current.subtitleLanguage, phone, "en", "ar").toTypedArray())
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
    }

    // ---------------------------------------------------------------- loading

    private fun loadCurrent(startMs: Long?, isRetry: Boolean) {
        val p = player ?: return
        val ctx = _state.value.context ?: return
        val item = ctx.current ?: return
        if (!isRetry) attempt = 0
        loadJob?.cancel()
        save()
        // The previous video keeps playing (mini player) until the new one is ready:
        // the video starts as fast as possible and a failure never cuts what you were listening to.
        _state.update { it.copy(loading = true, error = null) }
        val mediaItem = MediaItem.Builder()
            .setMediaId(item.videoId)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.channelName)
                    .setAlbumTitle(ctx.title)
                    .setArtworkUri(Uri.parse(item.thumbnail))
                    .build()
            )
            .build()
        loadJob = scope.launch {
            try {
                val start = startMs ?: withContext(Dispatchers.IO) {
                    library.progressOf(item.videoId)?.let { (pos, dur) ->
                        if (dur > 0 && pos < dur * 0.95) pos else 0L
                    } ?: 0L
                }
                val tryNumber = attempt
                val local = withContext(Dispatchers.IO) { AppGraph.downloads.local(item.videoId) }
                val resolved = if (local != null) localSource(local, mediaItem)
                    else withContext(Dispatchers.IO) { engine.resolve(item.videoId, mediaItem, tryNumber) }
                p.setMediaSource(resolved.source, start)
                p.prepare()
                applyVideoPolicy()
                p.playWhenReady = true
                _state.update { it.copy(loading = false, playing = it.context) }
                ctx.items.getOrNull(ctx.index + 1)?.let { next -> launch(Dispatchers.IO) { engine.prefetch(next.videoId) } }
                launch(Dispatchers.IO) { skipper.load(item.videoId, settings.current.sponsorBlock) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (attempt < 2) {
                    attempt++
                    loadCurrent(startMs, isRetry = true)
                } else {
                    _state.update { it.copy(loading = false, error = e.javaClass.simpleName + ": " + e.message?.take(80)) }
                }
            }
        }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) save()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update { it.copy(ended = playbackState == Player.STATE_ENDED) }
            if (playbackState == Player.STATE_ENDED) onEnded()
        }

        override fun onPlayerError(error: PlaybackException) {
            // Stream links expire after a few hours: fetch fresh ones once, from the same second.
            // Links expire, some formats fail: try again automatically (without subtitles, then safe mode).
            if (attempt < 2) {
                attempt++
                loadCurrent(currentPosition(), isRetry = true)
            } else {
                _state.update { it.copy(loading = false, error = error.errorCodeName) }
            }
        }
    }

    private fun onEnded() {
        val ctx = _state.value.playing ?: return
        if (ctx.key == com.durus.app.data.repo.LibraryRepository.SHORTS) {
            when (settings.current.clipEnd) {
                com.durus.app.data.repo.SettingsRepository.ClipEnd.STOP -> return // replay button on screen
                com.durus.app.data.repo.SettingsRepository.ClipEnd.REPEAT -> { player?.seekTo(0); player?.play(); return }
                com.durus.app.data.repo.SettingsRepository.ClipEnd.NEXT -> Unit
            }
        }
        val item = ctx.current ?: return
        val dur = player?.duration?.takeIf { it > 0 } ?: (item.durationSec * 1000)
        if (ctx.index < ctx.items.lastIndex) {
            library.save(item.videoId, dur, dur, null)
            next()
        } else {
            val done = ctx.copy(finished = true, positionMs = dur, durationMs = dur, updatedAt = now())
            _state.update { it.copy(playing = done, context = if (it.context?.key == done.key) done else it.context) }
            library.save(item.videoId, dur, dur, done)
        }
    }

    // ---------------------------------------------------------------- saving & ticking

    /** Position of the current item, only if the player really holds that item. */
    private fun currentPosition(): Long? {
        val p = player ?: return null
        val ctx = _state.value.context ?: return null
        val item = ctx.current ?: return null
        return if (p.currentMediaItem?.mediaId == item.videoId) p.currentPosition else ctx.positionMs
    }

    fun save() {
        val p = player ?: return
        val ctx = _state.value.playing ?: return
        val item = ctx.current ?: return
        if (p.currentMediaItem?.mediaId != item.videoId) return
        val pos = p.currentPosition
        val dur = p.duration.takeIf { it > 0 } ?: (item.durationSec * 1000)
        val updated = ctx.copy(positionMs = pos, durationMs = dur, updatedAt = now())
        _state.update {
            val same = it.context?.key == updated.key && it.context.index == updated.index
            it.copy(playing = updated, context = if (same) updated else it.context)
        }
        library.save(item.videoId, pos, dur, updated)
    }

    /** Twice a second: skip marked segments. Every 5 s: save the position. */
    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            var ticks = 0
            while (isActive) {
                delay(500)
                val p = player ?: continue
                if (!p.isPlaying) continue
                val id = p.currentMediaItem?.mediaId
                if (id != null) skipper.skipTarget(id, p.currentPosition)?.let { p.seekTo(it) }
                if (++ticks % 10 == 0) save()
            }
        }
    }

    private fun now() = System.currentTimeMillis()

    /** A downloaded lesson: its saved sound file (+ saved subtitles). */
    private fun localSource(d: com.durus.app.data.model.Download, mediaItem: MediaItem): StreamEngine.Resolved {
        val factory = androidx.media3.datasource.DefaultDataSource.Factory(AppGraph.app)
        val item = mediaItem.buildUpon().setUri(d.audioUri).build()
        val audio = androidx.media3.exoplayer.source.ProgressiveMediaSource.Factory(factory).createMediaSource(item)
        val subs = d.subsUri?.let { uri ->
            androidx.media3.exoplayer.source.SingleSampleMediaSource.Factory(factory).setTreatLoadErrorsAsEndOfStream(true)
                .createMediaSource(
                    MediaItem.SubtitleConfiguration.Builder(Uri.parse(uri)).setMimeType(androidx.media3.common.MimeTypes.TEXT_VTT)
                        .setLabel("original").build(), C.TIME_UNSET
                )
        }
        val source = if (subs == null) audio else androidx.media3.exoplayer.source.MergingMediaSource(true, true, audio, subs)
        return StreamEngine.Resolved(source, d.durationSec)
    }

    /** True when the player really holds the video shown in the player screen. */
    fun UiState.showsRequested(): Boolean =
        playing != null && playing.key == context?.key && playing.index == context.index

    /** Notification / lock screen "next" and "previous" follow our list. */
    private class QueueForwardingPlayer(exo: ExoPlayer) : ForwardingPlayer(exo) {
        private val extra = intArrayOf(
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
        )

        override fun getAvailableCommands(): Player.Commands =
            super.getAvailableCommands().buildUpon().addAll(*extra).build()

        override fun isCommandAvailable(command: Int): Boolean = command in extra || super.isCommandAvailable(command)

        override fun hasNextMediaItem(): Boolean {
            val ctx = _state.value.context ?: return false
            return ctx.index < ctx.items.lastIndex
        }

        override fun hasPreviousMediaItem(): Boolean = true
        override fun seekToNext() = next()
        override fun seekToNextMediaItem() = next()
        override fun seekToPrevious() = previous()
        override fun seekToPreviousMediaItem() = previous()
    }
}
