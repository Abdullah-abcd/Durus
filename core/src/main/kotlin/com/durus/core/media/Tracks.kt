package com.durus.core.media

/** First and last byte, both included. */
data class ByteRange(val first: Long, val last: Long) {
    override fun toString() = "$first-$last"
}

/** One stream as the engine describes it. Without [init] and [index] it cannot go in an adaptive manifest. */
sealed interface Track {
    val itag: Int
    val url: String
    /** RFC 6381, such as "avc1.4d401f" or "mp4a.40.2". */
    val codec: String
    /** Container, such as "video/mp4" or "audio/webm". */
    val mime: String
    /** Bits per second. */
    val bitrate: Int
    val init: ByteRange?
    val index: ByteRange?

    /**
     * Second half of the cache key ("videoId/key"): the itag, except where YouTube gives several sounds under one itag
     * (dubbed voice, volume evened out). Without that, the bytes of two voices would be mixed in the cache.
     */
    val key: String get() = "$itag"

    val adaptive: Boolean get() = init != null && index != null && url.isNotEmpty() && codec.isNotEmpty() && bitrate > 0
}

data class VideoTrack(
    override val itag: Int, override val url: String, override val codec: String, override val mime: String, override val bitrate: Int,
    val width: Int, val height: Int, val fps: Int? = null,
    override val init: ByteRange? = null, override val index: ByteRange? = null,
) : Track {
    /** What people call "720p": the short side, also for an upright video. */
    val quality: Int get() = minOf(width, height).takeIf { it > 0 } ?: height
}

enum class Voice { ORIGINAL, DUBBED, DESCRIPTIVE, SECONDARY }

data class AudioTrack(
    override val itag: Int, override val url: String, override val codec: String, override val mime: String, override val bitrate: Int,
    val sampleRate: Int? = null, val channels: Int? = null,
    /** Language of the sound ("ar"), null when YouTube says nothing. */
    val language: String? = null,
    /** Null when YouTube says nothing. */
    val voice: Voice? = null,
    /** Name given by YouTube, such as "Arabic original". */
    val name: String? = null,
    /** Volume evened out by YouTube: never preferred to the plain sound. */
    val evened: Boolean = false,
    override val init: ByteRange? = null, override val index: ByteRange? = null,
) : Track {
    val original: Boolean get() = voice == Voice.ORIGINAL || voice == null && name?.contains("original", ignoreCase = true) == true

    override val key: String
        get() = buildString {
            append(itag)
            if (!original && voice != null) append('-').append(language?.lowercase() ?: "x").append('-').append(voice.name.lowercase())
            else if (!original && language != null) append('-').append(language.lowercase())
            if (evened) append("-evened")
        }
}

/** Which streams to take. The same choice serves listening and downloads. */
object TrackPicker {
    private const val MAX_RUNGS = 5
    private const val LOWEST = 144

    private fun family(codec: String): Int = when {
        codec.startsWith("avc1") || codec.startsWith("avc3") -> 0 // H.264: every phone decodes it in hardware
        codec.startsWith("vp9") || codec.startsWith("vp09") -> 1
        codec.startsWith("av01") -> 3
        else -> 2
    }

    /**
     * The qualities among which the player will move by itself, lowest first: one codec only, H.264 if there is any,
     * at most [maxQuality] ("480" for 480p). When all are above, the lowest is kept rather than no image.
     */
    fun pickVideo(tracks: List<VideoTrack>, maxQuality: Int, h264Only: Boolean = false): List<VideoTrack> {
        val usable = tracks.filter { it.adaptive && it.quality > 0 && (!h264Only || family(it.codec) == 0) }
        val best = usable.minOfOrNull { family(it.codec) } ?: return emptyList()
        val rungs = usable.filter { family(it.codec) == best && it.mime == usable.first { t -> family(t.codec) == best }.mime }
            .groupBy { it.quality }.toSortedMap().values
            // The same quality twice: 30 images per second are enough for a lesson.
            .map { same -> same.minWith(compareBy<VideoTrack> { (it.fps ?: 30) > 30 }.thenByDescending { it.bitrate }.thenBy { it.itag }) }
        val allowed = rungs.filter { it.quality <= maxQuality }.ifEmpty { rungs.take(1) }
        return allowed.filter { it.quality >= LOWEST }.ifEmpty { allowed }.takeLast(MAX_RUNGS)
    }

    /**
     * The voice of the scholar himself. A dubbed voice is taken only when [language] asks for it, or when there is
     * nothing else. AAC first, which every player and every phone reads, then the best sound.
     */
    fun pickAudio(tracks: List<AudioTrack>, language: String? = null): AudioTrack? = tracks.filter { it.url.isNotEmpty() }.minWithOrNull(
        compareBy<AudioTrack> { voice(it, language) }
            .thenBy { !it.adaptive }
            .thenBy { it.evened }
            .thenBy { !it.codec.startsWith("mp4a") }
            .thenByDescending { it.bitrate }
            .thenBy { it.itag },
    )

    /** Lower is better. A language that does not exist falls back on the original voice. */
    private fun voice(t: AudioTrack, language: String?): Int {
        val usual = when {
            t.original -> 1
            t.voice == null && t.language == null -> 2
            t.voice == null -> 3
            t.voice == Voice.DUBBED -> 4
            else -> 5
        }
        val asked = language != null && t.language != null && t.voice != Voice.DESCRIPTIVE && base(t.language) == base(language)
        return if (asked) 0 else usual
    }

    private fun base(language: String) = language.lowercase().substringBefore('-').substringBefore('_')

    /** Voices offered for the menu, the original first; one entry for each language. */
    fun voices(tracks: List<AudioTrack>): List<AudioTrack> = tracks.filter { it.voice != Voice.DESCRIPTIVE && (it.language != null || it.voice != null) }
        .sortedBy { !it.original }.distinctBy { it.language?.let(::base) }
}
