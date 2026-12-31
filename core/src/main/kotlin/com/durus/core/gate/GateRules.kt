package com.durus.core.gate

import java.io.IOException
import kotlinx.serialization.Serializable

/*
 * The only door to YouTube (docs/refonte/ARCHITECTURE.md §3.6). Pure rules; the thread-safe door is [YoutubeGate].
 *
 * Where the architecture contradicts itself or is silent, the choice that is safest for the user:
 * - "P0: always" against "global cap of 60 per hour": a P0 following a tap always passes. An automatic P0 (next
 *   lesson, retry) passes until P0 ALONE used 60 in the hour: background work can never starve the player, and a
 *   retry loop cannot run away. P0 counts in the global cap, so it closes P1..P3 first.
 * - "one attempt per tap" after a refusal: the tap is worth one attempt until YouTube refuses THAT attempt; one
 *   attempt may be several HTTP requests, they share a [GateTicket].
 * - A refusal during a pause starts the same pause again, without going up a step: tapping five times in a minute must
 *   not cost an hour. The step goes up only for a refusal after the pause is over; a P0 success goes back to 15 min.
 * - The phone's clock may jump: what is dated in the future is forgotten, and a pause never lasts more than 60 min.
 */

enum class GatePriority { Play, Aux, Preload, Background }

/** One attempt to get the streams of one playback. */
data class GateTicket(val playId: Long, val attempt: Int) : Comparable<GateTicket> {
    override fun compareTo(other: GateTicket) = compareValuesBy(this, other, { it.playId }, { it.attempt })
}

/** The label every request to YouTube carries. [tapped] and [ticket] only matter for [GatePriority.Play]. */
data class GateRequest(val priority: GatePriority, val ticket: GateTicket? = null, val tapped: Boolean = false)

sealed interface GateDecision {
    data object Granted : GateDecision
    data class Denied(val why: DenyReason, val retryAt: Long) : GateDecision
}

enum class DenyReason {
    /** YouTube refused this phone a short while ago. */
    Closed,
    Budget,
    /** The person asked for another video since. */
    Superseded,
}

/** Thrown inside an HTTP call, hence an IOException. */
class GateDeniedException(val denied: GateDecision.Denied) : IOException("YouTube gate: ${denied.why}")

@Serializable
data class Grant(val at: Long, val priority: GatePriority)

/** Kept on disk. [step] = index in [GateRules.PAUSES] of the last pause, -1 when the last P0 worked. */
@Serializable
data class GateState(val grants: List<Grant> = emptyList(), val closedUntil: Long = 0, val step: Int = -1)

object GateRules {
    const val MINUTE = 60_000L
    const val HOUR = 60 * MINUTE
    const val GLOBAL_PER_HOUR = 60
    val PAUSES = listOf(15 * MINUTE, 30 * MINUTE, 60 * MINUTE)

    data class Budget(val count: Int, val windowMs: Long)

    fun budget(priority: GatePriority): Budget = when (priority) {
        GatePriority.Play -> Budget(GLOBAL_PER_HOUR, HOUR) // automatic requests only
        GatePriority.Aux -> Budget(6, MINUTE)
        GatePriority.Preload -> Budget(10, 10 * MINUTE)
        GatePriority.Background -> Budget(30, HOUR)
    }

    fun normalize(state: GateState, now: Long): GateState = state.copy(
        grants = state.grants.filter { it.at <= now && now - it.at < HOUR },
        closedUntil = if (state.closedUntil > now) minOf(state.closedUntil, now + PAUSES.last()) else 0,
        step = state.step.coerceIn(-1, PAUSES.lastIndex),
    )

    /** One HTTP request. A granted one is counted in the returned state. */
    fun admit(state: GateState, request: GateRequest, now: Long): Pair<GateState, GateDecision> {
        val s = normalize(state, now)
        val decision = decide(s, request, now)
        return if (decision == GateDecision.Granted) s.copy(grants = s.grants + Grant(now, request.priority)) to decision
        else s to decision
    }

    private fun decide(s: GateState, request: GateRequest, now: Long): GateDecision {
        val play = request.priority == GatePriority.Play
        if (play && request.tapped) return GateDecision.Granted
        if (s.closedUntil > now) return GateDecision.Denied(DenyReason.Closed, s.closedUntil)
        val own = budget(request.priority)
        val freeAt = maxOf(
            freeAt(s.grants.filter { it.priority == request.priority }, own, now),
            if (play) now else freeAt(s.grants, Budget(GLOBAL_PER_HOUR, HOUR), now),
        )
        return if (freeAt <= now) GateDecision.Granted else GateDecision.Denied(DenyReason.Budget, freeAt)
    }

    /** When one more request fits in [budget]: now, or when enough of the old ones leave the window. */
    private fun freeAt(grants: List<Grant>, budget: Budget, now: Long): Long {
        val inside = grants.map { it.at }.filter { now - it < budget.windowMs }.sorted()
        return if (inside.size < budget.count) now else inside[inside.size - budget.count] + budget.windowMs
    }

    fun refused(state: GateState, now: Long): GateState {
        val s = normalize(state, now)
        val step = if (s.closedUntil > now) s.step.coerceAtLeast(0) else minOf(s.step + 1, PAUSES.lastIndex)
        return s.copy(step = step, closedUntil = maxOf(s.closedUntil, now + PAUSES[step]))
    }

    /** A P0 worked. A pause in progress still runs to its end: only the next one is short again. */
    fun succeeded(state: GateState, now: Long): GateState =
        normalize(state, now).let { if (it.closedUntil > now) it.copy(step = 0) else it.copy(step = -1) }
}
