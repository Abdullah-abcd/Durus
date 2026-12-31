package com.durus.core.rank

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RankingTest {
    private fun ranked(videos: List<RankedVideo>, taste: Taste = Taste(), watched: List<Watched> = emptyList(), dismissed: List<VideoRef> = emptyList()) =
        ids(rank(Library(videos, watched, dismissed = dismissed), taste, NOON, PARIS))

    private fun score(v: RankedVideo, taste: Taste = Taste(), library: Library = Library(listOf(v))) =
        Scorer(library, taste, NOON, PARIS).score(v)

    @Test fun visualCodes() {
        assertEquals(listOf(0, 1, 1, 1, 2, 1, 1), listOf("V", "F", "P", "?", "T", "new", null).map { Visual.of(it).rank })
    }

    @Test fun scholarThenPicturesThenFixedText() =
        assertEquals(listOf("d", "a", "b", "e", "c"), ranked(listOf(video("c", "T"), video("b", "P"), video("a", "F"), video("e", "?"), video("d", "V"))))

    @Test fun eachTermOfTheScore() {
        val v = video("a", "F", scholar = "S1", subjects = listOf("fiqh"), languages = listOf("fr"))
        assertEquals(100.0, score(v), 0.0)
        assertEquals(200.0, score(v.copy(visual = Visual.SCHOLAR)), 0.0)
        assertEquals(0.0, score(v.copy(visual = Visual.FIXED_TEXT)), 0.0)
        assertEquals(120.0, score(v, Taste(followedScholars = setOf("S1"))), 0.0)
        assertEquals(115.0, score(v, Taste(likedSubjects = setOf("fiqh"))), 0.0)
        assertEquals(110.0, score(v, Taste(language = "fr")), 0.0)
        assertEquals(100.0, score(v, Taste(language = "en")), 0.0)
        assertEquals(70.0, score(v, library = Library(listOf(v), listOf(finished("a")))), 0.0)
        assertEquals(-900.0, score(v, library = Library(listOf(v), dismissed = listOf(VideoRef("a")))), 0.0)
    }

    @Test fun freshnessGoesFromOneToZeroInAYear() {
        fun f(date: String?) = Scorer(Library(emptyList()), Taste(), NOON, PARIS).freshness(video("a", date = date))
        assertEquals(1.0, f("2026-12-24"), 0.0)
        assertEquals(1 - 73 / 365.0, f("2026-10-12"), 1e-9)
        assertEquals(0.0, f("2025-12-24"), 0.0)
        assertEquals(0.0, f("2010-01-01"), 0.0)
        assertEquals("a date in the future is not worth more than today", 1.0, f("2027-05-01"), 0.0)
        assertEquals(0.0, f(null), 0.0)
    }

    @Test fun noBonusPassesAWorsePicture() {
        val all = Taste(setOf("S1"), setOf("fiqh"), "fr")
        val best = video("f", "F", scholar = "S1", subjects = listOf("fiqh"), languages = listOf("fr"), date = "2026-12-24")
        assertEquals(listOf("v", "f"), ranked(listOf(best, video("v", "V")), all, listOf(finished("v"))))
    }

    @Test fun tiesGoToTheNewestThenTheIdAndUnknownDatesLast() {
        val videos = listOf(video("z"), video("x", date = "2020-01-01"), video("a"), video("y", date = "2021-01-01"), video("b", date = "2020-01-01"))
        assertEquals(listOf("y", "b", "x", "a", "z"), ranked(videos))
        assertEquals(ranked(videos), ranked(videos.reversed()))
        assertNull(Library(videos).find("a")!!.date)
        assertNull(video("a").copy(publishedAtSec = 0).date)
    }

    @Test fun theOrderDoesNotMoveDuringTheDay() {
        val videos = (1..50).map { video("v$it", date = "2026-%02d-10".format(it % 12 + 1)) }
        fun order(time: String) = ids(rank(Library(videos), Taste(), clockAt(time), PARIS))
        assertEquals(order("2026-12-24T00:00"), order("2026-12-24T23:59"))
    }

    @Test fun bookLessonsKeepTheirOrderWhateverThePicture() {
        val lessons = book(1..4).zip(listOf("T", "V", "F", "V")) { v, p -> v.copy(visual = Visual.of(p)) }
        val out = ranked(lessons.reversed() + video("other", "V", date = "2026-12-20"))
        assertEquals(listOf("L1", "L2", "L3", "L4"), out - "other")
        assertEquals("other", out.first())
    }

    @Test fun twoChannelsAreTwoSuites() {
        val a = book(1..2, "A").map { it.copy(id = "A" + it.id) }
        val b = book(1..2, "B").map { it.copy(id = "B" + it.id) }
        val out = ranked(b + a)
        assertTrue(out.indexOf("AL1") < out.indexOf("AL2") && out.indexOf("BL1") < out.indexOf("BL2"))
    }

    @Test fun bestCopyOfAGroup() {
        val text = video("a", "T", group = "g", min = 90, official = true)
        val filmed = video("b", "V", group = "g", min = 20)
        val official = video("c", "V", group = "g", min = 10, official = true)
        val longer = video("d", "V", group = "g", min = 30, official = true)
        val sameLength = longer.copy(id = "e")
        assertEquals(listOf("b"), ids(onePerGroup(listOf(text, filmed))))
        assertEquals(listOf("c"), ids(onePerGroup(listOf(text, filmed, official))))
        assertEquals(listOf("d"), ids(onePerGroup(listOf(sameLength, text, filmed, official, longer))))
        assertEquals("the best copy may carry no group itself", listOf("g"), ids(onePerGroup(listOf(text, video("g", "V")))))
    }

    @Test fun aSeenCopyMarksItsWholeGroup() {
        val a = video("a", group = "g")
        val b = video("b", group = "g")
        assertTrue(Library(listOf(a, b), listOf(begun("a", 61))).isSeen(b))
        assertTrue("copy that left the catalogue", Library(listOf(b), listOf(finished("gone", "g"))).isDone(b))
        assertTrue("group found after the video was watched", Library(listOf(a, b), listOf(finished("a", null))).isDone(b))
        assertFalse("opened by mistake", Library(listOf(a, b), listOf(begun("a", 60))).isSeen(b))
    }

    @Test fun dismissedGoesLastAndFilterRunsBeforeDuplicates() {
        assertEquals(listOf("b", "a"), ranked(listOf(video("a"), video("b", "T")), dismissed = listOf(VideoRef("a"))))
        val videos = listOf(video("v", "V", group = "g", min = 5), video("t", "T", group = "g", min = 50))
        assertEquals(listOf("t"), ids(rank(Library(videos), Taste(), NOON, PARIS) { it.durationSec!! > 600 }))
    }

    @Test fun aLimitGivesTheStartOfTheSameOrder() {
        val videos = (1..200).map { video("v$it", listOf("V", "F", "T")[it % 3], min = it % 7 + 1, date = if (it % 5 == 0) null else "2026-%02d-10".format(it % 12 + 1)) }
        val scorer = Scorer(Library(videos), Taste(), NOON, PARIS)
        for (n in listOf(0, 1, 30, 199, 200, 500)) for (evening in listOf(true, false)) {
            assertEquals(scorer.sort(videos, evening).take(n), scorer.sort(videos.reversed(), evening, n))
        }
    }

    @Test fun emptyAndRepeated() {
        assertEquals(emptyList<String>(), ranked(emptyList()))
        assertEquals(listOf("a"), ranked(listOf(video("a"), video("a"))))
    }
}
