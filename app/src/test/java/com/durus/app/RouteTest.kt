package com.durus.app

import com.durus.app.core.Ipv4Connection
import com.durus.app.core.Route
import org.junit.Assert.*
import org.junit.Test
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

class RouteTest {
    @Test fun connection() {
        val s = ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))
        val seen = AtomicReference("")
        thread(isDaemon = true) {
            // Ends when the test closes the server socket.
            runCatching { while (true) s.accept().use { serve(it, seen) } }
        }
        fun go(p: String): HttpURLConnection {
            val c: HttpURLConnection = Ipv4Connection(URL("http://127.0.0.1:${s.localPort}$p"), okhttp3.OkHttpClient.Builder().dns(Route.Ipv4Dns).build())
            c.connectTimeout = 5000; c.readTimeout = 5000
            c.setRequestProperty("User-Agent", "ua"); c.setRequestProperty("TE", "trailers"); c.setRequestProperty("Accept-Encoding", "identity")
            c.instanceFollowRedirects = true; c.requestMethod = "POST"; c.doOutput = true; c.setFixedLengthStreamingMode(2); c.connect()
            c.outputStream.use { it.write(byteArrayOf(0x78, 0)) }
            return c
        }
        s.use {
            val c = go("/v?a=1")
            assertEquals(200, c.responseCode); assertEquals("300000", c.getHeaderField("Content-Length")); assertEquals("1", c.headerFields["x-a"]!![0])
            assertEquals(300_000, c.inputStream.readBytes().size); assertEquals("POST a=1 2 ua", seen.get()); c.disconnect()
            val e = go("/no"); assertEquals(403, e.responseCode); assertEquals(3, e.errorStream!!.readBytes().size); e.disconnect()
        }
    }

    @Test fun route() {
        // One address only: refused at once.
        assertFalse(Route.onRefused(false, "127.0.0.1")); assertTrue(Route.refused.value)
        Route.reset(); assertFalse(Route.refused.value)
        // The other address does not work: back to the first one, and the app says so.
        Route.goBack(false); assertFalse(Route.ipv4Only); assertTrue(Route.refused.value); Route.reset()
        assertTrue(Ipv4Connection.open(URL("https://a.b/videoplayback?x=1&ip=1.2.3.4&y")) !is Ipv4Connection)
    }

    /** Just enough HTTP for one request: "/v" answers 200 and notes what it received, the rest 403. */
    private fun serve(socket: Socket, seen: AtomicReference<String>) {
        socket.soTimeout = 5000
        val input = socket.getInputStream()
        val (method, target) = input.line().split(' ')
        val headers = generateSequence { input.line().ifEmpty { null } }
            .associate { it.substringBefore(':').lowercase() to it.substringAfter(':').trim() }
        val length = headers["content-length"]?.toInt() ?: 0
        val body = ByteArray(length)
        var read = 0
        while (read < length) {
            val n = input.read(body, read, length - read)
            if (n < 0) break
            read += n
        }
        val ok = target.substringBefore('?') == "/v"
        if (ok) seen.set("$method ${target.substringAfter('?')} $read ${headers["user-agent"]}")
        val answer = if (ok) ByteArray(300_000) { 7 } else byteArrayOf(1, 2, 3)
        val head = (if (ok) "HTTP/1.1 200 OK\r\nX-A: 1\r\n" else "HTTP/1.1 403 Forbidden\r\n") +
            "Content-Length: ${answer.size}\r\nConnection: close\r\n\r\n"
        socket.getOutputStream().apply { write(head.toByteArray()); write(answer); flush() }
    }

    private fun InputStream.line(): String {
        val b = StringBuilder()
        while (true) {
            val c = read()
            if (c < 0 || c == '\n'.code) return b.toString().removeSuffix("\r")
            b.append(c.toChar())
        }
    }
}
