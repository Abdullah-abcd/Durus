package com.durus.app.update

import com.durus.app.core.NetworkState
import com.durus.core.util.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Looks for a new version until the server has really answered. At the start of the app the network is often not ready: one single
 * try then found nothing, and the banner did not come before the next start.
 */
object UpdateSearch {
    /** After a failure; the network that comes back shortens the wait. Then only the network that comes back starts another try. */
    private val WAITS = listOf(5_000L, 20_000L, 60_000L)
    /** Never more requests than this for one search. */
    const val TRIES = 8

    /** Null: the server answered, there is nothing new; or it never answered. */
    suspend fun find(look: suspend () -> Outcome<Updater.Update?> = Updater::look, returns: Flow<Int> = NetworkState.returns): Updater.Update? {
        for (n in 0 until TRIES) {
            val before = returns.first()
            val answer = look()
            if (answer is Outcome.Ok) return answer.value
            if (n == TRIES - 1) break
            val wait = WAITS.getOrNull(n)
            if (wait == null) returns.first { it != before } else withTimeoutOrNull(wait) { returns.first { it != before } }
        }
        return null
    }
}
