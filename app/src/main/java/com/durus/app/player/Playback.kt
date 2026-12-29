@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player

import android.net.Uri
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.durus.app.core.AppGraph
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.repo.LibraryRepository.Companion.SHORTS
import com.durus.app.data.repo.Recitations
import com.durus.app.data.repo.SurahChain
import com.durus.app.data.repo.SettingsRepository.ClipEnd
import com.durus.app.player2.AppMedia
import com.durus.app.player2.Steps
import com.durus.app.ui.clips.ClipFollow
import com.durus.app.ui2.data.AppTitles
import com.durus.core.catalog.Authorized
import com.durus.core.catalog.ExtractId
import com.durus.core.player.BlockReason
import com.durus.core.player.Event
import com.durus.core.player.FailureClass
import com.durus.core.player.ErrorSignal
import com.durus.core.player.Phase
import com.durus.core.player.PlayerState
import com.durus.core.player.PlayerView
import com.durus.core.player.QueueKind
import com.durus.core.player.Sample
import com.durus.core.player.SaveCause
import com.durus.core.player.Visibility
import com.durus.core.player.classify
import com.durus.core.player.view
import com.durus.core.util.Outcome
import com.durus.core.util.orNull
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * What today's screens know of the player: lists of lessons, and what follows them. It plays nothing itself: every order goes
 * to the one [com.durus.app.player2.PlayerController], and what it shows comes from there. Main thread only.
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
        /** The network is cut: the machine tries again by itself until it comes back. */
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
        val ctx: QueueContext, val kind: UpNextKind, val secondsLeft: Int, val finished: QueueItem?,
        /** The best recommendation outside this list, offered next to it when the countdown is cancelled. */
        val alt: QueueItem? = null,
    )

    /** [UiState.error] when YouTube asks "are you a bot?" on this network. */
    const val NETWORK_REFUSED = "network refused"
    /** "Watch later" played as a list: one after the other. */
    const val WATCH_LATER = "wl"
    /** What follows is prepared a little before the player needs it (90 s before the end). */
    private const val DECIDE_BEFORE_END_MS = 100_000L

    private val parts get() = AppGraph.playerParts
    private val controller get() = AppGraph.player
    private val settings get() = AppGraph.settings
    private val scope get() = parts.scope
    private val after = AfterLesson()

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** The player for the picture and the bar. Its orders go through the machine as well. */
    val player: Player? get() = controller.player.value
    val sessionPlayer: Player? get() = controller.player.value

    /** Asked for, not in the machine yet, or refused ([refused]). */
    private var asked: QueueContext? = null
    private var refused: String? = null
    /** What the machine plays, and what the device player really holds. */
    private var list: QueueContext? = null
    private var loaded: QueueContext? = null
    /** What starts by itself after the last lesson of [list]. */
    private var follow: UpNext? = null
    /** Playbacks up to this one were there before the last order. */
    private var ignoredUpTo = 0L
    private var startJob: Job? = null
    /** The video asked for cannot be asked to YouTube: no network. */
    private var offline = false
    /** The app is not on screen (screen off, another app). The small window counts as on screen. */
    private var hidden = false
    private var queueJob: Job? = null
    private var countdownJob: Job? = null
    /** Ends and near ends already dealt with. */
    private var endSeen: Pair<Long, String?>? = null
    private var decidedFor = 0L
    private var last: PlayerState? = null

    /** Called once, when the first screen opens. */
    fun start() {
        if (started) return
        started = true
        controller.steps = object : Steps {
            override fun hasNext() = list?.let { it.index < it.items.lastIndex } ?: false
            override fun next() = Playback.next()
            override fun previous() = Playback.previous()
        }
        controller.setSpeed(speed.value)
        scope.launch {
            // The place moves all the time: only the rest matters here (I10).
            controller.playerState.map { Seen(it.view(), it) }.distinctUntilChanged().collect { last = it.state; onSeen(it.view, it.state) }
        }
        scope.launch { controller.position.collect { if (it != null && it.durMs > 0 && it.durMs - it.posMs < DECIDE_BEFORE_END_MS) decideEarly(it.playId.value) } }
        scope.launch {
            settings.settings.map { it.clipEnd to it.autoplay }.distinctUntilChanged().drop(1).collect { (_, autoplay) ->
                if (!autoplay) follow = null
                fillQueue()
            }
        }
        scope.launch { controller.player.collect { render() } }
    }
    private var started = false

    /** Equal when nothing changes for the screens. */
    private class Seen(val view: PlayerView, val state: PlayerState) {
        private val phase = state.phase
        private val key = listOf(view, (phase as? Phase.Resolving)?.outgoing?.id, (phase as? Phase.WaitingNetwork)?.n)
        override fun equals(other: Any?) = other is Seen && other.key == key
        override fun hashCode() = key.hashCode()
    }

    // ---- What the person asks ---------------------------------------------------------------------------------------

    /** Start (or resume) a list at [index]. [startMs] only counts for clips: a lesson starts where it was left, unless [atMs] names a moment of it. */
    fun play(ctx: QueueContext, index: Int = ctx.index, startMs: Long? = null, atMs: Long? = null) {
        val new = ctx.copy(index = index.coerceIn(0, (ctx.items.size - 1).coerceAtLeast(0)), finished = false, updatedAt = now())
        val item = new.current ?: return
        if (_state.value.upNext != null) controller.cancelCountdown()
        startJob?.cancel(); queueJob?.cancel()
        asked = new; refused = null; follow = null; offline = false
        _state.update { it.copy(endChoices = null, findingNext = false) }
        render()
        startJob = scope.launch {
            while (isActive) {
                when (val answer = parts.permissions.permit(item, tapped = true)) {
                    is Outcome.Ok -> return@launch begin(answer.value, atMs ?: startMs.takeIf { new.key == SHORTS })
                    is Outcome.Fail -> {
                        val cls = classify(ErrorSignal(answer.cause.error, answer.cause.message)).cls
                        refused = if (cls == FailureClass.Refused) NETWORK_REFUSED else answer.cause.message
                        offline = cls == FailureClass.Network && !PlayerParts.isRefusal(answer.cause)
                        if (cls != FailureClass.Network && !PlayerParts.isRefusal(answer.cause)) failed(item.videoId, refused)
                        render()
                        if (PlayerParts.isRefusal(answer.cause) || cls != FailureClass.Network) return@launch
                        com.durus.app.core.NetworkState.returns.drop(1).first() // goes on by itself
                    }
                }
                refused = null; offline = false
                render()
            }
        }
    }

    private fun begin(video: Authorized, startMs: Long?) {
        val new = asked ?: return
        handed(new)
        asked = null
        controller.setSpeed(speedFor(new))
        controller.play(video, listOf(video), startMs, kindOf(new))
        render()
        fillQueue()
    }

    /** The machine is about to receive [new]: what it still says about the old video is not about this one. */
    private fun handed(new: QueueContext) {
        ignoredUpTo = controller.state.value.playId?.value ?: 0
        list = new
        remember(new)
    }

    /** The new interface: nothing starts by itself, except the next lesson of a book, after its countdown (EXPERIENCE-2 §6). */
    @Volatile var onlyBooksFollow = false
    /** There, a short stops at its end and waits for a touch, whatever the old interface was told. */
    private val clipEnd get() = if (onlyBooksFollow) ClipEnd.STOP else settings.current.clipEnd
    private fun isBook(ctx: QueueContext) = onlyBooksFollow && ctx.key.startsWith("book:")

    private fun kindOf(ctx: QueueContext) = if (ctx.current?.videoId?.let(ExtractId::of) != null) QueueKind.Extracts else if (ctx.key == WATCH_LATER || follow != null || isBook(ctx)) QueueKind.Book else QueueKind.Plain
    private fun speedFor(ctx: QueueContext?) = if (ctx?.key == SHORTS) 1f else speed.value

    /** Gives the machine the rest of the list, without the videos that may not be played. */
    private fun fillQueue() {
        queueJob?.cancel()
        val ctx = list ?: return
        val next = follow
        queueJob = scope.launch {
            val items = if (ctx.key == SHORTS) ClipFollow.queue(ctx.items, ctx.current, clipEnd == ClipEnd.NEXT, !hidden) else ctx.items
            val queue = (items + listOfNotNull(next?.ctx?.current)).distinctBy { it.videoId }
                .mapNotNull { parts.permissions.permit(it, tapped = false).orNull() }
            controller.setQueue(queue, kindOf(ctx))
            // A swipe shows the next clip at once.
            if (ctx.key == SHORTS) ctx.items.getOrNull(ctx.index + 1)?.let { clip ->
                controller.state.first { it.status == PlayerView.Status.Playing && it.video?.videoId == ctx.current?.videoId }
                parts.permissions.permit(clip, tapped = false).orNull()?.let(controller::prepare)
            }
        }
    }

    /** The new interface: a locked lesson of a path is not opened, from the player, the notification or a headset. */
    @Volatile var mayOpen: (QueueContext, Int) -> Boolean = { _, _ -> true }

    fun next() {
        val ctx = asked ?: list ?: return
        if (!mayOpen(ctx, ctx.index + 1)) return
        // The next one that may be played: the machine knows it, and may have prepared it.
        val up = if (asked == null) controller.playerState.value.upNext?.videoId else null
        val i = if (up == null) -1 else ctx.items.indexOfFirst { it.videoId == up }
        if (i > ctx.index) goOn(ctx, i, tapped = true) else jumpTo(ctx.index + 1)
    }

    private fun goOn(ctx: QueueContext, index: Int, tapped: Boolean) {
        handed(ctx.copy(index = index, positionMs = 0, finished = false))
        _state.update { it.copy(endChoices = null) }
        controller.next(tapped)
        render()
    }

    fun previous() {
        val ctx = asked ?: list ?: return
        if (ctx.index == 0 || (controller.position.value?.posMs ?: 0) > 5_000) player?.seekTo(0) else jumpTo(ctx.index - 1)
    }

    fun jumpTo(index: Int) {
        val ctx = asked ?: list ?: return
        if (index in ctx.items.indices) play(ctx.copy(positionMs = 0), index, null)
    }

    fun togglePlay() { if (_state.value.isPlaying) player?.pause() else playOrRecover() }

    /** Play, and repair if needed: the user only pressed play. */
    fun playOrRecover() {
        val wanted = asked
        when {
            wanted != null && refused != null -> play(wanted)
            controller.state.value.status == PlayerView.Status.Idle -> _state.value.context?.let { play(it) }
            else -> controller.send(Event.Want(true))
        }
    }

    /** Loads the same video again at the same moment, with new links: the present ones may be the problem. */
    fun reload() {
        val ctx = asked ?: list ?: return
        ctx.current?.let { parts.engine.forget(ExtractId.videoOf(it.videoId)) }
        play(ctx, ctx.index, controller.position.value?.posMs)
    }

    // ---- Settings ---------------------------------------------------------------------------------------------------

    /** Chosen speed (the 2× of a long press is temporary and not stored here). */
    val speed by lazy { MutableStateFlow(AppGraph.kv.get("speed")?.toFloatOrNull() ?: 1f) }
    fun setSpeed(value: Float) {
        speed.value = value
        controller.setSpeed(speedFor(list))
        AppGraph.io.launch { AppGraph.kv.put("speed", value.toString()) } // remembered after closing the app
    }

    fun setAudioOnly(on: Boolean) = settings.setAudioOnly(on)
    fun setSubtitles(on: Boolean) = settings.setSubtitles(on)
    fun setQuality(height: Int) = settings.setMaxQuality(height)

    /** Audio language picked for this session (null = the original language of the lesson). */
    val audioLanguage: String? get() = controller.playerState.value.audioLang
    fun setAudioLanguage(lang: String?) = controller.setAudioLanguage(lang)

    /** One voice of the gear menu; [language] null: the original. */
    data class AudioChoice(val language: String?, val label: String, val original: Boolean)

    fun audioChoices(): List<AudioChoice> = (controller.playerState.value.phase.play?.media as? AppMedia)?.voices.orEmpty()
        .filter { it.language != null || it.voice != null }
        .map { AudioChoice(it.language.takeIf { _ -> !it.original }, it.name ?: it.language?.let(java.util.Locale::forLanguageTag)?.displayLanguage ?: "?", it.original) }
        .distinctBy { it.language }
    fun qualityChoices(): List<Int> = controller.state.value.heights

    /** Video fills the screen, sideways. */
    val fullscreen = MutableStateFlow(false)
    fun setFullscreen(context: android.content.Context, on: Boolean) {
        fullscreen.value = on
        (context as? android.app.Activity)?.requestedOrientation =
            if (on) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            // Leaving full screen puts the phone upright, even if it was turned sideways.
            else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    /** Hidden, the machine only gets the clip on screen: it must never go through the whole list with nobody looking. */
    fun visibility(visibility: Visibility) {
        val gone = visibility == Visibility.Background
        val changed = gone != hidden
        hidden = gone
        if (changed && list?.key == SHORTS) fillQueue()
        controller.visibility(visibility)
    }

    // ---- What the machine says --------------------------------------------------------------------------------------

    private fun onSeen(view: PlayerView, state: PlayerState) {
        val id = view.playId?.value ?: 0
        if (id > ignoredUpTo && asked == null) follow(view)
        if (view.status == PlayerView.Status.Ended && id > ignoredUpTo) {
            val end = id to view.upNext?.videoId
            if (endSeen != end) { endSeen = end; onEnded(view) }
        } else if (view.status != PlayerView.Status.Ended) endSeen = null
        render(view, state)
    }

    /** The machine moves on by itself (countdown, screen off, headset): the list on screen follows. */
    private fun follow(view: PlayerView) {
        val video = view.video?.videoId ?: return
        val ctx = list ?: return
        if (ctx.current?.videoId != video) {
            val next = follow
            list = if (next != null && next.ctx.current?.videoId == video) next.ctx.copy(positionMs = 0, updatedAt = now())
                else ctx.items.withIndex().filter { it.value.videoId == video }.minByOrNull { kotlin.math.abs(it.index - ctx.index - 1) }
                    ?.let { ctx.copy(index = it.index, positionMs = 0, finished = false, updatedAt = now()) } ?: return
            follow = null
            list?.let(::remember)
            _state.update { it.copy(endChoices = null) }
            if (list?.key != ctx.key) fillQueue()
        }
        if (view.status !in IN_PLAYER || loaded?.current?.videoId == video && loaded?.key == list?.key) return
        loaded = list
        parts.loadSkips(video)
        list?.let { parts.session.save(it, view.playId?.value ?: 0) }
        if (list?.key == SHORTS) fillQueue() // the next clip is prepared
    }

    private val IN_PLAYER = setOf(
        PlayerView.Status.Buffering, PlayerView.Status.Playing, PlayerView.Status.Paused, PlayerView.Status.Embed, PlayerView.Status.Ended,
    )

    private fun onEnded(view: PlayerView) {
        val ctx = list ?: return
        val item = ctx.current ?: return
        val isLast = ctx.index >= ctx.items.lastIndex
        if (ctx.key == SHORTS && clipEnd != ClipEnd.NEXT) {
            if (clipEnd == ClipEnd.REPEAT) controller.toggle() // else: replay button on screen
            return
        }
        if (view.countdownEndsAt != null) return
        if (!isLast) {
            val i = ctx.items.indexOfFirst { it.videoId == view.upNext?.videoId }
            if (view.wantPlay && i > ctx.index) goOn(ctx, i, tapped = false)
            return
        }
        if (ctx.key.startsWith(SurahChain.PREFIX)) { chain(ctx, view.playId?.value ?: 0, atEnd = true); return }
        if (ctx.key == SHORTS || follow != null || onlyBooksFollow) return
        scope.launch {
            val alone = ctx.items.size == 1
            controller.busy.value = true
            _state.update { it.copy(findingNext = alone) }
            try {
                val next = after.next(ctx)
                // Only if the user did not start something else meanwhile.
                if (asked != null || controller.state.value.let { it.playId != view.playId || it.status != PlayerView.Status.Ended }) return@launch
                if (settings.current.autoplay && next != null && view.wantPlay) { follow = next; fillQueue(); queueJob?.join() }
                else _state.update { it.copy(endChoices = after.choices(next, item).ifEmpty { null }) }
            } finally {
                controller.busy.value = false
                _state.update { it.copy(findingNext = false) }
            }
        }
    }

    /** Near the end of the last lesson of a list: what follows is chosen now, so that it starts even with the screen off. */
    private fun decideEarly(playId: Long) {
        val ctx = list ?: return
        val ctxNow = list
        if (ctxNow != null && ctxNow.key.startsWith(SurahChain.PREFIX)) { if (playId > ignoredUpTo && asked == null) chain(ctxNow, playId); return }
        if (playId <= ignoredUpTo || decidedFor == playId || asked != null || follow != null || onlyBooksFollow) return
        if (ctx.key == SHORTS || ctx.index < ctx.items.lastIndex || !settings.current.autoplay) return
        if (controller.state.value.status != PlayerView.Status.Playing) return
        decidedFor = playId
        scope.launch {
            val next = after.next(ctx) ?: return@launch
            if (asked != null || follow != null || list?.key != ctx.key || list?.index != ctx.index || !settings.current.autoplay) return@launch
            if (list?.items?.size != ctx.items.size) { decidedFor = 0; return@launch } // a lesson was added after this one
            follow = next
            fillQueue()
        }
    }

    /**
     * The surah after this one: looked for once per playback, before its end when there is time, else at its end. The service
     * stays while it is looked for, so that it starts with the screen off.
     */
    private fun chain(ctx: QueueContext, playId: Long, atEnd: Boolean = false) {
        // The search ahead of the end found nothing (the network, often): once more at the end itself.
        if (atEnd && chainMissed == playId) { chainMissed = 0; chainFor = 0 }
        if (chainFor == playId || follow != null) return
        chainFor = playId
        scope.launch {
            controller.busy.value = true
            try {
                var next = Recitations.after(ctx)
                // It was still being looked for when the surah ended: the same second chance.
                if (next == null && !atEnd && controller.state.value.status == PlayerView.Status.Ended) next = Recitations.after(ctx)
                if (next == null) { if (!atEnd) chainMissed = playId; return@launch }
                // Only if the user did not start something else meanwhile.
                if (asked != null || follow != null || list?.key != ctx.key) return@launch
                follow = UpNext(next, UpNextKind.SERIES, 0, ctx.current)
                fillQueue()
                queueJob?.join()
            } finally {
                controller.busy.value = false
            }
        }
    }
    private var chainFor = 0L
    private var chainMissed = 0L

    /** The reciter and the recitation heard last, for the page of the Qur'an. */
    private fun remember(ctx: QueueContext) {
        val (_, reciter) = SurahChain.read(ctx.key) ?: return
        val item = ctx.current ?: return
        AppGraph.io.launch {
            AppGraph.settingsStore.changeText(SurahChain.RECITER) { reciter }
            AppGraph.settingsStore.changeText(SurahChain.LAST) { org.json.JSONObject().put("k", ctx.key).put("i", item.toJson()).toString() }
        }
    }

    private fun render(view: PlayerView = controller.state.value, state: PlayerState = last ?: controller.playerState.value) {
        val phase = state.phase
        val old = (view.playId?.value ?: 0) <= ignoredUpTo // still the video before the last order
        val starting = list != null && old && asked == null && view.status != PlayerView.Status.Idle || asked != null && refused == null
        val waits = (phase as? Phase.WaitingNetwork)?.n ?: 0
        val now = if (old) PlayerView.Status.Idle else view.status
        _state.update {
            it.copy(
                context = asked ?: list, playing = loaded,
                isPlaying = view.status == PlayerView.Status.Playing || view.status == PlayerView.Status.Embed && view.wantPlay ||
                    view.wantPlay && (phase as? Phase.Resolving)?.outgoing != null,
                loading = starting || asked == null && (now == PlayerView.Status.Resolving || now == PlayerView.Status.WaitingNetwork && waits < QUIET_TRIES),
                error = when {
                    asked != null -> refused
                    now == PlayerView.Status.Blocked -> if (view.reason == BlockReason.BotCheck) NETWORK_REFUSED else view.reason?.name
                    now == PlayerView.Status.WaitingNetwork && waits >= QUIET_TRIES -> "network"
                    else -> null
                },
                ended = asked == null && now == PlayerView.Status.Ended,
                buffering = now == PlayerView.Status.Buffering,
                waitingNetwork = if (asked != null) offline else now == PlayerView.Status.WaitingNetwork,
                upNext = if (asked == null) it.upNext else null,
            )
        }
        if (asked == null && now == PlayerView.Status.Blocked) list?.current?.let { failed(it.videoId, _state.value.error) }
        countDown(view.takeIf { asked == null && !old })
    }

    /** The person only sees a message: we are told, once per video. */
    private var told: String? = null
    private fun failed(videoId: String, why: String?) {
        if (told == videoId) return
        told = videoId
        // The code before « : » only: an error message can name the phone's address.
        com.durus.app.core.Telemetry.problem("playback failed: $videoId", com.durus.app.core.Problem.PlaybackBlocked(why?.substringBefore(':')))
    }

    /** Short cuts of the network are not told: the lesson comes back by itself. */
    private const val QUIET_TRIES = 2

    private fun countDown(view: PlayerView?) {
        val until = view?.countdownEndsAt
        countdownJob?.cancel()
        if (until == null) { if (_state.value.upNext != null) _state.update { it.copy(upNext = null) }; return }
        val ctx = list ?: return
        val next = follow ?: UpNext(ctx.copy(index = ctx.index + 1, positionMs = 0), UpNextKind.WATCH_LATER, 0, ctx.current)
            .let { it.copy(alt = after.alternative(it.ctx, ctx.current)) }
        countdownJob = scope.launch {
            while (isActive) {
                val left = ((until - now() + 999) / 1000).toInt().coerceAtLeast(1)
                _state.update { it.copy(upNext = next.copy(secondsLeft = left, finished = ctx.current)) }
                delay(250)
            }
        }
    }

    // ---- The end of a list ------------------------------------------------------------------------------------------

    /** Set by the player page: the recommended lessons, best first. */
    var recommendedList: List<QueueItem> by after::recommended
    val plannedTick: StateFlow<Int> get() = after.found

    /** Called when a single video starts: finds now what will follow it. */
    fun prepareNext(item: QueueItem) { if (!after.looked(item)) scope.launch { after.series(item) } }

    /** What plays after this video (first) and the other choice at the end (second), by video id. */
    fun planned(): Pair<String?, String?> = _state.value.context?.let(after::planned) ?: (null to null)

    fun chooseEnd(choice: UpNext) = play(choice.ctx, choice.ctx.index, null)
    fun playUpNextNow() { if (_state.value.upNext != null) controller.next() }
    fun cancelUpNext() {
        val next = _state.value.upNext ?: return
        controller.cancelCountdown()
        _state.update { it.copy(upNext = null, endChoices = next.finished?.let { f -> after.choices(next, f) }) }
    }

    /** A "watch later" lesson was watched to the end: the player offers to remove it from the list. */
    val finishedFromWatchLater = MutableSharedFlow<QueueItem>(extraBufferCapacity = 1)

    // ---- Lists that change while they play --------------------------------------------------------------------------

    /** The clips list was reordered: the player follows it, without restarting the clip on screen. */
    fun swapQueue(items: List<QueueItem>) = change(SHORTS) { c ->
        val i = items.indexOfFirst { it.videoId == c.current?.videoId }
        if (i < 0) c else c.copy(items = items, index = i)
    }

    private fun change(key: String, edit: (QueueContext) -> QueueContext) {
        fun fix(c: QueueContext?) = if (c?.key == key) edit(c) else c
        val before = list
        asked = fix(asked); list = fix(list); loaded = fix(loaded)
        render()
        if (list != before) fillQueue()
    }

    /** The series the user just joined from the player: its list opens unfolded. */
    @Volatile var openedSeries: String? = null

    /** Step into a series without stopping the current video (it becomes episode n of the series). */
    fun enterSeries(series: QueueContext) {
        openedSeries = series.key
        val current = loaded?.current ?: return
        val i = series.items.indexOfFirst { it.videoId == current.videoId }
        if (i < 0 || asked != null || list?.current?.videoId != current.videoId) return
        val place = controller.position.value
        val ctx = series.copy(index = i, positionMs = place?.posMs ?: 0, durationMs = place?.durMs ?: 0, updatedAt = now())
        follow = null
        list = ctx; loaded = ctx
        if (place != null) session().let { (play, speed) ->
            AppGraph.library.save(Sample(current.videoId, place.posMs, place.durMs, SaveCause.Tick, 0, ctx.updatedAt), ctx, play, speed)
        }
        parts.session.save(ctx, controller.state.value.playId?.value ?: 0)
        render()
        fillQueue()
    }

    /** "Watch after this one": puts a lesson right after the current one. Several in a row keep their order. */
    fun playNext(item: QueueItem) {
        val ctx = asked ?: list ?: return
        if (ctx.items.any { it.videoId == item.videoId }) return
        val insertAt = ctx.index + 1 + ctx.items.drop(ctx.index + 1).count { it.videoId in queuedIds.value }
        queuedIds.value += item.videoId
        follow = null
        change(ctx.key) { it.copy(items = it.items.toMutableList().apply { add(insertAt.coerceAtMost(size), item) }) }
    }
    /** Lessons the user put in the queue ("watch after this one"), shown with a label in the list. */
    val queuedIds = MutableStateFlow<Set<String>>(emptySet())

    // ---- For the player itself --------------------------------------------------------------------------------------

    /** The title and picture for the notification, the lock screen and the car. */
    fun describe(videoId: String): MediaMetadata {
        val ctx = listOfNotNull(list, follow?.ctx, asked, loaded).firstOrNull { c -> c.items.any { it.videoId == videoId } }
        val item = ctx?.items?.firstOrNull { it.videoId == videoId } ?: return MediaMetadata.EMPTY
        val title = AppTitles.shown(videoId, item.title)
        return MediaMetadata.Builder().setTitle(title).setArtist(item.channelName).setAlbumTitle(if (ctx.title == item.title) title else ctx.title)
            .setArtworkUri(Uri.parse(item.thumbnail)).build()
    }

    /** The list a saved place belongs to, for "Continue watching"; null: the list goes on with its next lesson. */
    fun placeInList(sample: Sample): QueueContext? {
        val ctx = listOfNotNull(list, loaded).firstOrNull { it.current?.videoId == sample.videoId } ?: return null
        val done = sample.cause == SaveCause.Done
        if (done && ctx.index < ctx.items.lastIndex) return null
        if (done && ctx.key == WATCH_LATER) ctx.current?.let(finishedFromWatchLater::tryEmit)
        val placed = ctx.copy(positionMs = sample.posMs, durationMs = sample.durMs, updatedAt = now(), finished = done)
        fun at(c: QueueContext?) = if (c?.key == placed.key && c.index == placed.index) placed.copy(items = c.items) else c
        list = at(list); loaded = at(loaded)
        parts.session.save(placed, controller.state.value.playId?.value ?: 0)
        _state.update { it.copy(context = asked ?: list, playing = loaded) }
        return placed
    }

    /** Number of the playback, and speed chosen: kept with the list being played. */
    fun session(): Pair<Long, Float> = (controller.state.value.playId?.value ?: 0) to speed.value

    /** Android closed the app and the person comes back: the same list, paused at the same place (P3). */
    suspend fun restore() {
        if (_state.value.context != null) return
        val kept = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { parts.session.load() } ?: return
        val video = parts.permissions.permit(kept.list.current ?: return, tapped = false).orNull() ?: return
        if (_state.value.context != null) return // the person was faster
        list = kept.list
        controller.restore(listOf(video), 0, kindOf(kept.list), kept.lastPlayId, speedFor(kept.list))
        fillQueue()
    }

    /** True when the player really holds the video shown in the player screen. */
    fun UiState.showsRequested(): Boolean = playing != null && playing.key == context?.key && playing.index == context.index

    private fun now() = System.currentTimeMillis()
}
