package com.durus.core.discover

import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.rank.*
import com.durus.core.util.Clock
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

private val SUBJECTS = listOf("aqida", "fiqh", "tafsir", "hadith", "sira", "manhaj", "reminders", "prayer", "fasting", "family", "arabic")
private val NEAR = mapOf("aqida" to listOf("manhaj", "tafsir"), "fiqh" to listOf("prayer", "fasting"), "hadith" to listOf("sira"))
private val DAY: LocalDate = LocalDate.parse("2026-12-24")

/** Like the real one: 47 % without a subject, lengths and pictures mixed, some copies, some unknown scholars. */
internal fun catalogue(n: Int, seed: Int, scholars: Int = 60): List<RankedVideo> {
    val r = Random(seed)
    return List(n) { i ->
        val s = r.nextInt(scholars)
        RankedVideo(
            id = "v$i", channel = "c${s * 2 + r.nextInt(2)}", scholar = if (r.nextInt(12) == 0) null else "S$s",
            visual = Visual.entries[r.nextInt(5)],
            durationSec = if (r.nextInt(100) == 0) null else listOf(40, 400, 900, 1500, 2400, 5000)[r.nextInt(6)] + r.nextInt(60),
            publishedAtSec = at("2026-12-24T08:00") / 1000 - r.nextInt(3000) * 86_400L,
            subjects = if (r.nextInt(100) < 47) emptyList() else List(1 + r.nextInt(2)) { SUBJECTS[r.nextInt(11)] }.distinct(),
            group = if (r.nextInt(20) == 0) "g${r.nextInt(n / 10 + 1)}" else null,
        )
    }
}

class DiscoverTest {
    private fun discover(
        library: Library, journal: List<JournalEntry> = emptyList(), gestures: List<Gesture> = emptyList(),
        seed: Long = 7, clock: Clock = NOON,
    ) = Discover(library, Taste(), SUBJECTS, NEAR, journal, gestures, seed, clock, PARIS)

    private fun done(id: String, minutes: Int = 20, day: LocalDate = DAY.minusDays(1)) = listOf(
        JournalEntry(day, JournalType.LISTEN, id, minutes * 60, 1), JournalEntry(day, JournalType.LESSON_DONE, id, 0, 2),
    )

    private fun check(cards: List<DrawCard>, library: Library, label: String) {
        assertEquals(label, 6, cards.size)
        val v = cards.map { it.video }
        assertTrue("$label not fresh", v.all(library::isFresh))
        assertTrue("$label fixed text", v.none { it.visual == Visual.FIXED_TEXT })
        assertEquals("$label scholars", 6, v.mapNotNull { it.scholar }.toSet().size)
        assertEquals("$label lessons", 6, v.map { it.key }.toSet().size)
        assertTrue("$label subjects", cards.mapNotNull { it.subject }.toSet().size >= 4)
        assertTrue("$label unknown subject", cards.withIndex().filter { it.value.subject == null }.let { u -> u.size <= 1 && u.all { it.index in 3..4 } })
        assertTrue("$label subject is the video's", cards.all { it.subject == null || it.subject in it.video.subjects })
        assertTrue("$label filmed", v.count { it.visual == Visual.SCHOLAR } >= 4)
        val s = v.mapNotNull { it.length }
        assertTrue("$label lengths $s", s.count { it <= 600 } >= 2 && s.count { it in 601..1800 } >= 2 && s.count { it > 1800 } >= 1)
    }

    @Test fun everyRuleHoldsWhateverThePast() {
        repeat(150) { run ->
            val r = Random(run)
            val videos = catalogue(3000, run)
            fun some(n: Int) = List(n) { videos[r.nextInt(videos.size)] }
            val lessons = some(r.nextInt(12))
            val kept = some(r.nextInt(10))
            val out = some(r.nextInt(10))
            val library = Library(videos, lessons.map { finished(it.id, it.group) }, kept.map { VideoRef(it.id) }, out.map { VideoRef(it.id) })
            val journal = lessons.flatMap { done(it.id, 1 + r.nextInt(60), DAY.minusDays(r.nextLong(40))) }
            val gestures = kept.map { Gesture(it.id, GestureKind.KEEP, DAY.minusDays(r.nextLong(20))) } +
                out.map { Gesture(it.id, GestureKind.DISMISS, DAY.minusDays(r.nextLong(20))) }
            val d = discover(library, journal, gestures, run.toLong())
            val history = ArrayList<DrawRecord>()
            repeat(5) { n ->
                val draw = d.next(history)
                assertEquals(n + 1, draw.number)
                assertEquals("the plan is proposed first from the third draw", n >= 2, draw.planFirst)
                check(draw.cards, library, "run $run draw $n")
                history += draw.toSave!!
            }
            assertEquals("nothing twice in 7 days", 30, history.flatMap { it.videos }.map { library.find(it.id)!!.key }.toSet().size)
        }
    }

