package com.durus.app.player2

import com.durus.app.core.BoundedMap
import com.durus.app.data.source.VideoDetails
import com.durus.app.net.YoutubeCalls
import com.durus.app.net.YoutubeLabel
import com.durus.core.catalog.ExtractId
import com.durus.core.gate.GateRequest
import com.durus.core.media.AudioTrack
import com.durus.core.media.ByteRange
import com.durus.core.media.TrackPicker
import com.durus.core.media.VideoTrack
import com.durus.core.media.Voice
import com.durus.core.player.PlayableMedia
import com.durus.core.player.PlayerMachine
import com.durus.core.player.ResolveMode
import com.durus.core.player.StreamEngine
import com.durus.core.util.Clock
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.ItagItem
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import org.schabi.newpipe.extractor.services.youtube.dashmanifestcreators.YoutubeOtfDashManifestCreator
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamExtractor
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream

/** Asks YouTube for the streams of a video, without ads, with NewPipe Extractor. Two requests (G1). */
class NewPipeEngine(private val clock: Clock = Clock.System) : StreamEngine {
    /** What YouTube said about a video, kept until its links are about to expire (§3.4: no fixed delay). */
    private class Found(
        val video: List<VideoTrack>, val audio: List<AudioTrack>, val muxed: List<VideoStream>,
        val otfVideo: List<VideoStream>, val otfAudio: List<AudioStream>,
        val hls: String?, val dash: String?, val live: Boolean, val durationSec: Long, val expiresAtMs: Long?,
        val channelId: String, val title: String, val at: Long,
    )

    data class About(val channelId: String, val title: String, val durationSec: Long)

    private val cache = BoundedMap<String, Found>(30)

    override suspend fun resolve(videoId: String, mode: ResolveMode, skipLocal: Boolean, gate: GateRequest): Outcome<PlayableMedia> =
        outcome("newpipe") {
            // Safe and AudioOnly follow a failure: new links, like Fresh.
            val known = if (mode == ResolveMode.Normal) fresh(videoId) else null
            YoutubeCalls.cancellable(YoutubeLabel(gate, streamsOnly = true)) {
                val found = known ?: fetch(videoId)
                media(videoId, found, mode)
            }
        }

    /** The channel of a video nobody knows. Its streams are kept: playing it then asks nothing more. */
    suspend fun about(videoId: String, gate: GateRequest): Outcome<About> = outcome("newpipe") {
        val found = fresh(videoId) ?: YoutubeCalls.cancellable(YoutubeLabel(gate, streamsOnly = true)) { fetch(videoId) }
        About(found.channelId, found.title, found.durationSec)
    }

    /** "Reload": the links we know may be the problem. */
    fun forget(videoId: String) { cache.remove(videoId) }

    private fun fresh(videoId: String): Found? = cache[videoId]?.takeIf {
        clock.now() < (it.expiresAtMs?.minus(PlayerMachine.LINK_MARGIN_MS) ?: (it.at + UNKNOWN_LIFE_MS))
    }

    private fun fetch(videoId: String): Found {
        VideoDetails.trial(videoId)?.let { i -> return read(i).also { cache[videoId] = it } }
        val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$videoId")
        try {
            extractor.fetchPage()
            return read(extractor).also { cache[videoId] = it }
        } finally {
            // The version we made up must not serve the requests of the lists.
            if (YoutubeCalls.current?.madeUpVersion == true) YoutubeParsingHelper.resetClientVersion()
        }
    }

    private fun read(e: StreamExtractor) = found(
        e.videoOnlyStreams.orEmpty(), e.audioStreams.orEmpty(), e.videoStreams.orEmpty(), e.hlsUrl, e.dashMpdUrl,
        e.streamType, e.length, e.uploaderUrl, e.name,
    )

    /** The trial build's answer (see [VideoDetails.trial]). */
    private fun read(i: StreamInfo) = found(
        i.videoOnlyStreams.orEmpty(), i.audioStreams.orEmpty(), i.videoStreams.orEmpty(), i.hlsUrl, i.dashMpdUrl,
        i.streamType, i.duration, i.uploaderUrl.orEmpty(), i.name,
    )

