package com.durus.app.ui2

import com.durus.app.data.DataTest
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.model.Download
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.changePlanItems
import com.durus.app.ui2.data.ChoiceStore
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.Outside
import com.durus.core.hijri.HijriEvent
import com.durus.core.plan.Planner
import com.durus.core.rec.OpenedFrom
import com.durus.core.util.Clock
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The door between the screens and the data, on real databases and a real settings file. */
class LearnerTest : DataTest() {
    private val catalogue = MutableStateFlow<CatalogDb?>(null)
    private val played = ArrayList<QueueContext>()
    private val store by lazy { ChoiceStore(settings()) }
    private var day: LocalDate = World.today
    private val outside = object : Outside {
        override fun play(list: QueueContext) { played += list }
        override fun download(item: QueueItem) = Unit
        override suspend fun fetchCatalogue() = Unit
    }

    private fun learner(db: UserDb) = Learner(
        scope, MutableStateFlow(db), catalogue, { emptyList() }, store, MutableStateFlow(emptyList<Download>()), MutableStateFlow(true), outside, Clock { World.at(day) }, { World.zone }, { throw it },
    )
    private fun Learner.wait(ok: (Learning) -> Boolean): Learning = io { withTimeout(10_000) { now.first { it != null && ok(it) }!! } }

    private fun publish() = io {
        val db = CatalogDb.build(context)
        val w = db.openHelper.writableDatabase
        fun put(table: String, vararg v: Pair<String, Any?>) = w.insert(table, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, android.content.ContentValues().apply {
            v.forEach { (k, x) -> when (x) { null -> putNull(k); is Int -> put(k, x); is Long -> put(k, x); is Boolean -> put(k, x); else -> put(k, x.toString()) } }
        })
        World.channels.forEach { put("channel", "id" to it.id, "name" to it.name, "name_tr" to it.nameTr, "official" to true, "scholar_id" to it.scholarId, "langs" to it.langs) }
        World.videos.forEach {
            put("video", "id" to it.id, "channel_id" to it.channelId, "title" to it.title, "title_fr" to it.titleFr, "duration_s" to it.durationS, "published_at" to it.publishedAt, "visual" to it.visual,
                "book_id" to it.bookId, "lesson_no" to it.lessonNo, "level" to it.level, "subjects" to it.subjects, "tr" to "", "extra" to false, "norm" to it.title)
        }
        World.books.forEach { put("book", "id" to it.id, "ord" to 1, "title_fr" to it.titleFr, "links" to "[]") }
        put("meta", "key" to com.durus.app.data.catalogdb.CatalogStore.VERSION, "value" to "1")
        put("meta", "key" to com.durus.app.data.catalogdb.CatalogStore.WELCOME, "value" to "v9")
        catalogue.value = db
    }

    @Test fun `a new phone waits for the catalogue, then has a lesson`() {
        val l = learner(openUser())
        assertFalse(l.wait { true }.shelf.here)
        publish()
        assertEquals("v9", l.wait { it.shelf.here }.shelf.welcome)
    }

    @Test fun `the lines of the plan, and their picture kept beside`() {
        publish(); val db = openUser(); val l = learner(db); l.wait { it.shelf.here }
        l.schedule("v6", World.today.plusDays(2)); assertEquals(World.today.plusDays(2), l.wait { it.plannedDay("v6") != null }.plannedDay("v6")!!.day)
        l.later("v6"); assertNull(l.wait { it.plannedDay("v6")?.day == null }.plannedDay("v6")!!.day)
        assertEquals("La prière pour demander la pluie : définition, statut et lieu", io { db.user().allVideoRefs().first() }.single().titleTr)
        l.remove("v6"); l.wait { it.plannedDay("v6") == null }
    }

