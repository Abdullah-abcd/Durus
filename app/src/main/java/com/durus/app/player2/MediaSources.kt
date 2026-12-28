@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player2

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.DefaultDashChunkSource
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ClippingMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.durus.app.net.YoutubeHttpDataSource
import com.durus.core.catalog.ExtractId
import com.durus.core.media.DashManifestBuilder
import com.durus.core.media.TrackPicker
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/** From what an engine found to what Media3 plays: file on the phone, else disk cache, else network (§3.4). */
class MediaSources(
    private val context: Context, private val cache: Lazy<Cache>, private val bytes: ReceivedBytes,
    /** False: reads what the lessons left in the cache, adds nothing to it (the sentences of the cards). */
    private val keep: Boolean = true,
) {
    fun create(media: AppMedia, item: MediaItem, audioLang: String?): MediaSource = when (media) {
        is AdaptiveMedia -> {
            val sound = TrackPicker.pickAudio(media.audio, audioLang)
            val keys = (media.video + listOfNotNull(sound)).associate { it.url to cacheKey(media.videoId, it.key, it.url) }
            dash(DashManifestBuilder.build(media.video, sound, media.durationMs), item, cached(RANGES, keys))
        }
        is TwoManifests -> media.manifests.map { dash(it, item, network(RANGES)) }.let {
            if (it.size == 1) it[0] else MergingMediaSource(true, true, *it.toTypedArray())
        }
        is OneAddress -> {
            val at = item.buildUpon().setUri(media.url).build()
            when (media.kind) {
                OneAddress.Kind.File -> {
                    val videoId = ExtractId.videoOf(item.mediaId.substringAfter(':'))
                    val key = media.key?.let { mapOf(media.url to cacheKey(videoId, it, media.url)) }
                    ProgressiveMediaSource.Factory(if (key != null) cached(PLAIN, key) else network(PLAIN))
                        .setLoadErrorHandlingPolicy(PatientLoading()).createMediaSource(at)
                }
                OneAddress.Kind.Dash -> DashMediaSource.Factory(network(RANGES)).setLoadErrorHandlingPolicy(PatientLoading()).createMediaSource(at)
                OneAddress.Kind.Hls, OneAddress.Kind.LiveHls -> HlsMediaSource.Factory(network(LIST))
                    .setLoadErrorHandlingPolicy(PatientLoading(live = true)).createMediaSource(at)
            }
        }
        is ExtractMedia -> ClippingMediaSource.Builder(create(media.whole, item, audioLang)).setStartPositionMs(media.startMs).setEndPositionMs(media.endMs).build()
        is LocalFile -> ProgressiveMediaSource.Factory(counted(DefaultDataSource.Factory(context)))
            .createMediaSource(item.buildUpon().setUri(media.uri).build())
    }

    private fun dash(manifest: String, item: MediaItem, data: DataSource.Factory): MediaSource =
        DashMediaSource.Factory(DefaultDashChunkSource.Factory(data), data)
            .setLoadErrorHandlingPolicy(PatientLoading())
            .createMediaSource(DashManifestParser().parse(Uri.EMPTY, manifest.byteInputStream()), item.buildUpon().setUri(MANIFEST).build())

    private class Style(val rangeInAddress: Boolean, val requestNumber: Boolean)

    private fun network(style: Style): DataSource.Factory = counted(youtube(style))

    private fun youtube(style: Style) = YoutubeHttpDataSource.Factory()
        .setConnectTimeoutMs(CONNECT_MS).setReadTimeoutMs(READ_MS)
        .setRangeParameterEnabled(style.rangeInAddress).setRnParameterEnabled(style.requestNumber)

    /** [keys]: link → name of its bytes in the cache. Made on a loading thread: opening the cache reads the disk. */
    private fun cached(style: Style, keys: Map<String, String>): DataSource.Factory {
        val factory by lazy {
            CacheDataSource.Factory().setCache(cache.value).setUpstreamDataSourceFactory(youtube(style))
                .setCacheKeyFactory { spec -> keys[spec.uri.toString()] ?: spec.key ?: spec.uri.toString() }
                // A full or damaged disk must never stop the lesson.
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                .apply { if (!keep) setCacheWriteDataSinkFactory(null) }
        }
        return counted { factory.createDataSource() }
    }

    private fun counted(factory: DataSource.Factory) =
        DataSource.Factory { factory.createDataSource().apply { addTransferListener(bytes) } }

    companion object {
        /**
         * Never loaded: the manifest is given. But Media3 reads an empty address as a file on the phone, and then keeps only
         * one second ahead before it loads again: the first cut of the network stops the lesson.
         */
        private val MANIFEST by lazy { Uri.parse("https://manifest.invalid/") }
        private const val CONNECT_MS = 8_000
        private const val READ_MS = 15_000
        private val RANGES = Style(rangeInAddress = true, requestNumber = true)
        private val PLAIN = Style(rangeInAddress = false, requestNumber = true)
        private val LIST = Style(rangeInAddress = false, requestNumber = false)
        private const val CACHE_BYTES = 300L * 1024 * 1024

        /**
         * "videoId/itag", never the address, which expires. YouTube sometimes makes a file again under the same itag
         * (`lmt=` changes): its bytes must not be mixed with the old ones.
         */
        fun cacheKey(videoId: String, track: String, url: String): String {
            val made = Regex("[?&/]lmt[=/](\\d+)").find(url)?.groupValues?.get(1)
            return "$videoId/$track" + (made?.let { "@$it" } ?: "")
        }

        fun diskCache(context: Context): Lazy<Cache> = lazy {
            SimpleCache(File(context.cacheDir, "media"), LeastRecentlyUsedCacheEvictor(CACHE_BYTES), StandaloneDatabaseProvider(context))
        }
    }
}

/** Everything read for the videos, from the network, the cache or a file: tells a slow start from a dead one. */
class ReceivedBytes : TransferListener {
    private val total = AtomicLong()
    val count: Long get() = total.get()

    override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
    override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
    override fun onBytesTransferred(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean, bytes: Int) { total.addAndGet(bytes.toLong()) }
    override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
}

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
        return delayMs(status, info.errorCount) ?: C.TIME_UNSET
    }

    // The delay above decides alone when to stop.
    override fun getMinimumLoadableRetryCount(dataType: Int) = Int.MAX_VALUE

    companion object {
        private const val MAX_ERRORS = 15 // a server in trouble: about two minutes, then the links are asked again
        private const val MAX_CUT_ERRORS = 225 // no connection: half an hour, the lesson waits where it is (lock screen too)

        /** Null: stop trying this link. [errorCount] starts at 1. */
        fun delayMs(httpStatus: Int?, errorCount: Int): Long? = when {
            httpStatus != null && httpStatus != 408 && httpStatus !in 500..599 -> null
            errorCount > (if (httpStatus == null) MAX_CUT_ERRORS else MAX_ERRORS) -> null
            else -> (1_000L shl (errorCount - 1).coerceIn(0, 3))
        }
    }
}
