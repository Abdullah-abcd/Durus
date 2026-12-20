package com.durus.app.data.source

import com.durus.app.core.Http
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * YouTube subtitles. The links NewPipe gets (web player) now come back empty without a special
 * token, which is why the CC button showed nothing. The Android app's player answer gives links
 * that still work, so we ask YouTube the way its Android app does. If that ever stops working,
 * the engine falls back to NewPipe's links (no crash, just no subtitles).
 */
class SubtitleSource {
    data class Track(val baseUrl: String, val lang: String, val auto: Boolean) {
        /** WebVTT link, optionally translated by YouTube into [tlang]. */
        fun vtt(tlang: String? = null): String =
            baseUrl.replace(Regex("&fmt=[^&]*"), "") + "&fmt=vtt" + (tlang?.let { "&tlang=$it" } ?: "")
    }

    private val cache = ConcurrentHashMap<String, Pair<Long, List<Track>>>()

    fun tracks(videoId: String): List<Track> {
        cache[videoId]?.let { (at, list) -> if (System.currentTimeMillis() - at < 30 * 60_000) return list }
        val list = runCatching { fetch(videoId) }.getOrDefault(emptyList())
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
        return Http.get(track.vtt()).takeIf { "-->" in it }
    }

    private fun fetch(videoId: String): List<Track> {
        val body = JSONObject()
            .put("videoId", videoId)
            .put("context", JSONObject().put("client", JSONObject()
                .put("clientName", "ANDROID").put("clientVersion", CLIENT_VERSION)
                .put("androidSdkVersion", 34).put("hl", "en").put("gl", "US")))
            .toString()
        val request = okhttp3.Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .header("User-Agent", "com.google.android.youtube/$CLIENT_VERSION (Linux; U; Android 14) gzip")
            .header("X-YouTube-Client-Name", "3")
            .header("X-YouTube-Client-Version", CLIENT_VERSION)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        val json = Http.client.newCall(request).execute().use { r ->
            if (!r.isSuccessful) return emptyList()
            JSONObject(r.body?.string().orEmpty())
        }
        val arr = json.optJSONObject("captions")?.optJSONObject("playerCaptionsTracklistRenderer")
            ?.optJSONArray("captionTracks") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val t = arr.getJSONObject(i)
            val url = t.optString("baseUrl").takeIf { it.startsWith("http") } ?: return@mapNotNull null
            Track(url, t.optString("languageCode").take(2).lowercase(), t.optString("kind") == "asr")
        }
    }

    private companion object {
        const val CLIENT_VERSION = "20.10.38"
    }
}
