package com.durus.app.data.repo

import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import com.durus.app.core.Problem
import com.durus.app.core.Telemetry
import com.durus.app.data.islamic.SurahPick
import com.durus.app.data.islamic.Surahs
import com.durus.app.data.islamic.SurahsKnown
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.model.Video
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One surah by one reciter: the same search for both interfaces. Not on the main thread. */
object Recitations {
    /** His name in Arabic: it is how his recitations are titled, and what YouTube finds. */
    private fun arabic(name: String) = AppGraph.scholars.get(name)?.nameAr?.trim()?.takeIf { it.isNotEmpty() }

    /** Whose voice a surah of this row must be; null: a row of several voices. */
    fun voice(row: String): String? = if (AppGraph.catalog.isGroup(row)) null else arabic(row) ?: row

    /** Every reciter's Arabic name: another one named in a title is another voice. */
    fun names(): List<String> = AppGraph.catalog.reciters.value.mapNotNull { arabic(it.title) }

    /** Without internet and not in the phone: nothing was looked for, so nothing is missing. */
    class Offline : java.io.IOException("offline")

    /** Without internet, only what [here] (the phone) has: never a search, so never a « not found » nor a report. */
    fun <T> fromPhoneOrSearch(offline: Boolean, here: () -> T?, search: () -> T?): T? = if (offline) here() ?: throw Offline() else search()

    /**
     * Null: none is surely the whole surah, by him. Throws [Offline], or when YouTube does not answer. A surah that was expected
     * and is not there is told to us.
     */
    fun find(row: CatalogRepository.Row, n: Int): Video? {
        val voice = voice(row.title)
        val all = names()
        fun pick(videos: List<Video>) = SurahPick.longest(videos.filter { AppGraph.catalog.isRecitation(it) }, n, voice, all, { it.title }, { it.channelName }, { it.durationSec })
        val ids = row.channels.mapNotNull { it.id }.toSet()
        fun saved() = pick(AppGraph.downloads.downloads.value.filter { it.status == Download.Status.DONE && it.channelId in ids }
            .map { Video(it.videoId, it.title, it.channelId, it.channelName, 0, it.durationSec) })
        return fromPhoneOrSearch(NetworkState.cut(), ::saved) search@{
            // His recent videos first (their list is already on the phone).
            val local = (row.videos + row.channels.flatMap { ch -> ch.id?.let { AppGraph.catalog.channelLatest(it, 400) }.orEmpty() }).distinctBy { it.id }.filter { !it.isShort }
            pick(local)?.let { return@search it }
            val surah = Surahs.names[n - 1].first
            val who = voice ?: row.title
            var results = 0
            var error: Throwable? = null
            for (query in listOf("سورة $surah $who", "$who سورة $surah كاملة")) {
                val found = when (val answer = outcome("surah_search") { AppGraph.newPipe.searchVideos(query, ids) }) {
                    is Outcome.Ok -> answer.value
                    is Outcome.Fail -> { error = answer.cause.error; emptyList() }
                }
                results += found.size
                pick(found.map { Video(it.videoId, it.title, it.channelId, it.channelName, it.publishedAt, it.durationSec) })?.let { return@search it }
            }
            // Where we never found it, a miss is not news.
            if (error != null || SurahsKnown.of(voice)?.contains(n) != false) Telemetry.problem("surah not found: $n, ${row.title}",
                error?.let { Problem.SearchFailed(it) } ?: Problem.NoSureVideo(results, ids.size))
            error?.let { throw it }
            null
        }
    }

    /** What follows the recitation of [list], by the same reciter; null: nothing (the last surah, another list, not found). */
    suspend fun after(list: QueueContext): QueueContext? = withContext(Dispatchers.IO) {
        val (n, reciter) = SurahChain.read(list.key) ?: return@withContext null
        val row = AppGraph.catalog.reciters.value.firstOrNull { it.title == reciter } ?: return@withContext null
        val channels = row.channels.mapNotNullTo(HashSet()) { it.id }
        val voice = voice(row.title)
        val all = names()
        val mine = AppGraph.downloads.downloads.value.filter {
            it.status == Download.Status.DONE && it.channelId in channels && AppGraph.catalog.isRecitation(Video(it.videoId, it.title, it.channelId, "", 0, 0))
        }
        val playing = list.current?.videoId
        val search: (suspend (Int) -> QueueItem?)? = if (!NetworkState.online.value) null else ({ m -> find(row, m)?.toQueueItem()?.takeIf { it.videoId != playing } })
        val known = SurahsKnown.of(voice)
        val next = SurahChain.next(n, { m -> SurahPick.longest(mine, m, voice, all, { it.title }, { it.channelName }, { it.durationSec })?.toQueueItem()?.takeIf { it.videoId != playing } }, search, known)
        // Before the end of the book and nothing follows: the recitation stops, and we want to know.
        if (next == null && search != null && (known?.any { it > n } ?: (n < Surahs.names.size))) Telemetry.problem("surah chain stopped: after $n, ${row.title}", Problem.NoFollowingSurah)
        next?.let { (m, item) -> SurahChain.list(reciter, m, item) }
    }
}
