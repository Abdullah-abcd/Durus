package com.durus.app.player

import com.durus.app.data.model.QueueContext
import com.durus.app.data.repo.LibraryRepository
import com.durus.core.catalog.ExtractId
import com.durus.core.player.ProgressPort
import com.durus.core.player.Sample
import com.durus.core.player.SavedPosition

/** The places of the player go to [LibraryRepository], with the list of today's screens the lesson belongs to. */
class LibraryProgress(
    private val library: LibraryRepository,
    /** The list, with its new place, for "Continue watching"; null when there is none, or when it goes on with its next lesson. */
    private val listOf: (Sample) -> QueueContext?,
    /** Number of the playback, and speed. */
    private val session: () -> Pair<Long, Float>,
) : ProgressPort {
    override fun save(sample: Sample) {
        // The list goes on in every case. An extract is no lesson: it leaves neither a place nor « déjà vu », nor « à continuer ».
        val list = listOf(sample)
        if (ExtractId.of(sample.videoId) == null) session().let { (play, speed) -> library.save(sample, list, play, speed) }
    }
    override suspend fun load(videoId: String): SavedPosition? = if (ExtractId.of(videoId) == null) library.place(videoId) else null
}
