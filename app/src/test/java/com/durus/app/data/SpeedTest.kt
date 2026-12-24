package com.durus.app.data

import android.database.sqlite.SQLiteDatabase
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.CatalogStore
import com.durus.app.data.db.ContextDao
import com.durus.app.data.db.Database
import com.durus.app.data.db.ProgressDao
import com.durus.app.data.db.VideoDao
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.Person
import com.durus.app.ui2.data.PublishedLessons
import com.durus.app.ui2.data.Query
import com.durus.app.ui2.data.Shelf
import com.durus.core.util.Clock
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The big readings, on 50 000 lessons (lot B14). The times: `DURUS_SPEED=1 gradle :app:testReleaseUnitTest --tests '*SpeedTest'`, then
 * app/build/reports/speed.txt. A time never fails a test; reading the whole catalogue for a list does.
 */
class SpeedTest : DataTest() {
    private val lines = ArrayList<String>()
    private var catalogue: CatalogDb? = null
    private val out = File("build/reports/speed.txt")

    @After fun write() { catalogue?.close(); if (lines.isNotEmpty()) out.also { it.parentFile!!.mkdirs() }.appendText(lines.joinToString("\n", postfix = "\n")) }

    private fun onlyWhenAsked() = org.junit.Assume.assumeTrue("times: only with DURUS_SPEED=1", System.getenv("DURUS_SPEED") != null)

    /** The middle one of seven, after three for nothing. */
    private suspend fun <T> time(name: String, work: suspend () -> T): T {
        repeat(3) { work() }
        val all = List(7) { val t = System.nanoTime(); work(); System.nanoTime() - t }.sorted()
        lines += "%-34s %8.2f ms".format(name, all[3] / 1e6)
        return work()
    }

    private fun plan(db: androidx.sqlite.db.SupportSQLiteDatabase, sql: String, args: Array<Any> = emptyArray()) =
        db.query("EXPLAIN QUERY PLAN $sql", args).use { c -> buildList { while (c.moveToNext()) add(c.getString(3)) } }

    @Test fun `the catalogue`() {
        onlyWhenAsked()
        catalogue = io { BigPhone.catalogue(context) }
        val db = catalogue!!
        val dao = db.catalog()
        io {
            val lessons = PublishedLessons(db, 1, { BigPhone.NOW })
            time("latest 1500") { dao.latest(1_500).first() }
            time("latest 2000 (feed)") { dao.latest(2_000).first() }
            time("latest of 40 channels, 200") { dao.latestOf(List(40) { BigPhone.channel(it) }, 200) }
            time("one channel, 60") { dao.latestOf(listOf(BigPhone.channel(3)), 60) }
            time("a subject, 300") { dao.ofSubject("fiqh", 300) }
            time("lessons of a book") { dao.lessonsOf("b7") }
            time("search, common word") { CatalogStore(db, File(context.filesDir, "c"), com.durus.testing.PublishedCatalog.keys.public, 1).search("كتاب") }
            time("search, rare word") { CatalogStore(db, File(context.filesDir, "c"), com.durus.testing.PublishedCatalog.keys.public, 1).search("زواج") }
            time("best of a channel") { db.shelf().bestOf(BigPhone.channel(3), 133) }
            time("find: word + subject") { lessons.find(Query("كتاب", subject = "fiqh"), 200) }
            time("find: subject + scholar seen") { lessons.find(Query("", subject = "fiqh", scholarSeen = true), 200) }
            time("find: length only") { lessons.find(Query("", seconds = 0..600), 200) }
            time("the shelf of Explorer, new catalogue") { PublishedLessons(db, 1, { BigPhone.NOW }).shelf() }
            val kept = File(context.filesDir, "explorer.txt")
            val shelf = time("the shelf of Explorer") { PublishedLessons(db, 1, { BigPhone.NOW }, kept = kept).shelf() }
            lines += "  its file: ${kept.length() / 1000} KB"
            lines += "  lessons in it: ${shelf.pool.size}"
        }
    }

