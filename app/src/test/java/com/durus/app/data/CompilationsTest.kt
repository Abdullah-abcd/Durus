package com.durus.app.data

import com.durus.app.data.model.QueueItem
import com.durus.app.player.LegacyCatalog
import com.durus.core.catalog.CatalogSource
import com.durus.core.catalog.Channel
import com.durus.core.catalog.Compilation
import com.durus.core.catalog.ExtractId
import com.durus.core.catalog.Segment
import com.durus.core.catalog.Video
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import com.durus.app.ui2.data.KnownSubjects
import org.junit.Test

/** The real file that comes with the app, and who may play what. */
class CompilationsTest {
    private val app = InTheApp { File("src/main/assets/compilations.json").readText() }
    private val here = Compilations({ null }, app)

    @Test fun `the file of the app, and every extract may play`() = runBlocking {
        val all = here.all()
        assertEquals(setOf("arabe-1", "arabe-2", "arabe-3", "arabe-4", "arabe-5", "priere-1", "jeune-1", "femmes-1", "hajj-1", "audela-1", "fiqh-1", "hadith-1", "aqida-1", "tafsir-1"), all.map { it.id }.toSet())
        assertEquals(14 to 60, all.size to all.sumOf { it.segments.size })
        val subjects = KnownSubjects.all.map { it.id }.toSet()
        for (c in all) {
            assertTrue(c.id, c.titleFr!!.isNotBlank() && c.titleEn!!.isNotBlank() && c.titleAr!!.isNotBlank()); assertTrue("${c.id}: ${c.subject} is a subject of the app", c.subject in subjects)
            c.segments.forEachIndexed { i, s ->
                assertTrue("${c.id} $i has its scholar and its name", !s.scholar.isNullOrBlank() && !s.labelFr.isNullOrBlank())
                assertTrue("${c.id} $i: ${s.e - s.s} s", s.s >= 0 && s.e - s.s in 20..300)
                val id = ExtractId.of(c, i); assertEquals(id, (here.authorize(id) as Outcome.Ok).value.extract)
            }
        }
    }

    @Test fun `moved, longer, or of another compilation - refused`() = runBlocking {
        val id = ExtractId.of(here.all().first(), 0)
        for (other in listOf(id.copy(endSec = id.endSec + 1), id.copy(startSec = 0), id.copy(index = 1), id.copy(index = 99), id.copy(compilation = "priere-1"), id.copy(compilation = "none"), id.copy(video = "aaaaaaaaaaa")))
            assertTrue("$other", here.authorize(other) is Outcome.Fail)
    }

    @Test fun `outside its compilation, its video does not play`() = runBlocking {
        val catalog = LegacyCatalog({ emptyMap() }, { null }, { null }, { Outcome.Fail(Failure("network", "")) }, extract = here::authorize)
        val id = ExtractId.of(here.all().first(), 0)
        assertTrue(catalog.permit(QueueItem(id.toString(), "", ""), false) is Outcome.Ok)
        assertFalse(catalog.permit(QueueItem(id.video, "", ""), false) is Outcome.Ok)
        assertFalse(catalog.permit(QueueItem(id.copy(endSec = 9_999).toString(), "", ""), true) is Outcome.Ok)
    }

    @Test fun `once the catalogue has some, only its own`() = runBlocking {
        val first = app.all().first().segments.first()
        val new = Compilation("new", titleFr = "Neuve", subject = "prayer", segments = listOf(first.copy(scholar = null), Segment("aaaaaaaaaaa", 1, 9)))
        val list = ArrayList<Compilation>()
        val published = object : CompilationSource {
            override suspend fun all() = list
            override val catalog = object : CatalogSource {
                override suspend fun channel(id: String): Channel? = null
                override suspend fun video(id: String): Video? = null
                override suspend fun extraVideo(id: String): Video? = null
                override suspend fun compilation(id: String) = list.firstOrNull { it.id == id }
            }
        }
        val both = Compilations({ published }, app)
        val old = ExtractId.of(app.all().first(), 0)
        assertEquals(14, both.all().size); assertTrue(both.authorize(old) is Outcome.Ok)
        list += new
        assertEquals(listOf("new"), both.all().map { it.id }); assertTrue("taken away", both.authorize(old) is Outcome.Fail); assertTrue(both.authorize(ExtractId.of(new, 1)) is Outcome.Ok)
        assertEquals("the name comes from the app when the catalogue has none", listOf(first.scholar, null), both.get("new")!!.segments.map { it.scholar })
    }

    @Test fun `a broken file is no compilation, not a crash`() = runBlocking {
        assertEquals(emptyList<Compilation>(), Compilations({ null }, InTheApp { "{ not json" }).all()); assertEquals(emptyList<Compilation>(), Compilations.None.all())
    }
}
