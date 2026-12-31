package com.durus.testing

import java.io.Closeable
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer

/**
 * YouTube on this computer: the answers NewPipe reads, and real little videos of 60 s (one picture, a sound). What goes wrong
 * is chosen with [mode], for all videos or with [modes] for one of them, and can change while a video plays.
 */
class FakeYoutube(private val now: () -> Long = System::currentTimeMillis) : Closeable {
    enum class Mode {
        Ok,
        /** 4 KB a second for the video files. */
        Slow,
        /** No connection at all: like a plane. */
        Cut,
        /** Answers that hold nothing: a Wi-Fi login page, a server that gives up. */
        Empty,
        /** "Sign in to confirm you're not a bot". */
        Bot,
        /** The video was removed. */
        Gone,
        /** The connection to the video files opens, then nothing comes. */
        Stall,
        /** The player answers without any stream. */
        NoStream,
    }

    @Volatile var mode = Mode.Ok
    val modes = java.util.concurrent.ConcurrentHashMap<String, Mode>()
    /** How long the links live. */
    @Volatile var linkLifeMs = 6 * 3_600_000L

    /** What was asked: "visitor", "player <id>", "web …", or the path. The files are in [files]. */
    val asked = CopyOnWriteArrayList<String>()
    /** "<id> <itag> <range>" */
    val files = CopyOnWriteArrayList<String>()

    @Volatile private var generation = 1
    @Volatile private var refusedUpTo = 0
    /** The links given until now answer 403 (they expired, or the phone changed network). */
    fun expireLinks() { refusedUpTo = generation++ }

    private val server = MockWebServer()
    val url: HttpUrl get() = server.url("/")

    init {
        server.dispatcher = object : Dispatcher() { override fun dispatch(request: RecordedRequest) = answer(request) }
        server.start()
    }

    override fun close() = server.shutdown()

    private fun modeOf(videoId: String?) = videoId?.let { modes[it] } ?: mode

    private fun answer(r: RecordedRequest): MockResponse {
        val path = r.requestUrl!!.encodedPath
        val body = if (path == "/videoplayback") "" else r.body.clone().readUtf8()
        val id = r.requestUrl!!.queryParameter("id") ?: Regex("\"videoId\":\"([^\"]+)\"").find(body)?.groupValues?.get(1)
        if (modeOf(id) == Mode.Cut) return MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST)
        if (modeOf(id) == Mode.Empty) return MockResponse()
        return when {
            path == "/videoplayback" -> file(r, id!!)
            path == "/youtubei/v1/visitor_id" -> { asked += "visitor"; json("""{"responseContext":{"visitorData":"Cgs3VisitorForTheTests%3D%3D"}}""") }
            path == "/youtubei/v1/player" && "\"WEB\"" !in body -> { asked += "player $id"; json(player(id!!)) }
            else -> { asked += path; MockResponse().setResponseCode(404) }
        }
    }

    private fun json(text: String) = MockResponse().setHeader("Content-Type", "application/json; charset=UTF-8").setBody(text)

    private fun player(id: String): String {
        val details = """"videoDetails":{"videoId":"$id","title":"Lesson $id","lengthSeconds":"60","channelId":"$CHANNEL","author":"Test channel","shortDescription":"","viewCount":"1"}"""
        return when (modeOf(id)) {
            Mode.Bot -> """{"playabilityStatus":{"status":"LOGIN_REQUIRED","reason":"Sign in to confirm you’re not a bot"},$details}"""
            Mode.Gone -> """{"playabilityStatus":{"status":"ERROR","reason":"This video is unavailable"},$details}"""
            Mode.NoStream -> """{"playabilityStatus":{"status":"OK"},"streamingData":{"expiresInSeconds":"21540"},$details}"""
            else -> """{"playabilityStatus":{"status":"OK"},"streamingData":{"expiresInSeconds":"21540","adaptiveFormats":[${FILES.values.joinToString(",") { format(id, it) }}]},$details}"""
        }
    }

    private fun format(id: String, f: Media): String {
        val link = "${url}videoplayback?expire=${(now() + linkLifeMs) / 1000}&id=$id&itag=${f.itag}&lmt=1700000000000000&g=$generation"
        val common = """"itag":${f.itag},"url":"$link","mimeType":"${f.mime.replace("\"", "\\\"")}","bitrate":${f.bitrate},""" +
            """"initRange":{"start":"0","end":"${f.sidx.first - 1}"},"indexRange":{"start":"${f.sidx.first}","end":"${f.sidx.last}"},""" +
            """"contentLength":"${f.bytes.size}","lastModified":"1700000000000000","approxDurationMs":"60000""""
        return if (f.height == 0) """{$common,"audioSampleRate":"22050","audioChannels":1,"averageBitrate":${f.bitrate}}"""
        else """{$common,"width":${f.width},"height":${f.height},"fps":5,"quality":"small","qualityLabel":"${f.height}p"}"""
    }

    private fun file(r: RecordedRequest, id: String): MockResponse {
        val q = r.requestUrl!!
        val media = FILES[q.queryParameter("itag")!!.toInt()]!!
        val asked = q.queryParameter("range") ?: r.getHeader("Range")?.removePrefix("bytes=")
        files += "$id ${media.itag} $asked"
        if (q.queryParameter("g")!!.toInt() <= refusedUpTo) return MockResponse().setResponseCode(403)
        val from = asked?.substringBefore('-')?.toInt() ?: 0
        val to = minOf(asked?.substringAfter('-')?.toIntOrNull() ?: Int.MAX_VALUE, media.bytes.size - 1)
        if (from > to) return MockResponse().setResponseCode(416)
        val answer = MockResponse().setHeader("Content-Type", media.mime.substringBefore(';'))
            .setBody(Buffer().write(media.bytes, from, to - from + 1))
        return when (modeOf(id)) {
            Mode.Slow -> answer.throttleBody(4_096, 1, TimeUnit.SECONDS)
            Mode.Stall -> MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE)
            else -> answer
        }
    }

    private class Media(val itag: Int, name: String, val mime: String, val bitrate: Int, val width: Int, val height: Int) {
        val bytes: ByteArray = FakeYoutube::class.java.getResourceAsStream("/media/$name")!!.use { it.readBytes() }
        /** Where the table of the pieces is, read in the file itself. */
        val sidx: IntRange = run {
            var at = 0
            val box = java.nio.ByteBuffer.wrap(bytes)
            while (String(bytes, at + 4, 4, Charsets.US_ASCII) != "sidx") at += box.getInt(at)
            at until at + box.getInt(at)
        }
    }

    companion object {
        /** A channel id with the right shape. */
        const val CHANNEL = "UCtestChannelForDurus000"
        const val DURATION_MS = 60_000L
        private val FILES = listOf(
            Media(160, "v144.mp4", "video/mp4; codecs=\"avc1.4d400c\"", 20_000, 256, 144),
            Media(134, "v360.mp4", "video/mp4; codecs=\"avc1.4d401e\"", 40_000, 640, 360),
            Media(140, "a.m4a", "audio/mp4; codecs=\"mp4a.40.2\"", 24_000, 0, 0),
        ).associateBy { it.itag }
    }
}
