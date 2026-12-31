package com.durus.app.data.legacy

import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.userdb.UserBundle
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.UserMerger
import com.durus.app.data.userdb.schema.*
import com.durus.app.data.userdb.transaction
import com.durus.core.progress.JournalType
import com.durus.core.progress.dayOf
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.io.File
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** [rows]: lines taken this time. [problems]: what could not be read, for a report; the old file still has it. */
data class ImportReport(val rows: Int, val lists: Int, val problems: List<String>)

/**
 * Takes over the database of the app before the rebuild (§4.5), without ever writing in it.
 *
 * - Everything goes into `user.db` in one transaction: cut in the middle, nothing is written and it starts again.
 * - Run it at each start: the first time takes everything, the next ones only what the old screens (or an older version of
 *   the app, after a rollback) wrote since. Nothing is taken twice, nothing already here goes back.
 */
class LegacyImporter(
    private val old: File,
    private val db: UserDb,
    private val settings: SettingsStore,
    private val clock: Clock,
    /** Is the file at this content:// or file:// address still there? */
    private val fileExists: (String) -> Boolean,
    private val temp: File,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** For the tests: called inside the transaction. */
    private val inTransaction: (String) -> Unit = {},
) {
    /** Ok(null): there is no old database. */
    suspend fun run(): Outcome<ImportReport?> = withContext(io) {
        outcome("legacy_import") {
            if (!old.exists() || old.length() == 0L) return@outcome null
            val last = db.user().importState(SOURCE)
            val since = last?.seenUntil
            val read = LegacyFile.read(old, temp) { Reader(it, since).read() }
            // Looked at before the transaction: a slow memory card must not hold the database.
            val downloads = read.downloads.map { if (it.state == "done" && !exists(it)) it.copy(state = "missing") else it }
            db.transaction {
                UserMerger(db).merge(read.bundle)
                inTransaction("merged")
                mergeDownloads(downloads, since)
                db.user().putImportState(ImportStateRow(SOURCE, clock.now(), (last?.rows ?: 0) + read.fresh, maxOf(since ?: 0, read.newest)))
                inTransaction("end")
            }
            settings.importOnce(SOURCE, read.settings)
            ImportReport(read.fresh, read.bundle.lists.size, read.problems)
        }
    }

    /** All of them each time: a download can have ended, or its memory card can have come back, since the last run. */
    private fun mergeDownloads(downloads: List<DownloadRow>, since: Long?) {
        for (d in downloads) {
            val here = db.user().download(d.videoId)
            when {
                // Already looked at and not here: removed since.
                here == null -> if (since == null || d.addedAt > since) db.user().addDownloads(listOf(d))
                here.state != "done" && d.state == "done" && here.audioItag == null ->
                    db.user().addOrReplaceDownload(d)
            }
        }
    }

    private fun exists(d: DownloadRow): Boolean = d.legacyPath?.let(fileExists) ?: false

    private class Result(val bundle: UserBundle, val downloads: List<DownloadRow>, val settings: Map<String, String>, val newest: Long, val fresh: Int, val problems: List<String>)

    private class OldList(val row: ListCtxRow, val items: List<VideoRefRow>, val index: Int, val positionMs: Long, val durationMs: Long) {
        val current get() = items.getOrNull(index)
    }

    private inner class Reader(private val file: LegacyFile, private val since: Long?) {
        private val now = clock.now()
        /** The first time, a line without a date is taken too. */
        private fun isNew(date: Long) = since == null || date > since

        fun read(): Result {
            val channelIds = HashMap<String, String>() // address → id
            file.rows("channels", listOf("url", "id")) { l -> l.text("url")?.let { url -> l.text("id")?.takeIf(::isChannelId)?.let { channelIds[url] = it } } }

            val progress = file.rows("progress", listOf("video_id", "position", "duration", "updated")) { l ->
                l.text("video_id")?.takeIf { it.isNotBlank() }?.let { id ->
                    val (pos, dur) = l.long("position").coerceAtLeast(0) to l.long("duration").coerceAtLeast(0)
                    val at = l.long("updated")
                    val done = dur > 0 && pos * 10 >= dur * 9
                    ProgressRow(id, pos, dur, done, at.takeIf { done }, at, at)
                }
            }.associateByTo(LinkedHashMap()) { it.videoId }

            val lists = file.rows("contexts", listOf("key", "title", "items", "idx", "position", "duration", "updated", "finished"), big = "items") { readList(it, channelIds) }
            val fromLists = HashSet<String>()
            for (list in lists.sortedBy { it.row.updatedAt }) if (isNew(list.row.updatedAt)) list.current?.let { v ->
                // Two places were kept for one video: the newest wins. A list at 0 was only opened.
                val known = progress[v.videoId]
                val newer = known == null || list.row.updatedAt > known.updatedAt
                val duration = list.durationMs.takeIf { it > 0 } ?: known?.durationMs?.takeIf { it > 0 } ?: ((v.durationS ?: 0) * 1000L)
                val done = list.row.finished || duration > 0 && list.positionMs * 10 >= duration * 9
                if (known == null && list.positionMs <= 0 && !done) return@let
                val at = list.row.updatedAt
                progress[v.videoId] = ProgressRow(
                    v.videoId,
                    if (newer && list.positionMs > 0) list.positionMs else known?.positionMs ?: list.positionMs,
                    duration,
                    done || known?.done == true,
                    known?.doneAt ?: at.takeIf { done },
                    minOf(known?.startedAt ?: at, at), maxOf(known?.updatedAt ?: at, at),
                )
                fromLists += v.videoId
            }

            val favorites = file.rows("favorites", listOf("key", "kind", "title", "subtitle", "thumbnail", "ref", "count", "added"), read = ::Favorite)
            val downloads = file.rows("downloads", DOWNLOAD_COLUMNS, read = ::OldDownload).filter { it.row.videoId.isNotBlank() }
            val kv = HashMap<String, String>()
            file.rows("kv", listOf("k", "v")) { l -> l.text("k")?.let { k -> if (!isCache(k)) l.text("v")?.let { kv[k] = it } } }

            val signals = readSignals(kv["signals"])
            val saved = favorites.filter { it.kind != "WATCH_LATER" }.map { it.toSaved(channelIds) }
            val plan = favorites.filter { it.kind == "WATCH_LATER" }.sortedBy { it.added }.mapNotNull { f ->
                f.videoId?.let { PlanRow(videoId = it, createdAt = f.added) }
            }

            val newest = (progress.values.map { it.updatedAt } + lists.map { it.row.updatedAt } + favorites.map { it.added } + downloads.map { it.row.addedAt })
                .filter { it <= now }.maxOrNull() ?: 0

            val newProgress = progress.values.filter { isNew(it.updatedAt) || it.videoId in fromLists }
            val newLists = lists.filter { isNew(it.row.updatedAt) }
            val newSaved = saved.filter { isNew(it.addedAt) }
            val newPlan = plan.filter { isNew(it.createdAt) }
            // Clips scrolled past have no date: only the first time.
            val seenClips = if (since == null) kv["clips_seen"].orEmpty().split(',').filter { it.isNotBlank() }.map { SignalRow(it, "skipped", now) } else emptyList()

            val touched = HashSet<String>()
            newProgress.mapTo(touched) { it.videoId }
            newPlan.mapTo(touched) { it.videoId }
            newSaved.filter { it.kind == "video" }.mapTo(touched) { it.ref }
            downloads.mapTo(touched) { it.row.videoId }
            signals.mapTo(touched) { it.first.videoId }
            val known = file.rows("videos", listOf("id", "title", "channel_id", "channel_name", "published", "duration")) { l ->
                l.text("id")?.takeIf { it in touched }?.let {
                    ref(it, l.text("title"), l.text("channel_id"), l.text("channel_name"), l.long("duration"), l.long("published"))
                }
            }
            // The least complete first: `snap` only fills what is missing.
            val refs = merged(signals.map { it.second } + favorites.mapNotNull { it.toRef() }.filter { it.videoId in touched } +
                downloads.map { it.ref } + newLists.flatMap { it.items } + known)

            return Result(
                UserBundle(
                    videos = refs,
                    progress = newProgress,
                    journal = readJournal(kv) + newProgress.filter { it.done && (it.doneAt ?: 0) > 0 }.map {
                        JournalRow(dayOf(it.doneAt!!, zone).toString(), JournalType.LESSON_DONE.code, it.videoId, 0, it.doneAt)
                    },
                    lists = newLists.map { it.row.copy(idx = it.index) },
                    items = newLists.flatMap { l -> l.items.mapIndexed { i, v -> ListItemRow(l.row.ctxKey, i, v.videoId) } },
                    plan = newPlan, saved = newSaved, signals = signals.map { it.first } + seenClips,
                ),
                downloads.map { it.row },
                kv.filterKeys(::isSetting),
                newest,
                newProgress.size + newLists.size + newSaved.size + newPlan.size + downloads.count { isNew(it.row.addedAt) },
                file.problems,
            )
        }

        private fun readList(l: LegacyFile.Line, channelIds: Map<String, String>): OldList? {
            val key = l.text("key")?.takeIf { it.isNotBlank() } ?: return null
            val title = l.text("title").orEmpty()
            val wanted = l.long("idx").toInt()
            val duration = l.long("duration").coerceAtLeast(0)
            val all = readItems(key, title, l.text("items").orEmpty(), duration)
            // A damaged line of the list goes; the place stays on the same video.
            val items = all.filterNotNull()
            val index = all.take(wanted.coerceIn(0, all.size)).count { it != null }.coerceIn(0, maxOf(items.lastIndex, 0))
            val (kind, source) = listKind(key, channelIds::get)
            return OldList(
                ListCtxRow(key, kind, title, source, index, l.long("finished") == 1L, l.long("updated")),
                items, index, l.long("position").coerceAtLeast(0), duration,
            )
        }

        private fun readItems(key: String, title: String, json: String, durationMs: Long): List<VideoRefRow?> {
            val array = try { JSONArray(json) } catch (e: JSONException) { null }
            if (array != null) {
                val items = (0 until array.length()).map { i ->
                    val o = array.optJSONObject(i)
                    o?.optString("v")?.takeIf { it.isNotBlank() }?.let { ref(it, o.optString("t"), o.optString("ci"), o.optString("c"), o.optLong("d"), o.optLong("p")) }
                }
                if (items.any { it == null }) file.problems += "contexts $key: ${items.count { it == null }} damaged items"
                if (items.any { it != null }) return items
            }
            file.problems += "contexts $key: damaged list"
            val ids = ITEM_ID.findAll(json).map { it.groupValues[1] }.toList().ifEmpty { listOfNotNull(key.removePrefix("v:").takeIf { key.startsWith("v:") }) }
            return ids.map { ref(it, title.takeIf { ids.size == 1 }, null, null, if (ids.size == 1) durationMs / 1000 else 0, 0) }
        }

        /** "share" and "clip" (a clip watched to 80 %), with the picture of the video. */
        private fun readSignals(json: String?): List<Pair<SignalRow, VideoRefRow>> {
            if (json == null) return emptyList()
            val array = try { JSONArray(json) } catch (e: JSONException) { file.problems += "signals: damaged"; return emptyList() }
            return (0 until array.length()).mapNotNull { array.optJSONObject(it) }.mapNotNull { o: JSONObject ->
                val id = o.optString("id").ifBlank { return@mapNotNull null }
                val kind = when (val k = o.optString("k")) { "share" -> "shared"; "clip" -> "watched"; else -> k.ifBlank { "opened" } }
                SignalRow(id, kind, o.optLong("at")) to ref(id, o.optString("t"), o.optString("ci"), o.optString("c"), 0, 0)
            }
        }

        /** Seconds listened per day: the videos were not noted. */
        private fun readJournal(kv: Map<String, String>): List<JournalRow> = kv.filterKeys { it.startsWith(DAY) }.mapNotNull { (k, v) ->
            val day = k.removePrefix(DAY).takeIf { DATE.matches(it) }
            val seconds = v.toIntOrNull()
            if (day == null || seconds == null) { file.problems += "$k: $v"; null }
            else {
                // Listened since the rebuild: ProgressWriter has noted it, lesson by lesson.
                val before = seconds - (kv[COUNTED + day]?.toIntOrNull() ?: 0)
                val at = java.time.LocalDate.parse(day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
                if (before <= 0 && kv[COUNTED + day] != null) null else JournalRow(day, JournalType.LISTEN.code, LISTENED_BEFORE, before.coerceAtLeast(0), at)
            }
        }.sortedBy { it.day }

        private fun merged(refs: List<VideoRefRow>) = refs.groupBy { it.videoId }.map { (_, same) ->
            same.reduce { a, b ->
                a.copy(
                    title = b.title.ifBlank { a.title }, channelId = b.channelId ?: a.channelId, channelName = b.channelName ?: a.channelName,
                    durationS = b.durationS ?: a.durationS, publishedAt = b.publishedAt ?: a.publishedAt,
                )
            }
        }

        fun ref(id: String, title: String?, channelId: String?, channel: String?, durationSec: Long, published: Long) = VideoRefRow(
            id, title.orEmpty(), channelId = channelId?.takeIf { it.isNotBlank() }, channelName = channel?.takeIf { it.isNotBlank() },
            durationS = durationSec.takeIf { it > 0 }?.toInt(), publishedAt = published.takeIf { it > 0 }, snapAt = now,
        )

        private inner class Favorite(l: LegacyFile.Line) {
            val key = l.text("key").orEmpty()
            val kind = l.text("kind").orEmpty()
            val title = l.text("title").orEmpty()
            val subtitle = l.text("subtitle").orEmpty()
            val image = l.text("thumbnail")
            val ref = l.text("ref")?.takeIf { it.isNotBlank() } ?: key.substringAfter(':')
            val count = l.long("count")
            val added = l.long("added")
            val videoId = ref.takeIf { (kind == "VIDEO" || kind == "WATCH_LATER") && it.isNotBlank() }

            fun toRef() = videoId?.let { ref(it, title, null, subtitle, 0, 0) }

            fun toSaved(channelIds: Map<String, String>) = savedRow(kind, ref, added, title, subtitle, image, count, channelIds::get)
        }

        private inner class OldDownload(l: LegacyFile.Line) {
            private val duration = l.long("duration")
            val row = DownloadRow(
                videoId = l.text("video_id").orEmpty(),
                bytesTotal = l.long("total"), bytesDone = l.long("done"),
                state = downloadState(l.text("status")),
                failCount = l.long("size").toInt(), // the old app kept the number of failures in this column
                legacyPath = l.text("audio"), legacyThumb = l.text("thumb"), legacySubs = l.text("subs"),
                collection = l.text("collection"), collectionTitle = l.text("collection_title"), collectionPos = l.long("position").toInt(),
                addedAt = l.long("added"),
            )
            val ref = ref(row.videoId, l.text("title"), l.text("channel_id"), l.text("channel_name"), duration, l.long("published"))
        }
    }

    companion object {
        const val SOURCE = "durus.db"
        /** `journal.ref` of the time listened before the rebuild. */
        const val LISTENED_BEFORE = "before"

        private const val DAY = "act:"
        /** "counted:2026-12-24": the part of "act:2026-12-24" that is also in the journal, lesson by lesson. */
        const val COUNTED = "counted:"
        private val DATE = Regex("\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])")
        private val ITEM_ID = Regex("\"v\"\\s*:\\s*\"([A-Za-z0-9_-]{11})\"")
        private val DOWNLOAD_COLUMNS = listOf(
            "video_id", "title", "channel_id", "channel_name", "duration", "published", "audio", "thumb", "subs", "size", "done", "total", "status",
            "added", "collection", "collection_title", "position",
        )

        /** Only there to go faster, or about the old catalogue: made again by itself. Everything else is kept, even unknown. */
        private val CACHES = listOf("plof:", "plcheck:", "plinfo:", "plsize:", "recq:", "recpl:", "hub:", "hubpl:", "booksearch:", "rss:", "shorts:", "cat:")
        private val MARKERS = setOf("subs_client", "subs_diag_day", "short_dates", "update_notified")
        internal fun isCache(key: String) = key in MARKERS || CACHES.any(key::startsWith)

        /** A choice or a marker of the person: neither a cache, nor what has its own table in `user.db`. */
        internal fun isSetting(key: String) = !isCache(key) && !key.startsWith(DAY) && !key.startsWith(COUNTED) && key != "signals" && key != "clips_seen"

        /** The kind and the source of a list, from the name the old screens give it. */
        internal fun listKind(key: String, channelIdOf: (String) -> String?): Pair<String, String?> {
            val ref = key.substringAfter(':', "")
            return when {
                key == "shorts" -> ListKind.CLIPS to null
                key == "wl" -> ListKind.LATER to null
                key.startsWith("pl:") -> ListKind.PLAYLIST to (playlistId(ref) ?: ref)
                key.startsWith("ch:") -> ListKind.CHANNEL to (channelIdOf(ref) ?: channelId(ref) ?: ref)
                key.startsWith("dl:") -> ListKind.DOWNLOADS to ref
                key.startsWith("v:") -> ListKind.SINGLE to ref
                key.startsWith("quran:") -> ListKind.SINGLE to null
                else -> ListKind.PLAYLIST to null
            }
        }

        /** [kind] and [ref] as in the old table of favourites. Not for "watch later", which is in the plan. */
        internal fun savedRow(
            kind: String, ref: String, added: Long, title: String, subtitle: String, image: String?, count: Long, channelIdOf: (String) -> String?,
        ): SavedRow {
            val id = when (kind) {
                "CHANNEL" -> channelIdOf(ref) ?: channelId(ref)
                "PLAYLIST" -> playlistId(ref)
                else -> null
            } ?: ref
            val name = kind.lowercase().ifEmpty { "video" }
            return SavedRow(SavedRow.keyOf(name, id), name, id, added, false, title, subtitle, image, ref.takeIf { it.startsWith("http") }, count)
        }

        internal fun downloadState(status: String?) = when (status) { "DONE" -> "done"; "QUEUED", "DOWNLOADING" -> "queued"; else -> "failed" }

        private val CHANNEL_ID = Regex("UC[A-Za-z0-9_-]{22}")
        internal fun isChannelId(id: String) = CHANNEL_ID.matches(id)
        internal fun channelId(url: String) = CHANNEL_ID.find(url)?.value
        internal fun playlistId(url: String) = Regex("[?&]list=([A-Za-z0-9_-]+)").find(url)?.groupValues?.get(1)
    }
}
