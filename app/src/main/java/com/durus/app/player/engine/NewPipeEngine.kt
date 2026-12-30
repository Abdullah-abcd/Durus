@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player.engine

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.DefaultDashChunkSource
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.services.youtube.dashmanifestcreators.YoutubeOtfDashManifestCreator
import org.schabi.newpipe.extractor.services.youtube.dashmanifestcreators.YoutubeProgressiveDashManifestCreator
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.ByteArrayInputStream

/**
 * Turns a YouTube video id into something ExoPlayer can play, without ads.
 * Same approach as NewPipe: separate video and audio streams, each wrapped in a DASH manifest.
 */
class NewPipeEngine(private val onWaiting: (Boolean) -> Unit) : StreamEngine {
    override val name = "NewPipe"

    /** Every source waits for the network to come back instead of failing (see [NetworkPatience]). */
    private fun patience() = com.durus.app.player.NetworkPatience(onWaiting)

    private val dashFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(true).setRnParameterEnabled(true)
    private val progressiveFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(false).setRnParameterEnabled(true)
    private val hlsFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(false).setRnParameterEnabled(false)

    override fun resolve(videoId: String, mediaItem: MediaItem, attempt: Int): StreamEngine.Resolved {
        val safe = attempt >= 2
        // A retry always asks YouTube again (links may have expired); otherwise reuse a prefetch.
        val info = (if (attempt == 0) cached(videoId) else null) ?: fetch(videoId)

        val live = info.streamType == StreamType.LIVE_STREAM || info.streamType == StreamType.AUDIO_LIVE_STREAM
        if (live && !info.hlsUrl.isNullOrEmpty()) {
            val item = mediaItem.buildUpon().setUri(info.hlsUrl).build()
            return StreamEngine.Resolved(HlsMediaSource.Factory(hlsFactory).setLoadErrorHandlingPolicy(patience()).createMediaSource(item), 0)
        }

        val sources = ArrayList<MediaSource>()
        // Safe mode: one classic stream with sound and image together, if YouTube offers it.
        if (safe) muxed(info)?.let { return it(mediaItem) }
        pickVideo(info.videoOnlyStreams, if (safe) 480 else maxHeight(), avcOnly = safe)?.let { v ->
            buildAdaptive(v, info, mediaItem)?.let { sources += it }
        }
        pickAudio(info.audioStreams, audioLanguage)?.let { a ->
            buildAdaptive(a, info, mediaItem)?.let { sources += it }
        }

        if (sources.size < 2) {
            // Fallback: classic stream with sound and image together.
            val muxed = info.videoStreams
                .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
                .filter { it.height <= MAX_HEIGHT }
                .maxByOrNull { it.height }
            if (muxed != null) {
                val item = mediaItem.buildUpon().setUri(muxed.content).build()
                return StreamEngine.Resolved(ProgressiveMediaSource.Factory(progressiveFactory).setLoadErrorHandlingPolicy(patience()).createMediaSource(item), info.duration)
            }
        }
        if (sources.isEmpty()) {
            // Recent live recordings sometimes only offer a DASH or HLS manifest.
            info.dashMpdUrl?.takeIf { it.isNotEmpty() }?.let { url ->
                val item = mediaItem.buildUpon().setUri(url).build()
                return StreamEngine.Resolved(DashMediaSource.Factory(dashFactory).setLoadErrorHandlingPolicy(patience()).createMediaSource(item), info.duration)
            }
            info.hlsUrl?.takeIf { it.isNotEmpty() }?.let { url ->
                val item = mediaItem.buildUpon().setUri(url).build()
                return StreamEngine.Resolved(HlsMediaSource.Factory(hlsFactory).setLoadErrorHandlingPolicy(patience()).createMediaSource(item), info.duration)
            }
            throw IllegalStateException("No playable stream for $videoId")
        }

        val source = if (sources.size == 1) sources[0]
        else MergingMediaSource(true, true, *sources.toTypedArray())
        return StreamEngine.Resolved(source, info.duration)
    }

    private fun buildAdaptive(stream: Stream, info: StreamInfo, mediaItem: MediaItem): MediaSource? {
        val itag = stream.itagItem ?: return null
        val manifest = when (stream.deliveryMethod) {
            DeliveryMethod.PROGRESSIVE_HTTP ->
                YoutubeProgressiveDashManifestCreator.fromProgressiveStreamingUrl(stream.content, itag, info.duration)
            DeliveryMethod.DASH ->
                YoutubeOtfDashManifestCreator.fromOtfStreamingUrl(stream.content, itag, info.duration)
            else -> return null
        }
        val parsed = DashManifestParser().parse(
            Uri.parse(stream.manifestUrl ?: ""),
            ByteArrayInputStream(manifest.toByteArray(Charsets.UTF_8))
        )
        val factory = dashFactory
        val item = mediaItem.buildUpon().setUri(stream.content).build()
        return DashMediaSource.Factory(DefaultDashChunkSource.Factory(factory), factory).setLoadErrorHandlingPolicy(patience())
            .createMediaSource(parsed, item)
    }

