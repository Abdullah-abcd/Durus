package com.durus.app.data.source

import com.durus.app.BuildConfig
import com.durus.app.core.AppGraph
import com.durus.app.net.Http
import com.durus.app.net.YoutubeCalls
import com.durus.app.core.Telemetry
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * YouTube subtitles, built to keep working by itself.
 *
 * YouTube often changes which of its apps ("clients") may read subtitles. The list of clients and their
 * versions comes from yt-dlp (copied every hour by the repo's automation into
 * data/innertube_clients.json, downloaded by the app). The app tries them in order, checks that real
 * subtitle text comes back, and remembers the one that worked. If all fail, a short diagnostic is sent
 * automatically so the problem is seen.
 */
class SubtitleSource {
    data class Track(val baseUrl: String, val lang: String, val auto: Boolean) {
        /** WebVTT link, optionally translated by YouTube into [tlang]. */
        fun vtt(tlang: String? = null): String =
            baseUrl.replace(Regex("&fmt=[^&]*"), "") + "&fmt=vtt" + (tlang?.let { "&tlang=$it" } ?: "")
    }

    private class Client(val key: String, val host: String, val nameId: Int, val context: JSONObject, val subsPot: Boolean)

    private val cache = ConcurrentHashMap<String, Pair<Long, List<Track>>>()
    @Volatile private var clients: List<Client>? = null
    private val cachedFile get() = File(AppGraph.app.filesDir, "innertube_clients.json")
    private val remoteUrl get() = "https://raw.githubusercontent.com/${BuildConfig.GITHUB_REPO}/main/data/innertube_clients.json"

    fun tracks(videoId: String): List<Track> = YoutubeCalls.aux { tracksNow(videoId) }

    private fun tracksNow(videoId: String): List<Track> {
        cache[videoId]?.let { (at, list) -> if (System.currentTimeMillis() - at < 30 * 60_000) return list }
        val list = runCatching { find(videoId) }.getOrDefault(emptyList())
        if (cache.size > 30) cache.clear()
        cache[videoId] = System.currentTimeMillis() to list
        return list
    }

    /** The track in the spoken language: a human one if there is, else YouTube's automatic one. */
    fun original(tracks: List<Track>): Track? {
        val spoken = tracks.firstOrNull { it.auto }?.lang
        return tracks.firstOrNull { !it.auto && it.lang == spoken } ?: tracks.firstOrNull { it.auto } ?: tracks.firstOrNull()
    }

    /** Text of the original subtitles (for downloads), or null. */
    fun originalVtt(videoId: String): String? {
        val track = original(tracks(videoId)) ?: return null
        return YoutubeCalls.aux { Http.get(track.vtt()) }.takeIf { "-->" in it }
    }

    private fun find(videoId: String): List<Track> {
        val kv = AppGraph.kv
        val last = kv.get("subs_client")
        val ordered = loadClients().sortedBy { c -> if (c.key == last) 0 else if (!c.subsPot) 1 else 2 }
        val failures = ArrayList<String>()
        for (client in ordered.take(2)) { // each one costs a request to YouTube (§3.6)
            val result = runCatching { ask(client, videoId) }
            val answer = result.getOrNull()
            when {
                answer == null -> failures += "${client.key}: ${result.exceptionOrNull()?.javaClass?.simpleName}"
                answer.tracks.isEmpty() -> {
                    failures += "${client.key}: ${answer.status}, no tracks"
                    // Two apps that may play the video both see no subtitles: the video has none.
                    if (answer.playable && failures.count { it.endsWith("OK, no tracks") } >= 2) return emptyList()
                }
                else -> {
                    val text = runCatching { Http.get(original(answer.tracks)!!.vtt()) }.getOrNull().orEmpty()
                    if ("-->" in text) {
                        if (client.key != last) kv.put("subs_client", client.key)
                        return answer.tracks
                    }
                    failures += "${client.key}: empty text"
                }
            }
        }
        diagnostic(videoId, failures)
        return emptyList()
    }

    private class Answer(val status: String, val playable: Boolean, val tracks: List<Track>)

    private fun ask(client: Client, videoId: String): Answer {
        val ctx = JSONObject(client.context.toString())
        if (!ctx.has("hl")) ctx.put("hl", "en")
        val body = JSONObject().put("videoId", videoId).put("context", JSONObject().put("client", ctx))
        val version = ctx.optString("clientVersion")
        val request = okhttp3.Request.Builder()
            .url("https://${client.host}/youtubei/v1/player?prettyPrint=false")
            .header("User-Agent", ctx.optString("userAgent").ifEmpty { Http.USER_AGENT })
            .header("X-YouTube-Client-Name", client.nameId.toString())
            .header("X-YouTube-Client-Version", version)
            .header("Origin", "https://www.youtube.com")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val json = Http.client.newCall(request).execute().use { r ->
            if (!r.isSuccessful) throw java.io.IOException("HTTP ${r.code}")
            JSONObject(r.body?.string().orEmpty())
        }
        val status = json.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
        val arr = json.optJSONObject("captions")?.optJSONObject("playerCaptionsTracklistRenderer")?.optJSONArray("captionTracks")
        val tracks = if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { i ->
            val t = arr.getJSONObject(i)
            val url = t.optString("baseUrl").takeIf { it.startsWith("http") } ?: return@mapNotNull null
            Track(url, t.optString("languageCode").take(2).lowercase(), t.optString("kind") == "asr")
        }
        return Answer(status, status == "OK", tracks)
    }

    private fun loadClients(): List<Client> {
        clients?.let { return it }
        // Fresh list from the repo at most every 12 hours; the copy inside the app otherwise.
        if (!cachedFile.exists() || System.currentTimeMillis() - cachedFile.lastModified() > 12 * 3_600_000L) {
            runCatching { Http.get(remoteUrl).also { parse(it) }.let { cachedFile.writeText(it) } }
        }
        val text = runCatching { cachedFile.readText() }.getOrNull()
            ?: AppGraph.app.assets.open("innertube_clients.json").bufferedReader().use { it.readText() }
        val list = runCatching { parse(text) }.getOrElse {
            parse(AppGraph.app.assets.open("innertube_clients.json").bufferedReader().use { it.readText() })
        }
        clients = list
        return list
    }

    private fun parse(text: String): List<Client> {
        val arr = JSONObject(text).getJSONArray("clients")
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map {
            Client(it.getString("key"), it.optString("host", "www.youtube.com"), it.getInt("nameId"),
                it.getJSONObject("client"), it.optBoolean("subsPot", false))
        }.also { require(it.isNotEmpty()) }
    }

    /** At most one per day: tells the developer subtitles stopped working, and how each try failed. */
    private fun diagnostic(videoId: String, failures: List<String>) {
        val kv = AppGraph.kv
        val day = System.currentTimeMillis() / 86_400_000L
        if (kv.get("subs_diag_day") == day.toString()) return
        kv.put("subs_diag_day", day.toString())
        Telemetry.send("diag", "subtitles failed for $videoId\n" + failures.joinToString("\n"))
    }
}
