package com.durus.app.ui.clips

/**
 * Rules that keep the Clips page and the player together, apart from the screen so they can be tested.
 * The page on screen decides; the list never flies over dozens of clips to join the player.
 */
object ClipFollow {
    enum class Move { STAY, SLIDE, JUMP }

    /** Page to open on: the clip already in the player when it is in the list, else where the user was. */
    fun openingPage(ids: List<String>, playerId: String?, lastId: String?): Int =
        ids.indexOf(playerId).takeIf { it >= 0 } ?: ids.indexOf(lastId).coerceAtLeast(0)

    /** The player holds another clip: slide only to the very next one, go straight to any other. */
    fun move(from: Int, to: Int): Move = when {
        to < 0 || to == from -> Move.STAY
        to == from + 1 -> Move.SLIDE
        else -> Move.JUMP
    }

    /** Where a clip starts again: where it was left, or its start when it was (almost) finished. */
    fun resumeAt(positionMs: Long, durationMs: Long): Long =
        if (durationMs > 0 && positionMs in 1 until (durationMs * 0.95).toLong()) positionMs else 0L

    /** What the player may go on to by itself: the list only with "next" chosen and someone looking. */
    fun <T> queue(all: List<T>, current: T?, autoNext: Boolean, onScreen: Boolean): List<T> =
        if (autoNext && onScreen) all else listOfNotNull(current)

    /** A fresh list that never moves the clip on screen, nor the ones before it. */
    fun <T> refreshed(current: List<T>, fresh: List<T>, onScreen: String?, id: (T) -> String): List<T> {
        val keep = current.take(current.indexOfFirst { id(it) == onScreen } + 1)
        val known = keep.mapTo(HashSet(), id)
        return keep + fresh.filter { id(it) !in known }
    }

    /** The clip still in the player goes first in a new list: the clips that follow are the best ones. */
    fun <T> firstOnTop(list: List<T>, playerId: String?, id: (T) -> String): List<T> {
        val i = list.indexOfFirst { id(it) == playerId }
        return if (i <= 0) list else listOf(list[i]) + list.filterIndexed { k, _ -> k != i }
    }
}
