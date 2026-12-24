package com.durus.core.media

import java.util.Locale

/**
 * One DASH manifest for a whole video: the player moves between the qualities by itself (§3.4). Each stream is a single
 * file read by byte ranges. The id of a Representation is its itag, which is the second half of the cache key
 * ("videoId/itag"): links change and expire, this does not.
 */
object DashManifestBuilder {
    /** [video] comes from [TrackPicker.pickVideo]; empty for sound alone. */
    fun build(video: List<VideoTrack>, audio: AudioTrack?, durationMs: Long): String {
        require(video.isNotEmpty() || audio != null) { "nothing to play" }
        require(durationMs > 0) { "a DASH manifest needs the duration" }
        (video + listOfNotNull(audio)).forEach { require(it.adaptive) { "itag ${it.itag} has no byte ranges" } }
        require(video.map { it.codec.substringBefore('.') to it.mime }.toSet().size <= 1) { "the qualities must share one codec" }
        require((video + listOfNotNull(audio)).map { it.itag }.toSet().size == video.size + (if (audio == null) 0 else 1)) { "the same itag twice" }

        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
            append("""<MPD xmlns="urn:mpeg:dash:schema:mpd:2011" profiles="urn:mpeg:dash:profile:isoff-on-demand:2011" type="static" """)
            append("""minBufferTime="PT1.500S" mediaPresentationDuration="${seconds(durationMs)}">""").append('\n')
            append("""<Period id="0" start="PT0S" duration="${seconds(durationMs)}">""").append('\n')
            if (video.isNotEmpty()) {
                append("""<AdaptationSet id="0" contentType="video" mimeType="${xml(video[0].mime)}" subsegmentAlignment="true" subsegmentStartsWithSAP="1">""").append('\n')
                video.sortedBy { it.bitrate }.forEach { v ->
                    representation(v, """ width="${v.width}" height="${v.height}"""" + (v.fps?.takeIf { it > 0 }?.let { """ frameRate="$it"""" } ?: ""), "")
                }
                append("</AdaptationSet>\n")
            }
            if (audio != null) {
                val lang = audio.language?.let { """ lang="${xml(it)}"""" } ?: ""
                append("""<AdaptationSet id="1" contentType="audio" mimeType="${xml(audio.mime)}"$lang subsegmentAlignment="true" subsegmentStartsWithSAP="1">""").append('\n')
                append("""<Role schemeIdUri="urn:mpeg:dash:role:2011" value="main"/>""").append('\n')
                representation(
                    audio, audio.sampleRate?.let { """ audioSamplingRate="$it"""" } ?: "",
                    audio.channels?.let { """<AudioChannelConfiguration schemeIdUri="urn:mpeg:dash:23003:3:audio_channel_configuration:2011" value="$it"/>""" + "\n" } ?: "",
                )
                append("</AdaptationSet>\n")
            }
            append("</Period>\n</MPD>\n")
        }
    }

    private fun StringBuilder.representation(t: Track, attributes: String, before: String) {
        append("""<Representation id="${t.itag}" codecs="${xml(t.codec)}" bandwidth="${t.bitrate}"$attributes>""").append('\n').append(before)
        append("<BaseURL>${xml(t.url)}</BaseURL>\n")
        append("""<SegmentBase indexRange="${t.index}"><Initialization range="${t.init}"/></SegmentBase>""").append('\n')
        append("</Representation>\n")
    }

    /** Always a dot, whatever the language of the phone. */
    private fun seconds(ms: Long) = String.format(Locale.ROOT, "PT%d.%03dS", ms / 1000, ms % 1000)

    private fun xml(s: String) = buildString(s.length) {
        for (c in s) when (c) {
            '&' -> append("&amp;"); '<' -> append("&lt;"); '>' -> append("&gt;"); '"' -> append("&quot;")
            else -> append(c)
        }
    }
}
