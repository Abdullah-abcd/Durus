@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player

import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.durus.app.core.AppGraph
import com.durus.app.core.BackgroundErrors
import com.durus.app.core.NetworkState
import com.durus.app.core.Telemetry
import com.durus.app.data.model.QueueContext
import com.durus.app.player.core.Failure
import com.durus.app.player.core.Failures
import com.durus.app.player.core.PlaybackIds
import com.durus.app.player.core.PositionGuard
import com.durus.app.player.core.Recovery
import com.durus.app.player.core.ResumePoint
import com.durus.app.player.core.StallWatch
import com.durus.app.player.engine.FallbackEngine
import com.durus.app.player.engine.NewPipeEngine
import com.durus.app.player.engine.ReceivedBytes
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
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
        /** Waiting for data after a seek or a resume: a spinner is shown, never a frozen picture. */
        val buffering: Boolean = false,
        /** Looking for the next episode of the series after the end. */
        val findingNext: Boolean = false,
        /** What plays next, with a few seconds to cancel or start it now (autoplay). */
        val upNext: UpNext? = null,
        /** At the end, without autoplay or after "cancel": what comes next, and the best recommendation. */
        val endChoices: List<UpNext>? = null,
        /** A failed video will be tried again by itself in a moment. */
        val repairing: Boolean = false,
        /** Stopped by a cut: goes on by itself when the network is back. */
        val waitingNetwork: Boolean = false,
    ) {
        /** Between two videos, or repairing: no sound for a moment, but the work goes on. */
        val busy: Boolean get() = loading || repairing || findingNext || upNext != null
    }

    enum class UpNextKind { SERIES, RECOMMENDED, WATCH_LATER }
    data class UpNext(
        val ctx: QueueContext, val kind: UpNextKind, val secondsLeft: Int, val finished: com.durus.app.data.model.QueueItem?,
        /** The best recommendation outside this list, offered next to it when the countdown is cancelled. */
        val alt: com.durus.app.data.model.QueueItem? = null,
    )

    /** Set by the player page: the recommended lessons, best first. */
    @Volatile var recommendedList: List<com.durus.app.data.model.QueueItem> = emptyList()

    private fun bestRecommendation(except: Collection<String>) = recommendedList.firstOrNull { it.videoId !in except }

    private fun choicesFor(next: UpNext?, finished: com.durus.app.data.model.QueueItem): List<UpNext> {
        val except = (next?.ctx?.items?.map { it.videoId }.orEmpty()) + finished.videoId
        val rec = next?.alt ?: bestRecommendation(except)
        return listOfNotNull(next?.copy(secondsLeft = 0),
            rec?.let { UpNext(QueueContext("v:${it.videoId}", it.title, listOf(it)), UpNextKind.RECOMMENDED, 0, finished) })
    }

    fun chooseEnd(choice: UpNext) = play(choice.ctx, choice.ctx.index, null)
    private var upNextJob: kotlinx.coroutines.Job? = null

    /** Counts down, then plays [ctx]; meanwhile its stream is prepared so it starts at once. */
    private fun startUpNext(ctx: QueueContext, kind: UpNextKind, seconds: Int, finished: com.durus.app.data.model.QueueItem?) {
        upNextJob?.cancel()
        val alt = bestRecommendation(ctx.items.map { it.videoId } + listOfNotNull(finished?.videoId))
        ctx.current?.let { item -> scope.launch(Dispatchers.IO) { runCatching { engine.prefetch(item.videoId) } } }
        upNextJob = scope.launch {
            for (s in seconds downTo 1) {
                _state.update { it.copy(upNext = UpNext(ctx, kind, s, finished, alt)) }
                kotlinx.coroutines.delay(1_000)
            }
            playUpNextNow()
        }
    }

    fun playUpNextNow() {
        val next = _state.value.upNext ?: return
        upNextJob?.cancel()
        _state.update { it.copy(upNext = null) }
        play(next.ctx, next.ctx.index, null)
    }

    fun cancelUpNext() {
        upNextJob?.cancel()
        val next = _state.value.upNext
        _state.update { it.copy(upNext = null, endChoices = next?.finished?.let { f -> choicesFor(next, f) }) }
    }

    /**
     * Play, and repair if needed: a player that lost its stream (black picture, play does nothing) is
     * reloaded at the same second — the user only pressed play.
     */
    fun playOrRecover() {
        val p = player
        if (p == null || p.playerError != null || p.playbackState == Player.STATE_IDLE) reload()
        // Slow is not broken: if no data comes, the watch in the ticker loads it again by itself.
        else p.play()
    }

    private val ids = PlaybackIds()
    private val recovery = Recovery()
    private val stall = StallWatch()
    private val guard = PositionGuard()
    /** The start asked for by the user for the video being loaded (null = where he stopped). */
    private var askedStart: Long? = null
    private var freshLinks = false
    /** The video in the player comes from a file saved on the phone. */
    private var playingFile = false
    private var retryJob: Job? = null
    private var networkJob: Job? = null

    /** Stopped until the network is back ([other]: until the phone is on another network). */
    private class Waiting(val id: Long, val other: Boolean, val changesSeen: Int, val at: Long)
    private var waiting: Waiting? = null
    /** Since when there has been no sound because of failures (0 = all is well). */
    private var troubleSince = 0L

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
    val speed = kotlinx.coroutines.flow.MutableStateFlow(
        runCatching { AppGraph.kv.get("speed")?.toFloatOrNull() }.getOrNull() ?: 1f
    )
    fun setSpeed(value: Float) {
        speed.value = value
        if (_state.value.playing?.key != com.durus.app.data.repo.LibraryRepository.SHORTS) player?.setPlaybackSpeed(value)
        AppGraph.io.launch { AppGraph.kv.put("speed", value.toString()) } // remembered after closing the app
    }

    private val newPipeEngine = NewPipeEngine()
    private val engine: StreamEngine = FallbackEngine(listOf(newPipeEngine))
    private val skipper by lazy { SegmentSkipper(AppGraph.sponsorBlock) }
    private val library get() = AppGraph.library
    private val settings get() = AppGraph.settings

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + BackgroundErrors.handler)
    private var pending: (() -> Unit)? = null
    private var loadJob: Job? = null
    private var tickJob: Job? = null
    private var foreground = true

    fun attach(exo: ExoPlayer): Player {
        player = exo
        exo.setPlaybackSpeed(speed.value) // the speed chosen last time
        exo.addListener(listener)
        val fwd = QueueForwardingPlayer(exo)
        sessionPlayer = fwd
        ids.playerEmptied()
        startTicker()
        watchNetwork()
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
        retryJob?.cancel()
        networkJob?.cancel()
        upNextJob?.cancel()
        waiting = null
        ids.playerEmptied()
        _state.update { it.copy(isPlaying = false, loading = false, buffering = false, upNext = null,
            findingNext = false, repairing = false, waitingNetwork = false) }
    }

    // ---------------------------------------------------------------- queue control

    /** Start (or resume) a list at [index]. [startMs] null = resume where you stopped. */
    fun play(ctx: QueueContext, index: Int = ctx.index, startMs: Long? = null) {
        if (_state.value.upNext != null || _state.value.endChoices != null) {
            upNextJob?.cancel(); _state.update { it.copy(upNext = null, endChoices = null) }
        }
        if (player == null) {
            pending = { play(ctx, index, startMs) }
            return
        }
        save()
        val safeIndex = index.coerceIn(0, (ctx.items.size - 1).coerceAtLeast(0))
        _state.update {
            it.copy(context = ctx.copy(index = safeIndex, finished = false, updatedAt = now()), error = null)
        }
        loadCurrent(startMs, recovering = false)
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
        loadCurrent(null, recovering = false)
    }

    fun togglePlay() {
        if (player?.isPlaying == true) player?.pause() else playOrRecover()
    }

    /** Instant switch: the image track is simply turned off (no reload, no data used for video). */
    fun setAudioOnly(on: Boolean) {
        settings.setAudioOnly(on)
        applyVideoPolicy()
    }

    // ------------------------------------------------ gear menu: quality, audio language

    /** Audio language picked for this session (null = the original language of the lesson). */
    var audioLanguage: String? = null
        private set

    fun audioChoices(): List<NewPipeEngine.AudioChoice> =
        _state.value.playing?.current?.videoId?.let { newPipeEngine.audioChoices(it) }.orEmpty()

    fun qualityChoices(): List<Int> =
        _state.value.playing?.current?.videoId?.let { newPipeEngine.heights(it) }.orEmpty()

    fun setAudioLanguage(lang: String?) {
        audioLanguage = lang
        newPipeEngine.audioLanguage = lang
        reload(newLinks = false)
    }

    fun setQuality(height: Int) {
        settings.setMaxQuality(height)
        reload(newLinks = false)
    }

    /**
     * Loads the same video again at the same moment (after changing quality or audio, or when it lost its
     * stream). The only way to "start again where we were": the place comes from the player if it really
     * holds this video, else from what was saved — never from an empty player, which says 0.
     * [newLinks]: ask YouTube again, the present links may be the problem.
     */
    fun reload(newLinks: Boolean = true) {
        // A new video on its way (or that failed) is the one to load, not the previous one still heard.
        val s = _state.value
        val ctx = (if (s.showsRequested()) s.playing else s.context) ?: return
        freshLinks = newLinks
        play(ctx, ctx.index, ResumePoint.of(positionInPlayer(ctx), if (ctx.finished) 0 else ctx.positionMs))
    }

    /** Null unless the player really holds the current video of this list. */
    private fun positionInPlayer(ctx: QueueContext): Long? {
        val p = player ?: return null
        val id = ctx.current?.videoId ?: return null
        return if (ids.held != 0L && p.currentMediaItem?.mediaId == id && p.playbackState != Player.STATE_ENDED) p.currentPosition else null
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
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !foreground || settings.current.audioOnly)
            // Subtitles are drawn by Captions (over the video), never by the engine.
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
    }

    /** [UiState.error] when YouTube asks "are you a bot?" on this network. */
    const val NETWORK_REFUSED = "network refused"

    // ---------------------------------------------------------------- loading

    /** [recovering]: the app itself tries the same video again; else the user asked for it. */
    private fun loadCurrent(startMs: Long?, recovering: Boolean) {
        val p = player ?: return
        val ctx = _state.value.context ?: return
        val item = ctx.current ?: return
        // The chosen speed is for lessons; clips always play at normal speed (hold = 2×).
        p.setPlaybackSpeed(if (ctx.key == com.durus.app.data.repo.LibraryRepository.SHORTS) 1f else speed.value)
        save()
        loadJob?.cancel()
        retryJob?.cancel()
        waiting = null
        stall.restart()
        // Repairing the video on screen never starts it if the user paused it meanwhile.
        val keepPaused = recovering && ids.held != 0L && p.currentMediaItem?.mediaId == item.videoId && !p.playWhenReady
        if (!recovering) {
            recovery.reset()
            troubleSince = 0
            askedStart = startMs
            if (freshLinks) recovery.wantFreshLinks()
            freshLinks = false
        }
        val id = ids.request()
        // The previous video keeps playing (mini player) until the new one is ready:
        // the video starts as fast as possible and a failure never cuts what you were listening to.
        _state.update { it.copy(loading = true, error = null, repairing = false, waitingNetwork = false) }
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
                val start = startMs ?: library.savedProgress(item.videoId)
                    ?.let { (pos, dur) -> ResumePoint.fromSaved(pos, dur) } ?: 0L
                val tryNumber = recovery.engineAttempt
                val local = if (recovery.skipFile) null else withContext(Dispatchers.IO) { AppGraph.downloads.local(item.videoId) }
                val resolved = if (local != null) localSource(local, mediaItem)
                    else withContext(Dispatchers.IO) { engine.resolve(item.videoId, mediaItem, tryNumber) }
                if (!ids.isCurrent(id)) return@launch
                save() // the previous video, to the last second
                ids.hold(id)
                playingFile = local != null
                guard.opened(start)
                p.setMediaSource(resolved.source, start)
                p.prepare()
                applyVideoPolicy()
                p.playWhenReady = !keepPaused
                _state.update { it.copy(loading = false, playing = it.context) }
                ctx.items.getOrNull(ctx.index + 1)?.let { next -> launch(Dispatchers.IO) { engine.prefetch(next.videoId) } }
                launch(Dispatchers.IO) { skipper.load(item.videoId, settings.current.sponsorBlock) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onFailure(id, Failures.ofRequest(e), e.javaClass.simpleName + ": " + e.message?.take(80))
            }
        }
    }

    // ---------------------------------------------------------------- when it fails

    /** Playback [id] failed: try again now, later, when the network is back, or say so. */
    private fun onFailure(id: Long, failure: Failure, label: String) {
        if (!ids.isCurrent(id)) return // an older video: the user is already elsewhere
        if (troubleSince == 0L) troubleSince = SystemClock.elapsedRealtime()
        val message = if (failure == Failure.REFUSED) NETWORK_REFUSED else label
        when (val step = recovery.next(failure, NetworkState.online.value)) {
            is Recovery.Step.Retry -> {
                _state.update { it.copy(loading = step.quiet, error = message.takeIf { !step.quiet }, repairing = true) }
                retryJob = scope.launch {
                    delay(step.delayMs)
                    retryNow(id)
                }
            }
            is Recovery.Step.WaitNetwork -> {
                waiting = Waiting(id, step.other, NetworkState.changes.value, troubleSince)
                _state.update { it.copy(loading = false, error = message, waitingNetwork = true) }
            }
            Recovery.Step.GiveUp -> _state.update { it.copy(loading = false, error = message) }
        }
        if (failure != Failure.NETWORK && _state.value.error != null) {
            val video = _state.value.context?.current?.videoId
            AppGraph.io.launch { Telemetry.daily("play", "playback failed $video ($failure)\n$label") }
        }
    }

    private fun retryNow(id: Long) {
        if (!ids.isCurrent(id)) return
        val ctx = _state.value.context ?: return
        // Not in the player yet: the start the user asked for (null = saved place).
        loadCurrent(positionInPlayer(ctx) ?: askedStart ?: ctx.positionMs.takeIf { it > 0 }, recovering = true)
    }

    /**
     * The network is back (the same or another one): what stopped because of it starts again, at the
     * same second, also with the screen off or on another page.
     */
    private fun watchNetwork() {
        networkJob?.cancel()
        networkJob = scope.launch {
            NetworkState.returns.drop(1).collectLatest {
                delay(1_500) // let the network settle
                val w = waiting ?: return@collectLatest
                if (!ids.isCurrent(w.id) || SystemClock.elapsedRealtime() - w.at > MAX_WAIT_MS) return@collectLatest
                if (w.other && NetworkState.changes.value == w.changesSeen) return@collectLatest
                recovery.onNetworkBack()
                retryNow(w.id)
            }
        }
    }

    /** After that long without network, nothing starts by itself any more: the user moved on. */
    const val MAX_WAIT_MS = 30 * 60_000L

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            // A network that comes and goes all night never makes us try all night: see MAX_WAIT_MS.
            if (isPlaying && ids.playerErrorCounts) troubleSince = 0
            if (!isPlaying) save()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(ended = playbackState == Player.STATE_ENDED, buffering = playbackState == Player.STATE_BUFFERING)
            }
            if (playbackState == Player.STATE_ENDED) onEnded()
        }

        override fun onPlayerError(error: PlaybackException) {
            // The previous video failed while the new one is being prepared: not the new one's fault.
            if (!ids.playerErrorCounts) return
            // Paused: nobody is waiting. "Play" loads it again at the same second.
            if (player?.playWhenReady != true) return
            val status = generateSequence<Throwable>(error) { it.cause }.take(8)
                .filterIsInstance<androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
            onFailure(ids.held, Failures.ofPlayer(error.errorCode, status, playingFile), error.errorCodeName)
        }

        override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) {
            if (reason != Player.DISCONTINUITY_REASON_SEEK) return
            guard.moved()
            // A finished lesson counts as "being watched" again only if the user goes back into it.
            val ctx = _state.value.playing ?: return
            val dur = player?.duration ?: return
            if (ctx.finished && dur > 0 && new.positionMs < dur * 0.9)
                _state.update { it.copy(playing = it.playing?.copy(finished = false)) }
        }
    }

    private fun onEnded() {
        // The previous video ended while the one just asked for is being prepared: that one comes next.
        if (!ids.playerErrorCounts) { save(); return }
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
        if (ctx.key == WATCH_LATER && ctx.index < ctx.items.lastIndex) {
            // Watch later: 4 seconds to take the lesson just watched off the list, then the next one.
            library.save(item.videoId, dur, dur, null)
            startUpNext(ctx.copy(index = ctx.index + 1, positionMs = 0), UpNextKind.WATCH_LATER, 8, item)
        } else if (ctx.index < ctx.items.lastIndex) {
            library.save(item.videoId, dur, dur, null)
            next()
        } else {
            val done = ctx.copy(finished = true, positionMs = dur, durationMs = dur, updatedAt = now())
            _state.update { it.copy(playing = done, context = if (it.context?.key == done.key) done else it.context) }
            library.save(item.videoId, dur, dur, done)
            if (ctx.key == WATCH_LATER) finishedFromWatchLater.tryEmit(item)
            if (ctx.items.size == 1 && ctx.key != com.durus.app.data.repo.LibraryRepository.SHORTS) continueInSeries(item)
            else if (ctx.key != com.durus.app.data.repo.LibraryRepository.SHORTS) {
                // End of a playlist: the best recommendation outside it, counted down (autoplay) or offered.
                val except = ctx.items.map { it.videoId }
                val rec = bestRecommendation(except)
                if (rec != null && settings.current.autoplay)
                    startUpNext(QueueContext("v:${rec.videoId}", rec.title, listOf(rec)), UpNextKind.RECOMMENDED, 8, item)
                else _state.update { it.copy(endChoices = choicesFor(null, item).ifEmpty { null }) }
            }
        }
    }

    /**
     * A single lesson ended: if it belongs to one of its channel's playlists, step into that series and
     * play the next episode, as if the user had opened the playlist. Long series are what we want people
     * to finish; this makes the next step happen by itself.
     */
    /** The series a single video belongs to, looked up while it plays (so the next one is known early). */
    private val seriesCache = com.durus.app.core.BoundedMap<String, Pair<QueueContext?, Unit>>(100)

    private suspend fun findSeries(item: com.durus.app.data.model.QueueItem): QueueContext? {
        seriesCache[item.videoId]?.let { return it.first }
        val found = try {
            val channel = AppGraph.catalog.resolveChannel(item) ?: return null
            val ref = AppGraph.catalog.findPlaylistOf(item, channel)
            val data = ref?.let { AppGraph.newPipe.playlist(it.url) }
            val i = data?.items?.indexOfFirst { it.videoId == item.videoId } ?: -1
            if (ref == null || data == null || i < 0 || i >= data.items.lastIndex) null
            else QueueContext("pl:${ref.url}", data.name.ifEmpty { ref.name }, data.items, i + 1)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return null // could not look (network): "no series" is not remembered, we look again next time
        }
        seriesCache[item.videoId] = found to Unit
        return found
    }

    /** Called when a single video starts: finds now what will follow it. */
    fun prepareNext(item: com.durus.app.data.model.QueueItem) {
        if (seriesCache.containsKey(item.videoId)) return
        scope.launch(Dispatchers.IO) { findSeries(item); _state.update { it.copy() } ; plannedTick.value++ }
    }
    val plannedTick = MutableStateFlow(0)

    /** What plays after this video (first) and the other choice at the end (second), by video id. */
    fun planned(): Pair<String?, String?> {
        val ctx = _state.value.context ?: return null to null
        val cur = ctx.current ?: return null to null
        val inList = ctx.items.map { it.videoId } + cur.videoId
        val nextInList = if (ctx.index < ctx.items.lastIndex) ctx.items[ctx.index + 1].videoId
            else if (ctx.items.size == 1) seriesCache[cur.videoId]?.first?.current?.videoId else null
        val except = inList + listOfNotNull(nextInList) + seriesCache[cur.videoId]?.first?.items?.map { it.videoId }.orEmpty()
        val best = recommendedList.firstOrNull { it.videoId !in except }?.videoId
        return if (nextInList != null) nextInList to best
            else best to recommendedList.firstOrNull { it.videoId !in except && it.videoId != best }?.videoId
    }

    private fun continueInSeries(item: com.durus.app.data.model.QueueItem) {
        _state.update { it.copy(findingNext = true) }
        scope.launch {
          try {
            val series = withContext(Dispatchers.IO) { findSeries(item) }
            // Only if the user did not start something else meanwhile.
            if (_state.value.playing?.current?.videoId != item.videoId) return@launch
            val next = series?.let { UpNext(it, UpNextKind.SERIES, 0, item) }
                ?: bestRecommendation(listOf(item.videoId))?.let { rec ->
                    UpNext(QueueContext("v:${rec.videoId}", rec.title, listOf(rec)), UpNextKind.RECOMMENDED, 0, item)
                }
            if (next == null) return@launch
            // Autoplay: 8 seconds to choose; otherwise both choices at once.
            if (settings.current.autoplay) startUpNext(next.ctx, next.kind, 8, item)
            else _state.update { it.copy(endChoices = choicesFor(next, item)) }
          } finally {
            _state.update { it.copy(findingNext = false) }
          }
        }
    }

    /** "Watch later" played as a list: one after the other. */
    const val WATCH_LATER = "wl"
    /** A "watch later" lesson was watched to the end: the player offers to remove it from the list. */
    val finishedFromWatchLater = kotlinx.coroutines.flow.MutableSharedFlow<com.durus.app.data.model.QueueItem>(extraBufferCapacity = 1)

    /** The clips list was reordered: the player follows it, without restarting the clip on screen. */
    fun swapQueue(items: List<com.durus.app.data.model.QueueItem>) {
        fun fix(c: QueueContext?): QueueContext? {
            if (c == null || c.key != com.durus.app.data.repo.LibraryRepository.SHORTS) return c
            val i = items.indexOfFirst { it.videoId == c.current?.videoId }
            return if (i < 0) c else c.copy(items = items, index = i)
        }
        _state.update { it.copy(context = fix(it.context), playing = fix(it.playing)) }
    }

    /** The series the user just joined from the player: its list opens unfolded. */
    @Volatile var openedSeries: String? = null

    /** Step into a series without stopping the current video (it becomes episode n of the series). */
    fun enterSeries(series: QueueContext) {
        openedSeries = series.key
        val current = _state.value.playing?.current ?: return
        val i = series.items.indexOfFirst { it.videoId == current.videoId }
        if (i < 0) return
        val ctx = series.copy(index = i, positionMs = player?.currentPosition ?: 0)
        _state.update { it.copy(context = ctx, playing = ctx) }
        save()
    }

    /**
     * "Watch after this one": puts a lesson right after the current one (a small queue). Several in a
     * row keep their order.
     */
    fun playNext(item: com.durus.app.data.model.QueueItem) {
        val ctx = _state.value.context ?: return
        if (ctx.items.any { it.videoId == item.videoId }) return
        val insertAt = ctx.index + 1 + queued.count { q -> ctx.items.drop(ctx.index + 1).any { it.videoId == q } }
        val items = ctx.items.toMutableList().apply { add(insertAt.coerceAtMost(size), item) }
        queued += item.videoId
        queuedIds.value = queued.toSet()
        val updated = ctx.copy(items = items)
        _state.update { it.copy(context = updated, playing = if (it.playing?.key == ctx.key) updated else it.playing) }
    }
    private val queued = mutableListOf<String>()
    /** Lessons the user put in the queue ("watch after this one"), shown with a label in the list. */
    val queuedIds = MutableStateFlow<Set<String>>(emptySet())

    // ---------------------------------------------------------------- saving & ticking

    fun save() {
        val p = player ?: return
        val ctx = _state.value.playing ?: return
        val item = ctx.current ?: return
        if (ids.held == 0L || p.currentMediaItem?.mediaId != item.videoId) return
        val dur = p.duration.takeIf { it > 0 } ?: (item.durationSec * 1000)
        val pos = if (p.playbackState == Player.STATE_ENDED && dur > 0) dur else p.currentPosition
        if (!guard.accept(pos)) return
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
                // Should play but nothing comes any more: load it again at the same second. Not while another
                // video is on its way (its own tries are already running).
                val dry = p.playWhenReady && p.playbackState == Player.STATE_BUFFERING && ids.playerErrorCounts && !_state.value.busy
                if (stall.tick(SystemClock.elapsedRealtime(), dry, ReceivedBytes.count, NetworkState.online.value)) {
                    recovery.wantFreshLinks()
                    retryNow(ids.held)
                    continue
                }
                if (!p.isPlaying) continue
                recovery.onPlayed(500)
                val id = p.currentMediaItem?.mediaId
                if (id != null) skipper.skipTarget(id, p.currentPosition)?.let { p.seekTo(it) }
                if (++ticks % 10 == 0) {
                    save()
                    com.durus.app.data.activity.Activity.addFive()
                }
            }
        }
    }

    private fun now() = System.currentTimeMillis()

    /** A downloaded lesson: its saved sound file (+ saved subtitles). */
    private fun localSource(d: com.durus.app.data.model.Download, mediaItem: MediaItem): StreamEngine.Resolved {
        val factory = androidx.media3.datasource.DefaultDataSource.Factory(AppGraph.app)
        val item = mediaItem.buildUpon().setUri(d.audioUri).build()
        val audio = androidx.media3.exoplayer.source.ProgressiveMediaSource.Factory(factory).createMediaSource(item)
        return StreamEngine.Resolved(audio, d.durationSec)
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

        /** "Play" from the notification, a headset or a car after a failure: the same repair as in the app. */
        override fun prepare() {
            if (playbackState == Player.STATE_IDLE && _state.value.playing != null) reload() else super.prepare()
        }
        override fun seekToNext() = next()
        override fun seekToNextMediaItem() = next()
        override fun seekToPrevious() = previous()
        override fun seekToPreviousMediaItem() = previous()
    }
}
