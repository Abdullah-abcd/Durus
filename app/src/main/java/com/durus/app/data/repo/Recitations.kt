package com.durus.app.data.repo

import com.durus.app.core.AppGraph
import com.durus.app.data.islamic.Surahs
import com.durus.app.data.model.Video

/** One surah by one reciter: the same search for both interfaces. Not on the main thread. */
object Recitations {
    /** Null: he has none that says its name. Throws when YouTube does not answer. */
    fun find(row: CatalogRepository.Row, n: Int): Video? {
        // His recent videos first (already on the phone).
        val local = (row.videos + row.channels.flatMap { ch -> ch.id?.let { AppGraph.catalog.channelLatest(it, 400) }.orEmpty() }).distinctBy { it.id }.filter { !it.isShort }
        Surahs.longest(local, n, { it.title }, { it.durationSec })?.let { return it }
        val found = AppGraph.newPipe.searchVideos("سورة " + Surahs.names[n - 1].first + " " + row.title, row.channels.mapNotNull { it.id }.toSet())
        return Surahs.longest(found, n, { it.title }, { it.durationSec })?.let { Video(it.videoId, it.title, it.channelId, it.channelName, it.publishedAt, it.durationSec) }
    }
}
