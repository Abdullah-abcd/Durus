package com.durus.core.day

import com.durus.core.plan.PlanItem
import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.rank.Library
import com.durus.core.rank.PARIS
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.SeriesKey
import com.durus.core.rank.Taste
import com.durus.core.rank.VideoRef
import com.durus.core.rank.Watched
import com.durus.core.rank.book
import com.durus.core.rank.video
import com.durus.core.util.Clock
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** One person and their phone, day after day. */
private class Life(val videos: List<RankedVideo>, var ask: DayAsk = DayAsk(15), var follow: SeriesKey? = null) {
    var day: LocalDate = LocalDate.parse("2026-12-24")
    val journal = ArrayList<JournalEntry>()
    val watched = LinkedHashMap<String, Watched>()
    var plan = emptyList<PlanItem>()
    val dismissed = ArrayList<VideoRef>()
    var due = 0
    var reviewed = 0
    var threads = emptyList<DayThread>()
    var online = true
    var inPhone = emptySet<String>()
    var noText = emptySet<String>()
    val now get() = day.atTime(LocalTime.NOON).atZone(PARIS).toInstant().toEpochMilli()

    fun library() = Library(videos, watched.values.toList(), plan.filter { it.todo }.map { VideoRef(it.videoId) }, dismissed)
    fun cards() = DayCards(due, reviewed)
    fun open(): DayThread {
        val l = library()
        val t = DayPlanner(l, Taste(likedSubjects = ask.subjects), plan, listOfNotNull(follow?.let(l::track)), journal, cards(), ask, threads, Clock { now }, PARIS,
            playable = { online || it.id in inPhone }, hasText = { if (it in noText) false else null }, online = online).today()
        if (t.lessons.isNotEmpty()) threads = threads.filter { it.day != t.day }.takeLast(7) + t
        return t
    }
    fun past(days: Long = 1) = journal.add(JournalEntry(day.minusDays(days), JournalType.LISTEN, "old", 300))
    fun watchTo(id: String, ms: Long) {
        val v = videos.first { it.id == id }
        val done = ms >= v.length!! * 1000L - 5_000
        watched[id] = Watched(id, ms, done || watched[id]?.done == true, now)
        journal += JournalEntry(day, JournalType.LISTEN, id, 300, now)
        if (done) journal += JournalEntry(day, JournalType.LESSON_DONE, id, 0, now)
    }
    fun finish(id: String) = watchTo(id, videos.first { it.id == id }.length!! * 1000L)
    fun review(n: Int) { val k = minOf(n, due); due -= k; reviewed += k; repeat(k) { journal += JournalEntry(day, JournalType.CARD_REVIEW, "card$it", 0, now) } }
    fun step(s: DayStep) { if (s.kind == StepKind.WORDS) review(s.cards - reviewed) else if (s.untilMs != null) watchTo(s.videoId!!, s.untilMs) else finish(s.videoId!!) }
    fun sleep(days: Long = 1) { day = day.plusDays(days); reviewed = 0 }
}

class DayThreadTest {
    private val catalogue = (1..40).map { video("s$it", min = 3 + it % 7, scholar = "S${it % 9}", subjects = listOf(listOf("aqida", "fiqh", "seerah")[it % 3])) } +
        (1..40).map { video("m$it", min = 10 + it % 11, scholar = "S${it % 9}", subjects = listOf(listOf("aqida", "fiqh", "seerah")[it % 3])) } +
        (1..30).map { video("b$it", min = 25 + it * 2, scholar = "S${it % 9}", subjects = listOf(listOf("aqida", "fiqh", "seerah")[it % 3])) }
    private val lessons = (1..20).map { video("L$it", channel = "ch", scholar = "S1", min = 45, book = "tawhid", lesson = it, subjects = listOf("aqida")) }
    private val key = SeriesKey("ch", "tawhid")
    private fun life(ask: DayAsk = DayAsk(15), follow: SeriesKey? = null) = Life(catalogue + lessons, ask, follow).apply { past(); due = 12 }
    private fun DayThread.kinds() = steps.map { it.kind }
    private val normal = listOf(StepKind.SHORT, StepKind.LONG, StepKind.WORDS)

