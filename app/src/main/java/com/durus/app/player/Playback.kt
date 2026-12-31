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
        /** Waiting for data after a seek or a resume: a spinner is shown, never a frozen picture. */
        val buffering: Boolean = false,
        /** The network is cut: loading is tried again until it comes back (see [Recovery]). */
        val waitingNetwork: Boolean = false,
        /** Looking for the next episode of the series after the end. */
        val findingNext: Boolean = false,
        /** What plays next, with a few seconds to cancel or start it now (autoplay). */
        val upNext: UpNext? = null,
        /** At the end, without autoplay or after "cancel": what comes next, and the best recommendation. */
        val endChoices: List<UpNext>? = null,
    )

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
        val p = player ?: return
        if (p.playerError != null || p.playbackState == Player.STATE_IDLE) { reload(); return }
        p.play()
        scope.launch {
            kotlinx.coroutines.delay(3_000)
            // Network cut: the player already waits for it.
            if (p.playWhenReady && !p.isPlaying && p.playbackState != Player.STATE_ENDED && !_state.value.waitingNetwork) reload()
        }
    }
    private var bufferingSince = 0L
    private var lastRepair = 0L

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    var player: ExoPlayer? = null
        private set
    /** Given to the notification and on-screen controls: next/previous follow our list. */
    var sessionPlayer: Player? = null
        private set

    /** Size of the picture now playing (0 = not known yet), for the small window. */
    val videoSize = MutableStateFlow(0 to 0)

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

    private val newPipeEngine = NewPipeEngine { waiting -> _state.update { it.copy(waitingNetwork = waiting) } }
    private val engine: StreamEngine = FallbackEngine(listOf(newPipeEngine))
    private val skipper by lazy { SegmentSkipper(AppGraph.sponsorBlock) }
    private val library get() = AppGraph.library
    private val settings get() = AppGraph.settings

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pending: (() -> Unit)? = null
    private var loadJob: Job? = null
    private var tickJob: Job? = null
    /** 0 = normal, 1 = without subtitles, 2 = safe mode. Goes up after each failure of the same video. */
    private var attempt = 0
    /** Where the last failure happened: a minute further on, [attempt] starts again from 0. */
    private var failedAtMs = 0L
    /** Opening a video while the network is cut: failures so far, and since when. */
    private var cutFailures = 0
    private var cutSince = 0L
    /** What the user wants, kept while a video is loaded again: a pause made meanwhile stays a pause. */
    internal val going = MutableStateFlow(true)
    private var wantPlay by going::value
    /** Set by the service: loading ended with an error, nothing will play. */
    var onLoadFailed: (() -> Unit)? = null

    private var foreground = true

    fun attach(exo: ExoPlayer): Player {
        player = exo
        exo.setPlaybackSpeed(speed.value) // the speed chosen last time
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
        _state.update { it.copy(isPlaying = false, loading = false, waitingNetwork = false) }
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
            p.playbackState == Player.STATE_IDLE -> loadCurrent(_state.value.context?.positionMs?.takeIf { it > 0 }, false)
            else -> p.play()
        }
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
        reload()
    }

    fun setQuality(height: Int) {
        settings.setMaxQuality(height)
        reload()
    }

    /** Loads the same video again at the same moment (after changing quality or audio). */
    fun reload() {
        val ctx = _state.value.playing ?: return
        play(ctx, ctx.index, player?.currentPosition)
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

    private fun loadCurrent(startMs: Long?, isRetry: Boolean) {
        val p = player ?: return
        val ctx = _state.value.context ?: return
        val item = ctx.current ?: return
        // The chosen speed is for lessons; clips always play at normal speed (hold = 2×).
        p.setPlaybackSpeed(if (ctx.key == com.durus.app.data.repo.LibraryRepository.SHORTS) 1f else speed.value)
        if (!isRetry) { attempt = 0; cutFailures = 0; wantPlay = true }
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
                p.playWhenReady = !isRetry || wantPlay
                cutFailures = 0
                _state.update { it.copy(loading = false, playing = it.context, waitingNetwork = false) }
                ctx.items.getOrNull(ctx.index + 1)?.let { next -> launch(Dispatchers.IO) { engine.prefetch(next.videoId) } }
                launch(Dispatchers.IO) { skipper.load(item.videoId, settings.current.sponsorBlock) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val wait = if (Recovery.isNetwork(e)) {
                    if (cutFailures++ == 0) cutSince = android.os.SystemClock.elapsedRealtime()
                    Recovery.delayMs(cutFailures, android.os.SystemClock.elapsedRealtime() - cutSince)
                } else null
                if (wait != null) {
                    // Choosing another video cancels this wait.
                    _state.update { it.copy(waitingNetwork = true) }
                    delay(wait)
                    loadCurrent(startMs, isRetry = true)
                } else if (e is org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException) {
                    // YouTube refuses this network: asking again at once would only make it worse.
                    fail(NETWORK_REFUSED)
                } else if (attempt < 2) {
                    attempt++
                    loadCurrent(startMs, isRetry = true)
                } else {
                    fail(e.javaClass.simpleName + ": " + e.message?.take(80))
                }
            }
        }
    }

    private fun fail(message: String) {
        _state.update { it.copy(loading = false, waitingNetwork = false, error = message) }
        _state.value.context?.current?.let {
            // The code before « : » only: an error message can name the phone's address.
            com.durus.app.core.Telemetry.problem("playback failed: ${it.videoId}", com.durus.app.core.Problem.PlaybackBlocked(message.substringBefore(':')))
        }
        onLoadFailed?.invoke()
    }

    private val listener = object : Player.Listener {
        override fun onVideoSizeChanged(size: androidx.media3.common.VideoSize) {
            if (size.width > 0 && size.height > 0) videoSize.value = (size.width * size.pixelWidthHeightRatio).toInt() to size.height
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { wantPlay = playWhenReady }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update {
                // Started again from the headphones or the lock screen: the old error is over.
                val back = isPlaying && !it.loading && it.showsRequested()
                it.copy(isPlaying = isPlaying, error = if (back) null else it.error)
            }
            if (!isPlaying) save()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(ended = playbackState == Player.STATE_ENDED, buffering = playbackState == Player.STATE_BUFFERING)
            }
            if (playbackState == Player.STATE_ENDED) onEnded()
        }

        override fun onPlayerError(error: PlaybackException) {
            // Stream links expire after a few hours: fetch fresh ones once, from the same second.
            // Links expire, some formats fail: try again automatically (without subtitles, then safe mode).
            failedAtMs = player?.currentPosition ?: 0
            // The player already waited for the network as long as allowed: look once more, no second wait.
            if (Recovery.isNetwork(error)) { cutFailures = 1; cutSince = android.os.SystemClock.elapsedRealtime() - Recovery.GIVE_UP_MS }
            if (attempt < 2) {
                attempt++
                loadCurrent(currentPosition(), isRetry = true)
            } else {
                fail(error.errorCodeName)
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
            // Nobody is looking (screen off, another app): never go through the whole list of clips.
            if (!foreground) return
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
    private val seriesCache = java.util.concurrent.ConcurrentHashMap<String, Pair<QueueContext?, Unit>>()

    private suspend fun findSeries(item: com.durus.app.data.model.QueueItem): QueueContext? {
        seriesCache[item.videoId]?.let { return it.first }
        val found = runCatching {
            val channel = AppGraph.catalog.resolveChannel(item) ?: return@runCatching null
            val ref = AppGraph.catalog.playlistOf(item, channel) ?: return@runCatching null
            val data = AppGraph.newPipe.playlist(ref.url)
            val i = data.items.indexOfFirst { it.videoId == item.videoId }
            if (i < 0 || i >= data.items.lastIndex) null
            else QueueContext("pl:${ref.url}", data.name.ifEmpty { ref.name }, data.items, i + 1)
        }.getOrNull()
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
                // Stuck loading for 10 s while it should play: reload at the same second (at most every 30 s).
                p.let { pl ->
                    val now = System.currentTimeMillis()
                    if (pl.playWhenReady && pl.playbackState == Player.STATE_BUFFERING) {
                        if (bufferingSince == 0L) bufferingSince = now
                        else if (now - bufferingSince > 10_000 && now - lastRepair > 30_000) { lastRepair = now; bufferingSince = 0L; reload() }
                    } else bufferingSince = 0L
                }
                if (attempt > 0 && p.currentPosition > failedAtMs + 60_000) attempt = 0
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
        override fun seekToNext() = next()
        override fun seekToNextMediaItem() = next()
        override fun seekToPrevious() = previous()
        override fun seekToPreviousMediaItem() = previous()
    }
}
