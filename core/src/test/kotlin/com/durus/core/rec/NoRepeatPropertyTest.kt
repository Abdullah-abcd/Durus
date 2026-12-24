package com.durus.core.rec

import com.durus.core.plan.PlanItem
import com.durus.core.rank.*
import java.lang.management.ManagementFactory
import java.time.LocalDate
import kotlin.random.Random
import kotlin.system.measureNanoTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** D8 of ARCHITECTURE §9, on random catalogues with a fixed seed. The checks do not use [Library]. */
class NoRepeatPropertyTest {
    private val subjects = listOf("aqida", "fiqh", "tafsir", "hadith", "sira")
    private val near = subjects.associateWith { s -> subjects.filter { it != s }.take(2) }
    private val today = LocalDate.parse("2026-12-24")
    private val nowSec = NOON.now() / 1000

    private fun catalogue(r: Random, n: Int, channels: Int): List<RankedVideo> = List(n) { i ->
        val inBook = r.nextInt(3) == 0
        RankedVideo(
            id = "v$i", channel = "c${r.nextInt(channels)}", scholar = if (r.nextInt(5) == 0) null else "s${r.nextInt(channels)}",
            visual = Visual.entries[r.nextInt(5)], durationSec = if (r.nextInt(9) == 0) null else r.nextInt(30, 7200),
            publishedAtSec = if (r.nextInt(6) == 0) null else nowSec - r.nextLong(0, 900L * 86_400),
            book = if (inBook) "b${r.nextInt(4)}" else null, lesson = if (inBook && r.nextInt(5) > 0) r.nextInt(1, 40) else null,
            level = if (r.nextInt(3) == 0) r.nextInt(1, 4) else null, subjects = subjects.filter { r.nextInt(4) == 0 },
            group = if (r.nextInt(3) == 0) "v${r.nextInt(n)}" else null,
            playlist = if (r.nextInt(3) == 0) "p${r.nextInt(channels)}" else null, playlistPos = r.nextInt(50), officialChannel = r.nextBoolean(),
        )
    }.let { all ->
        // A group is named after one of its videos, which belongs to it: with its own id as group, or none.
        val names = all.mapNotNull { it.group }.toSet()
        all.map { if (it.id in names) it.copy(group = it.id.takeIf { _ -> r.nextBoolean() }) else it }
    }

    private fun key(v: RankedVideo) = v.group ?: v.id