    @Test fun `three steps, the book in pieces, frozen for the day`() {
        val p = life(DayAsk(30), key)
        val t = p.open()
        assertEquals(normal, t.kinds())
        val (short, long, words) = t.steps
        assertTrue(p.videos.first { it.id == short.videoId }.length!! <= 600)
        assertFalse("another subject than the long one", "aqida" in p.videos.first { it.id == short.videoId }.subjects)
        assertEquals("L1", long.videoId)
        assertTrue(long.piece && long.minutes % 5 == 0 && long.minutes >= 10)
        assertEquals(12, words.cards)
        p.watched["s39"] = Watched("s39", 400_000, true, 0) // whatever happens elsewhere
        assertEquals(t.steps, p.open().steps)
        p.watchTo("L1", long.untilMs!!)
        assertEquals(listOf(false, true, false), p.open().steps.map { it.done })
        p.watchTo("L1", 90_000)
        assertTrue("going back takes nothing away", p.open().steps[1].done)
        p.step(short); p.step(words)
        val end = p.open()
        assertTrue(end.finished)
        assertNull(end.next())
        p.due = 30
        assertTrue("nothing is added after the end", p.open().finished)
    }

    @Test fun `a book goes on the next day from where it was`() {
        val p = life(DayAsk(30), key)
        val until = p.open().steps[1].untilMs!!
        p.watchTo("L1", until)
        p.sleep()
        val next = p.open().steps.first { it.kind == StepKind.LONG }
        assertEquals("L1" to until, next.videoId to next.fromMs)
        assertEquals(next.minutes, next.minutesLeft(p.library(), p.cards()))
        p.finish("L1"); p.sleep()
        assertEquals("L2", p.open().steps.first { it.kind == StepKind.LONG }.videoId)
    }

    @Test fun `five minutes`() {
        val p = life(DayAsk(5))
        repeat(3) {
            val t = p.open()
            assertEquals(listOf(StepKind.SHORT, StepKind.WORDS), t.kinds())
            assertEquals(5, t.steps[1].cards)
            assertTrue(t.total <= 5.75)
            assertEquals("one day in three", t.day % 3 == 0L, t.bonus != null)
            p.due = 12; p.sleep()
            p.past()
        }
    }

    @Test fun `first day`() {
        val p = life(DayAsk(60)).apply { journal.clear(); due = 5 }
        val t = p.open()
        assertTrue(t.firstDay)
        assertEquals(listOf(StepKind.SHORT, StepKind.WORDS), t.kinds())
        assertEquals(5, t.steps[1].cards)
    }

    @Test fun `more time keeps what is done`() {
        val p = life(DayAsk(15))
        val t = p.open()
        p.step(t.steps[0]); p.step(t.steps[1])
        p.ask = DayAsk(60)
        val more = p.open()
        assertEquals(t.lessons.map { it.videoId }, more.lessons.take(2).map { it.videoId })
        assertTrue(more.lessons.take(2).all { it.done })
        assertFalse(more.finished)
        assertTrue(more.total <= 69 && more.steps.size <= 4)
        assertEquals(StepKind.WORDS, more.steps.last().kind)
    }

    @Test fun `a piece begun this morning keeps its beginning`() {
        val p = life(DayAsk(30), key)
        val long = p.open().steps[1]
        p.watchTo("L1", 8 * 60_000)
        p.ask = DayAsk(60)
        val more = p.open().steps.first { it.kind == StepKind.LONG }
        assertEquals("L1" to 0L, more.videoId to more.fromMs)
        assertTrue(more.minutes > long.minutes)
        assertEquals(more.minutes - 8, more.minutesLeft(p.library(), p.cards()))
    }

    @Test fun `another subject after the end adds one step`() {
        val p = life(DayAsk(15, setOf("aqida")))
        p.open().steps.forEach(p::step)
        val end = p.open()
        assertTrue(end.finished)
        p.ask = p.ask.copy(subjects = setOf("seerah"))
        val t = p.open()
        assertEquals(end.steps.size + 1, t.steps.size)
        val added = t.steps.single { !it.done }
        assertEquals(listOf("seerah"), p.videos.first { it.id == added.videoId }.subjects)
    }

