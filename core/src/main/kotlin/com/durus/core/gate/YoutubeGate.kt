package com.durus.core.gate

import com.durus.core.util.Clock
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull

/** Where the gate survives a restart. [save] is called under a lock, from any thread: it must not block. */
interface GateStore {
    fun load(): GateState?
    fun save(state: GateState)

    class InMemory(private var state: GateState? = null) : GateStore {
        override fun load() = state
        override fun save(state: GateState) { this.state = state }
    }
}

sealed interface GateResult<out T> {
    data class Done<T>(val value: T) : GateResult<T>
    /** A newer P0 took the place. */
    data object Superseded : GateResult<Nothing>
}

/**
 * Two doors, two jobs:
 * - [admit] / [check]: EVERY HTTP request to YouTube (the OkHttp interceptor). The only place that counts and refuses,
 *   so a lesson that is already on the phone never needs the gate to be open.
 * - [run]: a whole piece of work. The video asked for starts at once and cancels the previous one; everything else
 *   waits for it, then goes one at a time, the most important first.
 */
class YoutubeGate(private val clock: Clock, private val store: GateStore = GateStore.InMemory()) {
    private val lock = Any()
    private var state = store.load() ?: GateState()

    // In memory only: after a restart the ids start where the player says, and must not be held against it.
    private var newest: GateTicket? = null
    private var refusedTicket: GateTicket? = null
    private var admitted: GateTicket? = null

    /** End of the pause after a refusal, or null when the gate is open. */
    val closedUntil: Long? get() = synchronized(lock) { state.closedUntil.takeIf { it > clock.now() } }

    fun admit(request: GateRequest): GateDecision = synchronized(lock) {
        val now = clock.now()
        val ticket = request.ticket
        var label = request
        if (request.priority == GatePriority.Play && ticket != null) {
            val last = newest
            if (last != null && ticket < last) return GateDecision.Denied(DenyReason.Superseded, now)
            newest = ticket
            if (ticket == refusedTicket) label = request.copy(tapped = false)
        }
        val (next, decision) = GateRules.admit(state, label, now)
        update(next)
        if (decision == GateDecision.Granted && request.priority == GatePriority.Play) admitted = ticket
        decision
    }

    fun check(request: GateRequest) {
        val decision = admit(request)
        if (decision is GateDecision.Denied) throw GateDeniedException(decision)
    }

    /** YouTube said "robot" or 429. Returns the end of the pause. */
    fun refused(ticket: GateTicket? = null): Long = synchronized(lock) {
        if (ticket != null) refusedTicket = ticket
        update(GateRules.refused(state, clock.now()))
        state.closedUntil
    }

    /** The streams of [ticket] arrived. Ignored when they came from the phone itself: that proves nothing. */
    fun succeeded(ticket: GateTicket) = synchronized(lock) {
        if (admitted == ticket) update(GateRules.succeeded(state, clock.now()))
    }

    private fun update(next: GateState) {
        if (next == state) return
        state = next
        store.save(next)
    }

    private class Playing(val work: Deferred<*>) { var superseded = false }
    private class Waiter(val priority: GatePriority) { val go = CompletableDeferred<Unit>() }

    private var playing: Playing? = null
    private var busy = false
    private val waiters = mutableListOf<Waiter>()

    suspend fun <T> run(priority: GatePriority, block: suspend () -> T): GateResult<T> =
        if (priority == GatePriority.Play) runPlay(block) else runInTurn(priority, block)

    private suspend fun <T> runPlay(block: suspend () -> T): GateResult<T> = coroutineScope {
        val work = async(start = CoroutineStart.LAZY) { block() }
        val mine = Playing(work)
        try {
            val old = synchronized(lock) { playing.also { playing = mine; it?.superseded = true } }
            if (old != null) {
                old.work.cancel()
                // One at a time, but a tap never waits long for old work that does not stop.
                withTimeoutOrNull(OLD_WORK_MS) { old.work.join() }
            }
            GateResult.Done(work.await())
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            if (synchronized(lock) { mine.superseded }) GateResult.Superseded else throw e
        } finally {
            work.cancel()
            synchronized(lock) { if (playing === mine) playing = null }
            pump()
        }
    }

    private suspend fun <T> runInTurn(priority: GatePriority, block: suspend () -> T): GateResult<T> {
        val me = Waiter(priority)
        synchronized(lock) { waiters += me }
        pump()
        try {
            me.go.await()
            return GateResult.Done(block())
        } finally {
            synchronized(lock) { if (!waiters.remove(me)) busy = false }
            pump()
        }
    }

    private fun pump() {
        val next = synchronized(lock) {
            if (playing != null || busy) return
            val first = waiters.minByOrNull { it.priority } ?: return // the oldest of the most important
            waiters.remove(first)
            busy = true
            first
        }
        next.go.complete(Unit)
    }

    private companion object {
        const val OLD_WORK_MS = 500L
    }
}
