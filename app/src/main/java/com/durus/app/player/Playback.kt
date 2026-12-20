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
import com.durus.app.data.QueueContext
import com.durus.app.data.Store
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
 * remembers the exact second in every video and in every list, and plays in the background.
 */
object Playback {
    data class UiState(
        val context: QueueContext? = null,
        val isPlaying: Boolean = false,
        val loading: Boolean = false,
        val error: String? = null,
        val audioOnly: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    var player: ExoPlayer? = null
        private set
    /** The player given to the notification and the on-screen controls (next/previous follow our list). */
    var sessionPlayer: Player? = null
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pending: (() -> Unit)? = null
    private var loadJob: Job? = null
    private var saveJob: Job? = null
    private var retried = false
    private var foreground = true

    /** Called whenever the lists change on screen, e.g. to refresh "Continue watching". */
    var onContextSaved: (() -> Unit)? = null

    fun attach(exo: ExoPlayer): Player {
        player = exo
        // Remember the user's choice between sessions (he mostly listens).
        _state.update { it.copy(audioOnly = Store.getString("audio_only") == "1") }
        exo.addListener(listener)
        val fwd = object : ForwardingPlayer(exo) {
            private val extra = listOf(
                Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            )

            override fun getAvailableCommands(): Player.Commands =
                super.getAvailableCommands().buildUpon().addAll(*extra.toIntArray()).build()

            override fun isCommandAvailable(command: Int): Boolean =
                command in extra || super.isCommandAvailable(command)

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
        sessionPlayer = fwd
        startSaving()
        pending?.let { pending = null; it() }
        return fwd
    }

    fun detach() {
        save()
        player?.removeListener(listener)
        player = null
        sessionPlayer = null
        saveJob?.cancel()
        loadJob?.cancel()
        _state.update { it.copy(isPlaying = false, loading = false) }
    }

    /** Start (or resume) a list at [index]. [startMs] null = resume where you stopped. */
    fun play(ctx: QueueContext, index: Int = ctx.index, startMs: Long? = null) {
        if (player == null) {
            pending = { play(ctx, index, startMs) }
            return
        }
        save()
        val safeIndex = index.coerceIn(0, (ctx.items.size - 1).coerceAtLeast(0))
        val fresh = ctx.copy(index = safeIndex, finished = false, updatedAt = System.currentTimeMillis())
        _state.update { it.copy(context = fresh, error = null) }
        loadCurrent(startMs, isRetry = false)
    }

    fun next() {
        val ctx = _state.value.context ?: return
        if (ctx.index >= ctx.items.lastIndex) return
        save()
        _state.update { it.copy(context = ctx.copy(index = ctx.index + 1, positionMs = 0)) }
        loadCurrent(0, isRetry = false)
    }

    fun previous() {
        val p = player ?: return
        val ctx = _state.value.context ?: return
        if (p.currentPosition > 5_000 || ctx.index == 0) {
            p.seekTo(0)
            return
        }
        save()
        _state.update { it.copy(context = ctx.copy(index = ctx.index - 1, positionMs = 0)) }
        loadCurrent(null, isRetry = false)
    }

    fun jumpTo(index: Int) {
        val ctx = _state.value.context ?: return
        if (index !in ctx.items.indices) return
        save()
        _state.update { it.copy(context = ctx.copy(index = index, positionMs = 0)) }
        loadCurrent(null, isRetry = false)
    }

    fun togglePlay() {
        val p = player ?: return
        if (p.isPlaying) p.pause() else {
            if (p.playbackState == Player.STATE_IDLE) loadCurrent(_state.value.context?.positionMs, false)
            else p.play()
        }
    }

    /** Instant switch: the image track is simply turned off (no reload, no data used for video). */
    fun setAudioOnly(on: Boolean) {
        if (_state.value.audioOnly == on) return
        _state.update { it.copy(audioOnly = on) }
        applyVideoPolicy()
        scope.launch(Dispatchers.IO) { Store.putString("audio_only", if (on) "1" else "0") }
    }

    /** When the app is in the background, stop downloading the image: sound only, less data. */
    fun setForeground(isForeground: Boolean) {
        foreground = isForeground
        applyVideoPolicy()
        if (!isForeground) save()
    }

    private fun applyVideoPolicy() {
        val p = player ?: return
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !foreground || _state.value.audioOnly)
            .build()
    }

    private fun loadCurrent(startMs: Long?, isRetry: Boolean) {
        val p = player ?: return
        val ctx = _state.value.context ?: return
        val item = ctx.current ?: return
        if (!isRetry) retried = false
        loadJob?.cancel()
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
                    Store.progress(item.videoId)?.let { (pos, dur) ->
                        if (dur > 0 && pos < dur * 0.95) pos else 0L
                    } ?: 0L
                }
                val resolved = withContext(Dispatchers.IO) {
                    StreamResolver.resolve(item.videoId, false, mediaItem)
                }
                p.setMediaSource(resolved.source, start)
                p.prepare()
                applyVideoPolicy()
                p.playWhenReady = true
                _state.update { it.copy(loading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) save()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) onEnded()
        }

        override fun onPlayerError(error: PlaybackException) {
            // Stream links expire after a few hours: fetch fresh ones once, from the same second.
            if (!retried) {
                retried = true
                loadCurrent(currentPositionFor(_state.value.context), isRetry = true)
            } else {
                _state.update { it.copy(loading = false, error = error.errorCodeName) }
            }
        }
    }

    private fun onEnded() {
        val ctx = _state.value.context ?: return
        val item = ctx.current ?: return
        val dur = player?.duration?.takeIf { it > 0 } ?: (item.durationSec * 1000)
        if (ctx.index < ctx.items.lastIndex) {
            persist(item.videoId, dur, dur, null)
            next()
        } else {
            val done = ctx.copy(finished = true, positionMs = dur, durationMs = dur,
                updatedAt = System.currentTimeMillis())
            _state.update { it.copy(context = done) }
            persist(item.videoId, dur, dur, done)
        }
    }

    /** Position of the current item, only if the player really holds that item. */
    private fun currentPositionFor(ctx: QueueContext?): Long? {
        val p = player ?: return null
        val item = ctx?.current ?: return null
        return if (p.currentMediaItem?.mediaId == item.videoId) p.currentPosition else ctx.positionMs
    }

    fun save() {
        val p = player ?: return
        val ctx = _state.value.context ?: return
        val item = ctx.current ?: return
        if (p.currentMediaItem?.mediaId != item.videoId) return
        val pos = p.currentPosition
        val dur = p.duration.takeIf { it > 0 } ?: (item.durationSec * 1000)
        val updated = ctx.copy(positionMs = pos, durationMs = dur, updatedAt = System.currentTimeMillis())
        _state.update { it.copy(context = updated) }
        persist(item.videoId, pos, dur, updated)
    }

    private fun persist(videoId: String, pos: Long, dur: Long, ctx: QueueContext?) {
        scope.launch(Dispatchers.IO) {
            Store.saveProgress(videoId, pos, dur)
            ctx?.let { Store.saveContext(it) }
            withContext(Dispatchers.Main) { onContextSaved?.invoke() }
        }
    }

    private fun startSaving() {
        saveJob?.cancel()
        saveJob = scope.launch {
            while (isActive) {
                delay(5_000)
                if (player?.isPlaying == true) save()
            }
        }
    }
}
