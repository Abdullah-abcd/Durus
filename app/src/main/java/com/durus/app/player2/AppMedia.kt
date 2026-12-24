package com.durus.app.player2

import com.durus.core.media.AudioTrack
import com.durus.core.media.TrackPicker
import com.durus.core.media.VideoTrack
import com.durus.core.player.PlayableMedia

/** What an engine found: a description only, [MediaSources] makes the Media3 source from it. */
sealed interface AppMedia : PlayableMedia {
    /** Voices for the menu, the original first. */
    val voices: List<AudioTrack> get() = emptyList()
    /** Width and height of each quality, to limit the player to one of them. Empty when unknown. */
    val sizes: List<Size> get() = emptyList()
}

data class Size(val width: Int, val height: Int) {
    val quality: Int get() = minOf(width, height)
}

/** The usual case: one manifest with every quality, and the voice chosen when the player prepares it. */
data class AdaptiveMedia(
    val videoId: String,
    val video: List<VideoTrack>,
    val audio: List<AudioTrack>,
    override val durationMs: Long,
    override val expiresAtMs: Long?,
) : AppMedia {
    override val voices = TrackPicker.voices(audio)
    override val sizes = video.map { Size(it.width, it.height) }
    override val heights = video.map { it.quality }.distinct().sortedDescending()
    override val audioLangs = voices.mapNotNull { it.language }.distinct()
}

/** Old recordings (OTF): one manifest for the picture, one for the sound, a single quality. */
data class TwoManifests(
    val manifests: List<String>,
    override val durationMs: Long,
    override val expiresAtMs: Long?,
    override val heights: List<Int>,
    override val sizes: List<Size>,
) : AppMedia {
    override val audioLangs: List<String> get() = emptyList()
}

/** One address: a classic stream with sound and image together, or a list made by YouTube (live). */
data class OneAddress(
    val url: String,
    val kind: Kind,
    /** Second half of the cache key; null: not kept in the cache. */
    val key: String?,
    override val durationMs: Long,
    override val expiresAtMs: Long?,
    override val heights: List<Int> = emptyList(),
) : AppMedia {
    enum class Kind { File, Dash, Hls, LiveHls }
    override val audioLangs: List<String> get() = emptyList()
}

/** A lesson saved on the phone (sound only). */
data class LocalFile(val uri: String, override val durationMs: Long) : AppMedia {
    override val expiresAtMs: Long? get() = null
    override val heights: List<Int> get() = emptyList()
    override val audioLangs: List<String> get() = emptyList()
}

/** A part of [whole], the only one that can be heard: the player counts from its start and knows nothing of the rest. */
data class ExtractMedia(val whole: AppMedia, val startMs: Long, val endMs: Long) : AppMedia {
    override val durationMs: Long = endMs - startMs
    override val expiresAtMs: Long? get() = whole.expiresAtMs
    override val heights: List<Int> get() = whole.heights
    override val audioLangs: List<String> get() = whole.audioLangs
    override val voices: List<AudioTrack> get() = whole.voices
    override val sizes: List<Size> get() = whole.sizes
}
