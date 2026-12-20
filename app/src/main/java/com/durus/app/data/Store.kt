package com.durus.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Everything the app remembers on the phone: resolved channels, the video feed,
 * where you stopped in each video and in each list. Nothing leaves the phone.
 */
object Store {
    private lateinit var db: SQLiteDatabase

    fun init(context: Context) {
        db = Helper(context).writableDatabase
    }

    private class Helper(context: Context) : SQLiteOpenHelper(context, "durus.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE channels (url TEXT PRIMARY KEY, id TEXT, name TEXT, avatar TEXT)")
            db.execSQL(
                "CREATE TABLE videos (id TEXT PRIMARY KEY, title TEXT, channel_id TEXT, " +
                    "channel_name TEXT, published INTEGER, duration INTEGER)"
            )
            db.execSQL("CREATE INDEX videos_channel ON videos(channel_id, published)")
            db.execSQL(
                "CREATE TABLE progress (video_id TEXT PRIMARY KEY, position INTEGER, " +
                    "duration INTEGER, updated INTEGER)"
            )
            db.execSQL(
                "CREATE TABLE contexts (key TEXT PRIMARY KEY, title TEXT, items TEXT, idx INTEGER, " +
                    "position INTEGER, duration INTEGER, updated INTEGER, finished INTEGER)"
            )
            db.execSQL("CREATE TABLE kv (k TEXT PRIMARY KEY, v TEXT)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    }

    // ---- channels ----
    data class ResolvedChannel(val id: String, val name: String, val avatar: String?)

    fun resolvedChannel(url: String): ResolvedChannel? =
        db.rawQuery("SELECT id, name, avatar FROM channels WHERE url = ?", arrayOf(url)).use {
            if (it.moveToFirst()) ResolvedChannel(it.getString(0), it.getString(1), it.getString(2)) else null
        }

    fun saveResolvedChannel(url: String, c: ResolvedChannel) {
        db.insertWithOnConflict("channels", null, ContentValues().apply {
            put("url", url); put("id", c.id); put("name", c.name); put("avatar", c.avatar)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ---- videos ----
    /** Inserts videos, returns how many were new. */
    fun upsertVideos(videos: List<Video>): Int {
        var added = 0
        db.beginTransaction()
        try {
            for (v in videos) {
                val values = ContentValues().apply {
                    put("id", v.id); put("title", v.title); put("channel_id", v.channelId)
                    put("channel_name", v.channelName); put("published", v.publishedAt)
                    put("duration", v.durationSec)
                }
                if (db.insertWithOnConflict("videos", null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1L) {
                    added++
                } else {
                    values.remove("duration")
                    db.update("videos", values, "id = ?", arrayOf(v.id))
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return added
    }

    fun latestVideos(limit: Int, channelIds: Collection<String>): List<Video> {
        if (channelIds.isEmpty()) return emptyList()
        if (channelIds.size > 500) {
            // SQLite limits the number of "?" in one query: filter in memory instead.
            val wanted = channelIds.toHashSet()
            return queryVideos("SELECT * FROM videos ORDER BY published DESC LIMIT ${limit * 20}", emptyArray())
                .filter { it.channelId in wanted }.take(limit)
        }
        val marks = channelIds.joinToString(",") { "?" }
        return queryVideos(
            "SELECT * FROM videos WHERE channel_id IN ($marks) ORDER BY published DESC LIMIT $limit",
            channelIds.toTypedArray()
        )
    }

    fun channelVideos(channelId: String, limit: Int): List<Video> = queryVideos(
        "SELECT * FROM videos WHERE channel_id = ? ORDER BY published DESC LIMIT $limit",
        arrayOf(channelId)
    )

    private fun queryVideos(sql: String, args: Array<String>): List<Video> =
        db.rawQuery(sql, args).use { c ->
            val out = ArrayList<Video>()
            while (c.moveToNext()) {
                out += Video(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    channelId = c.getString(c.getColumnIndexOrThrow("channel_id")),
                    channelName = c.getString(c.getColumnIndexOrThrow("channel_name")),
                    publishedAt = c.getLong(c.getColumnIndexOrThrow("published")),
                    durationSec = c.getLong(c.getColumnIndexOrThrow("duration")),
                )
            }
            out
        }

    // ---- per-video progress ----
    fun saveProgress(videoId: String, positionMs: Long, durationMs: Long) {
        db.insertWithOnConflict("progress", null, ContentValues().apply {
            put("video_id", videoId); put("position", positionMs); put("duration", durationMs)
            put("updated", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** position, duration in ms */
    fun progress(videoId: String): Pair<Long, Long>? =
        db.rawQuery("SELECT position, duration FROM progress WHERE video_id = ?", arrayOf(videoId)).use {
            if (it.moveToFirst()) it.getLong(0) to it.getLong(1) else null
        }

    /** videoId -> fraction watched (0..1), for progress bars on thumbnails. */
    fun allProgress(): Map<String, Float> =
        db.rawQuery("SELECT video_id, position, duration FROM progress WHERE duration > 0", null).use { c ->
            val out = HashMap<String, Float>()
            while (c.moveToNext()) out[c.getString(0)] = (c.getLong(1).toFloat() / c.getLong(2)).coerceIn(0f, 1f)
            out
        }

    // ---- list contexts (for "Continue watching") ----
    fun saveContext(ctx: QueueContext) {
        db.insertWithOnConflict("contexts", null, ContentValues().apply {
            put("key", ctx.key); put("title", ctx.title); put("items", ctx.itemsJson())
            put("idx", ctx.index); put("position", ctx.positionMs); put("duration", ctx.durationMs)
            put("updated", ctx.updatedAt); put("finished", if (ctx.finished) 1 else 0)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun context(key: String): QueueContext? =
        queryContexts("SELECT * FROM contexts WHERE key = ?", arrayOf(key)).firstOrNull()

    fun continueWatching(limit: Int = 20): List<QueueContext> =
        queryContexts("SELECT * FROM contexts WHERE finished = 0 ORDER BY updated DESC LIMIT $limit", emptyArray())

    fun removeContext(key: String) {
        db.delete("contexts", "key = ?", arrayOf(key))
    }

    private fun queryContexts(sql: String, args: Array<String>): List<QueueContext> =
        db.rawQuery(sql, args).use { c ->
            val out = ArrayList<QueueContext>()
            while (c.moveToNext()) {
                out += QueueContext(
                    key = c.getString(c.getColumnIndexOrThrow("key")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    items = QueueContext.parseItems(c.getString(c.getColumnIndexOrThrow("items"))),
                    index = c.getInt(c.getColumnIndexOrThrow("idx")),
                    positionMs = c.getLong(c.getColumnIndexOrThrow("position")),
                    durationMs = c.getLong(c.getColumnIndexOrThrow("duration")),
                    updatedAt = c.getLong(c.getColumnIndexOrThrow("updated")),
                    finished = c.getInt(c.getColumnIndexOrThrow("finished")) == 1,
                )
            }
            out
        }

    // ---- small settings ----
    fun getString(key: String): String? =
        db.rawQuery("SELECT v FROM kv WHERE k = ?", arrayOf(key)).use { if (it.moveToFirst()) it.getString(0) else null }

    fun putString(key: String, value: String) {
        db.insertWithOnConflict("kv", null, ContentValues().apply { put("k", key); put("v", value) },
            SQLiteDatabase.CONFLICT_REPLACE)
    }
}
