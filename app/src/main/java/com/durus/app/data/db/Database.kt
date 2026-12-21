package com.durus.app.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * The local database. Each schema change = a new version + a migration step below,
 * so existing users keep their progress after an update.
 */
class Database(context: Context) {
    val sql: SQLiteDatabase = Helper(context).apply { setWriteAheadLoggingEnabled(true) }.writableDatabase

    private class Helper(context: Context) : SQLiteOpenHelper(context, "durus.db", null, VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            migrate(db, 0)
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            migrate(db, oldVersion)
        }

        private fun migrate(db: SQLiteDatabase, from: Int) {
            if (from < 1) {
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
            if (from < 2) {
                db.execSQL(
                    "CREATE TABLE favorites (key TEXT PRIMARY KEY, kind TEXT, title TEXT, subtitle TEXT, " +
                        "thumbnail TEXT, ref TEXT, count INTEGER, added INTEGER)"
                )
                db.execSQL("CREATE INDEX videos_published ON videos(published)")
            }
            if (from < 3) {
                db.execSQL("ALTER TABLE videos ADD COLUMN short INTEGER NOT NULL DEFAULT 0")
            }
            if (from < 5) {
                db.execSQL("CREATE TABLE IF NOT EXISTS translations (lang TEXT, src TEXT, dst TEXT, PRIMARY KEY (lang, src))")
            }
            if (from < 4) {
                db.execSQL(
                    "CREATE TABLE downloads (video_id TEXT PRIMARY KEY, title TEXT, channel_id TEXT, channel_name TEXT, " +
                        "scholar TEXT, duration INTEGER, published INTEGER, audio TEXT, thumb TEXT, subs TEXT, " +
                        "size INTEGER, done INTEGER, total INTEGER, status TEXT, added INTEGER)"
                )
            }
            // Must stay after the block that creates the table.
            if (from < 6) {
                runCatching { db.execSQL("ALTER TABLE downloads ADD COLUMN collection TEXT") }
                runCatching { db.execSQL("ALTER TABLE downloads ADD COLUMN collection_title TEXT") }
                runCatching { db.execSQL("ALTER TABLE downloads ADD COLUMN position INTEGER NOT NULL DEFAULT 0") }
            }
        }
    }

    companion object {
        const val VERSION = 6
    }
}
