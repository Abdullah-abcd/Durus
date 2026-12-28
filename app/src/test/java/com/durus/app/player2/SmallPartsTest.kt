package com.durus.app.player2

import com.durus.core.player.BlockReason
import com.durus.core.player.ErrorSignal
import com.durus.core.player.FailureClass
import com.durus.core.player.classify
import com.durus.core.player.PlayerView
import com.durus.core.player.PlayerView.Status
import com.durus.app.player2.PlaybackService.Companion.work
import com.durus.app.player2.PlaybackService.Work
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmallPartsTest {
    @Test fun `P4 the small window never has a ratio Android refuses`() {
        assertEquals(1280 to 720, Pip.ratio(1280, 720)); assertEquals(720 to 1280, Pip.ratio(720, 1280))
        assertEquals(16 to 9, Pip.ratio(0, 0))
        for (w in listOf(1, 16, 240, 720, 1920, 100_000)) for (h in listOf(1, 9, 100, 101, 1080, 100_000)) {
            val (a, b) = Pip.ratio(w, h)
            assertTrue("$w x $h → $a:$b", a.toDouble() / b in (1 / 2.39)..2.39)
        }
    }

    @Test fun `patience inside the player`() {
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L, 8_000L), (1..5).map { PatientLoading.delayMs(null, it) })
        assertNull("a server in trouble: new links after two minutes", PatientLoading.delayMs(503, 16))
        assertNotNull("no connection: the lesson waits half an hour", PatientLoading.delayMs(null, 225))
        assertNull(PatientLoading.delayMs(null, 226))
        assertNull("a refused link is not asked again", PatientLoading.delayMs(403, 1))
        assertNotNull(PatientLoading.delayMs(503, 1))
    }

    @Test fun `cache keys do not depend on the address`() {
        val one = MediaSources.cacheKey("v", "134", "https://a/videoplayback?expire=1&lmt=17&x=1")
        assertEquals(one, MediaSources.cacheKey("v", "134", "https://b/videoplayback/expire/2/lmt/17/"))
        assertNotEquals(one, MediaSources.cacheKey("v", "134", "https://a/videoplayback?expire=1&lmt=18"))
        assertNotEquals(one, MediaSources.cacheKey("v", "135", "https://a/videoplayback?expire=1&lmt=17"))
    }

    @Test fun `end of life of a link`() {
        assertEquals(1_790_000_000_000L, NewPipeEngine.expiry("https://r1.googlevideo.com/videoplayback?expire=1790000000&ei=1"))
        assertEquals(1_790_000_000_000L, NewPipeEngine.expiry("https://m.googlevideo.com/api/manifest/hls/expire/1790000000/ei"))
        assertNull(NewPipeEngine.expiry("https://a/b"))
    }

    @Test fun `when the service must stay in front`() {
        assertEquals(Work.Now, work(PlayerView(Status.Resolving, wantPlay = true), false))
        assertEquals(Work.None, work(PlayerView(Status.Resolving, wantPlay = false), false))
        assertEquals(Work.Waiting, work(PlayerView(Status.WaitingNetwork, wantPlay = true), false))
        assertEquals(Work.Now, work(PlayerView(Status.Ended), true))
        assertEquals(Work.None, work(PlayerView(Status.Blocked, wantPlay = true, reason = BlockReason.BotCheck), false))
        assertEquals(Work.None, work(PlayerView(Status.Paused), false))
    }

    /** From the old RecoveryTest (removed with the old player): a cut is waited for, the rest is not. */
    @Test fun `a cut of the network is not taken for a bad video`() {
        fun cls(e: Throwable) = classify(ErrorSignal(e, e.message.orEmpty())).cls
        listOf(
            java.net.UnknownHostException("a"), java.net.ConnectException("a"), java.net.SocketTimeoutException("a"),
            javax.net.ssl.SSLHandshakeException("Wi-Fi login page"), RuntimeException(java.io.IOException(java.net.UnknownHostException("a"))),
        ).forEach { assertEquals(it.toString(), FailureClass.Network, cls(it)) }
        assertNotEquals(FailureClass.Network, cls(IllegalStateException("No playable stream")))
        assertNotEquals(FailureClass.Network, cls(org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException("bot")))
    }
}
