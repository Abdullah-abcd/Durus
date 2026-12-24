package com.durus.core.player

import com.durus.core.gate.DenyReason
import com.durus.core.gate.GateDecision
import com.durus.core.gate.GateDeniedException
import org.junit.Assert.assertEquals
import org.junit.Test

class ClassifyTest {
    // Named like NewPipe's and Media3's.
    private open class ParsingException(m: String, c: Throwable? = null) : Exception(m, c)
    private class SignInConfirmNotBotException(m: String) : ParsingException(m)
    private class PrivateContentException : ParsingException("x")
    private class AgeRestrictedContentException : ParsingException("x")
    private class ParserException : java.io.IOException("x")
    private class StuckPlayerException : IllegalStateException("x")

    private fun cls(e: Throwable? = null, message: String = "", http: Int? = null, host: String? = null, code: Int? = null, file: Boolean = false) =
        classify(ErrorSignal(e, message, http, host, code, file)).cls

    /** Copied from `reports.jsonl` (branch inbox). */
    @Test fun realReports() {
        val robot = "YouTube probably temporarily blocked anonymous watch access with this IP , got error LOGIN_REQUIRED: " +
            "\"Sign in to confirm that you're not a bot\""
        assertEquals(FailureClass.Refused, cls(SignInConfirmNotBotException(robot)))
        assertEquals("class renamed by R8", FailureClass.Refused, cls(RuntimeException("a", Exception(robot))))
        assertEquals("typographic apostrophe", FailureClass.Refused, cls(message = "Sign in to confirm you’re not a bot"))
        assertEquals(FailureClass.Refused, cls(message = "android: LOGIN_REQUIRED, no tracks\nios: LOGIN_REQUIRED, no tracks"))
        assertEquals(FailureClass.Unknown, cls(ParsingException("JSON response is too short")))
        assertEquals(FailureClass.Unknown, cls(message = "android: ERROR, no tracks"))
        assertEquals(FailureClass.Network, cls(java.io.IOException()))
    }

    @Test fun others() {
        assertEquals(FailureClass.Refused, cls(http = 429, host = "www.youtube.com"))
        assertEquals(FailureClass.Refused, cls(http = 429, host = "rr1.googlevideo.com"))
        listOf(403, 410, 404).forEach { assertEquals(FailureClass.ExpiredLink, cls(http = it, host = "rr1---sn.googlevideo.com", code = 2004)) }
        assertEquals(FailureClass.Unknown, cls(http = 403, host = "www.youtube.com"))
        assertEquals(FailureClass.Network, cls(http = 503, host = "rr1.googlevideo.com", code = 2004))
        assertEquals(FailureClass.Network, cls(ParsingException("x", java.net.SocketTimeoutException("timeout"))))
        assertEquals(FailureClass.Network, cls(java.net.UnknownHostException("youtubei.googleapis.com")))
        assertEquals(FailureClass.Network, cls(code = 2001))
        assertEquals(FailureClass.ExpiredLink, cls(code = 2008))
        assertEquals(FailureClass.Gone, cls(PrivateContentException()))
        assertEquals("sign in, but not a robot", FailureClass.Gone, cls(message = "LOGIN_REQUIRED: This is a private video. Please sign in"))
        assertEquals(FailureClass.Gone, cls(message = "Video unavailable"))
        assertEquals(FailureClass.Gone, cls(message = "Got error ERROR: \"This video is unavailable\""))
        assertEquals(FailureClass.Refused, cls(message = "Got error UNPLAYABLE: \"This content isn’t available, try again later.\""))
        assertEquals(FailureClass.NoStream, cls(AgeRestrictedContentException()))
        assertEquals(FailureClass.NoStream, cls(message = "LOGIN_REQUIRED: Sign in to confirm your age"))
        assertEquals(FailureClass.NoStream, cls(IllegalStateException("No playable stream for abc")))
        assertEquals("not the network", FailureClass.Format, cls(ParserException()))
        assertEquals(FailureClass.Format, cls(code = 4001))
        assertEquals(FailureClass.Stuck, cls(StuckPlayerException()))
        assertEquals(FailureClass.Stuck, cls(code = 1003))
        assertEquals(FailureClass.LocalMissing, cls(java.io.FileNotFoundException("a.m4a: open failed: ENOENT")))
        assertEquals(FailureClass.LocalMissing, cls(code = 3001, file = true))
        assertEquals(FailureClass.LocalMissing, cls(code = 2005))
        assertEquals(FailureClass.Unknown, cls())
    }

    @Test fun ourOwnGate() {
        fun denied(why: DenyReason) = classify(ErrorSignal(ParsingException("x", GateDeniedException(GateDecision.Denied(why, 77)))))
        assertEquals(Classified(FailureClass.Refused, fromGate = true, retryAt = 77), denied(DenyReason.Closed))
        assertEquals(Classified(FailureClass.Network, fromGate = true, retryAt = 77), denied(DenyReason.Budget))
    }
}
