@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player.engine

import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.durus.app.player.core.LoadPatience
import java.util.concurrent.atomic.AtomicLong

/**
 * A cut of the network is not an error for the player: it keeps playing what it already has, waits, and
 * goes on by itself. It stays "loading" meanwhile, so Android keeps the service alive with the screen off.
 */
class PatientLoading(private val live: Boolean = false) : DefaultLoadErrorHandlingPolicy() {
    override fun getRetryDelayMsFor(info: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        val chain = generateSequence<Throwable>(info.exception) { it.cause }.take(8)
        val status = chain.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
        // A broken format is decided by the default rules, a refused link needs a new link at once.
        // (A live stream may miss a piece that comes a second later: those rules know it.)
        if (status == null && chain.none { it is HttpDataSource.HttpDataSourceException } || live && status != null)
            return if (info.errorCount > DEFAULT_MIN_LOADABLE_RETRY_COUNT) C.TIME_UNSET else super.getRetryDelayMsFor(info)
        return LoadPatience.delayMs(status, info.errorCount) ?: C.TIME_UNSET
    }

    // The delay above decides alone when to stop.
    override fun getMinimumLoadableRetryCount(dataType: Int) = Int.MAX_VALUE
}

/** Everything received for the videos, to tell a slow network from a dead one. */
object ReceivedBytes : TransferListener {
    private val total = AtomicLong()
    val count: Long get() = total.get()

    override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
    override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
    override fun onBytesTransferred(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean, bytes: Int) { total.addAndGet(bytes.toLong()) }
    override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
}
