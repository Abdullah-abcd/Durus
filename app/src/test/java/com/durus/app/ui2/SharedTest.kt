package com.durus.app.ui2

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.data.DrawPlace
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.screen.belowFlow
import com.durus.app.ui2.screen.bookRef
import com.durus.app.ui2.screen.bookRows
import com.durus.core.rec.OpenedFrom
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** One thing, one place: what is done in Explorer is seen in Aujourd'hui, Mon fil and the player, and the other way round. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SharedTest {
    private val w = Whole(ApplicationProvider.getApplicationContext())
    @After fun close() { assertTrue("${w.errors.map { it.kind + ": " + it.message + " " + it.error }}", w.errors.isEmpty()); w.close() }

    private fun video(id: String) = VideoUi(id, "", "", 0)
    private fun until(what: String, ok: () -> Boolean) { val end = System.nanoTime() + 10_000_000_000; while (!ok()) { if (System.nanoTime() > end) throw AssertionError("never: $what"); Thread.sleep(20) } }

    @Test fun `kept in Explorer, seen in Mon fil and the player, and the other way round`() {
        w.explore { true }; w.day { true }
        w.study.keep(video("v6"), true)
        val l = w.day { it.plannedDay("v6") != null }
        assertNull(l.plannedDay("v6")!!.day); assertTrue(l.ui("v6")!!.kept)
        assertEquals("La prière pour demander la pluie : définition, statut et lieu", w.io { w.data.db.user().allVideoRefs().first() }.single().titleTr)
        w.learner.keep("v7"); w.explore { it.person.isSaved("v6") && it.person.isSaved("v7") }
        // The old interface, and an older version of the app, have them too.
        until("old interface") { w.library.isFavorite("wl:v6") && w.library.isFavorite("wl:v7") }
        assertEquals(setOf("wl:v6", "wl:v7"), w.io { w.old.all() }.map { it.key }.toSet())
        w.learner.remove("v6"); w.explore { !it.person.isSaved("v6") }
        w.study.keep(video("v7"), false); w.day { it.plannedDay("v7") == null }
        // Written after the plan, like the additions above: waited for, not read at once.
        until("gone from the old interface") { w.io { w.old.all() }.isEmpty() }
    }

    @Test fun `kept in the old interface, seen in the new one`() {
        w.library.toggleFavorite(Favorite.watchLater(QueueItem("v6", "x", "y"))); w.day { it.plannedDay("v6") != null }; w.explore { it.person.isSaved("v6") }
        w.learner.remove("v6"); until("away") { !w.library.isFavorite("wl:v6") }
    }

    @Test fun `planned, then taken away in Explorer and put back - the day is not lost`() {
        val day = World.today.plusDays(2)
        w.explore { true }; w.day { true }
        w.learner.schedule("v6", day); w.day { it.plannedDay("v6")?.day == day }; w.explore { it.person.isSaved("v6") }; until("old") { w.library.isFavorite("wl:v6") }
        w.study.keep(video("v6"), false); w.day { it.plannedDay("v6") == null }
        w.study.keep(video("v6"), true); assertEquals(day, w.day { it.plannedDay("v6") != null }.plannedDay("v6")!!.day)
        assertEquals(1, w.io { w.data.db.user().planNow() }.count { it.state == "todo" })
    }

    @Test fun `taken away and put back at once - the finger is faster than the phone, the day is not lost`() {
        val day = World.today.plusDays(2)
        w.explore { true }; w.day { true }
        repeat(40) { i ->
            w.learner.schedule("v6", day); w.day { it.plannedDay("v6")?.day == day }
            // The file is busy (the place of a lesson is being written): both gestures wait behind it.
            val busy = java.util.concurrent.CountDownLatch(1); val held = Thread { w.io { w.library.changePlan(0, null) { p -> busy.await(); p } } }.apply { start() }
            w.study.keep(video("v6"), false); w.study.keep(video("v6"), true)
            if (i % 4 == 0) Thread.sleep(30)
            busy.countDown(); held.join()
            done(w)
            assertEquals("time $i", listOf(day), w.io { w.data.db.user().planNow() }.filter { it.state == "todo" && it.videoId == "v6" }.map { it.day?.let(java.time.LocalDate::parse) })
        }
        repeat(40) { w.learner.keep("v7"); w.learner.remove("v7") }
        w.learner.schedule("v5", day); w.day { it.plannedDay("v5") != null }
        assertTrue("kept then removed: removed", w.io { w.data.db.user().planNow() }.none { it.state == "todo" && it.videoId == "v7" })
    }
    /** Everything touched before is written. */
    private fun done(w: Whole) { val end = java.util.concurrent.CountDownLatch(1); w.study.inOrder("done") { end.countDown() }; assertTrue(end.await(10, java.util.concurrent.TimeUnit.SECONDS)) }

    @Test fun `two touches at once, from two screens, make one line`() {
        w.explore { true }; w.day { true }
        repeat(5) { w.study.keep(video("v6"), true); w.learner.keep("v6") }
        w.io { w.library.flush() }; w.day { it.plannedDay("v6") != null }
        until("written") { w.io { w.data.db.user().planNow() }.count { it.state == "todo" } == 1 }
    }

    @Test fun `a followed book is in Mon fil, a book I own is not`() {
        w.explore { true }; w.day { true }
        w.study.follow("book", "tawhid", true, "x", hasBook = true); w.explore { it.person.saved["book:tawhid"]?.hasBook == true }
        assertTrue(w.day { l -> l.person.saved.any { it.kind == "book" } }.followed.isEmpty())
        w.study.follow("book", bookRef("c1", "tawhid"), true, "x")
        val l = w.day { it.followed.isNotEmpty() }
        assertEquals("c1", l.followed.single().key.channel); assertEquals(12, l.followed.single().videos.size)
        assertTrue("its first lesson is proposed", l.queue.cards.any { it.video.id == "t1" })
        assertEquals("tawhid", bookRows(w.explore { it.person.follows("book", "c1:tawhid") }, setOf("tawhid"), "fr").single().id)
        w.study.follow("book", bookRef("c1", "tawhid"), false); w.day { it.followed.isEmpty() }
    }

    @Test fun `watched - the same place and the same tick everywhere`() {
        w.explore { true }; w.day { true }
        w.watch("v6", 276)
        assertEquals(0.5f, w.day { (it.ui("v6")?.progress ?: 0f) > 0f }.ui("v6")!!.progress, 0.01f); assertEquals(0.5f, w.explore { it.person.part["v6"] != null }.person.part["v6"]!!, 0.05f)
        w.watch("v6", 552, done = true)
        w.day { it.ui("v6")!!.done }; w.explore { it.person.isDone("v6") }
    }

    @Test fun `played from Explorer - the book comes with it, the draw is remembered, then forgotten`() {
        w.explore { true }; w.day { true }
        w.study.play("t2", draw = DrawPlace("t2", "aqida")); until("played") { w.played.size == 1 }
        assertEquals(Learner.bookKey("c1", "tawhid"), w.played[0].key); assertEquals("t2", w.played[0].current!!.videoId)
        assertEquals(DrawPlace("t2", "aqida"), w.day { it.choices.draw != null }.choices.draw)
        w.learner.play("v6", OpenedFrom.RECOMMENDED); w.day { true }; assertEquals("t2", w.learner.now.value!!.choices.draw!!.video)
        w.learner.play("v7", OpenedFrom.PLAN); w.day { it.choices.draw == null }
    }

    @Test fun `a lesson that the catalogue does not know still plays`() {
        w.explore { true }; w.day { true }
        w.learner.play("zz", OpenedFrom.ELSEWHERE, otherwise = QueueContext.single(QueueItem("zz", "Titre", "Chaîne"))); until("played") { w.played.size == 1 }
        assertEquals("Titre", w.played[0].current!!.title)
    }

    @Test fun `under a lesson - the same lines as in Explorer, the next one of the book, the plan`() {
        w.learner.schedule("v7", World.today); w.day { it.plannedDay("v7") != null }; w.explore { it.person.isSaved("v7") }
        val b = w.io { withTimeout(15_000) { belowFlow(w.learner, w.study, "t2").first { it != null }!! } }
        assertEquals("t3", b.under.next!!.video.id); assertEquals("v7", b.under.plan!!.video.id)
        assertTrue(b.under.all.size <= 5); assertEquals("every line has its card", b.under.all.map { it.id }.toSet() + "t2", b.cards.keys)
    }

    @Test fun `the number of new words is the same in the settings and in the path of the day`() {
        // Five new words were already seen tonight: with ten a day five are left, with five a day none.
        w.io { (1..20).forEach { w.data.db.user().insertCard(World.card(it, "v6").copy(id = 0)) }; (1..5).forEach { w.data.db.user().insertReview(com.durus.app.data.userdb.schema.ReviewLogRow(cardId = it.toLong(), at = w.clock.now(), rating = 3, elapsedDays = 0, scheduledDays = 1)) } }
        w.day { it.person.reviews.size == 5 && it.waitingCards == 5 }
        w.io { w.choices.setNewPerDay(5) }; w.day { it.waitingCards == 0 }
    }
}