    @Test fun `another subject before the start changes the lessons`() {
        val p = life(DayAsk(30, setOf("aqida")))
        fun long() = p.open().steps.first { it.kind == StepKind.LONG }.videoId.let { id -> p.videos.first { it.id == id }.subjects.single() }
        assertEquals("aqida", long())
        p.ask = DayAsk(30, setOf("fiqh"))
        assertEquals("fiqh", long())
    }

    @Test fun `small day and back to the full thread`() {
        val p = life(DayAsk(30), key)
        val full = p.open()
        p.step(full.steps[0])
        p.ask = p.ask.copy(small = true)
        val small = p.open()
        assertTrue(small.small && small.steps[0].done && small.steps.none { it.kind == StepKind.LONG })
        p.ask = p.ask.copy(small = false, full = true)
        assertEquals(full.steps.map { it.videoId }, p.open().steps.map { it.videoId })
    }

    @Test fun `after three days away the day is small, unless the full one is asked for`() {
        val p = life(DayAsk(30), key).apply { journal.clear(); past(3); due = 80 }
        val t = p.open()
        assertTrue(t.comesBack && t.small && t.total <= 5)
        p.review(2) // what is done today does not end the return
        assertTrue(p.open().small)
        p.ask = p.ask.copy(full = true)
        val full = p.open()
        assertTrue(full.comesBack && !full.small)
        assertEquals(10, full.steps.last().cards)
        assertFalse(life().apply { journal.clear(); past(2) }.open().comesBack)
    }

    @Test fun `a short lesson finished before counts`() {
        val p = life(DayAsk(15))
        p.finish("s5")
        val t = p.open()
        assertEquals("s5" to true, t.steps[0].videoId to t.steps[0].done)
        assertEquals(normal, t.kinds())
    }

    @Test fun `never a lesson known to have no text while another exists`() {
        val p = life(DayAsk(30)).apply { noText = catalogue.map { it.id }.filter { it != "s6" && it != "m6" }.toSet() + lessons.map { it.id } }
        assertEquals(setOf("s6", "m6"), p.open().lessons.map { it.videoId }.toSet())
        p.noText = (catalogue + lessons).map { it.id }.toSet(); p.sleep()
        assertEquals("not empty when the phone knows of none", 2, p.open().lessons.size)
    }

    @Test fun `a dismissed step is replaced, the others stay`() {
        val p = life(DayAsk(30), key)
        val t = p.open()
        p.dismissed += VideoRef(t.steps[0].videoId!!)
        val after = p.open()
        assertNotEquals(t.steps[0].videoId, after.steps[0].videoId)
        assertEquals(t.steps.drop(1), after.steps.drop(1))
    }

    @Test fun `planned for today first, planned for later never`() {
        val p = life(DayAsk(30))
        p.plan = listOf(PlanItem("s1", p.day), PlanItem("m3", p.day), PlanItem("s2", p.day.plusDays(1)))
        val t = p.open()
        assertEquals(listOf("s1", "m3"), t.lessons.take(2).map { it.videoId })
        assertTrue(t.lessons.none { it.videoId == "s2" })
    }

    @Test fun `offline with nothing in the phone gives no lesson and keeps nothing`() {
        val p = life(DayAsk(30)).apply { online = false }
        assertTrue(p.open().lessons.isEmpty())
        p.online = true
        assertEquals(normal, p.open().kinds())
    }

    @Test fun `begun offline, completed once when Internet is back`() {
        val p = life(DayAsk(30), key).apply { online = false; inPhone = setOf("s3") }
        val first = p.open()
        assertEquals(listOf("s3", null), first.steps.map { it.videoId }); assertEquals(first, p.open())
        p.watchTo("s3", 90_000); p.online = true
        val t = p.open()
        assertEquals("nothing leaves, nothing moves", first.steps, t.steps.filter { s -> s in first.steps })
        assertEquals("the book is back", listOf("s3", "L1", null), t.steps.map { it.videoId })
        assertTrue(t.total in 20..34)
        p.online = false; assertEquals("frozen", t, p.open()); p.online = true; assertEquals("once", t, p.open())
        p.finish("s3"); assertEquals(t.steps.map { it.videoId }, p.open().steps.map { it.videoId })
    }

