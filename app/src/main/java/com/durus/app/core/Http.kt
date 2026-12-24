package com.durus.app.core

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.TimeUnit

object Http {
    const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

    private val normalClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        // Whatever happens (slow server, redirects…), an answer or a failure within 25 s.
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    /** Same, through IPv4 only, with its own connections (see [Route]). */
    val ipv4Client: OkHttpClient by lazy {
        normalClient.newBuilder().dns(Route.Ipv4Dns).connectionPool(okhttp3.ConnectionPool()).build()
    }

    /** The client to use now. */
    val client: OkHttpClient get() = if (Route.ipv4Only) ipv4Client else normalClient

    /** For big files (the app's update): no total limit, it only has to keep moving. */
    val fileClient: OkHttpClient get() = client.newBuilder().callTimeout(0, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    /** One tiny question to YouTube, when Android is not sure that the network works. */
    fun internetAnswers(): Boolean = try {
        client.newCall(okhttp3.Request.Builder().url("https://www.youtube.com/generate_204").build()).execute().use { it.code == 204 }
    } catch (e: java.io.IOException) {
        false
    }

    /** Plain GET returning the body, or throws. */
    fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val builder = okhttp3.Request.Builder().url(url).header("User-Agent", USER_AGENT)
        headers.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code} for $url")
            return resp.body?.string().orEmpty().also { NetworkState.reached() }
        }
    }

    /** The bridge NewPipe Extractor uses to talk to YouTube. */
    object Downloader : org.schabi.newpipe.extractor.downloader.Downloader() {
        override fun execute(request: Request): Response {
            val ipv4 = Route.ipv4Only
            val response = send(request, if (ipv4) ipv4Client else normalClient)
            if (!isVideoRequest(request)) return response
            if (!saysBot(response)) { Route.onAccepted(); return response }
            // "Confirm you're not a bot": try once more through the phone's other address.
            val host = request.url().substringAfter("://").substringBefore('/')
            if (!Route.onRefused(ipv4, host)) { tell(ipv4, "no other way"); return response }
            val nowIpv4 = Route.ipv4Only
            val second = try {
                send(request, client)
            } catch (e: java.io.IOException) {
                // The other address does not work at all: go back, or everything else would fail too.
                Route.goBack(ipv4)
                tell(ipv4, "other address unreachable")
                return response
            }
            if (saysBot(second)) Route.onRefused(nowIpv4, host) else Route.onAccepted()
            tell(ipv4, if (saysBot(second)) "other address refused too" else "other address WORKS")
            return second
        }

        /**
         * The request that gives the video links. Not the one of the web site (clientName WEB): it only
         * brings details, and may be refused although the videos work.
         */
        private fun isVideoRequest(request: Request): Boolean {
            if ("/youtubei/v1/player" !in request.url()) return false
            val body = request.dataToSend()?.decodeToString() ?: return false
            return "\"clientName\":\"WEB\"" !in body
        }

        private fun saysBot(r: Response): Boolean {
            val body = r.responseBody() ?: return false
            val start = body.indexOf("\"playabilityStatus\"").takeIf { it >= 0 } ?: return false
            val status = body.substring(start, minOf(body.length, start + 1500))
            return "LOGIN_REQUIRED" in status && "a bot" in status
        }

        /** One short line to the developer, at most every 30 minutes: does changing address help? */
        @Volatile private var toldAt = 0L
        private fun tell(ipv4: Boolean, result: String) {
            val now = System.currentTimeMillis()
            if (now - toldAt < 30 * 60_000L) return
            toldAt = now
            Thread { Telemetry.send("diag", "youtube refused ${if (ipv4) "IPv4" else "normal"} address: $result") }.start()
        }

        private fun send(request: Request, client: OkHttpClient): Response {
            val body = request.dataToSend()?.toRequestBody()
            val builder = okhttp3.Request.Builder()
                .method(request.httpMethod(), body)
                .url(request.url())
                .addHeader("User-Agent", USER_AGENT)
            request.headers().forEach { (name, values) ->
                builder.removeHeader(name)
                values.forEach { builder.addHeader(name, it) }
            }
            client.newCall(builder.build()).execute().use { resp ->
                if (resp.code == 429) throw ReCaptchaException("reCaptcha challenge requested", request.url())
                return Response(
                    resp.code,
                    resp.message,
                    resp.headers.toMultimap(),
                    resp.body?.string(),
                    resp.request.url.toString()
                )
            }
        }
    }
}
