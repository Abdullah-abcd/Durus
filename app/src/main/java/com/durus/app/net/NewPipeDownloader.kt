package com.durus.app.net

import com.durus.app.core.Route
import com.durus.app.core.Telemetry
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException

/** The bridge NewPipe Extractor uses to talk to YouTube. */
class NewPipeDownloader(private val clients: () -> HttpClients) : Downloader() {
    override fun execute(request: Request): Response {
        answeredHere(request)?.let { return it }
        val ipv4 = Route.ipv4Only
        val response = send(request, clients().of(ipv4))
        if (!isVideoRequest(request)) return response
        if (!saysBot(response)) { Route.onAccepted(); return response }
        // "Confirm you're not a bot": try once more through the phone's other address.
        val host = request.url().substringAfter("://").substringBefore('/')
        if (!Route.onRefused(ipv4, host)) { tell(ipv4, "no other way"); return response }
        val nowIpv4 = Route.ipv4Only
        val second = try {
            send(request, clients().current)
        } catch (e: IOException) {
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
     * NewPipe asks YouTube five things for one video; two are enough to play it (its visitor number and its streams). The
     * others (web page details, suggestions) are answered here: fewer requests, a faster start, and YouTube suspects
     * the phone less. NewPipe itself ignores a failure of the web details.
     */
    private fun answeredHere(request: Request): Response? {
        val label = YoutubeCalls.current?.takeIf { it.streamsOnly } ?: return null
        val path = request.url().substringAfter("://").substringAfter('/', "").substringBefore('?')
        return when {
            path == "sw.js_data" -> { label.madeUpVersion = true; ok(request, WEB_VERSION_ANSWER) }
            path == "youtubei/v1/next" -> ok(request, EMPTY_ANSWER)
            path.startsWith("youtubei/v1/") && isWeb(request) -> throw IOException("web details are not needed to play")
            else -> null
        }
    }

    private fun ok(request: Request, body: String) =
        Response(200, "OK", mapOf("content-type" to listOf("application/json")), body, request.url())

    /**
     * The request that gives the video links. Not the one of the web site (clientName WEB): it only
     * brings details, and may be refused although the videos work.
     */
    private fun isVideoRequest(request: Request) = "/youtubei/v1/player" in request.url() && !isWeb(request)

    private fun isWeb(request: Request) = "\"clientName\":\"WEB\"" in request.dataToSend()?.decodeToString().orEmpty()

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
        val label = YoutubeCalls.current
        val builder = okhttp3.Request.Builder()
            .method(request.httpMethod(), request.dataToSend()?.toRequestBody())
            .url(request.url())
            .addHeader("User-Agent", Http.USER_AGENT)
        if (label != null) builder.tag(YoutubeLabel::class.java, label)
        request.headers().forEach { (name, values) ->
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        val call = client.newCall(builder.build())
        label?.track(call)
        try {
            call.execute().use { resp ->
                if (resp.code == 429) throw ReCaptchaException("reCaptcha challenge requested", request.url())
                val body = resp.body?.string()
                // A Wi-Fi login page, a tired server, an answer cut to nothing: the network's fault, not NewPipe's.
                if ("/youtubei/" in request.url() && (resp.code >= 500 || body.orEmpty().length < SHORTEST)) {
                    throw IOException("no usable answer (${resp.code})")
                }
                return Response(resp.code, resp.message, resp.headers.toMultimap(), body, resp.request.url.toString())
            }
        } finally {
            label?.done(call)
        }
    }

    private companion object {
        /** The version is only written in requests that never leave; the real one is asked for again later. */
        val WEB_VERSION_ANSWER = "[[null,null,[[[${"null,".repeat(16)}\"2.20260805.01.00\"]]]]]"
        /** NewPipe reads anything shorter as its own breakdown. */
        const val SHORTEST = 50
        /** NewPipe takes less than 50 characters for an error. */
        const val EMPTY_ANSWER = """{"responseContext":{"note":"answered on the phone, not needed to play"}}"""
    }
}
