package com.durus.app.data

import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.CatalogStore
import com.durus.app.data.catalogdb.Install
import com.durus.app.data.catalogdb.RoomCatalog
import com.durus.app.data.catalogdb.RoomLexicon
import com.durus.core.catalog.Catalog
import com.durus.core.util.Outcome
import com.durus.core.words.ArabicForm
import com.durus.testing.PublishedCatalog
import com.durus.testing.PublishedCatalog.Companion.EXTRA
import com.durus.testing.PublishedCatalog.Companion.channelId
import com.durus.testing.PublishedCatalog.Companion.video
import com.durus.testing.PublishedCatalog.Companion.videoId
import java.io.File
import java.security.KeyPairGenerator
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** D6 on the JVM, and what a bad version may do to the good one: nothing (I6). */
class CatalogStoreTest : DataTest() {
    private val db by lazy { CatalogDb.build(context) }
    private val others = ArrayList<CatalogDb>()
    private val root = File(context.filesDir, "catalog")
    private var step: (String) -> Unit = {}
    private fun store(on: CatalogDb = db) = CatalogStore(on, root, PublishedCatalog.keys.public, 100, PublishedCatalog.limits, inTransaction = { step(it) })
    private val first = PublishedCatalog()

    @After fun close() { db.close(); others.forEach { it.close() } }

    private fun install(c: PublishedCatalog, on: CatalogDb = db, only: (String) -> Boolean = { true }): Install =
        io { store(on).let { it.install(c.writeTo(it.staging(c.version), only = only)).value() } }

    private fun dump(on: CatalogDb = db) = io { dump(on.openHelper.readableDatabase) }

    @Test fun `a whole version, read back`() {
        val done = install(first) as Install.Done
        assertEquals(emptyList<String>(), done.missing)
        io {
            val source = RoomCatalog(db)
            val catalog = Catalog(source)
            assertEquals(video(3, 4).copy(channel = channelId(3)), source.video(videoId(3, 4)))
            assertEquals(videoId(1, 0), catalog.authorize(videoId(1, 0)).value().videoId)
            assertTrue("outside the list", catalog.authorize(EXTRA) is Outcome.Fail)
            assertEquals("un extrait", catalog.authorize("prayer-1", 1).value().title)
            assertEquals(first.compilations!!.compilations.single(), source.compilation("prayer-1"))
            assertEquals(listOf("S001", "S002"), source.channel(channelId(1))!!.scholars)
            assertEquals(1L, db.catalog().version().first())
            assertEquals(listOf(1, 3), db.catalog().seriesItems("${channelId(1)}:tawhid").map { it.lessonNo })
            assertEquals("Une vie", db.catalog().scholar("S001")!!.bioFr)
            assertEquals(1, db.catalog().proofsOf("S001").size)
            assertEquals(60, db.catalog().latest(1000).first().size)
            assertEquals(videoId(6, 9), db.catalog().latest(1).first().single().id)
            assertEquals(emptyList<String>(), db.catalog().channelsToLoad())
        }
    }

    @Test fun `one form, several words`() {
        install(first)
        val lexicon = RoomLexicon(db)
        io {
            assertEquals(listOf("he went", "gold"), lexicon.lemmasOf(ArabicForm.of("ذهب")).map { it.senseEn })
            assertEquals("علم", lexicon.lemmasOf(ArabicForm.of("العلم")).single().key)
            assertEquals(emptyList<Any>(), lexicon.lemmasOf("xyz"))
        }
    }

    @Test fun `search with and without article, in both languages`() {
        install(first)
        io {
            val s = store()
            assertEquals(60, s.search("زواج").size)
            assertEquals(60, s.search("الزواج").size)
            assertEquals(6, s.search("mariage 7").size)
            assertEquals(60, s.search("Mari").size)
            assertEquals("signs are not orders for SQLite", 0, s.search("\"-*(OR").size)
            assertEquals(0, s.search("  ").size)
            assertEquals("hors liste", 0, s.search("hors").size)
        }
    }