    @Test fun aDrawIsFrozenEvenAfterWatchingAndRestart() {
        val videos = catalogue(3000, 1)
        val d = discover(Library(videos))
        val first = d.current(emptyList())
        assertEquals("same phone, same day, same cards", first, discover(Library(videos)).current(emptyList()))
        val text = Json.encodeToString(ListSerializer(DrawRecord.serializer()), listOf(first.toSave!!))
        val history = Json.decodeFromString(ListSerializer(DrawRecord.serializer()), text)
        val seen = first.cards[0].video
        val later = discover(Library(videos, listOf(finished(seen.id))), done(seen.id, day = DAY))
        assertEquals(first.cards, later.current(history).cards)
        assertNull(later.current(history).toSave)
        assertEquals(1, later.current(history).number)
        val dismissed = Library(videos, dismissed = listOf(VideoRef(seen.id)))
        assertEquals(first.cards.drop(1), discover(dismissed).current(history).cards)
    }

    @Test fun anotherDayAnotherPhoneAnotherNumberGiveOtherCards() {
        val library = Library(catalogue(3000, 1))
        val first = discover(library).current(emptyList())
        val tomorrow = discover(library, clock = clockAt("2026-12-25T00:01")).current(listOf(first.toSave!!))
        assertEquals(1, tomorrow.number)
        assertEquals(0, first.cards.map { it.video.id }.intersect(tomorrow.cards.map { it.video.id }.toSet()).size)
        assertNotEquals(first.cards, discover(library, seed = 8).current(emptyList()).cards)
        assertNotEquals(first.cards, discover(library).next(listOf(first.toSave)).cards)
    }

    @Test fun shownVideosComeBackAfterSevenDays() {
        val six = catalogue(3000, 1).let { v -> discover(Library(v)).current(emptyList()).cards.map { it.video } }
        val old = discover(Library(six)).current(emptyList()).toSave!!
        fun left(day: Long) = discover(Library(six)).current(listOf(old.copy(day = DAY.toEpochDay() - day))).cards.size
        assertEquals(0, left(6))
        assertEquals(6, left(7))
        assertEquals(0, discover(Library(six)).prune(listOf(old.copy(day = DAY.toEpochDay() - 7))).size)
    }

    @Test fun firstDayIsChanceOnly() {
        val cards = discover(Library(catalogue(3000, 3))).current(emptyList()).cards
        assertEquals(setOf(Why.RANDOM), cards.map { it.why }.toSet())
    }

    @Test fun placesFollowTheirRules() {
        val videos = catalogue(3000, 4)
        val a = videos.first { it.subjects == listOf("aqida") && it.scholar != null }
        val f = videos.first { it.subjects == listOf("fiqh") && it.scholar != null && it.scholar != a.scholar }
        val library = Library(videos, listOf(finished(a.id), finished(f.id)))
        val journal = done(a.id, 40, DAY.minusDays(2)) + done(f.id, 10)
        val cards = discover(library, journal).current(emptyList()).cards
        assertEquals(listOf(Why.LIKED_SUBJECT, Why.LIKED_SUBJECT, Why.AFTER_LESSON, Why.RANDOM, Why.RANDOM, Why.NEW_SCHOLAR), cards.map { it.why })
        assertEquals(listOf("aqida", "fiqh"), cards.take(2).map { it.subject })
        assertTrue(cards.take(2).none { it.video.scholar == a.scholar || it.video.scholar == f.scholar })
        assertTrue(cards[2].subject in listOf("fiqh", "prayer", "fasting"))
        assertEquals("chance avoids the subjects of places 1 to 3", emptySet<String?>(), cards.subList(3, 5).map { it.subject }.toSet().intersect(cards.take(3).map { it.subject }.toSet()))
        val only = discover(Library(videos, listOf(finished(a.id))), done(a.id)).current(emptyList()).cards
        assertEquals(Why.NEAR_SUBJECT to true, only[1].why to (only[1].subject in NEAR.getValue("aqida")))
    }

    @Test fun oneSubjectChosen() {
        val d = discover(Library(catalogue(3000, 5)))
        val history = ArrayList<DrawRecord>()
        repeat(4) {
            val draw = d.next(history, "sira")
            assertEquals(6, draw.cards.map { it.video.scholar }.toSet().size)
            assertTrue(draw.cards.all { "sira" in it.video.subjects && it.subject == "sira" })
            assertFalse("no limit inside a subject", draw.planFirst)
            history += draw.toSave!!
        }
        assertEquals("the draw of « Tout » has its own number", 1, d.current(history).number)
    }