    private fun found(
        videoOnly: List<VideoStream>, audio: List<AudioStream>, muxed: List<VideoStream>, hlsUrl: String?, dashUrl: String?,
        type: StreamType, length: Long, uploaderUrl: String, name: String,
    ): Found {
        val link = (videoOnly.asSequence() + audio + muxed).firstOrNull { it.isUrl }?.content ?: hlsUrl.orEmpty()
        return Found(
            video = videoOnly.filter { it.isPlainFile() }.mapNotNull(::track),
            audio = audio.filter { it.isPlainFile() }.mapNotNull(::track),
            muxed = muxed.filter { it.isPlainFile() },
            otfVideo = videoOnly.filter { it.deliveryMethod == DeliveryMethod.DASH && it.itagItem != null },
            otfAudio = audio.filter { it.deliveryMethod == DeliveryMethod.DASH && it.itagItem != null },
            hls = hlsUrl?.ifEmpty { null }, dash = dashUrl?.ifEmpty { null },
            live = type == StreamType.LIVE_STREAM || type == StreamType.AUDIO_LIVE_STREAM,
            durationSec = length.coerceAtLeast(0), expiresAtMs = expiry(link),
            channelId = uploaderUrl.substringAfter("/channel/", "").takeIf { it.startsWith("UC") }.orEmpty(),
            title = name, at = clock.now(),
        )
    }

    private fun media(videoId: String, f: Found, mode: ResolveMode): AppMedia {
        val durationMs = f.durationSec * 1000
        if (f.live && f.hls != null) return OneAddress(f.hls, OneAddress.Kind.LiveHls, null, 0, f.expiresAtMs)
        val safe = mode == ResolveMode.Safe
        val soundOnly = mode == ResolveMode.AudioOnly
        val sound = f.audio.filter { it.adaptive }

        // Safe: one classic stream with sound and image together, if YouTube offers it: the simplest thing to play.
        if (safe) classic(f, SAFE_QUALITY)?.let { return it }
        val picture = if (soundOnly) emptyList() else TrackPicker.pickVideo(f.video, if (safe) SAFE_QUALITY else BEST_QUALITY, h264Only = safe)
        if (sound.isNotEmpty() && (soundOnly || picture.isNotEmpty()) && durationMs > 0) {
            return AdaptiveMedia(videoId, picture, sound, durationMs, f.expiresAtMs)
        }
        otf(f, soundOnly, if (safe) SAFE_QUALITY else USUAL_QUALITY)?.let { return it }
        classic(f, USUAL_QUALITY)?.let { return it }
        // Recordings of a live that just ended offer only a list; sound alone is better than nothing.
        f.dash?.let { return OneAddress(it, OneAddress.Kind.Dash, null, durationMs, f.expiresAtMs) }
        f.hls?.let { return OneAddress(it, OneAddress.Kind.Hls, null, durationMs, f.expiresAtMs) }
        if (sound.isNotEmpty() && durationMs > 0) return AdaptiveMedia(videoId, emptyList(), sound, durationMs, f.expiresAtMs)
        error("No playable stream for $videoId")
    }

    private fun classic(f: Found, quality: Int): OneAddress? =
        f.muxed.filter { it.height <= quality }.maxByOrNull { it.height }?.let {
            OneAddress(it.content, OneAddress.Kind.File, "${it.itagItem?.id ?: it.id}", f.durationSec * 1000, f.expiresAtMs, listOf(it.height).filter { h -> h > 0 })
        }

