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
class NewPipeEngine : StreamEngine {
    override val name = "NewPipe"

    private val dashFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(true).setRnParameterEnabled(true)
    private val progressiveFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(false).setRnParameterEnabled(true)
    private val hlsFactory get() = YoutubeHttpDataSource.Factory()
        .setRangeParameterEnabled(false).setRnParameterEnabled(false)

    override fun resolve(videoId: String, mediaItem: MediaItem, attempt: Int): StreamEngine.Resolved {
        val safe = attempt >= 2
        // Subtitle list asked in parallel, so it does not slow the start of the video.
        val subtitleTracks = if (attempt == 0) java.util.concurrent.CompletableFuture.supplyAsync {
            com.durus.app.core.AppGraph.subtitles.tracks(videoId)
        } else null
        // A retry always asks YouTube again (links may have expired); otherwise reuse a prefetch.
        val info = (if (attempt == 0) cached(videoId) else null) ?: fetch(videoId)

        val live = info.streamType == StreamType.LIVE_STREAM || info.streamType == StreamType.AUDIO_LIVE_STREAM
        if (live && !info.hlsUrl.isNullOrEmpty()) {
            val item = mediaItem.buildUpon().setUri(info.hlsUrl).build()
            return StreamEngine.Resolved(HlsMediaSource.Factory(hlsFactory).createMediaSource(item), 0)
        }

        val sources = ArrayList<MediaSource>()
        // Safe mode: one classic stream with sound and image together, if YouTube offers it.
        if (safe) muxed(info)?.let { return it(mediaItem) }
        pickVideo(info.videoOnlyStreams, if (safe) 480 else MAX_HEIGHT, avcOnly = safe)?.let { v ->
            buildAdaptive(v, info, mediaItem)?.let { sources += it }
        }
        pickAudio(info.audioStreams)?.let { a ->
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
                return StreamEngine.Resolved(ProgressiveMediaSource.Factory(progressiveFactory).createMediaSource(item), info.duration)
            }
        }
        if (sources.isEmpty()) {
            // Recent live recordings sometimes only offer a DASH or HLS manifest.
            info.dashMpdUrl?.takeIf { it.isNotEmpty() }?.let { url ->
                val item = mediaItem.buildUpon().setUri(url).build()
                return StreamEngine.Resolved(DashMediaSource.Factory(dashFactory).createMediaSource(item), info.duration)
            }
            info.hlsUrl?.takeIf { it.isNotEmpty() }?.let { url ->
                val item = mediaItem.buildUpon().setUri(url).build()
                return StreamEngine.Resolved(HlsMediaSource.Factory(hlsFactory).createMediaSource(item), info.duration)
            }
            throw IllegalStateException("No playable stream for $videoId")
        }

        if (attempt == 0) {
            val own = runCatching { subtitleTracks?.get(6, java.util.concurrent.TimeUnit.SECONDS) }.getOrNull().orEmpty()
            sources += if (own.isNotEmpty()) ownSubtitleSources(own) else subtitleSources(info)
        }
        val source = if (sources.size == 1) sources[0]
        else MergingMediaSource(true, true, *sources.toTypedArray())
        return StreamEngine.Resolved(source, info.duration)
    }

    /**
     * Subtitle tracks: human-made ones first; automatic ones only for languages with no human track.
     * The user picks the language with the player's subtitle button (default: phone language).
     */
    /**
     * Subtitle tracks, labelled for the CC menu:
     *  - the original language (the one YouTube recognised in the speech), human track if there is one;
     *  - other human-made tracks;
     *  - French and English translations made by YouTube from the original track.
     */
    private fun subtitleSources(info: StreamInfo): List<MediaSource> {
        val usable = info.subtitles.filter { it.isUrl && (it.format == MediaFormat.VTT || it.format == MediaFormat.TTML) }
        if (usable.isEmpty()) return emptyList()
        fun lang(tag: String) = tag.take(2).lowercase()
        val spokenLang = usable.firstOrNull { it.isAutoGenerated }?.let { lang(it.languageTag) }
        val manual = usable.filter { !it.isAutoGenerated }
        val original = manual.firstOrNull { lang(it.languageTag) == spokenLang }
            ?: usable.firstOrNull { it.isAutoGenerated }
            ?: manual.first()
        val origLang = lang(original.languageTag)
        val tracks = ArrayList<Triple<String, String, String>>() // url, language, label
        tracks += Triple(original.content, origLang, "${displayName(origLang)} · original")
        manual.filter { it !== original && lang(it.languageTag) != origLang }.forEach {
            tracks += Triple(it.content, lang(it.languageTag), displayName(lang(it.languageTag)))
        }
        listOf("fr", "en").filter { t -> t != origLang && tracks.none { it.second == t } }.forEach { t ->
            tracks += Triple(withParam(original.content, "tlang", t), t, "${displayName(t)} · auto")
        }
        val vtt = original.format == MediaFormat.VTT
        val factory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent(com.durus.app.core.Http.USER_AGENT)
        return tracks.map { (url, language, label) ->
            val config = MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(url))
                .setMimeType(if (vtt) androidx.media3.common.MimeTypes.TEXT_VTT else androidx.media3.common.MimeTypes.APPLICATION_TTML)
                .setLanguage(language)
                .setLabel(label)
                .build()
            // A subtitle that fails to load must never stop the video.
            androidx.media3.exoplayer.source.SingleSampleMediaSource.Factory(factory)
                .setTreatLoadErrorsAsEndOfStream(true)
                .createMediaSource(config, androidx.media3.common.C.TIME_UNSET)
        }
    }

    /** Same labels as below, from the Android player's subtitle links (the ones that work). */
    private fun ownSubtitleSources(all: List<com.durus.app.data.source.SubtitleSource.Track>): List<MediaSource> {
        val src = com.durus.app.core.AppGraph.subtitles
        val original = src.original(all) ?: return emptyList()
        val tracks = ArrayList<Triple<String, String, String>>()
        tracks += Triple(original.vtt(), original.lang, "${displayName(original.lang)} · original")
        all.filter { !it.auto && it !== original && it.lang != original.lang }.distinctBy { it.lang }.forEach {
            tracks += Triple(it.vtt(), it.lang, displayName(it.lang))
        }
        listOf("fr", "en").filter { t -> t != original.lang && tracks.none { it.second == t } }.forEach { t ->
            tracks += Triple(original.vtt(t), t, "${displayName(t)} · auto")
        }
        val factory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent(com.durus.app.core.Http.USER_AGENT)
        return tracks.map { (url, language, label) ->
            val config = MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(url))
                .setMimeType(androidx.media3.common.MimeTypes.TEXT_VTT)
                .setLanguage(language)
                .setLabel(label)
                .build()
            androidx.media3.exoplayer.source.SingleSampleMediaSource.Factory(factory)
                .setTreatLoadErrorsAsEndOfStream(true)
                .createMediaSource(config, androidx.media3.common.C.TIME_UNSET)
        }
    }

    private fun displayName(lang: String): String =
        java.util.Locale(lang).getDisplayLanguage(java.util.Locale.getDefault()).replaceFirstChar { it.uppercase() }

    private fun withParam(url: String, key: String, value: String): String =
        url + (if ('?' in url) "&" else "?") + key + "=" + value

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
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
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
                ProgressiveMediaSource.Factory(progressiveFactory).createMediaSource(item.buildUpon().setUri(s.content).build()),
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
