package com.durus.core.rank

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeriesTrackTest {
    private val key = SeriesKey("ch", "tawhid")
    private fun numbers(videos: List<RankedVideo>) = SeriesTrack.build(key, videos).lessons.map { it.number to it.video?.id }

    @Test fun aGapIsShown() =
        assertEquals(listOf(1 to null, 2 to "L2", 3 to null, 4 to "L4"), numbers(book(1..4).filter { it.lesson in listOf(4, 2) }))

    @Test fun aYearReadAsANumberIsNotAThousandLostLessons() {
        val track = SeriesTrack.build(key, book(1..2) + book(1445..1445))
        assertEquals(3, track.lessons.size)
    }

    @Test fun thePlaylistIsPreferredAndTheRestFillsIt() {
        val list = book(1..4).filter { it.lesson != 3 }.map { it.copy(id = "P" + it.lesson, playlist = "PL", playlistPos = 9 - it.lesson!!) }
        assertEquals(listOf(1 to "P1", 2 to "P2", 3 to "L3", 4 to "P4"), numbers(book(1..4) + list))
    }

    @Test fun withoutNumbersThePlaylistOrderStays() {
        val list = listOf(3, 1, 2).map { video("x$it", channel = "ch", book = "tawhid", playlist = "PL", pos = it) }
        assertEquals(listOf("x1", "x2", "x3"), SeriesTrack.build(key, list).videos.map { it.id })
    }

    @Test fun progressCountsOtherCopiesAndMissingLessons() {
        val videos = book(1..4).filter { it.lesson != 3 }.map { if (it.lesson == 2) it.copy(group = "g") else it }
        val library = Library(videos + video("copy", group = "g"), listOf(finished("L1"), finished("copy")))
        val track = library.track(key)!!
        assertEquals(BookProgress(2, 3, 1), track.progress(library))
        assertEquals("L4", track.firstTodo(library)!!.id)
        val all = Library(videos, videos.map { finished(it.id) })
        assertTrue(track.progress(all).finished)
        assertNull(track.firstTodo(all))
        assertNull(library.track(SeriesKey("ch", "other")))
    }
}