    @Test fun poorReserves() {
        assertEquals(emptyList<DrawCard>(), discover(Library(emptyList())).current(emptyList()).cards)
        assertNull(discover(Library(emptyList())).current(emptyList()).toSave)
        val same = List(9) { video("x$it", channel = "c", scholar = "S1", subjects = listOf("aqida")) }
        val cards = discover(Library(same)).current(emptyList()).cards
        assertEquals("better six lessons of one scholar than an empty screen", 6, cards.map { it.video.id }.toSet().size)
        val blank = List(9) { video("x$it", scholar = "S$it") }
        assertEquals("one lesson without a subject, never more", 1, discover(Library(blank)).current(emptyList()).cards.size)
        val text = List(9) { video("x$it", "T", scholar = "S$it", subjects = listOf("aqida")) }
        assertEquals(0, discover(Library(text)).current(emptyList()).cards.size)
    }

    @Test fun offlineDrawIsNotKept() {
        val d = discover(Library(catalogue(3000, 6)))
        val offline = d.current(emptyList(), only = { it.id.endsWith("7") })
        assertTrue(offline.cards.isNotEmpty() && offline.cards.all { it.video.id.endsWith("7") })
        assertNull(offline.toSave)
    }

    @Test fun chanceIsFairAndQuieterSubjectsComeHalfAsOften() {
        val videos = SUBJECTS.flatMap { s -> List(if (s == "aqida") 400 else 40) { video("$s$it", scholar = "$s${it % 20}", min = listOf(5, 20, 50)[it % 3], subjects = listOf(s)) } }
        val out = (0..2).map { VideoRef("fiqh$it") }
        val library = Library(videos, dismissed = out)
        fun first(gestures: List<Gesture>) = (0L until 2000).map { discover(library, gestures = gestures, seed = it).current(emptyList()).cards[0].subject }
            .groupingBy { it }.eachCount()
        val fair = first(emptyList())
        SUBJECTS.forEach { assertTrue("$it ${fair[it]}", fair[it]!! in 130..235) }
        val quiet = first(out.mapIndexed { i, v -> Gesture(v.videoId, GestureKind.DISMISS, DAY.minusDays(i * 6L)) })
        assertTrue("${quiet["fiqh"]}", quiet["fiqh"]!! in 55..135)
    }

    @Test fun whatIsLearntFromGestures() {
        val videos = listOf(video("half", min = 10, subjects = listOf("aqida")), video("less", min = 10, subjects = listOf("fiqh")), video("kept", subjects = listOf("sira")))
        val library = Library(videos, listOf(begun("half", 300), begun("less", 299)))
        val journal = listOf(JournalEntry(DAY, JournalType.LISTEN, "half", 300), JournalEntry(DAY, JournalType.LISTEN, "less", 299))
        val interest = Gestures.interest(journal, listOf(Gesture("kept", GestureKind.KEEP, DAY), Gesture("less", GestureKind.DISMISS, DAY)), library, DAY)
        assertEquals(mapOf("aqida" to 5.0, "sira" to 5.0), interest)
    }

    @Test fun threeDismissalsInFourteenDaysForThirtyDays() {
        fun quiet(today: Long, vararg days: Long) = "fiqh" in Gestures.quieter(
            days.mapIndexed { i, d -> Gesture("x$i", GestureKind.DISMISS, DAY.plusDays(d)) }, DAY.plusDays(today)) { listOf("fiqh") }
        assertFalse(quiet(1, 0, 1))
        assertTrue(quiet(13, 0, 5, 13))
        assertFalse(quiet(14, 0, 5, 14))
        assertTrue(quiet(31, 0, 1, 2))
        assertFalse(quiet(32, 0, 1, 2))
        assertFalse("the same video three times", "fiqh" in Gestures.quieter(List(3) { Gesture("x", GestureKind.DISMISS, DAY) }, DAY) { listOf("fiqh") })
    }

    @Test fun fastOnFiftyThousandVideos() {
        val videos = catalogue(50_000, 9, 200)
        val lessons = videos.filter { it.subjects.isNotEmpty() }.take(300)
        val journal = lessons.flatMap { done(it.id, 10, DAY.minusDays(3)) }
        val times = List(8) { n ->
            val start = System.nanoTime()
            val library = Library(videos, lessons.map { finished(it.id) })
            val d = discover(library, journal, seed = n.toLong())
            check(d.current(emptyList()).cards, library, "big $n")
            (System.nanoTime() - start) / 1_000_000
        }
        println("SPEED discover 50 000 (library included): $times ms")
        assertTrue("$times", times.min() < 1500)
        val poor = videos.map { it.copy(durationSec = 300) }
        val start = System.nanoTime()
        assertEquals(6, discover(Library(poor), journal).current(emptyList()).cards.size)
        println("SPEED discover, rules impossible to keep: ${(System.nanoTime() - start) / 1_000_000} ms")
        assertTrue((System.nanoTime() - start) / 1_000_000 < 3000)
    }
}