    @Test fun `the first opening of a day moves what was not watched, the second one changes nothing`() {
        publish(); val db = openUser(); val l = learner(db); l.wait { it.shelf.here }
        io { db.user().changePlanItems(World.at(World.today)) { p -> Planner.schedule(p, "v6", World.today, World.today, 1) } }
        day = World.today.plusDays(1)
        io { l.openDay() }
        assertTrue(l.firstOpening.value)
        assertEquals(day, io { db.user().plan().first { p -> p.any { it.day == day.toString() } } }.single().let { LocalDate.parse(it.day) })
        l.answerEvent(HijriEvent.WHITE_DAYS, false); io { withTimeout(5_000) { store.choices.first { it.answers.size == 1 } } }
        assertFalse(l.firstOpening.value); io { l.openDay() }; assertFalse(l.firstOpening.value)
    }

    @Test fun `a lesson of a book brings the book, another one comes alone`() {
        publish(); val l = learner(openUser()); l.wait { it.shelf.here }
        l.play("t2", OpenedFrom.PLAN); l.play("v6", OpenedFrom.ELSEWHERE)
        assertEquals("book:c1:tawhid", played[0].key); assertEquals(12, played[0].items.size); assertEquals("t2", played[0].current!!.videoId); assertEquals("Kitâb at-Tawhîd", played[0].title)
        assertEquals("v:v6", played[1].key); assertEquals(1, played[1].items.size); assertEquals("صلاة الاستسقاء", played[1].current!!.title)
    }

    @Test fun `the choices survive, and a text of another version is not fatal`() {
        io { store.change { it.copy(level = 2, subjects = setOf("aqida")) }; store.change { it.copy(welcomed = true) } }
        io { store.choices.first() }.let { assertEquals(2, it.level); assertTrue(it.welcomed); assertEquals(setOf("aqida"), it.subjects) }
        val other = settings("other"); io { other.putText(ChoiceStore.NAME, "{oops") }
        assertFalse(io { ChoiceStore(other).choices.first() }.welcomed)
        io { other.putText(ChoiceStore.NAME, """{"welcomed":true,"later":4,"text":"GIANT"}""") }; assertTrue(io { ChoiceStore(other).choices.first() }.welcomed)
    }

    @Test fun `data that cannot be read says so, and trying again works`() {
        var fails = true
        val db = openUser()
        val l = Learner(scope, flow { if (fails) error("disk"); emit(db) }, catalogue, { emptyList() }, store, MutableStateFlow(emptyList()), MutableStateFlow(true), outside, Clock { World.at(day) }, { World.zone }, { })
        io { val job = async { l.now.first { it != null } }
            withTimeout(5_000) { l.broken.first { it } }; fails = false; l.retry(); withTimeout(10_000) { job.await() } }
        assertFalse(l.broken.value)
    }

    @Test fun `a copy saved, then brought back in another phone`() {
        val from = openUser("a.db"); val to = openUser("b.db"); val a = settings("a"); val b = settings("b")
        io { from.user().changePlanItems(1) { Planner.keep(it, "v6", 1) }; ChoiceStore(a).change { it.copy(welcomed = true, subjects = setOf("aqida"), level = 2, reminder = true) }; ChoiceStore(b).change { it.copy(welcomed = true, subjects = setOf("priere"), level = 1) } }
        val file = java.io.File(context.cacheDir, "copy.zip").apply { createNewFile() }; val uri = android.net.Uri.fromFile(file)
        assertTrue(io { com.durus.app.ui2.data.Copies(context, MutableStateFlow(from), a).save(uri, 5) })
        val there = com.durus.app.ui2.data.Copies(context, MutableStateFlow(to), b)
        assertTrue(io { there.restore(uri) })
        assertEquals("v6", io { to.user().planNow() }.single().videoId)
        io { ChoiceStore(b).choices.first() }.let { assertEquals(setOf("aqida", "priere"), it.subjects); assertEquals(1, it.level); assertTrue(it.reminder) }
        file.writeText("not a copy"); assertFalse(io { there.restore(uri) }); assertEquals(1, io { to.user().planNow() }.size)
    }
}
