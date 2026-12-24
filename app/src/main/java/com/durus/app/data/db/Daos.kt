package com.durus.app.data.db

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.durus.app.data.model.Download
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.Video

private fun Cursor.str(col: String): String? = getString(getColumnIndexOrThrow(col))
private fun Cursor.long(col: String): Long = getLong(getColumnIndexOrThrow(col))

/** Channel ids and avatars resolved from YouTube (cached forever). */
class ChannelDao(private val db: SQLiteDatabase) {
    data class Row(val id: String, val name: String, val avatar: String?)

    fun get(url: String): Row? =
        db.rawQuery("SELECT id, name, avatar FROM channels WHERE url = ?", arrayOf(url)).use {
            if (it.moveToFirst()) Row(it.getString(0), it.getString(1), it.getString(2)) else null
        }

    fun all(): Map<String, Row> =
        db.rawQuery("SELECT url, id, name, avatar FROM channels", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), Row(c.getString(1), c.getString(2), c.getString(3))) }
        }

    fun put(url: String, row: Row) {
        db.insertWithOnConflict("channels", null, ContentValues().apply {
            put("url", url); put("id", row.id); put("name", row.name); put("avatar", row.avatar)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }
}

class VideoDao(private val db: SQLiteDatabase) {
    /** Inserts videos, returns how many were new. */
    fun upsert(videos: List<Video>): Int {
        var added = 0
        db.beginTransaction()
        try {
            for (v in videos) {
                val values = ContentValues().apply {
                    put("id", v.id); put("title", v.title); put("channel_id", v.channelId)
                    put("channel_name", v.channelName); put("published", v.publishedAt)
                    put("duration", v.durationSec)
                    put("short", if (v.isShort) 1 else 0)
                }
                if (db.insertWithOnConflict("videos", null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1L) {
                    added++
                } else {
                    val better = ContentValues()
                    VideoColumns.toUpdate(v).forEach { (k, x) ->
                        when (x) { is String -> better.put(k, x); is Long -> better.put(k, x); is Int -> better.put(k, x) }
                    }
                    if (better.size() > 0) db.update("videos", better, "id = ?", arrayOf(v.id))
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return added
    }

    fun latest(limit: Int, channelIds: Collection<String>): List<Video> {
        if (channelIds.isEmpty()) return emptyList()
        if (channelIds.size > 500) {
            // SQLite limits the number of "?" per query: filter in memory instead.
            val wanted = channelIds.toHashSet()
            return query("SELECT * FROM videos WHERE short = 0 ORDER BY published DESC LIMIT ${limit * 20}", emptyArray())
                .filter { it.channelId in wanted }.take(limit)
        }
        val marks = channelIds.joinToString(",") { "?" }
        return query(
            "SELECT * FROM videos WHERE short = 0 AND channel_id IN ($marks) ORDER BY published DESC LIMIT $limit",
            channelIds.toTypedArray()
        )
    }

    fun channelIdOf(videoId: String): String? =
        db.rawQuery("SELECT channel_id FROM videos WHERE id = ?", arrayOf(videoId)).use { if (it.moveToFirst()) it.getString(0) else null }

    /** Removes videos of channels that left the list (history and favorites are kept). */
    fun deleteOtherChannels(keep: Collection<String>) {
        if (keep.isEmpty()) return
        val wanted = keep.toHashSet()
        val all = db.rawQuery("SELECT DISTINCT channel_id FROM videos", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0)) }
        }
        db.beginTransaction()
        try {
            all.filter { it !in wanted }.forEach { db.delete("videos", "channel_id = ?", arrayOf(it)) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun search(text: String, limit: Int = 100): List<Video> =
        query(
            "SELECT * FROM videos WHERE title LIKE ? OR channel_name LIKE ? ORDER BY published DESC LIMIT $limit",
            arrayOf("%$text%", "%$text%")
        )

    /** Older versions invented a recent date for clips without one: unknown again, the feed gives the real ones. */
    fun forgetShortDates() { db.execSQL("UPDATE videos SET published = 0 WHERE short = 1") }

    /** Latest shorts of the given channels. */
    fun latestShorts(limit: Int, channelIds: Collection<String>): List<Video> {
        val wanted = channelIds.toHashSet()
        return query("SELECT * FROM videos WHERE short = 1 ORDER BY published DESC, rowid DESC LIMIT ${limit * 5}", emptyArray())
            .filter { it.channelId in wanted }.take(limit)
    }

    /** Videos whose title contains any of the keywords (topics like "fiqh" or "marriage"). */
    fun matchingAny(keywords: List<String>, limit: Int = 200): List<Video> {
        if (keywords.isEmpty()) return emptyList()
        val where = keywords.joinToString(" OR ") { "title LIKE ?" }
        return query("SELECT * FROM videos WHERE $where ORDER BY published DESC LIMIT $limit",
            keywords.map { "%$it%" }.toTypedArray())
    }

    private fun query(sql: String, args: Array<String>): List<Video> =
        db.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Video(
                        id = c.str("id")!!, title = c.str("title").orEmpty(),
                        channelId = c.str("channel_id").orEmpty(), channelName = c.str("channel_name").orEmpty(),
                        publishedAt = c.long("published"), durationSec = c.long("duration"),
                        isShort = c.long("short") == 1L,
                    )
                )
            }
        }
}

class ProgressDao(private val db: SQLiteDatabase) {
    fun put(videoId: String, positionMs: Long, durationMs: Long, at: Long) {
        db.insertWithOnConflict("progress", null, ContentValues().apply {
            put("video_id", videoId); put("position", positionMs); put("duration", durationMs)
            put("updated", at)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** position, duration in ms */
    fun get(videoId: String): Pair<Long, Long>? =
        db.rawQuery("SELECT position, duration FROM progress WHERE video_id = ?", arrayOf(videoId)).use {
            if (it.moveToFirst()) it.getLong(0) to it.getLong(1) else null
        }

    /** videoId -> fraction watched (0..1). */
    fun fractions(): Map<String, Float> =
        db.rawQuery("SELECT video_id, position, duration FROM progress WHERE duration > 0", null).use { c ->
            buildMap {
                while (c.moveToNext()) put(c.getString(0), (c.getLong(1).toFloat() / c.getLong(2)).coerceIn(0f, 1f))
            }
        }
}

class ContextDao(private val db: SQLiteDatabase) {
    fun put(ctx: QueueContext) {
        db.insertWithOnConflict("contexts", null, ContentValues().apply {
            put("key", ctx.key); put("title", ctx.title); put("items", ctx.itemsJson())
            put("idx", ctx.index); put("position", ctx.positionMs); put("duration", ctx.durationMs)
            put("updated", ctx.updatedAt); put("finished", if (ctx.finished) 1 else 0)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun get(key: String): QueueContext? = query("SELECT * FROM contexts WHERE key = ?", arrayOf(key)).firstOrNull()

    /** Everything watched recently, finished or not (for recommendations). */
    fun recent(limit: Int): List<QueueContext> =
        query("SELECT * FROM contexts ORDER BY updated DESC LIMIT $limit", emptyArray())

    fun unfinished(limit: Int): List<QueueContext> =
        query("SELECT * FROM contexts WHERE finished = 0 ORDER BY updated DESC LIMIT $limit", emptyArray())

    fun delete(key: String) {
        db.delete("contexts", "key = ?", arrayOf(key))
    }

    private fun query(sql: String, args: Array<String>): List<QueueContext> =
        db.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    QueueContext(
                        key = c.str("key")!!, title = c.str("title").orEmpty(),
                        items = QueueContext.parseItems(c.str("items") ?: "[]"),
                        index = c.long("idx").toInt(), positionMs = c.long("position"),
                        durationMs = c.long("duration"), updatedAt = c.long("updated"),
                        finished = c.long("finished") == 1L,
                    )
                )
            }
        }
}

class FavoriteDao(private val db: SQLiteDatabase) {
    fun put(f: Favorite) {
        db.insertWithOnConflict("favorites", null, ContentValues().apply {
            put("key", f.key); put("kind", f.kind.name); put("title", f.title); put("subtitle", f.subtitle)
            put("thumbnail", f.thumbnail); put("ref", f.ref); put("count", f.count); put("added", f.addedAt)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun delete(key: String) {
        db.delete("favorites", "key = ?", arrayOf(key))
    }

    fun all(): List<Favorite> =
        db.rawQuery("SELECT * FROM favorites ORDER BY added DESC", null).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Favorite(
                        key = c.str("key")!!, kind = Favorite.Kind.valueOf(c.str("kind")!!),
                        title = c.str("title").orEmpty(), subtitle = c.str("subtitle").orEmpty(),
                        thumbnail = c.str("thumbnail"), ref = c.str("ref").orEmpty(),
                        count = c.long("count"), addedAt = c.long("added"),
                    )
                )
            }
        }
}

/** Small key/value settings and markers. */
class KvDao(private val db: SQLiteDatabase) {
    fun get(key: String): String? =
        db.rawQuery("SELECT v FROM kv WHERE k = ?", arrayOf(key)).use { if (it.moveToFirst()) it.getString(0) else null }

    /** Several values in one reading. */
    fun several(keys: List<String>): Map<String, String> =
        db.rawQuery("SELECT k, v FROM kv WHERE k IN (${keys.joinToString(",") { "?" }})", keys.toTypedArray()).use { c ->
            buildMap { while (c.moveToNext()) c.getString(1)?.let { put(c.getString(0), it) } }
        }

    /** Told of each value written (see SettingsMirror). */
    @Volatile var onWrite: (key: String, value: String) -> Unit = { _, _ -> }

    fun all(): Map<String, String> = db.rawQuery("SELECT k, v FROM kv", null).use { c ->
        buildMap { while (c.moveToNext()) c.getString(1)?.let { put(c.getString(0), it) } }
    }

    private val store = TextStore(::get) { key, value ->
        onWrite(key, value)
        try {
            db.insertWithOnConflict("kv", null, ContentValues().apply { put("k", key); put("v", value) },
                SQLiteDatabase.CONFLICT_REPLACE)
        } catch (e: android.database.sqlite.SQLiteException) {
            // Full phone: this setting is not remembered, but the app goes on.
            com.durus.app.core.BackgroundErrors.note("settings", e)
        }
    }

    fun put(key: String, value: String) = store.put(key, value)

    /** Changes a value from what it is now, in one step (see [TextStore]). */
    fun update(key: String, change: (String?) -> String?) = store.update(key, change)
}

class DownloadDao(private val db: SQLiteDatabase) {
    fun put(d: Download) {
        db.insertWithOnConflict("downloads", null, ContentValues().apply {
            put("video_id", d.videoId); put("title", d.title); put("channel_id", d.channelId)
            put("channel_name", d.channelName); put("scholar", d.scholar); put("duration", d.durationSec)
            put("published", d.publishedAt); put("audio", d.audioUri); put("thumb", d.thumbUri); put("subs", d.subsUri)
            put("done", d.bytesDone); put("total", d.bytesTotal); put("status", d.status.name); put("added", d.addedAt)
            put("size", d.failures.toLong())
            put("collection", d.collection); put("collection_title", d.collectionTitle); put("position", d.position)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun get(videoId: String): Download? = query("SELECT * FROM downloads WHERE video_id = ?", arrayOf(videoId)).firstOrNull()
    fun all(): List<Download> = query("SELECT * FROM downloads ORDER BY added DESC", emptyArray())
    fun next(): Download? = query(
        "SELECT * FROM downloads WHERE status IN ('QUEUED','DOWNLOADING') ORDER BY added, position LIMIT 1", emptyArray()
    ).firstOrNull()

    fun exists(videoId: String): Boolean =
        db.rawQuery("SELECT 1 FROM downloads WHERE video_id = ?", arrayOf(videoId)).use { it.moveToFirst() }

    fun delete(videoId: String) {
        db.delete("downloads", "video_id = ?", arrayOf(videoId))
    }

    private fun query(sql: String, args: Array<String>): List<Download> = db.rawQuery(sql, args).use { c ->
        buildList {
            while (c.moveToNext()) add(
                Download(
                    videoId = c.str("video_id")!!, title = c.str("title").orEmpty(), channelId = c.str("channel_id").orEmpty(),
                    channelName = c.str("channel_name").orEmpty(), scholar = c.str("scholar"), durationSec = c.long("duration"),
                    publishedAt = c.long("published"), audioUri = c.str("audio"), thumbUri = c.str("thumb"), subsUri = c.str("subs"),
                    bytesDone = c.long("done"), bytesTotal = c.long("total"),
                    status = runCatching { Download.Status.valueOf(c.str("status")!!) }.getOrDefault(Download.Status.FAILED),
                    addedAt = c.long("added"), failures = c.long("size").toInt(),
                    collection = c.str("collection"), collectionTitle = c.str("collection_title"),
                    position = c.long("position").toInt(),
                )
            )
        }
    }
}
