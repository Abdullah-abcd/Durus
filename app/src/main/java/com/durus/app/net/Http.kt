package com.durus.app.net

import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.Request

/** Simple requests, on the clients of [HttpClients]. */
object Http {
    const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

    val client: OkHttpClient get() = AppGraph.http.current
    val fileClient: OkHttpClient get() = AppGraph.http.files

    val Downloader = NewPipeDownloader { AppGraph.http }

    /** One tiny question, when Android is not sure that the network works. Never to YouTube: that would cost a request (I4). */
    fun internetAnswers(): Boolean = try {
        client.newCall(Request.Builder().url("https://connectivitycheck.gstatic.com/generate_204").build()).execute().use { it.code == 204 }
    } catch (e: IOException) {
        false
    }

    /** Plain GET returning the body, or throws. */
    fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val builder = Request.Builder().url(url).header("User-Agent", USER_AGENT)
        headers.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} for $url")
            return resp.body?.string().orEmpty().also { NetworkState.reached() }
        }
    }
}