    @Test fun `finished offline, the day stays finished`() {
        val p = life(DayAsk(30)).apply { online = false; inPhone = setOf("s3") }
        p.open().steps.forEach(p::step); val end = p.open(); assertTrue(end.finished)
        p.online = true
        assertTrue(p.open().finished); assertEquals(end.steps, p.open().steps)
    }

    @Test fun `what is done offline stays done when the rest comes`() {
        for (minutes in listOf(15, 30, 60)) {
            val p = life(DayAsk(minutes)).apply { online = false; inPhone = setOf("s3") }
            p.step(p.open().steps[0]); val before = p.open(); p.online = true
            val t = p.open()
            assertTrue("$minutes", t.steps.first().done && t.steps.first() == before.steps.first() && t.steps.size > before.steps.size && t.steps.size <= 4)
            assertTrue("$minutes: ${t.total}", t.total <= minutes * DayPlanner.OVER)
        }
    }

    @Test fun `one lesson that can be played is enough - begun, planned for later, or from the middle of a book`() {
        for (minutes in listOf(5, 15, 30, 60)) for (video in listOf("s3", "m5", "b9", "L7")) for (on in listOf(true, false)) for (kind in 0..2) {
            val at = "$minutes $video $on $kind"
            val p = life(DayAsk(minutes)).apply { online = on; inPhone = setOf(video) }.let { if (on) Life(it.videos.filter { v -> v.id == video }, it.ask).apply { past(); due = 12 } else it }
            if (kind == 0) p.watched[video] = Watched(video, 120_000, false, p.now - 86_400_000)
            if (kind == 1) p.plan = listOf(PlanItem(video, p.day.plusDays(2)))
            val t = p.open()
            assertEquals(at, listOf(video), t.lessons.map { it.videoId })
            assertTrue("$at: ${t.total}", t.total <= minutes * DayPlanner.OVER)
            if (kind == 0) assertEquals(at, 120_000L, t.lessons.single().fromMs)
            p.step(t.lessons.single()); assertTrue(at, p.open().lessons.single().done)
        }
    }

    /** Anything can happen during a day: other minutes, other subjects, a small day, Internet that comes and goes. */
    @Test fun `twelve gestures at random - never more than four steps, nothing done leaves, a lesson while there is one`() {
        val names = listOf("aqida", "fiqh", "seerah")
        repeat(4_000) { seed ->
            val r = Random(seed)
            val pool = when (r.nextInt(5)) { 0 -> catalogue.shuffled(r).take(1 + r.nextInt(4)); 1 -> catalogue.filter { it.id[0] == 'b' }.take(3); 2 -> lessons.take(3); else -> catalogue + lessons }
            val p = Life(pool, DayAsk(listOf(5, 15, 30, 60)[r.nextInt(4)], if (r.nextBoolean()) setOf(names[r.nextInt(3)]) else emptySet()), if (r.nextInt(3) == 0 && pool.any { it.book != null }) key else null)
            if (r.nextInt(5) != 0) p.past(1L + r.nextInt(6))
            p.due = r.nextInt(30)
            p.inPhone = pool.shuffled(r).take(r.nextInt(4)).mapTo(HashSet()) { it.id }; p.online = r.nextInt(3) > 0
            val log = StringBuilder("seed $seed ${pool.size} ${p.ask}")
            repeat(12) {
                val before = p.threads.lastOrNull { it.day == p.day.toEpochDay() }
                val t = p.open()
                log.append("\n " + t.steps.joinToString { "${it.kind}:${it.videoId ?: it.cards}/${it.minutes}${if (it.done) "x" else ""}" } + " [${t.minutes} online=${p.online}]")
                val open = p.videos.filter { !p.library().isDone(it) && (p.online || it.id in p.inPhone) }
                assertTrue("no lesson: $log", t.lessons.isNotEmpty() || open.isEmpty())
                assertTrue("too many: $log", t.steps.size <= DayPlanner.MOST_STEPS)
                assertEquals("twice: $log", t.lessons.size, t.lessons.map { it.videoId }.toSet().size)
                if (t.steps.none { it.done }) assertTrue("too long: $log", t.total <= t.minutes * DayPlanner.OVER)
                before?.steps?.filter { it.done }?.forEach { s -> assertTrue("$s left: $log", t.steps.any { it.kind == s.kind && it.videoId == s.videoId && it.done }) }
                if (before != null && before.ask == t.ask) { assertTrue("finished no more: $log", !before.finished || t.finished); assertTrue("a step left: $log", t.steps.map { it.videoId }.containsAll(before.steps.map { it.videoId })) }
                when (r.nextInt(7)) {
                    0, 1 -> t.next()?.let { p.step(it); log.append(" do ${it.videoId ?: "words"}") }
                    2 -> p.ask = p.ask.copy(minutes = listOf(5, 15, 30, 60)[r.nextInt(4)])
                    3 -> { val s = r.nextBoolean(); p.ask = p.ask.copy(small = s, full = !s) }
                    4 -> p.ask = p.ask.copy(subjects = setOf(names[r.nextInt(3)]))
                    5 -> { p.sleep(1L + r.nextInt(4)); p.ask = p.ask.copy(small = false, full = false); p.due += r.nextInt(8); log.append(" sleep") }
                    else -> p.online = !p.online
                }
            }
        }
    }