    @Test fun `the history, and what is made again at each saved place`() {
        onlyWhenAsked()
        catalogue = io { BigPhone.catalogue(context) }
        val dao = catalogue!!.catalog()
        val user = openUser()
        io {
            BigPhone.history(user)
            val u = user.user()
            time("progress, all") { u.progress().first() }
            time("video_ref, all") { u.allVideoRefs().first() }
            time("journal, all") { u.journal().first() }
            time("to continue, 20") { u.toContinue(20).first() }
            time("20 lists and their videos") { u.listVideos(u.recentLists(20, false).map { it.ctxKey }) }
            val person = Person(u.progress().first(), u.journal().first(), u.plan().first(), u.allVideoRefs().first(), u.saved().first())
            val rows = (dao.latest(1_500).first() + person.refs.map { it.videoId }.chunked(500).flatMap { dao.videos(it) } + dao.ofSubject("fiqh", 300)).distinctBy { it.id }
            val shelf = Shelf(true, rows, dao.channels().first(), dao.scholars().first(), dao.subjects().first(), dao.books().first())
            shelf.ranked
            val clock = Clock { BigPhone.NOW * 1000 }
            time("Learning, made again") { Learning(person, shelf, Choices(), emptyList(), true, "fr", LocalDate.ofEpochDay(BigPhone.NOW / 86_400), clock, ZoneId.of("UTC")).also { it.queue; it.path } }
        }
    }

    @Test fun `the old database`() {
        onlyWhenAsked()
        val sql = Database(context).sql
        try {
            BigPhone.old(sql)
            val videos = VideoDao(sql)
            val all = List(BigPhone.CHANNELS) { BigPhone.channel(it) }
            io {
                time("old: latest 40 of all") { videos.latest(40, all) }
                time("old: latest 20 of 3") { videos.latest(20, all.take(3)) }
                com.durus.app.data.db.CacheCleaner(sql).clean()
                time("old: clips") { videos.latestShorts(300, all) }
                val index = com.durus.app.data.search.SearchIndex(videos.latest(20_000, all))
                time("old: search") { index.search("الزواج") }
                time("old: search, nothing found") { index.search("zzz") }
                time("old: a subject, 6 words") { videos.matchingAny(listOf("a1", "b2", "c3", "d4", "e5", "الزواج")) }
                time("old: to continue") { ContextDao(sql).unfinished(20) }
                time("old: progress, all") { ProgressDao(sql).fractions() }
                time("old: channels that left") { videos.deleteOtherChannels(all) }
            }
        } finally { sql.close() }
    }

    // ---- how SQLite reads ----

    /** Every SELECT of the two databases, as written in the source, with values in place of its arguments. */
    private fun queries(vararg files: String): List<String> = files.flatMap { f ->
        val code = File("src/main/java/com/durus/app/data/$f").readText().replace("\"\"\" + LightVideo.LINE + \"\"\"", com.durus.app.data.catalogdb.LightVideo.LINE)
        Regex("@Query\\(\\s*(\"\"\"(.*?)\"\"\"|\"(.*?)\")", RegexOption.DOT_MATCHES_ALL).findAll(code).map { (it.groupValues[2] + it.groupValues[3]).replace(Regex("\\s+"), " ") }
            .filter { it.startsWith("SELECT") }.map { q -> q.replace(Regex("\\(:\\w+\\)"), "('a','b')").replace(":limit", "20").replace(":finishedToo", "0").replace(Regex(":\\w+"), "'x'") }
    }

    /** Always: it needs no big phone, SQLite chooses without knowing how many lines there are. */
    @Test fun `no big list is made by reading the whole catalogue`() {
        catalogue = io { BigPhone.catalogue(context, 500) }
        io {
            val db = catalogue!!.openHelper.writableDatabase
            val plans = queries("catalogdb/CatalogDb.kt", "catalogdb/ShelfDao.kt").filter { "video " in it }.associateWith { plan(db, it).joinToString(" / ") }
            fun of(start: String) = plans.entries.first { it.key.startsWith(start) }.value
            assertEquals(emptyMap<String, String>(), plans.filterValues { Regex("SCAN (video|v)\\b(?! USING INDEX index_video_published)").containsMatchIn(it) })
            of("SELECT * FROM video WHERE extra = 0 ORDER BY published_at").let { assertTrue(it, "index_video_published_at_id" in it && "TEMP" !in it) }
            of("SELECT * FROM video WHERE extra = 0 AND channel_id IN").let { assertTrue(it, "index_video_channel_id_published_at" in it) }
            of("SELECT v.* FROM video_fts").let { assertTrue("the words first: $it", "VIRTUAL TABLE" in it.substringBefore(" / ")) }
            of("SELECT group_concat(line, char(30)) FROM ( SELECT v.id").let { assertTrue(it, "channel_id=?" in it) }
        }
        val sql = Database(context).sql
        try {
            com.durus.app.data.db.CacheCleaner(sql).clean()
            val clips = sql.rawQuery("EXPLAIN QUERY PLAN SELECT * FROM videos WHERE short = 1 ORDER BY published DESC, rowid DESC LIMIT 1500", null).use { c -> buildList { while (c.moveToNext()) add(c.getString(3)) } }
            assertTrue(clips.toString(), clips.size == 1 && "videos_short" in clips[0])
        } finally { sql.close() }
    }
}
