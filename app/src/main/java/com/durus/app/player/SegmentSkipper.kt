package com.durus.app.player

import com.durus.app.data.model.Segment
import com.durus.app.data.source.SponsorBlockSource

/**
 * Skips marked parts of a video (SponsorBlock today; later our own "music" detection).
 * The player asks [skipTarget] a few times per second.
 */
class SegmentSkipper(private val sponsorBlock: SponsorBlockSource) {
    @Volatile private var videoId: String? = null
    @Volatile private var segments: List<Segment> = emptyList()

    /** Blocking: call from IO when a new video starts. */
    fun load(videoId: String, enabled: Boolean) {
        this.videoId = videoId
        segments = emptyList()
        if (!enabled) return
        val found = sponsorBlock.segments(videoId).filter { it.endMs - it.startMs >= 1_000 }
        if (this.videoId == videoId) segments = found
    }

    /** Where to jump if [positionMs] is inside a segment, else null. */
    fun skipTarget(videoId: String, positionMs: Long): Long? {
        if (videoId != this.videoId) return null
        return segments.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs - 500 }?.endMs
    }
}
