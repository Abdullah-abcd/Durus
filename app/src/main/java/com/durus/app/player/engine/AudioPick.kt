package com.durus.app.player.engine

import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType

/**
 * Which sound to take, for listening and for downloads alike: the original voice. YouTube's automatic
 * dubbing (e.g. English) is never chosen unless asked: the lesson is in its scholar's own voice.
 */
object AudioPick {
    /** Lower is better. [language]: the one picked in the gear menu, null = original. */
    private fun voice(s: AudioStream, language: String?): Int =
        if (language != null) {
            if (s.audioLocale?.language == language && s.audioTrackType != AudioTrackType.ORIGINAL) 0 else 1
        } else when {
            s.audioTrackType == AudioTrackType.ORIGINAL -> 0
            s.audioTrackName?.contains("original", true) == true -> 0
            s.audioTrackType == null && s.audioLocale == null -> 1
            s.audioTrackType == null -> 2
            else -> 3
        }

    private fun notM4a(s: AudioStream) = if (s.format == MediaFormat.M4A) 0 else 1

    fun forListening(streams: List<AudioStream>, language: String?): AudioStream? =
        streams.sortedWith(compareBy<AudioStream> { voice(it, language) }.thenByDescending { it.averageBitrate }.thenBy(::notM4a)).firstOrNull()

    /** A file every player reads (m4a) matters more than a few kilobits, but less than the voice. */
    fun forDownload(streams: List<AudioStream>): AudioStream? =
        streams.sortedWith(compareBy<AudioStream> { voice(it, null) }.thenBy(::notM4a).thenByDescending { it.averageBitrate }).firstOrNull()
}