    private fun otf(f: Found, soundOnly: Boolean, quality: Int): TwoManifests? {
        val sound = f.otfAudio.sortedWith(compareBy<AudioStream> { it.audioTrackType != AudioTrackType.ORIGINAL && it.audioTrackType != null }
            .thenByDescending { it.averageBitrate }).firstOrNull() ?: return null
        val picture = f.otfVideo.filter { it.height in 1..quality }
            .sortedWith(compareByDescending<VideoStream> { it.height }.thenBy { it.codec?.startsWith("avc1") != true }).firstOrNull()
        if (picture == null && !soundOnly) return null
        val streams = listOfNotNull(picture.takeIf { !soundOnly }, sound)
        val manifests = streams.map { YoutubeOtfDashManifestCreator.fromOtfStreamingUrl(it.content, it.itagItem!!, f.durationSec) }
        val shown = picture.takeIf { !soundOnly }
        return TwoManifests(manifests, f.durationSec * 1000, f.expiresAtMs, listOfNotNull(shown?.height), listOfNotNull(shown?.let { Size(it.width, it.height) }))
    }

    private fun Stream.isPlainFile() = isUrl && deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP

    private fun track(s: VideoStream): VideoTrack? = s.itagItem?.let { i ->
        VideoTrack(
            i.id, s.content, s.codec.orEmpty(), s.format?.mimeType ?: "video/mp4", i.bitrate, i.width, i.height,
            i.fps.takeIf { it > 0 }, range(i.initStart, i.initEnd), range(i.indexStart, i.indexEnd),
        )
    }

    private fun track(s: AudioStream): AudioTrack? = s.itagItem?.let { i ->
        AudioTrack(
            i.id, s.content, s.codec.orEmpty(), s.format?.mimeType ?: "audio/mp4", i.bitrate.takeIf { it > 0 } ?: (s.averageBitrate * 1000),
            i.sampleRate.takeIf { it > 0 }, i.audioChannels.takeIf { it > 0 }, s.audioLocale?.language,
            when (s.audioTrackType) {
                AudioTrackType.ORIGINAL -> Voice.ORIGINAL
                AudioTrackType.DUBBED -> Voice.DUBBED
                AudioTrackType.DESCRIPTIVE -> Voice.DESCRIPTIVE
                AudioTrackType.SECONDARY -> Voice.SECONDARY
                null -> null
            },
            s.audioTrackName, isEvened(i), range(i.initStart, i.initEnd), range(i.indexStart, i.indexEnd),
        )
    }

    private fun isEvened(i: ItagItem) = i.isDrc

    private fun range(first: Int, last: Int) = if (first >= 0 && last > first) ByteRange(first.toLong(), last.toLong()) else null

    companion object {
        const val USUAL_QUALITY = 720
        private const val BEST_QUALITY = 1080
        private const val SAFE_QUALITY = 480
        private const val UNKNOWN_LIFE_MS = 30 * 60_000L

        /** `expire=` (seconds) in a link, as a parameter or as a piece of the path. */
        fun expiry(url: String): Long? = Regex("[?&/]expire[=/](\\d{9,11})").find(url)?.groupValues?.get(1)?.toLong()?.times(1000)
    }
}

/** The lesson saved on the phone first (§3.4): needs neither network nor YouTube. */
class LocalFirstEngine(private val saved: suspend (videoId: String) -> LocalFile?, private val online: StreamEngine) : StreamEngine {
    override suspend fun resolve(videoId: String, mode: ResolveMode, skipLocal: Boolean, gate: GateRequest): Outcome<PlayableMedia> {
        val file = if (skipLocal) null else saved(videoId)
        return if (file != null) Outcome.Ok(file) else online.resolve(videoId, mode, skipLocal, gate)
    }
}

/** The extracts of the compilations: the streams of their lesson, of which only the piece can be heard. */
class ExtractEngine(private val lessons: StreamEngine) : StreamEngine {
    override suspend fun resolve(videoId: String, mode: ResolveMode, skipLocal: Boolean, gate: GateRequest): Outcome<PlayableMedia> {
        val extract = ExtractId.of(videoId) ?: return lessons.resolve(videoId, mode, skipLocal, gate)
        return when (val answer = lessons.resolve(extract.video, mode, skipLocal, gate)) {
            is Outcome.Ok -> Outcome.Ok(ExtractMedia(answer.value as AppMedia, extract.startSec * 1000L, extract.endSec * 1000L))
            is Outcome.Fail -> answer
        }
    }
}
