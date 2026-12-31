package com.durus.app.net

import com.durus.app.core.AppGraph
import com.durus.app.core.Route
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * An [HttpURLConnection] that goes through IPv4 only (Android's own one cannot choose).
 * YouTube's video links work only from the address that asked for them. Used just for links made for
 * IPv4 after [Route] had to change address; small on purpose, only what YoutubeHttpDataSource needs.
 */
class Ipv4Connection(url: URL, private val client: OkHttpClient) : HttpURLConnection(url) {
    private val headers = ArrayList<Pair<String, String>>()
    private val sent = ByteArrayOutputStream()
    private var call: Call? = null
    private var response: Response? = null

    override fun setRequestProperty(key: String, value: String?) {
        headers.removeAll { it.first.equals(key, ignoreCase = true) }
        if (value != null) headers += key to value
    }

    override fun addRequestProperty(key: String, value: String?) { if (value != null) headers += key to value }

    override fun getRequestProperty(key: String): String? = headers.lastOrNull { it.first.equals(key, ignoreCase = true) }?.second

    /** Nothing is sent before the answer is asked for: the body is written after connect(). */
    override fun connect() { connected = true }

    override fun getOutputStream(): OutputStream = sent

    @Synchronized
    private fun answer(): Response {
        response?.let { return it }
        val body = if (doOutput || method == "POST") sent.toByteArray().toRequestBody() else null
        val request = Request.Builder().url(url).method(if (body != null && method == "GET") "POST" else method, body)
            .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
            .build()
        val c = client.newBuilder()
            .connectTimeout(getConnectTimeout().toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(getReadTimeout().toLong(), TimeUnit.MILLISECONDS)
            .followRedirects(instanceFollowRedirects).followSslRedirects(false)
            .build().newCall(request)
        call = c
        return c.execute().also { response = it; url = it.request.url.toUrl() }
    }

    override fun getResponseCode(): Int = answer().code
    override fun getResponseMessage(): String = answer().message
    override fun getHeaderField(name: String?): String? = name?.let { runCatching { answer().header(it) }.getOrNull() }
    override fun getHeaderFields(): Map<String, List<String>> =
        runCatching { answer().headers.toMultimap() }.getOrDefault(emptyMap())

    override fun getInputStream(): InputStream {
        val r = answer()
        if (r.code >= 400) throw IOException("HTTP ${r.code}")
        return r.body!!.byteStream()
    }

    override fun getErrorStream(): InputStream? = response?.takeIf { it.code >= 400 }?.body?.byteStream()

    override fun disconnect() {
        // Cancel first: closing would otherwise read what is left of the piece.
        call?.cancel()
        runCatching { response?.close() }
    }

    override fun usingProxy() = false

    companion object {
        private val IPV4_LINK = Regex("[?&/]ip[=/]\\d{1,3}(\\.\\d{1,3}){3}([&/]|$)")

        /** The connection to use for a video link. */
        @JvmStatic
        fun open(url: URL): HttpURLConnection =
            if (Route.ipv4Used && IPV4_LINK.containsMatchIn(url.toString())) Ipv4Connection(url, AppGraph.http.ipv4)
            else url.openConnection() as HttpURLConnection
    }
}
