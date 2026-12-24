package com.durus.core.util

import kotlin.coroutines.cancellation.CancellationException

/** The result of something that can fail. No error is ever silent: the caller has to look at it. */
sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Fail(val cause: Failure) : Outcome<Nothing>
}

data class Failure(val kind: String, val message: String, val error: Throwable? = null)

/** Like `runCatching`, but a cancelled coroutine stays cancelled. */
inline fun <T> outcome(kind: String, block: () -> T): Outcome<T> = try {
    Outcome.Ok(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Outcome.Fail(Failure(kind, e.message ?: e.javaClass.simpleName, e))
}

fun <T> Outcome<T>.orNull(): T? = (this as? Outcome.Ok)?.value