    @Test fun `only long lessons`() {
        val p = Life(listOf(video("x", min = 60), video("y", min = 90)), DayAsk(5)).apply { past() }
        val s = p.open().steps.single()
        assertEquals(StepKind.SHORT to true, s.kind to s.piece)
        assertTrue(s.minutes <= 5)
        p.ask = DayAsk(15)
        assertTrue(p.open().total <= 17)
    }

    @Test fun `kept on the phone and read again`() {
        val t = life(DayAsk(30), key).open()
        assertEquals(t, Json.decodeFromString(DayThread.serializer(), Json.encodeToString(DayThread.serializer(), t)))
    }

    /** §12 : sixty days, for each choice of time and four ways of living. */
    @Test fun `sixty days - never empty, never too long, nothing twice`() {
        for (minutes in listOf(5, 15, 30, 60)) for (style in 0..3) for (seed in 1..3) {
            val r = Random(seed * 100L + style)
            val scholars = (1..15).map { "S$it" }
            val subjects = listOf("aqida", "fiqh", "seerah", "tafsir", "akhlaq", "hajj")
            val videos = (1..900).map { i -> video("v$i", visual = "VFPT?"[r.nextInt(5)].toString(), scholar = scholars.random(r).takeIf { r.nextInt(8) > 0 }, min = listOf(1, 2, 3, 4, 6, 9, 14, 19, 28, 47, 95)[r.nextInt(11)],
                subjects = listOf(subjects.random(r)), group = if (i % 17 == 0) "v${i - 1}" else null) } +
                (1..25).map { video("L$it", channel = "ch", scholar = "S1", min = listOf(8, 35, 52, 70)[it % 4], book = "tawhid", lesson = it, subjects = listOf("aqida")) }
            val p = Life(videos, DayAsk(minutes, setOf("aqida")), key.takeIf { style % 2 == 0 }).apply { due = 20 }
            val name = "T=$minutes style=$style seed=$seed"
            val shorts = HashMap<String, Long>()
            var pieces = 0
            for (n in 0 until 60) {
                val at = "$name day $n"
                p.ask = DayAsk(minutes, setOf("aqida"), small = style == 3 && n % 10 == 4)
                val t = p.open()
                assertTrue("$at: empty", t.lessons.isNotEmpty())
                assertTrue("$at: ${t.steps.size} steps", t.steps.size <= DayPlanner.MOST_STEPS)
                assertTrue("$at: ${t.total} min for ${t.minutes}: ${t.steps}", t.total <= t.minutes * DayPlanner.OVER)
                val keys = t.lessons.map { s -> p.library().find(s.videoId!!)!!.key }
                assertEquals("$at: twice the same", keys.size, keys.toSet().size)
                t.lessons.forEach { s ->
                    val v = p.library().find(s.videoId!!)!!
                    val sec = if (s.piece) ((s.untilMs!! - s.fromMs) / 1000).toInt() else v.length!! - (s.fromMs / 1000).toInt()
                    assertTrue("$at: $s lasts $sec s", sec <= s.minutes * 60 + 59)
                    if (s.piece) { pieces++; assertTrue("$at: $s", s.untilMs!! <= v.length!! * 1000L && (s.minutes >= 10 || t.minutes == 5)) }
                    if (s.kind == StepKind.SHORT) shorts[v.key]?.let { before -> assertTrue("$at: ${v.id} again after ${t.day - before} days", t.day - before > DayPlanner.REST_DAYS) }
                    if (s.kind == StepKind.SHORT) shorts[v.key] = t.day
                }
                assertEquals("$at: not frozen", t, p.open())
                when (style) {
                    0 -> t.steps.forEach(p::step)
                    1 -> t.steps.take(1 + r.nextInt(t.steps.size)).forEach(p::step)
                    2 -> t.lessons.forEach { s -> if (r.nextBoolean()) p.step(s) else p.watchTo(s.videoId!!, s.fromMs + 120_000 + r.nextInt(60_000)) }
                    else -> t.steps.shuffled(r).take(2).forEach(p::step)
                }
                if (style == 0) assertTrue("$at: does not finish", p.open().finished)
                p.due += r.nextInt(25)
                p.sleep(if (style == 3 && n % 13 == 12) 5 else 1)
            }
            if (minutes >= 15) assertTrue("$name: no piece at all", pieces > 0)
        }
    }

