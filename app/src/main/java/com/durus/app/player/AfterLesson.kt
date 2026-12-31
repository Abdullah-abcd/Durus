package com.durus.app.player

import com.durus.app.core.AppGraph
import com.durus.app.core.BoundedMap
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.player.Playback.UpNext
import com.durus.app.player.Playback.UpNextKind
import com.durus.core.util.Outcome
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

/**
 * What follows the last lesson of a list. A single lesson that belongs to a series steps into it: long series are what we want
 * people to finish. Otherwise, the best recommendation outside the list.
 */
class AfterLesson(
    /** The series of a video, at its NEXT episode; null inside: it has none. Fails when it could not look. */
    private val lookFor: suspend (QueueItem) -> Outcome<QueueContext?> = ::seriesOnYoutube,
) {
    /** Set by the player page: the recommended lessons, best first. */
    @Volatile var recommended: List<QueueItem> = emptyList()

    /** Grows when a series is found: the page shows what comes next. */
    val found = MutableStateFlow(0)

    private class Answer(val series: QueueContext?)
    private val known = BoundedMap<String, Answer>(100)

    fun best(except: Collection<String>): QueueItem? = recommended.firstOrNull { it.videoId !in except }

    /** Looks once for the series of [item]. No network: not remembered, we look again next time. */
    suspend fun series(item: QueueItem): QueueContext? {
        known[item.videoId]?.let { return it.series }
        val answer = lookFor(item)
        if (answer is Outcome.Ok) { known[item.videoId] = Answer(answer.value); found.value++ }
        return answer.orNull()
    }

    fun looked(item: QueueItem) = known.containsKey(item.videoId)

    /** What follows [list], whose last lesson is the current one. */
    suspend fun next(list: QueueContext): UpNext? {
        val item = list.current ?: return null
        val series = if (list.items.size == 1) series(item) else null
        val ctx = series ?: best(list.items.map { it.videoId })?.let(::single) ?: return null
        return UpNext(ctx, if (series != null) UpNextKind.SERIES else UpNextKind.RECOMMENDED, 0, item, alternative(ctx, item))
    }

    fun alternative(next: QueueContext, finished: QueueItem?) = best(next.items.map { it.videoId } + listOfNotNull(finished?.videoId))

    /** Without autoplay, or once it is cancelled: what was coming, and the best recommendation. */
    fun choices(next: UpNext?, finished: QueueItem): List<UpNext> {
        val rec = next?.alt ?: best(next?.ctx?.items?.map { it.videoId }.orEmpty() + finished.videoId)
        return listOfNotNull(next?.copy(secondsLeft = 0), rec?.let { UpNext(single(it), UpNextKind.RECOMMENDED, 0, finished) })
            .distinctBy { it.ctx.current?.videoId }
    }

    /** Shown under the video: what plays after it, and the other choice at the end. */
    fun planned(ctx: QueueContext): Pair<String?, String?> {
        val current = ctx.current ?: return null to null
        val series = known[current.videoId]?.series.takeIf { ctx.items.size == 1 }
        val next = if (ctx.index < ctx.items.lastIndex) ctx.items[ctx.index + 1].videoId else series?.current?.videoId
        val except = ctx.items.map { it.videoId } + listOfNotNull(next) + known[current.videoId]?.series?.items?.map { it.videoId }.orEmpty()
        val best = best(except)?.videoId
        return if (next != null) next to best else best to best(except + listOfNotNull(best))?.videoId
    }

    companion object {
        fun single(item: QueueItem) = QueueContext("v:${item.videoId}", item.title, listOf(item))

        private suspend fun seriesOnYoutube(item: QueueItem): Outcome<QueueContext?> = withContext(Dispatchers.IO) {
            outcome("series") {
                val channel = AppGraph.catalog.resolveChannel(item) ?: error("channel of ${item.videoId} unknown")
                val ref = AppGraph.catalog.findPlaylistOf(item, channel)
                val list = ref?.let { AppGraph.newPipe.playlist(it.url) }
                val i = list?.items?.indexOfFirst { it.videoId == item.videoId } ?: -1
                if (ref == null || list == null || i < 0 || i >= list.items.lastIndex) null
                else QueueContext("pl:${ref.url}", list.name.ifEmpty { ref.name }, list.items, i + 1)
            }
        }
    }
}
