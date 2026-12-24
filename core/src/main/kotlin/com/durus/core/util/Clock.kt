package com.durus.core.util

/** Time is always injected, so that tests run in virtual time. Milliseconds since 1970. */
fun interface Clock {
    fun now(): Long

    companion object {
        val System = Clock { java.lang.System.currentTimeMillis() }
    }
}
