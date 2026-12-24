package com.durus.app.ui2

import com.durus.app.data.DataTest
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.CatalogStore
import com.durus.app.data.model.Channel
import com.durus.app.data.model.Video
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.app.ui2.data.Dismissed
import com.durus.app.ui2.data.FileProofs
import com.durus.app.ui2.data.MarksStore
import com.durus.app.ui2.data.NameSearch
import com.durus.app.ui2.data.OldLessons
import com.durus.app.ui2.data.PublishedLessons
import com.durus.app.ui2.data.Query
import com.durus.app.ui2.data.lessonOf
import com.durus.app.ui2.data.personOf
import com.durus.app.ui2.screen.bioSources
import com.durus.core.discover.DrawRecord
import com.durus.core.discover.SubjectVisit
import com.durus.core.rank.SeriesKey
import com.durus.core.rank.Visual
import com.durus.testing.PublishedCatalog
import com.durus.testing.PublishedCatalog.Companion.EXTRA
import com.durus.testing.PublishedCatalog.Companion.channelId
import com.durus.testing.PublishedCatalog.Companion.video
import com.durus.testing.PublishedCatalog.Companion.videoId
import java.io.File
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the screens read: the published catalogue (real SQLite), the old one, and what Explorer remembers. */
class LessonsTest : DataTest() {
    private val db by lazy { CatalogDb.build(context) }
    @After fun close() { db.close() }

    private fun published(c: PublishedCatalog): PublishedLessons {
        io { CatalogStore(db, File(context.filesDir, "catalog"), PublishedCatalog.keys.public, 100, PublishedCatalog.limits).let { it.install(c.writeTo(it.staging(c.version))).value() } }
        return PublishedLessons(db, 1, { now / 1000 })
    }

    private val some = PublishedCatalog().let { c ->
        c.copy(videos = c.videos + (3 to (0 until 10).map { i -> video(3, i).copy(image = if (i < 4) "V" else "T", duration = 100 + i * 400, subjects = if (i % 2 == 0) listOf("prayer") else emptyList(), kindCode = if (i == 9) "r" else null, title = if (i == 5) "شرح كتاب التوحيد" else "الزواج $i") }))
    }

    @Test fun `published - the shelf`() {
        val lessons = published(some)
        io {
            val shelf = lessons.shelf()
            assertEquals(listOf("prayer"), shelf.subjectIds); assertEquals(6, shelf.channels.size)
            assertEquals("L'unicité", shelf.books.getValue("tawhid").title("fr")); assertTrue(shelf.books.getValue("tawhid").links.isEmpty())
            assertEquals(3, shelf.series.single().lessons); assertEquals("S001", shelf.series.single().scholar)
            assertEquals(listOf(2, 95), shelf.compilations.single().let { listOf(it.parts, it.seconds) })
            assertFalse("outside the list", shelf.pool.any { it.id == EXTRA }); assertFalse("a recitation", shelf.pool.any { it.id == videoId(3, 9) })
            assertEquals(Visual.SCHOLAR, shelf.pool.first { it.id == videoId(3, 0) }.visual)
            assertEquals((1..6).map(::channelId).toSet(), shelf.scholars.getValue("S001").channels.toSet())
        }
    }

    /** The choice of Explorer is kept in a file: the same as the one made by reading everything, and never the one of another catalogue. */
    @Test fun `published - the kept shelf says the same`() {
        published(some); val file = File(context.filesDir, "explorer.txt")
        fun pool() = io { PublishedLessons(db, 1, { now / 1000 }, kept = file).shelf().pool }
        val read = io { PublishedLessons(db, 1, { now / 1000 }).shelf().pool }
        assertEquals(read, pool()); assertTrue(file.exists()); assertEquals(read, pool())
        assertEquals("channel by channel, for a very big catalogue", read, io { PublishedLessons(db, 1, { now / 1000 }, readAll = 0).shelf().pool })
        assertEquals("as cell by cell", io { PublishedLessons(db, 1).byId(read.map { it.id }) }.associateBy { it.id }, read.associateBy { it.id })
        val good = file.readText()
        file.writeText("damaged"); assertEquals(read, pool()); assertEquals("made again", good, file.readText())
        db.openHelper.writableDatabase.execSQL("UPDATE video SET row = (SELECT max(row) + 1 FROM video) WHERE id = '${videoId(3, 1)}'")
        assertEquals(read.toSet(), pool().toSet()); assertTrue("another catalogue", file.readText() != good)
    }