    @Test fun neverTwiceTheSameLessonNeverASeenOne() {
        val r = Random(20261224)
        var shownInAll = 0
        repeat(3_000) { round ->
            val videos = catalogue(r, r.nextInt(0, 120), r.nextInt(1, 12))
            fun pick(oneIn: Int) = videos.filter { r.nextInt(oneIn) == 0 }
            val done = pick(6)
            val begun = pick(12) - done.toSet()
            val kept = pick(10)
            val dismissed = pick(15)
            val library = Library(
                videos, done.map { finished(it.id) } + begun.map { begun(it.id, updated = r.nextLong(5)) },
                kept.map { VideoRef(it.id) }, dismissed.map { VideoRef(it.id) },
            )
            val doneKeys = done.map(::key).toSet()
            val seenKeys = doneKeys + begun.map(::key)
            val keptKeys = kept.map(::key).toSet()
            val dismissedKeys = dismissed.map(::key).toSet()
            val taste = Taste(setOf("s1"), setOf("fiqh"))
            val why = "round $round"

            videos.randomOrNull(r)?.let { current ->
                val a = afterVideo(current, library, taste, near, NOON, PARIS)
                val keys = a.all.map(::key)
                assertEquals(why, keys.size, keys.toSet().size)
                assertTrue(why, key(current) !in keys && keys.none { it in seenKeys || it in dismissedKeys })
                val planned = if (a.next?.countdownSec != null) keys.drop(1) else keys
                assertTrue(why, planned.none { it in keptKeys })
                for (block in listOf(a.further, a.complement)) {
                    assertTrue(why, block.size <= 2 && block.map { it.channel }.toSet().size == block.size)
                }
                shownInAll += keys.size
            }

            val plan = kept.distinctBy { it.id }.map { PlanItem(it.id, if (r.nextBoolean()) today.plusDays(r.nextLong(3)) else null, r.nextInt(4)) }
            val followed = videos.mapNotNull { it.series }.distinct().take(3).mapNotNull(library::track)
            val q = todayQueue(library, taste, plan, followed, 900, NOON, PARIS, limit = 200)
            val keys = q.cards.map { key(it.video) }
            assertEquals(why, keys.size, keys.toSet().size)
            assertTrue(why, keys.none { it in doneKeys || it in dismissedKeys })
            assertTrue(why, q.cards.filter { it.reason == TodayReason.SUGGESTED }.none { key(it.video) in seenKeys + keptKeys })
            val possible = videos.map(::key).toSet() - seenKeys - keptKeys - dismissedKeys
            assertTrue("$why: nothing is forgotten", keys.containsAll(possible))

            val list = rank(library, taste, NOON, PARIS)
            assertEquals(why, videos.map(::key).toSet(), list.map(::key).toSet())
            assertEquals(why, list.size, list.map(::key).toSet().size)
            assertEquals("$why: input order does not matter", ids(list), ids(rank(shuffled(videos, done, begun, dismissed, r), taste, NOON, PARIS)))
            for (series in list.filter { it.lesson != null && key(it) !in dismissedKeys }.groupBy { it.series }) {
                if (series.key != null) assertEquals(why, series.value.map { it.lesson!! }.sorted(), series.value.map { it.lesson!! })
            }
        }
        assertTrue("the test really showed something: $shownInAll", shownInAll > 3_000)
    }

    private fun shuffled(all: List<RankedVideo>, done: List<RankedVideo>, begun: List<RankedVideo>, dismissed: List<RankedVideo>, r: Random) =
        Library(all.shuffled(r), done.map { finished(it.id) } + begun.map { begun(it.id) }, dismissed = dismissed.map { VideoRef(it.id) })

    @Test fun fiftyThousandVideosInLessThan200Ms() {
        val r = Random(7)
        val videos = catalogue(r, 50_000, 334)
        val watched = videos.shuffled(r).take(2_000).map { finished(it.id) }
        val taste = Taste(setOf("s1"), setOf("fiqh"), "fr")
        // Time of this thread, so that other programs on the machine do not change the result.
        val cpu = ManagementFactory.getThreadMXBean()
        fun best(work: () -> Unit): Pair<String, Double> {
            val runs = List(8) {
                val start = cpu.currentThreadCpuTime
                val wall = measureNanoTime(work) / 1e6
                (cpu.currentThreadCpuTime - start) / 1e6 to wall
            }
            val least = runs.minOf { it.first }
            return "first %.0f ms (%.0f on the clock), then %.0f ms".format(runs[0].first, runs[0].second, least) to least
        }
        val library = Library(videos, watched).also { it.fresh }
        val current = videos.first { it.series != null && it.playlist != null && it.subjects.isNotEmpty() }
        val times = mapOf(
            "library + ranked list" to best { rank(Library(videos, watched), taste, NOON, PARIS) },
            "library + today" to best { todayQueue(Library(videos, watched), taste, emptyList(), emptyList(), 900, NOON, PARIS) },
            "library + after a video" to best { afterVideo(current, Library(videos, watched), taste, near, NOON, PARIS) },
            "after a video, library ready" to best { afterVideo(current, library, taste, near, NOON, PARIS) },
        )
        times.forEach { (what, t) -> println("SPEED 50000 videos, $what: ${t.first}") }
        times.forEach { (what, t) -> assertTrue("$what: ${t.first}", t.second < 200) }
    }
}
