package com.durus.app

import com.durus.app.core.Problem
import com.durus.app.core.Scrub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The box of problem reports is public. */
class ProblemTest {
    private val android = "failed to connect to youtubei.googleapis.com/142.250.75.234 (port 443) from /192.168.1.23 (port 51234) after 10000ms"

    @Test fun `only the class of an error is sent`() =
        assertEquals("search failed: ConnectException", Problem.SearchFailed(java.net.ConnectException(android)).detail)

    @Test fun `only a short code of the player is sent`() {
        assertEquals("network refused", Problem.PlaybackBlocked("network refused").detail)
        assertEquals("BotCheck", Problem.PlaybackBlocked("BotCheck").detail)
        for (free in listOf(android, "open /data/user/0/x failed", "https://a.b/c", null)) assertEquals("other", Problem.PlaybackBlocked(free).detail)
    }

    @Test fun `a stack trace leaves without address, link nor file`() {
        val secrets = listOf("142.250.75.234", "192.168.1.23", "2a01:e0a:12:3400::1f", "fe80::1c2d:3eff:fe4f:5a6b%wlan0", "2a01:e0a:12:3400:9:8:7:6",
            "https://rr3.googlevideo.com/videoplayback?ip=1", "/data/user/0/com.durus.app/files/a.m4a", "/storage/emulated/0/Music/x.mp3")
        for (s in secrets) assertFalse(s, s in Scrub.clean("java.io.IOException: from /$s (port 1)\nopen $s: ENOENT"))
    }

    @Test fun `no piece of an address stays`() {
        for (text in listOf("failed to reach 192.168.1.23.", "from /::ffff:192.168.1.23 (port 5)", "from /[::ffff:192.168.1.23]:5", "ip=192.168.1.23.\nnext"))
            assertFalse(text + " -> " + Scrub.clean(text), "168.1" in Scrub.clean(text) || ".23" in Scrub.clean(text))
    }

    @Test fun `what helps to repair stays`() {
        val trace = "at com.durus.app.player.Playback.failed(Playback.kt:488)\nat a.b.C::d\nv1.0.1234 · 12:30:45 · youtubei.googleapis.com"
        assertEquals(trace, Scrub.clean(trace))
    }
}
