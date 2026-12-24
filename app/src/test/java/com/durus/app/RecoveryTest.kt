package com.durus.app

import com.durus.app.player.core.*
import com.durus.app.player.core.Recovery.Step
import org.junit.Assert.*
import org.junit.Test

class RecoveryTest {
    private val r = Recovery()

    @Test fun networkWaitsGrowThenWaitForItsReturn() {
        val delays = List(Recovery.DELAYS.size) { (r.next(Failure.NETWORK, true) as Step.Retry).delayMs }
        assertEquals(delays.sorted(), delays)
        assertEquals(1_000L, delays.first()); assertEquals(60_000L, delays.last())
        // Never an endless loop of tries.
        repeat(5) { assertEquals(Step.WaitNetwork(other = false), r.next(Failure.NETWORK, true)) }
    }

    @Test fun offlineNeverTries() = assertEquals(Step.WaitNetwork(false), r.next(Failure.NETWORK, online = false))

    @Test fun refusedWaitsForAnotherNetworkAndGoneStops() {
        assertEquals(Step.WaitNetwork(other = true), r.next(Failure.REFUSED, true))
        assertEquals(Step.GiveUp, r.next(Failure.GONE, true))
    }

    @Test fun expiredLinksOfALongLessonNeverEndInSafeModeOrStop() {
        // One link expires every few hours, 10 times, with real playback in between.
        repeat(10) {
            assertTrue(r.next(Failure.LINK, true) is Step.Retry)
            assertEquals(1, r.engineAttempt)
            repeat(60) { r.onPlayed(500) }
        }
    }

    @Test fun failuresCloseTogetherGoToSafeModeThenStop() {
        r.next(Failure.FORMAT, true); assertEquals(1, r.engineAttempt)
        r.onPlayed(20_000) // not long enough to forget
        r.next(Failure.FORMAT, true); assertEquals(2, r.engineAttempt)
        assertEquals(Step.GiveUp, r.next(Failure.FORMAT, true))
    }

    @Test fun healthyTimeMustBeInARow() {
        r.next(Failure.LINK, true); r.onPlayed(20_000)
        r.next(Failure.LINK, true); r.onPlayed(20_000)
        assertEquals(Step.GiveUp, r.next(Failure.LINK, true))
    }

    @Test fun brokenFileGoesOnlineOnce() {
        assertFalse(r.skipFile)
        assertTrue(r.next(Failure.FILE, true) is Step.Retry)
        assertTrue(r.skipFile)
        r.reset(); assertFalse(r.skipFile)
    }

    @Test fun kindsOfErrors() {
        assertEquals(Failure.NETWORK, Failures.ofPlayer(2001, null, false))
        assertEquals(Failure.NETWORK, Failures.ofPlayer(2002, null, false))
        assertEquals(Failure.LINK, Failures.ofPlayer(2004, 403, false))
        assertEquals(Failure.NETWORK, Failures.ofPlayer(2004, 503, false))
        assertEquals(Failure.FORMAT, Failures.ofPlayer(4003, null, false))
        assertEquals(Failure.FILE, Failures.ofPlayer(2005, null, true))
        assertEquals(Failure.NETWORK, Failures.ofRequest(java.net.UnknownHostException("x")))
        assertEquals(Failure.NETWORK, Failures.ofRequest(RuntimeException(java.net.SocketTimeoutException())))
        assertEquals(Failure.REFUSED, Failures.ofRequest(org.schabi.newpipe.extractor.exceptions.ReCaptchaException("x", "y")))
        assertEquals(Failure.GONE, Failures.ofRequest(org.schabi.newpipe.extractor.exceptions.PrivateContentException("x")))
        assertEquals(Failure.UNKNOWN, Failures.ofRequest(IllegalStateException("No playable stream")))
    }

    @Test fun errorOfThePreviousVideoIsIgnored() {
        val ids = PlaybackIds()
        val a = ids.request(); ids.hold(a)
        assertTrue(ids.playerErrorCounts)
        val b = ids.request() // B is being prepared, A still plays
        assertFalse(ids.playerErrorCounts); assertFalse(ids.isCurrent(a)); assertTrue(ids.isCurrent(b))
        ids.hold(b); assertTrue(ids.playerErrorCounts)
        ids.playerEmptied(); assertFalse(ids.playerErrorCounts)
    }

    @Test fun insideThePlayer() {
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L, 8_000L), (1..5).map { LoadPatience.delayMs(null, it) })
        assertNull(LoadPatience.delayMs(null, 16))
        assertNull("a refused link is not asked again", LoadPatience.delayMs(403, 1))
        assertNotNull(LoadPatience.delayMs(503, 1))
    }
}

class StallWatchTest {
    private val w = StallWatch()
    private fun run(from: Int, to: Int, bytes: (Int) -> Long = { 0 }, online: Boolean = true) =
        (from..to).filter { w.tick(it * 500L, true, bytes(it), online) }.map { it * 500L }

    @Test fun stuckIsRepairedAfterTenSeconds() = assertEquals(listOf(10_000L), run(0, 30))
    @Test fun slowButAliveIsLeftAlone() = assertEquals(emptyList<Long>(), run(0, 400, bytes = { it / 10L }))
    @Test fun offlineIsLeftAlone() = assertEquals(emptyList<Long>(), run(0, 400, online = false))
    @Test fun repairsAreSpacedOutMoreAndMore() {
        val t = run(0, 2 * 1200) // 20 minutes
        val gaps = t.zipWithNext { a, b -> b - a }
        assertTrue("$t", t.size in 3..8)
        assertEquals(gaps.sorted(), gaps)
    }
}

class PositionTest {
    @Test fun anEmptyPlayerNeverSaysZero() {
        assertEquals(2_880_000L, ResumePoint.of(inPlayer = null, known = 2_880_000))
        assertEquals(5L, ResumePoint.of(inPlayer = 5, known = 2_880_000))
        assertNull(ResumePoint.of(null, 0)) // read what was saved
    }

    @Test fun finishedLessonStartsAgain() {
        assertEquals(0L, ResumePoint.fromSaved(99, 100)); assertEquals(50L, ResumePoint.fromSaved(50, 100))
        assertEquals(0L, ResumePoint.fromSaved(50, 0))
    }

    @Test fun onlyTheUserGoesBack() {
        val g = PositionGuard()
        g.opened(2_880_000)
        assertTrue(g.accept(2_885_000))
        assertFalse(g.accept(0))
        assertTrue(g.accept(2_890_000))
        g.moved(); assertTrue(g.accept(60_000)); assertTrue(g.accept(65_000)); assertFalse(g.accept(0))
        g.opened(0); assertTrue(g.accept(0))
    }
}
