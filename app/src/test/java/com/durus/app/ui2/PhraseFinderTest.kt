package com.durus.app.ui2

import com.durus.app.data.DataTest
import com.durus.app.ui2.data.Answered
import com.durus.app.ui2.data.Load
import com.durus.app.ui2.data.PublishedLessons
import com.durus.app.ui2.data.Query
import com.durus.core.search.Answers
import com.durus.core.search.Topic
import com.durus.core.text.TextNorm
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The search by sentence on what the phone holds: the published catalogue (real SQLite), and any other source. */
class PhraseFinderTest : DataTest() {
    private val db by lazy { World.publish(context).also { d ->
        // As the app writes it: the words and their bare forms.
        val w = d.openHelper.writableDatabase
        World.videos.forEach { v -> w.execSQL("UPDATE video SET norm = ? WHERE id = ?", arrayOf(searchable(v.title, v.titleFr), v.id)) }
        w.execSQL("INSERT INTO video_fts(video_fts) VALUES('rebuild')")
    } }
    private fun searchable(vararg titles: String?) = titles.filterNotNull().flatMap(TextNorm::tokens).flatMap { listOf(it, TextNorm.stem(it)) }.distinct().joinToString(" ")
    private val world by lazy { StudyWorld(File(context.filesDir, "s").apply { mkdirs() }) }
    private fun crossed() = io { withTimeout(15_000) { (world.study.world.first { it is Load.Ready } as Load.Ready).world } }
    private fun onPhone() = io { world.source.value = PublishedLessons(db, 7, { World.at(World.today) / 1000 }); withTimeout(15_000) { (world.study.world.first { it is Load.Ready && it.world.lessons is PublishedLessons } as Load.Ready).world } }
    private fun ids(a: Answered) = a.sections.flatMap { s -> s.hits.map { it.video.id } }

    @Test fun `the published catalogue - one topic, two topics, a scholar`() {
        val w = onPhone()
        suspend fun ask(t: String, f: Query = Query()) = world.study.answer(w, t, f)
        io {
            assertEquals("v6", ids(ask("comment prier pour la pluie")).first())
            val rain = ask("comment prier quand on a peur")
            assertEquals("both first", "v11", rain.sections.first().hits.first().video.id); assertTrue(rain.sections.first().whole)
            assertTrue("then those of prayer alone", ids(rain).containsAll(listOf("v10", "v6")))
            assertEquals("v8", ids(ask("je veux jeûner")).first()); assertEquals("v8", ids(ask("الصيام")).first()); assertEquals("v8", ids(ask("fasting")).first())
            assertEquals("a mistake", "v8", ids(ask("jeunner")).first())
            assertEquals(setOf("v6", "v7", "v11"), ids(ask("abdallah al moutlaq")).toSet())
            assertEquals(setOf("v6", "v11"), ask("la prière avec abdallah al moutlaq").sections.first().hits.map { it.video.id }.toSet())
            assertEquals("the lessons of the book", 12, ids(ask("tawhid")).count { it.startsWith("t") })
            assertEquals("Affiner", setOf("v6", "v11"), ids(ask("prière", Query(seconds = 400 until 600))).toSet())
            assertEquals(emptyList<String>(), ids(ask("prière", Query(channels = emptyList()))))
            assertEquals("Facile pour moi", listOf("v11"), ids(world.study.answer(w, "prière") { it == "v11" }))
        }
    }

    @Test fun `a family name alone is asked, then he is found`() {
        val w = onPhone()
        io {
            val which = world.study.answer(w, "cheikh moutlaq prière").asked
            assertTrue(which.topics.none { it is Topic.Scholar }); assertEquals(1, which.maybe.size)
            val then = world.study.answer(w, which.choosing(which.maybe.single(), "fr"))
            assertEquals(which.maybe.single().id, then.asked.topics.filterIsInstance<Topic.Scholar>().single().scholar.id); assertTrue(then.asked.maybe.isEmpty())
            assertEquals(setOf("v6", "v11"), then.sections.first().hits.map { it.video.id }.toSet())
        }
    }

    @Test fun `nothing answers, and it is said`() {
        val w = onPhone()
        io {
            val a = world.study.answer(w, "voiture électrique")
            assertTrue(a.sections.isEmpty()); assertNull(a.alone); assertTrue(a.asked.notFound.isNotEmpty())
            assertTrue(world.study.answer(w, "").sections.isEmpty()); assertTrue(world.study.answer(w, "\"*( OR NEAR/2 -").sections.isEmpty())
            val half = world.study.answer(w, "jeûne et divorce")
            assertEquals("v8", ids(half).first()); assertTrue("never said to answer all", half.sections.none { it.whole })
        }
    }

    @Test fun `what the person hid is not shown, and the words are coloured`() {
        val w0 = onPhone()
        val a = io { world.study.answer(w0, "prière") }
        val title = "La prière en cas de peur"
        assertEquals(listOf("prière"), Answers.highlights(title, a.asked.topics).map(title::substring))
        world.person.value = world.person.value.copy(hidden = setOf("v11"))
        val w = io { withTimeout(10_000) { (world.study.world.first { it is Load.Ready && "v11" in it.world.person.hidden } as Load.Ready).world } }
        assertTrue("v11" !in ids(io { world.study.answer(w, "prière") }))
    }

    @Test fun `another source answers too`() {
        val w = crossed()
        val a = io { world.study.answer(w, "la prière") }
        assertTrue(a.sections.isNotEmpty())
        val titles = io { w.lessons.titles(ids(a)) }
        assertTrue(titles.isNotEmpty())
    }
}
