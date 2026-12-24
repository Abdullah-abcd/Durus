package com.durus.app.player.core

/** Where to start again, and which positions may be saved. The user's place is never lost by accident. */
object ResumePoint {
    /**
     * [inPlayer]: position of the player if it really holds this video, else null (e.g. a player that
     * Android destroyed and made again: it says 0). [known]: last position kept for this list.
     * Null = unknown: read the saved progress.
     */
    fun of(inPlayer: Long?, known: Long): Long? = inPlayer ?: known.takeIf { it > 0 }

    /** The saved progress, except that a lesson already watched to the end starts again. */
    fun fromSaved(positionMs: Long, durationMs: Long): Long =
        if (durationMs > 0 && positionMs < durationMs * 0.95) positionMs.coerceAtLeast(0) else 0L
}

/** Refuses to save a step back that nobody asked for. */
class PositionGuard {
    private var last = 0L
    private var backAllowed = false

    /** The user opened a video at [startMs]: that is the new reference. */
    fun opened(startMs: Long) { last = startMs; backAllowed = false }

    /** The user moved (bar, −15 s, replay): going back is wanted. */
    fun moved() { backAllowed = true }

    fun accept(positionMs: Long): Boolean {
        if (!backAllowed && positionMs < last - TOLERANCE_MS) return false
        last = positionMs; backAllowed = false
        return true
    }

    private companion object { const val TOLERANCE_MS = 3_000L }
}
