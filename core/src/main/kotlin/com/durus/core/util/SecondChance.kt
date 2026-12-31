package com.durus.core.util

import kotlinx.coroutines.delay

/**
 * Does [work] on every item, then once more, after [waitMs], on those that failed. [work] returns what failed and deserves
 * another try. Returns what failed twice.
 */
suspend fun <T> secondChance(items: List<T>, waitMs: Long, work: suspend (List<T>) -> List<T>): List<T> {
    val failed = work(items)
    if (failed.isEmpty()) return failed
    delay(waitMs)
    return work(failed)
}
