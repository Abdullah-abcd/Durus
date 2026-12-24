package com.durus.app.player.core

/**
 * Notices a player that waits for data that no longer comes. "Slow" is not "stuck": as long as bytes
 * arrive, nothing is restarted. Repairs are spaced out more and more (30 s, 1 min, 2 min… 5 min).
 */
class StallWatch(private val limitMs: Long = 10_000, private val firstGapMs: Long = 30_000) {
    private var since = -1L
    private var lastBytes = -1L
    private var lastRepair = Long.MIN_VALUE / 2
    private var gap = firstGapMs

    /**
     * Called twice a second. [waiting]: the player should play but has no data. [bytes]: everything
     * received so far. True: reload now, at the same second.
     */
    fun tick(now: Long, waiting: Boolean, bytes: Long, online: Boolean): Boolean {
        // Without network there is nothing to gain by loading again; the wait counts from its return.
        if (!waiting || !online) { since = -1; return false }
        if (since < 0 || bytes != lastBytes) { since = now; lastBytes = bytes; return false }
        if (now - since < limitMs || now - lastRepair < gap) return false
        gap = if (now - lastRepair < 10 * 60_000L) (gap * 2).coerceAtMost(5 * 60_000L) else firstGapMs
        lastRepair = now
        since = -1
        return true
    }

    /** A new video: its waiting is counted from zero. */
    fun restart() { since = -1 }
}

/** How long the player itself waits between two tries of the same piece of video, during a cut. */
object LoadPatience {
    private const val MAX_ERRORS = 15 // about two minutes: then the links are asked again

    /** Null: stop trying this link. [errorCount] starts at 1. */
    fun delayMs(httpStatus: Int?, errorCount: Int): Long? = when {
        httpStatus != null && httpStatus != 408 && httpStatus !in 500..599 -> null
        errorCount > MAX_ERRORS -> null
        else -> (1_000L shl (errorCount - 1).coerceIn(0, 3))
    }
}