    @Test fun `published - a link gives its lesson and its channel, without YouTube`() {
        published(some)
        val lesson = io { db.lessonOf(videoId(3, 1)) }!!
        assertEquals(videoId(3, 1) to channelId(3), lesson.videoId to lesson.channelId); assertTrue(lesson.title.isNotEmpty() && lesson.channelName.isNotEmpty())
        assertNull(io { db.lessonOf("mo7TSY0ySdM") })
    }

    @Test fun `published - filters and search, cumulated`() {
        val lessons = published(some)
        io {
            val three = listOf(channelId(3))
            suspend fun ids(q: Query, limit: Int = 100) = lessons.find(q, limit).map { it.id }.toSet()
            fun of(vararg i: Int) = i.map { videoId(3, it) }.toSet()
            assertEquals(of(0, 1, 2, 3), ids(Query(channels = three, scholarSeen = true)))
            assertEquals(of(0, 2), ids(Query(channels = three, scholarSeen = true, subject = "prayer")))
            assertEquals("from included, to excluded", of(1, 2), ids(Query(channels = three, seconds = 500 until 1300)))
            assertEquals(of(5), ids(Query("توحيد")).intersect(of(*(0..9).toList().toIntArray())))
            assertEquals("the search finds recitations", true, videoId(3, 9) in ids(Query("الزواج", channels = three)))
            assertEquals(false, videoId(3, 9) in ids(Query(channels = three)))
            assertEquals(emptySet<String>(), ids(Query("\"*(-"))); assertEquals(emptySet<String>(), ids(Query(channels = emptyList())))
            assertEquals(3, ids(Query(), 3).size); assertFalse(EXTRA in ids(Query("hors")))
            assertEquals(emptyList<Any>(), lessons.byId(listOf(EXTRA, "nobody"))); assertEquals("الزواج 0", lessons.titles(listOf(videoId(3, 0))).values.single().title)
        }
    }

    @Test fun `published - the lessons of a book, in the order of the catalogue`() {
        val lessons = published(some)
        io {
            val series = lessons.lessonsOf("tawhid").filter { it.channel == channelId(1) && it.playlist != null }
            assertEquals(listOf(videoId(1, 0) to 1, videoId(1, 1) to 3), series.map { it.id to it.lesson })
        }
    }

    @Test fun `old - subjects from the titles, the rest unknown`() {
        val c = Channel("https://youtube.com/@a", "قناة", true, listOf("Ibn Bâz"), null, listOf("fr"), "UCa", null, "Ibn Bâz")
        fun v(id: String, title: String, sec: Long = 600, channel: String = "UCa") = Video(id, title, channel, "قناة", 1_700_000_000_000, sec)
        val all = listOf(v("a", "شرح التوحيد", 200), v("b", "تلاوة"), v("c", "autre", 0), v("d", "x", channel = "UCgone"))
        val old = OldLessons(1, listOf(c), { all }, { q -> all.filter { q in it.title } }, { "تلاوة" in it.title }, { _, ch -> ch?.scholarGroup }, { "ابن باز" })
        io {
            val shelf = old.shelf()
            assertEquals(listOf("a", "c"), shelf.pool.map { it.id }); assertTrue("aqida" in shelf.pool[0].subjects); assertNull(shelf.pool[1].length)
            assertEquals("ابن باز", shelf.scholars.getValue("Ibn Bâz").name("ar")); assertEquals(20, shelf.subjects.size); assertTrue(shelf.books.isEmpty())
            assertEquals(listOf("a"), old.find(Query(seconds = 1 until 300), 10).map { it.id }); assertEquals(listOf("b"), old.find(Query("تلاوة"), 10).map { it.id })
            assertTrue("nobody has looked at the pictures", old.find(Query(scholarSeen = true), 10).isEmpty())
        }
    }

