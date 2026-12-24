package com.durus.core.player

import com.durus.core.gate.GatePriority
import com.durus.core.gate.GateRequest
import com.durus.core.gate.GateResult
import com.durus.core.gate.GateTicket
import com.durus.core.gate.YoutubeGate
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Finds the streams of a video. Looks on the phone first (unless [resolve]'s `skipLocal`), and puts `gate` as the label of
 * every request it sends to YouTube. Must not block the caller's thread, and should stop when cancelled.
 */
interface StreamEngine {
    suspend fun resolve(videoId: String, mode: ResolveMode, skipLocal: Boolean, gate: GateRequest): Outcome<PlayableMedia>
}

data class SavedPosition(val posMs: Long, val done: Boolean)

/** The single progress writer (§4.3). [load] must see everything given to [save] before it. */
interface ProgressPort {
    /** Never blocks: puts the line in the ordered queue. */
    fun save(sample: Sample)
    suspend fun load(videoId: String): SavedPosition?
}

/** Media3 or the official player. Called in order, on the thread of the loop. */
fun interface DevicePort {
    fun apply(effect: Effect.Device)
}

/** Screens, notifications, reports. Called on the thread of the loop. */
fun interface AppPort {
    fun apply(effect: Effect.App)
}

/**
 * Runs [PlayerMachine]: one event after the other, effects in order, on the single thread of [scope]'s dispatcher (the main
 * thread in the app, virtual time in the tests). Everything slow is a job whose answer comes back as an event.
 */
class PlayerLoop(
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val engine: StreamEngine,
    private val gate: YoutubeGate,
    private val progress: ProgressPort,
    private val device: DevicePort,
    private val app: AppPort,
    initial: PlayerState = PlayerState(),
    /** No error is silent: what a port threw. */
    private val onError: (Failure) -> Unit,
) {
    private val events = Channel<Event>(Channel.UNLIMITED)
    private val _state = MutableStateFlow(initial.copy(gateClosedUntil = gate.closedUntil ?: 0))
    private val _view = MutableStateFlow(_state.value.view())
    private val _position = MutableStateFlow<PositionSample?>(null)

    val state: StateFlow<PlayerState> = _state.asStateFlow()
    /** For the screens: does not move with the position. */
    val view: StateFlow<PlayerView> = _view.asStateFlow()
    val position: StateFlow<PositionSample?> = _position.asStateFlow()

    /** Stale events ignored so far, for the reports. */
    var dropped = 0L
        private set

    private val timers = mutableMapOf<TimerKind, Job>()
    private var resolving: Job? = null
    private var resolvingFor: GateTicket? = null
    private var preparing: Job? = null
    private var preparingFor: PlayId? = null

    /** From any thread. */
    fun send(event: Event) { events.trySend(event) }

    fun start(): Job = scope.launch { for (event in events) handle(event) }

    private fun handle(event: Event) {
        val step = PlayerMachine.reduce(_state.value, event, clock.now())
        if (step.dropped) { dropped++; return }
        _state.value = step.state
        _view.value = step.state.view()
        _position.value = step.state.phase.play?.let {
            val buffered = (event as? Event.PositionTick)?.takeIf { e -> e.playId == it.id }?.bufferedMs ?: it.posMs
            PositionSample(it.id, it.posMs, maxOf(buffered, it.posMs), it.durMs)
        }
        stopUselessWork(step.state)
        step.effects.forEach(::run)
    }

    /** An answer nobody waits for any more is a request to YouTube for nothing. */
    private fun stopUselessWork(state: PlayerState) {
        val wanted = (state.phase as? Phase.Resolving)?.play?.let { GateTicket(it.id.value, it.attempt) }
        if (resolvingFor != wanted) { resolving?.cancel(); resolving = null; resolvingFor = null }
        if (preparingFor != state.next?.id) { preparing?.cancel(); preparing = null; preparingFor = null }
    }

    private fun run(effect: Effect) {
        when (effect) {
            is Effect.LoadPosition -> loadPosition(effect)
            is Effect.Resolve -> resolve(effect)
            is Effect.PreResolve -> preResolve(effect)
            is Effect.Schedule -> {
                timers.remove(effect.kind)?.cancel()
                timers[effect.kind] = scope.launch {
                    delay(effect.delayMs)
                    send(Event.TimerFired(effect.playId, effect.kind))
                }
            }
            Effect.CancelTimers -> { timers.values.forEach { it.cancel() }; timers.clear() }
            is Effect.SaveProgress -> guarded("progress") { progress.save(effect.sample) }
            is Effect.GatePenalty ->
                send(Event.GateClosed(gate.refused(effect.attempt?.let { GateTicket(effect.playId.value, it) })))
            is Effect.Device -> if (!guarded("device") { device.apply(effect) } && effect is Effect.Prepare) {
                // The player refused the order itself: treat it as a player failure, whose retries are bounded.
                send(Event.PlayerError(effect.playId, effect.epoch, Classified(FailureClass.Unknown)))
            }
            is Effect.App -> guarded("app") { app.apply(effect) }
        }
    }

    private fun loadPosition(effect: Effect.LoadPosition) {
        scope.launch {
            val saved = try {
                withTimeoutOrNull(LOAD_POSITION_MS) { progress.load(effect.videoId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(Failure("progress", e.message ?: e.javaClass.simpleName, e))
                null
            }
            send(Event.PositionLoaded(effect.playId, saved?.posMs, saved?.done ?: false))
        }
    }

    private fun resolve(effect: Effect.Resolve) {
        val ticket = GateTicket(effect.playId.value, effect.attempt)
        resolvingFor = ticket
        resolving = scope.launch {
            val request = GateRequest(GatePriority.Play, ticket, effect.tapped)
            when (val answer = ask(request, effect.videoId, effect.mode, effect.skipLocal)) {
                null -> Unit // a newer request took its place
                is Outcome.Ok -> {
                    gate.succeeded(ticket)
                    send(Event.Resolved(effect.playId, effect.attempt, answer.value))
                }
                is Outcome.Fail -> send(Event.ResolveFailed(effect.playId, effect.attempt, answer.cause.classified()))
            }
        }
    }

    private fun preResolve(effect: Effect.PreResolve) {
        preparingFor = effect.playId
        preparing = scope.launch {
            when (val answer = ask(GateRequest(GatePriority.Aux), effect.videoId, ResolveMode.Normal, skipLocal = false)) {
                null -> Unit
                is Outcome.Ok -> send(Event.PreResolved(effect.playId, answer.value))
                is Outcome.Fail -> send(Event.PreResolveFailed(effect.playId, answer.cause.classified()))
            }
        }
    }

    private suspend fun ask(request: GateRequest, videoId: String, mode: ResolveMode, skipLocal: Boolean): Outcome<PlayableMedia>? {
        val result = gate.run(request.priority) {
            try {
                // The machine's own timer watches over the video asked for. Nobody watches the others, and one that never
                // answers would keep the gate busy for ever.
                if (request.priority == GatePriority.Play) engine.resolve(videoId, mode, skipLocal, request)
                else withTimeout(PlayerMachine.RESOLVE_TIMEOUT_MS) { engine.resolve(videoId, mode, skipLocal, request) }
            } catch (e: TimeoutCancellationException) { // the engine's own delay, not our cancellation
                Outcome.Fail(Failure("timeout", "engine", java.io.InterruptedIOException("engine timeout").apply { initCause(e) }))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Outcome.Fail(Failure("engine", e.message ?: e.javaClass.simpleName, e))
            }
        }
        return (result as? GateResult.Done)?.value
    }

    private fun Failure.classified() = classify(ErrorSignal(error = error, message = message))

    private inline fun guarded(kind: String, block: () -> Unit): Boolean = try {
        block()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onError(Failure(kind, e.message ?: e.javaClass.simpleName, e))
        false
    }

    private companion object {
        const val LOAD_POSITION_MS = 3_000L
    }
}