    @Test fun `the next version replaces, moves and removes`() {
        install(first)
        val moved = video(6, 0)
        val next = first.copy(
            version = 2, biography = "Une autre vie",
            videos = first.videos - 6 + (5 to (first.videos.getValue(5).drop(1) + moved)) + (7 to List(10) { video(7, it) }),
        )
        val done = install(next)
        assertTrue(done.toString(), done is Install.Refused) // a channel cannot vanish without being announced
        val announced = next.copy(videos = next.videos + (6 to first.videos.getValue(6).drop(1)))
        assertEquals(emptyList<String>(), (install(announced) as Install.Done).missing)
        io {
            val source = RoomCatalog(db)
            assertEquals(channelId(5), source.video(moved.id)!!.channel)
            assertNull(source.video(videoId(5, 0)))
            assertEquals("found once, at its new place", 6, store().search("leçon 0").size)
            assertEquals("Une autre vie", db.catalog().scholar("S001")!!.bioFr)
        }
        assertEquals("old files are gone", 6 + 1 + 1 + 5, File(root, "good").walk().count { it.name.endsWith(".gz") })
    }

    @Test fun `channels can come later, those already here are not asked again`() {
        val done = install(first) { "ch/" !in it || channelId(1) in it } as Install.Done
        assertEquals(5, done.missing.size)
        io {
            assertEquals(5, db.catalog().channelsToLoad().size)
            assertNotNull("a video of common", RoomCatalog(db).video(videoId(2, 0)))
            assertNull(RoomCatalog(db).video(videoId(2, 1)))
        }
        val again = install(first) { channelId(2) in it } as Install.Done
        assertEquals(4, again.missing.size)
        val next = install(first.copy(version = 2)) { "ch/" !in it } as Install.Done
        assertEquals("channels 1 and 2 have not changed", 4, next.missing.size)
        io {
            assertNotNull(RoomCatalog(db).video(videoId(1, 5)))
            assertEquals(20, db.catalog().latest(1000).first().size)
        }
    }

    @Test fun `a bad version changes nothing`() {
        install(first)
        val before = dump()
        val wrongKey = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val store = store()
        val bad = mapOf<String, (File) -> Unit>(
            "signature" to { first.copy(version = 2).writeTo(it, wrongKey) },
            "old_version" to { first.copy(version = 1, biography = "x").writeTo(it) },
            "drop" to { first.copy(version = 3, videos = first.videos.filterKeys { k -> k <= 4 }).writeTo(it) },
            "hash" to { dir -> first.copy(version = 4, videos = first.videos + (6 to List(10) { i -> video(6, i).copy(title = "x$i") })).writeTo(dir); File(dir, "ch").listFiles()!!.single { channelId(6) in it.name }.appendText("x") },
            "missing" to { it.mkdirs() },
        )
        for ((code, write) in bad) {
            val dir = File(root, "staging/bad-$code").also(write)
            val result = io { store.install(dir).value() }
            assertTrue("$code: $result", result is Install.Refused && result.problems.any { it.code == code })
            assertEquals(code, before, dump())
        }
    }

    @Test fun `killed while loading - the version before is whole`() {
        install(first)
        val before = dump()
        val next = first.copy(version = 2, videos = first.videos.mapValues { (c, _) -> List(10) { video(c, it).copy(title = "neuf $it") } })
        for (at in listOf("channel", "end")) {
            step = { if (it == at) { copyAsKilled("catalog.db", "killed-$at.db"); throw IllegalStateException("killed") } }
            val result = io { store().let { it.install(next.writeTo(it.staging(2))) } }
            assertTrue(result is Outcome.Fail)
            assertEquals(before, dump())
            val killed = CatalogDb.build(context, "killed-$at.db").also { others += it }
            assertEquals("as found at the next start", before, dump(killed))
        }
        step = {}
        assertTrue(install(next) is Install.Done)
        io { assertEquals(60, store().search("neuf").size); assertEquals(0, store().search("mariage", 1).count { "neuf" !in it.title }) }
    }

    @Test fun `a database made again is filled from the files kept`() {
        install(first)
        install(first.copy(version = 2)) { "ch/" !in it }
        val before = dump()
        val empty = CatalogDb.build(context, "again.db").also { others += it }
        assertNotNull(io { store(empty).reload().value() })
        fun Map<String, List<String>>.shown() = filterKeys { it in setOf("channel", "scholar", "lemma", "lemma_form", "compilation_segment", "series_item", "video_subject", "meta") }
        assertEquals(before.shown(), dump(empty).shown())
        io { assertEquals(60, store(empty).search("mariage").size); assertNull(store(empty).reload().value()) }
    }

    @Test fun `another shape of the tables starts empty instead of failing`() {
        install(first); db.close()
        rawOpen(context.getDatabasePath("catalog.db")).use { it.version = 99 }
        val again = CatalogDb.build(context).also { others += it }
        io { assertNull(again.catalog().version().first()); assertTrue(store(again).reload().value() is Install.Done) }
    }
}
