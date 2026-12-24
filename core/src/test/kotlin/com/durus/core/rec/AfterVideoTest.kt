package com.durus.core.rec

import com.durus.core.rank.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AfterVideoTest {
    private val near = mapOf("aqida" to listOf("tafsir"))
    private fun after(
        current: RankedVideo, videos: List<RankedVideo>, watched: List<Watched> = emptyList(),
        kept: List<VideoRef> = emptyList(), dismissed: List<VideoRef> = emptyList(), taste: Taste = Taste(),
    ) = afterVideo(current, Library(videos, watched, kept, dismissed), taste, near, NOON, PARIS)

    private val cur = video("cur", channel = "ch", scholar = "S1", min = 10, subjects = listOf("aqida"))

    @Test fun nextLessonOfTheSameBookAndChannelWithCountdown() {
        val other = book(1..3, "zz").map { it.copy(id = "z" + it.id) }
        val lessons = book(1..3, visual = "T")
        assertEquals(NextUp(lessons[1], 8), after(lessons[0], other + lessons).next)
    }

    @Test fun finishedDismissedAndMissingLessonsArePassed() {
        val lessons = book(1..6).filter { it.lesson != 4 }
        val r = after(lessons[0], lessons, listOf(finished("L2")), dismissed = listOf(VideoRef("L3")))
        assertEquals("L5", r.next!!.video.id)
    }

    @Test fun aPlannedNextLessonIsStillTheNextLesson() {
        val lessons = book(1..3)
        assertEquals("L2", after(lessons[0], lessons, kept = lessons.drop(1).map { VideoRef(it.id) }).next!!.video.id)
    }

    @Test fun aHalfWatchedLessonIsNeverJumpedOver() {
        val lessons = book(1..3)
        assertNull(after(lessons[0], lessons, listOf(begun("L2"))).next)
        val same = cur.copy(id = "same", channel = "c2")
        assertEquals(NextUp(same), after(lessons[0], lessons + same, listOf(begun("L2"))).next)
    }

    @Test fun lastLessonThenNothingStartsAlone() {
        val lessons = book(1..2)
        val same = cur.copy(id = "same", channel = "c2")
        assertEquals(NextUp(same, null), after(lessons[1], lessons + same, listOf(finished("L1"))).next)
    }

    @Test fun playlistThenSameScholarAndSubject() {
        val now = cur.copy(playlist = "PL", playlistPos = 1)
        val p3 = video("p3", "T", playlist = "PL", pos = 3)
        val p2 = video("p2", "T", playlist = "PL", pos = 2)
        val text = cur.copy(id = "text", visual = Visual.FIXED_TEXT)
        val filmed = cur.copy(id = "filmed")
        val elsewhere = cur.copy(id = "a", scholar = "S2")
        val videos = listOf(p3, p2, text, filmed, elsewhere)
        assertEquals(NextUp(p2), after(now, videos).next)
        assertEquals("p3", after(now, videos, listOf(finished("p2"))).next!!.video.id)
        assertEquals("filmed", after(cur, videos).next!!.video.id)
    }

    @Test fun furtherIsLongerOrOneLevelUp() {
        val now = cur.copy(level = 1, scholar = null)
        val longer = video("longer", min = 11, subjects = listOf("aqida"))
        val up = video("up", min = 5, level = 2, subjects = listOf("aqida"))
        val rest = listOf(
            video("same", min = 10, subjects = listOf("aqida")),
            video("up2", min = 5, level = 3, subjects = listOf("aqida")),
            video("unknown", min = null, subjects = listOf("aqida")),
            video("off", min = 60, subjects = listOf("fiqh")),
        )
        assertEquals(listOf("longer", "up"), ids(after(now, rest + up + longer).further))
    }

    @Test fun complementIsTheSameOrANeighbourSubjectByAnotherScholar() {
        val t = listOf("tafsir")
        val videos = listOf(
            video("ok", scholar = "S2", subjects = t), video("mine", scholar = "S1", subjects = t),
            video("who", scholar = null, subjects = t), video("far", scholar = "S2", subjects = listOf("fiqh")),
        )
        val shorter = video("again", scholar = "S3", min = 5, subjects = listOf("aqida"))
        assertEquals(listOf("again", "ok"), ids(after(cur, videos + shorter).complement))
        assertEquals(listOf("ok"), ids(after(cur, videos).complement))
        assertEquals("unknown current scholar: another channel", listOf("mine", "ok"), ids(after(cur.copy(scholar = null), videos).complement))
    }

    @Test fun twoAtMostAndOnePerChannel() {
        val videos = (1..6).map { video("f$it", channel = if (it < 4) "A" else "B$it", scholar = "S9", min = 30, subjects = listOf("aqida")) }
        assertEquals(listOf("f1", "f4"), ids(after(cur, videos).further))
    }

    @Test fun oneVideoIsNotInTwoBlocks() {
        val both = video("both", scholar = "S2", min = 30, subjects = listOf("aqida", "tafsir"))
        val copy = both.copy(id = "copy", channel = "x", group = "both")
        val r = after(cur, listOf(both, copy))
        assertEquals(1, r.all.size)
    }

    @Test fun neverACopyOfTheCurrentVideo() {
        val copy = cur.copy(id = "copy", channel = "x", durationSec = 9999, group = "cur")
        assertEquals(emptyList<RankedVideo>(), after(cur, listOf(cur, copy)).all)
    }

    @Test fun emptyCatalogueAndAllSeen() {
        assertEquals(AfterVideo(null, emptyList(), emptyList()), after(cur, emptyList()))
        val videos = book(1..9)
        assertEquals(AfterVideo(null, emptyList(), emptyList()), after(videos[0], videos, videos.map { finished(it.id) }))
    }
}
