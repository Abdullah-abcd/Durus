package com.durus.app.data.db

import android.database.sqlite.SQLiteDatabase

/**
 * What the app keeps only to go faster (searches, "which playlist", translated titles) never grows for
 * ever: the oldest leave. Nothing the user did is in these lists.
 */
class CacheCleaner(private val db: SQLiteDatabase) {
    fun clean() {
        // A value written again gets a new rowid: the highest are the most recent.
        KEEP.forEach { (prefix, max) ->
            db.execSQL("DELETE FROM kv WHERE rowid IN (SELECT rowid FROM kv WHERE substr(k, 1, ${prefix.length}) = ? " +
                "ORDER BY rowid DESC LIMIT -1 OFFSET $max)", arrayOf<Any>(prefix))
        }
        // For the clips. Not a new version of the database: the versions before this one open it as before, and ignore it.
        db.execSQL("CREATE INDEX IF NOT EXISTS videos_short ON videos(short, published)")
        db.execSQL("DELETE FROM translations WHERE rowid IN (SELECT rowid FROM translations ORDER BY rowid DESC LIMIT -1 OFFSET 20000)")
    }

    companion object {
        val KEEP = mapOf("plof:" to 1000, "plcheck:" to 1000, "plinfo:" to 1000, "plsize:" to 500,
            "recq:" to 150, "recpl:" to 150, "hub:" to 100, "hubpl:" to 100, "booksearch:" to 100)
    }
}
