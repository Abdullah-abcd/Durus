package com.durus.app

import androidx.media3.common.PlaybackException
import androidx.media3.datasource.DataSourceException
import com.durus.app.player.Recovery
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class RecoveryTest {
    private fun source(code: Int) = DataSourceException(IOException("x"), code)

    @Test fun networkErrorsAreWaitedFor() {
        assertTrue(Recovery.isNetwork(java.net.UnknownHostException("a")))
        assertTrue(Recovery.isNetwork(java.net.ConnectException("a")))
        assertTrue(Recovery.isNetwork(java.net.SocketTimeoutException("a")))
        assertTrue(Recovery.isNetwork(javax.net.ssl.SSLHandshakeException("Wi-Fi login page")))
        assertTrue(Recovery.isNetwork(source(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)))
        assertTrue(Recovery.isNetwork(source(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT)))
        // Wrapped, as the player and NewPipe do.
        assertTrue(Recovery.isNetwork(RuntimeException(IOException(java.net.UnknownHostException("a")))))
    }

    @Test fun otherErrorsAreNot() {
        assertFalse(Recovery.isNetwork(null))
        assertFalse(Recovery.isNetwork(IOException("HTTP 500 for x")))
        assertFalse(Recovery.isNetwork(source(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)))
        assertFalse(Recovery.isNetwork(IllegalStateException("No playable stream")))
        assertFalse(Recovery.isNetwork(org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException("bot")))
    }

    @Test fun slowerThenGivesUp() {
        assertEquals(listOf(1_000L, 2_000L, 3_000L, 4_000L, 5_000L, 5_000L), (1..6).map { Recovery.delayMs(it, it * 1_000L) })
        assertEquals(5_000L, Recovery.delayMs(Int.MAX_VALUE, Recovery.GIVE_UP_MS - 1))
        assertNull(Recovery.delayMs(1, Recovery.GIVE_UP_MS))
        // A whole cut, one failure after the other: it ends, after a few hundred tries at most.
        var t = 0L; var n = 0
        while (true) t += Recovery.delayMs(++n, t) ?: break
        assertTrue(n in 300..400)
    }
}
