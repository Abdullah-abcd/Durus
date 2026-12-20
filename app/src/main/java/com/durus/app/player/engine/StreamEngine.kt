package com.durus.app.player.engine

import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.source.MediaSource

/**
 * Turns a YouTube video id into something ExoPlayer can play, without ads.
 * NewPipeEngine today; a self-updating yt-dlp engine can be added as automatic fallback.
 */
interface StreamEngine {
    val name: String

    class Resolved(val source: MediaSource, val durationSec: Long)

    /** Blocking network call: run it off the main thread. */
    /** attempt 0 = best quality, 1 = without subtitles, 2 = safe mode (simplest formats). */
    fun resolve(videoId: String, mediaItem: MediaItem, attempt: Int = 0): Resolved

    /** Prepares a video in advance (the next clip or episode), so it starts at once. */
    fun prefetch(videoId: String) {}
}

/** Tries each engine in order until one works. */
class FallbackEngine(private val engines: List<StreamEngine>) : StreamEngine {
    override val name = "fallback"

    override fun resolve(videoId: String, mediaItem: MediaItem, attempt: Int): StreamEngine.Resolved {
        var last: Exception? = null
        for (engine in engines) {
            try {
                return engine.resolve(videoId, mediaItem, attempt)
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IllegalStateException("No engine")
    }

    override fun prefetch(videoId: String) {
        engines.firstOrNull()?.let { runCatching { it.prefetch(videoId) } }
    }
}
