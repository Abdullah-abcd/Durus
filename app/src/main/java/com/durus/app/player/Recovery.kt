@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.DataSourceException
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy

/** After a network cut: what to try again, how often, and when to stop. No Android here (unit tests). */
object Recovery {
    /** Longest cut waited for. After that the screen shows "Retry" (and nothing starts again in the middle of the night). */
    const val GIVE_UP_MS = 30 * 60_000L
    private const val LONGEST_DELAY_MS = 5_000L

    /** True when the network failed, false when a server answered "no" or the video itself is the problem. */
    fun isNetwork(error: Throwable?): Boolean {
        val chain = generateSequence(error) { it.cause }.take(10).toList()
        if (chain.any { it is HttpDataSource.InvalidResponseCodeException }) return false
        return chain.any {
            it is java.net.UnknownHostException || it is java.net.SocketException || it is java.net.SocketTimeoutException ||
                it is javax.net.ssl.SSLException || it is DataSourceException && (
                it.reason == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    it.reason == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT)
        }
    }

    /** Wait before try number [failures] + 1 of a request cut by the network; null = give up. */
    fun delayMs(failures: Int, sinceMs: Long): Long? =
        if (sinceMs >= GIVE_UP_MS) null else (failures * 1_000L).coerceIn(1_000L, LONGEST_DELAY_MS)
}

/**
 * Media3's own way to survive a cut: network errors are never fatal, the player stays "buffering" at the
 * same second. So Android keeps the service and the phone awake with the screen off, and pause still works.
 * Other errors keep Media3's rule: 3 more tries, then the player reports the error.
 */
class NetworkPatience(private val onWaiting: (Boolean) -> Unit) : DefaultLoadErrorHandlingPolicy(Int.MAX_VALUE) {
    /** Request -> time of its first network error. Used on the playback thread only. */
    private val since = HashMap<Long, Long>()

    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        if (!Recovery.isNetwork(loadErrorInfo.exception))
            return if (loadErrorInfo.errorCount > DEFAULT_MIN_LOADABLE_RETRY_COUNT) C.TIME_UNSET else super.getRetryDelayMsFor(loadErrorInfo)
        val now = SystemClock.elapsedRealtime()
        val first = since.getOrPut(loadErrorInfo.loadEventInfo.loadTaskId) { now }
        val delay = Recovery.delayMs(loadErrorInfo.errorCount, now - first) ?: return C.TIME_UNSET
        onWaiting(true)
        return delay
    }

    /** Loaded, cancelled or given up. */
    override fun onLoadTaskConcluded(loadTaskId: Long) {
        since.remove(loadTaskId)
        onWaiting(false)
    }
}
