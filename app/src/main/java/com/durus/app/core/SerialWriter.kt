package com.durus.app.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Runs writes one at a time, in the order they were asked: an older "in progress" can never land after
 * a newer "finished". One that fails is reported and does not stop the next ones.
 */
class SerialWriter(scope: CoroutineScope, private val onError: (Throwable) -> Unit) {
    private val queue = Channel<() -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (work in queue) try { work() } catch (e: Throwable) { onError(e) }
        }
    }

    fun submit(work: () -> Unit) { queue.trySend(work) }

    /** Reads after every write asked before; null if the reading failed. */
    suspend fun <T> read(block: () -> T?): T? {
        val answer = CompletableDeferred<T?>()
        submit { try { answer.complete(block()) } catch (e: Throwable) { answer.complete(null); throw e } }
        return answer.await()
    }
}
