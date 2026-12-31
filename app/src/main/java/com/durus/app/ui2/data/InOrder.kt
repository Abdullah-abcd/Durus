package com.durus.app.ui2.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What a finger asks, done one after the other in the order of the touches: « Retirer » then « Garder » is never written the other way round. */
internal class InOrder(private val scope: CoroutineScope, private val on: CoroutineDispatcher) {
    private val turn = Mutex()

    /** The place in the line is taken now, on the thread of the touch; the work is always done on [on]. */
    fun add(block: suspend () -> Unit) {
        // A child, not withContext(on): that one stays on the thread of the touch when the scope already has this dispatcher.
        scope.launch(start = CoroutineStart.UNDISPATCHED) { turn.withLock { coroutineScope { launch(on) { block() } } } }
    }

    suspend fun <T> alone(block: suspend () -> T): T = turn.withLock { block() }
}
