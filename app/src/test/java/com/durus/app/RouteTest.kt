package com.durus.app
import com.durus.app.core.Ipv4Connection
import com.durus.app.core.Route
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.*
import org.junit.Test
import java.net.*
class RouteTest {
    @Test fun connection() {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        var seen = ""
        s.createContext("/v") { x ->
            seen = x.requestMethod + " " + x.requestURI.query + " " + x.requestBody.readBytes().size + " " + x.requestHeaders.getFirst("User-Agent")
            val b = ByteArray(300_000) { 7 }
            x.responseHeaders.add("X-A", "1"); x.sendResponseHeaders(200, b.size.toLong()); x.responseBody.use { it.write(b) }
        }
        s.createContext("/no") { x -> x.sendResponseHeaders(403, 3); x.responseBody.use { it.write(byteArrayOf(1, 2, 3)) } }
        s.start()
        fun go(p: String): HttpURLConnection {
            val c: HttpURLConnection = Ipv4Connection(URL("http://127.0.0.1:${s.address.port}$p"), okhttp3.OkHttpClient.Builder().dns(Route.Ipv4Dns).build())
            c.connectTimeout = 5000; c.readTimeout = 5000
            c.setRequestProperty("User-Agent", "ua"); c.setRequestProperty("TE", "trailers"); c.setRequestProperty("Accept-Encoding", "identity")
            c.instanceFollowRedirects = true; c.requestMethod = "POST"; c.doOutput = true; c.setFixedLengthStreamingMode(2); c.connect()
            c.outputStream.use { it.write(byteArrayOf(0x78, 0)) }
            return c
        }
        val c = go("/v?a=1")
        assertEquals(200, c.responseCode); assertEquals("300000", c.getHeaderField("Content-Length")); assertEquals("1", c.headerFields["x-a"]!![0])
        assertEquals(300_000, c.inputStream.readBytes().size); assertEquals("POST a=1 2 ua", seen); c.disconnect()
        val e = go("/no"); assertEquals(403, e.responseCode); assertEquals(3, e.errorStream.readBytes().size); e.disconnect()
        s.stop(0)
    }
    @Test fun route() {
        // One address only: refused at once.
        assertFalse(Route.onRefused(false, "127.0.0.1")); assertTrue(Route.refused.value)
        Route.reset(); assertFalse(Route.refused.value)
        assertTrue(Ipv4Connection.open(URL("https://a.b/videoplayback?x=1&ip=1.2.3.4&y")) !is Ipv4Connection)
    }
}
