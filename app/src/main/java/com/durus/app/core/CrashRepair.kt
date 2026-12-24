package com.durus.app.core

/**
 * What to do when the app keeps closing just after it opens. One crash proves nothing: it may be the
 * video, the network, the phone. From the second in a row, what can be rebuilt is emptied and the
 * downloads wait for "retry". What the user did ("Continue", favorites, progress) is never touched.
 */
object CrashRepair {
    /** A crash counts only if it came within a minute of the last start. */
    fun quickCrashes(before: Int, lastStart: Long, crashAt: Long?): Int =
        if (crashAt != null && lastStart > 0 && crashAt - lastStart in 0..60_000) before + 1 else 0

    fun mustRepair(quickCrashes: Int) = quickCrashes >= 2
}
