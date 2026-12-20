@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player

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
import org.schabi.newpipe.extractor.ServiceList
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
object StreamResolver {
    const val MAX_HEIGHT = 720

    private val dashFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(true).setRnParameterEnabled(true)
    private val progressiveFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(false).setRnParameterEnabled(true)
    private val hlsFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(false).setRnParameterEnabled(false)

    class Resolved(val source: MediaSource, val durationSec: Long)

    /** Blocking network call: run it off the main thread. */
    fun resolve(videoId: String, audioOnly: Boolean, mediaItem: MediaItem): Resolved {
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")

        val live = info.streamType == StreamType.LIVE_STREAM || info.streamType == StreamType.AUDIO_LIVE_STREAM
        if (live && !info.hlsUrl.isNullOrEmpty()) {
            val item = mediaItem.buildUpon().setUri(info.hlsUrl).build()
            return Resolved(HlsMediaSource.Factory(hlsFactory).createMediaSource(item), 0)
        }

        val sources = ArrayList<MediaSource>()
        if (!audioOnly) pickVideo(info.videoOnlyStreams)?.let { v ->
            buildAdaptive(v, info, mediaItem)?.let { sources += it }
        }
        pickAudio(info.audioStreams)?.let { a ->
            buildAdaptive(a, info, mediaItem)?.let { sources += it }
        }

        if (sources.isEmpty() || (!audioOnly && sources.size == 1)) {
            // Fallback: classic stream with sound and image together.
            val muxed = info.videoStreams
                .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
                .filter { it.height <= MAX_HEIGHT }
                .maxByOrNull { it.height }
            if (muxed != null) {
                val item = mediaItem.buildUpon().setUri(muxed.content).build()
                return Resolved(ProgressiveMediaSource.Factory(progressiveFactory).createMediaSource(item), info.duration)
            }
        }
        if (sources.isEmpty()) throw IllegalStateException("No playable stream for $videoId")

        val source = if (sources.size == 1) sources[0]
        else MergingMediaSource(true, true, *sources.toTypedArray())
        return Resolved(source, info.duration)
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
        return DashMediaSource.Factory(DefaultDashChunkSource.Factory(factory), factory)
            .createMediaSource(parsed, item)
    }

    /** Up to 720p, preferring codecs that every phone decodes in hardware. */
    private fun pickVideo(streams: List<VideoStream>): VideoStream? =
        streams.asSequence()
            .filter { it.isVideoOnly && it.itagItem != null }
            .filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP || it.deliveryMethod == DeliveryMethod.DASH }
            .filter { it.height in 1..MAX_HEIGHT }
            .sortedWith(compareByDescending<VideoStream> { it.height }.thenBy { codecRank(it.codec) })
            .firstOrNull()

    private fun codecRank(codec: String?): Int = when {
        codec == null -> 3
        codec.startsWith("avc1") -> 0
        codec.startsWith("vp9") || codec.startsWith("vp09") -> 1
        codec.startsWith("av01") -> 4
        else -> 2
    }

    /** The original-language track, best quality, AAC preferred. */
    private fun pickAudio(streams: List<AudioStream>): AudioStream? =
        streams.asSequence()
            .filter { it.itagItem != null }
            .filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP || it.deliveryMethod == DeliveryMethod.DASH }
            .sortedWith(
                compareBy<AudioStream> {
                    when (it.audioTrackType) {
                        AudioTrackType.ORIGINAL, null -> 0
                        else -> 1
                    }
                }.thenByDescending { it.averageBitrate }
                    .thenBy { if (it.format == MediaFormat.M4A) 0 else 1 }
            )
            .firstOrNull()
}
