package com.durus.app.ui2

import com.durus.app.data.DataTest
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.DayNow
import com.durus.app.ui2.data.DayThreads
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.NoThread
import com.durus.app.ui2.data.Person
import com.durus.app.ui2.data.Shares
import com.durus.app.ui2.data.Shelf
import com.durus.core.day.DayThread
import com.durus.core.day.StepKind
import com.durus.core.util.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** « Le fil d'aujourd'hui », with the real settings file. The rules themselves are tested in :core. */
class DayThreadsTest : DataTest() {
    private val store by lazy { settings() }
    private val learning = MutableStateFlow<Learning?>(World.learning(Person()))
    private val shares = MutableStateFlow(Shares())
    private fun days() = DayThreads(store, learning, shares)
    private fun DayThreads.wait(ok: (DayNow) -> Boolean) = io { withTimeout(10_000) { now.first { it != null && ok(it) }!! } }
    private fun DayThreads.thread(ok: (DayThread) -> Boolean = { true }) = wait { it.thread?.let(ok) == true }.thread!!

    @Test fun `made once, the same after a restart and when something is watched`() {
        val first = days().thread()
        assertTrue(first.lessons.isNotEmpty()); assertTrue(first.total <= 15 * 1.15)
        assertEquals(first, days().thread())
        shares.value = Shares(withoutText = first.lessons.mapNotNull { it.videoId }.toSet())
        assertEquals("learned meanwhile that it has no text: the day is not changed", first, days().thread())
        val short = first.steps.first { it.kind == StepKind.SHORT }
        learning.value = World.learning(Person(progress = listOf(World.place(short.videoId!!, 1f, 0)), journal = listOf(World.journal(0, "lesson_done", short.videoId!!))))
        val then = days().thread { t -> t.steps.any { it.done } }
        assertEquals(first.steps.map { it.videoId }, then.steps.map { it.videoId })
    }

    @Test fun `another time keeps what is done, a small day lasts a day`() {
        val d = days(); val first = d.thread()
        val done = first.steps.first { it.kind == StepKind.SHORT }.videoId!!
        learning.value = World.learning(Person(progress = listOf(World.place(done, 1f, 0)), journal = listOf(World.journal(0, "lesson_done", done))))
        d.thread { t -> t.steps.any { it.done } }
        io { d.setMinutes(30) }
        val more = d.thread { it.ask.minutes == 30 }
        assertTrue(more.steps.any { it.done && it.videoId == done }); assertTrue(more.total > first.total)
        val day = World.today.toEpochDay()
        io { d.setSmall(day, true) }; assertTrue(d.thread { it.small }.steps.any { it.done })
        io { d.setSmall(day, false) }; assertEquals(30, d.thread { !it.small }.ask.minutes)
        io { d.setSmall(day, true) }
        learning.value = World.learning(Person(), today = World.today.plusDays(1))
        assertFalse(d.thread { it.day == day + 1 }.small)
    }

    @Test fun `without a catalogue or without Internet there is no thread, and none is kept`() {
        val d = days()
        learning.value = World.learning(Person(), Shelf()); assertNull(d.wait { !it.learning.shelf.here }.thread)
        learning.value = World.learning(Person(), online = false); assertNull(d.wait { !it.learning.online }.thread)
        assertNull(io { store.text(DayThreads.THREADS) })
        learning.value = World.learning(Person(), online = false, downloads = listOf(World.saved("v8")))
        assertEquals(listOf("v8"), d.thread().lessons.map { it.videoId })
    }

    /** Once a minute the day is read; the clock may be ahead of it. */
    @Test fun `just after midnight - the words and the small day of yesterday do not count`() {
        val tomorrow = World.today.plusDays(1)
        val p = Person(journal = (1..8).map { World.journal(0, "card_review", "card$it") } + World.journal(1, "listen", "v1"))
        fun at(today: java.time.LocalDate, now: java.time.LocalDate) = World.learning(p, today = today).let { l -> Learning(p, l.shelf, l.choices, l.downloads, true, "fr", today, Clock { World.at(now, 0) }, World.zone) }
        learning.value = at(World.today, World.today)
        val d = days(); assertTrue(d.thread().steps.any { it.kind == StepKind.WORDS && it.done })
        io { d.setSmall(World.today.toEpochDay(), true) }; assertTrue(d.thread { it.small }.small)
        learning.value = at(World.today, tomorrow)
        val t = d.thread { it.day == tomorrow.toEpochDay() }
        assertFalse(t.small); assertTrue(t.steps.none { it.done })
        learning.value = at(tomorrow, tomorrow)
        assertEquals(t, d.wait { it.learning.today == tomorrow }.thread)
    }

    @Test fun `offline with one lesson begun, and Internet is never accused when the lessons are known`() {
        val d = days()
        for (minutes in listOf(5, 15)) {
            io { store.putText(DayThreads.THREADS, null); d.setMinutes(minutes) }
            learning.value = World.learning(Person(progress = listOf(World.place("v9", 0.5f)), journal = listOf(World.journal(1, "listen", "v9"))), online = false, downloads = listOf(World.saved("v9")))
            assertEquals(listOf("v9"), d.thread { it.ask.minutes == minutes }.lessons.map { it.videoId })
        }
        io { store.putText(DayThreads.THREADS, null) }
        learning.value = World.learning(Person(), online = false); assertEquals(NoThread.LESSON, d.wait { it.thread == null }.why)
        learning.value = World.learning(Person(), Shelf(), online = false); assertEquals(NoThread.CATALOGUE, d.wait { !it.learning.shelf.here }.why)
    }

    @Test fun `made offline, completed when Internet is back, and kept so`() {
        val p = Person(journal = listOf(World.journal(1, "listen", "v1")))
        fun phone(online: Boolean) = World.learning(p, online = online, downloads = listOf(World.saved("v8")))
        learning.value = phone(false); val d = days(); io { d.setMinutes(30) }
        val first = d.thread { it.ask.minutes == 30 }; assertEquals(listOf("v8"), first.lessons.map { it.videoId })
        learning.value = phone(true); val then = d.thread { it.lessons.size > 1 }
        assertTrue(then.steps.containsAll(first.steps)); assertTrue(then.total <= 34)
        learning.value = phone(false); assertEquals(then, days().wait { !it.learning.online }.thread)
    }

    @Test fun `eight days are kept, and a damaged text starts again`() {
        val d = days()
        repeat(12) { n -> learning.value = World.learning(Person(), today = World.today.plusDays(n.toLong())); d.thread { it.day == World.today.plusDays(n.toLong()).toEpochDay() } }
        assertEquals(8, Regex("\"day\":").findAll(io { store.text(DayThreads.THREADS) }!!).count())
        io { store.putText(DayThreads.THREADS, "{damaged"); store.putText(DayThreads.CHOICE, "[]") }
        assertNotNull(days().thread()); assertEquals(DayThreads.Choice(), io { d.choice.first() })
    }

    @Test fun `the subjects of the person`() {
        learning.value = World.learning(Person(), choices = Choices(subjects = setOf("priere"), subjectsAsked = true))
        val t = days().thread()
        assertEquals(setOf("priere"), t.ask.subjects); assertTrue(t.lessons.any { s -> World.videos.first { it.id == s.videoId }.subjects.contains("priere") })
    }
}
