package com.durus.app.player

import com.durus.app.data.model.QueueContext
import com.durus.core.player.ProgressPort
import com.durus.core.player.Sample
import com.durus.core.player.SavedPosition

/** Until the new database (lot B6): the places go in the old one, through its single writer. */
class LegacyProgress(
    private val write: (videoId: String, posMs: Long, durMs: Long, list: QueueContext?) -> Unit,
    /** Position and duration, once everything written before is on the disk. */
    private val read: suspend (videoId: String) -> Pair<Long, Long>?,
    /** The list the lesson belongs to, with its new place, for "Continue watching". */
    private val listOf: (Sample) -> QueueContext?,
) : ProgressPort {
    override fun save(sample: Sample) = write(sample.videoId, sample.posMs, sample.durMs, listOf(sample))

    override suspend fun load(videoId: String): SavedPosition? = read(videoId)?.let { (pos, dur) ->
        SavedPosition(pos.coerceAtLeast(0), done = dur > 0 && pos >= dur * SEEN)
    }

    companion object {
        /** The old database has no "finished": from there on, a lesson starts again at 0. */
        const val SEEN = 0.95
    }
}
