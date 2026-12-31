@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player2

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import com.durus.core.catalog.Authorized
import com.durus.core.catalog.AuthorizedSegment
import com.durus.core.gate.GatePriority
import com.durus.core.gate.GateRequest
import com.durus.core.gate.YoutubeGate
import com.durus.core.player.AppPort
import com.durus.core.player.DevicePort
import com.durus.core.player.Effect
import com.durus.core.player.Event
import com.durus.core.player.Exit
import com.durus.core.player.NetState
import com.durus.core.player.PlayableVideo
import com.durus.core.player.PlaybackSession
import com.durus.core.player.PlayerLoop
import com.durus.core.player.PlayerState
import com.durus.core.player.PlayerView
import com.durus.core.player.PositionSample
import com.durus.core.player.ProgressPort
import com.durus.core.player.QueueKind
import com.durus.core.player.ResolveMode
import com.durus.core.player.StreamEngine
import com.durus.core.player.Visibility
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The player of the app: one for the whole process, whatever happens to the screens and to the service. Screens read [state]
 * and [position] and send wishes; everything else is decided by the machine in :core (docs/refonte/ARCHITECTURE.md §3).
 */
class PlayerController(
    /** The main thread. */
    private val scope: CoroutineScope,
    clock: Clock,
    private val engine: StreamEngine,
    private val gate: YoutubeGate,
    progress: ProgressPort,
    source: (AppMedia, MediaItem, audioLang: String?) -> MediaSource,
    describe: (videoId: String) -> MediaMetadata,
    bytes: () -> Long,
    hooks: Media3Adapter.Hooks,
    /** Notifications, reports, the page of downloads: what the machine asks of the app around the player. */
    private val app: AppPort,
    onError: (Failure) -> Unit,
) {
    val official = OfficialPlayer(::send)
    val media3 = Media3Adapter(scope, source, describe, bytes, ::send, hooks)

    private val device = DevicePort { effect ->
        // The official player and Media3 never hold the same playback.
        if (effect.playId != null && effect.playId == official.shown.value?.playId) official.apply(effect) else media3.apply(effect)
    }
    private val loop = PlayerLoop(scope, clock, engine, gate, progress, device, ::onApp, onError = onError)

    /** What the screens show; does not move with the position (I10). */
    val state: StateFlow<PlayerView> get() = loop.view
    val position: StateFlow<PositionSample?> get() = loop.position
    val playerState: StateFlow<PlayerState> get() = loop.state

    private val _player = MutableStateFlow<Player?>(null)
    /** For the surface of the picture and for the media session. Null while the service is not there. */
    val player: StateFlow<Player?> = _player.asStateFlow()

    /** The app is looking for what comes after the end: the service stays meanwhile. */
    val busy = MutableStateFlow(false)

    /** Set by the lists on screen; by default, the queue of the machine. */
    var steps: Steps = object : Steps {
        override fun hasNext() = playerState.value.upNext != null
        override fun next() = send(Event.Next())
        override fun previous() = send(Event.Prev())
    }

    init {
        loop.start()
        // Whatever the way out of the official player, it disappears.
        scope.launch {
            state.map { it.playId.takeIf { _ -> it.status == PlayerView.Status.Embed } }.distinctUntilChanged()
                .collect { if (official.shown.value?.playId != it) official.close() }
        }
        scope.launch { official.shown.collectLatest { if (it != null) official.watch(it.playId) } }
    }

    // ---- Wishes of the screens ----

    /** Only what the catalogue authorized can be played (I5): this type cannot be made anywhere else. */
    fun play(video: Authorized, queue: List<Authorized> = listOf(video), startAtMs: Long? = null, kind: QueueKind = QueueKind.Plain) =
        send(Event.Play(named(video), queue.map(::named), startAtMs, kind))

    /** Changes the list around what plays, without touching it. */
    fun setQueue(queue: List<Authorized>, kind: QueueKind) = send(Event.SetQueue(queue.map(::named), kind))
    fun toggle() = send(Event.Toggle(state.value.playId))
    fun seekTo(posMs: Long) = send(Event.SeekTo(posMs, state.value.playId))
    fun next(tapped: Boolean = true) = send(Event.Next(state.value.playId, tapped))
    fun previous() = send(Event.Prev(state.value.playId))
    fun stop() = send(Event.Stop())
    fun choose(exit: Exit) = send(Event.ExitChosen(exit, state.value.playId))
    fun cancelCountdown() = send(Event.CancelCountdown(state.value.playId))
    fun setSpeed(speed: Float) = send(Event.SetSpeed(speed))
    fun setMaxQuality(quality: Int?) = send(Event.SetMaxHeight(quality))
    fun setAudioLanguage(language: String?) = send(Event.SetAudioLang(language))

    /** An extract goes under its own name, with its own length: the machine never takes it for its lesson, nor for another piece of it. */
    private data class Extract(val piece: AuthorizedSegment) : PlayableVideo by piece {
        override val videoId = piece.extract.toString()
        override val durationSec = piece.extract.seconds
    }
    private fun named(video: Authorized): PlayableVideo = if (video is AuthorizedSegment) Extract(video) else video

    // ---- Facts about the phone ----

    fun visibility(visibility: Visibility) { if (playerState.value.visibility != visibility) send(Event.VisibilityChanged(visibility)) }
    fun network(net: NetState) = send(Event.NetChanged(net))
    fun downloads(any: Boolean) = send(Event.DownloadsChanged(any))

    /** After Android closed the app: paused at the same place, nothing starts alone. */
    fun restore(queue: List<Authorized>, index: Int, kind: QueueKind, lastPlayId: Long, speed: Float) =
        send(Event.Restored(PlaybackSession(queue.map(::named), index, kind, lastPlayId, speed)))

    /** Finds the streams of a video that may come next, so that it starts at once. Counted by the gate as a preload. */
    fun prepare(video: Authorized) {
        val id = named(video).videoId
        scope.launch { gate.run(GatePriority.Preload) { engine.resolve(id, ResolveMode.Normal, false, GateRequest(GatePriority.Preload)) } }
    }

    fun send(event: Event) = loop.send(event)

    // ---- The service ----

    fun attach(exo: ExoPlayer): Player {
        media3.attach(exo)
        return MachinePlayer(exo, this).also { _player.value = it }
    }

    fun detach() {
        media3.detach()
        _player.value = null
    }

    private fun onApp(effect: Effect.App) {
        if (effect is Effect.ShowEmbed) official.open(effect) else app.apply(effect)
    }
}
