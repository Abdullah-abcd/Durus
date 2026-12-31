package com.durus.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.CatalogStore
import com.durus.app.data.userdb.UserDb

/** Invented lines, as many as on the phone of somebody who listens every day: 50 000 lessons in 300 channels, 3 000 already opened. */
object BigPhone {
    const val VIDEOS = 50_000
    const val CHANNELS = 300
    const val HISTORY = 3_000
    const val NOW = 1_790_000_000L
    fun video(i: Int) = "v%010d".format(i)
    fun channel(i: Int) = "UC%022d".format(i)
    val subjects = listOf("aqida", "priere", "fiqh", "hadith", "tafsir", "comportement", "arabe", "jeune", "zakat", "hajj")
    /** Not in the order of the lines, and always the same. */
    private fun mixed(i: Int, of: Int) = ((i * 7_919L + 13) % of).toInt()
    private fun title(i: Int) = "شرح كتاب التوحيد الدرس $i ${if (i % 7 == 0) "الزواج" else "الصلاة"}"

    private fun values(vararg v: Pair<String, Any?>) = ContentValues().apply {
        v.forEach { (k, x) -> when (x) { null -> putNull(k); is Int -> put(k, x); is Long -> put(k, x); is Boolean -> put(k, x); else -> put(k, x.toString()) } }
    }

    fun catalogue(context: Context, videos: Int = VIDEOS): CatalogDb {
        val db = CatalogDb.build(context)
        val w = db.openHelper.writableDatabase
        fun put(table: String, vararg v: Pair<String, Any?>) = w.insert(table, SQLiteDatabase.CONFLICT_IGNORE, values(*v))
        w.beginTransaction()
        repeat(CHANNELS) {
            put("channel", "id" to channel(it), "name" to "Chaîne $it", "official" to (it % 2 == 0), "scholar_id" to "S%03d".format(it % 90), "langs" to "[\"ar\"]", "n" to 160)
            put("channel_scholar", "channel_id" to channel(it), "scholar_id" to "S%03d".format(it % 90))
        }
        repeat(90) { put("scholar", "id" to "S%03d".format(it), "ord" to it, "name_fr" to "Savant $it", "specialties" to "[]") }
        subjects.forEachIndexed { i, s -> put("subject", "id" to s, "ord" to i, "fr" to s, "en" to s, "ar" to s, "near" to "[]", "picks" to "[]") }
        repeat(100) { put("book", "id" to "b$it", "ord" to it, "title_fr" to "Livre $it", "links" to "[]", "level" to 1 + it % 3) }
        repeat(videos) { i ->
            val lesson = i % 5 == 0
            val subject = subjects[mixed(i, subjects.size)]
            put(
                "video", "id" to video(i), "channel_id" to channel(mixed(i, CHANNELS)), "title" to title(i), "title_fr" to "Explication du livre, leçon $i", "duration_s" to 120 + i % 5_000,
                "published_at" to NOW - mixed(i, VIDEOS) * 3_600L, "kind" to if (i % 20 == 0) "r" else "l", "visual" to listOf("V", "A", "T", null)[i % 4], "subjects" to "[\"$subject\"]", "tr" to "[]",
                "book_id" to if (lesson) "b${mixed(i, 100)}" else null, "lesson_no" to if (lesson) i % 60 + 1 else null, "level" to 1 + i % 3, "dup_group" to if (i % 9 == 0) "g${i / 18}" else null,
                "extra" to (i % 500 == 0), "norm" to "شرح كتاب توحيد درس $i ${if (i % 7 == 0) "زواج" else "صلاه"} explication livre lecon",
            )
            put("video_subject", "subject_id" to subject, "video_id" to video(i))
        }
        put("meta", "key" to CatalogStore.VERSION, "value" to "1")
        w.setTransactionSuccessful(); w.endTransaction()
        return db
    }

    /** What the person did, in `user.db`. */
    fun history(db: UserDb) {
        val w = db.openHelper.writableDatabase
        fun put(table: String, vararg v: Pair<String, Any?>) = w.insert(table, SQLiteDatabase.CONFLICT_IGNORE, values(*v))
        w.beginTransaction()
        repeat(HISTORY) { n ->
            val i = mixed(n, VIDEOS); val at = (NOW - n * 7_200L) * 1000
            put("video_ref", "video_id" to video(i), "title" to title(i), "channel_id" to channel(mixed(i, CHANNELS)), "channel_name" to "Chaîne", "duration_s" to 1_800, "snap_at" to at, "dup_group" to if (i % 9 == 0) "g${i / 18}" else null, "subjects" to subjects[i % 10])
            put("progress", "video_id" to video(i), "position_ms" to 900_000, "duration_ms" to 1_800_000, "done" to (n % 3 == 0), "done_at" to if (n % 3 == 0) at else null, "updated_at" to at, "started_at" to at)
            put("journal", "day" to java.time.LocalDate.ofEpochDay(at / 86_400_000).toString(), "type" to "listen", "ref" to video(i), "seconds" to 900, "at" to at)
            if (n < 400) {
                put("list_ctx", "ctx_key" to "l$n", "kind" to "single", "title" to "Liste $n", "idx" to 0, "finished" to (n % 2 == 0), "updated_at" to at)
                repeat(12) { p -> put("list_item", "ctx_key" to "l$n", "pos" to p, "video_id" to video(i + p)) }
            }
        }
        w.setTransactionSuccessful(); w.endTransaction()
    }

    /** `durus.db`, which the present screens read. */
    fun old(db: SQLiteDatabase) {
        db.beginTransaction()
        repeat(VIDEOS) { i ->
            db.insert("videos", null, values("id" to video(i), "title" to title(i), "channel_id" to channel(mixed(i, CHANNELS)), "channel_name" to "Chaîne", "published" to (NOW - mixed(i, VIDEOS) * 3_600L) * 1000, "duration" to 120 + i % 5_000, "short" to if (i % 10 == 0) 1 else 0))
        }
        repeat(400) { n ->
            db.insert("contexts", null, values("key" to "l$n", "title" to "Liste $n", "items" to "[]", "idx" to 0, "position" to 1, "duration" to 2, "updated" to NOW * 1000 - n, "finished" to n % 2))
            db.insert("progress", null, values("video_id" to video(n), "position" to 1, "duration" to 2, "updated" to NOW * 1000 - n))
        }
        db.setTransactionSuccessful(); db.endTransaction()
    }
}