    // ---- what Explorer remembers ----

    @Test fun `marks - written at once, and read by the next start`() {
        val file = settings()
        val first = MarksStore(file, clock) { errors += it }
        io {
            val made = first.load()
            first.addDraw(DrawRecord(10, 1, null, emptyList())) { it }; first.addDraw(DrawRecord(10, 1, "aqida", emptyList())) { it }
            first.addDraw(DrawRecord(10, 1, null, emptyList())) { it } // the same again: not twice
            first.visit(SubjectVisit("aqida", 5)); first.visit(SubjectVisit("aqida", 9)); first.dismiss(Dismissed("a", null, 1)); first.dismiss(Dismissed("b", null, 1)); first.undismiss("a")
            val again = MarksStore(file, clock) { errors += it }.load()
            assertEquals(made.seed, again.seed); assertEquals(made.firstOpenSec, again.firstOpenSec); assertEquals(2, again.draws.size)
            assertEquals(listOf(SubjectVisit("aqida", 9)), again.visits); assertEquals(listOf("b"), again.dismissed.map { it.id })
            assertEquals(first.load(), again)
        }
        assertTrue(errors.isEmpty())
    }

    @Test fun `marks - a damaged line loses only itself, and it is reported`() {
        val file = settings()
        io {
            MarksStore(file, clock).dismiss(Dismissed("a", null, 1)); file.putText("ui2_draws", "[{\"day\":")
            val again = MarksStore(file, clock) { errors += it }.load()
            assertTrue(again.draws.isEmpty()); assertEquals(1, again.dismissed.size); assertEquals(1, errors.size)
        }
    }

    @Test fun `the person, from the real database`() {
        val user = openUser()
        io {
            assertTrue(personOf(user, ZoneId.of("UTC")).first().watched.isEmpty())
            user.user().save(SavedRow(SavedRow.keyOf("book", "UCa:tawhid"), "book", "UCa:tawhid", now, false, "t", null, null, null))
            val p = personOf(user, ZoneId.of("UTC")).first(); assertTrue(p.follows("book", "UCa:tawhid")); assertFalse(p.follows("book", "UCb:tawhid"))
        }
    }

    // ---- names and proofs ----

    @Test fun `names - with or without the article, any language`() {
        assertTrue(NameSearch("faw").finds("Sâlih al-Fawzân")); assertTrue(NameSearch("توحيد").finds("كتاب التوحيد")); assertTrue(NameSearch("tawhid kitab").finds("Kitâb at-Tawhîd"))
        assertFalse(NameSearch("tawhid zzz").finds("Kitâb at-Tawhîd")); assertFalse(NameSearch(" ").finds("a")); assertTrue(NameSearch("--").isEmpty())
    }

    @Test fun `proofs - real files, and all that can go wrong`() = io {
        fun read(name: String) = LessonsTest::class.java.getResource("/scholars/$name")?.readText()
        val files = FileProofs(onError = { errors += it }) { read(it) }
        val page = files.page("S005")!!
        assertEquals(4, page.points.size); assertEquals(8, page.sources.size); assertEquals(9, page.bio.size); assertTrue(errors.isEmpty())
        for (id in listOf("S005", "S034")) for (s in bioSources(files.page(id)!!)) { assertTrue(s.name.isNotBlank()); assertTrue(s.pages.isNotEmpty()) }
        assertNull("no file", files.page("S999")); assertNull("not an identifier", files.page("../index")); assertTrue(errors.isEmpty())
        assertNull(FileProofs(onError = { errors += it }) { "{ broken" }.page("S005")); assertNull("somebody else's", FileProofs(onError = { errors += it }) { read("S034.json") }.page("S005"))
        assertNull(FileProofs(onError = { errors += it }) { throw java.io.IOException("disk") }.page("S005")); assertEquals(3, errors.size)
        assertNotNull(page.points[0].by)
    }
}