    private companion object {
        const val MAX_HEIGHT = 720
        const val CACHE_MS = 30 * 60 * 1000L
    }

    /** Recently fetched video details (YouTube links stay valid for a few hours). */
    private val cache = object : LinkedHashMap<String, Pair<Long, StreamInfo>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, StreamInfo>>?) = size > 20
    }

    private fun cached(videoId: String): StreamInfo? = synchronized(cache) {
        cache[videoId]?.takeIf { System.currentTimeMillis() - it.first < CACHE_MS }?.second
    }

    private fun fetch(videoId: String): StreamInfo {
        val info = com.durus.app.data.source.VideoDetails.read(videoId)
        synchronized(cache) { cache[videoId] = System.currentTimeMillis() to info }
        return info
    }

    override fun prefetch(videoId: String) {
        if (cached(videoId) == null) fetch(videoId)
    }

    /** Up to 720p, preferring codecs that every phone decodes in hardware. */
    private fun muxed(info: StreamInfo): ((MediaItem) -> StreamEngine.Resolved)? {
        val s = info.videoStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.height <= MAX_HEIGHT }
            .maxByOrNull { it.height } ?: return null
        return { item ->
            StreamEngine.Resolved(
                ProgressiveMediaSource.Factory(progressiveFactory).setLoadErrorHandlingPolicy(patience()).createMediaSource(item.buildUpon().setUri(s.content).build()),
                info.duration
            )
        }
    }

    private fun pickVideo(streams: List<VideoStream>, maxHeight: Int, avcOnly: Boolean): VideoStream? =
        streams.asSequence()
            .filter { it.isVideoOnly && it.itagItem != null }
            .filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP || it.deliveryMethod == DeliveryMethod.DASH }
            .filter { it.height in 1..maxHeight }
            .filter { !avcOnly || it.codec?.startsWith("avc1") == true }
            .sortedWith(compareByDescending<VideoStream> { it.height }.thenBy { codecRank(it.codec) })
            .firstOrNull()

    private fun codecRank(codec: String?): Int = when {
        codec == null -> 3
        codec.startsWith("avc1") -> 0
        codec.startsWith("vp9") || codec.startsWith("vp09") -> 1
        codec.startsWith("av01") -> 4
        else -> 2
    }

    class AudioChoice(val language: String?, val label: String, val original: Boolean)

    /** Audio language wanted (null = original). Set from the gear menu. */
    @Volatile var audioLanguage: String? = null

    /** Languages of the sound offered by YouTube for this video (original first). */
    fun audioChoices(videoId: String): List<AudioChoice> {
        val info = cached(videoId) ?: return emptyList()
        return info.audioStreams.filter { it.audioLocale != null || it.audioTrackType != null }
            .distinctBy { it.audioTrackId ?: it.audioLocale?.language }
            .map { s ->
                val original = s.audioTrackType == AudioTrackType.ORIGINAL ||
                    (s.audioTrackType == null && s.audioTrackName?.contains("original", true) == true)
                AudioChoice(if (original) null else s.audioLocale?.language,
                    s.audioTrackName ?: s.audioLocale?.getDisplayLanguage(java.util.Locale.getDefault()) ?: "?", original)
            }
            .sortedBy { if (it.original) 0 else 1 }
            .distinctBy { it.language }
    }

    /** Video heights available for this video (for the quality menu). */
    fun heights(videoId: String): List<Int> =
        cached(videoId)?.videoOnlyStreams?.map { it.height }?.filter { it in 144..1080 }?.distinct()?.sortedDescending().orEmpty()

    private fun maxHeight(): Int = com.durus.app.core.AppGraph.settings.current.maxQuality.takeIf { it > 0 } ?: MAX_HEIGHT

    /**
     * The original-language track (or the language picked in the gear menu), best quality, AAC preferred.
     * YouTube's automatic dubbing (e.g. English) is never chosen unless asked: the lesson is in its
     * scholar's own voice.
     */
    private fun pickAudio(streams: List<AudioStream>, language: String? = null): AudioStream? =
        streams.asSequence()
            .filter { it.itagItem != null }
            .filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP || it.deliveryMethod == DeliveryMethod.DASH }
            .sortedWith(
                compareBy<AudioStream> {
                    if (language != null) {
                        if (it.audioLocale?.language == language && it.audioTrackType != AudioTrackType.ORIGINAL) 0 else 1
                    } else when {
                        it.audioTrackType == AudioTrackType.ORIGINAL -> 0
                        it.audioTrackName?.contains("original", true) == true -> 0
                        it.audioTrackType == null && it.audioLocale == null -> 1
                        it.audioTrackType == null -> 2
                        else -> 3
                    }
                }.thenByDescending { it.averageBitrate }
                    .thenBy { if (it.format == MediaFormat.M4A) 0 else 1 }
            )
            .firstOrNull()
}
