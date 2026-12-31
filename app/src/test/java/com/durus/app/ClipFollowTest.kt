package com.durus.app

import com.durus.app.ui.clips.ClipFollow
import com.durus.app.ui.clips.ClipFollow.Move
import org.junit.Assert.*
import org.junit.Test

class ClipFollowTest {
    private val ids = (0 until 200).map { "c$it" }

    @Test fun opensOnTheClipInThePlayer() {
        assertEquals(100, ClipFollow.openingPage(ids, "c100", "c3"))
        assertEquals(3, ClipFollow.openingPage(ids, "a lesson", "c3"))
        assertEquals(0, ClipFollow.openingPage(ids, null, null))
        assertEquals(0, ClipFollow.openingPage(emptyList(), "c1", "c2"))
    }

    /** Reported on 2026-12-23: the list ran down through dozens of clips, up to number 100. */
    @Test fun neverFliesOverClips() {
        assertEquals(Move.SLIDE, ClipFollow.move(4, 5))
        assertEquals(Move.JUMP, ClipFollow.move(0, 100))
        assertEquals(Move.JUMP, ClipFollow.move(5, 4))
        assertEquals(Move.STAY, ClipFollow.move(5, 5))
        assertEquals(Move.STAY, ClipFollow.move(5, -1))
    }

    @Test fun refreshKeepsTheClipOnScreenInPlace() {
        val fresh = ids.reversed()
        for (at in listOf(0, 1, 57, 199)) {
            val list = ClipFollow.refreshed(ids, fresh, "c$at") { it }
            assertEquals("c$at", list[at])
            assertEquals(ids.take(at + 1), list.take(at + 1))
            assertEquals(200, list.toSet().size)
            assertEquals(200, list.size)
        }
        assertEquals(fresh, ClipFollow.refreshed(ids, fresh, null) { it })
        assertEquals(fresh, ClipFollow.refreshed(ids, fresh, "gone") { it })
    }

    @Test fun clipInThePlayerGoesFirst() {
        assertEquals(listOf("c2", "c0", "c1", "c3"), ClipFollow.firstOnTop(ids.take(4), "c2") { it })
        assertEquals(ids, ClipFollow.firstOnTop(ids, "a lesson") { it })
        assertEquals(ids, ClipFollow.firstOnTop(ids, null) { it })
    }

    @Test fun finishedClipStartsAgain() {
        assertEquals(20_000L, ClipFollow.resumeAt(20_000, 60_000))
        assertEquals(0L, ClipFollow.resumeAt(58_000, 60_000))
        assertEquals(0L, ClipFollow.resumeAt(60_000, 60_000))
        assertEquals(0L, ClipFollow.resumeAt(5_000, 0))
        assertEquals(0L, ClipFollow.resumeAt(-1, 60_000))
    }

    @Test fun nobodyLookingNeverWalksThroughTheList() {
        val all = listOf("a", "b", "c")
        assertEquals(all, ClipFollow.queue(all, "b", autoNext = true, onScreen = true))
        assertEquals(listOf("b"), ClipFollow.queue(all, "b", autoNext = true, onScreen = false))
        assertEquals(listOf("b"), ClipFollow.queue(all, "b", autoNext = false, onScreen = true))
    }
}