    @Test fun `« Petit jour » by mistake - what was watched still counts`() {
        val p = life(DayAsk(30), key); val before = p.open(); val long = before.steps.first { it.kind == StepKind.LONG }
        fun small() { p.ask = p.ask.copy(small = true, full = false); assertTrue(p.open().steps.none { it.kind == StepKind.LONG }); p.open() }
        fun full(): DayThread { p.ask = p.ask.copy(small = false, full = true); return p.open() }
        p.watchTo(long.videoId!!, long.untilMs!! - 120_000)
        repeat(2) { small(); val back = full().steps.first { it.kind == StepKind.LONG }; assertEquals(long, back); assertEquals(2, back.minutesLeft(p.library(), p.cards())) }
        assertEquals("kept on the phone too", p.threads, Json.decodeFromString<List<DayThread>>(Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(DayThread.serializer()), p.threads)))
        small(); p.watchTo(long.videoId, long.untilMs); p.open(); val end = full()
        assertEquals("finished meanwhile", listOf(long.copy(done = true)), end.steps.filter { it.kind == StepKind.LONG }); assertTrue(end.steps.size <= 4)
        // The short one, 8 minutes of 10.
        val q = life(DayAsk(30), key); val short = q.open().steps.first { it.kind == StepKind.SHORT }; q.watchTo(short.videoId!!, 120_000)
        q.ask = q.ask.copy(small = true); q.open(); q.ask = q.ask.copy(small = false, full = true)
        assertEquals(short.videoId, q.open().steps.first { it.kind == StepKind.SHORT }.videoId)
        // Another subject, then the full thread: what was not begun does not come back.
        val r = life(DayAsk(30, setOf("fiqh"))); r.open(); r.ask = r.ask.copy(small = true); r.open(); r.ask = r.ask.copy(subjects = setOf("seerah")); assertTrue(r.open().aside.isEmpty())
    }

    @Test fun `less time than what was watched - done at once`() {
        val p = life(DayAsk(60), key); val long = p.open().steps.first { it.kind == StepKind.LONG }
        p.watchTo(long.videoId!!, 25 * 60_000); p.ask = DayAsk(15); val t = p.open()
        assertTrue(t.steps.first { it.kind == StepKind.LONG }.done); assertEquals(t, p.open())
    }
}
