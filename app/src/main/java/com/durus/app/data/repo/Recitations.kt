package com.durus.app.data.repo

import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import com.durus.app.data.islamic.Surahs
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One surah by one reciter: the same search for both interfaces. Not on the main thread. */
object Recitations {
    /** Null: he has none that says its name. Throws when YouTube does not answer. */
    fun find(row: CatalogRepository.Row, n: Int): Video? {
        // His recent videos first (already on the phone).
        val local = (row.videos + row.channels.flatMap { ch -> ch.id?.let { AppGraph.catalog.channelLatest(it, 400) }.orEmpty() }).distinctBy { it.id }.filter { !it.isShort && AppGraph.catalog.isRecitation(it) }
        Surahs.longest(local, n, { it.title }, { it.durationSec })?.let { return it }
        val found = AppGraph.newPipe.searchVideos("سورة " + Surahs.names[n - 1].first + " " + row.title, row.channels.mapNotNull { it.id }.toSet())
            .filter { AppGraph.catalog.isRecitation(Video(it.videoId, it.title, it.channelId, it.channelName, it.publishedAt, it.durationSec)) }
        return Surahs.longest(found, n, { it.title }, { it.durationSec })?.let { Video(it.videoId, it.title, it.channelId, it.channelName, it.publishedAt, it.durationSec) }
    }

    /** What follows the recitation of [list], by the same reciter; null: nothing (the last surah, another list, not found). */
    suspend fun after(list: QueueContext): QueueContext? = withContext(Dispatchers.IO) {
        val (n, reciter) = SurahChain.read(list.key) ?: return@withContext null
        val row = AppGraph.catalog.reciters.value.firstOrNull { it.title == reciter } ?: return@withContext null
        val channels = row.channels.mapNotNullTo(HashSet()) { it.id }
        val mine = AppGraph.downloads.downloads.value.filter {
            it.status == Download.Status.DONE && it.channelId in channels && AppGraph.catalog.isRecitation(Video(it.videoId, it.title, it.channelId, "", 0, 0))
        }
        val playing = list.current?.videoId
        val search: (suspend (Int) -> QueueItem?)? = if (!NetworkState.online.value) null else ({ m -> find(row, m)?.toQueueItem()?.takeIf { it.videoId != playing } })
        SurahChain.next(n, { m -> Surahs.longest(mine, m, { it.title }, { it.durationSec })?.toQueueItem()?.takeIf { it.videoId != playing } }, search)
            ?.let { (m, item) -> SurahChain.list(reciter, m, item) }
    }
}
