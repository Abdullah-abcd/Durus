package com.durus.app.data.repo

import com.durus.app.data.legacy.LegacyImporter
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.userdb.PlayingList
import com.durus.app.data.userdb.ProgressWriter
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.schema.ListCtxRow
import com.durus.app.data.userdb.schema.PlanRow
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.app.data.userdb.schema.SignalRow
import com.durus.app.data.userdb.schema.VideoRefRow
import com.durus.core.player.Sample
import kotlinx.coroutines.runBlocking

/**
 * `user.db` with the words of today's screens (lists to continue, favourites…), until those screens leave (lot B9 and after).
 * Not on the main thread. Its functions that write are called by the queue of [LibraryRepository] alone.
 */
class UserLibrary(
    val db: UserDb,
    val progress: ProgressWriter,
    /** Id of a channel from its address, when the app knows it. */
    private val channelIdOf: (url: String) -> String?,
) {
    private val user = db.user()

    // ---- reading ----

    /** Video → part listened (0..1). */
    fun fractions(rows: List<ProgressRow> = user.progressNow()): Map<String, Float> =
        rows.filter { it.durationMs > 0 }.associate { it.videoId to (it.positionMs.toFloat() / it.durationMs).coerceIn(0f, 1f) }

    fun unfinished(limit: Int): List<QueueContext> = contexts(user.recentLists(limit, finishedToo = false))

    fun recent(limit: Int): List<QueueContext> = contexts(user.recentLists(limit, finishedToo = true))

    /**
     * [recent], each list on the lesson really watched last: here a list goes to its next lesson as soon as one is finished,
     * when the old database waited for that next lesson to start.
     */
    fun recentlyWatched(limit: Int): List<QueueContext> {
        val lists = recent(limit)
        val begun = lists.mapNotNull { it.current?.videoId }.distinct().chunked(500).flatMap(user::progressOf).mapTo(HashSet()) { it.videoId }
        return lists.map { if (it.index > 0 && it.current?.videoId !in begun) it.copy(index = it.index - 1) else it }
    }

    fun context(key: String): QueueContext? = user.list(key)?.let { contexts(listOf(it)).firstOrNull() }

    private fun contexts(lists: List<ListCtxRow>): List<QueueContext> {
        val videos = lists.map { it.ctxKey }.chunked(500).flatMap(user::listVideos).groupBy { it.ctxKey }
        val current = lists.mapNotNull { l -> videos[l.ctxKey]?.getOrNull(l.idx)?.videoId }.distinct().chunked(500).flatMap(user::progressOf).associateBy { it.videoId }
        return lists.mapNotNull { l ->
            val items = videos[l.ctxKey]?.map {
                QueueItem(it.videoId, it.title.orEmpty(), it.channelName.orEmpty(), (it.durationS ?: 0).toLong(), it.channelId.orEmpty(), it.publishedAt ?: 0)
            } ?: return@mapNotNull null
            val place = items.getOrNull(l.idx)?.let { current[it.videoId] }
            QueueContext(l.ctxKey, l.title, items, l.idx, place?.positionMs ?: 0, place?.durationMs ?: 0, l.updatedAt, l.finished)
        }
    }

    /**
     * [old]: the favourites of the old database. "Watch later" keeps a finished lesson until the person takes it away (the player
     * offers it), when the plan already counts it as done.
     */
    fun favorites(old: List<Favorite>): List<Favorite> {
        val oldLater = old.filter { it.kind == Favorite.Kind.WATCH_LATER }.associateBy { it.ref }
        val later = user.planNow().filter { it.state == "todo" || it.state == "done" && it.videoId in oldLater }
            .sortedByDescending { it.state == "todo" }.distinctBy { it.videoId }
            .map { p ->
                val ref = user.videoRef(p.videoId)
                Favorite.watchLater(QueueItem(p.videoId, ref?.title ?: oldLater[p.videoId]?.title.orEmpty(), ref?.channelName ?: oldLater[p.videoId]?.subtitle.orEmpty()))
                    .copy(addedAt = p.createdAt)
            }
        return (user.savedNow().mapNotNull(::favorite) + later).sortedByDescending { it.addedAt }
    }

    /** Null: a kind that today's screens do not know. */
    private fun favorite(s: SavedRow): Favorite? {
        val (kind, prefix, ref) = when (s.kind) {
            "video" -> Triple(Favorite.Kind.VIDEO, "v:", s.ref)
            "channel" -> Triple(Favorite.Kind.CHANNEL, "ch:", s.url ?: "https://www.youtube.com/channel/${s.ref}")
            "playlist" -> Triple(Favorite.Kind.PLAYLIST, "pl:", s.url ?: "https://www.youtube.com/playlist?list=${s.ref}")
            else -> return null
        }
        return Favorite(prefix + ref, kind, s.title.orEmpty(), s.subtitle.orEmpty(), s.image, ref, s.count, s.addedAt)
    }

    fun savedKey(f: Favorite): String = saved(f).key

    private fun saved(f: Favorite) =
        LegacyImporter.savedRow(f.kind.name, f.ref, f.addedAt, f.title, f.subtitle, f.thumbnail, f.count, channelIdOf)

    // ---- writing ----

    fun add(f: Favorite) = db.runInTransaction {
        if (f.kind == Favorite.Kind.VIDEO || f.kind == Favorite.Kind.WATCH_LATER)
            user.snap(listOf(VideoRefRow(f.ref, f.title, channelName = f.subtitle.ifBlank { null }, snapAt = f.addedAt)))
        if (f.kind != Favorite.Kind.WATCH_LATER) user.saveAll(listOf(saved(f)))
        else if (user.planNow().none { it.videoId == f.ref && it.state == "todo" }) user.insertPlan(PlanRow(videoId = f.ref, createdAt = f.addedAt))
    }

    fun remove(f: Favorite) {
        if (f.kind == Favorite.Kind.WATCH_LATER) user.changePlan { all -> all.map { if (it.videoId == f.ref && it.state == "todo") it.copy(state = "removed") else it } }
        else user.unsaveNow((user.savedNow().filter { favorite(it)?.key == f.key }.map { it.key } + savedKey(f)).distinct())
    }

    /** The list as it was given last: given again only when it changes, not at each place saved. */
    private var given: Triple<String, List<QueueItem>, Int>? = null

    fun save(sample: Sample, list: QueueContext?, lastPlayId: Long, speed: Float) {
        if (list != null) {
            val now = Triple(list.key, list.items, list.index)
            if (now != given) {
                val (kind, source) = LegacyImporter.listKind(list.key, channelIdOf)
                progress.saveList(PlayingList(list.key, kind, list.title, source), list.items.map { it.toRef(sample.at) }, list.index, lastPlayId, speed, sample.at)
                given = now
            }
        }
        progress.save(sample)
    }

    fun removeList(key: String) {
        runBlocking { progress.flush() }
        user.removeList(key)
        given = null
    }

    fun forget(videoId: String) {
        runBlocking { progress.flush() }
        user.recentLists(300, finishedToo = true).filter { user.videosOf(it.ctxKey) == listOf(videoId) }.forEach { user.removeList(it.ctxKey) }
        user.forgetSignals(videoId)
        given = null
    }

    fun signal(kind: String, item: QueueItem, at: Long) = db.runInTransaction {
        user.snap(listOf(item.toRef(at)))
        user.addSignals(listOf(SignalRow(item.videoId, kind, at)))
    }

    private fun QueueItem.toRef(at: Long) = VideoRefRow(
        videoId, title, channelId = channelId.ifBlank { null }, channelName = channelName.ifBlank { null },
        durationS = durationSec.takeIf { it > 0 }?.toInt(), publishedAt = publishedAt.takeIf { it > 0 }, snapAt = at,
    )
}
