package com.durus.app.data.source

/**
 * A new list of channels replaces the old one only if it looks right: an empty or half list, published by
 * mistake, would empty the app of everybody. Then the old list stays.
 */
object WhitelistGuard {
    /** The list has had more than 300 channels since the start. */
    const val MIN_CHANNELS = 50
    private const val MIN_KEPT = 0.8

    /** [old], [new]: ids (or addresses) of the channels. */
    fun accepts(old: Collection<String>, new: Collection<String>): Boolean {
        val now = new.toHashSet()
        if (now.size < MIN_CHANNELS) return false
        val before = old.toHashSet()
        // Counted on the channels themselves: a list as long but of other channels is refused too.
        return before.count { it in now } >= before.size * MIN_KEPT
    }
}
